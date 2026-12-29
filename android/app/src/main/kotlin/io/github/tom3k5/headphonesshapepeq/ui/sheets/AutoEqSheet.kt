package io.github.tom3k5.headphonesshapepeq.ui.sheets

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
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
import io.github.tom3k5.headphonesshapepeq.core.Band
import io.github.tom3k5.headphonesshapepeq.core.DeviceTarget
import io.github.tom3k5.headphonesshapepeq.core.ImportedEq
import io.github.tom3k5.headphonesshapepeq.core.OpraCatalog
import io.github.tom3k5.headphonesshapepeq.core.OpraTargetCurves
import io.github.tom3k5.headphonesshapepeq.core.ProfileHeadphone
import io.github.tom3k5.headphonesshapepeq.core.SimulationTargetDelta
import io.github.tom3k5.headphonesshapepeq.model.AppModel
import io.github.tom3k5.headphonesshapepeq.model.AutoEqRepository
import io.github.tom3k5.headphonesshapepeq.model.ImportFile
import io.github.tom3k5.headphonesshapepeq.model.Notice
import io.github.tom3k5.headphonesshapepeq.model.OpraRepository
import io.github.tom3k5.headphonesshapepeq.model.SimulationTargetStore
import io.github.tom3k5.headphonesshapepeq.ui.AppButton
import io.github.tom3k5.headphonesshapepeq.ui.Grid
import io.github.tom3k5.headphonesshapepeq.ui.ProtoCard
import io.github.tom3k5.headphonesshapepeq.ui.ProtoSegmentedControl
import io.github.tom3k5.headphonesshapepeq.ui.Radii
import io.github.tom3k5.headphonesshapepeq.ui.ResponseThumb
import io.github.tom3k5.headphonesshapepeq.ui.Type
import io.github.tom3k5.headphonesshapepeq.ui.UiText
import io.github.tom3k5.headphonesshapepeq.ui.asString
import io.github.tom3k5.headphonesshapepeq.ui.kit.LocalHaptics
import io.github.tom3k5.headphonesshapepeq.ui.kit.MaterialIcons
import io.github.tom3k5.headphonesshapepeq.ui.layout.AdaptiveSheetHost
import io.github.tom3k5.headphonesshapepeq.ui.layout.LocalAdaptiveMetrics
import io.github.tom3k5.headphonesshapepeq.ui.oneDecimalDb
import io.github.tom3k5.headphonesshapepeq.ui.pal
import java.io.ByteArrayOutputStream
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val FILTER_MY = "__my__"

internal fun defaultHeadphoneSourceFilter(preferMy: Boolean, myItemsNotEmpty: Boolean): String? =
    if (preferMy && myItemsNotEmpty) FILTER_MY else null

internal fun otherRigTargetsVisible(showOtherRigs: Boolean, keepMismatch: Boolean): Boolean =
    showOtherRigs || keepMismatch

private val SOURCES = listOf(
    FILTER_MY to "MY",
    null to "ALL",
    "oratory1990" to "oratory1990",
    "AutoEQ" to "AutoEQ",
    "Rtings/AutoEQ" to "Rtings/AutoEQ",
)

private fun fitOpraEq(eq: ImportedEq, target: DeviceTarget, catalogHeadroom: Boolean): Triple<ImportedEq, UiText?, OpraCatalog.DeviceApply> {
    val applied = OpraCatalog.fitForDevice(eq, target, catalogHeadroom)
    if (applied.refused) return Triple(ImportedEq(emptyList(), eq.preampDb), UiText.plain(applied.issues.joinToString("; ")), applied)
    val report = if (applied.simplifiedFrom != null && applied.simplifiedTo != null) {
        UiText.plain("${applied.simplifiedFrom} → ${applied.simplifiedTo}")
    } else null
    return Triple(applied.eq, report, applied)
}

internal data class MyHeadphoneItem(val entry: AutoEqCatalog.Entry, val note: String)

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
            val rawEntry = p.headphone?.toEntry()
                ?: AutoEqCatalog.matchProfileSubtitle(indexEntries, p.subtitle)
                ?: return@mapNotNull null
            p.name to OpraRepository.canonicalEntry(rawEntry)
        }
    }
    val profilesByDir = remember(resolvedProfilePairs) {
        resolvedProfilePairs.groupBy({ it.second.relativeDir }, { it.first })
    }
    val profileFormat = stringResource(R.string.autoeq_my_profile, "__PROFILE__")
    return remember(recent, hidden, resolvedProfilePairs, profilesByDir, recentLabel, profileFormat, maxItems, indexEntries) {
        val seen = HashSet<String>()
        val out = ArrayList<MyHeadphoneItem>()
        fun profileNote(dir: String): String? {
            val names = profilesByDir[dir].orEmpty()
            if (names.isEmpty()) return null
            val summary = if (names.size == 1) names[0] else "${names[0]} (+${names.size - 1})"
            return profileFormat.replace("__PROFILE__", summary)
        }
        for (rawEntry in recent) {
            val entry = OpraRepository.canonicalEntry(rawEntry)
            if (rawEntry.relativeDir in hidden || entry.relativeDir in hidden || !seen.add(entry.relativeDir)) continue
            out += MyHeadphoneItem(entry, listOfNotNull(recentLabel, profileNote(entry.relativeDir)).joinToString(" · "))
        }
        for ((_, entry) in resolvedProfilePairs) {
            if (entry.relativeDir in hidden || !seen.add(entry.relativeDir)) continue
            out += MyHeadphoneItem(entry, profileNote(entry.relativeDir).orEmpty())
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
            state.error = it.message ?: resources.getString(R.string.autoeq_error_generic)
            if (force) {
                state.refreshStatus = resources.getString(R.string.autoeq_refresh_offline)
                state.refreshMessageTick++
            }
        }
    }
    return state
}

/** Compact single-row sheet header matching `compact_sheet_target.png`: Title + subtitle left, Refresh + DONE pill right. */
@Composable
private fun OpraSheetHeader(
    title: String,
    subtitle: String,
    subtitleAccent: Boolean,
    loading: Boolean,
    showRefresh: Boolean,
    refreshTag: String,
    onRefresh: () -> Unit,
    onClose: () -> Unit,
) {
    val c = pal
    val haptics = LocalHaptics.current
    val pillShape = RoundedCornerShape(Radii.S)
    Row(
        Modifier.fillMaxWidth().padding(top = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(title, style = Type.rowName, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = Type.small, color = if (subtitleAccent) c.accent else c.textDim, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        if (showRefresh) {
            val refreshInteraction = remember { MutableInteractionSource() }
            Box(
                Modifier
                    .size(Grid.ACTION_H)
                    .clickable(
                        interactionSource = refreshInteraction,
                        indication = null,
                        enabled = !loading,
                        role = Role.Button,
                    ) { haptics.tap(); onRefresh() }
                    .testTag(refreshTag),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .size(36.dp)
                        .clip(pillShape)
                        .background(c.surface2)
                        .border(1.dp, c.grid, pillShape)
                        .indication(refreshInteraction, LocalIndication.current),
                    contentAlignment = Alignment.Center,
                ) {
                    if (loading) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = c.accent)
                    else Icon(MaterialIcons.Rounded.Refresh, contentDescription = stringResource(R.string.autoeq_refresh), tint = c.textDim, modifier = Modifier.size(18.dp))
                }
            }
        }
        val doneInteraction = remember { MutableInteractionSource() }
        Box(
            Modifier
                .heightIn(min = Grid.ACTION_H)
                .clickable(
                    interactionSource = doneInteraction,
                    indication = null,
                    role = Role.Button,
                ) { haptics.tap(); onClose() }
                .testTag("sheet_done"),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier
                    .height(36.dp)
                    .clip(pillShape)
                    .background(c.surface2)
                    .border(1.dp, c.grid, pillShape)
                    .indication(doneInteraction, LocalIndication.current)
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(stringResource(R.string.action_done), style = Type.small, color = c.text)
            }
        }
    }
}

/** Crisp tinted OPRA logo + attribution footer (never black-on-dark!). */
@Composable
private fun OpraAttributionFooter() {
    val c = pal
    val uriHandler = LocalUriHandler.current
    val opraLinkUri = if (BuildConfig.IS_PLAY_DISTRIBUTION) OpraCatalog.CATALOG_PAGE else OpraCatalog.REPOSITORY_URI
    Column(Modifier.fillMaxWidth().padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Image(
                painter = painterResource(R.drawable.opra_logo),
                contentDescription = stringResource(R.string.opra_logo_desc),
                colorFilter = ColorFilter.tint(c.text),
                modifier = Modifier.height(18.dp),
                contentScale = ContentScale.Fit,
            )
            Text(
                stringResource(R.string.opra_repository_link),
                style = Type.small,
                color = c.accent,
                modifier = Modifier.clickable { uriHandler.openUri(opraLinkUri) },
            )
        }
        Text(stringResource(R.string.opra_catalog_blurb), style = Type.small, color = c.textMute)
    }
}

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
    val context = LocalContext.current
    val index = rememberAutoEqIndexState()
    val myItems = rememberMyHeadphoneItems(model, index.entries, maxItems = featureGate.maxMyHeadphones)

    AdaptiveSheetHost(onDismiss = onDone) { requestClose ->
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = Grid.SIDE)
                .padding(bottom = Grid.SIDE),
            verticalArrangement = Arrangement.spacedBy(Grid.GAP),
        ) {
            val sub = index.refreshStatus
                ?: current?.let { "${it.name} · ${it.source}" }
                ?: stringResource(R.string.dac_headphones_default_detail, dacName)
            OpraSheetHeader(
                title = stringResource(R.string.headphones_picker_title),
                subtitle = sub,
                subtitleAccent = index.refreshStatus != null,
                loading = index.loading,
                showRefresh = true,
                refreshTag = "headphones_refresh",
                onRefresh = { index.refresh() },
                onClose = requestClose,
            )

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
                defaultOption = DefaultHeadphoneOption(
                    title = stringResource(R.string.headphones_flat_option_title),
                    detail = stringResource(R.string.headphones_flat_option_detail, dacName),
                    selected = current == null,
                    onSelect = { onSelect(null) },
                ),
            )

            OpraAttributionFooter()
        }
    }
}

@Composable
fun AutoEqSheet(
    model: AppModel,
    initialEntry: AutoEqCatalog.Entry? = null,
    initialTargetId: String = AutoEqTargets.DEFAULT.id,
    initialSimulatedModel: AutoEqCatalog.Entry? = null,
    initialHasTarget: Boolean = true,
    initialHasCustomEq: Boolean = false,
    forTune: Boolean = false,
    currentDacSettings: Map<String, Int> = emptyMap(),
    onTargetSelected: (String) -> Unit = {},
    onSimulatedModelSelected: (AutoEqCatalog.Entry?) -> Unit = {},
    onClearTarget: (() -> Unit)? = null,
    onImportedProfileHeadphone: (AutoEqCatalog.Entry) -> Unit = {},
    onApplyToTune: ((bands: List<Band>, preampDb: Double?, profileName: String, userEditedName: Boolean, simulatedTarget: AutoEqCatalog.Entry?, targetId: String, sourceHeadphone: AutoEqCatalog.Entry?) -> Unit)? = null,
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
    // Tab 0 = OPRA Profiles (default matching compact_sheet_target.png), Tab 1 = Simulate model (A → B)
    var tuneTab by remember(forTune) { mutableIntStateOf(if (initialSimulatedModel != null) 1 else 0) }
    val index = rememberAutoEqIndexState(skipLoad = selected != null)
    var selectedTarget by remember(initialTargetId) { mutableStateOf(AutoEqTargets.findById(initialTargetId)) }
    var baselineEq by remember(selected) { mutableStateOf<ImportedEq?>(null) }
    var profileLoading by remember { mutableStateOf(false) }
    var profileError by remember { mutableStateOf<String?>(null) }
    var fitted by remember { mutableStateOf<Pair<ImportedEq, UiText?>?>(null) }
    var fitRmsDb by remember { mutableStateOf<Double?>(null) }
    var fitRmsHiDb by remember { mutableStateOf<Double?>(null) }
    var autoSuggestedName by remember { mutableStateOf("") }
    var profileName by remember { mutableStateOf("") }
    var nameEditedByUser by remember(selected) { mutableStateOf(false) }
    var profileFetchTick by remember { mutableIntStateOf(0) }

    val simulatingOther = forTune && tuneTab == 1 && initialEntry != null && selected != null && !OpraRepository.samePreset(selected, initialEntry)
    val pairIds = remember(initialEntry, selected, simulatingOther) {
        if (!simulatingOther) null else selected?.let { b -> OpraRepository.presetId(initialEntry) to OpraRepository.presetId(b) }
    }
    var targetAdjustment by remember(pairIds) {
        mutableStateOf(pairIds?.let { SimulationTargetStore.load(context, it.first, it.second) })
    }

    LaunchedEffect(selected, selectedTarget, simulatingOther) {
        val entry = selected ?: return@LaunchedEffect
        val suggested = AutoEqCatalog.profileName(
            sourceHeadphoneName = if (simulatingOther) initialEntry.name else entry.name,
            targetModelName = if (simulatingOther) entry.name else null,
            targetShortLabel = selectedTarget.shortLabel,
            fallbackLabel = entry.name,
            maxLen = AppModel.NAME_MAX,
        )
        autoSuggestedName = suggested
        if (!nameEditedByUser) profileName = suggested
    }

    LaunchedEffect(selected, profileFetchTick, simulatingOther, targetAdjustment) {
        val entry = selected ?: return@LaunchedEffect
        val target = model.importTarget
        profileLoading = true
        profileError = null
        fitted = null
        fitRmsDb = null
        fitRmsHiDb = null
        if (simulatingOther) {
            val res = AutoEqRepository.simulateHeadphoneModel(context.applicationContext, initialEntry, entry, target)
            res.onSuccess { sim ->
                val (eqOut, report, _) = withContext(Dispatchers.Default) { fitOpraEq(sim.eq, target, catalogHeadroom = false) }
                if (eqOut.bands.isEmpty()) {
                    profileError = report?.resolve(context) ?: resources.getString(R.string.import_error_no_filters)
                } else {
                    val realized = withContext(Dispatchers.Default) { AutoEqTargets.withRealizedFit(sim, eqOut, target) }
                    fitRmsDb = realized.rmsErrorDb
                    fitRmsHiDb = realized.rmsAbove10kDb
                    fitted = realized.eq to report
                }
                profileLoading = false
            }.onFailure {
                profileLoading = false
                profileError = it.message ?: resources.getString(R.string.autoeq_error_generic)
            }
            return@LaunchedEffect
        }
        val fetched = AutoEqRepository.loadPresetEq(context.applicationContext, entry)
        fetched.onSuccess { eq ->
            baselineEq = eq
            if (eq.bands.isEmpty()) {
                profileLoading = false
                profileError = resources.getString(R.string.import_error_no_filters)
            }
        }.onFailure {
            baselineEq = null
            profileLoading = false
            profileError = it.message ?: resources.getString(R.string.autoeq_error_generic)
        }
    }

    LaunchedEffect(selected, baselineEq, selectedTarget, simulatingOther) {
        val entry = selected ?: return@LaunchedEffect
        if (simulatingOther) return@LaunchedEffect
        val base = baselineEq ?: return@LaunchedEffect
        val target = model.importTarget
        profileLoading = true
        profileError = null
        fitRmsDb = null
        fitRmsHiDb = null
        if (selectedTarget.isDefault) {
            val (eqOut, report, applied) = withContext(Dispatchers.Default) { fitOpraEq(base, target, catalogHeadroom = true) }
            if (eqOut.bands.isEmpty()) {
                profileError = report?.resolve(context) ?: resources.getString(R.string.import_error_no_filters)
            } else {
                fitRmsDb = applied.rmsErrorDb
                fitRmsHiDb = applied.rmsAbove10kDb
                fitted = eqOut to report
            }
            profileLoading = false
        } else {
            val res = AutoEqRepository.retargetProfile(context.applicationContext, entry, base, selectedTarget, target)
            res.onSuccess { retargeted ->
                val (eqOut, report, applied) = withContext(Dispatchers.Default) { fitOpraEq(retargeted.eq, target, catalogHeadroom = true) }
                if (eqOut.bands.isEmpty()) {
                    profileError = report?.resolve(context) ?: resources.getString(R.string.import_error_no_filters)
                } else {
                    val realized = withContext(Dispatchers.Default) { AutoEqTargets.withRealizedFit(retargeted, eqOut, target) }
                    fitRmsDb = applied.rmsErrorDb ?: realized.rmsErrorDb
                    fitRmsHiDb = applied.rmsAbove10kDb ?: realized.rmsAbove10kDb
                    fitted = realized.eq to report
                }
                profileLoading = false
            }.onFailure {
                profileLoading = false
                profileError = it.message ?: resources.getString(R.string.autoeq_error_generic)
            }
        }
    }

    val metrics = LocalAdaptiveMetrics.current
    val stableSheetHeight = if (forTune && !metrics.useSideSheet) {
        (metrics.maxHeight * 0.76f).coerceIn(360.dp, 620.dp)
    } else null

    AdaptiveSheetHost(onDismiss = onDone) { requestClose ->
        Column(
            Modifier
                .fillMaxWidth()
                .then(if (stableSheetHeight != null) Modifier.height(stableSheetHeight) else Modifier)
                .padding(horizontal = Grid.SIDE)
                .padding(bottom = Grid.SIDE),
            verticalArrangement = Arrangement.spacedBy(Grid.GAP),
        ) {
            val targetCaps = model.importTarget.caps
            val countNote = if (index.entries.isNotEmpty() && selected == null) " · ${index.entries.size}" else ""
            val sub = index.refreshStatus
                ?: initialEntry?.let { "${stringResource(R.string.tune_your_headphones)}: ${it.name}" }
                ?: (pluralStringResource(R.plurals.autoeq_target_line, targetCaps.bands, targetCaps.name, targetCaps.bands) + countNote)

            OpraSheetHeader(
                title = stringResource(if (forTune) R.string.autoeq_title else R.string.library_autoeq),
                subtitle = sub,
                subtitleAccent = index.refreshStatus != null,
                loading = index.loading,
                showRefresh = selected == null,
                refreshTag = "autoeq_refresh",
                onRefresh = { index.refresh() },
                onClose = requestClose,
            )

            val currentEntry = selected
            if (currentEntry == null) {
                if (forTune) {
                    ProtoSegmentedControl(
                        labels = listOf(
                            stringResource(R.string.autoeq_tab_targets),
                            stringResource(R.string.autoeq_tab_models),
                        ),
                        selectedIndex = tuneTab,
                        onSelect = { tuneTab = it },
                        accentActive = true,
                        tagPrefix = "autoeq_tab",
                    )
                }

                if (forTune && tuneTab == 0) {
                    val targetChoices = remember(initialEntry, index.entries) {
                        AutoEqRepository.siblingTargets(initialEntry)
                    }
                    LazyColumn(
                        Modifier
                            .fillMaxWidth()
                            .then(if (stableSheetHeight != null) Modifier.weight(1f) else Modifier.heightIn(max = 360.dp))
                            .testTag("autoeq_target_list"),
                        contentPadding = PaddingValues(vertical = 2.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (onClearTarget != null) {
                            item(key = "__none__") {
                                val noneActive = !initialHasTarget && initialSimulatedModel == null && !initialHasCustomEq
                                val shape = RoundedCornerShape(Radii.M)
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .clip(shape)
                                        .background(if (noneActive) c.accent.copy(alpha = 0.12f) else c.surface2)
                                        .border(1.dp, if (noneActive) c.accent else c.grid, shape)
                                        .clickable(role = Role.Button) {
                                            haptics.tap()
                                            onClearTarget()
                                            onDone()
                                        }
                                        .padding(horizontal = 14.dp, vertical = 11.dp)
                                        .testTag("autoeq_target_none"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                        Text(stringResource(R.string.tune_target_none), style = Type.segment, color = if (noneActive) c.accent else c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(stringResource(R.string.autoeq_target_none_desc), style = Type.small, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                        items(targetChoices, key = { it.id }) { spec ->
                            val active = initialHasTarget && initialSimulatedModel == null && initialTargetId == spec.id
                            val shape = RoundedCornerShape(Radii.M)
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(shape)
                                    .background(if (active) c.accent.copy(alpha = 0.12f) else c.surface2)
                                    .border(1.dp, if (active) c.accent else c.grid, shape)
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
                                    .padding(horizontal = 14.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                    Text(spec.shortLabel, style = Type.segment, color = if (active) c.accent else c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(spec.label, style = Type.small, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                } else {
                    if (forTune && (initialSimulatedModel != null || initialHasTarget || initialHasCustomEq) && onClearTarget != null) {
                        val shape = RoundedCornerShape(Radii.M)
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(shape)
                                .background(c.surface2)
                                .border(1.dp, c.grid, shape)
                                .clickable(role = Role.Button) {
                                    haptics.tap()
                                    onClearTarget()
                                    onDone()
                                }
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                                .testTag("autoeq_sim_none"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text(stringResource(R.string.tune_target_none), style = Type.segment, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(stringResource(R.string.autoeq_target_none_desc), style = Type.small, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    if (initialEntry != null && !forTune) {
                        val shape = RoundedCornerShape(Radii.M)
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .clip(shape)
                                .background(c.surface2)
                                .border(1.dp, c.accent.copy(alpha = 0.5f), shape)
                                .clickable(role = Role.Button) {
                                    haptics.tap()
                                    keyboard?.hide()
                                    selectedTarget = AutoEqRepository.siblingTargets(initialEntry)
                                        .firstOrNull { it.id == selectedTarget.id } ?: AutoEqTargets.DEFAULT
                                    selected = initialEntry
                                }
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                                .testTag("autoeq_dac_shortcut"),
                        ) {
                            Text(initialEntry.name, style = Type.segment, color = c.accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(stringResource(R.string.autoeq_connected_on_dac, initialEntry.subtitle), style = Type.small, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    } else if (forTune && initialEntry == null) {
                        Text(stringResource(R.string.autoeq_simulate_need_source), style = Type.small, color = c.textDim)
                    }
                    val myItems = rememberMyHeadphoneItems(model, index.entries, maxItems = featureGate.maxMyHeadphones)
                    HeadphoneBrowser(
                        entries = index.entries,
                        preferredSource = initialEntry.takeIf { forTune && tuneTab == 1 },
                        loading = index.loading,
                        error = index.error,
                        myItems = myItems,
                        onRetry = { index.refresh() },
                        onPick = { entry ->
                            selectedTarget = if (forTune && tuneTab == 1) AutoEqTargets.DEFAULT
                            else AutoEqRepository.siblingTargets(entry).firstOrNull { it.id == selectedTarget.id } ?: AutoEqTargets.DEFAULT
                            selected = entry
                        },
                        onRemoveMy = { entry -> AutoEqRepository.removeMyHeadphone(context, entry.relativeDir) },
                        myLimited = featureGate.maxMyHeadphones != null,
                        onUpgradePro = onUpgradePro,
                        preferMyFilter = !forTune,
                        fillRemainingHeight = stableSheetHeight != null,
                    )
                }
            } else {
                val compatible = remember(currentEntry, index.entries) { AutoEqRepository.siblingTargets(currentEntry) }
                Column(
                    Modifier
                        .fillMaxWidth()
                        .then(if (stableSheetHeight != null) Modifier.weight(1f) else Modifier)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(Grid.GAP),
                ) {
                    ProtoCard(spacing = 8.dp) {
                        Text(currentEntry.name, style = Type.rowName, color = c.text)
                        Text(currentEntry.source, style = Type.segment, color = c.accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(currentEntry.subtitle, style = Type.small, color = c.textDim)
                        OpraPairWarnings(initialEntry?.takeIf { simulatingOther }, currentEntry, targetAdjustment != null)
                        pairIds?.let { ids ->
                            OpraSimulationTargets(
                                adjustment = targetAdjustment,
                                onApply = { delta ->
                                    SimulationTargetStore.save(context, ids.first, ids.second, delta)
                                    targetAdjustment = delta
                                },
                                onClear = {
                                    SimulationTargetStore.remove(context, ids.first, ids.second)
                                    targetAdjustment = null
                                },
                            )
                        }
                        val pairSource = initialEntry?.takeIf { simulatingOther }
                        if (pairSource != null) {
                            Text("${pairSource.name} → ${currentEntry.name}", style = Type.small, color = c.accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        } else if (compatible.size > 1) {
                            Text(stringResource(R.string.autoeq_curve_target_label), style = Type.paramLabel, color = c.textDim)
                            Row(
                                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                compatible.forEach { t ->
                                    val active = selectedTarget.id == t.id
                                    val chipShape = RoundedCornerShape(Radii.S)
                                    Box(
                                        Modifier
                                            .height(34.dp)
                                            .clip(chipShape)
                                            .background(if (active) c.accent.copy(alpha = 0.16f) else c.surface2)
                                            .border(1.dp, if (active) c.accent else c.grid, chipShape)
                                            .clickable(role = Role.Button) { haptics.segTap(); selectedTarget = t }
                                            .padding(horizontal = 12.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(t.shortLabel, style = Type.small, color = if (active) c.accent else c.textDim, maxLines = 1)
                                    }
                                }
                            }
                        }

                        when {
                            profileLoading -> {
                                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = c.accent)
                                    Text(
                                        if (simulatingOther) stringResource(R.string.autoeq_simulate_fitting, currentEntry.name, initialEntry.name)
                                        else if (selectedTarget.isDefault) stringResource(R.string.autoeq_loading_profile)
                                        else stringResource(R.string.autoeq_retargeting, selectedTarget.shortLabel),
                                        style = Type.small,
                                        color = c.textDim,
                                    )
                                }
                            }
                            profileError != null -> Text(stringResource(R.string.autoeq_profile_failed, profileError!!), style = Type.small, color = c.textDim)
                            fitted != null -> {
                                val (eq, report) = fitted!!
                                ResponseThumb(eq.bands, model.protocol.shelfForm, c.accent, Modifier.fillMaxWidth().height(52.dp))
                                val preampPart = eq.preampDb?.let { " · ${stringResource(R.string.param_preamp)} ${oneDecimalDb(it)} dB" }.orEmpty()
                                val rmsPart = fitRmsDb?.let { " · ${stringResource(R.string.autoeq_fit_rms, it)}" }.orEmpty()
                                val rmsHiPart = fitRmsHiDb?.takeIf { it >= 0.05 }?.let { " · ${stringResource(R.string.autoeq_fit_rms_hi, it)}" }.orEmpty()
                                val targetBands = model.importTarget.caps.bands
                                val simplifyPart = if (eq.bands.size > targetBands) " · ${pluralStringResource(R.plurals.autoeq_simplified_on_send, targetBands, eq.bands.size, targetBands)}" else ""
                                Text(
                                    pluralStringResource(R.plurals.autoeq_fit_filters, eq.bands.size, eq.bands.size) + preampPart + rmsPart + rmsHiPart + simplifyPart,
                                    style = Type.small,
                                    color = c.text,
                                )
                                report?.let { Text(it.asString(), style = Type.small, color = c.textDim) }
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
                        AppButton(stringResource(R.string.autoeq_all_models), { selected = null }, Modifier.weight(1f).testTag("autoeq_back"))
                        if (profileError != null) {
                            AppButton(stringResource(R.string.action_retry), { profileFetchTick++ }, Modifier.weight(1f).testTag("autoeq_profile_retry"), primary = true)
                        } else {
                            AppButton(
                                text = if (forTune && onApplyToTune != null) stringResource(R.string.autoeq_simulate_apply) else stringResource(R.string.autoeq_import),
                                onClick = {
                                    val (eq, report) = ready ?: return@AppButton
                                    if (forTune && onApplyToTune != null) {
                                        val canonicalCurrent = OpraRepository.canonicalEntry(currentEntry)
                                        val sameAsConnected = initialEntry != null && OpraRepository.samePreset(canonicalCurrent, initialEntry)
                                        val chosen = profileName.trim().ifEmpty { autoSuggestedName }
                                        if (initialEntry != null && (simulatingOther || (tuneTab == 1 && selectedTarget.isDefault)) && !sameAsConnected) {
                                            onApplyToTune(eq.bands, eq.preampDb, chosen, nameEditedByUser, canonicalCurrent, AutoEqTargets.DEFAULT.id, null)
                                        } else {
                                            val sourceOverride = if (initialEntry == null) canonicalCurrent else null
                                            onApplyToTune(eq.bands, eq.preampDb, chosen, nameEditedByUser, null, selectedTarget.id, sourceOverride)
                                        }
                                        model.notice = Notice(UiText.res(R.string.autoeq_target_applied, chosen))
                                        onDone()
                                        return@AppButton
                                    }
                                    if (!featureGate.canSaveNewCustomProfile(model.customProfileCount())) {
                                        onUpgradePro?.invoke()
                                        return@AppButton
                                    }
                                    val chosenName = profileName.trim().ifEmpty { autoSuggestedName }
                                    val subText = AutoEqCatalog.profileSubtitle(currentEntry, targetShortLabel = selectedTarget.shortLabel, isDefaultTarget = selectedTarget.isDefault)
                                    onSimulatedModelSelected(null)
                                    onTargetSelected(selectedTarget.id)
                                    model.create(
                                        eq.bands, eq.preampDb, name = chosenName, sub = subText, icon = "headphones", open = true,
                                        headphone = ProfileHeadphone.fromEntry(currentEntry), dacSettings = currentDacSettings,
                                        targetId = selectedTarget.id, simulatedModel = null,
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
                                modifier = Modifier.weight(1f).testTag("autoeq_import"),
                                enabled = ready != null && profileName.isNotBlank(),
                                primary = true,
                            )
                        }
                    }
                }
            }

            OpraAttributionFooter()
        }
    }
}

@Composable
private fun OpraPairWarnings(source: AutoEqCatalog.Entry?, target: AutoEqCatalog.Entry, hasTargets: Boolean) {
    val catalog = OpraRepository.cachedCatalog() ?: return
    val targetPreset = OpraCatalog.lookup(catalog, target.relativeDir, target.name, target.source, target.rig) ?: return
    val c = pal
    if (targetPreset.eq.bands.size < 7) Text(stringResource(R.string.opra_warn_few_bands), style = Type.small, color = c.accent)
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

private suspend fun readTargetCurve(context: Context, uri: Uri): List<Pair<Double, Double>> =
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
    val shape = RoundedCornerShape(Radii.S)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(c.surface2)
            .border(1.dp, c.grid, shape)
            .clickable(role = Role.Button) { haptics.tap(); expanded = !expanded }
            .padding(horizontal = 10.dp, vertical = 8.dp)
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
        Icon(if (expanded) MaterialIcons.Rounded.ExpandLess else MaterialIcons.Rounded.ExpandMore, contentDescription = null, tint = c.textDim, modifier = Modifier.size(16.dp))
    }
    if (!expanded) return
    Text(stringResource(R.string.opra_target_import_hint), style = Type.small, color = c.textDim)
    if (adjustment != null) {
        Text(stringResource(R.string.opra_target_applied, adjustment.attribution), style = Type.small, color = c.accent)
        AppButton(stringResource(R.string.opra_target_remove), onClear, Modifier.fillMaxWidth())
    }
    Row(horizontalArrangement = Arrangement.spacedBy(Grid.GAP)) {
        AppButton(stringResource(if (a == null) R.string.opra_target_a else R.string.opra_target_a_loaded), { pickA.launch(arrayOf("text/*", "application/*")) }, Modifier.weight(1f))
        AppButton(stringResource(if (b == null) R.string.opra_target_b else R.string.opra_target_b_loaded), { pickB.launch(arrayOf("text/*", "application/*")) }, Modifier.weight(1f))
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
            text = stringResource(R.string.opra_target_apply),
            onClick = {
                val src = a
                val dst = b
                if (src != null && dst != null && confirmed && attribution.isNotBlank()) {
                    val delta = OpraTargetCurves.delta(src, dst, AutoEqTargets.EVALUATION_GRID)
                    onApply(SimulationTargetDelta(delta.toList(), attribution.trim()))
                    a = null; b = null; confirmed = false
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = a != null && b != null && confirmed && attribution.isNotBlank(),
            primary = true,
        )
    }
}

internal class DefaultHeadphoneOption(
    val title: String,
    val detail: String,
    val selected: Boolean,
    val onSelect: () -> Unit,
)

@Composable
internal fun ColumnScope.HeadphoneBrowser(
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
    fillRemainingHeight: Boolean = false,
    defaultOption: DefaultHeadphoneOption? = null,
) {
    val c = pal
    val haptics = LocalHaptics.current
    val keyboard = LocalSoftwareKeyboardController.current
    val listState = rememberLazyListState()
    var query by remember { mutableStateOf("") }
    var userPickedFilter by remember { mutableStateOf(false) }
    var sourceFilter by remember { mutableStateOf(defaultHeadphoneSourceFilter(preferMyFilter, myItems.isNotEmpty())) }
    LaunchedEffect(myItems.isNotEmpty(), preferMyFilter) {
        if (!userPickedFilter) sourceFilter = defaultHeadphoneSourceFilter(preferMyFilter, myItems.isNotEmpty())
    }

    val myEntries = remember(myItems) { myItems.map { it.entry } }
    val myNotesByDir = remember(myItems) { myItems.associate { it.entry.relativeDir to it.note } }
    val isMyFilter = sourceFilter == FILTER_MY
    var results by remember { mutableStateOf<List<AutoEqCatalog.Entry>>(emptyList()) }

    LaunchedEffect(entries, myEntries, query, sourceFilter, preferredSource) {
        results = if (isMyFilter) {
            if (query.isBlank()) myEntries
            else withContext(Dispatchers.Default) { AutoEqCatalog.search(myEntries, query, sourceFilter = null, limit = 80) }
        } else {
            withContext(Dispatchers.Default) {
                val matched = AutoEqCatalog.search(entries, query, sourceFilter = sourceFilter, limit = 80)
                if (preferredSource != null) {
                    matched.sortedWith(
                        compareByDescending<AutoEqCatalog.Entry> { it.source == preferredSource.source && it.rig == preferredSource.rig }
                            .thenByDescending { it.formFactor == preferredSource.formFactor },
                    )
                } else matched
            }
        }
    }

    OutlinedTextField(
        value = query,
        onValueChange = { query = it.take(80) },
        placeholder = { Text(stringResource(R.string.autoeq_search_hint), style = Type.small) },
        singleLine = true,
        shape = FIELD,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
        modifier = Modifier.fillMaxWidth().testTag("autoeq_search"),
    )

    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        SOURCES.forEach { (id, defaultLabel) ->
            val label = when (id) {
                FILTER_MY -> stringResource(R.string.autoeq_source_my)
                null -> stringResource(R.string.autoeq_source_all)
                else -> defaultLabel
            }
            val active = sourceFilter == id
            val chipShape = RoundedCornerShape(Radii.S)
            Box(
                Modifier
                    .height(32.dp)
                    .clip(chipShape)
                    .background(if (active) c.accent.copy(alpha = 0.16f) else c.surface2)
                    .border(1.dp, if (active) c.accent else c.grid, chipShape)
                    .clickable(role = Role.Tab) {
                        haptics.segTap()
                        userPickedFilter = true
                        sourceFilter = id
                    }
                    .padding(horizontal = 10.dp)
                    .testTag("source_chip_${id ?: "all"}"),
                contentAlignment = Alignment.Center,
            ) {
                Text(label, style = Type.small, color = if (active) c.accent else c.textDim, maxLines = 1)
            }
        }
    }

    val contentAreaModifier = if (fillRemainingHeight) {
        Modifier.fillMaxWidth().weight(1f)
    } else {
        Modifier.fillMaxWidth()
    }
    val showDefault = defaultOption != null && (
        query.isBlank() ||
            defaultOption.title.contains(query, ignoreCase = true) ||
            defaultOption.detail.contains(query, ignoreCase = true)
        )
    when {
        loading && entries.isEmpty() -> {
            Box(contentAreaModifier.heightIn(min = 120.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(Modifier.size(26.dp), strokeWidth = 2.5.dp, color = c.accent)
            }
        }
        error != null && entries.isEmpty() -> {
            Box(contentAreaModifier, contentAlignment = Alignment.TopCenter) {
                ProtoCard(spacing = 8.dp) {
                    Text(error, style = Type.small, color = c.textDim)
                    AppButton(stringResource(R.string.action_retry), onRetry, Modifier.fillMaxWidth().testTag("autoeq_retry"), primary = true)
                }
            }
        }
        isMyFilter && results.isEmpty() && !showDefault -> {
            Box(contentAreaModifier, contentAlignment = Alignment.TopCenter) {
                ProtoCard(spacing = 8.dp) {
                    Text(stringResource(R.string.autoeq_my_empty), style = Type.small, color = c.textDim)
                    AppButton(
                        stringResource(R.string.autoeq_search_in_all),
                        onClick = { userPickedFilter = true; sourceFilter = null },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        else -> {
            LazyColumn(
                state = listState,
                modifier = if (fillRemainingHeight) {
                    Modifier.fillMaxWidth().weight(1f).testTag("autoeq_results")
                } else {
                    Modifier.fillMaxWidth().heightIn(max = 340.dp).testTag("autoeq_results")
                },
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                if (showDefault) {
                    item(key = "__default_flat__") {
                        DefaultHeadphoneRow(
                            option = defaultOption,
                            onClick = { keyboard?.hide(); defaultOption.onSelect() },
                        )
                    }
                }
                items(results, key = { it.relativeDir }) { entry ->
                    if (isMyFilter && onRemoveMy != null) {
                        SwipeableMyHeadphoneRow(
                            entry = entry,
                            note = myNotesByDir[entry.relativeDir].orEmpty(),
                            onPick = { keyboard?.hide(); onPick(entry) },
                            onRemove = { onRemoveMy(entry) },
                        )
                    } else {
                        HeadphoneResultRow(
                            entry = entry,
                            note = null,
                            onClick = { keyboard?.hide(); onPick(entry) },
                        )
                    }
                }
                if (isMyFilter && results.isEmpty()) {
                    item(key = "my_empty_card") {
                        ProtoCard(spacing = 8.dp) {
                            Text(stringResource(R.string.autoeq_my_empty), style = Type.small, color = c.textDim)
                            AppButton(
                                stringResource(R.string.autoeq_search_in_all),
                                onClick = { userPickedFilter = true; sourceFilter = null },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
                if (isMyFilter && myLimited && onUpgradePro != null) {
                    item(key = "pro_my_limit") {
                        val shape = RoundedCornerShape(Radii.M)
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .clip(shape)
                                .background(c.accent.copy(alpha = 0.10f))
                                .border(1.dp, c.accent.copy(alpha = 0.5f), shape)
                                .clickable(role = Role.Button) { haptics.tap(); onUpgradePro() }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .testTag("pro_my_limit_card"),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(stringResource(R.string.pro_my_limit_title), style = Type.small, color = c.accent)
                            Text(stringResource(R.string.pro_my_limit_detail), style = Type.small, color = c.textDim)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DefaultHeadphoneRow(option: DefaultHeadphoneOption, onClick: () -> Unit) {
    val c = pal
    val haptics = LocalHaptics.current
    val shape = RoundedCornerShape(Radii.M)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (option.selected) c.accent.copy(alpha = 0.12f) else c.surface2)
            .border(1.dp, if (option.selected) c.accent else c.grid, shape)
            .clickable(role = Role.Button) { haptics.tap(); onClick() }
            .padding(horizontal = 12.dp, vertical = 9.dp)
            .testTag("headphones_default_option"),
        verticalArrangement = Arrangement.spacedBy(1.dp),
    ) {
        Text(option.title, style = Type.segment, color = if (option.selected) c.accent else c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(option.detail, style = Type.small, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun HeadphoneResultRow(entry: AutoEqCatalog.Entry, note: String?, onClick: () -> Unit) {
    val c = pal
    val haptics = LocalHaptics.current
    val shape = RoundedCornerShape(Radii.M)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(c.surface2)
            .border(1.dp, c.grid, shape)
            .clickable(role = Role.Button) { haptics.tap(); onClick() }
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(1.dp),
    ) {
        Text(entry.name, style = Type.segment, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
        val detail = if (!note.isNullOrBlank()) "$note · ${entry.subtitle}" else entry.subtitle
        Text(detail, style = Type.small, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun SwipeableMyHeadphoneRow(
    entry: AutoEqCatalog.Entry,
    note: String,
    onPick: () -> Unit,
    onRemove: () -> Unit,
) {
    val c = pal
    val haptics = LocalHaptics.current
    val scope = rememberCoroutineScope()
    val shape = RoundedCornerShape(Radii.M)
    var offsetPx by remember(entry.relativeDir) { mutableFloatStateOf(0f) }
    val anim = remember(entry.relativeDir) { Animatable(0f) }
    val removeNow = rememberUpdatedState(onRemove)

    Box(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(c.accent.copy(alpha = 0.2f))
            .border(1.dp, c.grid, shape)
            .pointerInput(entry.relativeDir) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    var totalX = 0f
                    var totalY = 0f
                    var dragging = false
                    while (true) {
                        val ev = awaitPointerEvent()
                        val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                        if (ch.changedToUp() || !ch.pressed) break
                        val d = ch.positionChange()
                        totalX += d.x
                        totalY += d.y
                        if (!dragging) {
                            if (abs(totalY) > viewConfiguration.touchSlop && abs(totalY) > abs(totalX)) break
                            if (abs(totalX) > viewConfiguration.touchSlop && totalX < 0f) dragging = true
                        }
                        if (dragging) {
                            ch.consume()
                            offsetPx = totalX.coerceIn(-size.width.toFloat(), 0f)
                        }
                    }
                    if (dragging) {
                        if (offsetPx < -size.width * 0.35f) {
                            haptics.commit()
                            removeNow.value()
                        } else {
                            scope.launch {
                                anim.snapTo(offsetPx)
                                anim.animateTo(0f, tween(160))
                                offsetPx = anim.value
                            }
                        }
                    }
                }
            }
            .testTag("my_row_${entry.relativeDir}"),
    ) {
        Box(
            Modifier.align(Alignment.CenterEnd).fillMaxHeight().padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Icon(MaterialIcons.Outlined.Delete, contentDescription = stringResource(R.string.autoeq_my_remove_description), tint = c.accent, modifier = Modifier.size(18.dp))
        }
        Column(
            Modifier
                .offset { IntOffset(offsetPx.roundToInt(), 0) }
                .fillMaxWidth()
                .background(c.surface2)
                .clickable(role = Role.Button) { haptics.tap(); onPick() }
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Text(entry.name, style = Type.segment, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val detail = if (note.isNotBlank()) "$note · ${entry.subtitle}" else entry.subtitle
            Text(detail, style = Type.small, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
