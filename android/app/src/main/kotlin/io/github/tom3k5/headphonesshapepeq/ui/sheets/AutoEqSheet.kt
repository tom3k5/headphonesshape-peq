package io.github.tom3k5.headphonesshapepeq.ui.sheets

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animate
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import io.github.tom3k5.headphonesshapepeq.ui.layout.AdaptiveSheetHost
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalUriHandler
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import io.github.tom3k5.headphonesshapepeq.BuildConfig
import io.github.tom3k5.headphonesshapepeq.R
import io.github.tom3k5.headphonesshapepeq.billing.Entitlement
import io.github.tom3k5.headphonesshapepeq.billing.FeatureGate
import io.github.tom3k5.headphonesshapepeq.core.AutoEqCatalog
import io.github.tom3k5.headphonesshapepeq.core.AutoEqTargets
import io.github.tom3k5.headphonesshapepeq.core.ImportedEq
import io.github.tom3k5.headphonesshapepeq.core.OpraCatalog
import io.github.tom3k5.headphonesshapepeq.core.OpraTargetCurves
import io.github.tom3k5.headphonesshapepeq.core.ProfileHeadphone
import io.github.tom3k5.headphonesshapepeq.core.SimulationTargetDelta
import io.github.tom3k5.headphonesshapepeq.model.AppModel
import io.github.tom3k5.headphonesshapepeq.model.AutoEqRepository
import io.github.tom3k5.headphonesshapepeq.model.Importer
import io.github.tom3k5.headphonesshapepeq.model.ImportFile
import io.github.tom3k5.headphonesshapepeq.model.Notice
import io.github.tom3k5.headphonesshapepeq.model.OpraRepository
import io.github.tom3k5.headphonesshapepeq.model.SimulationTargetStore
import io.github.tom3k5.headphonesshapepeq.ui.AppButton
import io.github.tom3k5.headphonesshapepeq.ui.Grid
import io.github.tom3k5.headphonesshapepeq.ui.Lift
import io.github.tom3k5.headphonesshapepeq.ui.Radii
import io.github.tom3k5.headphonesshapepeq.ui.ResponseThumb
import io.github.tom3k5.headphonesshapepeq.ui.Type
import io.github.tom3k5.headphonesshapepeq.ui.UiText
import io.github.tom3k5.headphonesshapepeq.ui.asString
import io.github.tom3k5.headphonesshapepeq.ui.kit.LocalHaptics
import io.github.tom3k5.headphonesshapepeq.ui.kit.MaterialIcons
import io.github.tom3k5.headphonesshapepeq.ui.kit.SwipeFeel
import io.github.tom3k5.headphonesshapepeq.ui.kit.layoutSign
import io.github.tom3k5.headphonesshapepeq.ui.library.fullSwipeArmed
import io.github.tom3k5.headphonesshapepeq.ui.lift
import io.github.tom3k5.headphonesshapepeq.ui.oneDecimalDb
import io.github.tom3k5.headphonesshapepeq.ui.pal
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

private const val FILTER_MY = "__my__"

/** Your-headphones keeps MY when that list has entries. Simulate-model opens on ALL. */
internal fun defaultHeadphoneSourceFilter(preferMy: Boolean, myItemsNotEmpty: Boolean): String? =
    if (preferMy && myItemsNotEmpty) FILTER_MY else null

/** Other-rig targets are on screen when the user opened them, or when the kept target is already from another rig. */
internal fun otherRigTargetsVisible(showOtherRigs: Boolean, keepMismatch: Boolean): Boolean =
    showOtherRigs || keepMismatch

private val SOURCES = listOf(
    FILTER_MY to "MY",
    null to "ALL",
    "oratory1990" to "oratory1990",
    "AutoEQ" to "AutoEQ",
    "Rtings/AutoEQ" to "Rtings/AutoEQ",
)

private fun fitOpraEq(
    eq: ImportedEq,
    target: io.github.tom3k5.headphonesshapepeq.core.DeviceTarget,
    catalogHeadroom: Boolean,
): Pair<ImportedEq, UiText?> {
    val applied = OpraCatalog.fitForDevice(eq, target, catalogHeadroom)
    if (applied.refused) {
        return ImportedEq(emptyList(), eq.preampDb) to UiText.plain(applied.issues.joinToString("; "))
    }
    val report = if (applied.simplifiedFrom != null && applied.simplifiedTo != null) {
        UiText.plain("${applied.simplifiedFrom} → ${applied.simplifiedTo}")
    } else null
    return applied.eq to report
}

internal data class MyHeadphoneItem(
    val entry: AutoEqCatalog.Entry,
    val note: String,
)

@Composable
private fun rememberMyHeadphoneItems(
    model: AppModel,
    indexEntries: List<AutoEqCatalog.Entry>,
    maxItems: Int? = null,
): List<MyHeadphoneItem> {
    val context = LocalContext.current
    val recentLabel = stringResource(R.string.autoeq_my_recent)
    val recentVersion = AutoEqRepository.recentVersion
    val activeProfiles = model.active.toList()
    val hidden = remember(recentVersion) { AutoEqRepository.getHiddenMyHeadphones(context) }
    val recent = remember(recentVersion, maxItems) { AutoEqRepository.getRecentHeadphones(context, limit = maxItems) }
    val resolvedProfilePairs = remember(activeProfiles, indexEntries) {
        activeProfiles.mapNotNull { p ->
            val entry = p.headphone?.toEntry()
                ?: AutoEqCatalog.matchProfileSubtitle(indexEntries, p.subtitle)
                ?: return@mapNotNull null
            p.name to entry
        }
    }
    val profilesByDir = remember(resolvedProfilePairs) {
        resolvedProfilePairs.groupBy({ it.second.relativeDir }, { it.first })
    }
    val profileFormat = stringResource(R.string.autoeq_my_profile, "__PROFILE__")
    return remember(recent, hidden, resolvedProfilePairs, profilesByDir, recentLabel, profileFormat, maxItems) {
        val seen = HashSet<String>()
        val out = ArrayList<MyHeadphoneItem>()
        fun profileNote(dir: String): String? {
            val names = profilesByDir[dir].orEmpty()
            if (names.isEmpty()) return null
            val summary = if (names.size == 1) names[0] else "${names[0]} (+${names.size - 1})"
            return profileFormat.replace("__PROFILE__", summary)
        }
        for (entry in recent) {
            if (entry.relativeDir in hidden || !seen.add(entry.relativeDir)) continue
            val note = listOfNotNull(recentLabel, profileNote(entry.relativeDir)).joinToString(" · ")
            out += MyHeadphoneItem(entry, note)
        }
        for ((_, entry) in resolvedProfilePairs) {
            if (entry.relativeDir in hidden || !seen.add(entry.relativeDir)) continue
            val note = profileNote(entry.relativeDir).orEmpty()
            out += MyHeadphoneItem(entry, note)
        }
        if (maxItems != null) out.take(maxItems.coerceAtLeast(0)) else out
    }
}

private class AutoEqIndexState {
    var entries by mutableStateOf<List<AutoEqCatalog.Entry>>(emptyList())
    var loading by mutableStateOf(true)
    var error by mutableStateOf<String?>(null)
    var refreshStatus by mutableStateOf<String?>(null)
    var refreshMessageTick by mutableIntStateOf(0)
    var refreshTick by mutableIntStateOf(0)
    var forceRefresh by mutableStateOf(false)

    fun refresh() {
        forceRefresh = true
        refreshStatus = null
        refreshTick++
    }
}

@Composable
private fun rememberAutoEqIndexState(skipLoad: Boolean = false): AutoEqIndexState {
    val context = LocalContext.current
    val resources = LocalResources.current
    val state = remember { AutoEqIndexState() }
    val skipNow = rememberUpdatedState(skipLoad)
    LaunchedEffect(state.refreshMessageTick) {
        if (state.refreshMessageTick == 0 || state.refreshStatus == null) return@LaunchedEffect
        delay(3_000L)
        state.refreshStatus = null
    }
    LaunchedEffect(state.refreshTick) {
        val force = state.forceRefresh
        if (!force && skipNow.value && state.entries.isNotEmpty()) return@LaunchedEffect
        state.loading = true
        state.error = null
        state.forceRefresh = false
        val startedAt = if (force) System.currentTimeMillis() else 0L
        val res = AutoEqRepository.loadIndex(context.applicationContext, forceRefresh = force)
        if (force) {
            val remaining = 250L - (System.currentTimeMillis() - startedAt)
            if (remaining > 0L) delay(remaining)
        }
        state.loading = false
        res.onSuccess { loaded ->
            state.entries = loaded.entries
            if (force) {
                state.refreshStatus = when (loaded.status) {
                    OpraRepository.RefreshStatus.UPDATED -> resources.getString(R.string.autoeq_refresh_updated)
                    OpraRepository.RefreshStatus.UP_TO_DATE -> resources.getString(R.string.autoeq_refresh_up_to_date)
                    OpraRepository.RefreshStatus.OFFLINE_FALLBACK -> resources.getString(R.string.autoeq_refresh_offline)
                    OpraRepository.RefreshStatus.LOADED -> resources.getString(R.string.autoeq_refresh_up_to_date)
                }
                state.refreshMessageTick++
            }
        }.onFailure {
            val msg = it.message ?: resources.getString(R.string.autoeq_error_generic)
            state.error = msg
            if (force) {
                state.refreshStatus = resources.getString(R.string.autoeq_refresh_offline)
                state.refreshMessageTick++
            }
        }
    }
    return state
}

@Composable
private fun CatalogRefreshButton(
    loading: Boolean,
    onClick: () -> Unit,
    tag: String,
) {
    val c = pal
    IconButton(
        onClick = onClick,
        enabled = !loading,
        modifier = Modifier.size(48.dp).testTag(tag),
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = c.accent,
            )
        } else {
            Icon(MaterialIcons.Rounded.Refresh, contentDescription = stringResource(R.string.autoeq_refresh), tint = c.textDim)
        }
    }
}

/**
 * Picks which headphone/IEM model is plugged into the connected DAC (saved per DAC and used as the default in [AutoEqSheet]).
 */
@Composable
fun HeadphonePickerSheet(
    model: AppModel,
    dacName: String,
    current: AutoEqCatalog.Entry?,
    onSelect: (AutoEqCatalog.Entry?) -> Unit,
    onDone: () -> Unit,
    featureGate: FeatureGate = FeatureGate(Entitlement.Pro),
    onUpgradePro: (() -> Unit)? = null,
) {
    val c = pal
    val context = LocalContext.current
    val haptics = LocalHaptics.current
    val index = rememberAutoEqIndexState()
    val myItems = rememberMyHeadphoneItems(model, index.entries, maxItems = featureGate.maxMyHeadphones)

    AdaptiveSheetHost(onDismiss = onDone) { requestClose ->
        Column(Modifier.fillMaxWidth()) {
            DoneHandle(requestClose)
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Grid.SIDE)
                    .padding(bottom = Grid.SIDE),
                verticalArrangement = Arrangement.spacedBy(Grid.GAP),
            ) {
                OpraAttributionHeader()
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        SheetTitle(stringResource(R.string.headphones_picker_title))
                        val sub = index.refreshStatus
                            ?: current?.let { "${it.name} · ${it.source}" }
                            ?: stringResource(R.string.dac_headphones_default_detail, dacName)
                        Text(
                            sub,
                            style = Type.small,
                            color = if (index.refreshStatus != null) c.accent else c.textDim,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    CatalogRefreshButton(
                        loading = index.loading,
                        onClick = { haptics.tap(); index.refresh() },
                        tag = "headphones_refresh",
                    )
                }

                HeadphoneBrowser(
                    entries = index.entries,
                    loading = index.loading,
                    error = index.error,
                    myItems = myItems,
                    onRetry = { index.refresh() },
                    onPick = { entry -> onSelect(entry) },
                    onRemoveMy = { entry -> AutoEqRepository.removeMyHeadphone(context, entry.relativeDir) },
                    myLimited = featureGate.maxMyHeadphones != null,
                    onUpgradePro = onUpgradePro,
                )

                if (current != null) {
                    AppButton(
                        stringResource(R.string.headphones_picker_clear, dacName),
                        { onSelect(null) },
                        Modifier.fillMaxWidth().testTag("headphones_clear"),
                    )
                }
            }
        }
    }
}

/**
 * Downloads an AutoEQ profile for the headphones connected to the DAC (defaulting to [initialEntry] when selected on the DAC tab),
 * letting the user switch the AutoEQ target curve and fit directly to the DAC's hardware limits before adding to Library.
 */
@Composable
fun AutoEqSheet(
    model: AppModel,
    initialEntry: AutoEqCatalog.Entry? = null,
    initialTargetId: String = AutoEqTargets.DEFAULT.id,
    initialSimulatedModel: AutoEqCatalog.Entry? = null,
    forTune: Boolean = false,
    currentDacSettings: Map<String, Int> = emptyMap(),
    onTargetSelected: (String) -> Unit = {},
    onSimulatedModelSelected: (AutoEqCatalog.Entry?) -> Unit = {},
    onImportedProfileHeadphone: (AutoEqCatalog.Entry) -> Unit = {},
    onApplyToTune: ((bands: List<io.github.tom3k5.headphonesshapepeq.core.Band>, preampDb: Double?, profileName: String, userEditedName: Boolean) -> Unit)? = null,
    onDone: () -> Unit,
    featureGate: FeatureGate = FeatureGate(Entitlement.Pro),
    onUpgradePro: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val c = pal
    val haptics = LocalHaptics.current
    val keyboard = LocalSoftwareKeyboardController.current

    var selected by remember { mutableStateOf<AutoEqCatalog.Entry?>(null) }
    var tuneTab by remember(forTune) { mutableIntStateOf(0) } // 0 = Simulate / Browse models, 1 = Target curves
    val index = rememberAutoEqIndexState(skipLoad = selected != null)
    var selectedTarget by remember(initialTargetId) {
        mutableStateOf(AutoEqTargets.findById(initialTargetId))
    }
    var rawText by remember(selected) { mutableStateOf<String?>(null) }
    var baselineEq by remember(selected) { mutableStateOf<ImportedEq?>(null) }

    var profileLoading by remember { mutableStateOf(false) }
    var profileError by remember { mutableStateOf<String?>(null) }
    var fitted by remember { mutableStateOf<Pair<ImportedEq, UiText?>?>(null) }
    var fitRmsDb by remember { mutableStateOf<Double?>(null) }
    var fitRmsHiDb by remember { mutableStateOf<Double?>(null) }
    var autoSuggestedName by remember { mutableStateOf("") }
    var profileName by remember { mutableStateOf("") }
    var nameEditedByUser by remember { mutableStateOf(false) }
    var profileFetchTick by remember { mutableIntStateOf(0) }

    // Step 1: fetch & parse the baseline ParametricEQ.txt when the headphone selection changes.
    // When simulating another model on Tune with `initialEntry != null`, we compute delta (TargetModel - MyHeadphone) directly.
    val simulatingOther = forTune && tuneTab == 0 && selected != null && initialEntry != null && selected?.relativeDir != initialEntry.relativeDir && selectedTarget.isDefault
    val pairIds = remember(initialEntry, selected, simulatingOther) {
        val dst = selected
        if (simulatingOther && dst != null) {
            OpraRepository.presetId(initialEntry) to OpraRepository.presetId(dst)
        } else null
    }
    var targetAdjustment by remember(pairIds) {
        mutableStateOf(pairIds?.let { SimulationTargetStore.load(context, it.first, it.second) })
    }
    LaunchedEffect(selected, profileFetchTick, simulatingOther, model.importTarget, targetAdjustment) {
        val entry = selected ?: return@LaunchedEffect
        profileLoading = true
        profileError = null
        rawText = null
        baselineEq = null
        fitted = null
        fitRmsDb = null
        fitRmsHiDb = null
        val sourceModel = initialEntry?.takeIf { simulatingOther }
        val suggested = AutoEqCatalog.profileName(
            sourceHeadphoneName = sourceModel?.name ?: entry.name,
            targetModelName = if (sourceModel != null) entry.name else null,
            targetShortLabel = selectedTarget.shortLabel,
            maxLen = AppModel.NAME_MAX,
        )
        autoSuggestedName = suggested
        profileName = suggested
        nameEditedByUser = false
        if (sourceModel != null) {
            val res = AutoEqRepository.simulateHeadphoneModel(
                context = context.applicationContext,
                myHeadphone = sourceModel,
                targetModel = entry,
                targetDevice = model.importTarget,
                scale = 1.0,
            )
            res.onSuccess { sim ->
                val fittedNow = withContext(Dispatchers.Default) { fitOpraEq(sim.eq, model.importTarget, catalogHeadroom = false) }
                if (fittedNow.first.bands.isEmpty()) {
                    profileLoading = false
                    profileError = fittedNow.second?.resolve(context)
                        ?: resources.getString(R.string.autoeq_profile_failed, "DeviceFit")
                } else {
                    val realized = withContext(Dispatchers.Default) {
                        AutoEqTargets.withRealizedFit(sim, fittedNow.first, model.importTarget)
                    }
                    fitRmsDb = realized.rmsErrorDb
                    fitRmsHiDb = realized.rmsAbove10kDb
                    fitted = realized.eq to fittedNow.second
                    profileLoading = false
                }
            }.onFailure {
                profileLoading = false
                profileError = it.message ?: resources.getString(R.string.autoeq_error_generic)
            }
            return@LaunchedEffect
        }
        val res = AutoEqRepository.fetchProfile(context.applicationContext, entry)
        res.onSuccess { txt ->
            val parsed = withContext(Dispatchers.Default) { Importer.parse(txt) }
            if (parsed == null || parsed.bands.isEmpty()) {
                profileLoading = false
                profileError = resources.getString(R.string.import_error_no_filters)
            } else {
                rawText = txt
                baselineEq = parsed
            }
        }.onFailure {
            profileLoading = false
            profileError = it.message ?: resources.getString(R.string.autoeq_error_generic)
        }
    }

    // Step 2: whenever baselineEq, selectedTarget, or DAC target changes, fit to the chosen Sound Target curve.
    LaunchedEffect(selected, baselineEq, selectedTarget, model.importTarget, simulatingOther) {
        if (simulatingOther) return@LaunchedEffect
        val entry = selected ?: return@LaunchedEffect
        val nextSuggested = AutoEqCatalog.profileName(
            sourceHeadphoneName = entry.name,
            targetModelName = null,
            targetShortLabel = selectedTarget.shortLabel,
            maxLen = AppModel.NAME_MAX,
        )
        autoSuggestedName = nextSuggested
        if (!nameEditedByUser) profileName = nextSuggested
        val base = baselineEq ?: return@LaunchedEffect
        val target = model.importTarget
        profileLoading = true
        profileError = null
        fitRmsDb = null
        fitRmsHiDb = null
        if (selectedTarget.isDefault) {
            val fittedNow = withContext(Dispatchers.Default) { fitOpraEq(base, target, catalogHeadroom = true) }
            if (fittedNow.first.bands.isEmpty()) {
                profileError = fittedNow.second?.resolve(context)
                    ?: resources.getString(R.string.import_error_no_filters)
            } else {
                fitted = fittedNow
            }
            profileLoading = false
        } else {
            val res = AutoEqRepository.retargetProfile(
                context = context.applicationContext,
                entry = entry,
                baselineEq = base,
                target = selectedTarget,
                targetDevice = target,
            )
            res.onSuccess { retargeted ->
                val fittedNow = withContext(Dispatchers.Default) { fitOpraEq(retargeted.eq, target, catalogHeadroom = true) }
                if (fittedNow.first.bands.isEmpty()) {
                    profileError = fittedNow.second?.resolve(context)
                        ?: resources.getString(R.string.import_error_no_filters)
                } else {
                    val realized = withContext(Dispatchers.Default) {
                        AutoEqTargets.withRealizedFit(retargeted, fittedNow.first, target)
                    }
                    fitRmsDb = realized.rmsErrorDb
                    fitRmsHiDb = realized.rmsAbove10kDb
                    fitted = realized.eq to fittedNow.second
                }
                profileLoading = false
            }.onFailure {
                profileLoading = false
                profileError = it.message ?: resources.getString(R.string.autoeq_error_generic)
            }
        }
    }

    AdaptiveSheetHost(onDismiss = onDone) { requestClose ->
        Column(Modifier.fillMaxWidth()) {
        DoneHandle(requestClose)
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = Grid.SIDE)
                .padding(bottom = Grid.SIDE),
            verticalArrangement = Arrangement.spacedBy(Grid.GAP),
        ) {
            OpraAttributionHeader()
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    SheetTitle(stringResource(if (forTune) R.string.autoeq_title else R.string.library_autoeq))
                    val targetCaps = model.importTarget.caps
                    val countNote = if (index.entries.isNotEmpty() && selected == null) " · ${index.entries.size}" else ""
                    val sub = index.refreshStatus
                        ?: (pluralStringResource(R.plurals.autoeq_target_line, targetCaps.bands, targetCaps.name, targetCaps.bands) + countNote)
                    Text(
                        sub,
                        style = Type.small,
                        color = if (index.refreshStatus != null) c.accent else c.textDim,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (selected == null) {
                    CatalogRefreshButton(
                        loading = index.loading,
                        onClick = { haptics.tap(); index.refresh() },
                        tag = "autoeq_refresh",
                    )
                }
            }

            val currentEntry = selected
            if (currentEntry == null) {
                if (forTune) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(Radii.L))
                            .background(c.track)
                            .padding(Grid.INSET),
                        horizontalArrangement = Arrangement.spacedBy(Grid.INSET),
                    ) {
                        val tabs = listOf(stringResource(R.string.autoeq_tab_models), stringResource(R.string.autoeq_tab_targets))
                        tabs.forEachIndexed { idx, label ->
                            val active = tuneTab == idx
                            Box(
                                Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(Radii.M))
                                    .background(if (active) c.accent else c.surface2)
                                    .clickable(role = Role.Button) { haptics.segTap(); tuneTab = idx },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(label, style = Type.segment, color = if (active) c.onAccent else c.text, maxLines = 1)
                            }
                        }
                    }
                }
                if (forTune && tuneTab == 1) {
                    val targetChoices = remember(initialEntry, index.entries) {
                        AutoEqRepository.siblingTargets(initialEntry)
                    }
                    LazyColumn(
                        Modifier.fillMaxWidth().heightIn(min = 180.dp, max = 380.dp).testTag("autoeq_target_list"),
                        contentPadding = PaddingValues(vertical = 2.dp),
                        verticalArrangement = Arrangement.spacedBy(Grid.GAP),
                    ) {
                        items(targetChoices, key = { it.id }) { spec ->
                            val active = initialSimulatedModel == null && initialTargetId == spec.id
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 60.dp)
                                    .clip(RoundedCornerShape(Radii.L))
                                    .background(if (active) c.surface2 else MaterialTheme.colorScheme.surfaceContainerHigh)
                                    .clickable(role = Role.Button) {
                                        haptics.tap()
                                        if (initialEntry != null && onApplyToTune != null) {
                                            selectedTarget = spec
                                            selected = initialEntry
                                        } else {
                                            onSimulatedModelSelected(null)
                                            onTargetSelected(spec.id)
                                            onDone()
                                        }
                                    }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(spec.shortLabel, style = Type.rowName, color = if (active) c.accent else MaterialTheme.colorScheme.onSurface, maxLines = 1)
                                    Text(spec.label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                } else {
                    if (initialEntry != null && !forTune) {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(Radii.L))
                                .background(c.surface2)
                                .clickable(role = Role.Button) {
                                    haptics.tap()
                                    keyboard?.hide()
                                    selectedTarget = AutoEqRepository.siblingTargets(initialEntry)
                                        .firstOrNull { it.id == selectedTarget.id } ?: AutoEqTargets.DEFAULT
                                    selected = initialEntry
                                }
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                                .testTag("autoeq_dac_shortcut"),
                        ) {
                            Text(initialEntry.name, style = Type.rowName, color = c.accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                stringResource(R.string.autoeq_connected_on_dac, initialEntry.subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = c.textDim,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    } else if (forTune && initialEntry == null) {
                        Text(stringResource(R.string.autoeq_simulate_need_source), style = Type.small, color = c.textDim)
                    }
                    val myItems = rememberMyHeadphoneItems(model, index.entries, maxItems = featureGate.maxMyHeadphones)
                    HeadphoneBrowser(
                        entries = index.entries,
                        preferredSource = initialEntry.takeIf { forTune && tuneTab == 0 },
                        loading = index.loading,
                        error = index.error,
                        myItems = myItems,
                        onRetry = { index.refresh() },
                        onPick = { entry ->
                            selectedTarget = if (forTune && tuneTab == 0) {
                                AutoEqTargets.DEFAULT
                            } else {
                                AutoEqRepository.siblingTargets(entry)
                                    .firstOrNull { it.id == selectedTarget.id } ?: AutoEqTargets.DEFAULT
                            }
                            selected = entry
                        },
                        onRemoveMy = { entry -> AutoEqRepository.removeMyHeadphone(context, entry.relativeDir) },
                        myLimited = featureGate.maxMyHeadphones != null,
                        onUpgradePro = onUpgradePro,
                        preferMyFilter = !forTune,
                    )
                }
            } else {
                val compatible = remember(currentEntry, index.entries) {
                    AutoEqRepository.siblingTargets(currentEntry)
                }
                Column(
                    Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(Grid.GAP),
                ) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(Radii.L))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(currentEntry.name, style = Type.rowName, color = MaterialTheme.colorScheme.onSurface)
                        Text(currentEntry.source, style = Type.rowName, color = c.accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(currentEntry.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        OpraPairWarnings(initialEntry?.takeIf { simulatingOther }, currentEntry, targetAdjustment != null)
                        val currentPairIds = pairIds
                        if (currentPairIds != null) {
                            OpraSimulationTargets(
                                adjustment = targetAdjustment,
                                onApply = { delta ->
                                    SimulationTargetStore.save(context, currentPairIds.first, currentPairIds.second, delta)
                                    targetAdjustment = delta
                                },
                                onClear = {
                                    SimulationTargetStore.remove(context, currentPairIds.first, currentPairIds.second)
                                    targetAdjustment = null
                                },
                            )
                        }

                        val pairSource = initialEntry?.takeIf { simulatingOther }
                        if (pairSource != null) {
                            Text(
                                "${pairSource.name} → ${currentEntry.name}",
                                style = Type.small,
                                color = c.accent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        } else {
                            Text(stringResource(R.string.autoeq_curve_target_label), style = Type.small, color = c.textDim)
                            Row(
                                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(Grid.GAP),
                            ) {
                                compatible.forEach { t ->
                                    val active = selectedTarget.id == t.id
                                    val shape = RoundedCornerShape(Radii.M)
                                    Box(
                                        Modifier
                                            .height(48.dp)
                                            .lift(shape, Lift.RAISED)
                                            .clip(shape)
                                            .background(if (active) c.accent else c.surface2)
                                            .clickable(role = Role.Button) {
                                                haptics.segTap()
                                                selectedTarget = t
                                            }
                                            .padding(horizontal = 14.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            t.shortLabel,
                                            style = Type.segment,
                                            color = if (active) c.onAccent else c.text,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                            Text(selectedTarget.label, style = Type.small, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }

                        when {
                            profileLoading -> {
                                Row(
                                    Modifier.fillMaxWidth().padding(vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.5.dp, color = c.accent)
                                    Text(
                                        if (simulatingOther) stringResource(R.string.autoeq_simulate_fitting, currentEntry.name, initialEntry.name)
                                        else if (selectedTarget.isDefault) stringResource(R.string.autoeq_loading_profile)
                                        else stringResource(R.string.autoeq_retargeting, selectedTarget.shortLabel),
                                        style = Type.label,
                                        color = c.textDim,
                                    )
                                }
                            }
                            profileError != null -> {
                                Text(stringResource(R.string.autoeq_profile_failed, profileError!!), style = Type.label, color = c.textDim)
                            }
                            fitted != null -> {
                                val (eq, report) = fitted!!
                                ResponseThumb(eq.bands, model.protocol.shelfForm, c.accent, Modifier.fillMaxWidth().height(56.dp))
                                val preampPart = eq.preampDb?.let { " · ${stringResource(R.string.param_preamp)} ${oneDecimalDb(it)} dB" }.orEmpty()
                                val rmsPart = fitRmsDb?.let { " · ${stringResource(R.string.autoeq_fit_rms, it)}" }.orEmpty()
                                val rmsHiPart = fitRmsHiDb?.takeIf { it >= 0.05 }?.let { " · ${stringResource(R.string.autoeq_fit_rms_hi, it)}" }.orEmpty()
                                val targetBands = model.importTarget.caps.bands
                                val simplifyPart = if (eq.bands.size > targetBands) " · ${pluralStringResource(R.plurals.autoeq_simplified_on_send, targetBands, eq.bands.size, targetBands)}" else ""
                                Text(
                                    pluralStringResource(R.plurals.autoeq_fit_filters, eq.bands.size, eq.bands.size) + preampPart + rmsPart + rmsHiPart + simplifyPart,
                                    style = Type.label,
                                    color = c.text,
                                )
                                report?.let {
                                    Text(it.asString(), style = Type.small, color = c.textDim)
                                }
                            }
                        }
                    }

                    val ready = fitted?.takeIf { it.first.bands.isNotEmpty() && !profileLoading }
                    if (ready != null) {
                        OutlinedTextField(
                            value = profileName,
                            onValueChange = {
                                val next = it.take(AppModel.NAME_MAX)
                                profileName = next
                                nameEditedByUser = next.trim() != autoSuggestedName.trim()
                            },
                            label = { Text(stringResource(R.string.edit_name)) },
                            singleLine = true,
                            shape = FIELD,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { keyboard?.hide() }),
                            modifier = Modifier.fillMaxWidth().testTag("autoeq_name"),
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(Grid.GAP)) {
                        AppButton(
                            stringResource(R.string.autoeq_all_models),
                            { selected = null },
                            Modifier.weight(1f).testTag("autoeq_back"),
                        )
                        if (profileError != null) {
                            AppButton(
                                stringResource(R.string.action_retry),
                                { profileFetchTick++ },
                                Modifier.weight(1f).testTag("autoeq_profile_retry"),
                                primary = true,
                            )
                        } else {
                            AppButton(
                                if (forTune && onApplyToTune != null) stringResource(R.string.autoeq_simulate_apply) else stringResource(R.string.autoeq_import),
                                {
                                    val (eq, report) = ready ?: return@AppButton
                                    if (forTune && onApplyToTune != null) {
                                        val sameAsConnected = initialEntry != null && currentEntry.relativeDir == initialEntry.relativeDir
                                        if ((simulatingOther || (tuneTab == 0 && selectedTarget.isDefault)) && !sameAsConnected) {
                                            onSimulatedModelSelected(currentEntry)
                                            onTargetSelected(AutoEqTargets.DEFAULT.id)
                                        } else {
                                            onSimulatedModelSelected(null)
                                            onTargetSelected(selectedTarget.id)
                                        }
                                        val chosen = profileName.trim().ifEmpty { autoSuggestedName }
                                        onApplyToTune(eq.bands, eq.preampDb, chosen, nameEditedByUser)
                                        model.notice = Notice(UiText.res(R.string.autoeq_target_applied, chosen))
                                        onDone()
                                        return@AppButton
                                    }
                                    if (!featureGate.canSaveNewCustomProfile(model.customProfileCount())) {
                                        onUpgradePro?.invoke()
                                        return@AppButton
                                    }
                                    val chosenName = profileName.trim().ifEmpty { autoSuggestedName }
                                    val sub = AutoEqCatalog.profileSubtitle(
                                        sourceEntry = currentEntry,
                                        targetShortLabel = selectedTarget.shortLabel,
                                        isDefaultTarget = selectedTarget.isDefault,
                                    )
                                    onSimulatedModelSelected(null)
                                    onTargetSelected(selectedTarget.id)
                                    model.create(
                                        eq.bands,
                                        eq.preampDb,
                                        name = chosenName,
                                        sub = sub,
                                        icon = "headphones",
                                        open = true,
                                        headphone = ProfileHeadphone.fromEntry(currentEntry),
                                        dacSettings = currentDacSettings,
                                        targetId = selectedTarget.id,
                                        simulatedModel = null,
                                    )
                                    onImportedProfileHeadphone(currentEntry)
                                    val n = eq.bands.size
                                    model.notice = Notice(
                                        if (report == null) UiText.plural(R.plurals.import_imported, n, n)
                                        else UiText.plural(R.plurals.import_imported_report, n, n, report),
                                        long = report != null,
                                    )
                                    onDone()
                                },
                                Modifier.weight(1f).testTag("autoeq_import"),
                                enabled = ready != null && profileName.isNotBlank(),
                                primary = true,
                            )
                        }
                    }
                }
            }

            Text(stringResource(R.string.autoeq_credit), style = Type.small, color = c.textMute)
        }
        }
    }
}

@Composable
private fun OpraAttributionHeader() {
    val c = pal
    val uriHandler = LocalUriHandler.current
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Image(
            painter = painterResource(R.drawable.opra_logo),
            contentDescription = stringResource(R.string.opra_logo_desc),
            modifier = Modifier.height(36.dp),
            contentScale = ContentScale.Fit,
        )
        Text(stringResource(R.string.opra_catalog_blurb), style = Type.small, color = c.textDim)
        val opraLinkUri = if (BuildConfig.IS_PLAY_DISTRIBUTION) OpraCatalog.CATALOG_PAGE else OpraCatalog.REPOSITORY_URI
        Text(
            stringResource(R.string.opra_repository_link),
            style = Type.small,
            color = c.accent,
            modifier = Modifier.clickable { uriHandler.openUri(opraLinkUri) },
        )
    }
}

@Composable
private fun OpraPairWarnings(source: AutoEqCatalog.Entry?, target: AutoEqCatalog.Entry, hasTargets: Boolean) {
    val catalog = io.github.tom3k5.headphonesshapepeq.model.OpraRepository.cachedCatalog() ?: return
    val targetPreset = OpraCatalog.lookup(catalog, target.relativeDir, target.name, target.source, target.rig) ?: return
    val c = pal
    if (targetPreset.eq.bands.size < 7) {
        Text(stringResource(R.string.opra_warn_few_bands), style = Type.small, color = c.accent)
    }
    if (source == null) return
    val sourcePreset = OpraCatalog.lookup(catalog, source.relativeDir, source.name, source.source, source.rig) ?: return
    for (warning in OpraCatalog.mismatchWarnings(sourcePreset, targetPreset)) {
        if (hasTargets && warning.code in setOf("TARGET_FAMILY", "TARGET_UNKNOWN", "TARGET_LABEL", "RIG_UNKNOWN")) continue
        val text = when (warning.code) {
            "TARGET_FAMILY" -> stringResource(R.string.opra_warn_target_family)
            "TARGET_UNKNOWN" -> stringResource(R.string.opra_warn_target_unknown)
            "TARGET_LABEL" -> stringResource(R.string.opra_warn_target_label)
            "MEASUREMENT_UNKNOWN" -> stringResource(R.string.opra_warn_measurement_unknown)
            "MEASUREMENT_SOURCE" -> stringResource(R.string.opra_warn_measurement_source)
            "RIG_UNKNOWN" -> stringResource(R.string.opra_warn_rig_unknown)
            "SUBTYPE" -> stringResource(R.string.opra_warn_subtype)
            "FEWER_THAN_7" -> stringResource(R.string.opra_warn_few_bands)
            else -> warning.message
        }
        Text(text, style = Type.small, color = c.accent)
    }
}

private suspend fun readTargetCurve(context: android.content.Context, uri: Uri): List<Pair<Double, Double>> =
    withContext(Dispatchers.IO) {
        val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
            val out = ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                require(out.size() + count <= 1_048_576)
                out.write(buffer, 0, count)
            }
            out.toByteArray()
        } ?: error("Cannot read target file")
        OpraTargetCurves.parse(ImportFile.decode(bytes))
    }

/** Import two explicitly identified targets only when the user can use and share the result (collapsible advanced section). */
@Composable
private fun OpraSimulationTargets(
    adjustment: SimulationTargetDelta?,
    onApply: (SimulationTargetDelta) -> Unit,
    onClear: () -> Unit,
) {
    val c = pal
    val haptics = LocalHaptics.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var expanded by remember(adjustment != null) { mutableStateOf(adjustment != null) }
    var a by remember { mutableStateOf<List<Pair<Double, Double>>?>(null) }
    var b by remember { mutableStateOf<List<Pair<Double, Double>>?>(null) }
    var attribution by remember { mutableStateOf("") }
    var confirmed by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    val pickA = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            runCatching { readTargetCurve(context, uri) }.fold(
                onSuccess = { a = it; confirmed = false; failed = false },
                onFailure = { a = null; confirmed = false; failed = true },
            )
        }
    }
    val pickB = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            runCatching { readTargetCurve(context, uri) }.fold(
                onSuccess = { b = it; confirmed = false; failed = false },
                onFailure = { b = null; confirmed = false; failed = true },
            )
        }
    }
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(Radii.M))
            .background(c.surface2)
            .clickable(role = Role.Button) { haptics.tap(); expanded = !expanded }
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("autoeq_advanced_target_csv"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            stringResource(R.string.autoeq_advanced_target_csv),
            style = Type.small,
            color = if (adjustment != null) c.accent else c.textDim,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Icon(
            if (expanded) MaterialIcons.Rounded.ExpandLess else MaterialIcons.Rounded.ExpandMore,
            contentDescription = null,
            tint = c.textDim,
        )
    }
    if (!expanded) return
    Text(stringResource(R.string.opra_target_import_hint), style = Type.small, color = c.textDim)
    if (adjustment != null) {
        Text(stringResource(R.string.opra_target_applied, adjustment.attribution), style = Type.small, color = c.accent)
        AppButton(stringResource(R.string.opra_target_remove), onClear, Modifier.fillMaxWidth())
    }
    Row(horizontalArrangement = Arrangement.spacedBy(Grid.GAP)) {
        AppButton(
            stringResource(if (a == null) R.string.opra_target_a else R.string.opra_target_a_loaded),
            { pickA.launch(arrayOf("text/*", "application/*")) },
            Modifier.weight(1f),
        )
        AppButton(
            stringResource(if (b == null) R.string.opra_target_b else R.string.opra_target_b_loaded),
            { pickB.launch(arrayOf("text/*", "application/*")) },
            Modifier.weight(1f),
        )
    }
    if (failed) Text(stringResource(R.string.opra_target_invalid), style = Type.small, color = c.accent)
    if (a != null || b != null) {
        OutlinedTextField(
            value = attribution,
            onValueChange = { attribution = it.take(300).replace('\n', ' ') },
            label = { Text(stringResource(R.string.opra_target_attribution)) },
            singleLine = true,
            shape = FIELD,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = confirmed, onCheckedChange = { confirmed = it })
            Text(stringResource(R.string.opra_target_confirm), style = Type.small, color = c.text)
        }
        AppButton(
            stringResource(R.string.opra_target_apply),
            {
                val source = a
                val target = b
                if (source != null && target != null && confirmed && attribution.isNotBlank()) {
                    val delta = OpraTargetCurves.delta(source, target, AutoEqTargets.EVALUATION_GRID)
                    onApply(SimulationTargetDelta(delta.toList(), attribution.trim()))
                    a = null
                    b = null
                    confirmed = false
                }
            },
            Modifier.fillMaxWidth(),
            enabled = a != null && b != null && confirmed && attribution.isNotBlank(),
        )
    }
}

@Composable
internal fun HeadphoneBrowser(
    entries: List<AutoEqCatalog.Entry>,
    preferredSource: AutoEqCatalog.Entry? = null,
    loading: Boolean,
    error: String?,
    myItems: List<MyHeadphoneItem>,
    onRetry: () -> Unit,
    onPick: (AutoEqCatalog.Entry) -> Unit,
    onRemoveMy: ((AutoEqCatalog.Entry) -> Unit)? = null,
    myLimited: Boolean = false,
    onUpgradePro: (() -> Unit)? = null,
    preferMyFilter: Boolean = true,
) {
    val c = pal
    val haptics = LocalHaptics.current
    val keyboard = LocalSoftwareKeyboardController.current
    val listState = rememberLazyListState()
    var openMyDir by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }
    var userPickedFilter by remember { mutableStateOf(false) }
    var sourceFilter by remember { mutableStateOf(defaultHeadphoneSourceFilter(preferMyFilter, myItems.isNotEmpty())) }
    LaunchedEffect(listState.isScrollInProgress, sourceFilter, query) {
        if (listState.isScrollInProgress || sourceFilter != FILTER_MY) openMyDir = null
    }
    LaunchedEffect(myItems.isNotEmpty(), preferMyFilter) {
        if (!userPickedFilter) {
            sourceFilter = defaultHeadphoneSourceFilter(preferMyFilter, myItems.isNotEmpty())
        }
    }
    val myEntries = remember(myItems) { myItems.map { it.entry } }
    val myNotesByDir = remember(myItems) { myItems.associate { it.entry.relativeDir to it.note } }
    val isMyFilter = sourceFilter == FILTER_MY
    var results by remember { mutableStateOf<List<AutoEqCatalog.Entry>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }
    var searchedEntries by remember { mutableStateOf<List<AutoEqCatalog.Entry>?>(null) }
    var searchedQuery by remember { mutableStateOf<String?>(null) }
    var searchedSource by remember { mutableStateOf<String?>(null) }
    val activeSourceList = if (isMyFilter) myEntries else entries
    val searchPending = activeSourceList.isNotEmpty() && (
        searching || searchedEntries !== activeSourceList || searchedQuery != query || searchedSource != sourceFilter
    )
    LaunchedEffect(entries, myEntries, query, sourceFilter, preferredSource) {
        if (isMyFilter) {
            if (myEntries.isEmpty()) {
                results = emptyList()
            } else if (query.isBlank()) {
                results = myEntries
            } else {
                searching = true
                results = withContext(Dispatchers.Default) {
                    AutoEqCatalog.search(myEntries, query, sourceFilter = null, limit = 80)
                }
            }
            searchedEntries = myEntries
            searchedQuery = query
            searchedSource = sourceFilter
            searching = false
            return@LaunchedEffect
        }
        if (entries.isEmpty()) {
            results = emptyList()
            searchedEntries = entries
            searchedQuery = query
            searchedSource = sourceFilter
            searching = false
            return@LaunchedEffect
        }
        searching = true
        val found = withContext(Dispatchers.Default) {
            val candidates = AutoEqCatalog.search(entries, query, sourceFilter, limit = if (preferredSource == null) 80 else entries.size)
            val catalog = OpraRepository.cachedCatalog()
            val source = preferredSource?.let { catalog?.preset(it.relativeDir) }
            if (source == null || catalog == null) candidates.take(80)
            else candidates.sortedBy { entry ->
                catalog.preset(entry.relativeDir)?.let { OpraCatalog.pairRank(source, it) } ?: Int.MAX_VALUE
            }.take(80)
        }
        results = found
        searchedEntries = entries
        searchedQuery = query
        searchedSource = sourceFilter
        searching = false
    }

    OutlinedTextField(
        value = query,
        onValueChange = { query = it },
        label = { Text(stringResource(R.string.autoeq_search_label)) },
        placeholder = { Text(stringResource(R.string.autoeq_search_hint)) },
        singleLine = true,
        shape = FIELD,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
        trailingIcon = if (query.isNotEmpty()) {
            {
                IconButton(onClick = { query = "" }, modifier = Modifier.size(48.dp)) {
                    Icon(MaterialIcons.Rounded.Close, contentDescription = stringResource(R.string.autoeq_clear_search))
                }
            }
        } else null,
        modifier = Modifier.fillMaxWidth().testTag("autoeq_search"),
    )

    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(Grid.GAP),
    ) {
        SOURCES.forEach { (key, label) ->
            val active = sourceFilter == key
            val shape = RoundedCornerShape(Radii.M)
            val chipLabel = when (key) {
                FILTER_MY -> stringResource(R.string.autoeq_source_my)
                null -> stringResource(R.string.autoeq_source_all)
                else -> label
            }
            Box(
                Modifier
                    .height(48.dp)
                    .lift(shape, Lift.RAISED)
                    .clip(shape)
                    .background(if (active) c.accent else c.surface2)
                    .clickable(role = Role.Button) {
                        haptics.segTap()
                        userPickedFilter = true
                        sourceFilter = key
                    }
                    .semantics { selected = active }
                    .padding(horizontal = 14.dp)
                    .testTag(when (key) {
                        FILTER_MY -> "autoeq_chip_my"
                        null -> "autoeq_chip_all"
                        "Rtings/AutoEQ" -> "autoeq_chip_Rtings"
                        else -> "autoeq_chip_$key"
                    }),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    chipLabel,
                    style = Type.segment,
                    color = if (active) c.onAccent else c.text,
                    maxLines = 1,
                )
            }
        }
    }

    when {
        !isMyFilter && loading && entries.isEmpty() -> {
            Column(
                Modifier.fillMaxWidth().height(240.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                CircularProgressIndicator(color = c.accent)
                Spacer(Modifier.height(12.dp))
                Text(stringResource(R.string.autoeq_loading_index), style = Type.label, color = c.textDim)
            }
        }
        !isMyFilter && error != null && entries.isEmpty() -> {
            Column(
                Modifier.fillMaxWidth().padding(vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(stringResource(R.string.autoeq_index_failed, error), style = Type.label, color = c.textDim)
                AppButton(
                    stringResource(R.string.action_retry),
                    onRetry,
                    Modifier.fillMaxWidth().testTag("autoeq_retry"),
                    primary = true,
                )
            }
        }
        searchPending && results.isEmpty() -> {
            Box(Modifier.fillMaxWidth().height(180.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = c.accent)
            }
        }
        results.isEmpty() -> {
            Column(
                Modifier.fillMaxWidth().heightIn(min = 180.dp).padding(vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
            ) {
                Text(
                    stringResource(if (isMyFilter && query.isBlank()) R.string.autoeq_my_empty else R.string.autoeq_no_results),
                    style = Type.label,
                    color = c.textDim,
                )
                if (isMyFilter) {
                    AppButton(
                        stringResource(R.string.autoeq_search_in_all),
                        {
                            userPickedFilter = true
                            sourceFilter = null
                        },
                        Modifier.testTag("autoeq_switch_to_all"),
                    )
                }
            }
        }
        else -> {
            LazyColumn(
                Modifier.fillMaxWidth().heightIn(min = 180.dp, max = 360.dp).testTag("autoeq_list"),
                state = listState,
                contentPadding = PaddingValues(vertical = 2.dp),
                verticalArrangement = Arrangement.spacedBy(Grid.GAP),
            ) {
                items(results, key = { it.relativeDir }) { item ->
                    val myNote = if (isMyFilter) myNotesByDir[item.relativeDir] else null
                    val detailLine = listOfNotNull(myNote?.takeIf { it.isNotBlank() }, item.subtitle).joinToString(" · ")
                    if (isMyFilter && onRemoveMy != null) {
                        SwipeableMyHeadphoneRow(
                            item = item,
                            detailLine = detailLine,
                            open = openMyDir == item.relativeDir,
                            onOpenChange = { shouldOpen ->
                                openMyDir = if (shouldOpen) item.relativeDir else if (openMyDir == item.relativeDir) null else openMyDir
                            },
                            onPick = {
                                openMyDir = null
                                haptics.tap()
                                keyboard?.hide()
                                onPick(item)
                            },
                            onRemove = {
                                openMyDir = null
                                onRemoveMy(item)
                            },
                        )
                    } else {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .heightIn(min = 64.dp)
                                .clip(RoundedCornerShape(Radii.L))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .clickable(role = Role.Button) {
                                    haptics.tap()
                                    keyboard?.hide()
                                    onPick(item)
                                }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(item.name, style = Type.rowName, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(detailLine, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                if (isMyFilter && myLimited && onUpgradePro != null) {
                    item(key = "my_pro_limit") {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .clip(RoundedCornerShape(Radii.L))
                                .background(c.surface2)
                                .clickable(role = Role.Button) {
                                    haptics.tap()
                                    onUpgradePro()
                                }
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                                .testTag("my_pro_upgrade"),
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(stringResource(R.string.pro_my_limit_title), style = Type.segment, color = c.accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(stringResource(R.string.pro_my_limit_detail), style = Type.small, color = c.textDim, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

private val MY_SWIPE_ACTION_WIDTH = 82.dp
private val MY_SWIPE_FULL_MARGIN = 24.dp
private val MY_SWIPE_PILL_INSET = 6.dp

/**
 * Swipe-left row for the MY headphones list matching the Profiles delete-pill gesture:
 * partial swipe reveals the DELETE pill, full swipe arms with [SwipeFeel] tension and removes on release.
 */
@Composable
private fun SwipeableMyHeadphoneRow(
    item: AutoEqCatalog.Entry,
    detailLine: String,
    open: Boolean,
    onOpenChange: (Boolean) -> Unit,
    onPick: () -> Unit,
    onRemove: () -> Unit,
) {
    val c = pal
    val haptics = LocalHaptics.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val sign = layoutSign()
    val reveal = with(density) { MY_SWIPE_ACTION_WIDTH.toPx() }
    val fullMargin = with(density) { MY_SWIPE_FULL_MARGIN.toPx() }
    val rowShape = RoundedCornerShape(Radii.L)
    val surface = MaterialTheme.colorScheme.surfaceContainerHigh
    val under = MaterialTheme.colorScheme.surfaceContainerLow

    var width by remember { mutableIntStateOf(1) }
    var offset by remember { mutableFloatStateOf(0f) } // negative = right strip (DELETE) revealed
    var anim by remember { mutableStateOf<Job?>(null) }
    var fullSwipeStart by remember { mutableStateOf<Float?>(null) }

    fun fullAt() = maxOf(0.55f * width, reveal + fullMargin)

    fun animateTo(target: Float) {
        anim?.cancel()
        anim = scope.launch { animate(offset, target) { v, _ -> offset = v } }
    }

    val resting = rememberUpdatedState(if (open) -reveal else 0f)
    LaunchedEffect(open, reveal) {
        if (offset != resting.value || anim?.isActive == true) animateTo(resting.value)
    }
    LaunchedEffect(fullMargin, reveal) {
        var was = false
        snapshotFlow { fullSwipeArmed(-offset, fullAt(), fullSwipeStart) }.distinctUntilChanged().collectLatest { armed ->
            if (armed) haptics.swipeSnap() else if (was && fullSwipeStart != null) haptics.threshold(false)
            was = armed
        }
    }

    val openNow = rememberUpdatedState(open)
    val setOpen = rememberUpdatedState(onOpenChange)
    val pickNow = rememberUpdatedState(onPick)
    val removeNow = rememberUpdatedState(onRemove)
    val deleteLabel = stringResource(R.string.library_action_delete)
    val deleteDescription = stringResource(R.string.autoeq_my_remove_description)

    Box(
        Modifier
            .fillMaxWidth()
            .height(64.dp)
            .onSizeChanged { width = it.width }
            .clip(rowShape)
            .background(under)
            .pointerInput(item.relativeDir, sign, reveal) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val slop = viewConfiguration.touchSlop
                    val wasOpen = openNow.value || offset < -1f
                    var total = Offset.Zero
                    // 1 = tap, 2 = horizontal swipe, 3 = not ours (vertical scroll / sheet drag)
                    var phase = 3
                    while (true) {
                        val ev = awaitPointerEvent()
                        val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                        if (ch.changedToUp()) {
                            phase = if (ch.isConsumed) 3 else 1
                            break
                        }
                        if (ch.isConsumed) break
                        total += ch.positionChange().let { Offset(it.x * sign, it.y) }
                        if (total.getDistance() > slop) {
                            val horizontal = abs(total.x) > abs(total.y)
                            if (horizontal && (wasOpen || total.x < 0f)) {
                                ch.consume()
                                phase = 2
                            }
                            break
                        }
                    }
                    when (phase) {
                        1 -> if (wasOpen) setOpen.value(false) else pickNow.value()
                        2 -> {
                            anim?.cancel()
                            fullSwipeStart = if (wasOpen) abs(offset) else 0f
                            var x = offset + total.x
                            val tension = SwipeFeel(haptics)
                            val feelTension = {
                                val shownNow = -offset
                                val fullPx = fullAt()
                                tension.move(shownNow, fullPx, fullSwipeArmed(shownNow, fullPx, fullSwipeStart))
                            }
                            tension.start(abs(offset))
                            var released = false
                            val fireFull = try {
                                offset = x.coerceIn(-width.toFloat(), 0f)
                                feelTension()
                                while (true) {
                                    val ev = awaitPointerEvent()
                                    val ch = ev.changes.firstOrNull { it.id == down.id } ?: return@awaitEachGesture
                                    if (ch.changedToUp()) {
                                        released = true
                                        break
                                    }
                                    if (!ch.pressed || ch.isConsumed) return@awaitEachGesture
                                    x += ch.positionChange().x * sign
                                    ch.consume()
                                    offset = x.coerceIn(-width.toFloat(), 0f)
                                    feelTension()
                                }
                                fullSwipeArmed(-offset, fullAt(), fullSwipeStart)
                            } finally {
                                fullSwipeStart = null
                                if (!released) offset = resting.value
                            }
                            val shown = -offset
                            when {
                                fireFull -> {
                                    setOpen.value(false)
                                    anim?.cancel()
                                    offset = 0f
                                    haptics.commit()
                                    removeNow.value()
                                }
                                shown > reveal / 2f -> {
                                    setOpen.value(true)
                                    animateTo(-reveal)
                                }
                                else -> {
                                    setOpen.value(false)
                                    animateTo(0f)
                                }
                            }
                        }
                        else -> Unit
                    }
                }
            }
            .semantics(mergeDescendants = true) {
                onClick {
                    if (openNow.value) setOpen.value(false) else pickNow.value()
                    true
                }
                customActions = listOf(
                    CustomAccessibilityAction(deleteDescription) {
                        setOpen.value(false)
                        haptics.commit()
                        removeNow.value()
                        true
                    },
                )
            }
            .testTag("my_row_${item.relativeDir}"),
    ) {
        val revealedPx = (-offset).coerceAtLeast(0f)
        val progress = (revealedPx / reveal).coerceIn(0f, 1f)
        val pillWidthDp = with(density) { (revealedPx - MY_SWIPE_PILL_INSET.toPx()).coerceAtLeast(0f).toDp() }
        if (revealedPx > 1f) {
            Box(
                Modifier
                    .align(Alignment.CenterEnd)
                    .padding(vertical = MY_SWIPE_PILL_INSET)
                    .padding(end = MY_SWIPE_PILL_INSET)
                    .width(pillWidthDp)
                    .fillMaxHeight()
                    .clip(rowShape)
                    .drawBehind { drawRect(c.text, alpha = progress) }
                    .clickable(enabled = open) {
                        setOpen.value(false)
                        offset = 0f
                        haptics.commit()
                        removeNow.value()
                    }
                    .semantics {
                        if (open) contentDescription = deleteDescription else hideFromAccessibility()
                    }
                    .testTag("my_row_${item.relativeDir}_delete"),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
                    modifier = Modifier.graphicsLayer { alpha = progress },
                ) {
                    Icon(
                        MaterialIcons.Outlined.Delete,
                        contentDescription = null,
                        tint = c.bg,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        deleteLabel,
                        style = Type.segment,
                        color = c.bg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        Column(
            Modifier
                .offset { IntOffset(offset.roundToInt(), 0) }
                .fillMaxWidth()
                .fillMaxHeight()
                .clip(rowShape)
                .background(surface)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(item.name, style = Type.rowName, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(detailLine, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
