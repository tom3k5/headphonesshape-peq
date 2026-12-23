package io.github.tom3k5.headphonesshapepeq.ui.sheets

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import io.github.tom3k5.headphonesshapepeq.R
import io.github.tom3k5.headphonesshapepeq.ui.CoreText
import io.github.tom3k5.headphonesshapepeq.ui.UiText
import io.github.tom3k5.headphonesshapepeq.ui.asString
import io.github.tom3k5.headphonesshapepeq.ui.AppButton
import io.github.tom3k5.headphonesshapepeq.ui.Grid
import io.github.tom3k5.headphonesshapepeq.ui.HoldAppButton
import io.github.tom3k5.headphonesshapepeq.ui.Radii
import io.github.tom3k5.headphonesshapepeq.ui.Type
import io.github.tom3k5.headphonesshapepeq.ui.pal
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.tom3k5.headphonesshapepeq.billing.Entitlement
import io.github.tom3k5.headphonesshapepeq.billing.FeatureGate
import io.github.tom3k5.headphonesshapepeq.core.ApoText
import io.github.tom3k5.headphonesshapepeq.core.OpraCatalog
import io.github.tom3k5.headphonesshapepeq.core.BuildChannel
import io.github.tom3k5.headphonesshapepeq.core.EqExport
import io.github.tom3k5.headphonesshapepeq.core.ExportFormat
import io.github.tom3k5.headphonesshapepeq.core.ProfileHeadphone
import io.github.tom3k5.headphonesshapepeq.core.Proven
import io.github.tom3k5.headphonesshapepeq.core.DacImport
import io.github.tom3k5.headphonesshapepeq.core.ImportedEq
import io.github.tom3k5.headphonesshapepeq.core.native.FiioReset
import io.github.tom3k5.headphonesshapepeq.core.native.TesterAnswers
import io.github.tom3k5.headphonesshapepeq.core.native.WalkPlayReset
import io.github.tom3k5.headphonesshapepeq.model.AppModel
import io.github.tom3k5.headphonesshapepeq.model.DacEditor
import io.github.tom3k5.headphonesshapepeq.model.ImportFile
import io.github.tom3k5.headphonesshapepeq.model.Importer
import io.github.tom3k5.headphonesshapepeq.ui.kit.ProfileIcons
import io.github.tom3k5.headphonesshapepeq.ui.kit.LocalHaptics
import io.github.tom3k5.headphonesshapepeq.ui.Lift
import io.github.tom3k5.headphonesshapepeq.ui.lift
import io.github.tom3k5.headphonesshapepeq.ui.sink
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.unit.em
import kotlinx.coroutines.delay
import io.github.tom3k5.headphonesshapepeq.ui.tune.Param
import io.github.tom3k5.headphonesshapepeq.usb.DeviceController
import io.github.tom3k5.headphonesshapepeq.usb.Link
import io.github.tom3k5.headphonesshapepeq.usb.ResetUi
import io.github.tom3k5.headphonesshapepeq.usb.ReportLink
import io.github.tom3k5.headphonesshapepeq.usb.TestWatch
import io.github.tom3k5.headphonesshapepeq.usb.UsbLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import io.github.tom3k5.headphonesshapepeq.core.isShelf

/** Text fields in sheets and dialogs: the M corner of the app instead of the Material 4 dp. */
internal val FIELD = RoundedCornerShape(Radii.M)

/** The bottom sheets of the app. */
sealed interface Sheet {
    data class Edit(val id: String) : Sheet
    data object New : Sheet
    data class AutoEq(val forTune: Boolean = false) : Sheet
    data object Headphones : Sheet
    data class Value(val param: Param) : Sheet
    data class BandActions(val index: Int) : Sheet
    data class SendFailure(val reason: UiText?) : Sheet
    /** REPORT THIS DAC: a USB audio device HeadphonesShape PEQ does not support ([ReportSheet]). */
    data class Report(val dac: io.github.tom3k5.headphonesshapepeq.usb.UnknownDac) : Sheet
    /** Google Play one-time Pro Lifetime upgrade paywall ([io.github.tom3k5.headphonesshapepeq.billing.ProUpgradeSheet]). */
    data object ProUpgrade : Sheet
}

/** A Material 3 bottom sheet whose contents keep their test tags as resource ids (it is its own window). [dismissible] false: a swipe, the scrim and BACK leave it open (the factory reset while it runs). */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun SheetFrame(onDismiss: () -> Unit, dismissible: Boolean = true, doneHandle: Boolean = false, content: @Composable () -> Unit) {
    val state = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        confirmValueChange = { dismissible || it != SheetValue.Hidden },
    )
    val scope = rememberCoroutineScope()
    // [doneHandle]: the grab handle is a wider pressed-in pill with an orange DONE in it (maintainer 16.11.2026): tap it or pull the sheet down.
    // It is the sheet's first row, not Material's dragHandle: in that slot Material wraps it in a clickable of its own, two clickables on one spot
    // (Google Play pre-launch report 1.8.3: "Multiple clickable items share this location").
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = state,
        dragHandle = if (doneHandle) null else ({ BottomSheetDefaults.DragHandle() }),
    ) {
        if (doneHandle) DoneHandle { scope.launch { state.hide() }.invokeOnCompletion { onDismiss() } }
        Column(
            Modifier
                .fillMaxWidth()
                .semantics { testTagsAsResourceId = true }
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Grid.SIDE)
                .padding(bottom = Grid.SIDE)
                .navigationBarsPadding()
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(Grid.GAP),
        ) { content() }
    }
}

@Composable
internal fun SheetTitle(text: String) {
    Text(text, style = Type.rowName, color = pal.text)
}

/**
 * NAME, HEADPHONES, the ICON card (opens the icon board), SHARE, SAVE .TXT, DUPLICATE, CLEAR EQ. Every change is saved as you type. DONE is the
 * grab handle (maintainer 16.11.2026: no DONE or REORDER PROFILES buttons; the icons get the room).
 */
@Composable
fun EditSheet(
    model: AppModel,
    id: String,
    onDone: () -> Unit,
    onSaveExport: (profileId: String, fileName: String, format: ExportFormat) -> Unit,
    featureGate: FeatureGate = FeatureGate(Entitlement.Pro),
    onUpgradePro: () -> Unit = {},
) {
    val p = model.byId(id) ?: return onDone()
    val context = LocalContext.current
    var name by remember(id) { mutableStateOf(p.name) }
    // what an emptied field falls back to: the name the sheet opened with, not the last letter left on the way to empty ("Bass" cleared ended as "B")
    val openedName = remember(id) { p.name }
    var sub by remember(id) { mutableStateOf(p.subtitle) }
    val sharePreamp = runCatching { p.effectivePreampDb(model.protocol.shelfForm) }.getOrNull()
    val haptics = LocalHaptics.current
    val scope = rememberCoroutineScope()
    var board by remember(id) { mutableStateOf(false) }
    // the big icon pops when the board sets a new one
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
        if (board) IconBoard(
            icon,
            onPick = { n ->
                model.setIcon(id, n)
                haptics.tap()
                scope.launch {
                    pop.snapTo(0.8f)
                    pop.animateTo(1f, tween(420, easing = CubicBezierEasing(0.34f, 1.6f, 0.64f, 1f)))
                }
            },
            onDismiss = { board = false },
        )
        Row(horizontalArrangement = Arrangement.spacedBy(Grid.GAP)) {
            AppButton(
                stringResource(R.string.edit_share),
                onClick = {
                    if (!featureGate.canExportFiles) {
                        onUpgradePro()
                        return@AppButton
                    }
                    val cur = model.byId(id) ?: return@AppButton
                    val body = runCatching { ApoText.formatProfile(cur, model.protocol) }.getOrNull() ?: return@AppButton
                    val attribution = OpraCatalog.attributionLines(
                        cur,
                        io.github.tom3k5.headphonesshapepeq.model.OpraRepository.cachedCatalog(),
                        includeRepositoryUri = !io.github.tom3k5.headphonesshapepeq.BuildConfig.IS_PLAY_DISTRIBUTION,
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
                    if (!featureGate.canExportFiles) {
                        onUpgradePro()
                        return@AppButton
                    }
                    val cur = model.byId(id) ?: return@AppButton
                    // the system file dialog and its answer live in MainActivity, which survives this sheet (and process death)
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
                    if (!featureGate.canExportFiles) {
                        onUpgradePro()
                        return@AppButton
                    }
                    val cur = model.byId(id) ?: return@AppButton
                    onSaveExport(id, EqExport.fileNameFor(cur.name, ExportFormat.EASYEFFECTS_JSON), ExportFormat.EASYEFFECTS_JSON)
                },
                enabled = sharePreamp != null,
                modifier = Modifier.weight(1f).testTag("edit_save_easyeffects"),
            )
            AppButton(
                stringResource(R.string.edit_save_biquad),
                onClick = {
                    if (!featureGate.canExportFiles) {
                        onUpgradePro()
                        return@AppButton
                    }
                    val cur = model.byId(id) ?: return@AppButton
                    onSaveExport(id, EqExport.fileNameFor(cur.name, ExportFormat.BIQUAD_SOS), ExportFormat.BIQUAD_SOS)
                },
                enabled = sharePreamp != null,
                modifier = Modifier.weight(1f).testTag("edit_save_biquad"),
            )
        }
        if (p.headphone?.opraEqId != null || p.simulatedModel?.opraEqId != null) {
            Text(stringResource(R.string.opra_export_attribution), style = Type.small, color = pal.textDim)
        }
        if (sharePreamp == null) Text(stringResource(R.string.edit_cannot_share))
        val clear = model.byId(id)?.let { model.isClear(it) } ?: true
        Row(horizontalArrangement = Arrangement.spacedBy(Grid.GAP)) {
            AppButton(
                stringResource(R.string.edit_duplicate),
                {
                    if (!featureGate.canSaveNewCustomProfile(model.customProfileCount())) {
                        onUpgradePro()
                    } else {
                        model.duplicate(id)
                        onDone()
                    }
                },
                Modifier.weight(1f).testTag("edit_duplicate"),
            )
            AppButton(stringResource(R.string.action_clear_eq), { model.clearEq(id); onDone() }, Modifier.weight(1f).testTag("edit_clear"), enabled = !clear)
        }
    }
}

/** The grab handle with DONE (88 x 26 dp pressed-in pill, a 48 dp tall target): tap = close; the sheet still follows a pull down. */
@Composable
internal fun DoneHandle(onDone: () -> Unit) {
    val c = pal
    val haptics = LocalHaptics.current
    val pill = RoundedCornerShape(13.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clickable(role = Role.Button) { haptics.tap(); onDone() }
            .testTag("sheet_done"),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(88.dp, 26.dp).clip(pill).background(c.track).sink(pill), contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.action_done), style = Type.small.copy(letterSpacing = 0.16.em), color = c.accent, maxLines = 1)
        }
    }
}

/** ICON: one 96 dp card - the label and the icon's name on the left, the icon big (40 dp on a 68 dp raised tile) on the right; tap = the icon board. */
@Composable
private fun IconCard(icon: String, scale: () -> Float, onClick: () -> Unit) {
    val c = pal
    val card = RoundedCornerShape(Radii.L)
    val tile = RoundedCornerShape(18.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .height(96.dp)
            .lift(card, Lift.CARD)
            .clip(card)
            .background(c.surface2)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(start = Grid.TEXT, end = 14.dp)
            .testTag("edit_icon_card"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.edit_icon), style = Type.label, color = c.textDim, maxLines = 1)
            Text(stringResource(ProfileIcons.descriptionRes(icon)).uppercase(), style = Type.value, color = c.text, maxLines = 1)
        }
        Box(
            Modifier
                .size(68.dp)
                .graphicsLayer { val s = scale(); scaleX = s; scaleY = s }
                .lift(tile, Lift.RAISED)
                .background(c.surface, tile),
            contentAlignment = Alignment.Center,
        ) {
            Icon(ProfileIcons.of(icon), contentDescription = null, tint = c.text, modifier = Modifier.size(40.dp))
        }
    }
}

/**
 * The icon board: a half-screen sheet over EDIT PROFILE with only the icons (6 columns, 54 dp cells, 30 dp glyphs, the current one on the orange
 * pill), its own DONE handle and dim. A pick sets the icon and the board closes 140 ms later; back or a pull down closes the board first.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
private fun IconBoard(current: String, onPick: (String) -> Unit, onDismiss: () -> Unit) {
    val c = pal
    val state = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    val scope = rememberCoroutineScope()
    val close = { scope.launch { state.hide() }.invokeOnCompletion { onDismiss() }; Unit }
    val shown = ProfileIcons.shown(current)
    var picked by remember { mutableStateOf(false) }
    val cell = RoundedCornerShape(Radii.M)
    // DONE as the first row, not in Material's dragHandle slot (see [SheetFrame])
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = state, dragHandle = null) {
        DoneHandle(close)
        Column(
            Modifier
                .fillMaxWidth()
                .semantics { testTagsAsResourceId = true }
                // 7 rows of icons are ~480 dp: a landscape or split-screen window is shorter, and the last rows must still be reachable (review 18.11.2026)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Grid.SIDE)
                .padding(bottom = 20.dp)
                .navigationBarsPadding()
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
                                .height(54.dp)
                                .let { if (sel) it.lift(cell, Lift.RAISED) else it }
                                .clip(cell)
                                // the chosen icon is orange, like every other selection in the app
                                .background(if (sel) c.accent else c.surface2)
                                .clickable {
                                    if (picked) return@clickable
                                    picked = true
                                    onPick(n)
                                    scope.launch { delay(140); state.hide() }.invokeOnCompletion { onDismiss() }
                                }
                                .semantics { selected = sel }
                                .testTag("icon_$n"),
                            contentAlignment = Alignment.Center,
                        ) { Icon(v, stringResource(ProfileIcons.descriptionRes(n)), Modifier.size(30.dp), tint = if (sel) c.onAccent else c.textDim) }
                    }
                    repeat(6 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

/** FLAT (one 1 kHz band), PASTE (clipboard APO / AutoEQ / EQ by Ear JSON), OPEN FILE (a .txt), RESTORE FROM BACKUP (every profile of a BACKUP file, added; owner 27.11.2026), FROM DAC (the library profile for what plays, or a new one). The profile opens in Tune. */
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
    // The shell restores the pick. This sheet only opens after the library has loaded.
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
    val dacImport = if (device.link == Link.CONNECTED && snapshot != null)
        snapshot.importExact() else null
    SheetFrame(onDone) {
        // Read again when the sheet's window has the focus back: open the sheet, see nothing to paste, copy the text in the browser, return - PASTE stayed
        // dead until the sheet was closed and opened again. (The system gives the clipboard only to the focused window, so the read waits for the focus.)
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
                // A copied file uses the bounded content stream, never an unbounded conversion to text.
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
        Option(stringResource(R.string.new_flat), stringResource(R.string.new_flat_detail), true, "new_empty") {
            if (!featureGate.canSaveNewCustomProfile(model.customProfileCount())) {
                onUpgradePro()
            } else {
                model.create(listOf(model.flatBand()), null, headphone = connectedHeadphone, dacSettings = currentDacSettings)
                onDone()
            }
        }
        // Nothing left after the fit (every line unreadable, or every filter one this DAC does not take): PASTE says why and stays off, as OPEN FILE and a
        // shared file do - it never makes a profile with no band (review 18.11.2026).
        val c = clip?.takeIf { it.first.bands.isNotEmpty() }
        val nothing = clip?.takeIf { it.first.bands.isEmpty() }
        val shown = published
        Option(
            stringResource(R.string.new_paste),
            when {
                c != null && c.second == null -> pluralStringResource(R.plurals.new_paste_filters, c.first.bands.size, c.first.bands.size)
                c != null -> pluralStringResource(R.plurals.new_paste_filters_report, c.first.bands.size, c.first.bands.size, c.second!!.asString())
                nothing?.second != null -> stringResource(R.string.import_nothing_report, nothing.second!!.asString())
                nothing != null -> stringResource(R.string.import_nothing)
                else -> stringResource(R.string.new_paste_empty)
            },
            c != null && focused && shown == generation,
            "new_paste",
        ) {
            if (shown != generation || target != model.importTarget) return@Option
            val (eq, _) = c ?: return@Option
            if (!featureGate.canSaveNewCustomProfile(model.customProfileCount())) {
                onUpgradePro()
            } else {
                model.create(eq.bands, eq.preampDb, headphone = connectedHeadphone, dacSettings = currentDacSettings)
                onDone()
            }
        }
        Option(
            stringResource(R.string.new_open_file),
            fileMessage?.asString() ?: if (reading) stringResource(R.string.new_open_file_reading) else stringResource(R.string.new_open_file_detail),
            !reading,
            "new_file",
        ) {
            if (!featureGate.canSaveNewCustomProfile(model.customProfileCount())) {
                onUpgradePro()
            } else {
                fileMessage = null
                onPickFile()
            }
        }
        Option(
            stringResource(R.string.new_autoeq),
            stringResource(R.string.new_autoeq_detail),
            true,
            "new_autoeq",
            onAutoEq,
        )
        // the way back of the Library's BACKUP: the sheet closes, the system picker opens, the snackbar says what came in
        Option(stringResource(R.string.library_restore_backup), stringResource(R.string.new_restore_backup_detail), true, "new_backup") {
            if (!featureGate.canImportMultiProfileBackup) onUpgradePro() else onRestoreBackup()
        }
        Option(
            stringResource(R.string.new_from_dac),
            when (dacImport) {
                is DacImport.Ready -> dacImport.warning?.let { stringResource(R.string.new_from_dac_warning, UiText.Core(it).asString()) }
                    ?: stringResource(R.string.new_from_dac_detail)
                is DacImport.Rejected -> snapshot!!.refusalText(dacImport).asString()
                null -> stringResource(R.string.new_from_dac_connect)
            },
            dacImport is DacImport.Ready,
            "new_dac",
        ) {
            // The profile the DAC content already has in the library opens; a new one only when there is none.
            if (dacImport is DacImport.Ready) editor.openFromDac()
            onDone()
        }
    }
}

@Composable
private fun Option(title: String, detail: String, enabled: Boolean, tag: String, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Column(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clip(RoundedCornerShape(Radii.L))
            .background(c.surfaceContainerHigh)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag(tag),
    ) {
        Text(title, style = Type.rowName, color = if (enabled) c.onSurface else c.onSurface.copy(alpha = 0.38f))
        Text(detail, style = MaterialTheme.typography.bodySmall, color = if (enabled) c.onSurfaceVariant else c.onSurfaceVariant.copy(alpha = 0.5f))
    }
}

/** A typed value: the system numeric keyboard, Done = set (clamped and quantized to the device range; a Q is only clamped, and Done on an unchanged Q keeps the stored precision). */
@Composable
fun ValueSheet(model: AppModel, param: Param, onDone: () -> Unit) {
    val p = model.effectiveProfile ?: return onDone()
    val i = model.selectedBand
    val b = p.bands.getOrNull(i)
    if (param != Param.PREAMP && b == null) return onDone()
    // The stored value opens as it is, even one outside the range (a preserved import): Done unchanged then keeps it.
    val start = if (param == Param.PREAMP) p.preampDb?.let { stored ->
        when {
            !model.protocol.preampFits(p.bands, stored) -> stored
            model.protocol.usesWalkPlayRules -> model.shownPreamp(p)
            else -> model.protocol.heldPreamp(stored)
        }
    } ?: runCatching { model.shownPreamp(p) }.getOrNull() else param.of(b!!)
    if (start == null) {
        SheetFrame(onDone) {
            SheetTitle(stringResource(R.string.param_preamp))
            Text(stringResource(R.string.value_auto_unavailable))
            AppButton(stringResource(R.string.action_close), onDone, Modifier.fillMaxWidth(), primary = true)
        }
        return
    }
    // A DAC that keeps a whole-dB preamp only: the field opens as -4, not -4.0, and a typed fraction says what is saved (below).
    val wholeDb = param == Param.PREAMP && model.protocol.preampStep == 1.0
    val initial = param.edit(start, wholeDb) // the preamp in full when it is not on a 0.1 step (Param.edit)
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
            (band != null && (model.selectedBand != band.first || live.bands.getOrNull(band.first)?.id != band.second))) {
            onDone()
            return@commit
        }
        if (param == Param.PREAMP) {
            // Nothing typed: write nothing; a stored value the device would not take stays open with the planner's reason.
            // Typed text goes to the setter exactly as validated (it does its own 0.1 rounding); if it is not applied the
            // sheet stays open. The sheet never closes after an edit that was not applied.
            val typed = text.text.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() }
            if (text.text == opening.third) {
                val why = live.preampDb?.let { model.storedPreampRefusal(live.bands, it) }
                if (why == null) onDone() else { reason = why; invalid = true }
            } else if (typed == null) {
                reason = UiText.res(R.string.preamp_enter_number)
                invalid = true
            } else if (model.setPreamp(typed)) {
                onDone()
            } else {
                reason = model.preampRefusal(live.bands, typed) ?: UiText.res(R.string.preamp_enter_in_range)
                invalid = true
            }
            return@commit
        }
        // The field shows the value rounded (a Q with two decimals, a gain with one, a frequency in whole Hz); Done on that text, untouched, keeps the stored
        // value: a Q of 0.707 is not rounded to 0.71, a gain read from a DAC (-2.30078125) is not rewritten as -2.3 with an UNDO step and an EDITED card, and
        // a value kept from an import outside this DAC's range is not pulled into it.
        if (band != null && text.text == opening.third) {
            onDone()
            return@commit
        }
        val parsed = param.parse(text.text, model.protocol.caps, band?.let { live.bands.getOrNull(it.first)?.type })
        if (parsed == null || band == null) {
            invalid = true
        } else {
            model.setBand(band.first, param.set(live.bands[band.first], parsed))
            onDone()
        }
    }
    SheetFrame(onDone) {
        SheetTitle(if (param == Param.PREAMP) stringResource(R.string.param_preamp) else stringResource(R.string.value_title_band, i + 1, param.label.asString()))
        val caps = model.protocol.caps
        val shelfType = model.effectiveProfile?.bands?.getOrNull(i)?.type?.takeIf { it.isShelf }
        val range = when (param) {
            Param.FREQ -> if (caps.freqMinHz == 20.0 && caps.freqMaxHz == 20000.0) stringResource(R.string.value_range_freq)
                else stringResource(R.string.value_range_q_shelf, param.number(caps.freqMinHz), param.text(caps.freqMaxHz))
            Param.GAIN -> (shelfType?.let { caps.gainRange(it) } ?: (caps.gainMinDb..caps.gainMaxDb)).let { stringResource(R.string.value_range_gain, "%.1f".format(java.util.Locale.ROOT, it.start), "%.1f".format(java.util.Locale.ROOT, it.endInclusive)) }
            Param.Q -> caps.qRange(b!!.type).let { stringResource(R.string.value_range_q_shelf, param.number(it.start), param.number(it.endInclusive)) }
            Param.PREAMP -> if (model.protocol.usesWalkPlayRules) stringResource(R.string.value_range_preamp_whole, "%.0f".format(java.util.Locale.ROOT, model.protocol.preampMin), (if (model.protocol.preampMax > 0) "+" else "") + "%.0f".format(java.util.Locale.ROOT, model.protocol.preampMax))
                else stringResource(
                    R.string.value_range_preamp_step,
                    "%.1f".format(java.util.Locale.ROOT, model.protocol.preampMin),
                    "%.1f".format(java.util.Locale.ROOT, model.protocol.preampMax),
                    when (model.protocol.preampStep) {
                        1.0 -> "1"
                        0.5 -> "0.5"
                        else -> "0.1"
                    },
                )
        }
        // A typed fraction on a whole-dB DAC is saved rounded down (AppModel.setPreamp): say so before DONE, not after (user report 11.11.2026:
        // -3.6 became -4.0 without a word). Only for a value DONE will take; one it refuses gets the refusal instead.
        val savedAs = if (!wholeDb || invalid || text.text == opening.third) null else text.text.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() }?.let { typed ->
            val down = io.github.tom3k5.headphonesshapepeq.core.Preamp.floorTo(typed, model.protocol.preampStep)
            val bands = model.effectiveProfile?.bands
            if (bands == null || down == typed || !model.preampAccepted(bands, typed)) null else down
        }
        // A number and its unit (and the range over them) read left to right on a right-to-left phone too (Material: numbers are not mirrored)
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

/** Long-press on a band chip: BYPASS / ENABLE and DELETE. */
@Composable
fun BandSheet(model: AppModel, index: Int, onDone: () -> Unit) {
    val p = model.effectiveProfile ?: return onDone()
    val b = p.bands.getOrNull(index) ?: return onDone()
    // The band the sheet was opened for. A DAC read can put another profile on the page while the sheet is open (ValueSheet guards the same case): then the
    // buttons close the sheet and change nothing, instead of acting on band n of that other profile.
    val opened = remember { p.id to b.id }
    fun act(change: () -> Unit) {
        val live = model.effectiveProfile
        if (live?.id == opened.first && live.bands.getOrNull(index)?.id == opened.second) change()
        onDone()
    }
    SheetFrame(onDone) {
        SheetTitle(stringResource(R.string.band_title, index + 1))
        AppButton(stringResource(if (b.enabled) R.string.band_bypass else R.string.band_enable), { act { model.toggleBypass(index) } }, Modifier.fillMaxWidth().testTag("band_bypass"))
        // Saved profiles keep at least one band; an unsaved headphone session can remove its last band back to pure headphone view.
        AppButton(stringResource(R.string.band_delete), { act { model.deleteBand(index) } }, Modifier.fillMaxWidth().testTag("band_delete"), enabled = p.bands.size > 1 || model.isDraft(p))
    }
}

/** One option out of several (the DAC page's long choices): a button per option, the current one in the accent colour; picking one closes the sheet. */
@Composable
fun ChoiceSheet(title: String, options: List<String>, current: Int?, onPick: (Int) -> Unit, onDone: () -> Unit) {
    SheetFrame(onDone) {
        SheetTitle(title)
        options.forEachIndexed { i, label ->
            AppButton(label, { onPick(i); onDone() }, Modifier.fillMaxWidth().testTag("choice_option_$i"), primary = i == current)
        }
    }
}

/** FAILED - HOLD TO RETRY, quick tap: the reason and the last USB log lines. */
@Composable
fun SendFailureSheet(reason: UiText?, onDone: () -> Unit) {
    // the last USB log lines are for the maintainer: a review build shows them, a release shows the title and the reason
    val review = Proven.channel == BuildChannel.PERF
    val lines = remember { UsbLog.lines.value.takeLast(12) }
    SheetFrame(onDone) {
        SheetTitle(stringResource(R.string.send_failed_title))
        Text((reason ?: UiText.res(R.string.send_reason_unknown)).asString(), style = MaterialTheme.typography.bodyLarge)
        if (review) {
            Spacer(Modifier.height(4.dp))
            Text(
                lines.joinToString("\n").ifEmpty { "(no log lines)" },
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                lineHeight = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * The sheet of the replug test of a DAC under test ([TestWatch.guide], owner 07.12.2026), the frame and the look of the reset sheet's REPLUG step: after a verified send it asks to unplug the DAC and plug it back in (STOP WAITING closes it, the
 * watch goes on); when the app has seen the unplug and compared the read, the same sheet says whether the EQ stayed and asks what the report needs (maintainer 09.12.2026: the tone check when the band sent was the tone-check band and the DAC
 * is a USB output, then MODEL and MAKER APP WITH EQ), and REPORT opens the page (the Library card's REPORT opens this sheet). Closing it without REPORT leaves the card in the Library.
 */
@Composable
fun ReplugSheet(guide: TestWatch.Guide, onToast: (UiText) -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val base = stringResource(R.string.report_url)
    val kept = guide.kept
    // the tester's answers of this DAC (maintainer 09.12.2026): shown again from the record, kept in it as they are typed or tapped
    val opened = remember(guide.vid, guide.pid, guide.name) { TestWatch.answersOf(guide.vid, guide.pid, guide.name) }
    var model by remember(guide.vid, guide.pid, guide.name) { mutableStateOf(opened.model.orEmpty()) }
    var makerApp by remember(guide.vid, guide.pid, guide.name) { mutableStateOf(opened.makerApp.orEmpty()) }
    var tone by remember(guide.vid, guide.pid, guide.name) { mutableStateOf(opened.tone) }
    fun keep() = TestWatch.setAnswers(context.applicationContext, guide.vid, guide.pid, guide.name, TesterAnswers(model, makerApp, tone))
    // the tone check only after EQ STAYED with the tone-check band on the DAC, and only where the tones can reach the DAC: a phone speaker would play all three alike and give a false answer (the review hook shows it anyway)
    val usbOutput = rememberUsbOutput(guide)
    val toneShown = kept == true && remember(guide) { TestWatch.toneCheckAsked(guide.vid, guide.pid, guide.name) } && (usbOutput || TestWatch.reviewTone)
    SheetFrame({ TestWatch.closeGuide() }) {
        if (kept == null) {
            SheetTitle(stringResource(R.string.reset_step_replug))
            Text(stringResource(R.string.test_guide_unplug), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.testTag("test_guide_text"))
            AppButton(stringResource(R.string.reset_stop_waiting), { TestWatch.closeGuide() }, Modifier.fillMaxWidth().testTag("test_guide_stop"))
        } else {
            SheetTitle(stringResource(if (kept) R.string.test_card_kept else R.string.test_card_lost))
            Text(stringResource(if (kept) R.string.test_guide_report_kept else R.string.test_guide_report_lost), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.testTag("test_guide_text"))
            if (toneShown) ToneCheckSection(guide, tone, { tone = it; keep() }, anyOutput = TestWatch.reviewTone)
            AnswerFields(model, makerApp, { model = it; keep() }, { makerApp = it; keep() })
            AppButton(stringResource(R.string.test_card_action), { ReportLink.message(TestWatch.report(context, base, TestWatch.Card(guide.vid, guide.pid, guide.name, kept)), R.string.test_card_not_opened)?.let { onToast(UiText.res(it)) } }, Modifier.fillMaxWidth().testTag("test_guide_report"), primary = true)
        }
    }
}

/**
 * FACTORY RESET of the SnowSky Melody and Tiny A and the FiiO KA15, one sheet for the whole flow ([DeviceController.resetUi]): what may be erased and the two buttons, then the steps
 * while it runs, then what changed with the one action to write the saved copy back. It lives here, not on the DAC SETTINGS page, because the DAC leaves the bus after the
 * reset and the page leaves with it.
 */
@Composable
fun FactoryResetSheet(device: DeviceController) {
    val state = device.resetUi
    val context = androidx.compose.ui.platform.LocalContext.current
    val busy = state is ResetUi.Running || state == ResetUi.Restoring
    val close = { if (state == ResetUi.Confirm) device.cancelFactoryReset() else device.dismissFactoryReset() }
    SheetFrame(close, dismissible = !busy) {
        when (state) {
            ResetUi.Idle -> Unit
            ResetUi.Confirm -> {
                SheetTitle(stringResource(R.string.dac_factory_reset))
                val walkplay = device.resetIsWalkPlay
                val review = Proven.channel == BuildChannel.PERF
                // a review build keeps the note of :core (it names the steps it does not understand); a release says it in the words of the build
                Text(if (review) (if (walkplay) WalkPlayReset.ERASE_NOTE else FiioReset.ERASE_NOTE)
                    else stringResource(if (walkplay) R.string.reset_erase_note_walkplay else R.string.reset_erase_note_fiio), style = MaterialTheme.typography.bodyLarge)
                Text(
                    (if (walkplay) stringResource(R.string.reset_keep_plugged_walkplay) + (if (review) " The reset sequence comes from the manufacturer's web tool, not from a capture of this DAC." else "")
                    else stringResource(R.string.reset_keep_plugged_fiio) + (if (review) " The reset command comes from FiiO's own app, not from a capture of this DAC." else "")),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                AppButton(stringResource(R.string.reset_confirm), { device.confirmFactoryReset() }, Modifier.fillMaxWidth().testTag("reset_confirm"), primary = true)
                AppButton(stringResource(R.string.action_cancel), { device.cancelFactoryReset() }, Modifier.fillMaxWidth().testTag("reset_cancel"))
            }
            is ResetUi.Running -> {
                SheetTitle(stringResource(R.string.dac_factory_reset))
                Text(stringResource(when (state.step) {
                    ResetUi.Step.COPY -> R.string.reset_step_copy
                    ResetUi.Step.SEND -> R.string.reset_step_send
                    ResetUi.Step.REPLUG -> R.string.reset_step_replug
                    ResetUi.Step.WAIT -> R.string.reset_step_wait
                    ResetUi.Step.READ -> R.string.reset_step_read
                }), style = Type.segment, color = pal.text, modifier = Modifier.testTag("reset_step"))
                Text(
                    stringResource(if (state.step == ResetUi.Step.REPLUG) R.string.reset_replug_note else R.string.reset_do_not_unplug),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                // The wait for the unplug and plug-in has no time limit, so it is the one running step the owner can leave (it ends as the old time limit did: STOPPED, the saved copy can be written back).
                if (state.step == ResetUi.Step.REPLUG) AppButton(stringResource(R.string.reset_stop_waiting), { device.stopWaitingForReplug() }, Modifier.fillMaxWidth().testTag("reset_stop_waiting"))
            }
            is ResetUi.Result -> {
                SheetTitle(stringResource(R.string.reset_sent_title))
                if (state.changes.isEmpty()) Text(
                    stringResource(R.string.reset_unchanged),
                    style = MaterialTheme.typography.bodyLarge, modifier = Modifier.testTag("reset_unchanged"),
                ) else {
                    Text(stringResource(R.string.reset_changed), style = Type.label, color = pal.textDim)
                    Text(state.changes.joinToString("\n") { CoreText.translateResetLine(context, it) }, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.testTag("reset_changes"))
                }
                state.sentNote?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                Text(
                    stringResource(R.string.reset_copy_saved_before, state.backupFile),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (state.changes.isNotEmpty()) AppButton(stringResource(R.string.reset_write_back), { device.restoreAfterFactoryReset() }, Modifier.fillMaxWidth().testTag("reset_restore"), primary = true)
                AppButton(stringResource(R.string.action_done), { device.dismissFactoryReset() }, Modifier.fillMaxWidth().testTag("reset_done"))
            }
            ResetUi.Restoring -> {
                SheetTitle(stringResource(R.string.reset_restoring_title))
                Text(
                    stringResource(if (device.resetIsWalkPlay) R.string.reset_restoring_walkplay else R.string.reset_restoring_fiio),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
            is ResetUi.Restored -> {
                SheetTitle(stringResource(if (state.ok) R.string.reset_restored_title else R.string.reset_restored_partial_title))
                Text(
                    stringResource(if (state.ok) R.string.reset_restored_ok else R.string.reset_restored_partial),
                    style = MaterialTheme.typography.bodyLarge,
                )
                Text(
                    state.lines.joinToString("\n") { CoreText.translateResetLine(context, it) },
                    fontFamily = FontFamily.Monospace, fontSize = 10.sp, lineHeight = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.testTag("reset_restore_lines"),
                )
                AppButton(stringResource(R.string.action_done), { device.dismissFactoryReset() }, Modifier.fillMaxWidth().testTag("reset_done"), primary = true)
            }
            is ResetUi.Failed -> {
                SheetTitle(stringResource(R.string.reset_stopped_title))
                Text(state.reason.asString(), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.testTag("reset_failed"))
                Text(
                    stringResource(if (state.sent) R.string.reset_stopped_sent else R.string.reset_stopped_nothing_sent),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                state.backupFile?.let {
                    Text(stringResource(R.string.reset_copy_saved, it), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (state.canRestore) AppButton(stringResource(R.string.reset_write_back), { device.restoreAfterFactoryReset() }, Modifier.fillMaxWidth().testTag("reset_restore"), primary = true)
                AppButton(stringResource(R.string.action_done), { device.dismissFactoryReset() }, Modifier.fillMaxWidth().testTag("reset_done"))
            }
        }
    }
}

/** First-install welcome dialog shown once on the DAC tab: checks USB status, explains the workflow, then opens headphone selection. */
@Composable
fun WelcomeOnboardingDialog(
    device: DeviceController,
    onGrantUsb: () -> Unit,
    onDoneToHeadphones: () -> Unit,
) {
    val c = pal
    val statusText = when (device.link) {
        Link.CONNECTED -> stringResource(R.string.onboarding_dac_connected, device.protocol.caps.name)
        Link.NEEDS_PERMISSION -> stringResource(R.string.onboarding_dac_permission)
        Link.NO_DAC -> stringResource(R.string.onboarding_dac_none)
    }
    val statusColor = when (device.link) {
        Link.CONNECTED -> c.accent
        Link.NEEDS_PERMISSION -> c.text
        Link.NO_DAC -> c.textDim
    }
    AlertDialog(
        onDismissRequest = onDoneToHeadphones,
        shape = RoundedCornerShape(Radii.L),
        containerColor = c.surface2,
        titleContentColor = c.text,
        textContentColor = c.textDim,
        title = {
            Text(stringResource(R.string.onboarding_title), style = Type.profileTitle, color = c.text)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    statusText,
                    style = Type.segment,
                    color = statusColor,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(Radii.M))
                        .background(c.surface)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                )
                Text(
                    stringResource(R.string.onboarding_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.textDim,
                )
                if (device.link == Link.NEEDS_PERMISSION) {
                    AppButton(
                        stringResource(R.string.onboarding_grant_usb),
                        onClick = onGrantUsb,
                        modifier = Modifier.fillMaxWidth().testTag("onboarding_grant_usb"),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDoneToHeadphones,
                modifier = Modifier.testTag("onboarding_pick_headphones"),
            ) {
                Text(stringResource(R.string.onboarding_pick_headphones), style = Type.segment, color = c.accent)
            }
        },
        modifier = Modifier.testTag("onboarding_dialog"),
    )
}

/** Prompted when saving an unsaved EQ session to Profiles, pre-filled with a target/headphone name suggestion. */
@Composable
fun SaveProfileDialog(
    suggestedName: String,
    headphoneSubtitle: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    val c = pal
    val focus = remember { FocusRequester() }
    var text by remember(suggestedName) {
        mutableStateOf(TextFieldValue(suggestedName, TextRange(0, suggestedName.length)))
    }
    val commit = {
        val chosen = text.text.trim().take(AppModel.NAME_MAX).ifEmpty { suggestedName }
        onSave(chosen)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(Radii.L),
        containerColor = c.surface2,
        titleContentColor = c.text,
        textContentColor = c.textDim,
        title = {
            Text(stringResource(R.string.tune_save_dialog_title), style = Type.rowName, color = c.text)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(R.string.tune_save_dialog_hint), style = MaterialTheme.typography.bodySmall, color = c.textDim)
                if (headphoneSubtitle.isNotBlank()) {
                    Text(headphoneSubtitle, style = Type.small, color = c.accent)
                }
                OutlinedTextField(
                    value = text,
                    onValueChange = { next ->
                        text = if (next.text.length <= AppModel.NAME_MAX) next
                        else next.copy(text = next.text.take(AppModel.NAME_MAX))
                    },
                    label = { Text(stringResource(R.string.tune_save_name_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { commit() }),
                    shape = FIELD,
                    modifier = Modifier.fillMaxWidth().focusRequester(focus).testTag("save_profile_name_input"),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = commit, modifier = Modifier.testTag("save_profile_confirm")) {
                Text(stringResource(R.string.action_save), style = Type.segment, color = c.accent)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("save_profile_cancel")) {
                Text(stringResource(R.string.action_cancel), style = Type.segment, color = c.textDim)
            }
        },
        modifier = Modifier.testTag("save_profile_dialog"),
    )
    LaunchedEffect(Unit) { val _ = runCatching { focus.requestFocus() } }
}

/**
 * Prompted when saving an edited library profile from EQ or PROFILES: lets the user overwrite the
 * existing profile or save the working EQ + headphone + DAC settings as a new named profile.
 */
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
    var text by remember(suggestedNewName) {
        mutableStateOf(TextFieldValue(suggestedNewName, TextRange(0, suggestedNewName.length)))
    }
    var quickTapHint by remember { mutableStateOf(false) }
    LaunchedEffect(quickTapHint) {
        if (!quickTapHint) return@LaunchedEffect
        kotlinx.coroutines.delay(1600L)
        quickTapHint = false
    }
    val parts = listOfNotNull(
        if (editedParts.eq) stringResource(R.string.save_changes_part_eq) else null,
        if (editedParts.headphone) stringResource(R.string.save_changes_part_headphones) else null,
        if (editedParts.dacSettings) stringResource(R.string.save_changes_part_dac) else null,
    )
    val commitAsNew = {
        val chosen = text.text.trim().take(AppModel.NAME_MAX).ifEmpty { suggestedNewName }
        onSaveAsNew(chosen)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(Radii.L),
        containerColor = c.surface2,
        titleContentColor = c.text,
        textContentColor = c.textDim,
        title = {
            Text(stringResource(R.string.save_changes_title), style = Type.rowName, color = c.text)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (parts.isNotEmpty()) {
                    Text(
                        stringResource(R.string.save_changes_summary, parts.joinToString(" · ")),
                        style = Type.small,
                        color = c.accent,
                    )
                }
                HoldAppButton(
                    text = if (quickTapHint) stringResource(R.string.save_changes_hold_hint) else stringResource(R.string.save_changes_overwrite, profileName),
                    onConfirm = onOverwrite,
                    onQuickTap = { quickTapHint = true },
                    modifier = Modifier.fillMaxWidth().testTag("save_changes_overwrite"),
                    primary = true,
                )
                Text(stringResource(R.string.save_changes_new_hint), style = MaterialTheme.typography.bodySmall, color = c.textDim)
                OutlinedTextField(
                    value = text,
                    onValueChange = { next ->
                        text = if (next.text.length <= AppModel.NAME_MAX) next
                        else next.copy(text = next.text.take(AppModel.NAME_MAX))
                    },
                    label = { Text(stringResource(R.string.tune_save_name_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { commitAsNew() }),
                    shape = FIELD,
                    modifier = Modifier.fillMaxWidth().testTag("save_changes_name_input"),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = commitAsNew, modifier = Modifier.testTag("save_changes_as_new")) {
                Text(stringResource(R.string.save_changes_save_as_new), style = Type.segment, color = c.accent)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("save_changes_cancel")) {
                Text(stringResource(R.string.action_cancel), style = Type.segment, color = c.textDim)
            }
        },
        modifier = Modifier.testTag("save_changes_dialog"),
    )
}
