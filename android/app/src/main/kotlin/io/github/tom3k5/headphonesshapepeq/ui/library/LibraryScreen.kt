package io.github.tom3k5.headphonesshapepeq.ui.library

import androidx.annotation.StringRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.withFrameMillis
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalView
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.unit.sp
import io.github.tom3k5.headphonesshapepeq.BuildConfig
import io.github.tom3k5.headphonesshapepeq.R
import io.github.tom3k5.headphonesshapepeq.ui.AppButton
import io.github.tom3k5.headphonesshapepeq.ui.appVersionLabel
import io.github.tom3k5.headphonesshapepeq.ui.DeviceStatus
import io.github.tom3k5.headphonesshapepeq.ui.TabHeader
import io.github.tom3k5.headphonesshapepeq.ui.Grid
import io.github.tom3k5.headphonesshapepeq.ui.HapticsRow
import io.github.tom3k5.headphonesshapepeq.ui.rememberOptionWidth
import io.github.tom3k5.headphonesshapepeq.ui.simplifiedNote
import io.github.tom3k5.headphonesshapepeq.ui.SupportCoffeeCard
import io.github.tom3k5.headphonesshapepeq.ui.UiText
import io.github.tom3k5.headphonesshapepeq.core.Band
import io.github.tom3k5.headphonesshapepeq.core.Profile
import io.github.tom3k5.headphonesshapepeq.core.ShelfForm
import io.github.tom3k5.headphonesshapepeq.model.AppModel
import io.github.tom3k5.headphonesshapepeq.model.Sender
import io.github.tom3k5.headphonesshapepeq.ui.Lift
import io.github.tom3k5.headphonesshapepeq.ui.Radii
import io.github.tom3k5.headphonesshapepeq.ui.ResponseThumb
import io.github.tom3k5.headphonesshapepeq.ui.Type
import io.github.tom3k5.headphonesshapepeq.ui.UsbAttachRow
import io.github.tom3k5.headphonesshapepeq.ui.kit.LocalHaptics
import io.github.tom3k5.headphonesshapepeq.ui.kit.MaterialIcons
import io.github.tom3k5.headphonesshapepeq.ui.kit.ProfileIcons
import io.github.tom3k5.headphonesshapepeq.ui.kit.SwipeFeel
import io.github.tom3k5.headphonesshapepeq.ui.kit.layoutSign
import io.github.tom3k5.headphonesshapepeq.ui.layout.LocalAdaptiveMetrics
import io.github.tom3k5.headphonesshapepeq.ui.lift
import io.github.tom3k5.headphonesshapepeq.ui.oneDecimalDb
import io.github.tom3k5.headphonesshapepeq.ui.pal
import io.github.tom3k5.headphonesshapepeq.ui.rememberLiftAnyHeight
import io.github.tom3k5.headphonesshapepeq.ui.rememberShadowSteps
import io.github.tom3k5.headphonesshapepeq.ui.sink
import io.github.tom3k5.headphonesshapepeq.ui.steppedShadow
import io.github.tom3k5.headphonesshapepeq.ui.kit.DongleIcon
import io.github.tom3k5.headphonesshapepeq.usb.DeviceController
import io.github.tom3k5.headphonesshapepeq.usb.DeviceReport
import io.github.tom3k5.headphonesshapepeq.usb.Link
import io.github.tom3k5.headphonesshapepeq.usb.UnknownDac
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

/** What the Library asks of the app shell (sheets, snackbar, service screen). */
interface LibraryActions {
    fun choose(p: Profile)
    fun edit(id: String)
    fun newProfile()
    fun syncAll()
    fun archive(p: Profile)
    fun restore(p: Profile)
    /** RESTORE: the profile's EQ (the working copy) back to its SAVED version, from any row. True when it changed something (UNDO is offered). */
    fun restoreSent(p: Profile): Boolean
    /** SAVE: the profile's EQ as it is now becomes its SAVED version. True when it changed something (UNDO is offered). */
    fun overwriteSent(p: Profile): Boolean
    /** SAVE pill tap: prompts to overwrite or save with a new name when edited, or delegates to [overwriteSent] when clean. */
    fun saveEdited(p: Profile)
    fun delete(p: Profile)
    fun service()
    fun licences()
    fun upgradePro() {}
    /** BACKUP: the whole library to one file, through the system save dialog. */
    fun backup()
    /** REPORT THIS DAC: the sheet for a USB audio device HeadphonesShape PEQ does not support (the NEW DAC pill and card). */
    fun report(dac: UnknownDac)
    /** A short message at the bottom of the screen (the snackbar), e.g. a REPORT whose page did not open. */
    fun notice(text: UiText)
}

/** A row of the index: one quiet block of 64 dp rows, the lines between them across its full width (maintainer 25.11.2026). */
private val ROW_H = Reorder.ROW_DP.dp
private val ACTION_WIDTH = 82.dp
private val ACTION_WIDTH_COMPACT = 82.dp
private fun actionWidth(count: Int): Dp = if (count >= 3) ACTION_WIDTH_COMPACT else ACTION_WIDTH
/** The pills behind a row stand this far inside its top and bottom edge. */
private val PILL_INSET = 6.dp
/** The icon column of a row. */
private val ICON_COL = 40.dp
private val ROW_PAD = 16.dp
private const val NEW_SLOT_ID = "library-new-slot"
/** The index of SOFTER VOCALS among the first-run profiles ([io.github.tom3k5.headphonesshapepeq.model.ProfileNames.seeds]) and the name it had before 1.6.1: the profile that hints the swipe. */
private const val SEED_SOFTER_VOCALS = 1
private const val LEGACY_HINT_NAME = "DUSK"
private val SIDE = Grid.SIDE
private val BLOCK = RoundedCornerShape(Radii.L)
private val PILL = RoundedCornerShape(Radii.L)
/** How far past a settled-open strip a drag must go before it fires the strip's first action. */
private val FULL_MARGIN = 24.dp
/** The name of a row: the row name role a step smaller (17 sp), as in the index of the prototype. */
private val ROW_NAME = Type.rowName.copy(fontSize = 17.sp)

/**
 * Library: choosing and managing profiles only - it never sends anything to the DAC.
 * Library navigation & profile list layout (LIBRARY and the connect chip on top; while a DAC is connected, its name and active profile): the active profiles as one block of 64 dp rows with hairlines across the full width (the current one a step
 * lighter, ON DAC an accent line under the name, an accent dot after the name for unsaved changes), the empty slot as the last row of the block, the
 * collapsible archive and the bottom: REORDER PROFILES (a grey button, as the empty slot has), the two settings as rows of the DAC pages' kind, and ABOUT.
 * Tap = current + Tune, long-press = edit sheet, swipe left = ARCHIVE / DELETE (UNARCHIVE / DELETE in the archive), swipe right = SAVE / RESTORE the
 * SAVED version (active rows only), the empty slot = new profile (swipe left: SAVE ALL). A row draws its SAVED version, whatever the EQ screen's
 * working copy holds.
 */
@Composable
fun LibraryScreen(
    model: AppModel,
    device: DeviceController,
    sender: Sender,
    actions: LibraryActions,
    archiveOpen: Boolean,
    onArchiveOpen: (Boolean) -> Unit,
    top: Dp,
    bottom: Dp,
    visible: Boolean = true,
    /** REORDER PROFILES is on (the shell keeps it: the page bar is DONE meanwhile and the pager stands still). */
    reorder: Boolean = false,
    onReorder: (Boolean) -> Unit = {},
    /** The USB audio devices HeadphonesShape PEQ does not support that are attached ([io.github.tom3k5.headphonesshapepeq.usb.UnknownDacs]). */
    unknown: List<UnknownDac> = emptyList(),
    /** The primary unknown device selected by [io.github.tom3k5.headphonesshapepeq.usb.UnknownDacs.primary]. */
    primaryUnknown: UnknownDac? = null,
    /** Review hook (`simulate unknown-real`): the pill shows the unknown device whatever the DAC link is. */
    unknownAlways: Boolean = false,
    /** Whether the current distribution offers Google Play Pro Lifetime billing. */
    showProRow: Boolean = false,
    /** Current Pro entitlement when [showProRow] is true. */
    isPro: Boolean = true,
) {
    val c = pal
    val metrics = LocalAdaptiveMetrics.current
    val listState = rememberLazyListState()
    var openId by remember { mutableStateOf<String?>(null) }
    var openSide by remember { mutableStateOf(Side.RIGHT) }
    var inspectedId by remember(model.currentId) { mutableStateOf(model.currentId) }
    // The shipped SOFTER VOCALS profile (DUSK before 1.6.1) hints the swipe until someone swipes a row once - remembered
    // for good (app data survives updates), so the hint never returns, whatever happens to that profile.
    val context = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember { context.getSharedPreferences("ui", android.content.Context.MODE_PRIVATE) }
    var swiped by remember { mutableStateOf(prefs.getBoolean("swipeHintDone", false)) }
    var nudge by remember { mutableIntStateOf(0) }
    // the one width of an option of every well of the bottom (the OFF | ON well and the HAPTIC FEEDBACK menu are both two of them)
    val optionW = rememberOptionWidth()
    val hintId = if (swiped) null else model.active.firstOrNull { it.name == model.names.seeds[SEED_SOFTER_VOCALS] || it.name == LEGACY_HINT_NAME }?.id
    // not while the cards are apart in REORDER (the hop and the strip behind it belong to the glued block; review 18.11.2026)
    val reorderNow = rememberUpdatedState(reorder)
    LaunchedEffect(visible, hintId) {
        if (!visible || hintId == null) return@LaunchedEffect
        delay(900)
        repeat(3) {
            if (openId == null && !reorderNow.value && !listState.isScrollInProgress) nudge++
            delay(6000)
        }
    }
    val markSwiped = remember(prefs) {
        {
            if (!swiped) {
                swiped = true
                prefs.edit().putBoolean("swipeHintDone", true).apply()
            }
        }
    }
    // bounds in window coordinates, as plain values (no LayoutCoordinates kept across item reuse)
    val rowCoords = remember { HashMap<String, Rect>() }
    var rootOrigin by remember { mutableStateOf(Offset.Zero) }
    val openIdState = rememberUpdatedState(openId)

    LaunchedEffect(listState.isScrollInProgress) { if (listState.isScrollInProgress) openId = null }

    val active = model.active
    val archived = model.archived
    val onDac = sender.savedOnDacIds
    val archBg = lerp(c.bg, c.surface, 0.7f)

    // REORDER PROFILES: the block comes apart into cards; a card held 150 ms follows the finger ([Reorder])
    val haptics = LocalHaptics.current
    val density = LocalDensity.current
    val view = LocalView.current
    val reorderCtl = remember(model) {
        Reorder { id, neighbour, after ->
            val at = model.active.filterNot { it.id == id }.indexOfFirst { it.id == neighbour }
            if (at >= 0) model.moveActive(id, if (after) at + 1 else at)
        }
    }
    var dropPending by remember { mutableStateOf(false) }
    // a card dropped just before the app went to the background (or the library left the screen) is saved in its new place now, not when frames come back
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { reorderCtl.landNow(); dropPending = false; onReorder(false) }
    DisposableEffect(reorderCtl) { onDispose { reorderCtl.landNow() } }
    reorderCtl.density = density.density
    reorderCtl.haptics = haptics
    if (!reorderCtl.busy) reorderCtl.ids = active.map { it.id }
    var rootBottom by remember { mutableFloatStateOf(0f) }
    val topPx = with(density) { top.toPx() }
    val bottomPx = with(density) { bottom.toPx() }
    LaunchedEffect(dropPending, reorderCtl.busy, reorder) {
        if (reorder && dropPending && !reorderCtl.busy) {
            dropPending = false
            onReorder(false)
        }
    }
    LaunchedEffect(reorder) {
        if (reorder) {
            openId = null
            reorderCtl.calm = android.provider.Settings.Global.getFloat(view.context.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
            reorderCtl.enter()
        } else {
            reorderCtl.leave()
        }
        while (reorderCtl.running) {
            withFrameMillis { t -> reorderCtl.tick(t, { listState.dispatchRawDelta(it) }, rootOrigin.y + topPx, rootBottom - bottomPx) }
        }
    }
    val blockGlue by animateFloatAsState(if (reorder) 0f else 1f, tween(280, easing = Reorder.SEPARATE), label = "block")
    val detailScroll = rememberScrollState()
    val inspectedProfile = inspectedId?.let(model::byId)
        ?: model.current
        ?: active.firstOrNull()
        ?: archived.firstOrNull()

    Row(Modifier.fillMaxSize()) {
    Box(
        (if (metrics.isTwoPane) Modifier.width(metrics.listPaneWidth).fillMaxHeight() else Modifier.fillMaxSize())
            .onGloballyPositioned { rootOrigin = it.positionInWindow(); rootBottom = rootOrigin.y + it.size.height }
            // Hold any active profile row still until longPressTimeout to lift and drag-reorder.
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    val w0 = down.position + rootOrigin
                    val id = reorderCtl.cardAt({ rowCoords[it] }, w0.x, w0.y) ?: return@awaitEachGesture
                    val slop = viewConfiguration.touchSlop
                    val early = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                        while (true) {
                            val ev = awaitPointerEvent(PointerEventPass.Initial)
                            val ch = ev.changes.firstOrNull { it.id == down.id } ?: return@withTimeoutOrNull true
                            if (!ch.pressed || ch.changedToUp() || ch.isConsumed) return@withTimeoutOrNull true
                            if ((ch.position - down.position).getDistance() > slop) return@withTimeoutOrNull true
                        }
                        @Suppress("UNREACHABLE_CODE")
                        true
                    }
                    if (early != null) return@awaitEachGesture
                    val r = rowCoords[id] ?: return@awaitEachGesture
                    openId = null
                    dropPending = false
                    reorderCtl.calm = android.provider.Settings.Global.getFloat(view.context.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
                    onReorder(true)
                    reorderCtl.enter()
                    if (!reorderCtl.lift(id, w0.x, w0.y, r.left, r.width)) {
                        onReorder(false)
                        return@awaitEachGesture
                    }
                    var didDrag = false
                    var released = false
                    try {
                        while (true) {
                            val ev = awaitPointerEvent(PointerEventPass.Initial)
                            val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                            if (ch.isConsumed) break
                            released = ch.changedToUp()
                            ev.changes.forEach { it.consume() }
                            if (!ch.pressed) break
                            if (!didDrag && (ch.position - down.position).getDistance() > slop) didDrag = true
                            val p = ch.position + rootOrigin
                            reorderCtl.move(p.x, p.y)
                        }
                    } finally {
                        if (!didDrag) {
                            reorderCtl.cancel()
                            onReorder(false)
                        } else if (released) {
                            dropPending = true
                            reorderCtl.drop()
                        } else {
                            reorderCtl.cancel()
                            onReorder(false)
                        }
                    }
                }
            }
            // One open row at a time: a touch anywhere outside it closes it and is used up by that.
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    val id = openIdState.value ?: return@awaitEachGesture
                    val row = rowCoords[id]
                    val inside = row != null && row.contains(down.position + rootOrigin)
                    if (inside) return@awaitEachGesture
                    openId = null
                    down.consume()
                    do {
                        val ev = awaitPointerEvent(PointerEventPass.Initial)
                        ev.changes.forEach { it.consume() }
                    } while (ev.changes.any { it.pressed })
                }
            },
    ) {
        LazyColumn(
            Modifier.fillMaxSize(),
            state = listState,
            contentPadding = PaddingValues(top = top, bottom = bottom + 8.dp),
            verticalArrangement = if (metrics.isTwoPane) Arrangement.Top else BottomPinnedFooterArrangement,
        ) {
            item(key = "header") {
                LibraryHeader(model, device, onDac, actions, reorder, primaryUnknown, unknownAlways)
            }
            item(key = "actions") {
                LibraryActionBar(
                    reorder = reorder,
                    canReorder = active.size > 1,
                    onNewProfile = { openId = null; actions.newProfile() },
                    onSyncAll = { openId = null; actions.syncAll() },
                    onBackup = { openId = null; actions.backup() },
                    onToggleReorder = { openId = null; onReorder(!reorder) },
                    modifier = Modifier.padding(horizontal = SIDE).padding(bottom = Grid.GAP),
                )
            }
            // an added (TEST) DAC that was plugged in again after its first verified send: EQ STAYED or EQ LOST AFTER UNPLUGGING; REPORT opens the report with that result, a tap or a swipe closes the card for good
            if (!reorder) io.github.tom3k5.headphonesshapepeq.usb.TestWatch.cards.forEach { card ->
                item(key = "test-${card.vid}-${card.pid}-${card.name}") { TestCard(card, actions::notice) }
            }
            // a USB audio device with an EQ channel that HeadphonesShape PEQ does not know: one card above the profiles (not part of the block, not a profile)
            if (!reorder) unknown.filter { it.likelyEq }.forEach { d ->
                item(key = "report-${d.key}") {
                    // a test that was interrupted left its band on the DAC: the card says so (the state of the check changes when the restore ends)
                    val owed = io.github.tom3k5.headphonesshapepeq.usb.DacChecks.of(d).restoreOwed
                    ReportCard(d, owed) { actions.report(d) }
                }
            }
            // the list's item indexes of the two blocks, from the same conditions that emit the items above them
            val blockIndex = 2 + (if (reorder) 0 else io.github.tom3k5.headphonesshapepeq.usb.TestWatch.cards.size + unknown.count { it.likelyEq })
            val archiveIndex = blockIndex + 2
            if (active.isNotEmpty()) item(key = "block") {
                val blockShadow = rememberLiftAnyHeight(BLOCK, Lift.CARD)
                val window = rememberRowWindow(listState, "block", blockIndex, active.size)
                val dragged = reorderCtl.dragging
                Box(Modifier.fillMaxWidth().padding(horizontal = SIDE).testTag("library_block")) {
                RowWindow(
                    Modifier.fillMaxWidth().drawBehind { drawBlockSurface(blockShadow, c.surface, blockGlue) },
                    count = active.size,
                    apartOf = { i -> reorderCtl.fx(active[minOf(i, Reorder.STAGGER_CAP)].id).apart },
                ) {
                    // the card a finger holds stays composed wherever the list scrolls
                    val draggedAt = if (dragged == null) -1 else active.indexOfFirst { it.id == dragged }
                    for (i in composedRows(window.value, draggedAt, active.size)) {
                        val p = active[i]
                        key(p.id) {
                            val pNow = rememberUpdatedState(p)
                            val rowDisplay = remember(p.id, p.name, p.subtitle, p.icon) {
                                RowDisplay(p.id, p.name, p.subtitle, p.icon)
                            }
                            val savedBands = model.savedBands(p)
                            val canRevert = model.canRevertToSent(p)
                            val isOnDac = p.id in onDac
                            val isCurrent = if (metrics.isTwoPane) p.id == inspectedProfile?.id else p.id == model.currentId
                            val onDacNote = if (isOnDac) simplifiedNote(sender.simplifiedOnDac(model.savedProfile(p))) else null
                            val rowActions = remember(p.id, p.name, actions) {
                                listOf(
                                    RowAction(R.string.library_action_archive, "archive", MaterialIcons.Outlined.Archive, R.string.library_action_archive_description) { actions.archive(pNow.value) },
                                    RowAction(R.string.library_action_edit, "edit", MaterialIcons.Outlined.Edit, R.string.library_action_edit_description) { actions.edit(pNow.value.id) },
                                    RowAction(R.string.library_action_delete, "delete", MaterialIcons.Outlined.Delete, R.string.library_action_delete_description) { actions.delete(pNow.value) },
                                )
                            }
                            val leftActions = remember(p.id, actions) {
                                listOf(
                                    RowAction(R.string.library_action_save, "overwrite_sent", MaterialIcons.Outlined.Save, R.string.library_action_save_description) { actions.saveEdited(pNow.value) },
                                    RowAction(R.string.library_action_restore, "restore_sent", MaterialIcons.Outlined.Restore, R.string.library_action_restore_description) { actions.restoreSent(pNow.value) },
                                )
                            }
                            val onMoveUp = remember(model, p.id, i) { if (i > 0) ({ model.moveActive(p.id, i - 1) }) else null }
                            val onMoveDown = remember(model, p.id, i, active.lastIndex) { if (i < active.lastIndex) ({ model.moveActive(p.id, i + 1) }) else null }
                            val onOpen = remember(p.id) { { side: Side -> if (side != Side.NONE) { openId = p.id; openSide = side } else if (openId == p.id) openId = null } }
                            val onTap = remember<() -> Unit>(actions, p.id, metrics.isTwoPane) {
                                {
                                    if (metrics.isTwoPane) inspectedId = pNow.value.id
                                    else actions.choose(pNow.value)
                                }
                            }
                            val fullAction = remember(actions, p.id, p.name) { { actions.archive(pNow.value) } }
                            val leftFull = remember(actions, p.id) { { actions.overwriteSent(pNow.value) } }
                            SwipeRow(
                                modifier = Modifier.layoutId(i),
                                row = rowDisplay,
                                current = isCurrent,
                                onDac = isOnDac,
                                onDacNote = onDacNote,
                                saved = savedBands,
                                edited = canRevert,
                                shelfForm = model.protocol.shelfForm,
                                shape = rowShape(first = i == 0, last = i == active.lastIndex),
                                hairline = i < active.lastIndex,
                                surface = if (isCurrent) c.surface2 else c.surface,
                                fx = reorderCtl.fx(p.id),
                                first = i == 0,
                                reorder = reorder,
                                onMoveUp = onMoveUp,
                                onMoveDown = onMoveDown,
                                open = if (openId == p.id) openSide else Side.NONE,
                                onOpen = onOpen,
                                onTap = onTap,
                                fullAction = fullAction,
                                rowActions = rowActions,
                                leftActions = leftActions,
                                leftFull = leftFull,
                                coords = rowCoords,
                                nudge = if (p.id == hintId) nudge else 0,
                                onSwipe = markSwiped,
                            )
                        }
                    }
                }
                }
            }
            if (archived.isNotEmpty() && !reorder) {
                item(key = "archive-header") {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                            .height(56.dp)
                            .clickable { onArchiveOpen(!archiveOpen) }
                            .padding(start = SIDE + 6.dp, end = SIDE + 6.dp)
                            .testTag("archive_header"),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(stringResource(R.string.library_archive_header), style = Type.label, color = c.textDim)
                        // the dot and the count as two words, so a right-to-left phone reads them in its own order
                        Spacer(Modifier.width(8.dp))
                        Text("·", style = Type.label, color = c.textMute)
                        Spacer(Modifier.width(6.dp))
                        Text("${archived.size}", style = Type.label, color = c.textMute)
                        Spacer(Modifier.weight(1f))
                        Icon(if (archiveOpen) MaterialIcons.Rounded.ExpandLess else MaterialIcons.Rounded.ExpandMore, null, tint = c.textDim)
                    }
                }
                if (archiveOpen) {
                    item(key = "archive-block") {
                        // the archive lies flat: no shadow, the block's surface at 70 % over the page
                        val window = rememberRowWindow(listState, "archive-block", archiveIndex, archived.size)
                        RowWindow(
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = SIDE)
                                .background(archBg, BLOCK)
                                .testTag("archive_block"),
                            count = archived.size,
                            apartOf = null,
                        ) {
                            for (i in composedRows(window.value, -1, archived.size)) {
                                val p = archived[i]
                                key(p.id) {
                                    val pNow = rememberUpdatedState(p)
                                    val rowDisplay = remember(p.id, p.name, p.subtitle, p.icon) {
                                        RowDisplay(p.id, p.name, p.subtitle, p.icon)
                                    }
                                    val rowActions = remember(p.id, actions) {
                                        listOf(
                                            RowAction(R.string.library_action_unarchive, "restore", MaterialIcons.Outlined.Unarchive, R.string.library_action_unarchive_description) { actions.restore(pNow.value) },
                                            RowAction(R.string.library_action_edit, "edit", MaterialIcons.Outlined.Edit, R.string.library_action_edit_description) { actions.edit(pNow.value.id) },
                                            RowAction(R.string.library_action_delete, "delete", MaterialIcons.Outlined.Delete, R.string.library_action_delete_description) { actions.delete(pNow.value) },
                                        )
                                    }
                                    val onOpen = remember(p.id) { { side: Side -> if (side != Side.NONE) { openId = p.id; openSide = side } else if (openId == p.id) openId = null } }
                                    val onTap = remember<() -> Unit>(actions, p.id, metrics.isTwoPane) {
                                        {
                                            if (metrics.isTwoPane) inspectedId = pNow.value.id
                                            else actions.choose(pNow.value)
                                        }
                                    }
                                    val fullAction = remember(actions, p.id) { { actions.restore(pNow.value) } }
                                    SwipeRow(
                                        modifier = Modifier.layoutId(i),
                                        row = rowDisplay,
                                        current = metrics.isTwoPane && p.id == inspectedProfile?.id,
                                        onDac = p.id in onDac,
                                        onDacNote = if (p.id in onDac) simplifiedNote(sender.simplifiedOnDac(model.savedProfile(p))) else null,
                                        saved = model.savedBands(p),
                                        edited = model.canRevertToSent(p),
                                        shelfForm = model.protocol.shelfForm,
                                        shape = rowShape(first = i == 0, last = i == archived.lastIndex),
                                        hairline = i < archived.lastIndex,
                                        surface = archBg,
                                        under = archBg,
                                        open = if (openId == p.id) openSide else Side.NONE,
                                        onOpen = onOpen,
                                        onTap = onTap,
                                        fullAction = fullAction,
                                        rowActions = rowActions,
                                        coords = rowCoords,
                                        dim = true,
                                        onSwipe = markSwiped,
                                    )
                                }
                            }
                        }
                    }
                }
            }
            if (!metrics.isTwoPane) {
                item(key = "library_settings") {
                    androidx.compose.animation.AnimatedVisibility(visible = !reorder, enter = fadeIn(tween(220)), exit = fadeOut(tween(220))) {
                        LibrarySettingsSection(optionW = optionW)
                    }
                }
                item(key = "foot") {
                    androidx.compose.animation.AnimatedVisibility(visible = !reorder, enter = fadeIn(tween(220)), exit = fadeOut(tween(220))) {
                        LibraryBottomFooter(
                            showProRow = showProRow,
                            isPro = isPro,
                            onUpgradePro = { openId = null; actions.upgradePro() },
                            onAbout = { openId = null; actions.licences() },
                            onSupportOpenFailed = { url -> actions.notice(UiText.res(R.string.support_open_failed, url)) },
                        )
                    }
                }
            }
        }
    }
    if (metrics.isTwoPane) {
        Box(
            Modifier
                .fillMaxHeight()
                .width(1.dp)
                .background(c.grid),
        )
        Column(
            Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(top = top)
                .verticalScroll(detailScroll)
                .padding(bottom = bottom + 12.dp)
                .padding(horizontal = metrics.outerMargin)
                .testTag("library_detail_pane"),
            verticalArrangement = Arrangement.spacedBy(Grid.GAP),
        ) {
            if (inspectedProfile != null) {
                ProfileDetailCard(
                    profile = inspectedProfile,
                    model = model,
                    onDac = inspectedProfile.id in onDac,
                    onDacNote = if (inspectedProfile.id in onDac) simplifiedNote(sender.simplifiedOnDac(model.savedProfile(inspectedProfile))) else null,
                    actions = actions,
                )
            }
            LibrarySettingsSection(optionW = optionW, horizontalPadding = 0.dp)
            LibraryBottomFooter(
                showProRow = showProRow,
                isPro = isPro,
                onUpgradePro = { openId = null; actions.upgradePro() },
                onAbout = { openId = null; actions.licences() },
                onSupportOpenFailed = { url -> actions.notice(UiText.res(R.string.support_open_failed, url)) },
                horizontalPadding = 0.dp,
            )
        }
    }
    }
}

/** Detail pane card for Material 3 List-Detail (Medium / Expanded): exposes curve preview and all Swipe L/P actions directly. */
@Composable
private fun ProfileDetailCard(
    profile: Profile,
    model: AppModel,
    onDac: Boolean,
    onDacNote: String?,
    actions: LibraryActions,
) {
    val c = pal
    val savedBands = model.savedBands(profile)
    val edited = model.canRevertToSent(profile)
    val isArchived = profile.archived
    val preamp = runCatching { profile.effectivePreampDb(model.protocol.shelfForm) }.getOrNull()
    val metaLine = buildList {
        add(pluralStringResource(R.plurals.autoeq_fit_filters, savedBands.size, savedBands.size))
        if (preamp != null) add("${stringResource(R.string.param_preamp)} ${oneDecimalDb(preamp)} dB")
        if (onDac) add(onDacNote?.let { "${stringResource(R.string.library_on_dac)} · $it" } ?: stringResource(R.string.library_on_dac))
        if (edited) add(stringResource(R.string.save_changes_title))
        if (isArchived) add(stringResource(R.string.library_archive_header))
    }.joinToString(" · ")

    Column(
        Modifier
            .fillMaxWidth()
            .lift(BLOCK, Lift.CARD)
            .clip(BLOCK)
            .background(c.surface)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(Radii.M))
                    .background(c.surface2),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    ProfileIcons.of(profile.icon),
                    contentDescription = null,
                    tint = c.accent,
                    modifier = Modifier.size(26.dp),
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(profile.name, style = Type.profileTitle, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (profile.subtitle.isNotBlank()) {
                    Text(profile.subtitle, style = Type.small, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text(metaLine, style = Type.small, color = if (onDac || edited) c.accent else c.textMute, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(96.dp)
                .clip(RoundedCornerShape(Radii.M))
                .background(c.track)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            ResponseThumb(savedBands, model.protocol.shelfForm, c.accent, Modifier.fillMaxSize())
        }
        AppButton(
            text = stringResource(R.string.library_detail_open_eq),
            onClick = { actions.choose(profile) },
            modifier = Modifier.fillMaxWidth().testTag("detail_open_eq"),
            primary = true,
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Grid.GAP)) {
            AppButton(
                text = stringResource(R.string.library_detail_edit_export),
                onClick = { actions.edit(profile.id) },
                modifier = Modifier.weight(1f).testTag("detail_edit"),
            )
            if (!isArchived) {
                AppButton(
                    text = stringResource(R.string.library_action_save),
                    onClick = { actions.saveEdited(profile) },
                    enabled = edited,
                    modifier = Modifier.weight(1f).testTag("detail_save"),
                )
            } else {
                AppButton(
                    text = stringResource(R.string.library_action_unarchive),
                    onClick = { actions.restore(profile) },
                    modifier = Modifier.weight(1f).testTag("detail_unarchive"),
                )
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Grid.GAP)) {
            if (!isArchived) {
                AppButton(
                    text = stringResource(R.string.library_action_restore),
                    onClick = { actions.restoreSent(profile) },
                    enabled = edited,
                    modifier = Modifier.weight(1f).testTag("detail_restore"),
                )
                AppButton(
                    text = stringResource(R.string.library_action_archive),
                    onClick = { actions.archive(profile) },
                    modifier = Modifier.weight(1f).testTag("detail_archive"),
                )
            }
            AppButton(
                text = stringResource(R.string.library_action_delete),
                onClick = { actions.delete(profile) },
                modifier = Modifier.weight(1f).testTag("detail_delete"),
            )
        }
    }
}

/** Top action bar: prominent accent CTA to create/import a profile (long-press triggers Save All), compact Backup, and Reorder toggle. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LibraryActionBar(
    reorder: Boolean,
    canReorder: Boolean,
    onNewProfile: () -> Unit,
    onSyncAll: () -> Unit,
    onBackup: () -> Unit,
    onToggleReorder: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = pal
    val haptics = LocalHaptics.current
    val shape = RoundedCornerShape(Radii.M)
    if (reorder) {
        AppButton(
            text = stringResource(R.string.library_reorder_done),
            onClick = { haptics.segTap(); onToggleReorder() },
            modifier = modifier.fillMaxWidth().testTag("library_reorder_done"),
            primary = true,
        )
        return
    }
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Grid.GAP)) {
        Box(
            Modifier
                .weight(1f)
                .height(48.dp)
                .lift(shape, Lift.RAISED)
                .clip(shape)
                .background(c.accent)
                .combinedClickable(
                    role = Role.Button,
                    onClick = { haptics.tap(); onNewProfile() },
                    onLongClick = { haptics.longPress(); onSyncAll() },
                )
                .padding(horizontal = 14.dp)
                .testTag("empty_slot"),
            contentAlignment = Alignment.Center,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(MaterialIcons.Rounded.Add, contentDescription = null, tint = c.onAccent, modifier = Modifier.size(19.dp))
                BasicText(
                    text = stringResource(R.string.library_new_profile),
                    style = Type.segment.copy(color = c.onAccent),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    autoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = Type.segment.fontSize, stepSize = 1.sp),
                )
            }
        }
        Box(
            Modifier
                .height(48.dp)
                .lift(shape, Lift.RAISED)
                .clip(shape)
                .background(c.surface)
                .border(1.dp, c.track, shape)
                .clickable(role = Role.Button) { haptics.tap(); onBackup() }
                .padding(horizontal = 14.dp)
                .testTag("library_backup"),
            contentAlignment = Alignment.Center,
        ) {
            BasicText(
                text = stringResource(R.string.library_backup_short),
                style = Type.segment.copy(color = c.text),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                autoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = Type.segment.fontSize, stepSize = 1.sp),
            )
        }
        if (canReorder) {
            Box(
                Modifier
                    .size(48.dp)
                    .lift(shape, Lift.RAISED)
                    .clip(shape)
                    .background(c.surface)
                    .border(1.dp, c.track, shape)
                    .clickable(role = Role.Button) { haptics.segTap(); onToggleReorder() }
                    .testTag("library_reorder"),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    MaterialIcons.Rounded.SwapVert,
                    contentDescription = stringResource(R.string.library_reorder_short),
                    tint = c.text,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

/**
 * Pins the last item (Support + About footer) to the bottom of the viewport while items fit on screen;
 * as profile count grows, the spacer shrinks smoothly down to the footer's own [Grid.GROUP] top gap.
 */
private object BottomPinnedFooterArrangement : Arrangement.Vertical {
    override fun Density.arrange(totalSize: Int, sizes: IntArray, outPositions: IntArray) {
        if (sizes.isEmpty()) return
        var y = 0
        for (i in 0 until sizes.lastIndex) {
            outPositions[i] = y
            y += sizes[i]
        }
        val last = sizes.lastIndex
        outPositions[last] = maxOf(y, totalSize - sizes[last])
    }
}

/**
 * App settings card (USB auto-attach & Haptics) directly under the profile lists.
 */
@Composable
private fun LibrarySettingsSection(optionW: Dp, horizontalPadding: Dp = SIDE) {
    val c = pal
    Column(
        Modifier
            .fillMaxWidth()
            .padding(start = horizontalPadding, end = horizontalPadding, top = Grid.GROUP)
            .lift(BLOCK, Lift.CARD)
            .background(c.surface, BLOCK)
            .testTag("library_foot"),
    ) {
        UsbAttachRow(optionW)
        FootHairline()
        HapticsRow(optionW)
    }
}

/**
 * Pinned bottom footer separated from profiles/settings: Support (Buy Me a Coffee) card and About link.
 */
@Composable
private fun LibraryBottomFooter(
    showProRow: Boolean,
    isPro: Boolean,
    onUpgradePro: () -> Unit,
    onAbout: () -> Unit,
    onSupportOpenFailed: (String) -> Unit,
    horizontalPadding: Dp = SIDE,
) {
    val c = pal
    Column(Modifier.fillMaxWidth().padding(top = Grid.GROUP)) {
        if (showProRow) {
            AppButton(
                text = stringResource(if (isPro) R.string.pro_status_active else R.string.pro_unlock_cta),
                onClick = onUpgradePro,
                primary = !isPro,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalPadding)
                    .padding(bottom = Grid.GAP)
                    .testTag("library_pro_button"),
            )
        }
        if (BuildConfig.SHOW_DONATE_LINKS) {
            SupportCoffeeCard(
                modifier = Modifier.padding(horizontal = horizontalPadding),
                onOpenFailed = onSupportOpenFailed,
            )
        }
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalPadding)
                .height(Grid.ROW)
                .clip(BLOCK)
                .clickable(onClick = onAbout)
                .testTag("licences"),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "${stringResource(R.string.library_about)} · $appVersionLabel",
                style = Type.small, color = c.textMute, maxLines = 2, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/**
 * The block's own drawing: its shadow and its surface, under one alpha ([glue]: 1 = glued into the block, 0 = the cards are apart). Drawn in the block's draw scope, so no child
 * of the block's full height is measured for it (a child has fixed constraints, and Compose cannot hold a height over 262 143 px in them: about 1 560 rows).
 */
private fun DrawScope.drawBlockSurface(shadow: DrawScope.() -> Unit, surface: Color, glue: Float) {
    if (glue <= 0f) return
    val outline = BLOCK.createOutline(size, layoutDirection, this)
    if (glue >= 1f) {
        shadow()
        drawOutline(outline, surface)
        return
    }
    // between the two, as the graphicsLayer alpha of the box that used to hold it: the shadow and the surface are one picture with one alpha, and - as that layer was -
    // cut at the block's own bounds (the shadow outside them is away while the block is part way; the owner's REORDER was tuned with that, so it stays)
    drawIntoCanvas { canvas ->
        val paint = Paint().apply { alpha = glue }
        canvas.saveLayer(Rect(0f, 0f, size.width, size.height), paint)
        shadow()
        drawOutline(outline, surface)
        canvas.restore()
    }
}

/** The layout id of the empty slot in a block's [RowWindow]; the id of a row is its index. */
private const val SLOT_ID = -1
/** A block with up to this many rows composes all of them (a normal library is exactly what it was); a bigger one only a window ([rememberRowWindow]). */
private const val ALL_ROWS = 48
/** The window moves in steps of this many rows, so a scroll recomposes the block only now and then. */
private const val WINDOW_STEP = 8
/** Rows composed beyond the screen's rows on each side (after the step rounding). */
private const val WINDOW_MARGIN = 10

/** The rows [lo] until [hi] of a block are composed. */
@Immutable
private data class RowRange(val lo: Int, val hi: Int)

/**
 * Which rows of the block that is the list item [itemKey], at [itemIndex] (with [count] rows), to compose: the rows on the screen, [WINDOW_MARGIN] more on each side, in steps of [WINDOW_STEP].
 * The band on screen is taken from the list's layout (the block's offset, the viewport; before the first layout the list's scroll offset and the screen's height), widened by the list's content padding -
 * rows under the top padding are still visible - and, as the rows' pitch differs while REORDER parts the cards (64 dp up to 72 dp), by the pitch of the closest packing at the top
 * and of the widest at the bottom, so no visible row can be missing. A block above the first visible item shows its last rows, one below the screen its first.
 */
@Composable
private fun rememberRowWindow(listState: LazyListState, itemKey: Any, itemIndex: Int, count: Int): State<RowRange> {
    val density = LocalDensity.current
    val screenPx = LocalWindowInfo.current.containerSize.height.toFloat()
    val rowPx = with(density) { ROW_H.toPx() }
    val pitchPx = rowPx + with(density) { Reorder.GAP_DP.dp.toPx() }
    return remember(listState, itemKey, itemIndex, count, rowPx, pitchPx, screenPx) {
        derivedStateOf {
            if (count <= ALL_ROWS) return@derivedStateOf RowRange(0, count)
            val info = listState.layoutInfo
            val viewport = info.viewportSize.height.takeIf { it > 0 } ?: screenPx.toInt()
            // by key: when an item above the block comes or goes (the report cards when REORDER toggles) the block's index changes before the list has laid out again
            val me = info.visibleItemsInfo.firstOrNull { it.key == itemKey }
            val screenRows = ceil(viewport / rowPx).toInt() + 2
            val first: Int
            val last: Int
            when {
                me != null -> {
                    val a = (-me.offset - info.beforeContentPadding).toFloat()
                    val b = (-me.offset + viewport + info.afterContentPadding).toFloat()
                    first = floor(a / pitchPx).toInt() - 1
                    last = ceil(b / rowPx).toInt() + 1
                }
                // before the first layout (a list that is restored after the activity was recreated knows where it stands, but has laid nothing out yet): the block is the first
                // visible item, scrolled by the offset
                listState.firstVisibleItemIndex == itemIndex -> {
                    val a = listState.firstVisibleItemScrollOffset.toFloat()
                    first = floor(a / pitchPx).toInt() - 1
                    last = ceil((a + viewport) / rowPx).toInt() + 1
                }
                listState.firstVisibleItemIndex > itemIndex -> { first = count - screenRows; last = count }
                else -> { first = 0; last = screenRows }
            }
            val lo = (first.coerceAtLeast(0) / WINDOW_STEP) * WINDOW_STEP - WINDOW_MARGIN
            val hi = ((last.coerceAtMost(count) + WINDOW_STEP - 1) / WINDOW_STEP) * WINDOW_STEP + WINDOW_MARGIN
            RowRange(lo.coerceAtLeast(0), hi.coerceAtMost(count))
        }
    }
}

/** The indexes of the rows to compose, ascending: the window and, outside it, the row of [extra] (the dragged card; -1 for none). */
private fun composedRows(window: RowRange, extra: Int, count: Int): List<Int> {
    val hi = window.hi.coerceAtMost(count)
    val lo = window.lo.coerceAtMost(hi)
    val rows = ArrayList<Int>(hi - lo + 1)
    if (extra in 0 until lo) rows.add(extra)
    for (i in lo until hi) rows.add(i)
    if (extra in hi until count) rows.add(extra)
    return rows
}

/**
 * The rows of a block, each at its place, whatever rows are composed: row i stands at y(i) = the heights of the rows above, a row being [ROW_H] plus the gap REORDER opens under it
 * (round(gap * apart), as the row's own layout reports it), the empty slot ([SLOT_ID]) after the last row. The height is reported by [layout] alone - no child, [Modifier.height] or
 * spacer holds it, as every one of them would pass it through Constraints, which cannot hold a height over 262 143 px. [apartOf] is how far row i has come apart (null: no gaps,
 * the archive); every row from [Reorder.STAGGER_CAP] on moves as the row at that index does, so y(i) is a sum of that many terms, not of all the rows.
 */
@Composable
private fun RowWindow(modifier: Modifier, count: Int, apartOf: ((Int) -> Float)?, content: @Composable () -> Unit) {
    val gapPx = with(LocalDensity.current) { Reorder.GAP_DP.dp.toPx() }
    Layout(content, modifier) { measurables, cs ->
        val w = cs.maxWidth
        val rc = Constraints(maxWidth = w)
        val rowH = ROW_H.roundToPx()
        fun gap(i: Int) = if (apartOf == null) 0 else (gapPx * apartOf(i)).roundToInt()
        val head = minOf(count, Reorder.STAGGER_CAP)
        val above = IntArray(head + 1)
        for (k in 0 until head) above[k + 1] = above[k] + gap(k)
        val tail = if (count > Reorder.STAGGER_CAP) gap(Reorder.STAGGER_CAP) else 0
        fun y(i: Int) = i * rowH + if (i <= head) above[i] else above[head] + (i - head) * tail
        val placed = measurables.map { (it.layoutId as Int) to it.measure(rc) }
        val slotH = placed.firstOrNull { it.first == SLOT_ID }?.second?.height ?: 0
        layout(w, y(count) + slotH) {
            for ((id, pl) in placed) pl.place(0, if (id == SLOT_ID) y(count) else y(id))
        }
    }
}

/** The corners of a row inside its block: the block's own on its first and last row, square between them. */
private fun rowShape(first: Boolean, last: Boolean): Shape = RoundedCornerShape(
    topStart = if (first) Radii.L else 0.dp, topEnd = if (first) Radii.L else 0.dp,
    bottomStart = if (last) Radii.L else 0.dp, bottomEnd = if (last) Radii.L else 0.dp,
)

@Composable
private fun FootHairline() {
    // edge to edge (maintainer 25.11.2026: a line that starts after the icon column and ends at the edge looks lopsided)
    Box(Modifier.fillMaxWidth().height(1.dp).background(pal.grid))
}

/**
 * LIBRARY and the connect chip on the right (tap = connect, long-press = service, as before: connecting is more frequent than managing the library);
 * under the title, only while a DAC is connected, its name and the profile on it ("TANCHJIM SPACE II · NIGHTFALL ON DAC", the profile part in accent).
 */
@Composable
private fun LibraryHeader(model: AppModel, device: DeviceController, onDac: Set<String>, actions: LibraryActions, reorder: Boolean, unknown: UnknownDac?, unknownAlways: Boolean) {
    val c = pal
    val connected = device.link == Link.CONNECTED
    val subtitle: AnnotatedString
    val subtitleTag: String?
    when {
        reorder -> {
            subtitle = AnnotatedString(stringResource(R.string.library_drag_to_reorder))
            subtitleTag = "drag_to_reorder"
        }
        connected -> {
            // twins (the same EQ under two names) are all ON DAC: the current one when it is among them, else the first in the library
            val profile = if (onDac.isEmpty()) null else device.fosiUserSlotName
                ?: (model.current?.takeIf { it.id in onDac } ?: model.profiles.firstOrNull { it.id in onDac })?.name
            val onDacWord = stringResource(R.string.library_on_dac)
            val profilePart = profile?.let { stringResource(R.string.library_header_on_dac, it, onDacWord) }
            val countPart = pluralStringResource(R.plurals.library_profiles_saved, model.profiles.size, model.profiles.size)
            subtitle = buildAnnotatedString {
                append(countPart)
                if (profilePart != null) {
                    append(" · ")
                    withStyle(SpanStyle(color = c.accent)) { append(profilePart) }
                }
            }
            subtitleTag = "library_dac_line"
        }
        else -> {
            subtitle = AnnotatedString(
                pluralStringResource(R.plurals.library_offline_profiles, model.profiles.size, model.profiles.size)
            )
            subtitleTag = null
        }
    }
    Column {
        TabHeader(
            title = stringResource(R.string.page_library),
            subtitle = subtitle,
            modifier = Modifier.padding(horizontal = SIDE),
            subtitleTag = subtitleTag,
            subtitleColor = if (reorder) c.textMute else c.textDim,
            trailing = {
                DeviceStatus(device, actions::service, unknown = unknown, onReport = actions::report, unknownAlways = unknownAlways)
            },
        )
        Spacer(Modifier.height(Grid.GAP))
    }
}

/**
 * The card of a USB audio device that looks like a DAC with an EQ channel and that HeadphonesShape PEQ does not support (maintainer 29.11.2026): above the profiles, raised, the accent edge of a selected
 * profile on its left, a dongle icon, the USB name of the device in capitals, NOT SUPPORTED BY CONTOUR YET, and ADD in the accent colour on the right; TEST DID NOT FINISH and RESTORE EQ when a test left its band on the DAC. A tap opens the ADD sheet.
 */
@Composable
private fun ReportCard(d: UnknownDac, owed: Boolean, onClick: () -> Unit) {
    val c = pal
    val haptics = LocalHaptics.current
    val rejected = !owed && d.rejection(androidx.compose.ui.platform.LocalContext.current) != null
    val title = (d.name?.takeIf { it.isNotBlank() } ?: DeviceReport.fallbackName(d)).uppercase()
    val edge = with(LocalDensity.current) { 4.dp.toPx() }
    val rtl = layoutSign() < 0f
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = SIDE, end = SIDE, bottom = Grid.GAP)
            .height(ROW_H)
            .lift(BLOCK, Lift.CARD)
            .clip(BLOCK)
            .background(c.surface)
            .drawBehind { drawRect(c.accent, Offset(if (rtl) size.width - edge else 0f, 0f), Size(edge, size.height)) }
            .clickable(role = Role.Button) { haptics.tap(); onClick() }
            .padding(horizontal = ROW_PAD)
            .testTag("report_card"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(ICON_COL), contentAlignment = Alignment.CenterStart) {
            Icon(DongleIcon, contentDescription = null, tint = c.accent, modifier = Modifier.size(24.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
            Text(title, style = ROW_NAME, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(2.dp))
            Text(stringResource(if (owed) R.string.report_card_owed else if (rejected) R.string.rejected_title else R.string.report_card_status), style = Type.sub, color = c.textDim, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        if (!rejected) {
            Spacer(Modifier.width(10.dp))
            Text(stringResource(if (owed) R.string.report_card_restore else R.string.report_card_action), style = Type.sub, color = c.accent, maxLines = 1)
        }
    }
}

/**
 * The card of an added (TEST) DAC after the unplug test: the DAC's name, EQ STAYED AFTER UNPLUGGING or EQ LOST AFTER UNPLUGGING, and REPORT in the accent colour. It looks like [ReportCard]. A tap on REPORT opens the sheet of the verdict (the tester's answers, then REPORT, which opens the report page with the result in the link:
 * `verify.replugTested`, `persistedAfterReplug`) and the card goes with that REPORT. Only REPORT and the X (an icon, no caption) act: a tap beside them and a swipe leave the card where it is, so it is not closed by a slip (maintainer 06.12.2026).
 */
@Composable
private fun TestCard(card: io.github.tom3k5.headphonesshapepeq.usb.TestWatch.Card, onNotice: (UiText) -> Unit) {
    val c = pal
    val context = androidx.compose.ui.platform.LocalContext.current
    val haptics = LocalHaptics.current
    val edge = with(LocalDensity.current) { 4.dp.toPx() }
    val rtl = layoutSign() < 0f
    fun dismiss() = io.github.tom3k5.headphonesshapepeq.usb.TestWatch.dismiss(context.applicationContext, card)
    // REPORT opens the sheet of the verdict (maintainer 09.12.2026: the questions of the report are asked on this path too); the sheet's REPORT opens the page, and the card and the sheet go with it
    fun send() { if (!io.github.tom3k5.headphonesshapepeq.usb.TestWatch.showGuide(card)) onNotice(UiText.res(R.string.test_card_not_opened)) }
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = SIDE, end = SIDE, bottom = Grid.GAP)
            .height(ROW_H)
            .lift(BLOCK, Lift.CARD)
            .clip(BLOCK)
            .background(c.surface)
            .drawBehind { drawRect(c.accent, Offset(if (rtl) size.width - edge else 0f, 0f), Size(edge, size.height)) }
            .padding(start = ROW_PAD)
            .testTag("test_card"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(ICON_COL), contentAlignment = Alignment.CenterStart) {
            Icon(DongleIcon, contentDescription = null, tint = c.accent, modifier = Modifier.size(24.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
            Text(card.name.uppercase(), style = ROW_NAME, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(2.dp))
            Text(stringResource(if (card.kept) R.string.test_card_kept else R.string.test_card_lost), style = Type.sub, color = c.textDim, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.testTag("test_card_status"))
        }
        // REPORT and the X are the only places that act; each has the full 56 dp of the row grid as its touch target
        Box(
            Modifier.height(Grid.ROW).clickable(role = Role.Button) { haptics.tap(); send() }.padding(horizontal = 10.dp).testTag("test_card_report"),
            contentAlignment = Alignment.Center,
        ) { Text(stringResource(R.string.test_card_action), style = Type.sub, color = c.accent, maxLines = 1) }
        Box(
            Modifier.size(Grid.ROW).clickable(role = Role.Button) { haptics.tap(); dismiss() }.testTag("test_card_close"),
            contentAlignment = Alignment.Center,
        ) { Icon(MaterialIcons.Rounded.Close, contentDescription = stringResource(R.string.action_close), tint = c.textDim, modifier = Modifier.size(20.dp)) }
    }
}

/** A button behind a swipe: [labelRes] under its icon, [descriptionRes] its accessibility action. */
class RowAction(@StringRes val labelRes: Int, val tag: String, val icon: ImageVector, @StringRes val descriptionRes: Int, val run: () -> Unit)

/** Library-visible fields of a [Profile] so active rows skip recomposition when only live Tune slider bands change. */
@Immutable
private data class RowDisplay(val id: String, val name: String, val subtitle: String, val icon: String)

/** Which strip of a [SwipeRow] stands open: the left one (SAVE / RESTORE, a rightward drag) or the right one (ARCHIVE / DELETE, a leftward drag). */
private enum class Side { NONE, LEFT, RIGHT }

/**
 * One library row. Its own gestures are a LEFTWARD swipe (reveal the right strip: [rowActions], past fullAt = [fullAction]),
 * for an active profile also a RIGHTWARD swipe (the mirror: reveal the left strip [leftActions], past fullAt = [leftFull],
 * which says whether it did anything), and a tap / long-press. A row without [leftActions] leaves a rightward swipe to
 * the pager (-> Tune). [surface] is the row's own colour (opaque: the strips lie under it); [shape] its corners in the block.
 */
@Composable
private fun SwipeRow(
    modifier: Modifier = Modifier,
    row: RowDisplay?,
    current: Boolean,
    onDac: Boolean,
    /** After ON DAC when the DAC holds a simplified version: "SIMPLIFIED 10 TO 8 BANDS" ([simplifiedNote]). */
    onDacNote: String? = null,
    open: Side,
    onOpen: (Side) -> Unit,
    onTap: () -> Unit,
    fullAction: () -> Unit,
    rowActions: List<RowAction>,
    coords: HashMap<String, Rect>,
    shape: Shape,
    hairline: Boolean,
    surface: Color,
    /** The block's colour: what a sliding row reveals around the action pills. */
    under: Color = pal.surface,
    leftActions: List<RowAction> = emptyList(),
    leftFull: () -> Boolean = { false },
    dim: Boolean = false,
    nudge: Int = 0,
    onSwipe: () -> Unit = {},
    saved: List<Band>? = null,
    edited: Boolean = false,
    /** The shelf form of the attached DAC ([ShelfForm]): the curve of the row is drawn in it. */
    shelfForm: ShelfForm,
    /** An active row's motion in REORDER ([Reorder]); null for the archive and the empty slot. */
    fx: RowFx? = null,
    /** The first row of the block (its top corners are the block's). */
    first: Boolean = false,
    /** REORDER PROFILES is on: no swipes, taps or long-presses on the row (the screen's own gesture lifts the cards). */
    reorder: Boolean = false,
    /** TalkBack: Move up / Move down (null at the ends). */
    onMoveUp: (() -> Unit)? = null,
    onMoveDown: (() -> Unit)? = null,
) {
    val c = pal
    val haptics = LocalHaptics.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    // A right-to-left phone mirrors the row, as Material's swipe-to-dismiss does (start to end, end to start): ARCHIVE / DELETE stand at the
    // left edge behind a rightward swipe, SAVE / RESTORE at the right edge behind a leftward one. [offset] is in the layout's direction
    // ([Modifier.offset] flips it), so a finger's x is turned once at the input and everything below - the strips, the full swipe, the haptics,
    // the hint - stays as written: "left" and "right" in this code are the layout's start and end.
    val sign = layoutSign()
    val reveal = with(density) { (actionWidth(rowActions.size) * rowActions.size).toPx() }
    val revealLeft = if (leftActions.isEmpty()) 0f else with(density) { (actionWidth(leftActions.size) * leftActions.size).toPx() }
    val hop = with(density) { 20.dp.toPx() }
    var width by remember { mutableIntStateOf(1) }
    var offset by remember { mutableFloatStateOf(0f) } // negative = the right strip is showing, positive = the left one
    var anim by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    var nudging by remember { mutableStateOf(false) }
    var fullSwipeStart by remember { mutableStateOf<Float?>(null) }
    // 0..1: past the full-action point the first action takes over the whole revealed width (one per strip)
    val arm = remember { Animatable(0f) }
    val armLeft = remember { Animatable(0f) }
    val revealNow = rememberUpdatedState(reveal)
    val revealLeftNow = rememberUpdatedState(revealLeft)
    val fullMargin = with(density) { FULL_MARGIN.toPx() }

    // the full-action point of a strip (maintainer 13.10.2026: 55 % alone fired too easily): 55 % of the row, but always past
    // the settled-open strip by a margin, so on a narrow phone an open strip is never armed and a small drag cannot fire it
    fun fullAt(strip: Float) = maxOf(0.55f * width, strip + fullMargin)

    fun animateTo(target: Float) {
        anim?.cancel()
        anim = scope.launch { animate(offset, target) { v, _ -> offset = v } }
    }

    val resting = rememberUpdatedState(when (open) {
        Side.NONE -> 0f
        Side.RIGHT -> -reveal
        Side.LEFT -> revealLeft
    })
    LaunchedEffect(open, reveal, revealLeft) {
        if (offset != resting.value || anim?.isActive == true) animateTo(resting.value)
    }

    // Arming the full swipe is a threshold the finger crosses (maintainer 14.11.2026): the snap of the bowstring when it arms ([SwipeFeel] draws the tension on
    // the way), a soft tick when the finger takes it back while still dragging (not when the drag ends, which also disarms).
    LaunchedEffect(fullMargin) {
        var was = false
        snapshotFlow { fullSwipeArmed(-offset, fullAt(revealNow.value), fullSwipeStart) }.distinctUntilChanged().collectLatest { armed ->
            if (armed) haptics.swipeSnap() else if (was && fullSwipeStart != null) haptics.threshold(false)
            was = armed
            arm.animateTo(if (armed) 1f else 0f, spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMedium))
        }
    }
    LaunchedEffect(fullMargin) {
        var was = false
        snapshotFlow { fullSwipeArmed(offset, fullAt(revealLeftNow.value), fullSwipeStart) }.distinctUntilChanged().collectLatest { armed ->
            if (armed) haptics.swipeSnap() else if (was && fullSwipeStart != null) haptics.threshold(false)
            was = armed
            armLeft.animateTo(if (armed) 1f else 0f, spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMedium))
        }
    }

    // the swipe hint: the closed row hops left twice, a small bounce, and the actions behind it peek out
    LaunchedEffect(nudge) {
        if (nudge == 0 || reorder || open != Side.NONE || offset != 0f || anim?.isActive == true) return@LaunchedEffect
        anim = scope.launch {
            nudging = true
            try {
                val back = spring<Float>(dampingRatio = 0.5f, stiffness = Spring.StiffnessMediumLow)
                animate(0f, -hop, animationSpec = tween(170, easing = FastOutSlowInEasing)) { v, _ -> offset = v }
                animate(offset, 0f, animationSpec = back) { v, _ -> offset = v }
                delay(70)
                animate(offset, -hop * 0.55f, animationSpec = tween(140, easing = FastOutSlowInEasing)) { v, _ -> offset = v }
                animate(offset, 0f, animationSpec = back) { v, _ -> offset = v }
            } finally {
                nudging = false
            }
        }
    }

    val openNow = rememberUpdatedState(open)
    val swipe = rememberUpdatedState(onSwipe)
    val tap = rememberUpdatedState(onTap)
    val full = rememberUpdatedState(fullAction)
    val fullLeft = rememberUpdatedState(leftFull)
    val hasLeft = rememberUpdatedState(leftActions.isNotEmpty())
    val setOpen = rememberUpdatedState(onOpen)
    val name = row?.name ?: "empty_slot"
    // the accessibility words of the row (the semantics block below is not composable)
    val rtl = sign < 0f
    val rowDescription = when {
        row == null -> stringResource(if (rtl) R.string.library_row_new_rtl else R.string.library_row_new)
        dim -> stringResource(if (edited) R.string.library_row_archived_edited else R.string.library_row_archived, row.name)
        rtl -> stringResource(if (edited) R.string.library_row_normal_edited_rtl else R.string.library_row_normal_rtl, row.name)
        else -> stringResource(if (edited) R.string.library_row_normal_edited else R.string.library_row_normal, row.name)
    }
    val tapLabel = stringResource(if (row == null) R.string.library_row_create else R.string.library_row_select)
    val actionDescriptions = (rowActions + leftActions).map { stringResource(it.descriptionRes) }
    val moveUpLabel = stringResource(R.string.library_move_up)
    val moveDownLabel = stringResource(R.string.library_move_down)
    val reorderNow = rememberUpdatedState(reorder)
    val shadowAlpha = c.shadowAlpha
    // one set of shadow bitmaps for every card (the breathing shadow below), not a new one per frame (Theme.kt, ShadowSteps)
    val cardShadow = rememberShadowSteps(RoundedCornerShape(Radii.L), c.shadow)
    val gapPx = with(density) { Reorder.GAP_DP.dp.toPx() }
    val rCard = with(density) { Radii.L.toPx() }
    val liftedColor = c.surface2
    val rowId = row?.id ?: NEW_SLOT_ID
    DisposableEffect(rowId, coords) { onDispose { coords.remove(rowId) } }
    val gridColor = c.grid

    Box(
        modifier
            .fillMaxWidth()
            // REORDER: an 8 dp gap opens under every card; the dragged card is placed above the others
            .let {
                if (fx == null) it else it.layout { m, cs ->
                    val pl = m.measure(cs)
                    layout(pl.width, pl.height + (gapPx * fx.apart).roundToInt()) { pl.place(0, 0, zIndex = fx.z) }
                }
            }
            .height(ROW_H)
            .onSizeChanged { width = it.width }
            .onGloballyPositioned { coords[rowId] = it.boundsInWindow() }
            .let {
                if (fx == null) it.clip(shape) else it
                    .graphicsLayer {
                        translationY = fx.dy
                        rotationZ = fx.rot
                        scaleX = fx.sx
                        scaleY = fx.sy
                        transformOrigin = TransformOrigin(fx.pivotX, 0.5f)
                    }
                    // the card's own shadow: RAISED when apart, breathing to HERO, HERO while dragged
                    .steppedShadow(
                        cardShadow,
                        radiusDp = { 6f + 8f * fx.shadow },
                        offsetYDp = { 2f + 3f * fx.shadow },
                        alpha = { 0.55f * shadowAlpha * fx.apart },
                    )
                    // the block's corners on its first row, a card's (Radii.L) corners when apart
                    .graphicsLayer {
                        val a = fx.apart
                        val top = if (first) rCard else rCard * a
                        val bottom = rCard * a
                        this.shape = RoundedCornerShape(top, top, bottom, bottom)
                        clip = true
                    }
            }
            // the block under the row: the revealed strips show it around their pills
            .background(under)
            .pointerInput(rowId, sign, reorder, reveal, revealLeft) {
                if (reorder) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val slop = viewConfiguration.touchSlop
                    // the strip the row stands open on (a row caught mid-slide counts as open)
                    val side0 = when {
                        openNow.value != Side.NONE -> openNow.value
                        offset < -1f && !nudging -> Side.RIGHT
                        offset > 1f -> Side.LEFT
                        else -> Side.NONE
                    }
                    val wasOpen = side0 != Side.NONE
                    var dragSide = side0
                    var total = Offset.Zero
                    // 0 = still undecided, 1 = up (tap), 2 = drag (ours), 3 = not ours
                    val phase = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                        while (true) {
                            val ev = awaitPointerEvent()
                            val ch = ev.changes.firstOrNull { it.id == down.id } ?: return@withTimeoutOrNull 3
                            if (ch.changedToUp()) return@withTimeoutOrNull if (ch.isConsumed) 3 else 1
                            if (ch.isConsumed) return@withTimeoutOrNull 3
                            total += ch.positionChange().let { Offset(it.x * sign, it.y) }
                            if (total.getDistance() > slop) {
                                val horizontal = abs(total.x) > abs(total.y)
                                return@withTimeoutOrNull if (horizontal && (wasOpen || total.x < 0 || hasLeft.value)) {
                                    // an open row keeps its side: a drag the other way only closes it
                                    if (!wasOpen) dragSide = if (total.x < 0) Side.RIGHT else Side.LEFT
                                    ch.consume()
                                    2
                                } else {
                                    3
                                }
                            }
                        }
                        @Suppress("UNREACHABLE_CODE")
                        3
                    }
                    when (phase) {
                        null -> Unit
                        1 -> if (wasOpen) setOpen.value(Side.NONE) else tap.value()
                        2 -> {
                            anim?.cancel()
                            swipe.value()
                            // A short reveal may settle past 55% on a narrow row. An active drag must extend
                            // beyond its starting reveal to arm; settling and closing cannot fire the action.
                            fullSwipeStart = if (wasOpen) abs(offset) else 0f
                            val lo = if (dragSide == Side.RIGHT) -width.toFloat() else 0f
                            val hi = if (dragSide == Side.LEFT) width.toFloat() else 0f
                            var x = offset + total.x
                            val right = dragSide == Side.RIGHT
                            // the tension of the swipe follows the row: how far it is towards the full-action point, and how far it moved
                            val tension = SwipeFeel(haptics)
                            val feelTension = {
                                val shownNow = if (right) -offset else offset
                                val fullPx = fullAt(if (right) revealNow.value else revealLeftNow.value)
                                tension.move(shownNow, fullPx, fullSwipeArmed(shownNow, fullPx, fullSwipeStart))
                            }
                            tension.start(abs(offset))
                            var released = false
                            val fireFull = try {
                                offset = x.coerceIn(lo, hi)
                                feelTension()
                                while (true) {
                                    val ev = awaitPointerEvent()
                                    val ch = ev.changes.firstOrNull { it.id == down.id } ?: return@awaitEachGesture
                                    if (ch.changedToUp()) { released = true; break }
                                    if (!ch.pressed || ch.isConsumed) return@awaitEachGesture
                                    x += ch.positionChange().x * sign
                                    ch.consume()
                                    offset = x.coerceIn(lo, hi)
                                    feelTension()
                                }
                                fullSwipeArmed(if (dragSide == Side.RIGHT) -offset else offset,
                                    fullAt(if (dragSide == Side.RIGHT) revealNow.value else revealLeftNow.value), fullSwipeStart)
                            } finally {
                                fullSwipeStart = null
                                if (!released) offset = resting.value
                            }
                            val shown = if (dragSide == Side.RIGHT) -offset else offset
                            val strip = if (dragSide == Side.RIGHT) revealNow.value else revealLeftNow.value
                            when {
                                fireFull -> {
                                    setOpen.value(Side.NONE)
                                    anim?.cancel()
                                    offset = 0f
                                    scope.launch { arm.snapTo(0f); armLeft.snapTo(0f) }
                                    if (dragSide == Side.RIGHT) {
                                        haptics.commit()
                                        full.value()
                                    } else if (fullLeft.value()) {
                                        haptics.commit()
                                    }
                                }
                                shown > strip / 2 -> {
                                    setOpen.value(dragSide)
                                    animateTo(if (dragSide == Side.RIGHT) -strip else strip)
                                }
                                else -> {
                                    setOpen.value(Side.NONE)
                                    animateTo(0f)
                                }
                            }
                        }
                        else -> Unit
                    }
                    // a touch that lands mid-hop settles the row instead of leaving it ajar
                    if (phase != 2 && openNow.value == Side.NONE && offset != 0f && anim?.isActive != true) animateTo(0f)
                }
            }
            .semantics(mergeDescendants = true) {
                selected = current
                contentDescription = rowDescription
                onClick(label = tapLabel) { if (!reorderNow.value) tap.value(); !reorderNow.value }
                val moves = listOfNotNull(
                    onMoveUp?.let { CustomAccessibilityAction(moveUpLabel) { it(); true } },
                    onMoveDown?.let { CustomAccessibilityAction(moveDownLabel) { it(); true } },
                )
                customActions = moves + if (reorder) emptyList() else (rowActions + leftActions).mapIndexed { index, a ->
                    CustomAccessibilityAction(actionDescriptions[index]) {
                        setOpen.value(Side.NONE)
                        a.run()
                        true
                    }
                }
            }
            .testTag("row_$name"),
    ) {
        val allLabelTexts = (rowActions + leftActions).map { stringResource(it.labelRes) }
        if (leftActions.isNotEmpty()) ActionsLayer(
            actions = leftActions,
            mirrored = true,
            offset = { -offset },
            arm = { armLeft.value },
            enabled = open == Side.LEFT,
            live = edited || !current,
            name = name,
            allLabelTexts = allLabelTexts,
            onRun = { a ->
                setOpen.value(Side.NONE)
                offset = 0f
                a.run()
            },
            modifier = Modifier.matchParentSize(),
        )
        ActionsLayer(
            actions = rowActions,
            offset = { offset },
            arm = { arm.value },
            enabled = open == Side.RIGHT,
            name = name,
            allLabelTexts = allLabelTexts,
            onRun = { a ->
                setOpen.value(Side.NONE)
                offset = 0f
                a.run()
            },
            modifier = Modifier.matchParentSize(),
        )
        val accentColor = c.accent
        val edgePx = with(LocalDensity.current) { 3.dp.toPx() }
        val rtl = layoutSign() < 0f
        Row(
            Modifier
                .offset { IntOffset(offset.roundToInt(), 0) }
                .fillMaxSize()
                // the row's surface (the dragged card a step lighter) and the hairline under it, across the block's full width (maintainer 25.11.2026);
                // the hairline slides with the row and fades as the cards part
                .drawBehind {
                    drawRect(if (fx == null) surface else lerp(surface, liftedColor, fx.lifted))
                    if (current) {
                        drawRect(accentColor, Offset(if (rtl) size.width - edgePx else 0f, 0f), Size(edgePx, size.height))
                    }
                    val fade = 1f - (fx?.apart ?: 0f)
                    if (hairline && fade > 0f) {
                        val y = size.height - 0.5.dp.toPx()
                        drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx(), alpha = fade)
                    }
                }
                .padding(horizontal = if (row == null) Grid.GAP else ROW_PAD)
                .testTag(if (row == null) "empty_slot" else "profile_card"),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (row == null) {
                Icon(MaterialIcons.Rounded.Add, null, tint = c.accent, modifier = Modifier.size(24.dp))
                return@Row
            }
            val faded = if (dim) 0.8f else 1f
            Box(Modifier.width(ICON_COL).graphicsLayer { alpha = faded }, contentAlignment = Alignment.CenterStart) {
                Icon(
                    ProfileIcons.of(row.icon),
                    contentDescription = null,
                    tint = if (current) c.accent else c.textDim,
                    modifier = Modifier.size(24.dp),
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        row.name,
                        style = ROW_NAME,
                        color = if (dim) c.textDim else c.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false).graphicsLayer { alpha = faded },
                    )
                    // unsaved changes: the working copy differs from the SAVED version (SAVE / RESTORE would change something)
                    if (edited) {
                        Spacer(Modifier.width(8.dp))
                        Box(Modifier.size(6.dp).background(c.accent, CircleShape).testTag("row_${name}_edited"))
                    }
                }
                val sub = row.subtitle
                if (onDac || sub.isNotEmpty()) {
                    Spacer(Modifier.height(2.dp))
                    val onDacWord = stringResource(R.string.library_on_dac)
                    val line = if (!onDac) null else buildAnnotatedString {
                        // EQ simplified goes right after ON DAC, in its colour, so a long subtitle is what the line cuts
                        withStyle(SpanStyle(color = c.accent)) { append(onDacWord); if (onDacNote != null) append(" · $onDacNote") }
                        if (sub.isNotEmpty()) append(" · $sub")
                    }
                    if (line != null && onDacNote != null) {
                        // "ON DAC · SIMPLIFIED 10 TO 8 BANDS" is longer than the line on most phones: it steps down to the small text size before it is cut
                        BasicText(line, style = Type.sub.copy(color = c.textDim), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.testTag("row_${name}_ondac"),
                            autoSize = TextAutoSize.StepBased(minFontSize = Type.small.fontSize, maxFontSize = Type.sub.fontSize, stepSize = 1.sp))
                    } else if (line != null) {
                        Text(line, style = Type.sub, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.testTag("row_${name}_ondac"))
                    } else {
                        Text(sub, style = Type.sub, color = if (dim) c.textMute else c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            // the curve is the SAVED version; RESTORE / SAVE live only behind the rightward swipe
            Spacer(Modifier.width(10.dp))
            ResponseThumb(saved.orEmpty(), shelfForm, if (current) c.accent else if (dim) c.textMute else c.textDim, Modifier.size(72.dp, 28.dp).graphicsLayer { alpha = faded })
        }
    }
}

private val ICON = 20.dp

/**
 * The row's actions behind the sliding content, laid out from the swipe alone: as the row slides, each icon travels to the middle of its own share
 * of the revealed width, growing and taking its colour, while the pills and labels settle in under them - everything flies into place, as in
 * Quick Settings. Past the full-action point the first action takes the whole width. [offset] is how far the row has slid away from this strip
 * (negative = revealed). [mirrored] is the strip on the left edge: the same layout flipped. [live] says whether the actions would change anything:
 * null = always (ARCHIVE / DELETE), true = they would, false = they would not (the whole strip fades). The pills stand [PILL_INSET] inside the
 * row's top and bottom edge.
 */
@Composable
private fun ActionsLayer(
    actions: List<RowAction>,
    offset: () -> Float,
    arm: () -> Float,
    enabled: Boolean,
    name: String,
    allLabelTexts: List<String>,
    onRun: (RowAction) -> Unit,
    modifier: Modifier = Modifier,
    mirrored: Boolean = false,
    live: Boolean? = null,
) {
    val c = pal
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val n = actions.size
    val g = remember(density, n) { Geo(density, n) }
    val restTint = if (live == true) c.accent else c.textMute.copy(alpha = 0.75f)
    val fgFade = if (live == false) 0.5f else 1f
    val vInset = with(density) { PILL_INSET.roundToPx() }
    val labelMaxW = with(density) { (actionWidth(n) - 16.dp).roundToPx().coerceAtLeast(0) }
    val labelTexts = actions.map { stringResource(it.labelRes) }
    // Share one uniform font size across all swipe pills on the row so left and right actions match in typography and size.
    val sharedLabelStyle = remember(allLabelTexts, labelMaxW, density, measurer) {
        val maxSp = Type.segment.fontSize.value.toInt()
        val pickedSp = (maxSp downTo 9).firstOrNull { spVal ->
            val candidate = Type.segment.copy(fontSize = spVal.sp)
            allLabelTexts.all { txt ->
                measurer.measure(txt, style = candidate, maxLines = 1, softWrap = false).size.width <= labelMaxW
            }
        } ?: 9
        Type.segment.copy(fontSize = pickedSp.sp, textAlign = TextAlign.Center)
    }
    Layout(
        modifier = modifier,
        content = {
            actions.forEachIndexed { i, a ->
                val bg = if (i == n - 1) c.text else c.surface2
                val label = stringResource(a.descriptionRes)
                Box(
                    Modifier
                        .clip(PILL)
                        .drawBehind { drawRect(bg, alpha = g.pillAlpha(i, offset(), arm())) }
                        .clickable(enabled = enabled) { onRun(a) }
                        // Closed strip: no node for a screen reader - the row offers the same actions itself (customActions) - instead of an
                        // unnamed, disabled button at each edge (Google Play pre-launch report 1.8.3: "This item may not have a label readable by
                        // screen readers"); open strip: the button with the action's name.
                        .semantics { if (enabled) contentDescription = label else hideFromAccessibility() }
                        .testTag("row_${name}_${a.tag}"),
                )
            }
            actions.forEachIndexed { i, a ->
                val painter = rememberVectorPainter(a.icon)
                val fg = if (i == n - 1) c.bg else c.text
                Spacer(
                    Modifier.size(ICON).drawBehind {
                        val o = offset()
                        val s = g.iconSize(i, o)
                        val tint = lerp(restTint, fg, g.colour(i, o))
                        translate((size.width - s) / 2, (size.height - s) / 2) {
                            with(painter) { draw(Size(s, s), g.iconAlpha(i, o, arm()) * fgFade, ColorFilter.tint(tint)) }
                        }
                    },
                )
            }
            actions.forEachIndexed { i, _ ->
                val textColor = if (i == n - 1) c.bg else c.text
                Text(
                    labelTexts[i],
                    style = sharedLabelStyle,
                    color = textColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.graphicsLayer {
                        val v = g.labelAlpha(i, offset(), arm())
                        alpha = v * fgFade
                        translationY = (1f - v) * g.settle
                    },
                )
            }
        },
    ) { measurables, cs ->
        val w = cs.maxWidth
        val h = cs.maxHeight
        val o = offset()
        val ar = arm()
        val pills = (0 until n).map { i ->
            measurables[i].measure(Constraints.fixed(g.pillWidth(i, o, ar).roundToInt().coerceAtLeast(0), (h - 2 * vInset).coerceAtLeast(0)))
        }
        val icons = (0 until n).map { measurables[n + it].measure(Constraints()) }
        val labels = (0 until n).map { measurables[2 * n + it].measure(Constraints(maxWidth = labelMaxW)) }
        layout(w, h) {
            // laid out as for the right edge, then flipped for the left one; placed relative, so on a right-to-left phone the whole layer
            // mirrors with the row (the end strip at the left edge, the start strip at the right)
            fun x(v: Float) = if (mirrored) w - v else v
            for (i in 0 until n) {
                val left = g.pillLeft(i, w, o, ar)
                pills[i].placeRelative((if (mirrored) w - (left + pills[i].width) else left).roundToInt(), vInset)
                val cx = x(left + pills[i].width / 2f)
                val (ix, iy) = g.iconCentre(i, w, h, o, left + pills[i].width / 2f)
                icons[i].placeRelative((x(ix) - icons[i].width / 2f).roundToInt(), (iy - icons[i].height / 2f).roundToInt())
                labels[i].placeRelative((cx - labels[i].width / 2f).roundToInt(), (h / 2f + g.labelTop).roundToInt())
            }
        }
    }
}

/** The geometry of [ActionsLayer]: everything is a function of the row's offset and the full-action arm. The row has no resting gap: nothing shows at rest. */
private class Geo(d: Density, val n: Int) {
    private val open = with(d) { (actionWidth(n) * n).toPx() }
    private val inset = with(d) { 6.dp.toPx() }
    private val startSize = with(d) { 13.dp.toPx() }
    private val iconSize = with(d) { ICON.toPx() }
    private val raise = with(d) { 10.dp.toPx() }
    val labelTop = with(d) { 5.dp.toPx() }
    val settle = with(d) { 6.dp.toPx() }

    private fun revealed(o: Float) = -o.coerceAtMost(0f)
    private fun progress(o: Float) = (revealed(o) / open).coerceIn(0f, 1f)
    private fun rest(i: Int, ar: Float) = if (i == 0) 1f else 1f - ar

    /**
     * How far icon [i] has moved, 0..1. The first one goes farthest, so it leaves the edge at once and is in
     * place by half the reveal instead of lingering next to the others; the rest follow a beat later.
     */
    private fun travel(i: Int, o: Float): Float {
        if (i == 0) return LinearOutSlowInEasing.transform((progress(o) / 0.5f).coerceIn(0f, 1f))
        val lead = 0.08f * i
        return FastOutSlowInEasing.transform(((progress(o) - lead) / (1f - lead)).coerceIn(0f, 1f))
    }

    private fun slotWidth(i: Int, o: Float, ar: Float): Float {
        val r = revealed(o)
        if (n == 1) return r
        val first = r / n + (r - r / n) * ar
        return if (i == 0) first else (r - first) / (n - 1)
    }

    fun pillLeft(i: Int, w: Int, o: Float, ar: Float): Float {
        var x = w - revealed(o)
        for (k in 0 until i) x += slotWidth(k, o, ar)
        return x + inset
    }

    fun pillWidth(i: Int, o: Float, ar: Float) = slotWidth(i, o, ar) - inset
    fun pillAlpha(i: Int, o: Float, ar: Float) = smooth(0.05f, 0.55f, progress(o)) * rest(i, ar)
    fun labelAlpha(i: Int, o: Float, ar: Float) = smooth(0.55f, 0.95f, progress(o)) * rest(i, ar)
    /** The icons only appear as the row slides off. */
    fun iconAlpha(i: Int, o: Float, ar: Float) = rest(i, ar) * smooth(0.02f, 0.2f, progress(o))
    fun iconSize(i: Int, o: Float) = startSize + (iconSize - startSize) * travel(i, o)
    fun colour(i: Int, o: Float) = smooth(0.1f, 0.65f, travel(i, o))

    /** From the middle of what is revealed so far to the top half of its pill. */
    fun iconCentre(i: Int, w: Int, h: Int, o: Float, pillCentre: Float): Pair<Float, Float> {
        val t = travel(i, o)
        val hx = w - revealed(o) / 2
        val hy = h / 2f
        val ty = h / 2f - raise
        return (hx + (pillCentre - hx) * t) to (hy + (ty - hy) * t)
    }

    private fun smooth(a: Float, b: Float, x: Float): Float {
        val t = ((x - a) / (b - a)).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }
}
