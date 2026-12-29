package io.github.tom3k5.headphonesshapepeq.ui

import android.content.Context
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.tom3k5.headphonesshapepeq.R
import io.github.tom3k5.headphonesshapepeq.billing.BillingGateway
import io.github.tom3k5.headphonesshapepeq.billing.BillingMessage
import io.github.tom3k5.headphonesshapepeq.billing.FeatureGate
import io.github.tom3k5.headphonesshapepeq.billing.ProUpgradeSheet
import io.github.tom3k5.headphonesshapepeq.core.AutoEqCatalog
import io.github.tom3k5.headphonesshapepeq.core.AutoEqTargets
import io.github.tom3k5.headphonesshapepeq.core.BuildChannel
import io.github.tom3k5.headphonesshapepeq.core.DacImport
import io.github.tom3k5.headphonesshapepeq.core.DeviceTarget
import io.github.tom3k5.headphonesshapepeq.core.ExportFormat
import io.github.tom3k5.headphonesshapepeq.core.Profile
import io.github.tom3k5.headphonesshapepeq.core.ProfileHeadphone
import io.github.tom3k5.headphonesshapepeq.core.Proven
import io.github.tom3k5.headphonesshapepeq.model.AppModel
import io.github.tom3k5.headphonesshapepeq.model.AutoEqRepository
import io.github.tom3k5.headphonesshapepeq.model.DacEditor
import io.github.tom3k5.headphonesshapepeq.model.ImportFile
import io.github.tom3k5.headphonesshapepeq.model.Importer
import io.github.tom3k5.headphonesshapepeq.model.Incoming
import io.github.tom3k5.headphonesshapepeq.model.LastDac
import io.github.tom3k5.headphonesshapepeq.model.OpraRepository
import io.github.tom3k5.headphonesshapepeq.model.Page
import io.github.tom3k5.headphonesshapepeq.model.Sender
import io.github.tom3k5.headphonesshapepeq.model.SimulationTargetStore
import io.github.tom3k5.headphonesshapepeq.ui.dac.DacEdits
import io.github.tom3k5.headphonesshapepeq.ui.dac.DacScreen
import io.github.tom3k5.headphonesshapepeq.ui.dac.TestDacPage
import io.github.tom3k5.headphonesshapepeq.ui.kit.LocalHaptics
import io.github.tom3k5.headphonesshapepeq.ui.kit.LocalPagerLock
import io.github.tom3k5.headphonesshapepeq.ui.kit.MaterialIcons
import io.github.tom3k5.headphonesshapepeq.ui.kit.PagerLock
import io.github.tom3k5.headphonesshapepeq.ui.kit.pressStart
import io.github.tom3k5.headphonesshapepeq.ui.kit.rememberGatedHapticFeedback
import io.github.tom3k5.headphonesshapepeq.ui.kit.rememberHaptics
import io.github.tom3k5.headphonesshapepeq.ui.layout.AdaptiveNavigationRail
import io.github.tom3k5.headphonesshapepeq.ui.layout.ProvideAdaptiveMetrics
import io.github.tom3k5.headphonesshapepeq.ui.library.LibraryActions
import io.github.tom3k5.headphonesshapepeq.ui.library.LibraryScreen
import io.github.tom3k5.headphonesshapepeq.ui.sheets.BackupRestoreSheet
import io.github.tom3k5.headphonesshapepeq.ui.sheets.BandSheet
import io.github.tom3k5.headphonesshapepeq.ui.sheets.EditSheet
import io.github.tom3k5.headphonesshapepeq.ui.sheets.FactoryResetSheet
import io.github.tom3k5.headphonesshapepeq.ui.sheets.HeadphonePickerSheet
import io.github.tom3k5.headphonesshapepeq.ui.sheets.NewProfileSheet
import io.github.tom3k5.headphonesshapepeq.ui.sheets.ReplugSheet
import io.github.tom3k5.headphonesshapepeq.ui.sheets.ReportSheet
import io.github.tom3k5.headphonesshapepeq.ui.sheets.SaveChangesDialog
import io.github.tom3k5.headphonesshapepeq.ui.sheets.SaveProfileDialog
import io.github.tom3k5.headphonesshapepeq.ui.sheets.SendFailureSheet
import io.github.tom3k5.headphonesshapepeq.ui.sheets.Sheet
import io.github.tom3k5.headphonesshapepeq.ui.sheets.ValueSheet
import io.github.tom3k5.headphonesshapepeq.ui.sheets.WelcomeOnboardingDialog
import io.github.tom3k5.headphonesshapepeq.ui.tune.Param
import io.github.tom3k5.headphonesshapepeq.ui.tune.ToneMood
import io.github.tom3k5.headphonesshapepeq.ui.tune.ToneTiltState
import io.github.tom3k5.headphonesshapepeq.ui.tune.toToneTiltState
import io.github.tom3k5.headphonesshapepeq.ui.tune.TuneActions
import io.github.tom3k5.headphonesshapepeq.ui.tune.TuneScreen
import io.github.tom3k5.headphonesshapepeq.usb.AddedStore
import io.github.tom3k5.headphonesshapepeq.usb.DeviceController
import io.github.tom3k5.headphonesshapepeq.usb.Link
import io.github.tom3k5.headphonesshapepeq.usb.ResetUi
import io.github.tom3k5.headphonesshapepeq.usb.TestWatch
import io.github.tom3k5.headphonesshapepeq.usb.UnknownDac
import io.github.tom3k5.headphonesshapepeq.usb.UnknownDacs
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch

private class UndoVisuals(
    override val message: String,
    override val actionLabel: String,
    val deletedId: String? = null,
) : SnackbarVisuals {
    override val withDismissAction = false
    override val duration = SnackbarDuration.Indefinite
}

private const val PAGE_ARRIVED = 0.03f

/**
 * Clean-slate M3 Adaptive App Shell wrapping the entire hierarchy (pages, rail/bar, sheets, dialogs)
 * inside [ProvideAdaptiveMetrics] so Compact uses ModalBottomSheet + 50 dp PageBar while Medium/Expanded
 * use NavigationRail + trailing Modal Side Sheet.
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
    unknownDacs: UnknownDacs? = null,
) {
    LaunchedEffect(device.protocol) { model.protocol = device.protocol }
    val appContext = LocalContext.current.applicationContext
    val lastDac = remember { LastDac(appContext) }
    val attached = device.link != Link.NO_DAC
    val effectiveTarget = if (attached) device.protocol else lastDac.target ?: device.protocol
    LaunchedEffect(device.protocol, device.link) {
        if (attached) lastDac.seen(device.protocol)
        model.importTarget = effectiveTarget
    }
    LaunchedEffect(device, model) { device.activeProfileProvider = { model.effectiveProfile } }

    val dacKey = DeviceTarget.recordIdOf(effectiveTarget) ?: effectiveTarget.caps.name
    var connectedHeadphone by remember(dacKey) { mutableStateOf(AutoEqRepository.getConnectedHeadphone(appContext, dacKey)) }
    var selectedTargetId by remember(dacKey) { mutableStateOf(AutoEqRepository.getSelectedTargetId(appContext, dacKey)) }
    var simulatedModel by remember(dacKey) { mutableStateOf(AutoEqRepository.getSimulatedModel(appContext, dacKey)) }
    var morphPct by remember(dacKey) { mutableIntStateOf(AutoEqRepository.getMorphPct(appContext, dacKey)) }
    var toneTilt by remember(dacKey) { mutableStateOf(ToneTiltState.NEUTRAL) }

    val haptics = rememberHaptics()
    val entitlement by billing.entitlement.collectAsState()
    val billingMessage by billing.message.collectAsState()
    val featureGate = remember(entitlement) { FeatureGate(entitlement) }
    val featureGateNow = rememberUpdatedState(featureGate)

    var pickedFile by rememberSaveable { mutableStateOf<Uri?>(null) }
    var sheet by remember { mutableStateOf<Sheet?>(if (pickedFile != null) Sheet.New else null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        pickedFile = uri
        sheet = Sheet.New
    }

    if (model.loading || model.loadError) {
        Box(Modifier.fillMaxSize().background(pal.bg).padding(24.dp), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (model.loadError) {
                    Text(stringResource(R.string.app_library_load_error), color = pal.text)
                    CompositionLocalProvider(LocalHaptics provides haptics) {
                        AppButton(stringResource(R.string.app_retry_loading), { model.load() }, primary = true)
                    }
                } else {
                    Text(stringResource(R.string.app_loading_library), color = pal.textDim)
                }
            }
        }
        return
    }

    val pagerLock = remember { PagerLock() }
    val gatedFeedback = rememberGatedHapticFeedback(haptics)

    CompositionLocalProvider(
        LocalHaptics provides haptics,
        LocalHapticFeedback provides gatedFeedback,
        LocalPagerLock provides pagerLock,
        LocalContentColor provides MaterialTheme.colorScheme.onSurface,
    ) {
        val context = LocalContext.current
        val resources = LocalResources.current
        val prefs = remember { context.getSharedPreferences("ui", Context.MODE_PRIVATE) }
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
        var reorder by remember { mutableStateOf(false) }
        val snackbar = remember { SnackbarHostState() }
        val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val nav = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val compactBottom = nav + Grid.BAR_EDGE + Grid.BAR_H + 8.dp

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
        LaunchedEffect(pager) {
            snapshotFlow { model.pageRequest }.filterNotNull().collect { p ->
                model.pageRequest = null
                sender.leaveAb { scope.launch { pagesNow.value.indexOf(p).takeIf { it >= 0 }?.let { pager.animateScrollToPage(it) } } }
            }
        }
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
                snapshotFlow { logicalPage(pager.targetPage) != logicalPage(pager.settledPage) }.drop(1).collect { away ->
                    if (dragging) {
                        if (away) haptics.segStart() else haptics.threshold(false)
                    }
                }
            }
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

        val onDacPage = logicalPage(pager.settledPage) == Page.DAC
        LaunchedEffect(onDacPage, device.link, device.connectReads) {
            if (device.dacTarget != null && !device.dacIsPreview && device.link == Link.CONNECTED && (onDacPage || !device.settingsRead)) {
                device.readSettings()
            }
        }
        LaunchedEffect(pager) {
            snapshotFlow { logicalPage(pager.targetPage) }.collect { if (it != Page.TUNE) sender.leaveAb(cancelAudition = true) }
        }
        LaunchedEffect(model, sender) {
            snapshotFlow { model.effectiveProfile }.collect { p -> if (sender.bypassed && (p == null || !sender.canAb(p))) sender.leaveAb() }
        }
        LaunchedEffect(device.link, device.snapshot, device.protocol, model.currentId, model.draftEdited, model.profileLoadEpoch) {
            if (model.currentId != null || model.draftEdited) return@LaunchedEffect
            val snap = if (device.link == Link.CONNECTED) device.snapshot else null
            val content = snap?.let { device.contentOf(it) }
            val imported = if (snap != null && content != null) (snap.importExact() as? DacImport.Ready)?.eq else null
            val hasCustom = imported != null && snap?.hasActiveEqCurve() == true
            model.syncDacDraft(
                bands = if (hasCustom) imported.bands else null,
                preampDb = if (hasCustom) imported.preampDb else null,
                hasCustom = hasCustom,
                caps = device.protocol.caps,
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

        fun sentChange(r: AppModel.SentChange, done: UiText): Boolean = when (r) {
            AppModel.SentChange.NoCheckpoint -> { toast(UiText.res(R.string.library_no_saved_version)); false }
            AppModel.SentChange.AlreadyThere -> { toast(UiText.res(R.string.library_already_saved)); false }
            is AppModel.SentChange.Changed -> { undoable(done, onUndo = r.undo, onGone = {}); true }
        }

        val dacKeyNow = rememberUpdatedState(dacKey)
        val connectedHeadphoneNow = rememberUpdatedState(connectedHeadphone)
        val selectedTargetIdNow = rememberUpdatedState(selectedTargetId)
        val simulatedModelNow = rememberUpdatedState(simulatedModel)
        val toneTiltNow = rememberUpdatedState(toneTilt)
        val pendingTargetNameNow = rememberUpdatedState(pendingTargetName)
        val pendingTargetCustomNameNow = rememberUpdatedState(pendingTargetCustomName)

        fun resetTuneSessionUi() {
            val key = dacKeyNow.value
            AutoEqRepository.setSimulatedModel(appContext, key, null)
            simulatedModel = null
            AutoEqRepository.setSelectedTargetId(appContext, key, AutoEqTargets.DEFAULT.id)
            selectedTargetId = AutoEqTargets.DEFAULT.id
            AutoEqRepository.setMorphPct(appContext, key, 100)
            morphPct = 100
            toneTilt = ToneTiltState.NEUTRAL
            pendingTargetName = null
            pendingTargetCustomName = false
        }

        LaunchedEffect(device.resetUi) {
            if (device.resetUi is ResetUi.Result) {
                resetTuneSessionUi()
                model.resetToFlatSession()
            }
        }

        fun activeDraftOrSavedTargetId(candidate: String?): String? =
            if (model.currentId == null && !model.draftFitted) null else candidate

        fun selectedSimulationDelta() = connectedHeadphone?.let { a ->
            simulatedModel?.let { b ->
                SimulationTargetStore.load(appContext, OpraRepository.presetId(a), OpraRepository.presetId(b))
            }
        }

        fun syncProfileUiFromProfile(p: Profile) {
            val key = dacKeyNow.value
            val cachedEntries = AutoEqRepository.cachedIndexEntries()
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
                } else needAsyncHp = true
            } else {
                AutoEqRepository.setConnectedHeadphone(appContext, key, null)
                connectedHeadphone = null
            }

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
                        ?.takeIf { matched -> directHp == null || !OpraRepository.samePreset(matched, directHp) }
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
            toneTilt = p.toneTilt?.toToneTiltState() ?: ToneTiltState.NEUTRAL
            pendingTargetName = null
            pendingTargetCustomName = false
            if (needAsyncHp || needAsyncSim) {
                scope.launch {
                    val entries = AutoEqRepository.loadIndex(appContext).getOrNull()?.entries ?: return@launch
                    if (model.currentId != p.id) return@launch
                    val curKey = dacKeyNow.value
                    var resolvedHp = directHp
                    if (needAsyncHp) {
                        val matched = AutoEqCatalog.matchProfileSubtitle(entries, p.subtitle)
                        AutoEqRepository.setConnectedHeadphone(appContext, curKey, matched)
                        connectedHeadphone = matched
                        resolvedHp = matched
                    }
                    if (needAsyncSim) {
                        AutoEqCatalog.matchSimulatedModelName(entries, p.name)
                            ?.takeIf { matchedSim -> resolvedHp == null || !OpraRepository.samePreset(matchedSim, resolvedHp) }
                            ?.let { matchedSim ->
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
            if (p.dacSettings.isNotEmpty()) device.applyProfileSettings(p.dacSettings)
        }

        LaunchedEffect(dacKey, model.currentId, model.profileLoadEpoch) {
            val cur = model.current
            if (cur != null) syncProfileUiFromProfile(cur)
            else toneTilt = model.draft?.toneTilt?.toToneTiltState() ?: ToneTiltState.NEUTRAL
        }
        // Keep simulatedModel aligned with an unfitted draft so stale prefs never resurrect a cleared simulation.
        LaunchedEffect(dacKey, model.currentId, model.profileLoadEpoch, model.draftFitted, model.draft?.simulatedModel) {
            if (model.currentId == null && model.draft != null && !model.draftFitted) {
                val draftSim = model.draft?.simulatedModel?.toEntry()
                if (draftSim == null && simulatedModel != null) {
                    AutoEqRepository.setSimulatedModel(appContext, dacKey, null)
                    simulatedModel = null
                }
            }
        }
        val notice = model.notice
        LaunchedEffect(notice) {
            if (notice != null) {
                model.notice = null
                snackbar.currentSnackbarData?.dismiss()
                scope.launch { snackbar.showSnackbar(notice.text.resolve(context), duration = if (notice.long) SnackbarDuration.Long else SnackbarDuration.Short) }
            }
        }
        val recentlyDeleted = model.recentlyDeleted
        LaunchedEffect(recentlyDeleted?.id) {
            if (recentlyDeleted == null) return@LaunchedEffect
            snackbar.currentSnackbarData?.dismiss()
            val v = UndoVisuals(resources.getString(R.string.library_deleted, recentlyDeleted.name), resources.getString(R.string.action_undo), recentlyDeleted.id)
            if (snackbar.showSnackbar(v) == SnackbarResult.ActionPerformed) model.undoDelete(recentlyDeleted.id)
            else model.finishDelete(recentlyDeleted.id)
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

        val libraryActions = remember(model) {
            object : LibraryActions {
                override fun choose(p: Profile) {
                    sender.leaveAb { restored ->
                        if (!restored) return@leaveAb
                        val hadRam = device.hasActiveRamAudition
                        resetTuneSessionUi()
                        model.choose(p.id, reloadSaved = true)
                        model.byId(p.id)?.let { chosen ->
                            applyProfileToDac(chosen)
                            if (hadRam) sender.auditionInRam(chosen, delayMs = 20L)
                        }
                    }
                }
                override fun edit(id: String) { sender.leaveAb { sheet = Sheet.Edit(id) } }
                override fun newProfile() { sender.leaveAb { sheet = Sheet.New } }
                override fun syncAll() { if (!model.loading && !model.loadError && !model.deleting && model.profiles.isNotEmpty()) confirmSync = true }
                override fun archive(p: Profile) {
                    model.setArchived(p.id, true)
                    undoable(UiText.res(R.string.library_archived, p.name), onUndo = { model.setArchived(p.id, false) }, onGone = {})
                }
                override fun restore(p: Profile) { model.setArchived(p.id, false) }
                override fun restoreSent(p: Profile): Boolean {
                    val wasCurrent = p.id == model.currentId
                    val r = model.restoreSent(p.id)
                    if (r is AppModel.SentChange.Changed) {
                        undoable(
                            UiText.res(R.string.library_restored_to_saved),
                            onUndo = {
                                r.undo()
                                model.byId(p.id)?.let { undone ->
                                    if (p.id == model.currentId) {
                                        syncProfileUiFromProfile(undone)
                                        sender.auditionInRam(undone, delayMs = 20L)
                                    }
                                }
                            },
                            onGone = {},
                        )
                        sender.leaveAb { restored ->
                            if (!restored) return@leaveAb
                            val hadRam = device.hasActiveRamAudition
                            resetTuneSessionUi()
                            model.choose(p.id, open = true, reloadSaved = false)
                            model.byId(p.id)?.let { chosen ->
                                applyProfileToDac(chosen)
                                if (hadRam) sender.auditionInRam(chosen, delayMs = 20L)
                            }
                        }
                        return true
                    }
                    if (!wasCurrent) {
                        sender.leaveAb { restored ->
                            if (!restored) return@leaveAb
                            val hadRam = device.hasActiveRamAudition
                            resetTuneSessionUi()
                            model.choose(p.id, open = true, reloadSaved = true)
                            model.byId(p.id)?.let { chosen ->
                                applyProfileToDac(chosen)
                                if (hadRam) sender.auditionInRam(chosen, delayMs = 20L)
                            }
                        }
                        return true
                    }
                    return sentChange(r, UiText.res(R.string.library_restored_to_saved))
                }
                override fun overwriteSent(p: Profile): Boolean = sentChange(model.overwriteSent(p.id), UiText.res(R.string.library_saved))
                override fun saveEdited(p: Profile) { if (model.canRevertToSent(p)) saveChangesPrompt = p else overwriteSent(p) }
                override fun delete(p: Profile) { model.delete(p.id) }
                override fun service() { if (Proven.channel == BuildChannel.PERF) sender.leaveAb { service = true } }
                override fun licences() { sender.leaveAb { licences = true } }
                override fun upgradePro() { sender.leaveAb { sheet = Sheet.ProUpgrade } }
                override fun backup() { sheet = Sheet.Backup }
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
                    if (!model.canSaveOnTune(p)) {
                        toast(UiText.res(if (model.isDraft(p)) R.string.tune_save_need_eq else R.string.library_already_saved))
                        return
                    }
                    if (model.isDraft(p)) {
                        if (!featureGateNow.value.canSaveNewCustomProfile(model.customProfileCount())) {
                            sheet = Sheet.ProUpgrade
                            return
                        }
                        val hpNow = connectedHeadphoneNow.value
                        val simNow = simulatedModelNow.value
                        val targetNow = selectedTargetIdNow.value
                        val tiltNow = toneTiltNow.value
                        val activeTargetId = if (simNow == null && model.draftFitted) (p.targetId ?: targetNow) else null
                        val directName = pendingTargetNameNow.value?.takeIf {
                            pendingTargetCustomNameNow.value && it.isNotBlank() && tiltNow.isNeutral && model.draftFitted
                        }
                        if (directName != null) {
                            val sub = suggestedProfileSubtitle(hpNow, simNow, activeTargetId)
                            val saved = model.saveDraftToLibrary(
                                name = directName,
                                subtitle = sub,
                                headphone = hpNow?.let(ProfileHeadphone::fromEntry),
                                dacSettings = device.currentPlaybackSettings(),
                                targetId = activeTargetId,
                                simulatedModel = simNow?.let(ProfileHeadphone::fromEntry),
                                fallbackProfile = p,
                            )
                            if (saved != null) {
                                pendingTargetName = null
                                pendingTargetCustomName = false
                                toast(UiText.res(R.string.tune_saved_to_library, saved.name))
                            } else {
                                toast(UiText.res(R.string.tune_save_failed))
                            }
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
                    model.byId(p.id)?.let { reverted ->
                        applyProfileToDac(reverted)
                        if (device.hasActiveRamAudition || !sender.isOnDac(reverted)) {
                            sender.auditionInRam(reverted, delayMs = 20L)
                        }
                    }
                }
                override fun service() { if (Proven.channel == BuildChannel.PERF) sender.leaveAb { service = true } }
            }
        }

        // ProvideAdaptiveMetrics wraps EVERYTHING (main content, sheets, dialogs) so Medium/Expanded sheets open as M3 Side Sheets.
        ProvideAdaptiveMetrics(
            Modifier
                .fillMaxSize()
                .background(pal.bg)
                .semantics { testTagsAsResourceId = true }
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
        ) { metrics ->
            val pageBottom = if (metrics.useNavigationRail) nav + Grid.GAP else compactBottom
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
                        userScrollEnabled = !pagerLock.locked && !reorder,
                        modifier = Modifier.fillMaxSize(),
                        key = { pagesNow.value.getOrNull(it) ?: (-1 - it) },
                    ) { page ->
                        when (pagesNow.value.getOrNull(page)) {
                            Page.DAC -> Column(Modifier.fillMaxSize().testTag("page_dac")) {
                                val pageTop = abRestoreWarning(sender, top)
                                val testDac = device.protocol.added?.takeIf { device.dacIsTest }
                                if (testDac != null) {
                                    TestDacPage(testDac, pageTop, pageBottom, onToast = ::toast) {
                                        if (device.protocol.added != testDac || !device.dacIsTest) return@TestDacPage
                                        if (!AddedStore.tryRemove(context.applicationContext, testDac)) {
                                            toast(UiText.res(R.string.app_not_saved))
                                            return@TestDacPage
                                        }
                                        TestWatch.forget(context.applicationContext, testDac)
                                        if (device.isSimulated) device.simulate(null) else { unknownDacs?.refresh(); device.refresh(read = true) }
                                    }
                                } else {
                                    DacScreen(
                                        device = device,
                                        edits = dacEdits,
                                        top = pageTop,
                                        bottom = pageBottom,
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
                                            model.updateCurrentDacSetting(id, value, baselineSettings = device.currentPlaybackSettings())
                                        },
                                    )
                                }
                            }
                            Page.TUNE -> Column(Modifier.fillMaxSize().testTag("page_tune")) {
                                val pageTop = abRestoreWarning(sender, top)
                                TuneScreen(
                                    model = model,
                                    device = device,
                                    sender = sender,
                                    editor = editor,
                                    actions = tuneActions,
                                    top = pageTop,
                                    bottom = pageBottom,
                                    connectedHeadphone = connectedHeadphone,
                                    selectedTargetId = selectedTargetId,
                                    simulatedModel = simulatedModel,
                                    morphPct = morphPct,
                                    onMorphPctChange = { pct ->
                                        AutoEqRepository.setMorphPct(appContext, dacKey, pct)
                                        morphPct = pct
                                    },
                                    toneTilt = toneTilt,
                                    onToneTiltChange = { toneTilt = it },
                                    onToneTiltEdited = {
                                        pendingTargetName = null
                                        pendingTargetCustomName = false
                                    },
                                    onSelectTargetId = { id ->
                                        AutoEqRepository.setSelectedTargetId(appContext, dacKey, id)
                                        selectedTargetId = id
                                        model.updateCurrentTargetState(
                                            headphone = connectedHeadphone?.let(ProfileHeadphone::fromEntry),
                                            targetId = activeDraftOrSavedTargetId(if (simulatedModel != null) null else id),
                                            simulatedModel = simulatedModel?.let(ProfileHeadphone::fromEntry),
                                            simulationTargetDelta = selectedSimulationDelta(),
                                        )
                                    },
                                    onPickHeadphones = { sender.leaveAb { sheet = Sheet.Headphones } },
                                    onPickTarget = { sender.leaveAb { sheet = Sheet.AutoEq(forTune = true) } },
                                    onOpenDacTab = { sender.leaveAb { model.pageRequest = Page.DAC } },
                                )
                            }
                            else -> Column(Modifier.fillMaxSize().testTag("page_library")) {
                                val pageTop = abRestoreWarning(sender, top)
                                LibraryScreen(
                                    model = model,
                                    device = device,
                                    sender = sender,
                                    actions = libraryActions,
                                    archiveOpen = archiveOpen,
                                    onArchiveOpen = { archiveOpen = it; prefs.edit().putBoolean("archiveOpen", it).apply() },
                                    top = pageTop,
                                    bottom = pageBottom,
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

                    Box(Modifier.align(Alignment.TopCenter).fillMaxWidth().height(top).background(pal.bg))

                    val doneShown by animateFloatAsState(if (reorder) 1f else 0f, tween(220, easing = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)), label = "done-bar")
                    if (!metrics.useNavigationRail && doneShown < 1f) {
                        Box(
                            Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .height(nav + Grid.BAR_EDGE + Grid.BAR_H + 4.dp)
                                .background(pal.bg)
                                .graphicsLayer { alpha = 1f - doneShown },
                        )
                        PageBar(
                            pager = pager,
                            pages = pages,
                            onPage = selectPage,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = nav + Grid.BAR_EDGE)
                                .graphicsLayer {
                                    alpha = 1f - doneShown
                                    translationY = 72.dp.toPx() * doneShown
                                }
                                .then(if (reorder) Modifier.clearAndSetSemantics {} else Modifier),
                        )
                    }

                    SnackbarHost(
                        snackbar,
                        modifier = Modifier.align(Alignment.TopCenter).padding(top = top + Grid.ROW),
                    ) { data ->
                        val deletedId = (data.visuals as? UndoVisuals)?.deletedId
                        if (deletedId != null && deletedId != model.recentlyDeleted?.id) return@SnackbarHost
                        val shape = RoundedCornerShape(Radii.L)
                        val actionLabel = data.visuals.actionLabel
                        Snackbar(
                            modifier = Modifier.padding(horizontal = Grid.SIDE).lift(shape, Lift.HERO),
                            shape = shape,
                            containerColor = pal.surface2,
                            contentColor = pal.text,
                            action = if (actionLabel == null) null else {
                                {
                                    TextButton(onClick = { data.performAction() }, modifier = Modifier.testTag("undo")) {
                                        Text(actionLabel, style = Type.segment, color = pal.accent)
                                    }
                                }
                            },
                        ) { Text(data.visuals.message, style = Type.label, modifier = Modifier.testTag("snackbar_text")) }
                    }

                    if (model.saveError || model.deleting) {
                        Row(
                            Modifier
                                .align(Alignment.TopCenter)
                                .fillMaxWidth()
                                .padding(top = top + Grid.GAP, start = Grid.SIDE, end = Grid.SIDE)
                                .background(pal.surface2, RoundedCornerShape(Radii.L))
                                .padding(start = 12.dp),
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

            if (confirmSync) {
                val canSaveAll = !model.loading && !model.loadError && !model.deleting && model.profiles.isNotEmpty()
                ProtoDialog(
                    onDismiss = { confirmSync = false },
                    title = stringResource(R.string.library_save_all_title),
                    icon = MaterialIcons.Outlined.Save,
                    modifier = Modifier.testTag("sync_all_dialog"),
                ) {
                    Text(stringResource(R.string.library_save_all_text), style = Type.notice, color = pal.textDim)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppButton(
                            text = stringResource(R.string.action_cancel),
                            onClick = { confirmSync = false },
                            modifier = Modifier.weight(1f).testTag("sync_all_cancel"),
                        )
                        AppButton(
                            text = stringResource(R.string.library_save_all),
                            enabled = canSaveAll,
                            primary = true,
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
                            modifier = Modifier.weight(1f).testTag("sync_all_confirm"),
                        )
                    }
                }
            }

            if (incoming != null) {
                IncomingDialog(model, incoming) { import ->
                    onIncomingDone()
                    if (import) {
                        if (!featureGateNow.value.canSaveNewCustomProfile(model.customProfileCount())) {
                            sheet = Sheet.ProUpgrade
                        } else sender.leaveAb {
                            ImportFile.create(model, incoming, headphone = connectedHeadphone?.let(ProfileHeadphone::fromEntry), dacSettings = device.currentPlaybackSettings())
                        }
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
                    onUseFlat = {
                        prefs.edit().putBoolean("onboarded_v1", true).apply()
                        showOnboarding = false
                        model.pageRequest = Page.TUNE
                    },
                )
            }

            if (saveDraftPrompt != null) {
                val promptProfile = saveDraftPrompt
                val activeTargetId = if (simulatedModel == null && model.draftFitted) {
                    promptProfile?.targetId ?: selectedTargetId
                } else null
                val activeMoodLabel = (promptProfile?.toneTilt?.toToneTiltState() ?: ToneTiltState.NEUTRAL).activeMood?.let { resources.getString(it.labelRes) }
                val rawSuggestion = pendingTargetName?.takeIf { it.isNotBlank() && activeMoodLabel == null }
                    ?: suggestedProfileName(connectedHeadphone, simulatedModel, activeTargetId, model.importTarget.caps.name, moodLabel = activeMoodLabel)
                val suggestion = if (model.profiles.any { it.name.equals(rawSuggestion, ignoreCase = true) }) {
                    model.suggestedCopyName(rawSuggestion)
                } else {
                    rawSuggestion
                }
                val subtitle = suggestedProfileSubtitle(connectedHeadphone, simulatedModel, activeTargetId)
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
                            targetId = activeTargetId,
                            simulatedModel = simulatedModel?.let(ProfileHeadphone::fromEntry),
                            fallbackProfile = promptProfile,
                        )
                        if (saved != null) {
                            pendingTargetName = null
                            pendingTargetCustomName = false
                            toast(UiText.res(R.string.tune_saved_to_library, saved.name))
                        } else {
                            toast(UiText.res(R.string.tune_save_failed))
                        }
                    },
                )
            }

            saveChangesPrompt?.let { edited ->
                val live = model.byId(edited.id) ?: edited
                val activeMoodLabel = (live.toneTilt?.toToneTiltState() ?: ToneTiltState.NEUTRAL).activeMood?.let { resources.getString(it.labelRes) }
                val knownMoodLabels = ToneMood.entries
                    .filter { it != ToneMood.NEUTRAL }
                    .map { resources.getString(it.labelRes) } + listOf("Warm", "Vocal", "Bright")
                val suggestedNew = if (activeMoodLabel != null) {
                    val baseName = AutoEqCatalog.stripMoodSuffix(live.name, knownMoodLabels)
                    val candidate = AutoEqCatalog.appendMoodSuffix(baseName, activeMoodLabel, AppModel.NAME_MAX)
                    if (model.profiles.any { it.name.equals(candidate, ignoreCase = true) }) {
                        model.suggestedCopyName(candidate)
                    } else {
                        candidate
                    }
                } else {
                    model.suggestedCopyName(live.name)
                }
                SaveChangesDialog(
                    profileName = live.name,
                    suggestedNewName = suggestedNew,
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
                        if (saved != null) {
                            toast(UiText.res(R.string.tune_saved_to_library, saved.name))
                        } else {
                            toast(UiText.res(R.string.tune_save_failed))
                        }
                    },
                )
            }

            val close = { pickedFile = null; sheet = null }
            val openUpgrade: () -> Unit = { sheet = Sheet.ProUpgrade }
            val auditionActive: () -> Unit = { model.effectiveProfile?.let { sender.auditionInRam(it, delayMs = 20L) } }
            when (val s = sheet) {
                is Sheet.Edit -> EditSheet(model, s.id, close, onSaveExport, featureGate = featureGate, onUpgradePro = openUpgrade, onEqChanged = auditionActive)
                Sheet.New -> NewProfileSheet(
                    model, device, editor, close,
                    connectedHeadphone = connectedHeadphone?.let(ProfileHeadphone::fromEntry),
                    currentDacSettings = device.currentPlaybackSettings(),
                    onRestoreBackup = { close(); onRestoreBackup() },
                    onAutoEq = { sheet = Sheet.AutoEq(forTune = false) },
                    onFrImport = { sheet = Sheet.FrImport },
                    pickedFile = pickedFile,
                    onFileRead = { pickedFile = null },
                    onPickFile = { picker.launch(arrayOf("text/plain", "application/octet-stream", "*/*")) },
                    featureGate = featureGate,
                    onUpgradePro = openUpgrade,
                )
                Sheet.FrImport -> io.github.tom3k5.headphonesshapepeq.ui.sheets.FrImportSheet(
                    model = model,
                    connectedHeadphone = connectedHeadphone?.let(ProfileHeadphone::fromEntry),
                    currentDacSettings = device.currentPlaybackSettings(),
                    onDone = close,
                    featureGate = featureGate,
                    onUpgradePro = openUpgrade,
                )
                is Sheet.AutoEq -> {
                    val activeProf = model.effectiveProfile
                    val hasActiveTarget = simulatedModel != null || (activeProf != null && (if (model.isDraft(activeProf)) model.draftFitted && activeProf.targetId != null else activeProf.targetId != null))
                    val hasCustomEq = activeProf != null && !model.isEffectivelyFlatEq(activeProf)
                    io.github.tom3k5.headphonesshapepeq.ui.sheets.AutoEqSheet(
                    model,
                    initialEntry = connectedHeadphone,
                    initialTargetId = selectedTargetId,
                    initialSimulatedModel = simulatedModel,
                    initialHasTarget = hasActiveTarget,
                    initialHasCustomEq = hasCustomEq,
                    forTune = s.forTune,
                    currentDacSettings = device.currentPlaybackSettings(),
                    onTargetSelected = { targetId ->
                        AutoEqRepository.setSelectedTargetId(appContext, dacKey, targetId)
                        selectedTargetId = targetId
                        model.updateCurrentTargetState(
                            headphone = connectedHeadphone?.let(ProfileHeadphone::fromEntry),
                            targetId = activeDraftOrSavedTargetId(if (simulatedModel != null) null else targetId),
                            simulatedModel = simulatedModel?.let(ProfileHeadphone::fromEntry),
                            simulationTargetDelta = selectedSimulationDelta(),
                        )
                    },
                    onSimulatedModelSelected = { entry ->
                        AutoEqRepository.setSimulatedModel(appContext, dacKey, entry)
                        simulatedModel = entry
                        model.updateCurrentTargetState(
                            headphone = connectedHeadphone?.let(ProfileHeadphone::fromEntry),
                            targetId = activeDraftOrSavedTargetId(if (entry != null) null else selectedTargetId),
                            simulatedModel = entry?.let(ProfileHeadphone::fromEntry),
                            simulationTargetDelta = selectedSimulationDelta(),
                        )
                    },
                    onClearTarget = if (s.forTune) {
                        {
                            resetTuneSessionUi()
                            model.clearTargetToFlat(
                                headphone = connectedHeadphone?.let(ProfileHeadphone::fromEntry),
                            )
                            model.effectiveProfile?.let { sender.auditionInRam(it, delayMs = 20L) }
                            toast(UiText.res(R.string.autoeq_target_cleared))
                        }
                    } else null,
                    onImportedProfileHeadphone = { entry ->
                        AutoEqRepository.setConnectedHeadphone(appContext, dacKey, entry)
                        connectedHeadphone = entry
                        pendingTargetName = null
                        pendingTargetCustomName = false
                        model.updateCurrentTargetState(
                            headphone = ProfileHeadphone.fromEntry(entry),
                            targetId = activeDraftOrSavedTargetId(if (simulatedModel != null) null else selectedTargetId),
                            simulatedModel = simulatedModel?.let(ProfileHeadphone::fromEntry),
                            simulationTargetDelta = selectedSimulationDelta(),
                        )
                    },
                    onApplyToTune = if (s.forTune) { fittedBands, fittedPreamp, chosenName, userEditedName, nextSimulated, nextTargetId, sourceOverride ->
                        val effectiveSource = sourceOverride?.let(OpraRepository::canonicalEntry) ?: connectedHeadphone
                        if (sourceOverride != null) {
                            AutoEqRepository.setConnectedHeadphone(appContext, dacKey, effectiveSource)
                            connectedHeadphone = effectiveSource
                        }
                        AutoEqRepository.setSimulatedModel(appContext, dacKey, nextSimulated)
                        simulatedModel = nextSimulated
                        AutoEqRepository.setSelectedTargetId(appContext, dacKey, nextTargetId)
                        selectedTargetId = nextTargetId
                        AutoEqRepository.setMorphPct(appContext, dacKey, 100)
                        morphPct = 100
                        toneTilt = ToneTiltState.NEUTRAL
                        pendingTargetName = chosenName.ifBlank { null }
                        pendingTargetCustomName = userEditedName && chosenName.isNotBlank()
                        val simDelta = if (effectiveSource != null && nextSimulated != null) {
                            SimulationTargetStore.load(appContext, OpraRepository.presetId(effectiveSource), OpraRepository.presetId(nextSimulated))
                        } else null
                        model.applyFittedEq(
                            fittedBands, fittedPreamp, targetName = chosenName,
                            headphone = effectiveSource?.let(ProfileHeadphone::fromEntry),
                            targetId = if (nextSimulated != null) null else nextTargetId,
                            simulatedModel = nextSimulated?.let(ProfileHeadphone::fromEntry),
                            simulationTargetDelta = simDelta,
                        )
                        model.effectiveProfile?.let { sender.auditionInRam(it, delayMs = 20L) }
                    } else null,
                    onDone = close,
                    featureGate = featureGate,
                    onUpgradePro = if (billing.isBillingAvailable) openUpgrade else null,
                )
                }
                Sheet.Headphones -> HeadphonePickerSheet(
                    model = model,
                    dacName = model.importTarget.caps.name,
                    current = connectedHeadphone,
                    onSelect = { rawEntry ->
                        val entry = rawEntry?.let(OpraRepository::canonicalEntry)
                        val prevHeadphone = connectedHeadphone
                        val key = dacKeyNow.value
                        val changed = if (entry == null) prevHeadphone != null else !OpraRepository.samePreset(entry, prevHeadphone)
                        close()
                        if (!changed) return@HeadphonePickerSheet
                        AutoEqRepository.setConnectedHeadphone(appContext, key, entry)
                        connectedHeadphone = entry
                        resetTuneSessionUi()
                        model.clearTargetToFlat(headphone = entry?.let(ProfileHeadphone::fromEntry))
                        model.effectiveProfile?.let { flat ->
                            if (!sender.isOnDac(flat)) sender.auditionInRam(flat, delayMs = 20L)
                        }
                    },
                    onDone = close,
                    featureGate = featureGate,
                    onUpgradePro = if (billing.isBillingAvailable) openUpgrade else null,
                )
                is Sheet.Value -> ValueSheet(model, s.param, close, onEqChanged = auditionActive)
                is Sheet.BandActions -> BandSheet(model, s.index, close, onEqChanged = auditionActive)
                is Sheet.SendFailure -> SendFailureSheet(s.reason, close)
                is Sheet.Report -> ReportSheet(s.dac, close, { toast(it) }) { added ->
                    DeviceTarget.forAdded(added)?.let { t ->
                        if (s.dac.key.startsWith("simulated:")) { unknownDacs?.simulate(null); device.simulateAdded(t) }
                        else { unknownDacs?.refresh(); device.refresh(read = true) }
                    }
                }
                Sheet.ProUpgrade -> ProUpgradeSheet(billing, close)
                Sheet.Backup -> BackupRestoreSheet(
                    onBackup = { if (!featureGateNow.value.canExportFiles) sheet = Sheet.ProUpgrade else onBackup() },
                    onRestore = { if (!featureGateNow.value.canImportMultiProfileBackup) sheet = Sheet.ProUpgrade else onRestoreBackup() },
                    onDone = close,
                )
                null -> Unit
            }

            if (device.resetUi != ResetUi.Idle) FactoryResetSheet(device)
            TestWatch.guide?.let { ReplugSheet(it) { t -> toast(t) } }

            BackHandler(enabled = reorder && sheet == null && !service && !licences) { haptics.segTap(); reorder = false }
            LaunchedEffect(pager) {
                snapshotFlow { logicalPage(pager.settledPage) }.collect { if (it != Page.LIBRARY) reorder = false }
            }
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
    selectedTargetId: String?,
    dacName: String,
    moodLabel: String? = null,
): String = AutoEqCatalog.profileName(
    sourceHeadphoneName = connectedHeadphone?.name,
    targetModelName = simulatedModel?.name,
    targetShortLabel = selectedTargetId?.let { AutoEqTargets.findById(it).shortLabel },
    fallbackLabel = dacName,
    maxLen = AppModel.NAME_MAX,
    moodLabel = moodLabel,
)

private fun suggestedProfileSubtitle(
    connectedHeadphone: AutoEqCatalog.Entry?,
    simulatedModel: AutoEqCatalog.Entry?,
    selectedTargetId: String?,
): String {
    val target = selectedTargetId?.let(AutoEqTargets::findById)
    return AutoEqCatalog.profileSubtitle(
        sourceEntry = connectedHeadphone,
        targetModel = simulatedModel,
        targetShortLabel = target?.shortLabel,
        isDefaultTarget = target?.isDefault ?: true,
    )
}

@Composable
private fun abRestoreWarning(sender: Sender, top: Dp): Dp {
    val why = sender.abRestoreFailure ?: return top
    Text(
        stringResource(R.string.tune_send_interrupted, why.asString()),
        color = pal.text,
        style = Type.small,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = top)
            .clickable { sender.dismissAbRestoreFailure() }
            .heightIn(min = 44.dp)
            .padding(horizontal = Grid.SIDE, vertical = 8.dp)
            .testTag("send_interrupted"),
    )
    return 0.dp
}

@Composable
private fun IncomingDialog(model: AppModel, incoming: Incoming, onAnswer: (import: Boolean) -> Unit) {
    val raw = incoming.eq
    val (eq, report) = if (raw != null) Importer.fit(raw, model.importTarget) else null to null
    val ok = eq != null && eq.bands.isNotEmpty()
    ProtoDialog(
        onDismiss = { onAnswer(false) },
        title = stringResource(if (ok) R.string.incoming_title else R.string.incoming_title_cannot),
        icon = if (ok) MaterialIcons.Outlined.GraphicEq else MaterialIcons.Rounded.Close,
        iconTint = if (ok) pal.ok else pal.accent,
        modifier = Modifier.testTag("import_dialog"),
    ) {
        Text(
            if (eq != null && ok) {
                val n = eq.bands.size
                val name = incoming.name ?: stringResource(R.string.incoming_default_name)
                if (report == null) pluralStringResource(R.plurals.incoming_summary, n, name, n)
                else pluralStringResource(R.plurals.incoming_summary_report, n, name, n, report.asString())
            } else (incoming.error ?: report ?: ImportFile.NO_FILTERS).asString(),
            style = Type.notice,
            color = pal.textDim,
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (ok) {
                AppButton(
                    text = stringResource(R.string.action_cancel),
                    onClick = { onAnswer(false) },
                    modifier = Modifier.weight(1f).testTag("import_cancel"),
                )
            }
            AppButton(
                text = stringResource(if (ok) R.string.incoming_import else R.string.action_ok),
                onClick = { onAnswer(ok) },
                primary = true,
                modifier = Modifier.weight(1f).testTag("import_confirm"),
            )
        }
    }
}

/** Bottom navigation bar (`50 dp` tall, `8 dp` above nav bar, solid orange active pill — unique top-level nav accent). */
@Composable
private fun PageBar(pager: PagerState, pages: List<Int>, onPage: (Int) -> Unit, modifier: Modifier = Modifier) {
    val c = pal
    val haptics = LocalHaptics.current
    val n = pages.size
    val name = stringResource(
        when (pages.getOrNull(pager.settledPage)) {
            Page.DAC -> R.string.page_description_dac
            Page.TUNE -> R.string.page_description_tune
            else -> R.string.page_description_library
        },
    )
    val track = RoundedCornerShape(Radii.L)
    val knob = RoundedCornerShape(Radii.M)
    Box(
        modifier
            .fillMaxWidth()
            .padding(horizontal = Grid.SIDE)
            .height(Grid.BAR_H)
            .clip(track)
            .background(c.surface2)
            .border(1.dp, c.grid, track)
            .sink(track, strength = 0.55f)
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
                val tint by animateColorAsState(if (pager.currentPage == i) c.onAccent else c.textDim, tween(150), label = "page-bar-tint")
                PageHalf(
                    label = label,
                    icon = icon,
                    color = tint,
                    modifier = Modifier
                        .weight(1f)
                        .pressStart { if (pager.targetPage != i) haptics.segStart() }
                        .clickable(none, null) { onPage(page) }
                        .testTag(tag),
                )
            }
        }
    }
}

@Composable
private fun PageHalf(label: String, icon: ImageVector, color: Color, modifier: Modifier) {
    Row(modifier.fillMaxHeight().padding(horizontal = 8.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(19.dp))
        Spacer(Modifier.width(5.dp))
        BasicText(
            text = label,
            style = Type.button.copy(color = color),
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = 11.sp, maxFontSize = 14.sp),
        )
    }
}
