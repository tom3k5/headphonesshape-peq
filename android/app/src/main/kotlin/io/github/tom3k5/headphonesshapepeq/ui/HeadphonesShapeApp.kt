package io.github.tom3k5.headphonesshapepeq.ui

import io.github.tom3k5.headphonesshapepeq.billing.BillingGateway
import io.github.tom3k5.headphonesshapepeq.billing.BillingMessage
import io.github.tom3k5.headphonesshapepeq.billing.FeatureGate
import io.github.tom3k5.headphonesshapepeq.billing.ProUpgradeSheet
import io.github.tom3k5.headphonesshapepeq.core.AutoEqCatalog
import io.github.tom3k5.headphonesshapepeq.core.AutoEqTargets
import io.github.tom3k5.headphonesshapepeq.core.BuildChannel
import io.github.tom3k5.headphonesshapepeq.core.DacImport
import io.github.tom3k5.headphonesshapepeq.core.Proven
import android.content.Context
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.animation.animateColorAsState
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.roundToInt
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.tom3k5.headphonesshapepeq.core.ExportFormat
import io.github.tom3k5.headphonesshapepeq.core.ImportedEq
import io.github.tom3k5.headphonesshapepeq.core.OpraCatalog
import io.github.tom3k5.headphonesshapepeq.core.Profile
import io.github.tom3k5.headphonesshapepeq.core.ProfileHeadphone
import io.github.tom3k5.headphonesshapepeq.model.AppModel
import io.github.tom3k5.headphonesshapepeq.model.AutoEqRepository
import io.github.tom3k5.headphonesshapepeq.model.OpraRepository
import io.github.tom3k5.headphonesshapepeq.model.SimulationTargetStore
import io.github.tom3k5.headphonesshapepeq.model.DacEditor
import io.github.tom3k5.headphonesshapepeq.model.ImportFile
import io.github.tom3k5.headphonesshapepeq.model.Importer
import io.github.tom3k5.headphonesshapepeq.model.Incoming
import io.github.tom3k5.headphonesshapepeq.model.LastDac
import io.github.tom3k5.headphonesshapepeq.model.Page
import io.github.tom3k5.headphonesshapepeq.model.Sender
import io.github.tom3k5.headphonesshapepeq.ui.kit.LocalHaptics
import io.github.tom3k5.headphonesshapepeq.ui.kit.LocalPagerLock
import io.github.tom3k5.headphonesshapepeq.ui.kit.MaterialIcons
import io.github.tom3k5.headphonesshapepeq.ui.kit.PagerLock
import io.github.tom3k5.headphonesshapepeq.ui.kit.pressStart
import io.github.tom3k5.headphonesshapepeq.ui.kit.rememberGatedHapticFeedback
import io.github.tom3k5.headphonesshapepeq.ui.kit.rememberHaptics
import io.github.tom3k5.headphonesshapepeq.ui.dac.DacScreen
import io.github.tom3k5.headphonesshapepeq.ui.dac.DacEdits
import io.github.tom3k5.headphonesshapepeq.ui.layout.AdaptiveNavigationRail
import io.github.tom3k5.headphonesshapepeq.ui.layout.ProvideAdaptiveMetrics
import io.github.tom3k5.headphonesshapepeq.ui.library.LibraryActions
import io.github.tom3k5.headphonesshapepeq.ui.library.LibraryScreen
import io.github.tom3k5.headphonesshapepeq.ui.sheets.AutoEqSheet
import io.github.tom3k5.headphonesshapepeq.ui.sheets.BackupRestoreSheet
import io.github.tom3k5.headphonesshapepeq.ui.sheets.BandSheet
import io.github.tom3k5.headphonesshapepeq.ui.sheets.EditSheet
import io.github.tom3k5.headphonesshapepeq.ui.sheets.FactoryResetSheet
import io.github.tom3k5.headphonesshapepeq.ui.sheets.HeadphonePickerSheet
import io.github.tom3k5.headphonesshapepeq.ui.sheets.NewProfileSheet
import io.github.tom3k5.headphonesshapepeq.ui.sheets.ReportSheet
import io.github.tom3k5.headphonesshapepeq.ui.sheets.SaveChangesDialog
import io.github.tom3k5.headphonesshapepeq.ui.sheets.SaveProfileDialog
import io.github.tom3k5.headphonesshapepeq.ui.sheets.SendFailureSheet
import io.github.tom3k5.headphonesshapepeq.ui.sheets.Sheet
import io.github.tom3k5.headphonesshapepeq.ui.sheets.ValueSheet
import io.github.tom3k5.headphonesshapepeq.ui.sheets.WelcomeOnboardingDialog
import io.github.tom3k5.headphonesshapepeq.ui.tune.Param
import io.github.tom3k5.headphonesshapepeq.ui.tune.TuneActions
import io.github.tom3k5.headphonesshapepeq.ui.tune.TuneScreen
import io.github.tom3k5.headphonesshapepeq.usb.DeviceController
import io.github.tom3k5.headphonesshapepeq.usb.Link
import io.github.tom3k5.headphonesshapepeq.usb.ResetUi
import io.github.tom3k5.headphonesshapepeq.usb.UnknownDac
import io.github.tom3k5.headphonesshapepeq.usb.UnknownDacs
import io.github.tom3k5.headphonesshapepeq.ui.dac.TestDacPage
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import io.github.tom3k5.headphonesshapepeq.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The page bar: a control row like any other, [Grid.SIDE] from the screen edge below and beside it, [Grid.GAP] under the content. */
private val BAR_H = Grid.ROW
private val BAR_EDGE = Grid.SIDE

private class UndoVisuals(override val message: String, override val actionLabel: String, val deletedId: String? = null) : SnackbarVisuals {
    override val withDismissAction = false
    override val duration = SnackbarDuration.Indefinite
}

/**
 * The shell: DAC Settings (when the connected DAC or offline headphones are active), EQ Studio, and Profiles side by side in a pager, the page bar at the bottom, sheets,
 * the undo snackbar and the service screen. [sheetRequest] comes from the review hooks; [incoming] is a text file opened
 * with or shared to HeadphonesShape PEQ, imported only after the user confirms.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun HeadphonesShapeApp(
    model: AppModel,
    device: DeviceController,
    sender: Sender,
    editor: DacEditor,
    billing: BillingGateway,
    initialPage: Int,
    sheetRequest: Sheet?,
    onSheetRequestTaken: () -> Unit,
    incoming: Incoming? = null,
    onIncomingDone: () -> Unit = {},
    onSaveExport: (profileId: String, fileName: String, format: ExportFormat) -> Unit = { _, _, _ -> },
    onBackup: () -> Unit = {},
    onRestoreBackup: () -> Unit = {},
    /** The USB audio devices HeadphonesShape PEQ does not support that are attached: the NEW DAC pill and card read them. */
    unknownDacs: UnknownDacs? = null,
) {
    LaunchedEffect(device.protocol) { model.protocol = device.protocol }
    // An import with no DAC attached is fitted to the last DAC found, not to the Micro the editor falls back to (audit 10.11.2026, L7). Nothing reaches a DAC here.
    val appContext = LocalContext.current.applicationContext
    val lastDac = remember { LastDac(appContext) }
    val attached = device.link != Link.NO_DAC
    val effectiveTarget = if (attached) device.protocol else lastDac.target ?: device.protocol
    LaunchedEffect(device.protocol, device.link) {
        if (attached) lastDac.seen(device.protocol)
        model.importTarget = effectiveTarget
    }
    LaunchedEffect(device, model) {
        device.activeProfileProvider = { model.effectiveProfile }
    }
    val dacKey = io.github.tom3k5.headphonesshapepeq.core.DeviceTarget.recordIdOf(effectiveTarget) ?: effectiveTarget.caps.name
    var connectedHeadphone by remember(dacKey) { mutableStateOf(AutoEqRepository.getConnectedHeadphone(appContext, dacKey)) }
    var selectedTargetId by remember(dacKey) { mutableStateOf(AutoEqRepository.getSelectedTargetId(appContext, dacKey)) }
    var simulatedModel by remember(dacKey) { mutableStateOf(AutoEqRepository.getSimulatedModel(appContext, dacKey)) }
    var morphPct by remember(dacKey) { mutableIntStateOf(AutoEqRepository.getMorphPct(appContext, dacKey)) }
    val haptics = rememberHaptics()
    val entitlement by billing.entitlement.collectAsState()
    val billingMessage by billing.message.collectAsState()
    val featureGate = remember(entitlement) { FeatureGate(entitlement) }
    val featureGateNow = rememberUpdatedState(featureGate)
    // Keep the launcher registered through recreation, even while the library loads. Only the URI needs saving during the read.
    var pickedFile by rememberSaveable { mutableStateOf<Uri?>(null) }
    var sheet by remember { mutableStateOf<Sheet?>(if (pickedFile != null) Sheet.New else null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        pickedFile = uri
        sheet = Sheet.New
    }
    if (model.loading || model.loadError) {
        Box(Modifier.fillMaxSize().background(pal.bg).padding(24.dp), contentAlignment = Alignment.Center) {
            androidx.compose.foundation.layout.Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (model.loadError) {
                    Text(stringResource(R.string.app_library_load_error), color = pal.text)
                    // AppButton reads LocalHaptics, and this screen is drawn outside the provider below: without it the app closed here instead of offering the retry
                    CompositionLocalProvider(LocalHaptics provides haptics) { AppButton(stringResource(R.string.app_retry_loading), { model.load() }) }
                } else Text(stringResource(R.string.app_loading_library), color = pal.text)
            }
        }
        return
    }
    val pagerLock = remember { PagerLock() }
    // LocalContentColor: every Text without an explicit color follows the theme (dark mode drew them black)
    val gatedFeedback = rememberGatedHapticFeedback(haptics)
    CompositionLocalProvider(LocalHaptics provides haptics, LocalHapticFeedback provides gatedFeedback, LocalPagerLock provides pagerLock, LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
        val context = LocalContext.current
        val resources = LocalResources.current
        val prefs = remember { context.getSharedPreferences("ui", Context.MODE_PRIVATE) }
        // Hardware/Headphones | Sound | Profiles — always 3 tabs so Your Headphones stay reachable offline too.
        val dacEdits = remember(device, device.link, device.protocol, device.connectionEpoch) { DacEdits() }
        val pages = remember { listOf(Page.DAC, Page.TUNE, Page.LIBRARY) }
        val pagesNow = rememberUpdatedState(pages)
        fun pagerAt(page: Int) = PagerState(pages.indexOf(page).takeIf { it >= 0 } ?: pages.indexOf(Page.TUNE)) { pagesNow.value.size }
        val pager = rememberSaveable(saver = Saver<PagerState, Int>(
            save = { pagesNow.value.getOrNull(it.currentPage) ?: Page.TUNE },
            restore = ::pagerAt,
        )) { pagerAt(initialPage) }
        val logicalPage = { index: Int -> pagesNow.value.getOrNull(index) }
        val scope = rememberCoroutineScope()
        var showOnboarding by remember { mutableStateOf(!prefs.getBoolean("onboarded_v1", false) && sheetRequest == null) }
        var saveDraftPrompt by remember { mutableStateOf<Profile?>(null) }
        var saveChangesPrompt by remember { mutableStateOf<Profile?>(null) }
        var pendingTargetName by remember { mutableStateOf<String?>(null) }
        var pendingTargetCustomName by remember { mutableStateOf(false) }
        LaunchedEffect(model.currentId) {
            if (model.currentId != null) {
                pendingTargetName = null
                pendingTargetCustomName = false
            }
        }
        var service by remember { mutableStateOf(false) }
        var licences by remember { mutableStateOf(false) }
        var confirmSync by remember { mutableStateOf(false) }
        var archiveOpen by remember { mutableStateOf(prefs.getBoolean("archiveOpen", false)) }
        // REORDER PROFILES (maintainer 16.11.2026): the library's cards come apart, the page bar becomes DONE, the pager stands still
        var reorder by remember { mutableStateOf(false) }
        val snackbar = remember { SnackbarHostState() }
        val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val nav = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val bottom = nav + BAR_EDGE + BAR_H + Grid.GAP

        LaunchedEffect(Unit) {
            if (!prefs.getBoolean("onboarded_v1", false)) {
                device.refresh(read = true)
                if (device.link == Link.NEEDS_PERMISSION) device.requestPermission()
                val dacIdx = pagesNow.value.indexOf(Page.DAC)
                if (dacIdx >= 0 && pager.currentPage != dacIdx) pager.scrollToPage(dacIdx)
            }
        }

        LaunchedEffect(sheetRequest) {
            if (sheetRequest != null) {
                sender.leaveAb { sheet = sheetRequest }
                onSheetRequestTaken()
            }
        }
        // Page requests from the model (tap on a row, a new profile) and the review hooks. Clearing the request
        // must not cancel the slide, so the slide runs in its own coroutine.
        LaunchedEffect(pager) {
            snapshotFlow { model.pageRequest }.filterNotNull().collect { p ->
                model.pageRequest = null
                sender.leaveAb { scope.launch { pagesNow.value.indexOf(p).takeIf { it >= 0 }?.let { pager.animateScrollToPage(it) } } }
            }
        }
        // Page swipes (maintainer 14.11.2026, haptics round 5): while a finger drags, the start TICK when the page the pager would settle on moves away from the
        // settled one and a soft one when it comes back; when the pager settles after a drag or a tap on the bottom bar, the end CLICK of the pair (the same
        // for every control). By logical page: a DAC page appearing shifts the positions, not the page.
        LaunchedEffect(pager) {
            var dragging = false
            launch {
                pager.interactionSource.interactions.collect { i ->
                    dragging = when (i) {
                        is DragInteraction.Start -> true
                        is DragInteraction.Stop, is DragInteraction.Cancel -> false
                        else -> dragging
                    }
                }
            }
            launch {
                snapshotFlow { logicalPage(pager.targetPage) != logicalPage(pager.settledPage) }.drop(1).collect { away -> if (dragging) { if (away) haptics.segStart() else haptics.threshold(false) } }
            }
            // The end plays when the page visually arrives (maintainer 14.11.2026: the end at the spring's full stop, ~400 ms after the press, was late): the first
            // frame in which the pager shows its target page within 3 % of a page of rest, or when it settles, whichever comes first (segEnd disarms, so once).
            // Only a page a drag or a tab press started is felt; a page the model asks for (a tapped row, a new profile) settles in silence.
            launch {
                var shown = logicalPage(pager.currentPage)
                snapshotFlow {
                    if (pager.currentPage == pager.targetPage && abs(pager.currentPageOffsetFraction) < PAGE_ARRIVED) logicalPage(pager.currentPage) else null
                }.collect { arrived ->
                    if (arrived != null && arrived != shown) {
                        shown = arrived
                        if (haptics.segArmed()) haptics.segEnd()
                    }
                }
            }
            snapshotFlow { logicalPage(pager.settledPage) }.drop(1).collect { if (haptics.segArmed()) haptics.segEnd() }
        }
        // The DAC Settings page reads the DAC when it settles with a DAC connected, and again after a (re)connect while it is open.
        // Also ensure settings are read once on connect so profile creation/saving captures playback DAC settings even before visiting DAC.
        val onDacPage = logicalPage(pager.settledPage) == Page.DAC
        LaunchedEffect(onDacPage, device.link, device.connectReads) {
            if (device.dacTarget != null && !device.dacIsPreview && device.link == Link.CONNECTED && (onDacPage || !device.settingsRead)) {
                device.readSettings()
            }
        }
        // Swipes have no page-button callback: restore as soon as the pager targets any page but EQ (Library, and the DAC page: no DAC setting is written
        // while B plays, since a setting write that ends with a flash save could store B).
        LaunchedEffect(pager) {
            snapshotFlow { logicalPage(pager.targetPage) }.collect { if (it != Page.TUNE) sender.leaveAb() }
        }
        // Also covers model/review-hook changes that did not originate in a Tune control. Collected, not read here: the current profile changes on every
        // step of a drag, and a read in this scope would recompose the whole shell (pager, both pages' parameters, the page bar) each time.
        LaunchedEffect(model, sender) {
            snapshotFlow { model.effectiveProfile }.collect { p ->
                if (p == null || !sender.canAb(p)) sender.leaveAb()
            }
        }
        // When no saved profile is open in Library, seed/update the working session from the attached DAC's Custom EQ
        // (if it has an active Custom curve) or keep a clean headphone-only view when on Default / offline.
        LaunchedEffect(device.link, device.snapshot, model.currentId, model.draftEdited) {
            if (model.currentId != null || model.draftEdited) return@LaunchedEffect
            val snap = if (device.link == Link.CONNECTED) device.snapshot else null
            val content = snap?.let { device.contentOf(it) }
            val imported = if (snap != null && content != null) (snap.importExact() as? DacImport.Ready)?.eq else null
            val hasCustom = imported != null && snap?.hasActiveEqCurve() == true
            model.syncDacDraft(
                bands = if (hasCustom) imported.bands else null,
                preampDb = if (hasCustom) imported.preampDb else null,
                hasCustom = hasCustom,
            )
        }

        fun undoable(text: UiText, onUndo: () -> Unit, onGone: () -> Unit) {
            snackbar.currentSnackbarData?.dismiss()
            scope.launch {
                val v = UndoVisuals(text.resolve(context), resources.getString(R.string.action_undo))
                val timer = launch {
                    while (snackbar.currentSnackbarData?.visuals !== v) delay(50)
                    delay(5000)
                    if (snackbar.currentSnackbarData?.visuals === v) snackbar.currentSnackbarData?.dismiss()
                }
                val r = snackbar.showSnackbar(v)
                timer.cancel()
                if (r == SnackbarResult.ActionPerformed) onUndo() else onGone()
            }
        }

        fun toast(text: UiText) {
            snackbar.currentSnackbarData?.dismiss()
            scope.launch { snackbar.showSnackbar(text.resolve(context), duration = SnackbarDuration.Short) }
        }

        // Library RESTORE / SAVE: nothing to do says so; a change can be taken back with UNDO. True when something changed.
        fun sentChange(r: AppModel.SentChange, done: UiText): Boolean = when (r) {
            AppModel.SentChange.NoCheckpoint -> { toast(UiText.res(R.string.library_no_saved_version)); false }
            AppModel.SentChange.AlreadyThere -> { toast(UiText.res(R.string.library_already_saved)); false }
            is AppModel.SentChange.Changed -> { undoable(done, onUndo = r.undo, onGone = {}); true }
        }

        val dacKeyNow = rememberUpdatedState(dacKey)
        var headphoneRecalcJob by remember { mutableStateOf<Job?>(null) }

        fun resetTuneSessionUi() {
            headphoneRecalcJob?.cancel()
            headphoneRecalcJob = null
            val key = dacKeyNow.value
            AutoEqRepository.setSimulatedModel(appContext, key, null)
            simulatedModel = null
            AutoEqRepository.setSelectedTargetId(appContext, key, AutoEqTargets.DEFAULT.id)
            selectedTargetId = AutoEqTargets.DEFAULT.id
            AutoEqRepository.setMorphPct(appContext, key, 100)
            morphPct = 100
            pendingTargetName = null
            pendingTargetCustomName = false
        }

        fun selectedSimulationDelta() = connectedHeadphone?.let { a ->
            simulatedModel?.let { b ->
                SimulationTargetStore.load(appContext, OpraRepository.presetId(a), OpraRepository.presetId(b))
            }
        }

        fun syncProfileUiFromProfile(p: Profile) {
            headphoneRecalcJob?.cancel()
            headphoneRecalcJob = null
            val key = dacKeyNow.value
            val cachedEntries = AutoEqRepository.cachedIndexEntries()

            // 1) Connected headphone ("Your headphones")
            val directHp = p.headphone?.toEntry()
            var needAsyncHp = false
            if (directHp != null) {
                AutoEqRepository.setConnectedHeadphone(appContext, key, directHp)
                connectedHeadphone = directHp
            } else if (p.subtitle.isNotBlank()) {
                val cachedHp = AutoEqCatalog.matchProfileSubtitle(cachedEntries, p.subtitle)
                if (cachedHp != null) {
                    AutoEqRepository.setConnectedHeadphone(appContext, key, cachedHp)
                    connectedHeadphone = cachedHp
                } else {
                    needAsyncHp = true
                }
            } else {
                AutoEqRepository.setConnectedHeadphone(appContext, key, null)
                connectedHeadphone = null
            }

            // 2) Simulated headphone model & Target curve ("Simulate / Target")
            val directSim = p.simulatedModel?.toEntry()
            var needAsyncSim = false
            if (directSim != null) {
                AutoEqRepository.setSimulatedModel(appContext, key, directSim)
                simulatedModel = directSim
                AutoEqRepository.setSelectedTargetId(appContext, key, AutoEqTargets.DEFAULT.id)
                selectedTargetId = AutoEqTargets.DEFAULT.id
                directHp?.let { source ->
                    val a = OpraRepository.presetId(source)
                    val b = OpraRepository.presetId(directSim)
                    if (a != b) {
                        val delta = p.simulationTargetDelta
                        if (delta != null && SimulationTargetStore.valid(delta)) SimulationTargetStore.save(appContext, a, b, delta)
                        else SimulationTargetStore.remove(appContext, a, b)
                    }
                }
            } else if (p.targetId != null) {
                val resolvedId = AutoEqTargets.findById(p.targetId).id
                AutoEqRepository.setSimulatedModel(appContext, key, null)
                simulatedModel = null
                AutoEqRepository.setSelectedTargetId(appContext, key, resolvedId)
                selectedTargetId = resolvedId
            } else {
                val inferredTarget = AutoEqTargets.matchTargetFromProfile(p.subtitle, p.name)
                if (inferredTarget != null) {
                    AutoEqRepository.setSimulatedModel(appContext, key, null)
                    simulatedModel = null
                    AutoEqRepository.setSelectedTargetId(appContext, key, inferredTarget.id)
                    selectedTargetId = inferredTarget.id
                } else {
                    val cachedSim = AutoEqCatalog.matchSimulatedModelName(cachedEntries, p.name)
                    if (cachedSim != null) {
                        AutoEqRepository.setSimulatedModel(appContext, key, cachedSim)
                        simulatedModel = cachedSim
                        AutoEqRepository.setSelectedTargetId(appContext, key, AutoEqTargets.DEFAULT.id)
                        selectedTargetId = AutoEqTargets.DEFAULT.id
                    } else {
                        AutoEqRepository.setSimulatedModel(appContext, key, null)
                        simulatedModel = null
                        AutoEqRepository.setSelectedTargetId(appContext, key, AutoEqTargets.DEFAULT.id)
                        selectedTargetId = AutoEqTargets.DEFAULT.id
                        needAsyncSim = AutoEqCatalog.hasSimulationArrow(p.name)
                    }
                }
            }

            pendingTargetName = null
            pendingTargetCustomName = false

            if (needAsyncHp || needAsyncSim) {
                scope.launch {
                    val entries = AutoEqRepository.loadIndex(appContext).getOrNull()?.entries ?: return@launch
                    if (model.currentId != p.id) return@launch
                    val curKey = dacKeyNow.value
                    if (needAsyncHp) {
                        val matched = AutoEqCatalog.matchProfileSubtitle(entries, p.subtitle)
                        AutoEqRepository.setConnectedHeadphone(appContext, curKey, matched)
                        connectedHeadphone = matched
                    }
                    if (needAsyncSim) {
                        AutoEqCatalog.matchSimulatedModelName(entries, p.name)?.let { matchedSim ->
                            AutoEqRepository.setSimulatedModel(appContext, curKey, matchedSim)
                            simulatedModel = matchedSim
                            AutoEqRepository.setSelectedTargetId(appContext, curKey, AutoEqTargets.DEFAULT.id)
                            selectedTargetId = AutoEqTargets.DEFAULT.id
                        }
                    }
                }
            }
        }

        fun applyProfileToDac(p: Profile) {
            syncProfileUiFromProfile(p)
            if (p.dacSettings.isNotEmpty()) {
                device.applyProfileSettings(p.dacSettings)
            }
        }

        // Keep Tune's headphone/target UI aligned with the active saved profile on startup, profile switches, and across DAC swaps.
        LaunchedEffect(dacKey, model.currentId, model.profileLoadEpoch) {
            model.current?.let { syncProfileUiFromProfile(it) }
        }

        // What an import from a file did (the one-line report): shown once, in its own coroutine so that clearing the
        // notice does not cancel the snackbar.
        val notice = model.notice
        LaunchedEffect(notice) {
            if (notice != null) {
                model.notice = null
                snackbar.currentSnackbarData?.dismiss()
                // A bare "IMPORTED n FILTERS" stays 4 s instead of 10; a line with an import report has to be readable, so it keeps the long time ([Notice.long]).
                scope.launch { snackbar.showSnackbar(notice.text.resolve(context), duration = if (notice.long) SnackbarDuration.Long else SnackbarDuration.Short) }
            }
        }

        val recentlyDeleted = model.recentlyDeleted
        LaunchedEffect(recentlyDeleted?.id) {
            if (recentlyDeleted == null) return@LaunchedEffect
            // The model owns this deadline. Cancelling this effect removes just this snackbar, even if still queued.
            snackbar.currentSnackbarData?.dismiss()
            val v = UndoVisuals(resources.getString(R.string.library_deleted, recentlyDeleted.name), resources.getString(R.string.action_undo), recentlyDeleted.id)
            if (snackbar.showSnackbar(v) == SnackbarResult.ActionPerformed) model.undoDelete(recentlyDeleted.id)
            else model.finishDelete(recentlyDeleted.id)
        }
        val libraryActions = remember(model) {
            object : LibraryActions {
                override fun choose(p: Profile) {
                    sender.leaveAb {
                        resetTuneSessionUi()
                        model.choose(p.id, reloadSaved = true)
                        model.byId(p.id)?.let(::applyProfileToDac)
                    }
                }
                override fun edit(id: String) { sender.leaveAb { sheet = Sheet.Edit(id) } }
                override fun newProfile() { sender.leaveAb { sheet = Sheet.New } }
                override fun syncAll() {
                    if (!model.loading && !model.loadError && !model.deleting && model.profiles.isNotEmpty()) {
                        confirmSync = true
                    }
                }
                override fun archive(p: Profile) {
                    model.setArchived(p.id, true)
                    undoable(UiText.res(R.string.library_archived, p.name), onUndo = { model.setArchived(p.id, false) }, onGone = {})
                }
                override fun restore(p: Profile) { model.setArchived(p.id, false) }
                override fun restoreSent(p: Profile): Boolean {
                    val wasCurrent = p.id == model.currentId
                    val r = model.restoreSent(p.id)
                    if (r is AppModel.SentChange.Changed) {
                        undoable(UiText.res(R.string.library_restored_to_saved), onUndo = r.undo, onGone = {})
                        sender.leaveAb {
                            resetTuneSessionUi()
                            model.choose(p.id, open = true, reloadSaved = false)
                            model.byId(p.id)?.let(::applyProfileToDac)
                        }
                        return true
                    }
                    if (!wasCurrent) {
                        sender.leaveAb {
                            resetTuneSessionUi()
                            model.choose(p.id, open = true, reloadSaved = true)
                            model.byId(p.id)?.let(::applyProfileToDac)
                        }
                        return true
                    }
                    return sentChange(r, UiText.res(R.string.library_restored_to_saved))
                }
                override fun overwriteSent(p: Profile): Boolean = sentChange(model.overwriteSent(p.id), UiText.res(R.string.library_saved))
                override fun saveEdited(p: Profile) {
                    if (model.canRevertToSent(p)) saveChangesPrompt = p
                    else overwriteSent(p)
                }
                override fun delete(p: Profile) {
                    model.delete(p.id)
                }
                override fun service() { if (Proven.channel == BuildChannel.PERF) sender.leaveAb { service = true } } // the service screen is a review tool: a release has no long-press
                override fun licences() { sender.leaveAb { licences = true } }
                override fun upgradePro() { sender.leaveAb { sheet = Sheet.ProUpgrade } }
                // BACKUP opens the Backup & Restore sheet (Save JSON / Restore JSON) without touching the DAC.
                override fun backup() {
                    sheet = Sheet.Backup
                }
                // REPORT THIS DAC reads the bus and writes nothing to a DAC (no leaveAb)
                override fun report(dac: UnknownDac) { sheet = Sheet.Report(dac) }
                override fun notice(text: UiText) { toast(text) }
            }
        }
        val tuneActions = remember(model) {
            object : TuneActions {
                override fun edit(id: String) { sender.leaveAb { sheet = Sheet.Edit(id) } }
                override fun value(param: Param) { sender.leaveAb { sheet = Sheet.Value(param) } }
                override fun band(index: Int) { sender.leaveAb { sheet = Sheet.BandActions(index) } }
                override fun sendDetails() { sheet = Sheet.SendFailure(sender.failure) }
                override fun quickSave(p: Profile) {
                    if (model.isDraft(p)) {
                        if (p.bands.isEmpty() && p.dacSettings.isEmpty() && device.currentPlaybackSettings().isEmpty()) {
                            toast(UiText.res(R.string.tune_save_need_eq))
                            return
                        }
                        if (!featureGateNow.value.canSaveNewCustomProfile(model.customProfileCount())) {
                            sheet = Sheet.ProUpgrade
                            return
                        }
                        val directName = pendingTargetName?.takeIf { pendingTargetCustomName && it.isNotBlank() }
                        if (directName != null) {
                            val sub = suggestedProfileSubtitle(connectedHeadphone, simulatedModel, selectedTargetId)
                            val saved = model.saveDraftToLibrary(
                                name = directName,
                                subtitle = sub,
                                headphone = connectedHeadphone?.let(ProfileHeadphone::fromEntry),
                                dacSettings = device.currentPlaybackSettings(),
                                targetId = if (simulatedModel != null) null else selectedTargetId,
                                simulatedModel = simulatedModel?.let(ProfileHeadphone::fromEntry),
                            )
                            pendingTargetName = null
                            pendingTargetCustomName = false
                            if (saved != null) toast(UiText.res(R.string.tune_saved_to_library, saved.name))
                        } else {
                            saveDraftPrompt = p
                        }
                    } else if (model.canRevertToSent(p)) {
                        saveChangesPrompt = p
                    } else {
                        sentChange(model.overwriteSent(p.id), UiText.res(R.string.library_saved))
                    }
                }
                override fun revertToSent(p: Profile) {
                    model.revertToSent()
                    model.byId(p.id)?.let(::applyProfileToDac)
                }
                override fun service() { if (Proven.channel == BuildChannel.PERF) sender.leaveAb { service = true } } // the service screen is a review tool: a release has no long-press
            }
        }

        ProvideAdaptiveMetrics(
            Modifier
                .fillMaxSize()
                .background(pal.bg)
                .semantics { testTagsAsResourceId = true }
                // Landscape (E2E-2): the content stays clear of the camera cutout and of a side navigation bar; the background above is drawn edge to edge, so the strips beside the content
                // have the page colour. Horizontal only: portrait has none of these insets, so it is laid out exactly as before. The insets are consumed here (DebugScreen and LicencesScreen below read safeDrawing too).
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
        ) { metrics ->
            val pageBottom = if (metrics.useNavigationRail) nav + Grid.GAP else bottom
            val selectPage: (Int) -> Unit = { page ->
                if (!reorder) sender.leaveAb {
                    scope.launch { pagesNow.value.indexOf(page).takeIf { it >= 0 }?.let { pager.animateScrollToPage(it) } }
                }
            }
            Row(Modifier.fillMaxSize()) {
                if (metrics.useNavigationRail) {
                    AdaptiveNavigationRail(
                        pages = pages,
                        current = logicalPage(pager.currentPage) ?: Page.TUNE,
                        onSelect = selectPage,
                        enabled = !reorder,
                    )
                    Box(Modifier.fillMaxHeight().width(1.dp).background(pal.grid))
                }
                Box(Modifier.weight(1f).fillMaxHeight()) {
            HorizontalPager(
                state = pager,
                beyondViewportPageCount = 1,
                // a finger on a slider, PREAMP or the graph never turns the page
                userScrollEnabled = !pagerLock.locked && !reorder,
                modifier = Modifier.fillMaxSize(),
                key = { pagesNow.value.getOrNull(it) ?: (-1 - it) },
            ) { page ->
                val logical = pagesNow.value.getOrNull(page)
                if (logical == Page.DAC) {
                    Column(Modifier.fillMaxSize().testTag("page_dac")) {
                        val pageTop = abRestoreWarning(sender, top)
                        val testDac = device.protocol.added?.takeIf { device.dacIsTest }
                        if (testDac != null) {
                            // an added (TEST) DAC has no settings: SEND REPORT and REMOVE FROM HEADPHONESSHAPE PEQ (held), which forgets it and touches nothing on it
                            TestDacPage(testDac, pageTop, pageBottom, onToast = ::toast) {
                                if (device.protocol.added != testDac || !device.dacIsTest) return@TestDacPage
                                if (!io.github.tom3k5.headphonesshapepeq.usb.AddedStore.tryRemove(context.applicationContext, testDac)) {
                                    toast(UiText.res(R.string.app_not_saved))
                                    return@TestDacPage
                                }
                                io.github.tom3k5.headphonesshapepeq.usb.TestWatch.forget(context.applicationContext, testDac)
                                if (device.isSimulated) { device.simulate(null) } else { unknownDacs?.refresh(); device.refresh(read = true) }
                            }
                        } else {
                            DacScreen(
                                device, dacEdits, pageTop, pageBottom,
                                onNotSent = ::toast,
                                onBack = { model.pageRequest = Page.DAC },
                                connectedHeadphone = connectedHeadphone,
                                onPickHeadphones = { sender.leaveAb { sheet = Sheet.Headphones } },
                                fallbackDacName = model.importTarget.caps.name,
                                flatSending = sender.sendingFlat,
                                onResetEqToFlat = {
                                    sender.sendFlat { outcome ->
                                        if (outcome.verified) {
                                            resetTuneSessionUi()
                                            model.resetToFlatSession()
                                            toast(UiText.res(R.string.dac_flat_eq_done, device.protocol.caps.name))
                                        } else {
                                            toast(outcome.reason ?: UiText.res(R.string.send_reason_unknown))
                                        }
                                    }
                                },
                                onSettingCommitted = { id, value ->
                                    model.updateCurrentDacSetting(
                                        settingId = id,
                                        value = value,
                                        baselineSettings = device.currentPlaybackSettings(),
                                    )
                                },
                            )
                        }
                    }
                } else if (logical == Page.TUNE) {
                    Column(Modifier.fillMaxSize().testTag("page_tune")) {
                        val pageTop = abRestoreWarning(sender, top)
                        TuneScreen(
                            model, device, sender, editor, tuneActions, pageTop, pageBottom,
                            connectedHeadphone = connectedHeadphone,
                            selectedTargetId = selectedTargetId,
                            simulatedModel = simulatedModel,
                            morphPct = morphPct,
                            onMorphPctChange = { pct ->
                                AutoEqRepository.setMorphPct(appContext, dacKey, pct)
                                morphPct = pct
                            },
                            onSelectTargetId = { id ->
                                AutoEqRepository.setSelectedTargetId(appContext, dacKey, id)
                                selectedTargetId = id
                                model.updateCurrentTargetState(
                                    headphone = connectedHeadphone?.let(ProfileHeadphone::fromEntry),
                                    targetId = if (simulatedModel != null) null else id,
                                    simulatedModel = simulatedModel?.let(ProfileHeadphone::fromEntry),
                                    simulationTargetDelta = selectedSimulationDelta(),
                                )
                            },
                            onPickHeadphones = { sender.leaveAb { sheet = Sheet.Headphones } },
                            onPickTarget = { sender.leaveAb { sheet = Sheet.AutoEq(forTune = true) } },
                            onOpenDacTab = { sender.leaveAb { model.pageRequest = Page.DAC } },
                        )
                    }
                } else {
                    Column(Modifier.fillMaxSize().testTag("page_library")) {
                        val pageTop = abRestoreWarning(sender, top)
                        LibraryScreen(
                            model, device, sender, libraryActions,
                            archiveOpen = archiveOpen,
                            onArchiveOpen = { archiveOpen = it; prefs.edit().putBoolean("archiveOpen", it).apply() },
                            top = pageTop, bottom = pageBottom,
                            visible = pager.settledPage == page,
                            reorder = reorder,
                            onReorder = { reorder = it },
                            unknown = unknownDacs?.devices.orEmpty(),
                            primaryUnknown = unknownDacs?.primary,
                            unknownAlways = unknownDacs?.realAsUnknown == true,
                            showProRow = billing.isBillingAvailable,
                            isPro = featureGate.isPro,
                        )
                    }
                }
            }
            // A page scrolled up goes under the status bar, not through it (25.11.2026: LIBRARY and the connect chip ran under the clock and the icons):
            // the page colour behind the status bar only (a fade under it darkened the top edge of CLEAR EQ on the Pixel).
            Box(Modifier.align(Alignment.TopCenter).fillMaxWidth().height(top).background(pal.bg))
            val doneShown by animateFloatAsState(if (reorder) 1f else 0f, tween(220, easing = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)), label = "done-bar")
            if (!metrics.useNavigationRail && doneShown < 1f) PageBar(
                pager, pages,
                onPage = selectPage,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = nav + BAR_EDGE).graphicsLayer {
                    alpha = 1f - doneShown
                    translationY = 80.dp.toPx() * doneShown
                }.then(if (reorder) Modifier.clearAndSetSemantics {} else Modifier),
            )
            // Every snackbar sits at the top, right under the header row of the page (all three headers are Grid.ROW tall, from the status bar down), over the top edge of the
            // content and never over the header controls (maintainer 25.10.2026: at the bottom it covered HOLD TO SEND).
            SnackbarHost(
                snackbar,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = top + Grid.ROW),
            ) { data ->
                // SnackbarHost keeps the outgoing content composed during its fade.
                val deletedId = (data.visuals as? UndoVisuals)?.deletedId
                if (deletedId != null && deletedId != model.recentlyDeleted?.id) return@SnackbarHost
                val shape = RoundedCornerShape(Radii.L)
                val actionLabel = data.visuals.actionLabel
                Snackbar(
                    modifier = Modifier.padding(horizontal = Grid.SIDE).lift(shape, Lift.HERO),
                    shape = shape,
                    containerColor = pal.surface2,
                    contentColor = pal.text,
                    action = if (actionLabel == null) null else { {
                        TextButton(onClick = { data.performAction() }, modifier = Modifier.testTag("undo")) {
                            Text(actionLabel, style = Type.segment, color = pal.accent)
                        }
                    } },
                ) { Text(data.visuals.message, style = Type.label, modifier = Modifier.testTag("snackbar_text")) }
            }
            if (model.saveError || model.deleting) {
                Row(
                    Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(top = top + Grid.GAP, start = Grid.SIDE, end = Grid.SIDE)
                        .background(pal.surface2, RoundedCornerShape(Radii.L)).padding(start = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(if (model.saveError) R.string.app_not_saved else R.string.app_saving_delete), style = Type.label, modifier = Modifier.weight(1f))
                    if (model.saveError) TextButton(onClick = { model.retrySave() }) { Text(stringResource(R.string.action_retry), style = Type.segment, color = pal.accent) }
                }
            }
            if (service) DebugScreen(device, billing) { service = false }
            if (licences) LicencesScreen { licences = false }
                }
            }

        LaunchedEffect(billingMessage) {
            val msg = billingMessage ?: return@LaunchedEffect
            billing.clearMessage()
            val textRes = when (msg) {
                BillingMessage.PURCHASED -> R.string.pro_msg_purchased
                BillingMessage.PURCHASE_PENDING -> R.string.pro_msg_pending
                BillingMessage.RESTORED -> R.string.pro_msg_restored
                BillingMessage.NOTHING_TO_RESTORE -> R.string.pro_msg_nothing_to_restore
                BillingMessage.UNAVAILABLE -> R.string.pro_msg_unavailable
                BillingMessage.FAILED -> R.string.pro_msg_failed
            }
            toast(UiText.res(textRes))
        }

        if (confirmSync) {
            AlertDialog(
                onDismissRequest = { confirmSync = false },
                shape = RoundedCornerShape(Radii.L),
                containerColor = pal.surface2,
                titleContentColor = pal.text,
                textContentColor = pal.textDim,
                title = { Text(stringResource(R.string.library_save_all_title), style = Type.rowName) },
                text = {
                    Text(stringResource(R.string.library_save_all_text))
                },
                confirmButton = {
                    TextButton(
                        enabled = !model.loading && !model.loadError && !model.deleting && model.profiles.isNotEmpty(),
                        modifier = Modifier.testTag("sync_all_confirm"),
                        onClick = {
                            confirmSync = false
                            val count = model.saveAllAsSent()
                            if (count > 0) {
                                snackbar.currentSnackbarData?.dismiss()
                                scope.launch {
                                    snackbar.showSnackbar(resources.getQuantityString(R.plurals.library_profiles_saved, count, count), duration = SnackbarDuration.Short)
                                }
                            }
                        },
                    ) { Text(stringResource(R.string.library_save_all), style = Type.segment, color = pal.accent) }
                },
                dismissButton = {
                    TextButton(onClick = { confirmSync = false }, modifier = Modifier.testTag("sync_all_cancel")) {
                        Text(stringResource(R.string.action_cancel), style = Type.segment, color = pal.textDim)
                    }
                },
                modifier = Modifier.testTag("sync_all_dialog"),
            )
        }

        if (incoming != null) IncomingDialog(model, incoming) { import ->
            onIncomingDone()
            if (import) {
                if (!featureGateNow.value.canSaveNewCustomProfile(model.customProfileCount())) {
                    sheet = Sheet.ProUpgrade
                } else sender.leaveAb {
                    ImportFile.create(
                        model,
                        incoming,
                        headphone = connectedHeadphone?.let(ProfileHeadphone::fromEntry),
                        dacSettings = device.currentPlaybackSettings(),
                    )
                }
            }
        }

        if (showOnboarding) {
            WelcomeOnboardingDialog(
                device = device,
                onGrantUsb = { device.connect() },
                onDoneToHeadphones = {
                    prefs.edit().putBoolean("onboarded_v1", true).apply()
                    showOnboarding = false
                    sheet = Sheet.Headphones
                },
            )
        }

        if (saveDraftPrompt != null) {
            val suggestion = pendingTargetName?.takeIf { it.isNotBlank() }
                ?: suggestedProfileName(
                    connectedHeadphone = connectedHeadphone,
                    simulatedModel = simulatedModel,
                    selectedTargetId = selectedTargetId,
                    dacName = model.importTarget.caps.name,
                )
            val subtitle = suggestedProfileSubtitle(connectedHeadphone, simulatedModel, selectedTargetId)
            SaveProfileDialog(
                suggestedName = suggestion,
                headphoneSubtitle = subtitle,
                onDismiss = { saveDraftPrompt = null },
                onSave = { chosenName ->
                    saveDraftPrompt = null
                    if (!featureGateNow.value.canSaveNewCustomProfile(model.customProfileCount())) {
                        sheet = Sheet.ProUpgrade
                        return@SaveProfileDialog
                    }
                    val saved = model.saveDraftToLibrary(
                        name = chosenName,
                        subtitle = subtitle,
                        headphone = connectedHeadphone?.let(ProfileHeadphone::fromEntry),
                        dacSettings = device.currentPlaybackSettings(),
                        targetId = if (simulatedModel != null) null else selectedTargetId,
                        simulatedModel = simulatedModel?.let(ProfileHeadphone::fromEntry),
                    )
                    pendingTargetName = null
                    pendingTargetCustomName = false
                    if (saved != null) toast(UiText.res(R.string.tune_saved_to_library, saved.name))
                },
            )
        }

        saveChangesPrompt?.let { edited ->
            val live = model.byId(edited.id) ?: edited
            SaveChangesDialog(
                profileName = live.name,
                suggestedNewName = model.suggestedCopyName(live.name),
                editedParts = model.editedParts(live),
                onDismiss = { saveChangesPrompt = null },
                onOverwrite = {
                    saveChangesPrompt = null
                    sentChange(model.overwriteSent(live.id), UiText.res(R.string.library_saved))
                },
                onSaveAsNew = { chosenName ->
                    saveChangesPrompt = null
                    if (!featureGateNow.value.canSaveNewCustomProfile(model.customProfileCount())) {
                        sheet = Sheet.ProUpgrade
                        return@SaveChangesDialog
                    }
                    val saved = model.saveChangesAsNew(live.id, chosenName)
                    if (saved != null) toast(UiText.res(R.string.tune_saved_to_library, saved.name))
                },
            )
        }

        val close = { pickedFile = null; sheet = null }
        val openUpgrade: () -> Unit = { sheet = Sheet.ProUpgrade }
        when (val s = sheet) {
            is Sheet.Edit -> EditSheet(model, s.id, close, onSaveExport, featureGate = featureGate, onUpgradePro = openUpgrade)
            Sheet.New -> NewProfileSheet(
                model, device, editor, close,
                connectedHeadphone = connectedHeadphone?.let(ProfileHeadphone::fromEntry),
                currentDacSettings = device.currentPlaybackSettings(),
                onRestoreBackup = { close(); onRestoreBackup() },
                onAutoEq = { sheet = Sheet.AutoEq(forTune = false) },
                pickedFile = pickedFile,
                onFileRead = { pickedFile = null },
                onPickFile = { picker.launch(arrayOf("text/plain", "application/octet-stream", "*/*")) },
                featureGate = featureGate,
                onUpgradePro = openUpgrade,
            )
            is Sheet.AutoEq -> AutoEqSheet(
                model,
                initialEntry = connectedHeadphone,
                initialTargetId = selectedTargetId,
                initialSimulatedModel = simulatedModel,
                forTune = s.forTune,
                currentDacSettings = device.currentPlaybackSettings(),
                onTargetSelected = { targetId ->
                    headphoneRecalcJob?.cancel()
                    headphoneRecalcJob = null
                    AutoEqRepository.setSelectedTargetId(appContext, dacKey, targetId)
                    selectedTargetId = targetId
                    model.updateCurrentTargetState(
                        headphone = connectedHeadphone?.let(ProfileHeadphone::fromEntry),
                        targetId = if (simulatedModel != null) null else targetId,
                        simulatedModel = simulatedModel?.let(ProfileHeadphone::fromEntry),
                        simulationTargetDelta = selectedSimulationDelta(),
                    )
                },
                onSimulatedModelSelected = { entry ->
                    headphoneRecalcJob?.cancel()
                    headphoneRecalcJob = null
                    AutoEqRepository.setSimulatedModel(appContext, dacKey, entry)
                    simulatedModel = entry
                    model.updateCurrentTargetState(
                        headphone = connectedHeadphone?.let(ProfileHeadphone::fromEntry),
                        targetId = if (entry != null) null else selectedTargetId,
                        simulatedModel = entry?.let(ProfileHeadphone::fromEntry),
                        simulationTargetDelta = selectedSimulationDelta(),
                    )
                },
                onImportedProfileHeadphone = { entry ->
                    headphoneRecalcJob?.cancel()
                    headphoneRecalcJob = null
                    AutoEqRepository.setConnectedHeadphone(appContext, dacKey, entry)
                    connectedHeadphone = entry
                    pendingTargetName = null
                    pendingTargetCustomName = false
                    model.updateCurrentTargetState(
                        headphone = entry.let(ProfileHeadphone::fromEntry),
                        targetId = if (simulatedModel != null) null else selectedTargetId,
                        simulatedModel = simulatedModel?.let(ProfileHeadphone::fromEntry),
                        simulationTargetDelta = selectedSimulationDelta(),
                    )
                },
                onApplyToTune = if (s.forTune) { fittedBands, fittedPreamp, chosenName, userEditedName ->
                    headphoneRecalcJob?.cancel()
                    headphoneRecalcJob = null
                    AutoEqRepository.setMorphPct(appContext, dacKey, 100)
                    morphPct = 100
                    pendingTargetName = chosenName.ifBlank { null }
                    pendingTargetCustomName = userEditedName && chosenName.isNotBlank()
                    model.applyFittedEq(
                        fittedBands,
                        fittedPreamp,
                        targetName = chosenName,
                        headphone = connectedHeadphone?.let(ProfileHeadphone::fromEntry),
                        dacSettings = device.currentPlaybackSettings(),
                        targetId = if (simulatedModel != null) null else selectedTargetId,
                        simulatedModel = simulatedModel?.let(ProfileHeadphone::fromEntry),
                        simulationTargetDelta = selectedSimulationDelta(),
                    )
                } else null,
                onDone = close,
                featureGate = featureGate,
                onUpgradePro = if (billing.isBillingAvailable) openUpgrade else null,
            )
            Sheet.Headphones -> HeadphonePickerSheet(
                model = model,
                dacName = model.importTarget.caps.name,
                current = connectedHeadphone,
                onSelect = { entry ->
                    headphoneRecalcJob?.cancel()
                    headphoneRecalcJob = null
                    val prevHeadphone = connectedHeadphone
                    val key = dacKeyNow.value
                    AutoEqRepository.setConnectedHeadphone(appContext, key, entry)
                    connectedHeadphone = entry
                    pendingTargetName = null
                    pendingTargetCustomName = false
                    close()

                    if (entry == null) {
                        AutoEqRepository.setSimulatedModel(appContext, key, null)
                        simulatedModel = null
                        model.updateCurrentTargetState(
                            headphone = null,
                            targetId = selectedTargetId,
                            simulatedModel = null,
                            simulationTargetDelta = null,
                        )
                        return@HeadphonePickerSheet
                    }
                    if (entry.relativeDir == prevHeadphone?.relativeDir) return@HeadphonePickerSheet

                    val active = model.effectiveProfile
                    val isSavedProfile = active != null && !model.isDraft(active)
                    val shouldRecalculate = if (isSavedProfile) {
                        active.headphone != null ||
                            active.targetId != null ||
                            active.simulatedModel != null ||
                            active.subtitle.isNotBlank() ||
                            AutoEqCatalog.hasSimulationArrow(active.name)
                    } else {
                        active != null && active.bands.isNotEmpty() && !model.draftFromDac &&
                            (prevHeadphone != null || simulatedModel != null || selectedTargetId != AutoEqTargets.DEFAULT.id)
                    }

                    val nextSim = simulatedModel?.takeIf { it.relativeDir != entry.relativeDir }
                    val nextTarget = if (nextSim != null) {
                        AutoEqTargets.DEFAULT
                    } else {
                        AutoEqTargets.findById(selectedTargetId)
                            .takeIf { AutoEqTargets.isFormFactorCompatible(it, entry) }
                            ?: AutoEqTargets.DEFAULT
                    }
                    AutoEqRepository.setSimulatedModel(appContext, key, nextSim)
                    simulatedModel = nextSim
                    AutoEqRepository.setSelectedTargetId(appContext, key, nextTarget.id)
                    selectedTargetId = nextTarget.id
                    model.updateCurrentTargetState(
                        headphone = ProfileHeadphone.fromEntry(entry),
                        targetId = if (nextSim != null) null else nextTarget.id,
                        simulatedModel = nextSim?.let(ProfileHeadphone::fromEntry),
                        simulationTargetDelta = selectedSimulationDelta(),
                    )

                    if (!shouldRecalculate) return@HeadphonePickerSheet

                    val targetDevice = model.importTarget
                    val suggestedName = suggestedProfileName(entry, nextSim, nextTarget.id, targetDevice.caps.name)
                    headphoneRecalcJob = scope.launch {
                        fun deviceFit(eq: ImportedEq, catalogHeadroom: Boolean): ImportedEq {
                            val applied = OpraCatalog.fitForDevice(eq, targetDevice, catalogHeadroom)
                            if (applied.refused) throw IllegalStateException(applied.issues.joinToString("; "))
                            return applied.eq
                        }
                        val fittedEq = if (nextSim != null) {
                            AutoEqRepository.simulateHeadphoneModel(appContext, entry, nextSim, targetDevice)
                                .map { res -> withContext(Dispatchers.Default) { deviceFit(res.eq, catalogHeadroom = false) } }
                        } else {
                            AutoEqRepository.fetchProfile(appContext, entry).mapCatching { txt ->
                                val base = withContext(Dispatchers.Default) { Importer.parse(txt) }
                                    ?: throw IllegalStateException("Could not parse OPRA profile")
                                if (nextTarget.isDefault) {
                                    withContext(Dispatchers.Default) { deviceFit(base, catalogHeadroom = true) }
                                } else {
                                    val retargeted = AutoEqRepository.retargetProfile(appContext, entry, base, nextTarget, targetDevice).getOrThrow()
                                    withContext(Dispatchers.Default) { deviceFit(retargeted.eq, catalogHeadroom = true) }
                                }
                            }
                        }
                        if (!isActive) return@launch
                        fittedEq.onSuccess { eq ->
                            if (eq.bands.isNotEmpty()) {
                                sender.leaveAb {
                                    AutoEqRepository.setMorphPct(appContext, dacKeyNow.value, 100)
                                    morphPct = 100
                                    pendingTargetName = suggestedName.ifBlank { null }
                                    pendingTargetCustomName = false
                                    model.applyFittedEq(
                                        eq.bands,
                                        eq.preampDb,
                                        targetName = suggestedName,
                                        headphone = ProfileHeadphone.fromEntry(entry),
                                        dacSettings = device.currentPlaybackSettings(),
                                        targetId = if (nextSim != null) null else nextTarget.id,
                                        simulatedModel = nextSim?.let(ProfileHeadphone::fromEntry),
                                        simulationTargetDelta = selectedSimulationDelta(),
                                    )
                                    toast(UiText.res(R.string.autoeq_target_applied, suggestedName))
                                }
                            }
                        }.onFailure { err ->
                            toast(UiText.res(R.string.autoeq_profile_failed, err.message ?: resources.getString(R.string.autoeq_error_generic)))
                        }
                    }
                },
                onDone = close,
                featureGate = featureGate,
                onUpgradePro = if (billing.isBillingAvailable) openUpgrade else null,
            )
            is Sheet.Value -> ValueSheet(model, s.param, close)
            is Sheet.BandActions -> BandSheet(model, s.index, close)
            is Sheet.SendFailure -> SendFailureSheet(s.reason, close)
            is Sheet.Report -> ReportSheet(s.dac, close, { toast(it) }) { added ->
                // ADD TO HEADPHONESSHAPE PEQ: the DAC is stored; it is connected like any supported one (a simulated unknown device becomes the simulated unit of its template)
                io.github.tom3k5.headphonesshapepeq.core.DeviceTarget.forAdded(added)?.let { t ->
                    if (s.dac.key.startsWith("simulated:")) { unknownDacs?.simulate(null); device.simulateAdded(t) } else { unknownDacs?.refresh(); device.refresh(read = true) }
                }
            }
            Sheet.ProUpgrade -> ProUpgradeSheet(billing, close)
            Sheet.Backup -> BackupRestoreSheet(
                onBackup = {
                    if (!featureGateNow.value.canExportFiles) sheet = Sheet.ProUpgrade else onBackup()
                },
                onRestore = {
                    if (!featureGateNow.value.canImportMultiProfileBackup) sheet = Sheet.ProUpgrade else onRestoreBackup()
                },
                onDone = close,
            )

            null -> Unit
        }
        // The factory reset sheet is outside the DAC SETTINGS page: the DAC leaves the bus after the reset and the page goes with it.
        if (device.resetUi != ResetUi.Idle) FactoryResetSheet(device)
        // The replug test of a DAC under test: asks for the unplug after a verified send, then shows the result with REPORT (TestWatch.guide; closing it leaves the card in the Library)
        io.github.tom3k5.headphonesshapepeq.usb.TestWatch.guide?.let { io.github.tom3k5.headphonesshapepeq.ui.sheets.ReplugSheet(it) { t -> toast(t) } }

        // Back while the cards are apart glues them back (as DONE); leaving the library page ends REORDER too.
        BackHandler(enabled = reorder && sheet == null && !service && !licences) { haptics.segTap(); reorder = false }
        LaunchedEffect(pager) {
            snapshotFlow { logicalPage(pager.settledPage) }.collect { if (it != Page.LIBRARY) reorder = false }
        }
        // Back from EQ goes to the Library (as before); back from DAC Settings goes to EQ.
        val backFrom = logicalPage(pager.currentPage)
        BackHandler(enabled = sheet == null && !service && !licences && (backFrom == Page.TUNE || backFrom == Page.DAC)) {
            val to = if (backFrom == Page.DAC) Page.TUNE else Page.LIBRARY
            sender.leaveAb { scope.launch { pagesNow.value.indexOf(to).takeIf { it >= 0 }?.let { pager.animateScrollToPage(it) } } }
        }
        }
    }
}

private fun suggestedProfileName(
    connectedHeadphone: AutoEqCatalog.Entry?,
    simulatedModel: AutoEqCatalog.Entry?,
    selectedTargetId: String,
    dacName: String,
): String {
    val targetLabel = AutoEqTargets.findById(selectedTargetId).shortLabel
    return AutoEqCatalog.profileName(
        sourceHeadphoneName = connectedHeadphone?.name,
        targetModelName = simulatedModel?.name,
        targetShortLabel = targetLabel,
        fallbackLabel = dacName,
        maxLen = AppModel.NAME_MAX,
    )
}

private fun suggestedProfileSubtitle(
    connectedHeadphone: AutoEqCatalog.Entry?,
    simulatedModel: AutoEqCatalog.Entry?,
    selectedTargetId: String,
): String {
    val target = AutoEqTargets.findById(selectedTargetId)
    return AutoEqCatalog.profileSubtitle(
        sourceEntry = connectedHeadphone,
        targetModel = simulatedModel,
        targetShortLabel = target.shortLabel,
        isDefaultTarget = target.isDefault,
    )
}

/** The interrupted-send line takes the status bar inset when visible. Otherwise the page takes it as usual. */
@Composable
private fun abRestoreWarning(sender: Sender, top: Dp): Dp {
    val why = sender.abRestoreFailure ?: return top
    Text(
        stringResource(R.string.tune_send_interrupted, why.asString()),
        color = pal.text, style = Type.small,
        modifier = Modifier.fillMaxWidth().padding(top = top).clickable { sender.dismissAbRestoreFailure() }
            .heightIn(min = 48.dp).padding(horizontal = Grid.SIDE, vertical = 8.dp).testTag("send_interrupted"),
    )
    return 0.dp
}

/** IMPORT? for a .txt opened with or shared to HeadphonesShape PEQ: what it holds for the device in use, then IMPORT / CANCEL. */
@Composable
private fun IncomingDialog(model: AppModel, incoming: Incoming, onAnswer: (import: Boolean) -> Unit) {
    val raw = incoming.eq
    val (eq, report) = if (raw != null) Importer.fit(raw, model.importTarget) else null to null
    val ok = eq != null && eq.bands.isNotEmpty()
    AlertDialog(
        onDismissRequest = { onAnswer(false) },
        shape = RoundedCornerShape(Radii.L),
        containerColor = pal.surface2,
        titleContentColor = pal.text,
        textContentColor = pal.textDim,
        title = { Text(stringResource(if (ok) R.string.incoming_title else R.string.incoming_title_cannot), style = Type.rowName) },
        text = {
            Text(
                if (eq != null && ok) {
                    val n = eq.bands.size
                    val name = incoming.name ?: stringResource(R.string.incoming_default_name)
                    if (report == null) pluralStringResource(R.plurals.incoming_summary, n, name, n)
                    else pluralStringResource(R.plurals.incoming_summary_report, n, name, n, report.asString())
                } else (incoming.error ?: report ?: ImportFile.NO_FILTERS).asString(),
            )
        },
        confirmButton = {
            TextButton(onClick = { onAnswer(ok) }, modifier = Modifier.testTag("import_confirm")) {
                Text(stringResource(if (ok) R.string.incoming_import else R.string.action_ok), style = Type.segment, color = pal.accent)
            }
        },
        dismissButton = if (ok) { {
            TextButton(onClick = { onAnswer(false) }, modifier = Modifier.testTag("import_cancel")) {
                Text(stringResource(R.string.action_cancel), style = Type.segment, color = pal.textDim)
            }
        } } else null,
        modifier = Modifier.testTag("import_dialog"),
    )
}

/**
 * The page switch: a pressed-in block (full width, [BAR_H] tall) with a raised orange part that follows the pager position
 * continuously, under equal labelled parts - EQ (Tune) and LIBRARY, and DAC (settings) left of them while the DAC has settings.
 * Tapping a part goes there. [pages] are the logical ids ([Page]) in pager order.
 */
@Composable
private fun PageBar(pager: PagerState, pages: List<Int>, onPage: (Int) -> Unit, modifier: Modifier = Modifier) {
    val c = pal
    val haptics = LocalHaptics.current
    val n = pages.size
    val name = stringResource(when (pages.getOrNull(pager.settledPage)) { Page.DAC -> R.string.page_description_dac; Page.TUNE -> R.string.page_description_tune; else -> R.string.page_description_library })
    val track = RoundedCornerShape(Radii.L)
    val knob = RoundedCornerShape(Radii.M)
    Box(
        modifier
            .fillMaxWidth()
            .padding(horizontal = Grid.SIDE)
            .height(BAR_H)
            .clip(track)
            .background(c.track)
            .sink(track)
            .padding(Grid.INSET)
            .semantics { contentDescription = name }
            .testTag("page_bar"),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .layout { m, cs ->
                    val part = cs.maxWidth / n
                    val pl = m.measure(Constraints.fixed(part, cs.maxHeight))
                    layout(cs.maxWidth, cs.maxHeight) {
                        val p = (pager.currentPage + pager.currentPageOffsetFraction).coerceIn(0f, (n - 1).toFloat())
                        // relative: on a right-to-left phone the pager and the labels are mirrored (page 0 on the right), so is the knob
                        pl.placeRelative((p * part).roundToInt(), 0)
                    }
                }
                .lift(knob, Lift.RAISED)
                .background(c.accent, knob),
        )
        Row(Modifier.fillMaxSize()) {
            val none = remember { MutableInteractionSource() }
            pages.forEachIndexed { i, page ->
                val (label, icon, tag) = when (page) {
                    Page.DAC -> Triple(stringResource(R.string.page_dac), MaterialIcons.Outlined.Tune, "page_bar_dac")
                    Page.TUNE -> Triple(stringResource(R.string.page_eq), MaterialIcons.Outlined.GraphicEq, "page_bar_tune")
                    else -> Triple(stringResource(R.string.page_library), MaterialIcons.Outlined.LibraryMusic, "page_bar_library")
                }
                // On the active orange knob (onAccent), and matching high-contrast text (c.text) when inactive like all other segmented controls.
                val tint by animateColorAsState(
                    if (pager.currentPage == i) c.onAccent else c.text,
                    tween(150),
                    label = "page-bar-tint",
                )
                PageHalf(
                    label, icon, tint,
                    Modifier.weight(1f).pressStart { if (pager.targetPage != i) haptics.segStart() }.clickable(none, null) { onPage(page) }.testTag(tag),
                )
            }
        }
    }
}

@Composable
private fun PageHalf(label: String, icon: ImageVector, color: Color, modifier: Modifier) {
    Row(modifier.fillMaxHeight().padding(horizontal = 8.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(6.dp))
        BasicText(
            text = label,
            style = Type.button.copy(color = color),
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = 11.sp, maxFontSize = 15.sp),
        )
    }
}

/** The pager has visually arrived at a page when it shows it within this fraction of a page of rest (the end CLICK of a page change plays then). */
private const val PAGE_ARRIVED = 0.03f
