package io.github.tom3k5.headphonesshapepeq.ui.library

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import io.github.tom3k5.headphonesshapepeq.BuildConfig
import io.github.tom3k5.headphonesshapepeq.R
import io.github.tom3k5.headphonesshapepeq.core.Profile
import io.github.tom3k5.headphonesshapepeq.core.ShelfForm
import io.github.tom3k5.headphonesshapepeq.model.AppModel
import io.github.tom3k5.headphonesshapepeq.model.Sender
import io.github.tom3k5.headphonesshapepeq.ui.AppButton
import io.github.tom3k5.headphonesshapepeq.ui.DeviceStatus
import io.github.tom3k5.headphonesshapepeq.ui.Grid
import io.github.tom3k5.headphonesshapepeq.ui.HapticsRow
import io.github.tom3k5.headphonesshapepeq.ui.Lift
import io.github.tom3k5.headphonesshapepeq.ui.ProtoCard
import io.github.tom3k5.headphonesshapepeq.ui.Radii
import io.github.tom3k5.headphonesshapepeq.ui.ResponseThumb
import io.github.tom3k5.headphonesshapepeq.ui.SupportCoffeeCard
import io.github.tom3k5.headphonesshapepeq.ui.TabHeader
import io.github.tom3k5.headphonesshapepeq.ui.Type
import io.github.tom3k5.headphonesshapepeq.ui.UiText
import io.github.tom3k5.headphonesshapepeq.ui.UsbAttachRow
import io.github.tom3k5.headphonesshapepeq.ui.appVersionLabel
import io.github.tom3k5.headphonesshapepeq.ui.rememberOptionWidth
import io.github.tom3k5.headphonesshapepeq.ui.kit.DongleIcon
import io.github.tom3k5.headphonesshapepeq.ui.kit.LocalHaptics
import io.github.tom3k5.headphonesshapepeq.ui.kit.LocalPagerLock
import io.github.tom3k5.headphonesshapepeq.ui.kit.MaterialIcons
import io.github.tom3k5.headphonesshapepeq.ui.kit.ProfileIcons
import io.github.tom3k5.headphonesshapepeq.ui.kit.SwipeFeel
import io.github.tom3k5.headphonesshapepeq.ui.kit.holdsPager
import io.github.tom3k5.headphonesshapepeq.ui.kit.layoutSign
import io.github.tom3k5.headphonesshapepeq.ui.layout.LocalAdaptiveMetrics
import io.github.tom3k5.headphonesshapepeq.ui.lift
import io.github.tom3k5.headphonesshapepeq.ui.pal
import io.github.tom3k5.headphonesshapepeq.ui.simplifiedNote
import io.github.tom3k5.headphonesshapepeq.usb.DacChecks
import io.github.tom3k5.headphonesshapepeq.usb.DeviceController
import io.github.tom3k5.headphonesshapepeq.usb.DeviceReport
import io.github.tom3k5.headphonesshapepeq.usb.Link
import io.github.tom3k5.headphonesshapepeq.usb.TestWatch
import io.github.tom3k5.headphonesshapepeq.usb.UnknownDac
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/** What the Profiles screen asks of the app shell. */
interface LibraryActions {
    fun choose(p: Profile)
    fun edit(id: String)
    fun newProfile()
    fun syncAll()
    fun archive(p: Profile)
    fun restore(p: Profile)
    fun restoreSent(p: Profile): Boolean
    fun overwriteSent(p: Profile): Boolean
    fun saveEdited(p: Profile)
    fun delete(p: Profile)
    fun service()
    fun licences()
    fun upgradePro() {}
    fun backup()
    fun report(dac: UnknownDac)
    fun notice(text: UiText)
}

/** A swipe-revealed action behind a profile row. */
class RowAction(@StringRes val labelRes: Int, val tag: String, val icon: ImageVector, @StringRes val descriptionRes: Int, val run: () -> Unit)

private enum class SwipeSide { NONE, LEFT, RIGHT }

private val ROW_H = 64.dp
private val ACTION_W = 76.dp

/**
 * Clean-slate Profiles screen (Material 3 List-Detail) matching `compact_profile_default.png` and
 * `expanded_profile_list_detail.png` 1:1:
 * - Compact: Action bar (`+ NEW PROFILE`, `BACKUP`, `⇅`/`DONE`), grouped swipeable profile cards (L/P actions + `⋯` edit),
 *   collapsible opaque Archive, bordered `AppSettingsCard` (`UsbAttachRow` + `HapticsRow`), side-by-side `PRO LIFETIME` + `ABOUT`.
 * - Medium / Expanded: M3 List-Detail (`Arrangement.Top` list left + persistent `ProfileDetailPane` right with full action parity).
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
    reorder: Boolean = false,
    onReorder: (Boolean) -> Unit = {},
    unknown: List<UnknownDac> = emptyList(),
    primaryUnknown: UnknownDac? = null,
    unknownAlways: Boolean = false,
    showProRow: Boolean = false,
    isPro: Boolean = true,
) {
    val c = pal
    val metrics = LocalAdaptiveMetrics.current
    val listState = rememberLazyListState()
    var openId by remember { mutableStateOf<String?>(null) }
    var openSide by remember { mutableStateOf(SwipeSide.NONE) }
    var inspectedId by remember(model.currentId) { mutableStateOf(model.currentId) }

    LaunchedEffect(listState.isScrollInProgress, reorder, visible) {
        if (listState.isScrollInProgress || reorder || !visible) {
            openId = null
            openSide = SwipeSide.NONE
        }
    }

    val active = model.active
    val archived = model.archived
    val onDac = sender.savedOnDacIds
    val archBg = lerp(c.bg, c.surface, 0.72f)
    val shelfForm = model.protocol.shelfForm

    val listPane: @Composable (Modifier) -> Unit = { mod ->
        LazyColumn(
            state = listState,
            modifier = mod.testTag("library_list"),
            contentPadding = PaddingValues(
                top = if (metrics.isTwoPane) 0.dp else top,
                bottom = bottom + 12.dp,
                start = if (metrics.isTwoPane) 0.dp else metrics.outerMargin,
                end = if (metrics.isTwoPane) 0.dp else metrics.outerMargin,
            ),
            verticalArrangement = Arrangement.spacedBy(Grid.GAP),
        ) {
            if (!metrics.isTwoPane) {
                item(key = "header") {
                    LibraryHeader(model, device, onDac, actions, reorder, primaryUnknown, unknownAlways)
                }
            }

            item(key = "actions_bar") {
                LibraryActionBar(
                    reorder = reorder,
                    canReorder = active.size >= 2,
                    onNew = actions::newProfile,
                    onBackup = actions::backup,
                    onToggleReorder = { onReorder(!reorder) },
                )
            }

            // Unknown / Test USB DAC banner cards
            TestWatch.cards.forEach { card ->
                item(key = "test_${card.vid}_${card.pid}_${card.name}") {
                    TestCard(card, actions::notice)
                }
            }
            if (device.link == Link.NO_DAC || unknownAlways) {
                unknown.filter { it.likelyEq || DacChecks.of(it).restoreOwed }.forEach { d ->
                    item(key = "unknown_${d.vid}_${d.pid}_${d.name}") {
                        ReportCard(d, DacChecks.of(d).restoreOwed) { actions.report(d) }
                    }
                }
            }

            // Active profiles list
            if (active.isNotEmpty()) {
                itemsIndexed(active, key = { _, p -> p.id }) { idx, p ->
                    val isCurrent = p.id == model.currentId
                    val isInspected = metrics.isTwoPane && p.id == (inspectedId ?: model.currentId)
                    val isOnDac = p.id in onDac
                    val edited = model.canRevertToSent(p)
                    val savedBands = model.savedBands(p)
                    val simplified = if (isOnDac) simplifiedNote(sender.simplifiedOnDac(model.savedProfile(p))) else null

                    val rightActions = listOf(
                        RowAction(R.string.library_action_archive, "archive", MaterialIcons.Outlined.Archive, R.string.library_action_archive_description) { actions.archive(p) },
                        RowAction(R.string.library_action_delete, "delete", MaterialIcons.Outlined.Delete, R.string.library_action_delete_description) { actions.delete(p) },
                    )
                    val leftActions = listOf(
                        RowAction(R.string.library_action_save, "save", MaterialIcons.Outlined.Save, R.string.library_action_save_description) { actions.saveEdited(p) },
                        RowAction(R.string.library_action_restore, "restore", MaterialIcons.AutoMirrored.Rounded.Undo, R.string.library_action_restore_description) { actions.restoreSent(p) },
                    )

                    ProfileSwipeCard(
                        profile = p,
                        savedBands = savedBands,
                        shelfForm = shelfForm,
                        current = isCurrent,
                        inspected = isInspected,
                        onDac = isOnDac,
                        onDacNote = simplified,
                        edited = edited,
                        dim = false,
                        surface = c.surface,
                        reorder = reorder,
                        canMoveUp = idx > 0,
                        canMoveDown = idx < active.lastIndex,
                        onMoveUp = { model.moveActive(p.id, idx - 1) },
                        onMoveDown = { model.moveActive(p.id, idx + 1) },
                        rightActions = rightActions,
                        leftActions = leftActions,
                        open = if (openId == p.id) openSide else SwipeSide.NONE,
                        onOpenChange = { side ->
                            if (side == SwipeSide.NONE) {
                                if (openId == p.id) { openId = null; openSide = SwipeSide.NONE }
                            } else {
                                openId = p.id; openSide = side
                            }
                        },
                        onTap = {
                            if (metrics.isTwoPane) {
                                inspectedId = p.id
                            } else {
                                actions.choose(p)
                            }
                        },
                        onLongClick = { actions.edit(p.id) },
                        onEditClick = { actions.edit(p.id) },
                    )
                }
            }

            // Collapsible Archive section
            if (archived.isNotEmpty() && !reorder) {
                item(key = "archive_header") {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(Radii.S))
                            .clickable(role = Role.Button) { onArchiveOpen(!archiveOpen) }
                            .padding(horizontal = 4.dp, vertical = 6.dp)
                            .testTag("archive_toggle"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            "${stringResource(R.string.library_archive_header)} · ${archived.size}",
                            style = Type.paramLabel,
                            color = c.textDim,
                        )
                        Icon(
                            if (archiveOpen) MaterialIcons.Rounded.ExpandLess else MaterialIcons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = c.textDim,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                if (archiveOpen) {
                    itemsIndexed(archived, key = { _, p -> "arch_${p.id}" }) { _, p ->
                        val isInspected = metrics.isTwoPane && p.id == inspectedId
                        val rightActions = listOf(
                            RowAction(R.string.library_action_unarchive, "unarchive", MaterialIcons.Outlined.Unarchive, R.string.library_action_unarchive_description) { actions.restore(p) },
                            RowAction(R.string.library_action_delete, "delete", MaterialIcons.Outlined.Delete, R.string.library_action_delete_description) { actions.delete(p) },
                        )
                        ProfileSwipeCard(
                            profile = p,
                            savedBands = model.savedBands(p),
                            shelfForm = shelfForm,
                            current = p.id == model.currentId,
                            inspected = isInspected,
                            onDac = p.id in onDac,
                            onDacNote = null,
                            edited = model.canRevertToSent(p),
                            dim = true,
                            surface = archBg,
                            reorder = false,
                            canMoveUp = false,
                            canMoveDown = false,
                            onMoveUp = {},
                            onMoveDown = {},
                            rightActions = rightActions,
                            leftActions = emptyList(),
                            open = if (openId == p.id) openSide else SwipeSide.NONE,
                            onOpenChange = { side ->
                                if (side == SwipeSide.NONE) {
                                    if (openId == p.id) { openId = null; openSide = SwipeSide.NONE }
                                } else {
                                    openId = p.id; openSide = side
                                }
                            },
                            onTap = {
                                if (metrics.isTwoPane) inspectedId = p.id else actions.edit(p.id)
                            },
                            onLongClick = { actions.edit(p.id) },
                            onEditClick = { actions.edit(p.id) },
                        )
                    }
                }
            }

            if (!metrics.isTwoPane && !reorder) {
                item(key = "app_settings") {
                    AppSettingsCard()
                }
                item(key = "pro_about_row") {
                    ProAndAboutRow(
                        showProRow = showProRow,
                        isPro = isPro,
                        onUpgradePro = actions::upgradePro,
                        onLicences = actions::licences,
                    )
                }
                if (!showProRow && !BuildConfig.IS_PLAY_DISTRIBUTION) {
                    item(key = "support_coffee") {
                        SupportCoffeeCard(
                            onOpenFailed = { url -> actions.notice(UiText.res(R.string.support_open_failed, url)) },
                        )
                    }
                }
            }
        }
    }

    if (metrics.isTwoPane) {
        val inspected = model.byId(inspectedId) ?: model.current ?: active.firstOrNull() ?: archived.firstOrNull()
        Column(
            Modifier
                .fillMaxSize()
                .padding(top = top)
                .padding(horizontal = metrics.outerMargin),
            verticalArrangement = Arrangement.spacedBy(Grid.GAP),
        ) {
            LibraryHeader(model, device, onDac, actions, reorder, primaryUnknown, unknownAlways)
            Row(
                Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.spacedBy(metrics.paneGap),
            ) {
                listPane(Modifier.width(metrics.listPaneWidth).fillMaxHeight())
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = bottom + 12.dp),
                    verticalArrangement = Arrangement.spacedBy(Grid.GAP),
                ) {
                    if (inspected != null) {
                        ProfileDetailPane(
                            profile = inspected,
                            savedBands = model.savedBands(inspected),
                            shelfForm = shelfForm,
                            onDac = inspected.id in onDac,
                            edited = model.canRevertToSent(inspected),
                            actions = actions,
                        )
                    }
                    AppSettingsCard()
                    ProAndAboutRow(
                        showProRow = showProRow,
                        isPro = isPro,
                        onUpgradePro = actions::upgradePro,
                        onLicences = actions::licences,
                    )
                    if (!showProRow && !BuildConfig.IS_PLAY_DISTRIBUTION) {
                        SupportCoffeeCard(
                            onOpenFailed = { url -> actions.notice(UiText.res(R.string.support_open_failed, url)) },
                        )
                    }
                }
            }
        }
    } else {
        listPane(Modifier.fillMaxSize())
    }
}

@Composable
private fun LibraryHeader(
    model: AppModel,
    device: DeviceController,
    onDac: Set<String>,
    actions: LibraryActions,
    reorder: Boolean,
    unknown: UnknownDac?,
    unknownAlways: Boolean,
) {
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
            val profileName = if (onDac.isEmpty()) null else device.fosiUserSlotName
                ?: (model.current?.takeIf { it.id in onDac } ?: model.profiles.firstOrNull { it.id in onDac })?.name
            val onDacWord = stringResource(R.string.library_on_dac)
            val profilePart = profileName?.let { stringResource(R.string.library_header_on_dac, it, onDacWord) }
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
            subtitle = AnnotatedString(pluralStringResource(R.plurals.library_offline_profiles, model.profiles.size, model.profiles.size))
            subtitleTag = null
        }
    }
    TabHeader(
        title = stringResource(R.string.page_library),
        subtitle = subtitle,
        subtitleTag = subtitleTag,
        subtitleColor = if (reorder) c.accent else c.textDim,
        trailing = {
            DeviceStatus(device, actions::service, unknown = unknown, onReport = actions::report, unknownAlways = unknownAlways)
        },
    )
}

@Composable
private fun LibraryActionBar(
    reorder: Boolean,
    canReorder: Boolean,
    onNew: () -> Unit,
    onBackup: () -> Unit,
    onToggleReorder: () -> Unit,
) {
    val c = pal
    val haptics = LocalHaptics.current
    Row(
        Modifier.fillMaxWidth().testTag("library_action_bar"),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (!reorder) {
            AppButton(
                text = "+ ${stringResource(R.string.library_new_profile)}",
                onClick = onNew,
                primary = true,
                modifier = Modifier.weight(1f).testTag("empty_slot"),
            )
            AppButton(
                text = stringResource(R.string.library_backup_short),
                onClick = onBackup,
                primary = false,
                modifier = Modifier.testTag("library_backup_button"),
            )
        } else {
            AppButton(
                text = stringResource(R.string.library_reorder_done),
                onClick = onToggleReorder,
                primary = true,
                modifier = Modifier.weight(1f).testTag("reorder_done"),
            )
        }
        if (canReorder && !reorder) {
            val shape = RoundedCornerShape(Radii.M)
            Box(
                Modifier
                    .size(Grid.ACTION_H)
                    .lift(shape, Lift.RAISED)
                    .clip(shape)
                    .background(c.surface2)
                    .border(1.dp, c.grid, shape)
                    .clickable(role = Role.Button) { haptics.tap(); onToggleReorder() }
                    .testTag("library_reorder"),
                contentAlignment = Alignment.Center,
            ) {
                Icon(MaterialIcons.Rounded.SwapVert, contentDescription = stringResource(R.string.library_reorder_short), tint = c.text, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ProfileSwipeCard(
    profile: Profile,
    savedBands: List<io.github.tom3k5.headphonesshapepeq.core.Band>,
    shelfForm: ShelfForm,
    current: Boolean,
    inspected: Boolean,
    onDac: Boolean,
    onDacNote: String?,
    edited: Boolean,
    dim: Boolean,
    surface: Color,
    reorder: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    rightActions: List<RowAction>,
    leftActions: List<RowAction>,
    open: SwipeSide,
    onOpenChange: (SwipeSide) -> Unit,
    onTap: () -> Unit,
    onLongClick: () -> Unit,
    onEditClick: () -> Unit,
) {
    val c = pal
    val haptics = LocalHaptics.current
    val pagerLock = LocalPagerLock.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val sign = layoutSign()
    val shape = RoundedCornerShape(Radii.L)
    val rightRevealPx = with(density) { (ACTION_W * rightActions.size).toPx() }
    val leftRevealPx = with(density) { (ACTION_W * leftActions.size).toPx() }

    var offsetPx by remember(profile.id) { mutableFloatStateOf(0f) }
    val anim = remember(profile.id) { Animatable(0f) }
    val openNow = rememberUpdatedState(open)
    val onOpenNow = rememberUpdatedState(onOpenChange)
    val rightNow = rememberUpdatedState(rightActions)
    val leftNow = rememberUpdatedState(leftActions)

    LaunchedEffect(open, rightRevealPx, leftRevealPx) {
        val target = when (open) {
            SwipeSide.RIGHT -> -rightRevealPx
            SwipeSide.LEFT -> leftRevealPx
            SwipeSide.NONE -> 0f
        }
        anim.snapTo(offsetPx)
        anim.animateTo(target, tween(180))
        offsetPx = anim.value
    }

    val moveUpLabel = stringResource(R.string.library_move_up)
    val moveDownLabel = stringResource(R.string.library_move_down)
    val allActions = rightActions + leftActions
    val actionDescs = allActions.map { stringResource(it.descriptionRes) }

    Box(
        Modifier
            .fillMaxWidth()
            .height(ROW_H)
            .lift(shape, Lift.CARD)
            .clip(shape)
            .background(c.sunken)
            .border(1.dp, if (inspected || current) c.accent.copy(alpha = 0.45f) else c.grid, shape)
            .then(
                if (reorder) Modifier
                else Modifier
                    .holdsPager(pagerLock)
                    .pointerInput(profile.id, rightRevealPx, leftRevealPx, sign) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            var totalX = 0f
                            var totalY = 0f
                            var dragging = false
                            val startOffset = offsetPx
                            val tension = SwipeFeel(haptics)
                            while (true) {
                                val ev = awaitPointerEvent()
                                val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                if (ch.changedToUp() || !ch.pressed) break
                                val d = ch.positionChange()
                                totalX += d.x * sign
                                totalY += d.y
                                if (!dragging) {
                                    if (abs(totalY) > viewConfiguration.touchSlop && abs(totalY) > abs(totalX)) break
                                    if (abs(totalX) > viewConfiguration.touchSlop) {
                                        dragging = true
                                        tension.start(abs(startOffset))
                                    }
                                }
                                if (dragging) {
                                    ch.consume()
                                    val minX = if (rightNow.value.isNotEmpty()) -size.width * 0.65f else 0f
                                    val maxX = if (leftNow.value.isNotEmpty()) size.width * 0.65f else 0f
                                    offsetPx = (startOffset + totalX).coerceIn(minX, maxX)
                                }
                            }
                            if (dragging) {
                                val fullPx = (size.width * 0.55f).coerceAtLeast(rightRevealPx + 40f)
                                when {
                                    offsetPx < -fullPx && rightNow.value.isNotEmpty() -> {
                                        haptics.commit()
                                        onOpenNow.value(SwipeSide.NONE)
                                        offsetPx = 0f
                                        rightNow.value.first().run()
                                    }
                                    offsetPx > fullPx && leftNow.value.isNotEmpty() -> {
                                        haptics.commit()
                                        onOpenNow.value(SwipeSide.NONE)
                                        offsetPx = 0f
                                        leftNow.value.first().run()
                                    }
                                    offsetPx < -rightRevealPx * 0.4f && rightNow.value.isNotEmpty() -> {
                                        onOpenNow.value(SwipeSide.RIGHT)
                                        scope.launch {
                                            anim.snapTo(offsetPx)
                                            anim.animateTo(-rightRevealPx, tween(160))
                                            offsetPx = anim.value
                                        }
                                    }
                                    offsetPx > leftRevealPx * 0.4f && leftNow.value.isNotEmpty() -> {
                                        onOpenNow.value(SwipeSide.LEFT)
                                        scope.launch {
                                            anim.snapTo(offsetPx)
                                            anim.animateTo(leftRevealPx, tween(160))
                                            offsetPx = anim.value
                                        }
                                    }
                                    else -> {
                                        onOpenNow.value(SwipeSide.NONE)
                                        scope.launch {
                                            anim.snapTo(offsetPx)
                                            anim.animateTo(0f, tween(160))
                                            offsetPx = anim.value
                                        }
                                    }
                                }
                            }
                        }
                    },
            )
            .semantics(mergeDescendants = true) {
                selected = current
                customActions = buildList {
                    if (canMoveUp) add(CustomAccessibilityAction(moveUpLabel) { onMoveUp(); true })
                    if (canMoveDown) add(CustomAccessibilityAction(moveDownLabel) { onMoveDown(); true })
                    if (!reorder) {
                        allActions.forEachIndexed { i, act ->
                            add(CustomAccessibilityAction(actionDescs[i]) { act.run(); true })
                        }
                    }
                }
            }
            .testTag("row_${profile.name}"),
    ) {
        // Left swipe-revealed strip (SAVE / RESTORE)
        if (leftActions.isNotEmpty() && offsetPx > 1f) {
            Row(Modifier.align(Alignment.CenterStart).fillMaxHeight()) {
                leftActions.forEach { act ->
                    SwipeActionPill(act, isAccent = act.tag == "save") {
                        onOpenChange(SwipeSide.NONE)
                        offsetPx = 0f
                        act.run()
                    }
                }
            }
        }
        // Right swipe-revealed strip (ARCHIVE / DELETE)
        if (rightActions.isNotEmpty() && offsetPx < -1f) {
            Row(Modifier.align(Alignment.CenterEnd).fillMaxHeight()) {
                rightActions.forEach { act ->
                    SwipeActionPill(act, isAccent = act.tag == "delete") {
                        onOpenChange(SwipeSide.NONE)
                        offsetPx = 0f
                        act.run()
                    }
                }
            }
        }

        // Foreground card row
        val edgePx = with(density) { 3.dp.toPx() }
        val rtl = sign < 0f
        Row(
            Modifier
                .offset { IntOffset((offsetPx * sign).roundToInt(), 0) }
                .fillMaxSize()
                .background(surface)
                .drawBehind {
                    if (current) {
                        drawRect(c.accent, Offset(if (rtl) size.width - edgePx else 0f, 0f), Size(edgePx, size.height))
                    }
                }
                .combinedClickable(
                    enabled = !reorder,
                    role = Role.Button,
                    onClick = {
                        if (openNow.value != SwipeSide.NONE) {
                            onOpenChange(SwipeSide.NONE)
                        } else {
                            haptics.tap()
                            onTap()
                        }
                    },
                    onLongClick = { haptics.longPress(); onLongClick() },
                )
                .padding(horizontal = 12.dp)
                .testTag("profile_card"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Left icon badge
            Box(
                Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(Radii.S))
                    .background(c.surface2)
                    .border(1.dp, c.grid, RoundedCornerShape(Radii.S)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    ProfileIcons.of(profile.icon),
                    contentDescription = null,
                    tint = if (current) c.accent else c.textDim,
                    modifier = Modifier.size(20.dp),
                )
            }

            // Title + ON DAC / edited badge + subtitle
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = profile.name,
                        style = Type.rowName,
                        color = if (dim) c.textDim else c.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (onDac) {
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(c.accent.copy(alpha = 0.16f))
                                .padding(horizontal = 6.dp, vertical = 1.dp)
                                .testTag("row_${profile.name}_ondac"),
                        ) {
                            Text(
                                text = onDacNote?.let { "${stringResource(R.string.library_on_dac)} · $it" } ?: stringResource(R.string.library_on_dac),
                                style = Type.small,
                                color = c.accent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    } else if (edited) {
                        Box(Modifier.size(6.dp).clip(CircleShape).background(c.accent).testTag("row_${profile.name}_edited"))
                    }
                }
                if (profile.subtitle.isNotEmpty()) {
                    Text(
                        text = profile.subtitle,
                        style = Type.small,
                        color = if (dim) c.textMute else c.textDim,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Right miniature curve + reorder arrows or quick-edit `⋯`
            if (reorder) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(
                        Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(Radii.S))
                            .background(c.surface2)
                            .clickable(enabled = canMoveUp) { haptics.tap(); onMoveUp() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(MaterialIcons.Rounded.ExpandLess, contentDescription = moveUpLabel, tint = if (canMoveUp) c.text else c.textMute, modifier = Modifier.size(18.dp))
                    }
                    Box(
                        Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(Radii.S))
                            .background(c.surface2)
                            .clickable(enabled = canMoveDown) { haptics.tap(); onMoveDown() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(MaterialIcons.Rounded.ExpandMore, contentDescription = moveDownLabel, tint = if (canMoveDown) c.text else c.textMute, modifier = Modifier.size(18.dp))
                    }
                }
            } else {
                ResponseThumb(
                    bands = savedBands,
                    form = shelfForm,
                    color = if (current) c.accent else if (dim) c.textMute else c.textDim,
                    modifier = Modifier.size(56.dp, 24.dp),
                )
                Box(
                    Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(Radii.S))
                        .clickable(role = Role.Button) { haptics.tap(); onEditClick() }
                        .testTag("row_${profile.name}_more"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(MaterialIcons.Outlined.Edit, contentDescription = stringResource(R.string.library_action_edit_description), tint = c.textDim, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun SwipeActionPill(action: RowAction, isAccent: Boolean, onClick: () -> Unit) {
    val c = pal
    val haptics = LocalHaptics.current
    Column(
        Modifier
            .width(ACTION_W)
            .fillMaxHeight()
            .background(if (isAccent) c.accent.copy(alpha = 0.18f) else c.surface2)
            .clickable(role = Role.Button) { haptics.tap(); onClick() }
            .padding(horizontal = 4.dp)
            .testTag("swipe_${action.tag}"),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(action.icon, contentDescription = null, tint = if (isAccent) c.accent else c.text, modifier = Modifier.size(18.dp))
        Spacer(Modifier.height(2.dp))
        Text(stringResource(action.labelRes), style = Type.small, color = if (isAccent) c.accent else c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun ProfileDetailPane(
    profile: Profile,
    savedBands: List<io.github.tom3k5.headphonesshapepeq.core.Band>,
    shelfForm: ShelfForm,
    onDac: Boolean,
    edited: Boolean,
    actions: LibraryActions,
) {
    val c = pal
    ProtoCard(modifier = Modifier.testTag("profile_detail_pane"), spacing = 10.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(Radii.M))
                    .background(c.surface2)
                    .border(1.dp, c.grid, RoundedCornerShape(Radii.M)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(ProfileIcons.of(profile.icon), contentDescription = null, tint = c.accent, modifier = Modifier.size(22.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(profile.name, style = Type.rowName, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (profile.subtitle.isNotEmpty()) {
                    Text(profile.subtitle, style = Type.small, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            if (onDac) {
                Box(Modifier.clip(RoundedCornerShape(6.dp)).background(c.accent.copy(alpha = 0.16f)).padding(horizontal = 8.dp, vertical = 3.dp)) {
                    Text(stringResource(R.string.library_on_dac), style = Type.small, color = c.accent)
                }
            }
        }

        Box(
            Modifier
                .fillMaxWidth()
                .height(76.dp)
                .clip(RoundedCornerShape(Radii.M))
                .background(c.sunken)
                .border(1.dp, c.grid, RoundedCornerShape(Radii.M))
                .padding(12.dp),
            contentAlignment = Alignment.Center,
        ) {
            ResponseThumb(savedBands, shelfForm, c.accent, Modifier.fillMaxSize())
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AppButton(stringResource(R.string.library_detail_open_eq), { actions.choose(profile) }, Modifier.weight(1f), primary = true)
            AppButton(stringResource(R.string.library_detail_edit_export), { actions.edit(profile.id) }, Modifier.weight(1f))
        }
        if (edited) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppButton(stringResource(R.string.library_action_save), { actions.saveEdited(profile) }, Modifier.weight(1f))
                AppButton(stringResource(R.string.library_action_restore), { actions.restoreSent(profile) }, Modifier.weight(1f))
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (profile.archived) {
                AppButton(stringResource(R.string.library_action_unarchive), { actions.restore(profile) }, Modifier.weight(1f))
            } else {
                AppButton(stringResource(R.string.library_action_archive), { actions.archive(profile) }, Modifier.weight(1f))
            }
            AppButton(stringResource(R.string.library_action_delete), { actions.delete(profile) }, Modifier.weight(1f))
        }
    }
}

@Composable
private fun AppSettingsCard() {
    val c = pal
    val optionW = rememberOptionWidth()
    ProtoCard(modifier = Modifier.testTag("app_settings_card"), paddingHorizontal = 12.dp, paddingVertical = 10.dp, spacing = 10.dp) {
        UsbAttachRow(optionW)
        Box(Modifier.fillMaxWidth().height(1.dp).background(c.grid))
        HapticsRow(optionW)
    }
}

@Composable
private fun ProAndAboutRow(
    showProRow: Boolean,
    isPro: Boolean,
    onUpgradePro: () -> Unit,
    onLicences: () -> Unit,
) {
    val c = pal
    val haptics = LocalHaptics.current
    val shape = RoundedCornerShape(Radii.M)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (showProRow) {
            val proTint = if (isPro) c.ok else c.accent
            Box(
                Modifier
                    .weight(1.25f)
                    .height(Grid.ACTION_H)
                    .clip(shape)
                    .background(proTint.copy(alpha = 0.12f))
                    .border(1.dp, proTint.copy(alpha = 0.55f), shape)
                    .clickable(role = Role.Button) { haptics.tap(); onUpgradePro() }
                    .padding(horizontal = 10.dp)
                    .testTag("library_pro_row"),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(if (isPro) R.string.pro_status_active else R.string.pro_unlock_cta),
                    style = Type.small,
                    color = proTint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Box(
            Modifier
                .weight(1f)
                .height(Grid.ACTION_H)
                .clip(shape)
                .background(c.surface)
                .border(1.dp, c.grid, shape)
                .clickable(role = Role.Button) { haptics.tap(); onLicences() }
                .padding(horizontal = 10.dp)
                .testTag("library_about"),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "${stringResource(R.string.library_about).substringBefore(" ·")} · $appVersionLabel",
                style = Type.small,
                color = c.textDim,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ReportCard(d: UnknownDac, owed: Boolean, onClick: () -> Unit) {
    val c = pal
    val haptics = LocalHaptics.current
    val rejected = !owed && d.rejection(LocalContext.current) != null
    val title = (d.name?.takeIf { it.isNotBlank() } ?: DeviceReport.fallbackName(d)).uppercase()
    val shape = RoundedCornerShape(Radii.L)
    Row(
        Modifier
            .fillMaxWidth()
            .height(ROW_H)
            .lift(shape, Lift.CARD)
            .clip(shape)
            .background(c.surface)
            .border(1.dp, c.accent.copy(alpha = 0.5f), shape)
            .clickable(role = Role.Button) { haptics.tap(); onClick() }
            .padding(horizontal = 14.dp)
            .testTag("report_card"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(DongleIcon, contentDescription = null, tint = c.accent, modifier = Modifier.size(22.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = Type.rowName, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                stringResource(if (owed) R.string.report_card_owed else if (rejected) R.string.rejected_title else R.string.report_card_status),
                style = Type.small,
                color = c.textDim,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (!rejected) {
            Text(stringResource(if (owed) R.string.report_card_restore else R.string.report_card_action), style = Type.small, color = c.accent)
        }
    }
}

@Composable
private fun TestCard(card: TestWatch.Card, onNotice: (UiText) -> Unit) {
    val c = pal
    val context = LocalContext.current
    val haptics = LocalHaptics.current
    val shape = RoundedCornerShape(Radii.L)
    Row(
        Modifier
            .fillMaxWidth()
            .height(ROW_H)
            .lift(shape, Lift.CARD)
            .clip(shape)
            .background(c.surface)
            .border(1.dp, c.accent.copy(alpha = 0.5f), shape)
            .padding(start = 14.dp, end = 6.dp)
            .testTag("test_card"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(DongleIcon, contentDescription = null, tint = c.accent, modifier = Modifier.size(22.dp))
        Column(Modifier.weight(1f)) {
            Text(card.name.uppercase(), style = Type.rowName, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                stringResource(if (card.kept) R.string.test_card_kept else R.string.test_card_lost),
                style = Type.small,
                color = c.textDim,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("test_card_status"),
            )
        }
        Box(
            Modifier
                .height(Grid.ROW)
                .clickable(role = Role.Button) {
                    haptics.tap()
                    if (!TestWatch.showGuide(card)) onNotice(UiText.res(R.string.test_card_not_opened))
                }
                .padding(horizontal = 8.dp)
                .testTag("test_card_report"),
            contentAlignment = Alignment.Center,
        ) {
            Text(stringResource(R.string.test_card_action), style = Type.small, color = c.accent)
        }
        Box(
            Modifier
                .size(Grid.ROW)
                .clickable(role = Role.Button) { haptics.tap(); TestWatch.dismiss(context.applicationContext, card) }
                .testTag("test_card_close"),
            contentAlignment = Alignment.Center,
        ) {
            Icon(MaterialIcons.Rounded.Close, contentDescription = stringResource(R.string.action_close), tint = c.textDim, modifier = Modifier.size(18.dp))
        }
    }
}
