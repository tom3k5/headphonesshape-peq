package io.github.tom3k5.headphonesshapepeq.ui.sheets

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.tom3k5.headphonesshapepeq.BuildConfig
import io.github.tom3k5.headphonesshapepeq.R
import io.github.tom3k5.headphonesshapepeq.billing.Entitlement
import io.github.tom3k5.headphonesshapepeq.billing.FeatureGate
import io.github.tom3k5.headphonesshapepeq.core.ApoText
import io.github.tom3k5.headphonesshapepeq.core.BuildChannel
import io.github.tom3k5.headphonesshapepeq.core.DacImport
import io.github.tom3k5.headphonesshapepeq.core.EqExport
import io.github.tom3k5.headphonesshapepeq.core.ExportFormat
import io.github.tom3k5.headphonesshapepeq.core.ImportedEq
import io.github.tom3k5.headphonesshapepeq.core.OpraCatalog
import io.github.tom3k5.headphonesshapepeq.core.Preamp
import io.github.tom3k5.headphonesshapepeq.core.ProfileHeadphone
import io.github.tom3k5.headphonesshapepeq.core.Proven
import io.github.tom3k5.headphonesshapepeq.core.isShelf
import io.github.tom3k5.headphonesshapepeq.core.native.FiioReset
import io.github.tom3k5.headphonesshapepeq.core.native.TesterAnswers
import io.github.tom3k5.headphonesshapepeq.core.native.WalkPlayReset
import io.github.tom3k5.headphonesshapepeq.model.AppModel
import io.github.tom3k5.headphonesshapepeq.model.DacEditor
import io.github.tom3k5.headphonesshapepeq.model.ImportFile
import io.github.tom3k5.headphonesshapepeq.model.Importer
import io.github.tom3k5.headphonesshapepeq.model.OpraRepository
import io.github.tom3k5.headphonesshapepeq.ui.AppButton
import io.github.tom3k5.headphonesshapepeq.ui.CoreText
import io.github.tom3k5.headphonesshapepeq.ui.Grid
import io.github.tom3k5.headphonesshapepeq.ui.HoldAppButton
import io.github.tom3k5.headphonesshapepeq.ui.Lift
import io.github.tom3k5.headphonesshapepeq.ui.ProtoCard
import io.github.tom3k5.headphonesshapepeq.ui.ProtoDialog
import io.github.tom3k5.headphonesshapepeq.ui.Radii
import io.github.tom3k5.headphonesshapepeq.ui.Type
import io.github.tom3k5.headphonesshapepeq.ui.UiText
import io.github.tom3k5.headphonesshapepeq.ui.asString
import io.github.tom3k5.headphonesshapepeq.ui.kit.LocalHaptics
import io.github.tom3k5.headphonesshapepeq.ui.kit.MaterialIcons
import io.github.tom3k5.headphonesshapepeq.ui.kit.ProfileIcons
import io.github.tom3k5.headphonesshapepeq.ui.layout.AdaptiveSheetHost
import io.github.tom3k5.headphonesshapepeq.ui.layout.LocalAdaptiveMetrics
import io.github.tom3k5.headphonesshapepeq.ui.lift
import io.github.tom3k5.headphonesshapepeq.ui.pal
import io.github.tom3k5.headphonesshapepeq.ui.tune.Param
import io.github.tom3k5.headphonesshapepeq.usb.DeviceController
import io.github.tom3k5.headphonesshapepeq.usb.Link
import io.github.tom3k5.headphonesshapepeq.usb.ReportLink
import io.github.tom3k5.headphonesshapepeq.usb.ResetUi
import io.github.tom3k5.headphonesshapepeq.usb.TestWatch
import io.github.tom3k5.headphonesshapepeq.usb.UnknownDac
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Shared corner shape for text fields in sheets and dialogs. */
internal val FIELD = RoundedCornerShape(Radii.M)

/** All modal sheets managed by the app shell. */
sealed interface Sheet {
    data class Edit(val id: String) : Sheet
    data object New : Sheet
    data object FrImport : Sheet
    data class AutoEq(val forTune: Boolean = false) : Sheet
    data object Headphones : Sheet
    data class Value(val param: Param) : Sheet
    data class BandActions(val index: Int) : Sheet
    data class SendFailure(val reason: UiText?) : Sheet
    data class Report(val dac: UnknownDac) : Sheet
    data object ProUpgrade : Sheet
    data object Backup : Sheet
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SheetFrame(
    onDismiss: () -> Unit,
    dismissible: Boolean = true,
    doneHandle: Boolean = false,
    fixedHeight: Dp? = null,
    content: @Composable () -> Unit,
) {
    val metrics = LocalAdaptiveMetrics.current
    val lockedHeight = fixedHeight?.takeIf { !metrics.useSideSheet }
    AdaptiveSheetHost(onDismiss = onDismiss, dismissible = dismissible) { requestClose ->
        Column(
            Modifier
                .fillMaxWidth()
                .then(if (lockedHeight != null) Modifier.height(lockedHeight) else Modifier),
        ) {
            when {
                doneHandle || (metrics.useSideSheet && dismissible) -> DoneHandle(requestClose)
                lockedHeight != null && !dismissible -> Spacer(Modifier.height(50.dp))
                !metrics.useSideSheet -> Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    BottomSheetDefaults.DragHandle()
                }
            }
            Column(
                Modifier
                    .fillMaxWidth()
                    .then(if (lockedHeight != null) Modifier.weight(1f) else Modifier)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = Grid.SIDE)
                    .padding(bottom = Grid.SIDE),
                verticalArrangement = Arrangement.spacedBy(Grid.GAP),
            ) { content() }
        }
    }
}

@Composable
internal fun SheetTitle(text: String) {
    Text(text, style = Type.profileTitle, color = pal.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

/** Compact top-right DONE button matching `compact_sheet_target.png` (compact, zero wasted vertical space). */
@Composable
internal fun DoneHandle(onDone: () -> Unit) {
    val c = pal
    val haptics = LocalHaptics.current
    val shape = RoundedCornerShape(Radii.S)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = Grid.SIDE, vertical = 8.dp),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .height(34.dp)
                .clip(shape)
                .background(c.surface2)
                .border(1.dp, c.grid, shape)
                .clickable(role = Role.Button) { haptics.tap(); onDone() }
                .padding(horizontal = 14.dp)
                .testTag("sheet_done"),
            contentAlignment = Alignment.Center,
        ) {
            Text(stringResource(R.string.action_done), style = Type.small, color = c.text)
        }
    }
}

@Composable
private fun SheetOptionCard(
    title: String,
    detail: String,
    enabled: Boolean,
    tag: String,
    onClick: () -> Unit,
) {
    val c = pal
    val haptics = LocalHaptics.current
    val shape = RoundedCornerShape(Radii.M)
    Column(
        Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.45f)
            .clip(shape)
            .background(c.surface2)
            .border(1.dp, c.grid, shape)
            .clickable(enabled = enabled, role = Role.Button) { haptics.tap(); onClick() }
            .padding(horizontal = 14.dp, vertical = 11.dp)
            .testTag(tag),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(title, style = Type.segment, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(detail, style = Type.small, color = c.textDim, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun BackupRestoreSheet(
    onBackup: () -> Unit,
    onRestore: () -> Unit,
    onDone: () -> Unit,
) {
    SheetFrame(onDone, doneHandle = true) {
        SheetTitle(stringResource(R.string.library_backup_sheet_title))
        SheetOptionCard(
            title = stringResource(R.string.library_backup),
            detail = stringResource(R.string.library_backup_save_detail),
            enabled = true,
            tag = "backup_save_option",
            onClick = { onDone(); onBackup() },
        )
        SheetOptionCard(
            title = stringResource(R.string.library_restore_backup),
            detail = stringResource(R.string.new_restore_backup_detail),
            enabled = true,
            tag = "backup_restore_option",
            onClick = { onDone(); onRestore() },
        )
    }
}

@Composable
fun EditSheet(
    model: AppModel,
    id: String,
    onDone: () -> Unit,
    onSaveExport: (profileId: String, fileName: String, format: ExportFormat) -> Unit,
    featureGate: FeatureGate = FeatureGate(Entitlement.Pro),
    onUpgradePro: () -> Unit = {},
    onEqChanged: () -> Unit = {},
) {
    val p = model.byId(id) ?: return onDone()
    val context = LocalContext.current
    val haptics = LocalHaptics.current
    val scope = rememberCoroutineScope()
    var name by remember(id) { mutableStateOf(p.name) }
    val openedName = remember(id) { p.name }
    var sub by remember(id) { mutableStateOf(p.subtitle) }
    val sharePreamp = runCatching { p.effectivePreampDb(model.protocol.shelfForm) }.getOrNull()
    var board by remember(id) { mutableStateOf(false) }
    val pop = remember(id) { Animatable(1f) }

    SheetFrame(onDone, doneHandle = true) {
        SheetTitle(stringResource(R.string.edit_title))
        OutlinedTextField(
            value = name,
            onValueChange = { name = it.take(AppModel.NAME_MAX); model.rename(id, name.ifBlank { openedName }) },
            label = { Text(stringResource(R.string.edit_name)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            shape = FIELD,
            modifier = Modifier.fillMaxWidth().testTag("edit_name"),
        )
        OutlinedTextField(
            value = sub,
            onValueChange = { sub = it.take(40); model.setHeadphones(id, sub) },
            label = { Text(stringResource(R.string.edit_headphones)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            shape = FIELD,
            modifier = Modifier.fillMaxWidth().testTag("edit_headphones"),
        )
        val icon = model.byId(id)?.icon.orEmpty()
        IconCard(icon, scale = { pop.value }) { board = true }
        if (board) {
            IconBoard(
                current = icon,
                onPick = { n ->
                    model.setIcon(id, n)
                    haptics.tap()
                    scope.launch {
                        pop.snapTo(0.8f)
                        pop.animateTo(1f, tween(360, easing = CubicBezierEasing(0.34f, 1.6f, 0.64f, 1f)))
                    }
                },
                onDismiss = { board = false },
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Grid.GAP)) {
            AppButton(
                stringResource(R.string.edit_share),
                onClick = {
                    if (!featureGate.canExportFiles) { onUpgradePro(); return@AppButton }
                    val cur = model.byId(id) ?: return@AppButton
                    val body = runCatching { ApoText.formatProfile(cur, model.protocol) }.getOrNull() ?: return@AppButton
                    val attribution = OpraCatalog.attributionLines(
                        cur,
                        OpraRepository.cachedCatalog(),
                        includeRepositoryUri = !BuildConfig.IS_PLAY_DISTRIBUTION,
                    )
                    val text = if (attribution.isNotEmpty()) attribution.joinToString("\n", postfix = "\n") + body else body
                    val send = Intent(Intent.ACTION_SEND).setType("text/plain")
                        .putExtra(Intent.EXTRA_SUBJECT, cur.name)
                        .putExtra(Intent.EXTRA_TEXT, text)
                    context.startActivity(Intent.createChooser(send, cur.name))
                },
                enabled = sharePreamp != null,
                modifier = Modifier.weight(1f).testTag("edit_share"),
            )
            AppButton(
                stringResource(R.string.edit_save_txt),
                onClick = {
                    if (!featureGate.canExportFiles) { onUpgradePro(); return@AppButton }
                    val cur = model.byId(id) ?: return@AppButton
                    onSaveExport(id, EqExport.fileNameFor(cur.name, ExportFormat.APO_TXT), ExportFormat.APO_TXT)
                },
                enabled = sharePreamp != null,
                modifier = Modifier.weight(1f).testTag("edit_save_txt"),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Grid.GAP)) {
            AppButton(
                stringResource(R.string.edit_save_easyeffects),
                onClick = {
                    if (!featureGate.canExportFiles) { onUpgradePro(); return@AppButton }
                    val cur = model.byId(id) ?: return@AppButton
                    onSaveExport(id, EqExport.fileNameFor(cur.name, ExportFormat.EASYEFFECTS_JSON), ExportFormat.EASYEFFECTS_JSON)
                },
                enabled = sharePreamp != null,
                modifier = Modifier.weight(1f).testTag("edit_save_easyeffects"),
            )
            AppButton(
                stringResource(R.string.edit_save_biquad),
                onClick = {
                    if (!featureGate.canExportFiles) { onUpgradePro(); return@AppButton }
                    val cur = model.byId(id) ?: return@AppButton
                    onSaveExport(id, EqExport.fileNameFor(cur.name, ExportFormat.BIQUAD_SOS), ExportFormat.BIQUAD_SOS)
                },
                enabled = sharePreamp != null,
                modifier = Modifier.weight(1f).testTag("edit_save_biquad"),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Grid.GAP)) {
            AppButton(
                stringResource(R.string.edit_save_graphiceq),
                onClick = {
                    if (!featureGate.canExportFiles) { onUpgradePro(); return@AppButton }
                    val cur = model.byId(id) ?: return@AppButton
                    onSaveExport(id, EqExport.fileNameFor(cur.name, ExportFormat.GRAPHIC_EQ), ExportFormat.GRAPHIC_EQ)
                },
                enabled = sharePreamp != null,
                modifier = Modifier.weight(1f).testTag("edit_save_graphiceq"),
            )
            AppButton(
                stringResource(R.string.edit_save_wavelet),
                onClick = {
                    if (!featureGate.canExportFiles) { onUpgradePro(); return@AppButton }
                    val cur = model.byId(id) ?: return@AppButton
                    onSaveExport(id, EqExport.fileNameFor(cur.name, ExportFormat.WAVELET_TXT), ExportFormat.WAVELET_TXT)
                },
                enabled = sharePreamp != null,
                modifier = Modifier.weight(1f).testTag("edit_save_wavelet"),
            )
        }
        if (p.headphone?.opraEqId != null || p.simulatedModel?.opraEqId != null) {
            Text(stringResource(R.string.opra_export_attribution), style = Type.small, color = pal.textDim)
        }
        if (sharePreamp == null) Text(stringResource(R.string.edit_cannot_share), style = Type.small, color = pal.textDim)
        val clear = model.byId(id)?.let { model.isClear(it) } ?: true
        Row(horizontalArrangement = Arrangement.spacedBy(Grid.GAP)) {
            AppButton(
                stringResource(R.string.edit_duplicate),
                onClick = {
                    if (!featureGate.canSaveNewCustomProfile(model.customProfileCount())) onUpgradePro()
                    else { model.duplicate(id); onDone() }
                },
                modifier = Modifier.weight(1f).testTag("edit_duplicate"),
            )
            AppButton(
                stringResource(R.string.action_clear_eq),
                onClick = {
                    model.clearEq(id)
                    if (id == model.effectiveProfile?.id) onEqChanged()
                    onDone()
                },
                modifier = Modifier.weight(1f).testTag("edit_clear"),
                enabled = !clear,
            )
        }
    }
}

@Composable
private fun IconCard(icon: String, scale: () -> Float, onClick: () -> Unit) {
    val c = pal
    val shape = RoundedCornerShape(Radii.M)
    val tile = RoundedCornerShape(Radii.S)
    Row(
        Modifier
            .fillMaxWidth()
            .height(64.dp)
            .clip(shape)
            .background(c.surface2)
            .border(1.dp, c.grid, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp)
            .testTag("edit_icon_card"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.edit_icon), style = Type.paramLabel, color = c.textDim, maxLines = 1)
            Text(stringResource(ProfileIcons.descriptionRes(icon)).uppercase(), style = Type.segment, color = c.text, maxLines = 1)
        }
        Box(
            Modifier
                .size(44.dp)
                .graphicsLayer { val s = scale(); scaleX = s; scaleY = s }
                .clip(tile)
                .background(c.surface)
                .border(1.dp, c.grid, tile),
            contentAlignment = Alignment.Center,
        ) {
            Icon(ProfileIcons.of(icon), contentDescription = null, tint = c.accent, modifier = Modifier.size(24.dp))
        }
    }
}

@Composable
private fun IconBoard(current: String, onPick: (String) -> Unit, onDismiss: () -> Unit) {
    val c = pal
    val scope = rememberCoroutineScope()
    val shown = ProfileIcons.shown(current)
    var picked by remember { mutableStateOf(false) }
    val cell = RoundedCornerShape(Radii.M)
    AdaptiveSheetHost(onDismiss = onDismiss) { requestClose ->
        Column(Modifier.fillMaxWidth()) {
            DoneHandle(requestClose)
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = Grid.SIDE)
                    .padding(bottom = 18.dp)
                    .testTag("icon_board"),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ProfileIcons.ALL.chunked(6).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        row.forEach { (n, v) ->
                            val sel = n == shown
                            Box(
                                Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .let { if (sel) it.lift(cell, Lift.RAISED) else it }
                                    .clip(cell)
                                    .background(if (sel) c.accent.copy(alpha = 0.16f) else c.surface2)
                                    .border(if (sel) 1.2.dp else 1.dp, if (sel) c.accent else c.grid, cell)
                                    .clickable {
                                        if (picked) return@clickable
                                        picked = true
                                        onPick(n)
                                        scope.launch { delay(120); requestClose() }
                                    }
                                    .semantics { selected = sel }
                                    .testTag("icon_$n"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(v, stringResource(ProfileIcons.descriptionRes(n)), Modifier.size(26.dp), tint = if (sel) c.accent else c.textDim)
                            }
                        }
                        repeat(6 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

@Composable
fun NewProfileSheet(
    model: AppModel,
    device: DeviceController,
    editor: DacEditor,
    onDone: () -> Unit,
    connectedHeadphone: ProfileHeadphone? = null,
    currentDacSettings: Map<String, Int> = emptyMap(),
    onRestoreBackup: () -> Unit = {},
    onAutoEq: () -> Unit = {},
    onFrImport: () -> Unit = {},
    pickedFile: Uri? = null,
    onFileRead: () -> Unit = {},
    onPickFile: () -> Unit = {},
    featureGate: FeatureGate = FeatureGate(Entitlement.Pro),
    onUpgradePro: () -> Unit = {},
) {
    val context = LocalContext.current
    var clip by remember { mutableStateOf<Pair<ImportedEq, UiText?>?>(null) }
    val reading = pickedFile != null
    var fileMessage by remember { mutableStateOf<UiText?>(null) }

    LaunchedEffect(pickedFile) {
        val uri = pickedFile ?: return@LaunchedEffect
        val incoming = withContext(Dispatchers.IO) { ImportFile.fromUri(context.contentResolver, uri) }
        onFileRead()
        if (!featureGate.canSaveNewCustomProfile(model.customProfileCount())) {
            onUpgradePro()
            return@LaunchedEffect
        }
        if (incoming.eq != null && ImportFile.create(model, incoming, headphone = connectedHeadphone, dacSettings = currentDacSettings)) onDone()
        else {
            fileMessage = incoming.error ?: model.notice?.text
            model.notice = null
        }
    }

    val snapshot = device.snapshot
    val dacImport = if (device.link == Link.CONNECTED && snapshot != null) snapshot.importExact() else null

    SheetFrame(onDone, doneHandle = true) {
        val focused = LocalWindowInfo.current.isWindowFocused
        val target = model.importTarget
        var generation by remember { mutableIntStateOf(0) }
        var published by remember(target) { mutableIntStateOf(-1) }
        LaunchedEffect(focused, target) {
            val request = ++generation
            if (!focused) return@LaunchedEffect
            val result = withContext(Dispatchers.IO) {
                val item = runCatching {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)
                }.getOrNull() ?: return@withContext null
                val text = item.text
                val eq = if (text != null) text.takeIf { it.length <= ImportFile.MAX_BYTES }?.let { Importer.parse(it.toString()) }
                else item.uri?.let { ImportFile.fromUri(context.contentResolver, it).eq }
                eq?.let { Importer.fit(it, target) }
            }
            if (request == generation && target == model.importTarget) {
                clip = result
                published = request
            }
        }
        SheetTitle(stringResource(R.string.new_title))
        SheetOptionCard(stringResource(R.string.new_flat), stringResource(R.string.new_flat_detail), true, "new_empty") {
            if (!featureGate.canSaveNewCustomProfile(model.customProfileCount())) onUpgradePro()
            else {
                model.create(listOf(model.flatBand()), null, headphone = connectedHeadphone, dacSettings = currentDacSettings)
                onDone()
            }
        }
        val c = clip?.takeIf { it.first.bands.isNotEmpty() }
        val nothing = clip?.takeIf { it.first.bands.isEmpty() }
        val shown = published
        SheetOptionCard(
            title = stringResource(R.string.new_paste),
            detail = when {
                c != null && c.second == null -> pluralStringResource(R.plurals.new_paste_filters, c.first.bands.size, c.first.bands.size)
                c != null -> pluralStringResource(R.plurals.new_paste_filters_report, c.first.bands.size, c.first.bands.size, c.second!!.asString())
                nothing?.second != null -> stringResource(R.string.import_nothing_report, nothing.second!!.asString())
                nothing != null -> stringResource(R.string.import_nothing)
                else -> stringResource(R.string.new_paste_empty)
            },
            enabled = c != null && focused && shown == generation,
            tag = "new_paste",
        ) {
            if (shown != generation || target != model.importTarget) return@SheetOptionCard
            val (eq, _) = c ?: return@SheetOptionCard
            if (!featureGate.canSaveNewCustomProfile(model.customProfileCount())) onUpgradePro()
            else {
                model.create(eq.bands, eq.preampDb, headphone = connectedHeadphone, dacSettings = currentDacSettings)
                onDone()
            }
        }
        SheetOptionCard(
            title = stringResource(R.string.new_open_file),
            detail = fileMessage?.asString() ?: if (reading) stringResource(R.string.new_open_file_reading) else stringResource(R.string.new_open_file_detail),
            enabled = !reading,
            tag = "new_file",
        ) {
            if (!featureGate.canSaveNewCustomProfile(model.customProfileCount())) onUpgradePro()
            else { fileMessage = null; onPickFile() }
        }
        SheetOptionCard(
            title = stringResource(R.string.new_fr_import),
            detail = stringResource(R.string.new_fr_import_detail),
            enabled = true,
            tag = "new_fr_import",
            onClick = onFrImport,
        )
        SheetOptionCard(stringResource(R.string.new_autoeq), stringResource(R.string.new_autoeq_detail), true, "new_autoeq", onAutoEq)
        SheetOptionCard(stringResource(R.string.library_restore_backup), stringResource(R.string.new_restore_backup_detail), true, "new_backup") {
            if (!featureGate.canImportMultiProfileBackup) onUpgradePro() else onRestoreBackup()
        }
        SheetOptionCard(
            title = stringResource(R.string.new_from_dac),
            detail = when (dacImport) {
                is DacImport.Ready -> dacImport.warning?.let { stringResource(R.string.new_from_dac_warning, UiText.Core(it).asString()) }
                    ?: stringResource(R.string.new_from_dac_detail)
                is DacImport.Rejected -> snapshot!!.refusalText(dacImport).asString()
                null -> stringResource(R.string.new_from_dac_connect)
            },
            enabled = dacImport is DacImport.Ready,
            tag = "new_dac",
        ) {
            if (dacImport is DacImport.Ready) editor.openFromDac()
            onDone()
        }
    }
}

@Composable
fun ValueSheet(model: AppModel, param: Param, onDone: () -> Unit, onEqChanged: () -> Unit = {}) {
    val p = model.effectiveProfile ?: return onDone()
    val i = model.selectedBand
    val b = p.bands.getOrNull(i)
    if (param != Param.PREAMP && b == null) return onDone()
    val start = if (param == Param.PREAMP) {
        p.preampDb?.let { stored ->
            when {
                !model.protocol.preampFits(p.bands, stored) -> stored
                model.protocol.usesWalkPlayRules -> model.shownPreamp(p)
                else -> model.protocol.heldPreamp(stored)
            }
        } ?: runCatching { model.shownPreamp(p) }.getOrNull()
    } else param.of(b!!)
    if (start == null) {
        SheetFrame(onDone, doneHandle = true) {
            SheetTitle(stringResource(R.string.param_preamp))
            Text(stringResource(R.string.value_auto_unavailable), style = Type.notice, color = pal.textDim)
            AppButton(stringResource(R.string.action_close), onDone, Modifier.fillMaxWidth(), primary = true)
        }
        return
    }
    val wholeDb = param == Param.PREAMP && model.protocol.preampStep == 1.0
    val initial = param.edit(start, wholeDb)
    val opening = remember { Triple(p.id, if (param == Param.PREAMP) null else i to b!!.id, initial) }
    var text by remember { mutableStateOf(TextFieldValue(opening.third, TextRange(0, opening.third.length))) }
    var invalid by remember { mutableStateOf(false) }
    var reason by remember { mutableStateOf<UiText?>(null) }
    fun updateText(value: TextFieldValue) { text = value; invalid = false; reason = null }
    val focus = remember { FocusRequester() }
    val commit = commit@{
        val live = model.effectiveProfile
        val band = opening.second
        if (live == null || live.id != opening.first ||
            (band != null && (model.selectedBand != band.first || live.bands.getOrNull(band.first)?.id != band.second))
        ) {
            onDone()
            return@commit
        }
        if (param == Param.PREAMP) {
            val typed = text.text.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() }
            if (text.text == opening.third) {
                val why = live.preampDb?.let { model.storedPreampRefusal(live.bands, it) }
                if (why == null) onDone() else { reason = why; invalid = true }
            } else if (typed == null) {
                reason = UiText.res(R.string.preamp_enter_number)
                invalid = true
            } else if (model.setPreamp(typed)) {
                onEqChanged()
                onDone()
            } else {
                reason = model.preampRefusal(live.bands, typed) ?: UiText.res(R.string.preamp_enter_in_range)
                invalid = true
            }
            return@commit
        }
        if (band != null && text.text == opening.third) {
            onDone()
            return@commit
        }
        val parsed = param.parse(text.text, model.protocol.caps, band?.let { live.bands.getOrNull(it.first)?.type })
        if (parsed == null || band == null) invalid = true
        else {
            model.setBand(band.first, param.set(live.bands[band.first], parsed))
            onEqChanged()
            onDone()
        }
    }
    SheetFrame(onDone, doneHandle = true) {
        SheetTitle(if (param == Param.PREAMP) stringResource(R.string.param_preamp) else stringResource(R.string.value_title_band, i + 1, param.label.asString()))
        val caps = model.protocol.caps
        val shelfType = model.effectiveProfile?.bands?.getOrNull(i)?.type?.takeIf { it.isShelf }
        val range = when (param) {
            Param.FREQ -> if (caps.freqMinHz == 20.0 && caps.freqMaxHz == 20000.0) stringResource(R.string.value_range_freq)
            else stringResource(R.string.value_range_q_shelf, param.number(caps.freqMinHz), param.text(caps.freqMaxHz))
            Param.GAIN -> (shelfType?.let { caps.gainRange(it) } ?: (caps.gainMinDb..caps.gainMaxDb)).let {
                stringResource(R.string.value_range_gain, "%.1f".format(Locale.ROOT, it.start), "%.1f".format(Locale.ROOT, it.endInclusive))
            }
            Param.Q -> caps.qRange(b!!.type).let { stringResource(R.string.value_range_q_shelf, param.number(it.start), param.number(it.endInclusive)) }
            Param.PREAMP -> if (model.protocol.usesWalkPlayRules) {
                stringResource(
                    R.string.value_range_preamp_whole,
                    "%.0f".format(Locale.ROOT, model.protocol.preampMin),
                    (if (model.protocol.preampMax > 0) "+" else "") + "%.0f".format(Locale.ROOT, model.protocol.preampMax),
                )
            } else {
                stringResource(
                    R.string.value_range_preamp_step,
                    "%.1f".format(Locale.ROOT, model.protocol.preampMin),
                    "%.1f".format(Locale.ROOT, model.protocol.preampMax),
                    when (model.protocol.preampStep) {
                        1.0 -> "1"
                        0.5 -> "0.5"
                        else -> "0.1"
                    },
                )
            }
        }
        val savedAs = if (!wholeDb || invalid || text.text == opening.third) null else text.text.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() }?.let { typed ->
            val down = Preamp.floorTo(typed, model.protocol.preampStep)
            val bands = model.effectiveProfile?.bands
            if (bands == null || down == typed || !model.preampAccepted(bands, typed)) null else down
        }
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            OutlinedTextField(
                value = text,
                onValueChange = ::updateText,
                label = { Text(range) },
                isError = invalid,
                supportingText = when {
                    invalid -> ({ Text(reason?.asString() ?: stringResource(if (param == Param.PREAMP) R.string.preamp_enter_in_range else R.string.value_enter_valid_number)) })
                    savedAs != null -> ({ Text(stringResource(R.string.value_saved_as_whole_db, Param.PREAMP.text(savedAs, true))) })
                    else -> null
                },
                suffix = { if (param.unit.isNotEmpty()) Text(param.unit) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { commit() }),
                shape = FIELD,
                modifier = Modifier.fillMaxWidth().focusRequester(focus).testTag("value_input"),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Grid.GAP)) {
            if (param == Param.GAIN || param == Param.PREAMP) {
                AppButton(
                    stringResource(R.string.value_sign),
                    onClick = {
                        val t = text.text
                        val n = if (t.startsWith("-")) t.drop(1) else "-$t"
                        updateText(TextFieldValue(n, TextRange(n.length)))
                    },
                    modifier = Modifier.weight(1f).testTag("value_sign"),
                )
            }
            AppButton(stringResource(R.string.action_done), { commit() }, Modifier.weight(1f).testTag("value_done"), primary = true)
        }
    }
    LaunchedEffect(Unit) { val _ = runCatching { focus.requestFocus() } }
}

@Composable
fun BandSheet(model: AppModel, index: Int, onDone: () -> Unit, onEqChanged: () -> Unit = {}) {
    val p = model.effectiveProfile ?: return onDone()
    val b = p.bands.getOrNull(index) ?: return onDone()
    val opened = remember { p.id to b.id }
    fun act(change: () -> Unit) {
        val live = model.effectiveProfile
        if (live?.id == opened.first && live.bands.getOrNull(index)?.id == opened.second) {
            change()
            onEqChanged()
        }
        onDone()
    }
    SheetFrame(onDone, doneHandle = true) {
        SheetTitle(stringResource(R.string.band_title, index + 1))
        AppButton(stringResource(if (b.enabled) R.string.band_bypass else R.string.band_enable), { act { model.toggleBypass(index) } }, Modifier.fillMaxWidth().testTag("band_bypass"))
        AppButton(stringResource(R.string.band_delete), { act { model.deleteBand(index) } }, Modifier.fillMaxWidth().testTag("band_delete"), enabled = p.bands.size > 1)
    }
}

@Composable
fun ChoiceSheet(title: String, options: List<String>, current: Int?, onPick: (Int) -> Unit, onDone: () -> Unit) {
    SheetFrame(onDone, doneHandle = true) {
        SheetTitle(title)
        options.forEachIndexed { idx, label ->
            AppButton(
                text = label,
                onClick = { onPick(idx); onDone() },
                modifier = Modifier.fillMaxWidth().testTag("choice_$idx"),
                primary = idx == current,
            )
        }
    }
}

@Composable
fun SendFailureSheet(reason: UiText?, onDone: () -> Unit) {
    val c = pal
    SheetFrame(onDone, doneHandle = true) {
        ResetSheetHeader(
            title = stringResource(R.string.send_failed_title),
            subtitle = stringResource(R.string.page_dac),
            icon = MaterialIcons.Rounded.Close,
            tint = c.accent,
        )
        ResetAccentCard(accentColor = c.accent) {
            Text(reason?.asString() ?: stringResource(R.string.send_reason_unknown), style = Type.notice, color = c.text)
        }
        AppButton(stringResource(R.string.action_close), onDone, Modifier.fillMaxWidth(), primary = true)
    }
}

@Composable
fun ReplugSheet(guide: TestWatch.Guide, onToast: (UiText) -> Unit) {
    val context = LocalContext.current
    val base = stringResource(R.string.report_url)
    val kept = guide.kept
    val opened = remember(guide.vid, guide.pid, guide.name) { TestWatch.answersOf(guide.vid, guide.pid, guide.name) }
    var model by remember(guide.vid, guide.pid, guide.name) { mutableStateOf(opened.model.orEmpty()) }
    var makerApp by remember(guide.vid, guide.pid, guide.name) { mutableStateOf(opened.makerApp.orEmpty()) }
    var tone by remember(guide.vid, guide.pid, guide.name) { mutableStateOf(opened.tone) }
    fun keep() = TestWatch.setAnswers(context.applicationContext, guide.vid, guide.pid, guide.name, TesterAnswers(model, makerApp, tone))
    val usbOutput = rememberUsbOutput(guide)
    val toneShown = kept == true && remember(guide) { TestWatch.toneCheckAsked(guide.vid, guide.pid, guide.name) } && (usbOutput || TestWatch.reviewTone)

    SheetFrame({ TestWatch.closeGuide() }, doneHandle = true) {
        if (kept == null) {
            SheetTitle(stringResource(R.string.reset_step_replug))
            Text(stringResource(R.string.test_guide_unplug), style = Type.notice, color = pal.text, modifier = Modifier.testTag("test_guide_text"))
            AppButton(stringResource(R.string.reset_stop_waiting), { TestWatch.closeGuide() }, Modifier.fillMaxWidth().testTag("test_guide_stop"))
        } else {
            SheetTitle(stringResource(if (kept) R.string.test_card_kept else R.string.test_card_lost))
            Text(stringResource(if (kept) R.string.test_guide_report_kept else R.string.test_guide_report_lost), style = Type.notice, color = pal.text, modifier = Modifier.testTag("test_guide_text"))
            if (toneShown) ToneCheckSection(guide, tone, { tone = it; keep() }, anyOutput = TestWatch.reviewTone)
            AnswerFields(model, makerApp, { model = it; keep() }, { makerApp = it; keep() })
            AppButton(
                stringResource(R.string.test_card_action),
                onClick = {
                    ReportLink.message(
                        TestWatch.report(context, base, TestWatch.Card(guide.vid, guide.pid, guide.name, kept)),
                        R.string.test_card_not_opened,
                    )?.let { onToast(UiText.res(it)) }
                },
                modifier = Modifier.fillMaxWidth().testTag("test_guide_report"),
                primary = true,
            )
        }
    }
}

@Composable
fun FactoryResetSheet(device: DeviceController) {
    val c = pal
    val metrics = LocalAdaptiveMetrics.current
    val state = device.resetUi
    val context = LocalContext.current
    val dacName = device.protocol.caps.name
    val busy = state is ResetUi.Running || state == ResetUi.Restoring
    val close = { if (state == ResetUi.Confirm) device.cancelFactoryReset() else device.dismissFactoryReset() }
    val stableHeight = if (!metrics.useSideSheet) {
        (metrics.maxHeight * 0.66f).coerceIn(380.dp, 540.dp).coerceAtMost(metrics.maxHeight * 0.84f)
    } else null

    SheetFrame(close, dismissible = !busy, doneHandle = !busy, fixedHeight = stableHeight) {
        when (state) {
            ResetUi.Idle -> Unit
            ResetUi.Confirm -> {
                ResetSheetHeader(
                    title = stringResource(R.string.dac_factory_reset),
                    subtitle = dacName,
                    icon = MaterialIcons.Outlined.Restore,
                    tint = c.accent,
                )
                val walkplay = device.resetIsWalkPlay
                val review = Proven.channel == BuildChannel.PERF
                ResetAccentCard(accentColor = c.accent) {
                    Text(
                        if (review) (if (walkplay) WalkPlayReset.ERASE_NOTE else FiioReset.ERASE_NOTE)
                        else stringResource(if (walkplay) R.string.reset_erase_note_walkplay else R.string.reset_erase_note_fiio),
                        style = Type.notice,
                        color = c.text,
                    )
                    ResetNoteRow(
                        icon = MaterialIcons.Outlined.Save,
                        iconTint = c.accent,
                        text = if (walkplay) stringResource(R.string.reset_keep_plugged_walkplay) else stringResource(R.string.reset_keep_plugged_fiio),
                    )
                }
                AppButton(
                    text = stringResource(R.string.reset_confirm),
                    onClick = { device.confirmFactoryReset(saveBackup = true) },
                    modifier = Modifier.fillMaxWidth().testTag("reset_confirm"),
                    primary = true,
                )
                AppButton(
                    text = stringResource(R.string.reset_confirm_no_backup),
                    onClick = { device.confirmFactoryReset(saveBackup = false) },
                    modifier = Modifier.fillMaxWidth().testTag("reset_confirm_no_backup"),
                )
                AppButton(
                    text = stringResource(R.string.action_cancel),
                    onClick = { device.cancelFactoryReset() },
                    modifier = Modifier.fillMaxWidth().testTag("reset_cancel"),
                )
            }
            is ResetUi.Running -> {
                ResetSheetHeader(
                    title = stringResource(R.string.dac_factory_reset),
                    subtitle = dacName,
                    icon = MaterialIcons.Rounded.Sync,
                    tint = c.accent,
                )
                val stepLabelRes: (ResetUi.Step) -> Int = { s ->
                    when (s) {
                        ResetUi.Step.COPY -> R.string.reset_step_copy
                        ResetUi.Step.SEND -> R.string.reset_step_send
                        ResetUi.Step.REPLUG -> R.string.reset_step_replug
                        ResetUi.Step.WAIT -> R.string.reset_step_wait
                        ResetUi.Step.READ -> R.string.reset_step_read
                    }
                }
                val steps = state.steps
                val activeIdx = steps.indexOf(state.step).coerceAtLeast(0)
                ProtoCard(spacing = 8.dp) {
                    Text(
                        stringResource(stepLabelRes(state.step)),
                        style = Type.rowName,
                        color = c.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("reset_step"),
                    )
                    Text(
                        stringResource(if (state.step == ResetUi.Step.REPLUG) R.string.reset_replug_note else R.string.reset_do_not_unplug),
                        style = Type.small,
                        color = c.textDim,
                        minLines = 2,
                    )
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(99.dp)),
                        color = c.accent,
                        trackColor = c.track,
                    )
                }
                ProtoCard(spacing = 6.dp) {
                    steps.forEachIndexed { idx, step ->
                        val done = idx < activeIdx
                        val current = idx == activeIdx
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Canvas(Modifier.size(8.dp)) {
                                val r = size.minDimension / 2f
                                when {
                                    done -> drawCircle(c.ok, r)
                                    current -> drawCircle(c.accent, r)
                                    else -> drawCircle(c.textMute, r - 0.8.dp.toPx(), style = Stroke(1.5.dp.toPx()))
                                }
                            }
                            Text(
                                text = stringResource(stepLabelRes(step)),
                                style = if (current) Type.segment else Type.small,
                                color = when {
                                    current -> c.text
                                    done -> c.textDim
                                    else -> c.textMute
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                if (state.step == ResetUi.Step.REPLUG) {
                    AppButton(
                        text = stringResource(R.string.reset_stop_waiting),
                        onClick = { device.stopWaitingForReplug() },
                        modifier = Modifier.fillMaxWidth().testTag("reset_stop_waiting"),
                    )
                }
            }
            is ResetUi.Result -> {
                val hasBackup = state.backupFile != null
                ResetSheetHeader(
                    title = stringResource(R.string.reset_sent_title),
                    subtitle = dacName,
                    icon = MaterialIcons.Outlined.Restore,
                    tint = c.ok,
                )
                ResetAccentCard(accentColor = c.ok) {
                    if (!hasBackup) {
                        Text(
                            stringResource(R.string.reset_done_no_backup),
                            style = Type.notice,
                            color = c.text,
                            modifier = Modifier.testTag("reset_done_no_backup"),
                        )
                    } else if (state.changes.isEmpty()) {
                        Text(
                            stringResource(R.string.reset_unchanged),
                            style = Type.notice,
                            color = c.text,
                            modifier = Modifier.testTag("reset_unchanged"),
                        )
                    } else {
                        Text(stringResource(R.string.reset_changed), style = Type.paramLabel, color = c.textDim)
                        Text(
                            state.changes.joinToString("\n") { CoreText.translateResetLine(context, it) },
                            style = Type.small,
                            color = c.text,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(Radii.M))
                                .background(c.surface2)
                                .border(1.dp, c.grid, RoundedCornerShape(Radii.M))
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                .testTag("reset_changes"),
                        )
                    }
                    state.sentNote?.let { Text(it, style = Type.small, color = c.textDim) }
                    state.backupFile?.let { file ->
                        ResetNoteRow(
                            icon = MaterialIcons.Outlined.Save,
                            iconTint = c.ok,
                            text = stringResource(R.string.reset_copy_saved_before, file),
                        )
                    }
                }
                if (hasBackup && state.changes.isNotEmpty()) {
                    AppButton(
                        text = stringResource(R.string.reset_write_back),
                        onClick = { device.restoreAfterFactoryReset() },
                        modifier = Modifier.fillMaxWidth().testTag("reset_restore"),
                        primary = true,
                    )
                }
                AppButton(
                    text = stringResource(R.string.action_done),
                    onClick = { device.dismissFactoryReset() },
                    modifier = Modifier.fillMaxWidth().testTag("reset_done"),
                    primary = !hasBackup || state.changes.isEmpty(),
                )
            }
            ResetUi.Restoring -> {
                ResetSheetHeader(
                    title = stringResource(R.string.reset_restoring_title),
                    subtitle = dacName,
                    icon = MaterialIcons.Rounded.Sync,
                    tint = c.accent,
                )
                ProtoCard(spacing = 8.dp) {
                    Text(
                        stringResource(if (device.resetIsWalkPlay) R.string.reset_restoring_walkplay else R.string.reset_restoring_fiio),
                        style = Type.notice,
                        color = c.text,
                    )
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(99.dp)),
                        color = c.accent,
                        trackColor = c.track,
                    )
                }
            }
            is ResetUi.Restored -> {
                val statusColor = if (state.ok) c.ok else c.accent
                ResetSheetHeader(
                    title = stringResource(if (state.ok) R.string.reset_restored_title else R.string.reset_restored_partial_title),
                    subtitle = dacName,
                    icon = MaterialIcons.Outlined.Restore,
                    tint = statusColor,
                )
                ResetAccentCard(accentColor = statusColor) {
                    Text(
                        stringResource(if (state.ok) R.string.reset_restored_ok else R.string.reset_restored_partial),
                        style = Type.notice,
                        color = c.text,
                    )
                    Text(
                        state.lines.joinToString("\n") { CoreText.translateResetLine(context, it) },
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        lineHeight = 14.sp,
                        color = c.textDim,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(Radii.M))
                            .background(c.surface2)
                            .border(1.dp, c.grid, RoundedCornerShape(Radii.M))
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                            .testTag("reset_restore_lines"),
                    )
                }
                AppButton(
                    text = stringResource(R.string.action_done),
                    onClick = { device.dismissFactoryReset() },
                    modifier = Modifier.fillMaxWidth().testTag("reset_done"),
                    primary = true,
                )
            }
            is ResetUi.Failed -> {
                ResetSheetHeader(
                    title = stringResource(R.string.reset_stopped_title),
                    subtitle = dacName,
                    icon = MaterialIcons.Rounded.Close,
                    tint = c.accent,
                )
                ResetAccentCard(accentColor = c.accent) {
                    Text(
                        state.reason.asString(),
                        style = Type.notice,
                        color = c.text,
                        modifier = Modifier.testTag("reset_failed"),
                    )
                    Text(
                        stringResource(if (state.sent) R.string.reset_stopped_sent else R.string.reset_stopped_nothing_sent),
                        style = Type.small,
                        color = c.textDim,
                    )
                    state.backupFile?.let {
                        ResetNoteRow(
                            icon = MaterialIcons.Outlined.Save,
                            iconTint = c.ok,
                            text = stringResource(R.string.reset_copy_saved, it),
                        )
                    }
                }
                if (state.canRestore) {
                    AppButton(
                        text = stringResource(R.string.reset_write_back),
                        onClick = { device.restoreAfterFactoryReset() },
                        modifier = Modifier.fillMaxWidth().testTag("reset_restore"),
                        primary = true,
                    )
                }
                AppButton(
                    text = stringResource(R.string.action_done),
                    onClick = { device.dismissFactoryReset() },
                    modifier = Modifier.fillMaxWidth().testTag("reset_done"),
                    primary = !state.canRestore,
                )
            }
        }
    }
}

@Composable
private fun ResetSheetHeader(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
) {
    val c = pal
    val badgeShape = RoundedCornerShape(Radii.M)
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            Modifier
                .size(38.dp)
                .clip(badgeShape)
                .background(tint.copy(alpha = 0.14f))
                .border(1.dp, tint.copy(alpha = 0.42f), badgeShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            SheetTitle(title)
            Text(subtitle, style = Type.small, color = c.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun ResetAccentCard(
    accentColor: Color,
    content: @Composable () -> Unit,
) {
    val c = pal
    val shape = RoundedCornerShape(Radii.L)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .lift(shape, Lift.CARD)
            .clip(shape)
            .background(c.surface)
            .border(1.dp, c.grid, shape)
            .drawBehind {
                drawRect(accentColor, topLeft = Offset.Zero, size = Size(3.dp.toPx(), size.height))
            }
            .padding(start = 14.dp, end = 12.dp, top = 10.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        content()
    }
}

@Composable
private fun ResetNoteRow(
    icon: ImageVector,
    iconTint: Color,
    text: String,
) {
    val c = pal
    val shape = RoundedCornerShape(Radii.M)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(c.surface2)
            .border(1.dp, c.grid, shape)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(16.dp))
        Text(text, style = Type.small, color = c.textDim, modifier = Modifier.weight(1f))
    }
}

@Composable
fun WelcomeOnboardingDialog(
    device: DeviceController,
    onGrantUsb: () -> Unit,
    onDoneToHeadphones: () -> Unit,
    onUseFlat: (() -> Unit)? = null,
) {
    val c = pal
    val subShape = RoundedCornerShape(Radii.M)
    val statusText = when (device.link) {
        Link.CONNECTED -> stringResource(R.string.onboarding_dac_connected, device.protocol.caps.name)
        Link.NEEDS_PERMISSION -> stringResource(R.string.onboarding_dac_permission)
        Link.NO_DAC -> stringResource(R.string.onboarding_dac_none)
    }
    val statusColor = when (device.link) {
        Link.CONNECTED -> c.ok
        Link.NEEDS_PERMISSION -> c.accent
        Link.NO_DAC -> c.textMute
    }
    val stepLines = stringResource(R.string.onboarding_body)
        .lines()
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .map { it.replaceFirst(Regex("^\\d+\\.\\s*"), "") }

    ProtoDialog(
        onDismiss = onDoneToHeadphones,
        title = stringResource(R.string.onboarding_title),
        icon = MaterialIcons.Outlined.GraphicEq,
        modifier = Modifier.testTag("onboarding_dialog"),
    ) {
        // Live DAC connection status card with StatusLed dot
        Column(
            Modifier
                .fillMaxWidth()
                .clip(subShape)
                .background(c.surface2)
                .border(1.dp, c.grid, subShape)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Canvas(Modifier.size(8.dp)) {
                    val r = size.minDimension / 2f
                    if (device.link == Link.NO_DAC) {
                        drawCircle(statusColor, r - 0.8.dp.toPx(), style = Stroke(1.5.dp.toPx()))
                    } else {
                        drawCircle(statusColor, r)
                    }
                }
                Text(
                    statusText,
                    style = Type.segment,
                    color = if (device.link == Link.NO_DAC) c.textDim else statusColor,
                    modifier = Modifier.weight(1f),
                )
            }
            if (device.link == Link.NEEDS_PERMISSION) {
                AppButton(
                    text = stringResource(R.string.onboarding_grant_usb),
                    onClick = onGrantUsb,
                    modifier = Modifier.fillMaxWidth().testTag("onboarding_grant_usb"),
                    primary = true,
                )
            }
        }

        // Structured 3-step quick-start guide
        Column(
            Modifier
                .fillMaxWidth()
                .clip(subShape)
                .background(c.surface2)
                .border(1.dp, c.grid, subShape)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            stepLines.forEachIndexed { idx, line ->
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        Modifier
                            .padding(top = 1.dp)
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(c.accent.copy(alpha = 0.16f))
                            .border(1.dp, c.accent.copy(alpha = 0.4f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("${idx + 1}", style = Type.small, color = c.accent)
                    }
                    Text(line, style = Type.notice, color = c.textDim, modifier = Modifier.weight(1f))
                }
            }
        }

        AppButton(
            text = stringResource(R.string.onboarding_pick_headphones),
            onClick = onDoneToHeadphones,
            modifier = Modifier.fillMaxWidth().testTag("onboarding_pick_headphones"),
            primary = device.link != Link.NEEDS_PERMISSION,
        )
        if (onUseFlat != null) {
            AppButton(
                text = stringResource(R.string.onboarding_use_flat),
                onClick = onUseFlat,
                modifier = Modifier.fillMaxWidth().testTag("onboarding_use_flat"),
                primary = false,
            )
        }
    }
}

@Composable
fun SaveProfileDialog(
    suggestedName: String,
    headphoneSubtitle: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    val c = pal
    val focus = remember { FocusRequester() }
    var text by remember(suggestedName) { mutableStateOf(TextFieldValue(suggestedName, TextRange(0, suggestedName.length))) }
    val commit = { onSave(text.text.trim().take(AppModel.NAME_MAX).ifEmpty { suggestedName }) }

    ProtoDialog(
        onDismiss = onDismiss,
        title = stringResource(R.string.tune_save_dialog_title),
        icon = MaterialIcons.Outlined.Save,
        modifier = Modifier.testTag("save_profile_dialog"),
    ) {
        Text(stringResource(R.string.tune_save_dialog_hint), style = Type.small, color = c.textDim)
        if (headphoneSubtitle.isNotBlank()) Text(headphoneSubtitle, style = Type.small, color = c.accent)
        OutlinedTextField(
            value = text,
            onValueChange = { next -> text = if (next.text.length <= AppModel.NAME_MAX) next else next.copy(text = next.text.take(AppModel.NAME_MAX)) },
            label = { Text(stringResource(R.string.tune_save_name_label)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { commit() }),
            shape = FIELD,
            modifier = Modifier.fillMaxWidth().focusRequester(focus).testTag("save_profile_name_input"),
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AppButton(
                text = stringResource(R.string.action_cancel),
                onClick = onDismiss,
                modifier = Modifier.weight(1f).testTag("save_profile_cancel"),
            )
            AppButton(
                text = stringResource(R.string.action_save),
                onClick = commit,
                primary = true,
                modifier = Modifier.weight(1f).testTag("save_profile_confirm"),
            )
        }
    }
    LaunchedEffect(Unit) { val _ = runCatching { focus.requestFocus() } }
}

@Composable
fun SaveChangesDialog(
    profileName: String,
    suggestedNewName: String,
    editedParts: AppModel.EditedParts,
    onDismiss: () -> Unit,
    onOverwrite: () -> Unit,
    onSaveAsNew: (String) -> Unit,
) {
    val c = pal
    var text by remember(suggestedNewName) { mutableStateOf(TextFieldValue(suggestedNewName, TextRange(0, suggestedNewName.length))) }
    var quickTapHint by remember { mutableStateOf(false) }
    LaunchedEffect(quickTapHint) {
        if (!quickTapHint) return@LaunchedEffect
        delay(1600L)
        quickTapHint = false
    }
    val parts = listOfNotNull(
        if (editedParts.eq) stringResource(R.string.save_changes_part_eq) else null,
        if (editedParts.headphone) stringResource(R.string.save_changes_part_headphones) else null,
        if (editedParts.dacSettings) stringResource(R.string.save_changes_part_dac) else null,
    )
    val commitAsNew = { onSaveAsNew(text.text.trim().take(AppModel.NAME_MAX).ifEmpty { suggestedNewName }) }

    ProtoDialog(
        onDismiss = onDismiss,
        title = stringResource(R.string.save_changes_title),
        icon = MaterialIcons.Outlined.Save,
        modifier = Modifier.testTag("save_changes_dialog"),
    ) {
        if (parts.isNotEmpty()) {
            Text(stringResource(R.string.save_changes_summary, parts.joinToString(" · ")), style = Type.small, color = c.accent)
        }
        HoldAppButton(
            text = if (quickTapHint) stringResource(R.string.save_changes_hold_hint) else stringResource(R.string.save_changes_overwrite, profileName),
            onConfirm = onOverwrite,
            onQuickTap = { quickTapHint = true },
            modifier = Modifier.fillMaxWidth().testTag("save_changes_overwrite"),
            primary = true,
        )
        Text(stringResource(R.string.save_changes_new_hint), style = Type.small, color = c.textDim)
        OutlinedTextField(
            value = text,
            onValueChange = { next -> text = if (next.text.length <= AppModel.NAME_MAX) next else next.copy(text = next.text.take(AppModel.NAME_MAX)) },
            label = { Text(stringResource(R.string.tune_save_name_label)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { commitAsNew() }),
            shape = FIELD,
            modifier = Modifier.fillMaxWidth().testTag("save_changes_name_input"),
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AppButton(
                text = stringResource(R.string.action_cancel),
                onClick = onDismiss,
                modifier = Modifier.weight(1f).testTag("save_changes_cancel"),
            )
            AppButton(
                text = stringResource(R.string.save_changes_save_as_new),
                onClick = commitAsNew,
                primary = true,
                modifier = Modifier.weight(1f).testTag("save_changes_as_new"),
            )
        }
    }
}
