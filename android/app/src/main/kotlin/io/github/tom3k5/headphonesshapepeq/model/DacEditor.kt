package io.github.tom3k5.headphonesshapepeq.model

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import io.github.tom3k5.headphonesshapepeq.core.DacImport
import io.github.tom3k5.headphonesshapepeq.core.Profile
import io.github.tom3k5.headphonesshapepeq.R
import io.github.tom3k5.headphonesshapepeq.core.native.FamilyState
import io.github.tom3k5.headphonesshapepeq.ui.UiText
import io.github.tom3k5.headphonesshapepeq.usb.DacSnapshot
import io.github.tom3k5.headphonesshapepeq.usb.DeviceController
import io.github.tom3k5.headphonesshapepeq.usb.DeviceController.SlotContent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * What the DAC holds drives the editor: a tap on a USER slot, the first read of a connection and FROM DAC in the new-profile
 * sheet all open the library profile for what a slot holds ([find]), and only when the library has none make one. The icon
 * never takes part in matching, and a read never adds a profile whose curve the library already has.
 */
class DacEditor(
    private val model: AppModel,
    private val device: DeviceController,
    private val scope: CoroutineScope,
    private val canCreateProfile: () -> Boolean = { true },
) {
    init {
        device.onConnectRead = ::connectRead
        device.onScanRead = ::scanRead
        // DUSK-SP: a preset picked on the DAC page (a RAM select, read back) puts what plays on the graph, as if that profile had been sent. A background read of the same preset does not emit.
        scope.launch { snapshotFlow { (device.snapshot?.familyState as? FamilyState.Dusk)?.slot }.filterNotNull().collect { device.snapshot?.let(::presetRead) } }
    }

    /**
     * The library profile for [c], in this order: the slot's link (the profile last opened from or verified-sent to it, while
     * the slot still reads as it did then and the profile exists; otherwise the link is dropped); a profile that is not archived
     * and whose curve the slot holds (working copy or saved version), the one named like the slot first, then the most recently
     * updated. For a DUSK-SP or DS3 preset [savedToo] is false. Only a working copy with that curve counts.
     */
    private fun find(c: SlotContent, savedToo: Boolean = true): String? {
        val slot = c.slot
        if (slot != null && savedToo) device.linkOf(slot)?.let { (id, fingerprint) ->
            if (fingerprint == c.fingerprint && model.byId(id) != null) return id
            device.dropLink(slot)
        }
        return model.active.filter { c.holds(it) || (savedToo && c.holds(model.savedProfile(it))) }
            .sortedWith(compareByDescending<Profile> { c.sameName(it) }.thenByDescending { it.updatedAt })
            .firstOrNull()?.id
    }

    /** A new profile from the DAC state [s] (FROM DAC); falls back to working [AppModel.draft] when profile creation is gated. */
    private fun create(c: SlotContent, s: DacSnapshot?, navigate: Boolean): String? {
        s ?: return null
        return when (val r = s.importExact()) {
            is DacImport.Ready -> {
                val name = c.name ?: c.label ?: (s.familyState as? FamilyState.Dusk)?.importName
                val n = r.eq.bands.size
                val warning = r.warning?.let { UiText.Core(it) }
                val notice = when {
                    name != null && warning != null -> UiText.plural(R.plurals.from_dac_notice_name_warning, n, name, n, warning)
                    name != null -> UiText.plural(R.plurals.from_dac_notice_name, n, name, n)
                    warning != null -> UiText.plural(R.plurals.from_dac_notice_warning, n, n, warning)
                    else -> UiText.plural(R.plurals.from_dac_notice, n, n)
                }
                if (!canCreateProfile()) {
                    model.openDacDraft(r.eq.bands, r.eq.preampDb, name = name, open = navigate)
                    model.showOnGraph(notice)
                    return AppModel.DRAFT_ID
                }
                val p = model.create(
                    r.eq.bands,
                    r.eq.preampDb,
                    name = name,
                    sub = model.names.fromDac,
                    open = navigate,
                    dacSettings = device.currentPlaybackSettings(),
                )
                model.showOnGraph(notice)
                p.id
            }
            is DacImport.Rejected -> {
                model.notice = Notice(UiText.res(R.string.from_dac_rejected, s.refusalText(r)))
                null
            }
        }
    }

    // Two DS3 slots can open the same profile even with EQ off. Keep the slot title until a pick or edit.
    private var openedSlot by mutableStateOf<Pair<Int, Int>?>(null)
    val openedSlotName: String? get() = openedSlot?.let { (slot, touches) ->
        if (slot == device.chosenSlot && touches == model.touches) device.fosiUserSlotName else null
    }

    /** Puts [c] on the graph: the profile [find] gives (or a new one made from [s]) becomes current and is linked to its slot. */
    private fun open(c: SlotContent, s: DacSnapshot?, navigate: Boolean): Boolean {
        // A factory preset must show the unit's curve even if its library copy has unsent edits.
        val editable = when (val state = s?.familyState) {
            is FamilyState.Dusk -> state.onCustom
            is FamilyState.Fosi -> state.onUserSlot
            else -> true
        }
        val id = find(c, savedToo = editable) ?: create(c, s, navigate) ?: return false
        openedSlot = if (device.protocol.fosi != null) c.slot?.let { it to model.touches } else null
        if (id == AppModel.DRAFT_ID) return true
        nameAfterSlot(id, c)
        model.choose(id, navigate)
        if (editable) c.slot?.let { device.setLink(it, id, c.fingerprint) }
        return true
    }

    /** The first read of a connection: the editor opens what the DAC plays (the library may still be loading at launch). */
    private fun connectRead(s: DacSnapshot) {
        if (!model.loading) return openConnected(s)
        scope.launch {
            snapshotFlow { model.loading }.first { !it }
            device.snapshot?.let(::openConnected)
        }
    }

    /** The DUSK-SP now plays another preset (or the Custom EQ): the library profile for it becomes current, unless the one on screen already is it (a send, a read of the same state). */
    private fun presetRead(s: DacSnapshot) {
        if (model.loading || model.loadError) return // the first read of a connection waits for the library in connectRead
        val c = device.contentOf(s) ?: return
        if (model.current?.let { c.holds(it) } == true) return
        open(c, s, navigate = false)
    }

    private fun openConnected(s: DacSnapshot) {
        if (model.loadError) return
        if (!s.hasActiveEqCurve()) return
        if (model.currentId == null && model.draftEdited) return
        val c = device.contentOf(s) ?: return
        // A slot DAC on a stock preset or Close EQ holds nothing the editor could open: it stays as it is.
        if (device.slotPicker && c.slot == null && !c.unknownUser) return
        val editable = when (val state = s.familyState) {
            is FamilyState.Dusk -> state.onCustom
            is FamilyState.Fosi -> state.onUserSlot
            else -> true
        }
        val id = find(c, savedToo = editable) ?: return
        nameAfterSlot(id, c)
        model.choose(id, open = false)
        if (editable) c.slot?.let { device.setLink(it, id, c.fingerprint) }
    }

    /**
     * The background scan read a slot: it runs through the lookup, so a link that no longer fits its slot is dropped and the
     * slot's profile is known. It never creates a profile: a slot with none stays a record until it is tapped.
     */
    private fun scanRead(s: DacSnapshot) {
        device.contentOf(s)?.let { c -> find(c)?.let { nameAfterSlot(it, c) } }
    }

    /**
     * A profile made FROM DAC before its slot was known (a SnowSky read right after plug-in gives no slot) got a default name
     * (PROFILE 4). Once a read names the slot (TEAPROOG), the profile takes that name, so sending it back later does not write
     * the default name over the slot's own (Tiny A, 07.11.2026). A name the person chose is never changed.
     */
    private fun nameAfterSlot(id: String, c: SlotContent) {
        val name = c.name ?: return
        val p = model.byId(id) ?: return
        if (p.name != name && p.subtitle == model.names.fromDac && model.isDefaultName(p.name)) model.rename(id, name)
    }

    /**
     * A known user slot opens at once from its record. The DAC follows in the background ([DeviceController.switchToSlot]).
     * A DS3 switch always reads the selected slot. A FiiO switch reads only an unknown or unconfirmed slot.
     * When that read differs from the record the lookup runs again on it.
     */
    fun tapSlot(slot: Int) {
        val record = device.contentOfRecord(slot)
        val instant = record != null && open(record, null, navigate = true)
        device.switchToSlot(slot) { s ->
            val c = device.contentOf(s) ?: return@switchToSlot
            if (!instant || record.fingerprint != c.fingerprint) open(c, s, navigate = true)
        }
    }

    /** FROM DAC in the new-profile sheet: what plays now opens through the same lookup. */
    fun openFromDac(): Boolean {
        val s = device.snapshot ?: return false
        val c = device.contentOf(s) ?: return false
        return open(c, s, navigate = true)
    }
}
