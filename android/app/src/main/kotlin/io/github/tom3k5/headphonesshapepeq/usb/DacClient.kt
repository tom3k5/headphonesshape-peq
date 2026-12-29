package io.github.tom3k5.headphonesshapepeq.usb

import android.content.Context
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbManager
import android.os.Looper
import android.os.SystemClock
import androidx.core.content.edit
import org.json.JSONArray
import org.json.JSONObject
import io.github.tom3k5.headphonesshapepeq.core.BuildChannel
import io.github.tom3k5.headphonesshapepeq.core.DacImport
import io.github.tom3k5.headphonesshapepeq.core.DevicePlan
import io.github.tom3k5.headphonesshapepeq.core.Proven
import io.github.tom3k5.headphonesshapepeq.core.Profile
import io.github.tom3k5.headphonesshapepeq.core.DeviceProtocol
import io.github.tom3k5.headphonesshapepeq.core.DeviceTarget
import io.github.tom3k5.headphonesshapepeq.core.Band
import io.github.tom3k5.headphonesshapepeq.core.FilterType
import io.github.tom3k5.headphonesshapepeq.core.ProtocolMicro
import io.github.tom3k5.headphonesshapepeq.core.WalkPlay
import io.github.tom3k5.headphonesshapepeq.core.isPass
import io.github.tom3k5.headphonesshapepeq.R
import io.github.tom3k5.headphonesshapepeq.bt.BtClient
import io.github.tom3k5.headphonesshapepeq.ui.UiText
import io.github.tom3k5.headphonesshapepeq.ui.CoreText
import io.github.tom3k5.headphonesshapepeq.core.native.FamilyDevices
import io.github.tom3k5.headphonesshapepeq.core.native.FamilyState
import io.github.tom3k5.headphonesshapepeq.core.native.FiioMelodyExchange
import io.github.tom3k5.headphonesshapepeq.core.native.FiioReset
import io.github.tom3k5.headphonesshapepeq.core.native.FiioResetBackup
import io.github.tom3k5.headphonesshapepeq.core.native.FiioResetSent
import io.github.tom3k5.headphonesshapepeq.core.native.FiioResetTicket
import io.github.tom3k5.headphonesshapepeq.core.native.FiioRestoreResult
import io.github.tom3k5.headphonesshapepeq.core.native.FosiCatalog
import io.github.tom3k5.headphonesshapepeq.core.native.FosiCodec
import io.github.tom3k5.headphonesshapepeq.core.native.FosiSession
import io.github.tom3k5.headphonesshapepeq.core.native.WriteRefused
import io.github.tom3k5.headphonesshapepeq.core.native.FreeDspMiniCodec
import io.github.tom3k5.headphonesshapepeq.core.native.KtMicroCatalog
import io.github.tom3k5.headphonesshapepeq.core.native.KtMicroCodec
import io.github.tom3k5.headphonesshapepeq.core.native.KtMicroSession
import io.github.tom3k5.headphonesshapepeq.core.native.MoondropCatalog
import io.github.tom3k5.headphonesshapepeq.core.native.MoondropCodec
import io.github.tom3k5.headphonesshapepeq.core.native.MoondropGen1Catalog
import io.github.tom3k5.headphonesshapepeq.core.native.MoondropGen1Session
import io.github.tom3k5.headphonesshapepeq.core.native.MoondropSession
import io.github.tom3k5.headphonesshapepeq.core.native.NativeHidReports
import io.github.tom3k5.headphonesshapepeq.core.native.NativePort
import io.github.tom3k5.headphonesshapepeq.core.native.NativeSession
import io.github.tom3k5.headphonesshapepeq.core.native.NativeState
import io.github.tom3k5.headphonesshapepeq.core.native.ProbePlan
import io.github.tom3k5.headphonesshapepeq.core.native.ProbeReport
import io.github.tom3k5.headphonesshapepeq.core.native.SettingReading
import io.github.tom3k5.headphonesshapepeq.core.native.SettingWriteOutcome
import io.github.tom3k5.headphonesshapepeq.core.native.WalkPlayProfile
import io.github.tom3k5.headphonesshapepeq.core.native.WalkPlayProfiles
import io.github.tom3k5.headphonesshapepeq.core.native.WalkPlayReset
import io.github.tom3k5.headphonesshapepeq.core.native.WalkPlayResetBackup
import io.github.tom3k5.headphonesshapepeq.core.native.WalkPlayResetSent
import io.github.tom3k5.headphonesshapepeq.core.native.WalkPlayResetTicket
import io.github.tom3k5.headphonesshapepeq.core.native.WalkPlayRestoreResult
import io.github.tom3k5.headphonesshapepeq.core.native.WalkPlaySession
import io.github.tom3k5.headphonesshapepeq.core.native.WalkPlaySettings
import io.github.tom3k5.headphonesshapepeq.core.native.WalkPlaySnapshot
import io.github.tom3k5.headphonesshapepeq.core.native.WriteTestResult
import java.io.IOException
import java.util.concurrent.Executors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** What one lock-step read returned. WalkPlay DACs: [bands] + [preampDb]; the FiiO KA15: [nativeState]; the 1.6 families: [familyState]. */
data class DacSnapshot(
    val firmware: String,
    val slot: Int,
    val bands: List<WalkPlay.DeviceBand>,
    val preampDb: Int?,
    val readMs: Long,
    val protocol: DeviceProtocol? = DeviceProtocol.MICRO,
    val nativeState: NativeState? = null,
    val target: DeviceTarget = DeviceTarget.of(requireNotNull(protocol)),
    val familyState: FamilyState? = null,
    /** The MAX VOLUME HeadphonesShape PEQ sends this DAC with ([io.github.tom3k5.headphonesshapepeq.core.ProtocolMicro.trimmedRegister]); 0 on every DAC but the Protocol Micro. ON DAC and FROM DAC take it out of the preamp read. */
    val trimDb: Int = 0,
) {
    val shownPreamp: Double? get() = if (familyState != null) familyState.preampDb else if (nativeState != null) nativeState.preamp else preampDb?.toDouble()
    fun matches(profile: Profile): Boolean = familyState?.matches(profile) ?: nativeState?.matches(profile)
        ?: requireNotNull(protocol).matches(profile, bands.map { it.registers }, requireNotNull(preampDb), trimDb)
    /** What the DAC holds as an EQ HeadphonesShape PEQ can open; what the screens say about a state it cannot open exactly is [refusalText]. */
    fun importExact(): DacImport = familyState?.let { s ->
        runCatching {
            s.importExact()?.let { DacImport.Ready(it) } ?: DacImport.Rejected(listOfNotNull(s.importIssue))
        }.getOrElse { DacImport.Rejected(listOf(it.message ?: "The DAC state cannot be imported exactly")) }
    } ?: nativeState?.let { s -> runCatching<DacImport> { DacImport.Ready(s.importExact()) }
        .getOrElse { DacImport.Rejected(listOf(it.message ?: "Native state cannot be imported exactly")) } }
        ?: requireNotNull(protocol).importExact(bands, requireNotNull(preampDb), trimDb = trimDb)
    /** Only the three DS3 width diagnostics have user-facing import messages. */
    fun refusalText(r: DacImport.Rejected): UiText {
        if (Proven.channel == BuildChannel.PERF) return UiText.Joined(r.issues.map { UiText.Plain(it) })
        if (familyState is FamilyState.Fosi) {
            val issue = r.issues.singleOrNull()
            if (issue != null && issue == familyState.importIssue) CoreText.ds3ImportRefusal(issue)?.let { return it }
        }
        return UiText.res(R.string.dac_import_not_exact)
    }

    /** True when the DAC currently holds a non-flat EQ curve (or an unimportable state that a flat write can replace). */
    fun hasActiveEqCurve(): Boolean = when (val imp = importExact()) {
        is DacImport.Ready -> hasActiveEqBand(imp.eq.bands) ||
            (imp.eq.preampDb?.let { it != 0.0 } == true)
        is DacImport.Rejected -> true
    }

    /**
     * True when [profile] is acoustically flat (0 dB enabled bands, no pass filters, 0 dB preamp, valid for [target])
     * and the DAC currently plays an active flat state (ignoring per-slot 0 dB frequency/Q layout).
     *
     * On [FamilyState.Dusk], firmware presets fail closed because the cable cannot read back preset DSP state;
     * only the Custom bank ([FamilyState.Dusk.onCustom]) matches flat.
     */
    fun matchesFlat(profile: Profile): Boolean {
        if (!isAcousticallyFlat(profile, target) || hasActiveEqCurve()) return false
        familyState?.let { fs ->
            return when (fs) {
                is FamilyState.Dawn -> fs.onWritableBank && fs.snapshot.preGain?.rawQ8 == 0
                is FamilyState.FreeDspMini -> fs.importable && fs.read.preGain?.rawQ8 == 0
                is FamilyState.Allegro -> fs.snapshot.eqEnabled
                is FamilyState.Dusk -> fs.onCustom
                is FamilyState.Fosi -> fs.onUserSlot && fs.eqOn && fs.snapshot.settings.upsampling == 0 && fs.snapshot.slotInfo?.gainDb == 0
                is FamilyState.EchoA -> fs.profile.writeOn && fs.snapshot.preampDb == 0
            }
        }
        nativeState?.let { ns ->
            return when (ns) {
                is NativeState.Fiio -> ns.slot in ns.codec.config.userSlots && ns.codec.intendedPreampDb(ns.raw.preampTenths) == 0.0
            }
        }
        val proto = protocol ?: return false
        val actualPreamp = preampDb ?: return false
        val expectedPreamp = if (proto == DeviceProtocol.MICRO) ProtocolMicro.trimmedRegister(0, trimDb) else 0
        return actualPreamp == expectedPreamp
    }
}

/** True when any band in [bands] changes the acoustic response (pass filter or non-zero gain). */
internal fun hasActiveEqBand(bands: List<Band>): Boolean =
    bands.any { it.type.isPass || it.gainDb != 0.0 }

/**
 * True when [profile] has bands, all bands (enabled and disabled) are finite, every enabled band has positive
 * frequency/Q and zero gain (no pass filter), effective preamp is strictly 0.0 dB, and writable targets accept it.
 */
internal fun isAcousticallyFlat(profile: Profile, target: DeviceTarget): Boolean {
    if (profile.bands.isEmpty()) return false
    if (profile.bands.any { !it.freqHz.isFinite() || !it.gainDb.isFinite() || !it.q.isFinite() }) return false
    val enabled = profile.bands.filter { it.enabled }
    if (enabled.any { it.freqHz <= 0.0 || it.q <= 0.0 } || hasActiveEqBand(enabled)) {
        return false
    }
    val preamp = runCatching { profile.effectivePreampDb(target.shelfForm) }.getOrNull() ?: return false
    if (!preamp.isFinite() || preamp != 0.0) return false
    return target.eqReadOnly || target.issues(profile).isEmpty()
}

/**
 * A write plus its read-back: verified = every register (freq, Q, gain, type x every device slot + preamp) as
 * written; on the Protocol Max and the TRN the bulk slot byte as well; on the KA15 the complete native USER slot state.
 * A verified KA15 write can still carry a note in [mismatches] (the slot name did not read back).
 * The Kiwi Ears Allegro Mini ends at SAVE and drops off the USB bus: its result is [pending] (not verified, no [readBack]) until the controller
 * reads the DAC again after it is back and [PendingSave.verify] has compared that read. The Dawn Pro 2 reports in [previousIndex] the EQ index
 * it was on before the write switched it to HeadphonesShape PEQ's bank (null = it was already there).
 */
data class WriteResult(
    val verified: Boolean,
    val mismatches: List<String>,
    val writeMs: Long,
    val readBackMs: Long,
    val readBack: DacSnapshot?,
    val pending: PendingSave? = null,
    val previousIndex: Int? = null,
)

/** What proves a write that ended at SAVE: [verify] gets the first read of the DAC after it is back and returns what differs from what was written (empty = verified). */
class PendingSave(
    /** Run once, with the DAC back on the bus, before the read that proves the write (the DUSK-SP: the RAM select of the Custom EQ, since the cable restarts onto preset 1); null = nothing. */
    val afterReturn: (suspend (DacHandle) -> Unit)? = null,
    val verify: (DacSnapshot) -> List<String>,
)

/**
 * Operations on the supported DACs (Protocol Micro, Protocol Max, TRN Black Pearl, FiiO KA15). Each one opens the HID interface, does its reports on the single
 * USB thread and releases the interface again. Writes happen only when the user asks (debug buttons).
 * [guardFor] (KA15) throws once the DAC session the operation started on has ended; [audioKeepAlive] keeps the
 * KA15's USB audio stream running for the whole HID session (it answers HID only while audio streams).
 */
class DacClient(private val manager: UsbManager, private val guardFor: (DacHandle) -> (() -> Unit) = { {} },
    private val audioKeepAlive: (UsbDevice) -> AutoCloseable? = { null },
    /** The MAX VOLUME a DAC is sent with now ([DeviceTarget.takesVolumeTrim]; 0 for every other DAC): what a send adds under the profile's preamp and what a read takes back out. */
    private val trimFor: (DeviceTarget) -> Int = { 0 },
    /** The Bluetooth path of the Beta (the RETRO NANO over GAIA): answers every [DacHandle] that has [DacHandle.bluetooth]; null in a build that offers none. */
    private val bluetooth: BtClient? = null) {
    private val executor = Executors.newSingleThreadExecutor { Thread(it, "hs-usb") }
    private val usb = executor.asCoroutineDispatcher()

    fun shutdown() { executor.shutdown(); bluetooth?.shutdown() }

    /** [postGuard]: false for a write that ends at a SAVE the DAC leaves the bus on (the JA11): the session guard after the block would throw "DAC SESSION CHANGED" for the detach that is expected there. */
    private suspend fun <T> withDevice(device: DacHandle, postGuard: Boolean = true, block: (HidIo) -> T): T = hidLock.withLock {
        if (target(device).fosi != null) waitForFosiBoot(device)
        // Review builds only (`--es simulate`): a simulated DAC has no USB; nothing below it runs for it.
        device.simulated?.let { open -> return@withLock withContext(usb) { open(guardFor(device)).use(block) } }
        if (device.bluetooth != null) throw IOException("${device.target.caps.name} is controlled over Bluetooth: no USB operation") // every Bluetooth operation has its own method below
        val dev = requireNotNull(device.usb)
        val fiio = target(device).fiio ?: return@withLock withContext(usb) { HidTransport.open(manager, dev).use(block) }
        val guard = guardFor(device)
        withContext(usb) {
            guard()
            val stream = if (fiio.needsAudioStream) audioKeepAlive(dev) else null
            try { HidTransport.open(manager, dev, guard).use(block).also { if (postGuard) guard() } } finally { stream?.close() }
        }
    }

    /**
     * The Fosi Audio DS3 answers for a moment after it powers up with its defaults (preset 0 JAZZ, EQ off) and only then loads the slot and the EQ switch it stored: on
     * the Pixel 9 Pro (dac-lab run 2026-12-11-fosi-audio-ds3-22-phone) a read 0.11-0.16 s after the attach showed JAZZ and EQ off while the unit played Custom1 with EQ
     * on, and one 23 ms later already Custom1; on the Mac it answered the defaults for 0.81 s from its appearance on USB (run 2026-12-11-fosi-audio-ds3-23-mac-boot). So the first HID session after an attach starts [FOSI_BOOT_MS] after this client first saw the unit. The time is kept per
     * [DacHandle.key] and dropped at every DAC attach ([onDacAttached]): a phone that turns its USB host off when the port is empty gives the unit the same address, and so
     * the same key, at the next plug-in. A wait only: no frame is added, so the proven logs stay as they are.
     */
    private suspend fun waitForFosiBoot(device: DacHandle) {
        val now = SystemClock.elapsedRealtime()
        val seen = fosiFirstSeen.getOrPut(device.key) { now }
        val wait = FOSI_BOOT_MS - (now - seen)
        if (wait > 0L) {
            UsbLog.line("DS3: waiting $wait ms after the plug-in before the first read (the unit loads its stored slot and EQ switch after it starts)")
            delay(wait)
        }
    }

    /** A DAC was attached (the USB broadcast): the next DS3 session waits [FOSI_BOOT_MS] from its first sight again ([waitForFosiBoot]). */
    fun onDacAttached() = fosiFirstSeen.clear()

    /** When this client first saw each Fosi attach ([DacHandle.key]); see [waitForFosiBoot]. Written by the HID sessions and cleared by the attach broadcast. */
    private val fosiFirstSeen = java.util.concurrent.ConcurrentHashMap<String, Long>()

    companion object {
        /** How long after the first sight of a new DS3 attach its first HID session waits ([waitForFosiBoot]); the unit needed 0.81 s from its appearance on the Mac's USB and about 0.15 s from the Pixel's attach broadcast. */
        private const val FOSI_BOOT_MS = 1500L

        /** One HID session at a time in the whole app. A recreated Activity (the relaunch after an update, a theme change) has a
         * second DacClient for a moment, and a second session claiming the interface breaks the first ("Short native output report"). */
        private val hidLock = Mutex()

        /**
         * Runs [block] while it holds the app-wide HID lock, so it never claims an interface while a DAC session of [DacClient] has it ([ChipCheck] of REPORT THIS DAC, which may look at a
         * unit HeadphonesShape PEQ also drives). Waits at most [waitMs] for the lock; null = the lock stayed busy and [block] did not run.
         */
        suspend fun <T> withHidLock(waitMs: Long, block: suspend () -> T): T? {
            var acquired = false
            try {
                if (withTimeoutOrNull(waitMs) { hidLock.lock(); acquired = true } == null) return null
                return block()
            } finally {
                // The timeout can win after lock() returns but before withTimeoutOrNull returns.
                if (acquired) hidLock.unlock()
            }
        }
    }

    private fun target(device: DacHandle): DeviceTarget = device.target

    private fun protocol(device: DacHandle): DeviceProtocol =
        target(device).walkplay ?: throw IOException("WalkPlay-only operation unavailable on ${target(device).caps.name}")

    private fun nativeSession(device: DacHandle, t: HidIo, target: DeviceTarget) = NativeSession(target, object : NativePort {
        /** SnowSky Melody and Tiny A: their own bounded request boundary with input cleanup (see FiioMelodyExchange). */
        private val melody = if (device.simulated == null && FiioMelodyExchange.appliesTo(target.fiio)) FiioMelodyExchange(
            t.nativePayloadSize(requireNotNull(target.fiio).reportId, NativeHidReports.Kind.INPUT),
            { t.checkSession() }, { SystemClock.elapsedRealtime() },
            { id, payload -> t.sendNative(id, NativeHidReports.Kind.OUTPUT, payload) }, { t.receive(it) },
            FiioMelodyExchange.name(requireNotNull(target.fiio))) else null
        override val deviceKey = device.key
        override fun guard() = t.checkSession()
        override fun pause(ms: Long) { t.checkSession(); Thread.sleep(ms); t.checkSession() }
        override fun send(id: Int, kind: NativeHidReports.Kind, payload: ByteArray) = t.sendNative(id, kind, payload)
        override fun request(id: Int, payload: ByteArray, matches: (ByteArray) -> Boolean) =
            melody?.request(id, payload, matches) ?: t.requestNative(id, payload, matches)
    })

    private fun nativeSnapshot(target: DeviceTarget, state: NativeState, ms: Long) =
        DacSnapshot("native", state.slot, emptyList(), null, ms, protocol = null, nativeState = state, target = target)

    suspend fun readDevice(device: DacHandle): DacSnapshot = bluetooth?.takeIf { device.bluetooth != null }?.read(device) ?: withDevice(device) { t ->
        val target = target(device)
        if (target.walkplay != null) readWalkPlay(device, t, target) else if (target.fiio == null) readFamily(device, t, target) else {
            val start = SystemClock.elapsedRealtime()
            val state = nativeSession(device, t, target).read(); t.checkSession()
            val ms = SystemClock.elapsedRealtime() - start
            UsbLog.line("read: ${target.caps.name}, slot ${state.slot}, preamp ${state.preamp} dB, $ms ms")
            nativeSnapshot(target, state, ms)
        }
    }

    /**
     * Reads every readable setting of the DAC's DAC Settings list, read-only. One reader per device family: the FiiO/SnowSky frame session
     * today; a WalkPlay reader (report 0x4B) and a standard USB Audio Class reader would join here, and the caller never needs to know which.
     * Every TX and RX goes to the USB log with the setting id.
     */
    suspend fun readSettings(device: DacHandle): List<SettingReading> = withDevice(device) { t ->
        val target = target(device)
        require(target.settings.isNotEmpty()) { "${target.caps.name} has no settings list" }
        val start = SystemClock.elapsedRealtime()
        // WalkPlay (report 0x4B): the rows the page offers, each asked the way the vendor's tool asks; the Dawn Pro 2 and the Allegro Mini fill their rows from the connect read ([FamilyState.readings]).
        target.walkplayProfile?.let { profile ->
            val r = WalkPlaySession(profile, WalkPlayPort(t, device)).readSettings(target.settings).map { SettingReading(it.id, it.value, null) }
            t.checkSession()
            UsbLog.line("settings: ${target.caps.name}, ${r.count { it.value != null }}/${r.size} answered, ${SystemClock.elapsedRealtime() - start} ms")
            return@withDevice r
        }
        if (target.fiio == null) throw IOException("No settings reader for ${target.caps.name} yet")
        val r = nativeSession(device, t, target).readSettings(UsbLog::line); t.checkSession()
        UsbLog.line("settings: ${target.caps.name}, ${r.count { it.value != null }}/${r.size} answered, ${SystemClock.elapsedRealtime() - start} ms")
        r
    }

    /** Reads one live setting value on a FiiO/SnowSky DAC (used to get current hardware volume before A/B bypass). */
    suspend fun readSetting(device: DacHandle, id: String): Int? = withDevice(device) { t ->
        val target = target(device)
        if (target.fiio == null) return@withDevice null
        nativeSession(device, t, target).readSetting(id, UsbLog::line).also { t.checkSession() }
    }

    /** Reads the live hardware volume on a Fosi Audio DS3 before A/B bypass. */
    suspend fun readFosiVolume(device: DacHandle): Int? = withDevice(device) { t ->
        val target = target(device)
        val model = target.fosi ?: return@withDevice null
        FosiSession(model, familyPort(t, device, target), simulated = device.simulated != null).read().settings.volume.also { t.checkSession() }
    }

    /**
     * Sets one setting of a FiiO/SnowSky DAC and reads it back ([NativeSession.writeSetting]): the SET, its echo, the model's gap, the same command
     * read. The caller (the controller) lets it through only for a setting with writeVerified. KA15: inside the audio keep-alive of [withDevice].
     */
    suspend fun writeSetting(device: DacHandle, id: String, value: Int): SettingWriteOutcome = withDevice(device) { t ->
        val target = target(device)
        if (target.usbWritesOff) throw IOException(target.readOnlyIssue) // found under an identity its record never writes (the JIEZI in UAC 1.0): refused before any frame
        if (target.fiio == null || target.settings.isEmpty()) throw IOException("No settings writer for ${target.caps.name}")
        nativeSession(device, t, target).writeSetting(id, value, UsbLog::line).also { t.checkSession() }
    }

    /**
     * Sets one setting of a WalkPlay DAC (TRN: DAC filter, work mode, mic; Micro and Echo-A: mic) and reads it back ([WalkPlaySession.writeSetting]). The caller (the controller)
     * lets it through only for a row the gate opened ([DacSetting.writeEnabled]); it is checked here again, so a row that is read only for the app (the gain mode, the balance)
     * or that no release has proven cannot reach a frame. The vendor's flash save (`01 01 00`) follows a mic write only, as in its tool, on a Max too (without it the Max loses the mic value over a replug; the guard lets `01 01 00` through there only as that save). A Space II volume write gets its own save (`01 04`) inside the session.
     */
    suspend fun writeWalkPlaySetting(device: DacHandle, id: String, value: Int): SettingWriteOutcome = withDevice(device) { t ->
        val target = target(device)
        if (target.usbWritesOff) throw IOException(target.readOnlyIssue)
        val profile = target.walkplayProfile ?: throw IOException("No WalkPlay settings writer for ${target.caps.name}")
        val row = target.settings.firstOrNull { it.id == id }?.takeIf { it.writeEnabled } ?: throw IOException("${target.caps.name}: \"$id\" is not written by the app")
        UsbLog.line("write: ${target.caps.name} ${row.label} -> $value")
        val r = WalkPlaySession(profile, WalkPlayPort(t, device)).writeSetting(id, value, explicitHold = true, save = id == WalkPlaySettings.MIC)
        t.checkSession()
        UsbLog.line("settings write: ${if (r.verified) "VERIFIED" else r.reason}")
        when {
            r.verified -> SettingWriteOutcome.Verified
            r.readback != null -> SettingWriteOutcome.Mismatch(r.readback!!)
            else -> SettingWriteOutcome.NoReply
        }
    }

    /**
     * Allegro Mini: the EQ switch (register 0x24) and SAVE, the bands untouched ([KtMicroSession.writeSwitch]). The DAC leaves the USB bus after SAVE, so the
     * result is pending: the controller verifies it with the first read after the DAC is back. Nothing else of the Allegro is ever written from here.
     */
    suspend fun writeEqSwitch(device: DacHandle, on: Boolean): WriteResult = withDevice(device) { t ->
        val target = target(device)
        val model = target.ktMicro ?: throw IOException("No EQ switch writer for ${target.caps.name}")
        if (target.added != null && target.readOnly) throw IOException(target.readOnlyIssue) // an added KT unit whose design rate nothing settles is only read
        val start = SystemClock.elapsedRealtime()
        val session = KtMicroSession(model, WalkPlayPort(t, device))
        UsbLog.line("write: ${target.caps.name} EQ switch -> ${if (on) "ON" else "OFF"}")
        session.writeSwitch(on, explicitHold = true)
        savePending(session, start)
    }

    /**
     * Allegro Mini: the Global Gain (register 0x3B, step 1-15, never 0) and SAVE, the bands and the EQ switch untouched ([KtMicroSession.writeGlobalGain]). The DAC leaves
     * the USB bus after SAVE, so the result is pending: the first read after it is back (0x3B is part of that read) must show the written step. The row that calls this
     * stays off ([io.github.tom3k5.headphonesshapepeq.core.native.DacSetting.writeVerified] false) until the PC bench has proven the frame on the unit.
     */
    suspend fun writeAllegroGlobalGain(device: DacHandle, step: Int): WriteResult = withDevice(device) { t ->
        val target = target(device)
        val model = target.ktMicro ?: throw IOException("No Global Gain writer for ${target.caps.name}")
        if (target.added != null && target.readOnly) throw IOException(target.readOnlyIssue) // an added KT unit whose design rate nothing settles is only read
        val start = SystemClock.elapsedRealtime()
        val session = KtMicroSession(model, WalkPlayPort(t, device))
        UsbLog.line("write: ${target.caps.name} Global Gain -> step $step (${KtMicroCodec.globalGainDb(step)} dB)")
        session.writeGlobalGain(step, explicitHold = true)
        savePending(session, start)
    }

    /**
     * Dawn Pro 2: one gain, Pre Gain (0x23) or Global Gain (0x03), in dB on the 0.1 dB grid ([MoondropSession.writeGain]): the one gain frame, never a band, never `01 04 00`,
     * read back in the same session with the same index and bands. Not saved to flash ([MoondropSession.writeGain] `persist` false, as the manufacturer's own apply flow
     * passes it); whether a gain survives a power cycle is for the bench to prove. The row that calls this stays off until the PC bench has proven the frame.
     */
    suspend fun writeDawnGain(device: DacHandle, register: MoondropCodec.GainRegister, db: Double): WriteResult = withDevice(device) { t ->
        val target = target(device)
        val model = target.moondrop ?: throw IOException("No gain writer for ${target.caps.name}")
        val start = SystemClock.elapsedRealtime()
        val session = MoondropSession(model, WalkPlayPort(t, device))
        UsbLog.line("write: ${target.caps.name} ${register.what} -> $db dB")
        val r = session.writeGain(register, db, explicitHold = true, persist = false)
        t.checkSession()
        val back = requireNotNull(r.readback)
        val ms = SystemClock.elapsedRealtime() - start
        UsbLog.line("write: ${if (r.verified) "VERIFIED" else "MISMATCH"}${r.reason?.let { ", $it" }.orEmpty()}, $ms ms")
        WriteResult(r.verified, listOfNotNull(r.reason), ms, 0, familySnapshot(target, FamilyState.Dawn(model, back), 0))
    }

    /** MOONDROP Position: writes discrete microphone gain step (0..6 -> `01 02 02 lo hi`) and verifies via read-back (`80 02 00`). */
    suspend fun writePositionMicGain(device: DacHandle, step: Int): WriteResult = withDevice(device) { t ->
        val target = target(device)
        val model = target.moondrop ?: throw IOException("No mic gain writer for ${target.caps.name}")
        val start = SystemClock.elapsedRealtime()
        val session = MoondropSession(model, WalkPlayPort(t, device))
        UsbLog.line("write: ${target.caps.name} Mic Gain -> step $step")
        val r = session.writePositionMicGain(step, explicitHold = true)
        t.checkSession()
        val back = requireNotNull(r.readback)
        val ms = SystemClock.elapsedRealtime() - start
        UsbLog.line("write: ${if (r.verified) "VERIFIED" else "MISMATCH"}${r.reason?.let { ", $it" }.orEmpty()}, $ms ms")
        WriteResult(r.verified, listOfNotNull(r.reason), ms, 0, familySnapshot(target, FamilyState.Dawn(model, back), 0))
    }

    // ---- factory reset (SnowSky Melody and Tiny A, FiiO KA15): the three calls of the controller's flow ---------------------------------------------------------------

    /** Every USER slot (name and registers) and every readable setting, read only ([NativeSession.captureForReset]): the backup before the reset, and the read after it. */
    suspend fun captureForReset(device: DacHandle, takenAtMs: Long): FiioResetBackup = withDevice(device) { t ->
        val target = target(device)
        if (!FiioReset.inApp(target.fiio)) throw IOException("${target.caps.name} has no factory reset")
        UsbLog.line("reset: reading ${target.caps.name} (USER slots, names, settings)")
        nativeSession(device, t, target).captureForReset(true, takenAtMs, UsbLog::line).also { t.checkSession() }
    }

    /**
     * Sends the reset frame (`aa 0a 00 SEQ 21 01 00 CRC ee`, from [ticket] only) and nothing else. The DAC may restart: no answer, a late answer, or a session
     * that ends after the frame went out are [FiioResetSent] notes, never an error; a failure before the frame went out is thrown.
     */
    suspend fun factoryReset(device: DacHandle, ticket: FiioResetTicket): FiioResetSent {
        var sent: FiioResetSent? = null
        try {
            withDevice(device) { t ->
                val target = target(device)
                if (target.usbWritesOff) throw IOException(target.readOnlyIssue) // found under an identity its record never writes (the JIEZI in UAC 1.0): refused before any frame
                if (!FiioReset.inApp(target.fiio)) throw IOException("${target.caps.name} has no factory reset")
                UsbLog.line("reset: sending the factory reset to ${target.caps.name}")
                sent = nativeSession(device, t, target).factoryReset(ticket, UsbLog::line)
            }
        } catch (e: IOException) {
            // The session guard after the block throws when the DAC re-enumerated: the frame has gone out, which [sent] says.
            UsbLog.line("reset: ${e.message}")
            return sent ?: throw e
        }
        return requireNotNull(sent)
    }

    /** Writes [backup] back ([NativeSession.restoreAfterReset]): the slots, names, settings and the slot the DAC was on, one line each. */
    suspend fun restoreAfterReset(device: DacHandle, backup: FiioResetBackup): FiioRestoreResult = withDevice(device) { t ->
        val target = target(device)
        if (target.usbWritesOff) throw IOException(target.readOnlyIssue) // found under an identity its record never writes (the JIEZI in UAC 1.0): refused before any frame
        if (!FiioReset.inApp(target.fiio)) throw IOException("${target.caps.name} has no factory reset")
        UsbLog.line("reset: writing the saved copy back to ${target.caps.name}")
        nativeSession(device, t, target).restoreAfterReset(backup, UsbLog::line).also { t.checkSession() }
    }

    // ---- factory reset (WalkPlay: Protocol Micro, Echo-A, TRN): the same three calls ---------------------------------------------------------------------------

    private fun resettable(target: DeviceTarget): WalkPlayProfile =
        target.walkplayProfile?.takeIf { WalkPlayReset.enabled(it) } ?: throw IOException("${target.caps.name} has no factory reset")

    /** Every band, the preamp, the slot byte and every readable setting, read only ([WalkPlaySession.captureForReset]): the backup before the reset, and the read after it. */
    suspend fun captureWalkPlayForReset(device: DacHandle, takenAtMs: Long): WalkPlayResetBackup = withDevice(device) { t ->
        val target = target(device)
        val profile = resettable(target)
        UsbLog.line("reset: reading ${target.caps.name} (bands, preamp, settings)")
        WalkPlaySession(profile, WalkPlayPort(t, device)).captureForReset(true, takenAtMs).also { t.checkSession() }
    }

    /**
     * Sends the reset sequence ([WalkPlayReset.sequence], from [ticket] only). The DAC may restart: a session that ends after the first frame is a [WalkPlayResetSent] note,
     * never an error; a failure before the first frame is thrown.
     */
    suspend fun walkPlayFactoryReset(device: DacHandle, ticket: WalkPlayResetTicket): WalkPlayResetSent {
        var sent: WalkPlayResetSent? = null
        try {
            withDevice(device) { t ->
                val target = target(device)
                if (target.usbWritesOff) throw IOException(target.readOnlyIssue)
                val profile = resettable(target)
                UsbLog.line("reset: sending the factory reset to ${target.caps.name}")
                sent = WalkPlaySession(profile, WalkPlayPort(t, device)).factoryReset(ticket, UsbLog::line)
            }
        } catch (e: IOException) {
            UsbLog.line("reset: ${e.message}")
            return sent ?: throw e
        }
        return requireNotNull(sent)
    }

    /** Writes [backup] back ([WalkPlaySession.restoreAfterReset]): bands and preamp through the ordinary write, then the settings the app writes (the gain mode and the balance are read only here). */
    suspend fun restoreWalkPlayAfterReset(device: DacHandle, backup: WalkPlayResetBackup): WalkPlayRestoreResult = withDevice(device) { t ->
        val target = target(device)
        if (target.usbWritesOff) throw IOException(target.readOnlyIssue)
        val profile = resettable(target)
        UsbLog.line("reset: writing the saved copy back to ${target.caps.name}")
        WalkPlaySession(profile, WalkPlayPort(t, device)).restoreAfterReset(backup, target.settings, UsbLog::line).also { t.checkSession() }
    }

    /**
     * Dawn Pro 2: back to the EQ index [index] the DAC was on before HeadphonesShape PEQ's send switched it to HeadphonesShape PEQ's bank. An explicit user action; the index is saved
     * (`01 01 00`) so the DAC is on it after a power cycle too. Returns the index one read confirms; the caller compares it with [index].
     */
    suspend fun returnToIndex(device: DacHandle, index: Int): Int = withDevice(device) { t ->
        val target = target(device)
        val model = target.moondrop ?: throw IOException("No EQ index on ${target.caps.name}")
        UsbLog.line("switch: ${target.caps.name} back to EQ index $index")
        MoondropSession(model, WalkPlayPort(t, device)).selectIndex(index, explicitUserAction = true).also { t.checkSession(); UsbLog.line("switch: EQ index $it confirmed") }
    }

    /**
     * Switches a Moondrop gen-2 DAC's EQ index (`01 0F <slot>` / `01 0F 01 <slot>`) from the DAC Settings row.
     *
     * On MOONDROP Position, switching `7 -> 0` activates factory `0 Default`, while switching `0 -> 7` via `0x0F` alone
     * leaves the live DSP unlatched until the Custom EQ bands, commit (`0x0A`), pre-gain (`0x23`), and save (`0x01`) are applied
     * (same hardware effect as HOLD TO SEND on the Tune tab). When switching to slot 7 on Position, this re-applies slot 7's
     * stored EQ (or the last slot-7 backup captured before leaving slot 7, or [fallbackProfile]) via [MoondropSession.write].
     */
    suspend fun selectDawnEqIndex(
        device: DacHandle,
        optionOrSlot: Int,
        context: Context? = null,
        fallbackProfile: Profile? = null,
        persist: Boolean = true,
        defaultPreGainDb: Double? = 0.0,
        explicitSlot7: Pair<List<MoondropCodec.BandWrite>, Double?>? = null,
    ): WriteResult = withDevice(device) { t ->
        val target = target(device)
        val model = target.moondrop ?: throw IOException("No EQ index on ${target.caps.name}")
        val slot = if (model.isPosition) {
            io.github.tom3k5.headphonesshapepeq.core.native.FamilySettings.positionSlotForOption(optionOrSlot)
                ?: throw IOException("Unsupported EQ option $optionOrSlot on ${target.caps.name}")
        } else {
            optionOrSlot
        }
        val start = SystemClock.elapsedRealtime()
        val session = MoondropSession(model, WalkPlayPort(t, device))

        if (model.isPosition && slot == 0) {
            val before = runCatching { session.read(withPreGain = true) }.getOrNull()
            if (before != null && before.activeIndex == model.writableIndex && MoondropCodec.hasActiveEq(before.bands)) {
                saveSlot7Cache(context, before.bands.map(MoondropCodec::bandWriteFromRaw), before.preGain?.db)
            }
            UsbLog.line("switch: ${target.caps.name} -> EQ index 0${if (!persist) " (RAM)" else ""}")
            val confirmed = session.selectIndex(0, explicitUserAction = true, persist = persist)
            var preGainMismatch: String? = null
            val safePre = defaultPreGainDb?.coerceIn(model.preGainMinDb, model.preGainMaxDb)
            if (confirmed == 0 && safePre != null) {
                // PRE_GAIN (0x23) is shared across slots 0 and 7 on Position FW 0.5; write and verify it for slot 0.
                val wantRaw = MoondropCodec.gainRawQ8(model, MoondropCodec.GainRegister.PRE, safePre)
                var wr = runCatching { session.writeGain(MoondropCodec.GainRegister.PRE, safePre, explicitHold = true, persist = false) }.getOrNull()
                if (wr?.verified != true) {
                    UsbLog.line("switch: Position slot 0 PRE_GAIN $safePre dB retry (${wr?.reason ?: "write failed"})")
                    wr = runCatching { session.writeGain(MoondropCodec.GainRegister.PRE, safePre, explicitHold = true, persist = false) }.getOrNull()
                }
                val readRaw = wr?.readback?.preGain?.rawQ8
                if (wr?.verified != true && (readRaw == null || !MoondropCodec.preGainMatches(model, wantRaw, readRaw))) {
                    preGainMismatch = "PRE GAIN $safePre dB not confirmed (${wr?.reason ?: "read ${readRaw ?: "none"}"})"
                }
            }
            val back = session.read(withPreGain = true)
            t.checkSession()
            val ms = SystemClock.elapsedRealtime() - start
            val finalPreRaw = back.preGain?.rawQ8
            val wantPreRaw = safePre?.let { MoondropCodec.gainRawQ8(model, MoondropCodec.GainRegister.PRE, it) }
            val preOk = wantPreRaw == null || (finalPreRaw != null && MoondropCodec.preGainMatches(model, wantPreRaw, finalPreRaw))
            val ok = confirmed == 0 && back.activeIndex == 0 && preGainMismatch == null && preOk
            val reason = when {
                confirmed != 0 || back.activeIndex != 0 -> "the DAC reports EQ index ${back.activeIndex}, not 0"
                preGainMismatch != null -> preGainMismatch
                !preOk -> "the DAC reports PRE GAIN ${back.preGain?.db ?: "none"} dB, not $safePre dB"
                else -> null
            }
            UsbLog.line("switch: EQ index 0 confirmed $confirmed (read ${back.activeIndex}, pre ${back.preGain?.db ?: "n/a"} dB, ok=$ok), $ms ms")
            return@withDevice WriteResult(ok, listOfNotNull(reason), ms, 0, familySnapshot(target, FamilyState.Dawn(model, back), 0))
        }

        if (model.isPosition && slot == model.writableIndex) {
            UsbLog.line("switch: ${target.caps.name} -> EQ index $slot (re-latch Custom EQ${if (!persist) ", RAM" else ""})")
            val cachedOrExplicit = explicitSlot7 ?: loadSlot7Cache(context)
            val toApply: Pair<List<MoondropCodec.BandWrite>, Double?>? = if (cachedOrExplicit != null) {
                cachedOrExplicit
            } else {
                val at0 = runCatching { session.read(withPreGain = true) }.getOrNull()
                session.selectIndex(slot, explicitUserAction = true, persist = false)
                val at7 = session.read(withPreGain = true)
                at7.bands.takeIf { MoondropCodec.hasActiveEq(it) && it != at0?.bands }
                    ?.let { it.map(MoondropCodec::bandWriteFromRaw) to at7.preGain?.db }
                    ?: fallbackProfile?.let { p ->
                        val planned = runCatching { MoondropCodec.planFor(model, p.bands, p.effectivePreampDb(model.shelfForm)) }.getOrNull()
                        planned?.takeIf { it.issues.isEmpty() }?.let { it.bands to it.preGainDb }
                    }
            }
            if (toApply != null) {
                val safePreGain = toApply.second?.coerceIn(model.preGainMinDb, model.preGainMaxDb)
                val r = session.write(toApply.first, safePreGain, explicitHold = true, persist = persist)
                t.checkSession()
                val back = requireNotNull(r.readback)
                if (persist && r.verified && back.activeIndex == slot) {
                    saveSlot7Cache(context, toApply.first, safePreGain)
                }
                val ms = SystemClock.elapsedRealtime() - start
                val ok = r.verified && back.activeIndex == slot
                val reasons = buildList {
                    r.reason?.let(::add)
                    if (back.activeIndex != slot) add("the DAC reports EQ index ${back.activeIndex}, not $slot")
                }
                UsbLog.line("switch: EQ index $slot re-applied (${if (ok) "VERIFIED" else "MISMATCH"}), $ms ms")
                return@withDevice WriteResult(ok, reasons, ms, 0, familySnapshot(target, FamilyState.Dawn(model, back), 0))
            }
            val savedConfirmed = session.selectIndex(slot, explicitUserAction = true, persist = persist)
            val back = session.read(withPreGain = true)
            t.checkSession()
            val ms = SystemClock.elapsedRealtime() - start
            val ok = savedConfirmed == slot && back.activeIndex == slot
            val reason = if (ok) null else "the DAC reports EQ index ${back.activeIndex}, not $slot"
            return@withDevice WriteResult(ok, listOfNotNull(reason), ms, 0, familySnapshot(target, FamilyState.Dawn(model, back), 0))
        }

        UsbLog.line("switch: ${target.caps.name} -> EQ index $slot")
        val confirmed = session.selectIndex(slot, explicitUserAction = true, persist = persist)
        val back = session.read(withPreGain = true)
        t.checkSession()
        val ms = SystemClock.elapsedRealtime() - start
        val ok = confirmed == slot && back.activeIndex == slot
        val reason = if (ok) null else "the DAC reports EQ index ${back.activeIndex}, not $slot"
        UsbLog.line("switch: EQ index $slot confirmed $confirmed (read ${back.activeIndex}), $ms ms")
        WriteResult(ok, listOfNotNull(reason), ms, 0, familySnapshot(target, FamilyState.Dawn(model, back), 0))
    }

    @Volatile
    private var cachedSlot7: Pair<List<MoondropCodec.BandWrite>, Double?>? = null
    private val slot7Lock = Any()
    private val slot7IoScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun cacheSlot7FromSnapshot(context: Context?, state: FamilyState?) {
        val dawn = state as? FamilyState.Dawn ?: return
        if (!dawn.model.isPosition || dawn.snapshot.activeIndex != dawn.model.writableIndex) return
        if (MoondropCodec.hasActiveEq(dawn.snapshot.bands)) {
            saveSlot7Cache(context, dawn.snapshot.bands.map(MoondropCodec::bandWriteFromRaw), dawn.snapshot.preGain?.db)
        } else {
            cachedSlot7?.let { saveSlot7Cache(context, it.first, it.second) }
        }
    }

    private fun saveSlot7Cache(context: Context?, bands: List<MoondropCodec.BandWrite>, preGainDb: Double?) {
        cachedSlot7 = bands to preGainDb
        val app = context?.applicationContext ?: return
        val onMain = runCatching { Looper.myLooper() == Looper.getMainLooper() }.getOrDefault(false)
        if (onMain) {
            slot7IoScope.launch { persistSlot7Cache(app) }
        } else {
            persistSlot7Cache(app)
        }
    }

    private fun persistSlot7Cache(app: Context) {
        synchronized(slot7Lock) {
            val (bands, preGainDb) = cachedSlot7 ?: return
            val _ = runCatching {
                val arr = JSONArray()
                bands.forEach { b ->
                    arr.put(JSONObject().apply {
                        put("i", b.index)
                        put("f", b.frequencyHz)
                        put("q", b.qQ8)
                        put("g", b.gainQ8)
                        put("t", b.nativeType)
                        put("c", android.util.Base64.encodeToString(b.coefficients, android.util.Base64.NO_WRAP))
                    })
                }
                val root = JSONObject().apply {
                    put("bands", arr)
                    if (preGainDb != null) put("pre", preGainDb)
                }.toString()
                app.getSharedPreferences("moondrop_position_slot7", Context.MODE_PRIVATE)
                    .edit { putString("custom_eq_v2", root) }
            }
        }
    }

    private fun loadSlot7Cache(context: Context?): Pair<List<MoondropCodec.BandWrite>, Double?>? {
        cachedSlot7?.let { return it }
        val app = context?.applicationContext ?: return null
        if (runCatching { Looper.myLooper() == Looper.getMainLooper() }.getOrDefault(false)) return null
        return synchronized(slot7Lock) {
            cachedSlot7?.let { return@synchronized it }
            val raw = app.getSharedPreferences("moondrop_position_slot7", Context.MODE_PRIVATE)
                .getString("custom_eq_v2", null) ?: return@synchronized null
            runCatching {
                val root = JSONObject(raw)
                val arr = root.getJSONArray("bands")
                val bands = ArrayList<MoondropCodec.BandWrite>(arr.length())
                for (k in 0 until arr.length()) {
                    val o = arr.getJSONObject(k)
                    bands += MoondropCodec.BandWrite(
                        index = o.getInt("i"),
                        frequencyHz = o.getInt("f"),
                        qQ8 = o.getInt("q"),
                        gainQ8 = o.getInt("g"),
                        nativeType = o.getInt("t"),
                        coefficients = android.util.Base64.decode(o.getString("c"), android.util.Base64.DEFAULT),
                    )
                }
                val pre = if (root.has("pre")) root.getDouble("pre") else null
                (bands to pre).also { cachedSlot7 = it }
            }.getOrNull()
        }
    }

    /** The write self-test (review builds, [NativeSession.writeTest]): every TX and RX and the result line go to [sink]. */
    suspend fun writeTest(device: DacHandle, id: String, to: Int?, sink: (String) -> Unit): WriteTestResult = withDevice(device) { t ->
        val target = target(device)
        if (target.fiio == null || target.settings.isEmpty()) throw IOException("No settings writer for ${target.caps.name}")
        nativeSession(device, t, target).writeTest(id, to, sink).also { t.checkSession() }
    }

    /**
     * The DAC probe (review builds): every read HeadphonesShape PEQ is allowed to make on the attached DAC, logged through [sink] by [ProbeReport]. Layer 1
     * (FiiO frames) or 2 (WalkPlay reports) through the usual HID session and the app-wide lock; layer 3 (USB Audio Class descriptors and GET
     * requests) on a connection that claims nothing. If another app holds the HID interface the probe says `busy` and skips layers 1 and 2: it
     * never forces. Writes nothing; a no-reply or a refused request is a result, not a failure.
     */
    suspend fun probe(device: DacHandle, label: String, sink: (String) -> Unit) {
        val target = target(device)
        val usbDevice = requireNotNull(device.usb) { "A simulated DAC has no USB descriptors to probe" }
        val report = ProbeReport(label, target.caps.name, sink) { SystemClock.elapsedRealtime() }
        report.note("info", "vid %04x pid %04x ${if (target.fiio != null) "FiiO" else if (target.walkplay != null) "WalkPlay" else "1.6 family"}".format(usbDevice.vendorId, usbDevice.productId))
        val fiio = target.fiio
        val gap = fiio?.let { ProbePlan.fiioGapMs(it) }
        if (fiio != null && gap == null) report.note("fiio", "skipped: FiiO Control drives ${fiio.productName} with a different protocol (24-bit command IDs)")
        else if (fiio == null && target.walkplay == null) report.note("hid", "skipped: ${target.caps.name} is read by its own session, the probe asks it nothing")
        else try {
            withDevice(device) { t ->
                if (fiio != null) nativeSession(device, t, target).probeFiio(report, requireNotNull(gap)).also { t.checkSession() }
                else probeWalkPlay(device, t, target, report)
            }
        } catch (e: IOException) {
            val busy = e.message.orEmpty().let { "claimInterface" in it || "No unambiguous" in it || "openDevice failed" in it || "no HID interface" in it }
            report.stopped(if (busy) "${ProbePlan.deviceToken(target.caps.name)} hid busy: ${e.message}" else "${ProbePlan.deviceToken(target.caps.name)} hid err ${e.message}")
        }
        hidLock.withLock { withContext(usb) { UacProbe.run(manager, usbDevice, report) } }
        report.done()
    }

    /** Layer 2: WalkPlay read requests, one at a time, 100 ms apart; a DAC that does not know the command stays silent. The frames and the asking are the session's. */
    private fun probeWalkPlay(device: DacHandle, t: HidIo, target: DeviceTarget, report: ProbeReport) {
        val layer = "walkplay"
        val session = walkPlaySession(device, t, target).first
        ProbePlan.WALKPLAY_COMMANDS.forEachIndexed { i, cmd ->
            if (i > 0) Thread.sleep(100)
            t.checkSession()
            val tx = ProbePlan.walkPlayRead(cmd)
            val name = "0x%02x".format(cmd)
            report.tx(layer, name, UsbLog.hex(tx))
            val rx = session.probeRequest(tx, cmd)
            if (rx != null) report.rx(layer, name, UsbLog.hex(rx)) else report.noReply(layer, name)
        }
    }

    /** A slot HeadphonesShape PEQ already knows: the DAC switches to USER [slot] (nothing is saved) and one query confirms it; returns the slot confirmed. No band is read. */
    suspend fun selectSlot(device: DacHandle, slot: Int): Int = bluetooth?.takeIf { device.bluetooth != null }?.selectSlot(device, slot) ?: withDevice(device) { t ->
        if (device.target.usbWritesOff) throw IOException(device.target.readOnlyIssue)
        val start = SystemClock.elapsedRealtime()
        val confirmed = nativeSession(device, t, target(device)).selectSlot(slot, explicitUserAction = true); t.checkSession()
        UsbLog.line("switch: slot $slot confirmed $confirmed, ${SystemClock.elapsedRealtime() - start} ms")
        confirmed
    }

    /** Hardware A/B bypass for FiiO / SnowSky DACs: switches to the model's Close EQ / bypass slot without modifying any USER slot. */
    suspend fun selectBypassSlot(device: DacHandle): Int = withDevice(device) { t ->
        if (device.target.usbWritesOff) throw IOException(device.target.readOnlyIssue)
        val start = SystemClock.elapsedRealtime()
        val confirmed = nativeSession(device, t, target(device)).selectBypassSlot(explicitUserAction = true); t.checkSession()
        UsbLog.line("switch: bypass slot confirmed $confirmed, ${SystemClock.elapsedRealtime() - start} ms")
        confirmed
    }

    /**
     * A setting whose write makes the DAC leave the USB bus ([io.github.tom3k5.headphonesshapepeq.core.native.DacSetting.reconnectsAfterWrite]: the JA11's in-line mic): the SET and nothing after it. The session ends with the frame (no guard after it,
     * [withDevice] without its post-guard): the controller waits for the DAC to come back and confirms the value with a settings read.
     */
    suspend fun writeSettingThenLeave(device: DacHandle, id: String, value: Int) = withDevice(device, postGuard = false) { t ->
        val target = target(device)
        if (target.usbWritesOff) throw IOException(target.readOnlyIssue) // found under an identity its record never writes (the JIEZI in UAC 1.0): refused before any frame
        target.fosi?.let { model ->
            require(!target.readOnly && target.settings.any { it.id == id && it.reconnectsAfterWrite && it.writeEnabled })
            return@withDevice FosiSession(model, familyPort(t, device, target)).sendSettingThenLeave(id, value, explicitUserAction = true)
        }
        if (target.fiio == null || target.settings.isEmpty()) throw IOException("No settings writer for ${target.caps.name}")
        nativeSession(device, t, target).sendSettingThenLeave(id, value, UsbLog::line)
    }

    /** FiiO switches for a tap or scan. The DS3 only switches on a tap, which also stores the choice. */
    suspend fun readSlot(device: DacHandle, slot: Int): DacSnapshot = bluetooth?.takeIf { device.bluetooth != null }?.readSlot(device, slot) ?: withDevice(device) { t ->
        val target = target(device)
        if (target.usbWritesOff) throw IOException(target.readOnlyIssue)
        val start = SystemClock.elapsedRealtime()
        UsbLog.line("native read: switch to slot $slot")
        target.fosi?.let { model ->
            if (target.readOnly) throw IOException(target.readOnlyIssue)
            val session = FosiSession(model, familyPort(t, device, target), simulated = device.simulated != null)
            val back = session.selectAndRead(slot, explicitUserAction = true)
            t.checkSession()
            return@withDevice familySnapshot(target, FamilyState.Fosi(model, back), SystemClock.elapsedRealtime() - start)
        }
        val state = nativeSession(device, t, target).readSlot(slot, explicitUserAction = true); t.checkSession()
        UsbLog.line("read: ${target.caps.name}, slot ${state.slot}, preamp ${state.preamp} dB")
        nativeSnapshot(target, state, SystemClock.elapsedRealtime() - start)
    }

    /** KA15: renames one USER slot and returns the name read back; the EQ on the DAC is untouched. */
    suspend fun renameSlot(device: DacHandle, slot: Int, name: String): String = withDevice(device) { t ->
        if (target(device).usbWritesOff) throw IOException(target(device).readOnlyIssue) // found under an identity its record never writes (the JIEZI in UAC 1.0): refused before any frame
        UsbLog.line("native rename: slot $slot -> $name")
        nativeSession(device, t, target(device)).renameSlot(slot, name, explicitUserAction = true).also { t.checkSession() }
    }

    /** A/B and RAM audition: only the supplied bands + TEMP_WRITE (+ optional RAM preamp after commit and optional leading mute), through the WalkPlay session. No read-back wait. */
    suspend fun writeTemporaryBands(
        device: DacHandle,
        bands: List<WalkPlay.BandWrite>,
        slot: Int,
        preampDb: Int? = null,
        muteBeforeBandsDb: Int? = null,
    ) = withDevice(device) { t ->
        if (device.target.usbWritesOff) throw IOException(device.target.readOnlyIssue)
        val t0 = SystemClock.elapsedRealtime()
        UsbLog.line("A/B RAM: ${bands.size} bands, slot $slot, ${if (preampDb != null) "preamp $preampDb dB" else "preamp kept"}${if (muteBeforeBandsDb != null) ", mute $muteBeforeBandsDb dB" else ""}")
        walkPlaySession(device, t, target(device)).first.writeTemporary(
            bands = bands,
            slot = slot,
            explicitHold = true,
            preampDb = preampDb,
            muteBeforeBandsDb = muteBeforeBandsDb,
            allowRamOverride = target(device).isTruthearKeyx,
        )
        UsbLog.line("A/B RAM: TEMP_WRITE sent, ${SystemClock.elapsedRealtime() - t0} ms (DSP not verified by read-back)")
    }

    /** MOONDROP Position volatile RAM audition: writes bands + pre-gain to slot 7 with persist = false (zero flash wear). */
    suspend fun writeDawnRam(device: DacHandle, profile: Profile): DacSnapshot {
        val target = target(device)
        val model = target.moondrop ?: throw IOException("RAM audition unavailable on ${target.caps.name}")
        require(model.isPosition) { "RAM audition is only verified on MOONDROP Position" }
        if (target.readOnly) throw IOException(target.readOnlyIssue)
        target.issues(profile).takeIf { it.isNotEmpty() }?.let { throw IOException(it.joinToString("; ")) }
        val planned = MoondropCodec.planFor(model, profile.bands, profile.effectivePreampDb(model.shelfForm))
        if (planned.issues.isNotEmpty()) throw IOException(planned.issues.joinToString("; "))
        return withDevice(device) { t ->
            val start = SystemClock.elapsedRealtime()
            val session = MoondropSession(model, WalkPlayPort(t, device))
            UsbLog.line("RAM audition: ${target.caps.name}, ${planned.bands.size} bands, pre-gain ${planned.preGainDb} dB (persist=false)")
            val r = session.write(planned.bands, planned.preGainDb, explicitHold = true, persist = false)
            t.checkSession()
            val back = requireNotNull(r.readback)
            if (!r.verified) throw IOException(r.reason ?: "RAM audition read-back mismatch")
            val ms = SystemClock.elapsedRealtime() - start
            UsbLog.line("RAM audition: ${target.caps.name} verified in RAM, $ms ms")
            familySnapshot(target, FamilyState.Dawn(model, back), ms)
        }
    }

    /** Profile -> device plan -> write -> read back and compare. Throws with the issues when it does not fit.
     * [targetSlot]: the USER slot to write (required for the DS3). [onProgress]: 0..1, the frames completed out of those
     * planned (select, every band, preamp, save, the read-back), called on the USB thread. */
    suspend fun writeProfile(device: DacHandle, profile: Profile, targetSlot: Int? = null, onProgress: ((Float) -> Unit)? = null, trimDb: Int? = null): WriteResult {
        val target = target(device)
        // [trimDb]: the MAX VOLUME to send under (the DAC page's new value); null = the one this DAC is sent with now
        val trim = trimDb ?: trimFor(target)
        // A 1.6 family DAC is read only until its write is proven or the build is a review build (DeviceTarget.readOnly, Proven): this is the guard, and nothing below it builds a frame for a read-only DAC.
        if (target.readOnly) throw IOException(target.readOnlyIssue)
        if (device.bluetooth != null) return requireNotNull(bluetooth) { "No Bluetooth path in this build" }.write(device, profile, targetSlot, onProgress)
        target.echo?.let { return writeEcho(device, profile, target, it, onProgress) }
        target.moondrop?.takeIf { it.freedspMini }?.let { return writeMini(device, profile, target, it, onProgress) }
        target.moondrop?.let { return writeDawn(device, profile, target, it, onProgress) }
        target.ktMicro?.let { return writeAllegro(device, profile, target, it, onProgress) }
        target.gen1?.let { return writeGen1(device, profile, target, it, onProgress) }
        target.fosi?.let { return writeFosi(device, profile, target, it, targetSlot, onProgress) }
        // an added DAC offers less than its template's planner would take (no pass filter, PEAK only on a SchemeNo18): held here too, below the button
        if (target.added != null) target.issues(profile).takeIf { it.isNotEmpty() }?.let { throw IOException(it.joinToString("; ")) }
        if (!target.native) return when (val plan = requireNotNull(target.walkplay).plan(profile, trim)) {
            is DevicePlan.Rejected -> throw IOException(plan.issues.joinToString("; "))
            is DevicePlan.Ready -> writePlan(device, plan, onProgress, trim)
        }
        target.issues(profile).takeIf { it.isNotEmpty() }?.let { throw IOException(it.joinToString("; ")) }
        return withDevice(device, postGuard = target.fiio?.disconnectOnSave != true) { t ->
            val start = SystemClock.elapsedRealtime()
            UsbLog.line("native write: target slot ${targetSlot ?: target.destinationSlot}")
            val r = nativeSession(device, t, target).write(profile, explicitHold = true, targetSlot = targetSlot,
                onProgress = onProgress?.let { report -> { done, total -> report(done.toFloat() / total) } })
            // A DAC that leaves the USB bus on SAVE (JA11): the write ended at the SAVE frame, the result is pending until the first read after it is back matches what was written.
            r.expected?.takeIf { r.pending }?.let { expected ->
                val ms = SystemClock.elapsedRealtime() - start
                UsbLog.line("native write: SAVE sent, $ms ms; the DAC leaves the USB bus; not verified until it is read again")
                return@withDevice WriteResult(false, emptyList(), ms, 0, null, pending = PendingSave { back ->
                    val state = back.nativeState as? NativeState.Fiio ?: return@PendingSave listOf("the DAC was not read back")
                    if (runCatching { state.codec.matches(expected, state.raw) }.getOrDefault(false)) emptyList()
                    else listOf("FiiO native register mismatch (the DAC reads slot ${state.slot}, ${state.raw.count} filters; wrote slot ${expected.activeSlot}, ${expected.count})")
                })
            }
            t.checkSession()
            r.reason?.let { UsbLog.line("native write: ${if (r.verified) "VERIFIED, note" else "NOT VERIFIED"}: $it") }
            if (r.reason == null) UsbLog.line("native write: VERIFIED")
            WriteResult(r.verified, listOfNotNull(r.reason), SystemClock.elapsedRealtime() - start, 0,
                nativeSnapshot(target, requireNotNull(r.readback), 0))
        }
    }

    // ---- HeadphonesShape PEQ 1.6 families: Moondrop Dawn Pro 2, Kiwi Ears Allegro Mini, Moondrop Echo-A (report 0x4B through the descriptor-proven transport) ----------

    /** The port of a 1.6 family: report 0x4B, except the Moondrop gen-1 cable (DUSK-SP) and the Fosi Audio DS3, whose report is 1 and whose replies are read by GET_REPORT ([HidTransport.requestNative]). */
    private fun familyPort(t: HidIo, device: DacHandle, target: DeviceTarget, tick: () -> Unit = {}) =
        WalkPlayPort(t, device, if (target.gen1 != null) MoondropGen1Catalog.REPORT_ID else if (target.fosi != null) FosiCatalog.REPORT_ID else WalkPlay.REPORT_ID, tick)

    private fun familySnapshot(target: DeviceTarget, state: FamilyState, ms: Long) =
        DacSnapshot((state as? FamilyState.EchoA)?.snapshot?.firmware ?: "native", state.slot, emptyList(), null, ms, protocol = null, target = target, familyState = state)

    /** One read of a 1.6 family DAC by its :core session. The Echo-A is read through [FamilyDevices.readEchoA]; its write is [writeEcho] and only reachable once the flag is set. */
    private fun readFamily(device: DacHandle, t: HidIo, target: DeviceTarget): DacSnapshot {
        val port = familyPort(t, device, target)
        val start = SystemClock.elapsedRealtime()
        val dawn = target.moondrop
        val allegro = target.ktMicro
        val gen1 = target.gen1
        val fosi = target.fosi
        val state: FamilyState = when {
            // the FreeDSP Mini (supported since 1.9.0): FreeDSP-Studio's three read frames, best effort, never a write frame
            dawn != null && dawn.freedspMini -> FamilyState.FreeDspMini(dawn, MoondropSession(dawn, port).readMini())
            dawn != null -> FamilyState.Dawn(dawn, MoondropSession(dawn, port).read(withPreGain = true))
            gen1 != null -> FamilyState.Dusk(gen1, MoondropGen1Session(gen1, port).read())
            // Names and bands by number. A connect read never stores a slot choice.
            fosi != null -> FamilyState.Fosi(fosi, FosiSession(fosi, port, simulated = device.simulated != null).readPicker())
            allegro != null -> KtMicroSession(allegro, port).let { s -> FamilyState.Allegro(allegro, s.read(), if (allegro.globalGainUserSteps != null) s.readGlobalGain() else null) }
            else -> FamilyDevices.readEchoA(port)
        }
        t.checkSession()
        val ms = SystemClock.elapsedRealtime() - start
        UsbLog.line("read: ${state.describe().lineSequence().first()}, $ms ms")
        return familySnapshot(target, state, ms)
    }

    /**
     * Dawn Pro 2: all eight bands and Pre Gain, through [MoondropSession.write], which sends what MOONDROP Hub's Write Cfg sends (the index switch to 7 without a check, the
     * bands, the gains, the save) and verifies by reading the bands back, whatever index the unit reports. The result carries the index the DAC was found on only when the write
     * moved it (a unit that ignores the switch stays where it is), so the app offers to return to it only then.
     */
    private suspend fun writeDawn(device: DacHandle, profile: Profile, target: DeviceTarget, model: MoondropCatalog.Model,
                                  onProgress: ((Float) -> Unit)?): WriteResult {
        target.issues(profile).takeIf { it.isNotEmpty() }?.let { throw IOException(it.joinToString("; ")) }
        val planned = MoondropCodec.planFor(model, profile.bands, profile.effectivePreampDb(model.shelfForm))
        if (planned.issues.isNotEmpty()) throw IOException(planned.issues.joinToString("; "))
        return withDevice(device) { t ->
            val start = SystemClock.elapsedRealtime()
            // Frames planned: the read before and the read-back (every query), the index switch, the band reports, pre-gain, save.
            val steps = Steps(2 * 2 * MoondropCodec.readQueries(model).size + planned.bands.size + 9, onProgress)
            val session = MoondropSession(model, WalkPlayPort(t, device) { steps.tick() })
            UsbLog.line("write: ${target.caps.name}: as MOONDROP Hub (EQ index switch to ${model.writableIndex} unchecked), ${planned.bands.size} bands, pre-gain ${planned.preGainDb} dB")
            val r = session.write(planned.bands, planned.preGainDb, explicitHold = true)
            t.checkSession()
            val back = requireNotNull(r.readback)
            if (model.isPosition && r.verified && back.activeIndex == model.writableIndex) {
                cachedSlot7 = planned.bands to planned.preGainDb
            }
            // Position has a native Default | Custom slot switcher on the DAC tab and hardware A/B on Tune,
            // so it does not emit the Dawn Pro 2 "return to index" banner.
            val previous = if (model.isPosition) null else session.lastBefore?.activeIndex?.takeIf { it != back.activeIndex }
            val ms = SystemClock.elapsedRealtime() - start
            UsbLog.line("write: ${if (r.verified) "VERIFIED" else "MISMATCH"}${r.reason?.let { ", $it" }.orEmpty()}, $ms ms" + (previous?.let { "; the DAC was on EQ index $it" } ?: "") + "; EQ index after: ${back.activeIndex}")
            WriteResult(r.verified, listOfNotNull(r.reason), ms, 0, familySnapshot(target, FamilyState.Dawn(model, back), 0), previousIndex = previous)
        }
    }

    /**
     * FreeDSP Mini (supported since 1.9.0; shelves and pre-gain since 1.9.3, the wire of 1.8.5-freedsptest3): the profile's bands (PEAK, LOW SHELF, HIGH SHELF) and its effective pre-gain to Custom EQ (slot 7) through [MoondropSession.writeMini], which reads the unit first (another slot, an unanswered band
     * or an unanswered pre-gain read: nothing is sent), lowers the pre-gain before the bands when the profile's is lower, sends the eight band frames and the commit, reads the bands back and compares them byte for byte, raises the pre-gain after them when the
     * profile's is higher, reads it back, and saves to flash (`01 01 00`, then `01 04 00`) only when the bands and the pre-gain are exactly what was sent. A refusal comes out as an exception with the owner's wording; a read-back that differs comes back as a result that is not verified.
     */
    private suspend fun writeMini(device: DacHandle, profile: Profile, target: DeviceTarget, model: MoondropCatalog.Model,
                                  onProgress: ((Float) -> Unit)?): WriteResult {
        target.issues(profile).takeIf { it.isNotEmpty() }?.let { throw IOException(it.joinToString("; ")) }
        return withDevice(device) { t ->
            val start = SystemClock.elapsedRealtime()
            // Frames planned: the read before and the read after (every query), the pre-gain write and its two reads, the eight bands, the commit, the eight read-back queries, the EQ save and the offset save.
            val steps = Steps(2 * 2 * FreeDspMiniCodec.readQueries(model).size + 1 + 2 + model.bandCount + 1 + model.bandCount + 2, onProgress)
            val session = MoondropSession(model, WalkPlayPort(t, device) { steps.tick() })
            // the effective preamp (AUTO included) is written as the PRE GAIN: a failure to compute it is a failure of the send, never "leave the pre-gain as it is" (target.issues above names it first)
            val preGainDb = profile.effectivePreampDb(model.shelfForm)
            UsbLog.line("write: ${target.caps.name}: bands and PRE GAIN ${"%.2f".format(java.util.Locale.ROOT, preGainDb)} dB to slot ${FreeDspMiniCodec.SLOT_CUSTOM} (read first, ${model.bandCount} bands, commit, read back, pre-gain, read back, saves only when equal)")
            val r = session.writeMini(profile.bands, explicitHold = true, preGainDb = preGainDb)
            t.checkSession()
            val ms = SystemClock.elapsedRealtime() - start
            UsbLog.line("write: ${if (r.verified) "VERIFIED" else "NOT VERIFIED"}${r.reason?.let { ", $it" }.orEmpty()}, $ms ms")
            WriteResult(r.verified, listOfNotNull(r.reason), ms, 0, familySnapshot(target, FamilyState.FreeDspMini(model, requireNotNull(r.readback)), 0))
        }
    }

    /**
     * Echo-A (only reached when [WalkPlayProfiles.ECHO_A_HARDWARE_VERIFIED] is true or in a review build): the Protocol Micro's write sequence (bands, preamp, TEMP_WRITE, commit) planned with the
     * Echo-A's own limits, then read back and compared register for register, as a Micro write is.
     */
    private suspend fun writeEcho(device: DacHandle, profile: Profile, target: DeviceTarget, echo: WalkPlayProfile, onProgress: ((Float) -> Unit)?): WriteResult {
        target.issues(profile).takeIf { it.isNotEmpty() }?.let { throw IOException(it.joinToString("; ")) }
        return withDevice(device) { t ->
            val start = SystemClock.elapsedRealtime()
            var steps: Steps? = null
            val session = WalkPlaySession(echo, WalkPlayPort(t, device) { steps?.tick() })
            val plan = when (val planned = session.plan(profile)) {
                is DevicePlan.Rejected -> throw IOException(planned.issues.joinToString("; "))
                is DevicePlan.Ready -> planned
            }
            steps = Steps(session.plannedFrames(plan), onProgress)
            UsbLog.line("write: ${target.caps.name}: ${plan.bands.size} bands, preamp ${plan.preampDb} dB")
            val r = session.writePlan(plan, explicitHold = true)
            t.checkSession()
            val back = requireNotNull(r.readback)
            val ms = SystemClock.elapsedRealtime() - start
            UsbLog.line("write: ${if (r.verified) "VERIFIED" else "MISMATCH"}${r.reason?.let { ", $it" }.orEmpty()}, $ms ms")
            WriteResult(r.verified, listOfNotNull(r.reason), ms, 0, familySnapshot(target, FamilyState.EchoA(echo, back), 0))
        }
    }

    /**
     * DUSK-SP and MAY (Moondrop gen 1): the nine bands to the Custom EQ ([MoondropGen1Session.write]): a read, the 56 requests with the record's pacing, ending at the commit. The commit stores the bank and
     * RESTARTS the cable (DUSK-SP, measured: it leaves the bus ~650 ms after the commit and is back 0.5-0.7 s later, on preset 1; the MAY: unknown, and one that never leaves is read where it is after the no-detach time), so the result is pending: once it is back the controller selects the Custom EQ in RAM
     * ([PendingSave.afterReturn]) and the read after it must show preset 0 and the nine meta records written. It has no preamp: only the bands reach the codec.
     */
    private suspend fun writeGen1(device: DacHandle, profile: Profile, target: DeviceTarget, model: MoondropGen1Catalog.Model,
                                  onProgress: ((Float) -> Unit)?): WriteResult {
        target.issues(profile).takeIf { it.isNotEmpty() }?.let { throw IOException(it.joinToString("; ")) }
        // postGuard false: the cable leaves the bus after the commit, and the session guard after the block would throw for that expected detach
        return withDevice(device, postGuard = false) { t ->
            val start = SystemClock.elapsedRealtime()
            val steps = Steps(io.github.tom3k5.headphonesshapepeq.core.native.MoondropGen1Codec.plannedRequests(model), onProgress)
            val session = MoondropGen1Session(model, familyPort(t, device, target) { steps.tick() })
            UsbLog.line("write: ${target.caps.name}: Custom EQ, ${model.bandCount} bands (the missing ones neutral), meta records and coefficients, then the commit")
            session.write(profile.bands, explicitHold = true)
            val planned = requireNotNull(session.lastPlanned)
            val ms = SystemClock.elapsedRealtime() - start
            UsbLog.line("write: commit sent, $ms ms; ${model.powerUpPreset?.let { "the cable restarts (leaves the bus, comes back on preset $it)" } ?: "the cable should restart (not measured on this model)"}; not verified until it is back, selected onto the Custom EQ and read again")
            WriteResult(false, emptyList(), ms, 0, null, pending = PendingSave(afterReturn = { d ->
                val r = selectGen1Preset(d, model.customIndex)
                if (!r.verified) throw IOException(r.mismatches.firstOrNull() ?: "the cable did not take the Custom EQ")
            }) { back ->
                val state = back.familyState as? FamilyState.Dusk ?: return@PendingSave listOf("the DAC was not read back")
                io.github.tom3k5.headphonesshapepeq.core.native.MoondropGen1Codec.mismatches(planned, state.snapshot.activeIndex, state.snapshot.bands, model.customIndex)
            })
        }
    }

    /**
     * Fosi Audio DS3: the profile's bands (up to 32, sorted by frequency, the unused ones off) and its effective overall gain to the chosen user slot ([FosiSession.write]). A read opens it
     * (a layout, a firmware or the DS3's upsampling that make the EQ unplayable refuse before a mutating frame goes out: [io.github.tom3k5.headphonesshapepeq.core.native.WriteRefused]), every band is written and read back, then the overall gain and
     * the slot's own name, the slot is selected and stored, the EQ switch is turned on when it was off, and the whole slot is read again: VERIFIED only when everything read is what was sent. The DS3 stays on the bus, so the result is not pending.
     */
    private suspend fun writeFosi(device: DacHandle, profile: Profile, target: DeviceTarget, model: FosiCatalog.Model, targetSlot: Int?,
                                  onProgress: ((Float) -> Unit)?): WriteResult {
        target.issues(profile).takeIf { it.isNotEmpty() }?.let { throw IOException(it.joinToString("; ")) }
        return withDevice(device) { t ->
            val start = SystemClock.elapsedRealtime()
            val steps = Steps(FosiCodec.plannedRequests(model), onProgress)
            val session = FosiSession(model, familyPort(t, device, target) { steps.tick() })
            val slot = targetSlot?.takeIf { it in model.userSlots } ?: throw WriteRefused("Choose a user slot")
            val gain = profile.effectivePreampDb(model.shelfForm)
            UsbLog.line("write: ${target.caps.name}: ${profile.bands.count { it.enabled }} bands and overall gain ${"%.1f".format(java.util.Locale.ROOT, gain)} dB to ${model.slotName(slot)} (read first, ${model.bandCount} bands each written and read back, gain and name, select, EQ on, read again)")
            val r = session.write(slot, profile.bands, gain, explicitHold = true)
            t.checkSession()
            val ms = SystemClock.elapsedRealtime() - start
            UsbLog.line("write: ${if (r.verified) "VERIFIED" else "NOT VERIFIED"}${r.reason?.let { ", $it" }.orEmpty()}, $ms ms")
            WriteResult(r.verified, listOfNotNull(r.reason), ms, 0, familySnapshot(target, FamilyState.Fosi(model, requireNotNull(r.readback)), 0))
        }
    }

    /**
     * DS3 settings that keep the USB connection. Verify the immediate read-back and the final DAC page snapshot.
     * USB mode and game use [writeSettingThenLeave] instead.
     */
    suspend fun writeFosiSetting(device: DacHandle, id: String, value: Int, confirmed: Boolean): WriteResult = withDevice(device) { t ->
        val target = target(device)
        val model = target.fosi ?: throw IOException("No settings writer for ${target.caps.name}")
        if (target.readOnly) throw IOException(target.readOnlyIssue)
        require(target.settings.any { it.id == id && !it.reconnectsAfterWrite && it.writeEnabled })
        val start = SystemClock.elapsedRealtime()
        val session = FosiSession(model, familyPort(t, device, target))
        UsbLog.line("settings write: ${target.caps.name} $id -> $value")
        val other = model.switchesOff(id, value)
        val verified = if (other != null) session.enableExclusive(id, confirmed, explicitUserAction = true)
            else session.writeSetting(id, value, explicitUserAction = true) == value
        val back = session.read()
        t.checkSession()
        val ms = SystemClock.elapsedRealtime() - start
        val finalValue = back.settingValue(id)
        val problems = buildList {
            if (!verified) add("DS3 $id failed immediate read-back")
            if (other != null && back.settingValue(other) != 0) add("DS3 $other did not read off")
            if (finalValue == null) add("the DS3 gave no value for $id on the final read")
            else if (finalValue != value) add("the DS3 reports $finalValue for $id on the final read, not $value")
        }
        UsbLog.line("settings write: $id verified=$verified, final read $finalValue (wrote $value), $ms ms")
        WriteResult(problems.isEmpty(), problems, ms, 0, familySnapshot(target, FamilyState.Fosi(model, back), 0))
    }

    /**
     * DUSK-SP and MAY: selects firmware preset (or the Custom EQ) [index] ([MoondropGen1Session.selectPreset]: the select frame alone, no commit, then a read of the preset) and reads the cable again, so the result
     * carries the state a read shows. The choice is RAM only (kept until the cable restarts or is plugged in again); nothing is written to any bank. Verified when the cable reports [index].
     */
    suspend fun selectGen1Preset(device: DacHandle, index: Int): WriteResult = withDevice(device) { t ->
        val target = target(device)
        val model = target.gen1 ?: throw IOException("No preset to select on ${target.caps.name}")
        val start = SystemClock.elapsedRealtime()
        val session = MoondropGen1Session(model, familyPort(t, device, target))
        UsbLog.line("switch: ${target.caps.name} -> preset $index (${model.presetName(index)})")
        val confirmed = session.selectPreset(index, explicitUserAction = true)
        val back = session.read()
        t.checkSession()
        val ms = SystemClock.elapsedRealtime() - start
        UsbLog.line("switch: preset $index confirmed $confirmed, $ms ms")
        val reason = if (confirmed == index) null else "the cable reports preset $confirmed, not $index"
        WriteResult(confirmed == index, listOfNotNull(reason), ms, 0, familySnapshot(target, FamilyState.Dusk(model, back), 0))
    }

    /** Allegro Mini: the bands and SAVE, register 0x24 (the EQ switch) untouched: the switch on the DAC page is the only way to change it. The DAC leaves the bus, so the result is pending (see [savePending]). The Allegro has no preamp: only 0 dB reaches the codec. */
    private suspend fun writeAllegro(device: DacHandle, profile: Profile, target: DeviceTarget, model: KtMicroCatalog.Model,
                                     onProgress: ((Float) -> Unit)?): WriteResult {
        target.issues(profile).takeIf { it.isNotEmpty() }?.let { throw IOException(it.joinToString("; ")) }
        return withDevice(device) { t ->
            val start = SystemClock.elapsedRealtime()
            val steps = Steps(2 * KtMicroCodec.readQueries(model).size + 2 * model.bandCount + 6, onProgress)
            val session = KtMicroSession(model, WalkPlayPort(t, device) { steps.tick() })
            UsbLog.line("write: ${target.caps.name}: ${model.bandCount} bands, " + if (model.sendTurnsEqOn) "EQ switch turned on if it is off" else "EQ switch left as found")
            session.write(profile.copy(preampDb = 0.0), explicitHold = true, eqEnabled = model.sendEqEnabled)
            if (model.sendTurnsEqOn) UsbLog.line("write: EQ switch " + if (session.lastPlan?.frames?.any { (it.payload[0].toInt() and 255) == model.registers.enableRegister } == true) "was off: turned on" else "was already on")
            savePending(session, start)
        }
    }

    /** A KT write ended at SAVE: not verified, nothing read back. What it was meant to write is what the first read after the DAC is back must show. */
    private fun savePending(session: KtMicroSession, start: Long): WriteResult {
        val plan = requireNotNull(session.lastPlan)
        val ms = SystemClock.elapsedRealtime() - start
        UsbLog.line("write: SAVE sent, $ms ms; the DAC leaves the USB bus; not verified until it is read again")
        return WriteResult(false, emptyList(), ms, 0, null, pending = PendingSave { back ->
            val state = back.familyState as? FamilyState.Allegro ?: return@PendingSave listOf("the DAC was not read back")
            // a Global Gain write also expects the 0x3B value (a plan without one adds nothing)
            KtMicroCodec.mismatches(plan, state.snapshot, state.globalGain)
        })
    }

    /** Micro: factory flat on all 8 slots, preamp 0. Max: neutral flat PK on all 10 slots, preamp 0. TRN: its factory flat on all 10 slots, preamp 0. */
    suspend fun restoreFlat(device: DacHandle, applyVolumeTrim: Boolean = true): WriteResult {
        val t = target(device)
        t.echo?.let { echo ->
            val flatProfile = Profile(
                id = "flat",
                name = "FLAT",
                subtitle = "",
                icon = "headphones",
                bands = ProtocolMicro.flatPlan().bands.mapIndexed { i, w ->
                    Band("flat-$i", FilterType.PEAK, w.freq, 0.0, w.q, enabled = true)
                },
                preampDb = 0.0,
                createdAt = 0L,
                updatedAt = 0L,
            )
            return writeEcho(device, flatProfile, t, echo, onProgress = null)
        }
        return writePlan(device, protocol(device).flatPlan(), trimDb = if (applyVolumeTrim) trimFor(t) else 0)
    }

    /**
     * The state just read with band 1's gain register 0.5 dB lower, like research/protocol/write_test.py
     * step 1 (devicepeq mode). Refuses when band 1 is already at the -10 dB limit.
     */
    suspend fun sendTestBand1(device: DacHandle): WriteResult = withDevice(device) { t ->
        require(protocol(device) == DeviceProtocol.MICRO) { "Test write is Micro-only" }
        val (session, port) = walkPlaySession(device, t, target(device))
        val now = session.read()
        val regs = now.bands.map { it.registers }
        val g = regs[0].gain256 - 128
        if (g < -10 * 256) throw IOException("band 1 already at -10 dB, refusing")
        val writes = regs.mapIndexed { i, r ->
            WalkPlay.BandWrite(r.index, r.freq.toDouble(), (if (i == 0) g else r.gain256) / 256.0, r.q256 / 256.0, r.typeCode, rateHz = DeviceProtocol.MICRO.caps.coefficientRateHz)
        }
        walkPlayWrite(session, port, DevicePlan.Ready(writes, now.preampDb), DeviceProtocol.MICRO, trimFor(target(device)))
    }

    /** [trimDb]: the MAX VOLUME [plan] was made under; the read-back snapshot carries it. */
    private suspend fun writePlan(device: DacHandle, plan: DevicePlan.Ready, onProgress: ((Float) -> Unit)? = null, trimDb: Int = 0): WriteResult = withDevice(device) { t ->
        if (device.target.usbWritesOff) throw IOException(device.target.readOnlyIssue)
        val p = protocol(device)
        // Frames planned: the read before (Max: the whole state; Micro: version and slot), every report of the write sequence, the read-back.
        var steps: Steps? = null
        val (session, port) = walkPlaySession(device, t, target(device)) { steps?.tick() }
        steps = Steps(session.plannedFrames(plan), onProgress)
        walkPlayWrite(session, port, plan, p, trimDb)
    }

    /** Frames done out of [total] planned, as 0..1 for [report]; the total grows if the plan was underestimated, so it never reaches 1 early. */
    private class Steps(private val total: Int, private val report: ((Float) -> Unit)?) {
        private var done = 0
        fun tick() { done++; report?.invoke(done.toFloat() / maxOf(total, done + 1)) }
    }

    /** The WalkPlay session of [target] (Micro, Max, TRN) on [t]; [tick] hears every frame (the progress of a send). */
    private fun walkPlaySession(device: DacHandle, t: HidIo, target: DeviceTarget, tick: () -> Unit = {}): Pair<WalkPlaySession, WalkPlayPort> {
        val port = WalkPlayPort(t, device, tick = tick)
        return WalkPlaySession(requireNotNull(target.walkplayProfile), port) to port
    }

    private fun snapshotOf(p: DeviceProtocol, s: WalkPlaySnapshot, ms: Long, trimDb: Int) = DacSnapshot(s.firmware, s.slot, s.bands, s.preampDb, ms, p, trimDb = trimDb)

    /** MICRO: exactly the 1.2.2 predicates and parsers (DeviceProtocol delegates). MAX, TRN: strict, all 10 slots; TRN asks a missing band once more. */
    private fun readWalkPlay(device: DacHandle, t: HidIo, target: DeviceTarget): DacSnapshot {
        val p = requireNotNull(target.walkplay)
        val t0 = SystemClock.elapsedRealtime()
        val s = walkPlaySession(device, t, target).first.read()
        val ms = SystemClock.elapsedRealtime() - t0
        val trim = trimFor(target)
        UsbLog.line("read: ${if (p.experimental) "${p.caps.name}, " else ""}firmware ${s.firmware}, slot ${s.slot}, preamp ${s.preampDb} dB${if (trim != 0) " (MAX VOLUME $trim dB)" else ""}, $ms ms")
        return snapshotOf(p, s, ms, trim)
    }

    /** The session's write (every band report, preamp, commit sequence with devicePEQ's delays, the read-back) as a [WriteResult]; the registers, preamp and (Max, TRN) slot are compared. */
    private fun walkPlayWrite(session: WalkPlaySession, port: WalkPlayPort, plan: DevicePlan.Ready, p: DeviceProtocol, trimDb: Int): WriteResult {
        val r = session.writePlan(plan, explicitHold = true)
        val back = requireNotNull(r.readback)
        val now = SystemClock.elapsedRealtime()
        val writeMs = port.lastSendEndMs - port.firstSendMs
        val readMs = now - port.lastSendEndMs
        val mismatches = session.mismatches(plan, back, requireNotNull(session.lastSlot))
        val verified = mismatches.isEmpty()
        UsbLog.line("write: ${if (verified) "VERIFIED" else "MISMATCH ${mismatches.size}"}, write $writeMs ms, read-back $readMs ms")
        mismatches.forEach { UsbLog.line("  $it") }
        return WriteResult(verified, mismatches, writeMs, readMs, snapshotOf(p, back, readMs, trimDb))
    }
}
