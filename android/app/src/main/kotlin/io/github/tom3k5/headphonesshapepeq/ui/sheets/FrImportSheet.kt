package io.github.tom3k5.headphonesshapepeq.ui.sheets

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.tom3k5.headphonesshapepeq.R
import io.github.tom3k5.headphonesshapepeq.billing.Entitlement
import io.github.tom3k5.headphonesshapepeq.billing.FeatureGate
import io.github.tom3k5.headphonesshapepeq.core.AutoEqTargets
import io.github.tom3k5.headphonesshapepeq.core.FrFileFormat
import io.github.tom3k5.headphonesshapepeq.core.FrImportMode
import io.github.tom3k5.headphonesshapepeq.core.FrMeasurementImport
import io.github.tom3k5.headphonesshapepeq.core.FrMeasurementRig
import io.github.tom3k5.headphonesshapepeq.core.ParsedFrCurve
import io.github.tom3k5.headphonesshapepeq.core.ProfileHeadphone
import io.github.tom3k5.headphonesshapepeq.model.AppModel
import io.github.tom3k5.headphonesshapepeq.model.Notice
import io.github.tom3k5.headphonesshapepeq.ui.AppButton
import io.github.tom3k5.headphonesshapepeq.ui.Grid
import io.github.tom3k5.headphonesshapepeq.ui.ProtoCard
import io.github.tom3k5.headphonesshapepeq.ui.ProtoSegmentedControl
import io.github.tom3k5.headphonesshapepeq.ui.Radii
import io.github.tom3k5.headphonesshapepeq.ui.ResponseThumb
import io.github.tom3k5.headphonesshapepeq.ui.Type
import io.github.tom3k5.headphonesshapepeq.ui.UiText
import io.github.tom3k5.headphonesshapepeq.ui.kit.LocalHaptics
import io.github.tom3k5.headphonesshapepeq.ui.oneDecimalDb
import io.github.tom3k5.headphonesshapepeq.ui.pal
import java.io.ByteArrayOutputStream
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val FR_PICKER_MIMES = arrayOf(
    "text/plain",
    "text/csv",
    "text/comma-separated-values",
    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
    "application/octet-stream",
    "*/*",
)

private suspend fun readFrCurveFromUri(context: Context, uri: Uri): ParsedFrCurve = withContext(Dispatchers.IO) {
    val resolver = context.contentResolver
    val displayName = runCatching {
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }.getOrNull() ?: uri.lastPathSegment
    val bytes = resolver.openInputStream(uri)?.use { input ->
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        while (true) {
            val n = input.read(buf)
            if (n < 0) break
            require(out.size() + n <= FrMeasurementImport.MAX_FILE_BYTES) { "File exceeds 4 MB limit" }
            out.write(buf, 0, n)
        }
        out.toByteArray()
    } ?: error("Unreadable file")
    FrMeasurementImport.parse(bytes, displayName)
}

@Composable
private fun rigLabel(rig: FrMeasurementRig): String = when (rig) {
    FrMeasurementRig.UNSPECIFIED -> stringResource(R.string.fr_import_rig_unspecified)
    FrMeasurementRig.GRAS_45CA -> stringResource(R.string.fr_import_rig_45ca)
    FrMeasurementRig.IEC_711 -> stringResource(R.string.fr_import_rig_711)
    FrMeasurementRig.BK_5128 -> stringResource(R.string.fr_import_rig_5128)
    FrMeasurementRig.OTHER -> stringResource(R.string.fr_import_rig_other)
}

@Composable
private fun formatLabel(format: FrFileFormat): String = when (format) {
    FrFileFormat.SQUIG_REW_CSV -> stringResource(R.string.fr_import_format_squig)
    FrFileFormat.GRAPHIC_EQ -> stringResource(R.string.fr_import_format_graphiceq)
    FrFileFormat.ASR_CSV_LR -> stringResource(R.string.fr_import_format_asr_csv)
    FrFileFormat.ASR_XLSX -> stringResource(R.string.fr_import_format_asr_xlsx)
}

/**
 * 100% offline import sheet for user-supplied FR measurement files (`squig.link`/REW CSV,
 * `AutoEq GraphicEQ.txt`, ASR CSV L/R, legacy ASR `.xlsx`) with L/R imbalance warning,
 * mandatory rig declaration, optional local target file, and DAC-bounded PEQ fitting.
 */
@Composable
fun FrImportSheet(
    model: AppModel,
    connectedHeadphone: ProfileHeadphone? = null,
    currentDacSettings: Map<String, Int> = emptyMap(),
    onDone: () -> Unit,
    featureGate: FeatureGate = FeatureGate(Entitlement.Pro),
    onUpgradePro: () -> Unit = {},
) {
    val context = LocalContext.current
    val c = pal
    val haptics = LocalHaptics.current
    val keyboard = LocalSoftwareKeyboardController.current
    val scope = rememberCoroutineScope()
    val targetDevice = model.importTarget

    var curve by remember { mutableStateOf<ParsedFrCurve?>(null) }
    var targetCurve by remember { mutableStateOf<ParsedFrCurve?>(null) }
    var mode by remember { mutableStateOf(FrImportMode.MEASUREMENT) }
    var rig by remember { mutableStateOf(FrMeasurementRig.UNSPECIFIED) }
    var readError by remember { mutableStateOf<String?>(null) }
    var targetError by remember { mutableStateOf<String?>(null) }
    var profileName by remember { mutableStateOf("") }
    var fitting by remember { mutableStateOf(false) }
    var fitResult by remember { mutableStateOf<AutoEqTargets.RetargetResult?>(null) }
    var fitFailed by remember { mutableStateOf(false) }

    val measurementPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            readError = null
            runCatching { readFrCurveFromUri(context.applicationContext, uri) }
                .onSuccess { parsed ->
                    curve = parsed
                    mode = parsed.defaultMode
                    profileName = parsed.suggestedName?.take(AppModel.NAME_MAX).orEmpty().ifBlank { "FR Import" }
                }
                .onFailure { err ->
                    readError = err.message ?: "Invalid file"
                }
        }
    }

    val targetPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            targetError = null
            runCatching { readFrCurveFromUri(context.applicationContext, uri) }
                .onSuccess { parsed -> targetCurve = parsed }
                .onFailure { err -> targetError = err.message ?: "Invalid target file" }
        }
    }

    LaunchedEffect(curve, mode, targetCurve, targetDevice) {
        val current = curve ?: run {
            fitResult = null
            fitFailed = false
            fitting = false
            return@LaunchedEffect
        }
        fitting = true
        fitFailed = false
        fitResult = null
        val res = withContext(Dispatchers.Default) {
            runCatching {
                FrMeasurementImport.fitToTarget(
                    curve = current,
                    mode = mode,
                    deviceTarget = targetDevice,
                    targetCurve = if (mode == FrImportMode.MEASUREMENT) targetCurve else null,
                )
            }.getOrNull()
        }
        fitting = false
        fitResult = res
        fitFailed = res == null || res.eq.bands.isEmpty()
    }

    SheetFrame(onDone, doneHandle = true) {
        SheetTitle(stringResource(R.string.fr_import_title))
        Text(
            stringResource(R.string.fr_import_subtitle, targetDevice.caps.name, targetDevice.caps.bands),
            style = Type.small,
            color = c.textDim,
        )

        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(Grid.GAP),
        ) {
            AppButton(
                text = stringResource(if (curve == null) R.string.fr_import_pick_file else R.string.fr_import_change_file),
                onClick = { measurementPicker.launch(FR_PICKER_MIMES) },
                primary = curve == null,
                modifier = Modifier.fillMaxWidth().testTag("fr_import_pick_file"),
            )

            if (curve == null) {
                Text(stringResource(R.string.fr_import_formats_hint), style = Type.small, color = c.textDim)
            }
            readError?.let {
                Text(stringResource(R.string.fr_import_error_read, it), style = Type.small, color = c.accent)
            }

            val loaded = curve
            if (loaded != null) {
                ProtoCard(spacing = 8.dp) {
                    Text(
                        stringResource(
                            R.string.fr_import_points_summary,
                            formatLabel(loaded.format),
                            loaded.points.size,
                            loaded.minFreqHz.roundToInt(),
                            loaded.maxFreqHz.roundToInt(),
                        ),
                        style = Type.small,
                        color = c.accent,
                    )

                    loaded.imbalance?.let { imb ->
                        Text(
                            stringResource(R.string.fr_import_lr_averaged, imb.maxDiffDb, imb.peakFreqHz.roundToInt()),
                            style = Type.small,
                            color = c.textDim,
                        )
                        if (imb.significant) {
                            Text(
                                stringResource(R.string.fr_import_lr_imbalance_warn, imb.maxDiffDb, imb.peakFreqHz.roundToInt()),
                                style = Type.small,
                                color = c.accent,
                                modifier = Modifier.testTag("fr_import_imbalance_warn"),
                            )
                        }
                    }

                    if (loaded.format == FrFileFormat.GRAPHIC_EQ) {
                        ProtoSegmentedControl(
                            labels = listOf(
                                stringResource(R.string.fr_import_mode_correction),
                                stringResource(R.string.fr_import_mode_measurement),
                            ),
                            selectedIndex = if (mode == FrImportMode.CORRECTION) 0 else 1,
                            onSelect = { idx ->
                                mode = if (idx == 0) FrImportMode.CORRECTION else FrImportMode.MEASUREMENT
                            },
                            accentActive = true,
                            tagPrefix = "fr_import_mode",
                        )
                    }

                    if (mode == FrImportMode.MEASUREMENT) {
                        Text(stringResource(R.string.fr_import_rig_label), style = Type.paramLabel, color = c.textDim)
                        Row(
                            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            FrMeasurementRig.entries.forEach { option ->
                                val active = rig == option
                                val chipShape = RoundedCornerShape(Radii.S)
                                Box(
                                    Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(chipShape)
                                        .background(if (active) c.accent.copy(alpha = 0.16f) else c.surface2)
                                        .border(1.dp, if (active) c.accent else c.grid, chipShape)
                                        .clickable(role = Role.Button) { haptics.segTap(); rig = option }
                                        .padding(horizontal = 12.dp)
                                        .testTag("fr_rig_${option.name.lowercase()}"),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        rigLabel(option),
                                        style = Type.small,
                                        color = if (active) c.accent else c.textDim,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                        if (rig == FrMeasurementRig.UNSPECIFIED) {
                            Text(
                                stringResource(R.string.fr_import_rig_unspecified_warn),
                                style = Type.small,
                                color = c.accent,
                            )
                        }

                        Text(stringResource(R.string.fr_import_target_label), style = Type.paramLabel, color = c.textDim)
                        val curTarget = targetCurve
                        if (curTarget == null) {
                            Text(stringResource(R.string.fr_import_target_flat), style = Type.small, color = c.text)
                        } else {
                            Text(
                                stringResource(
                                    R.string.fr_import_target_rig_note,
                                    curTarget.suggestedName ?: formatLabel(curTarget.format),
                                ),
                                style = Type.small,
                                color = c.accent,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        targetError?.let {
                            Text(stringResource(R.string.fr_import_error_read, it), style = Type.small, color = c.accent)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(Grid.GAP)) {
                            AppButton(
                                text = stringResource(R.string.fr_import_target_pick),
                                onClick = { targetPicker.launch(FR_PICKER_MIMES) },
                                modifier = Modifier.weight(1f).testTag("fr_import_target_pick"),
                            )
                            if (curTarget != null) {
                                AppButton(
                                    text = stringResource(R.string.fr_import_target_clear),
                                    onClick = { targetCurve = null; targetError = null },
                                    modifier = Modifier.weight(1f).testTag("fr_import_target_clear"),
                                )
                            }
                        }
                    }

                    when {
                        fitting -> {
                            Row(
                                Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = c.accent)
                                Text(
                                    stringResource(R.string.fr_import_fitting, targetDevice.caps.name),
                                    style = Type.small,
                                    color = c.textDim,
                                )
                            }
                        }
                        fitFailed -> {
                            Text(
                                stringResource(R.string.fr_import_error_fit, targetDevice.caps.name),
                                style = Type.small,
                                color = c.accent,
                            )
                        }
                        fitResult != null -> {
                            val res = fitResult!!
                            ResponseThumb(res.eq.bands, targetDevice.shelfForm, c.accent, Modifier.fillMaxWidth().height(52.dp))
                            val preampPart = res.eq.preampDb?.let { " · ${stringResource(R.string.param_preamp)} ${oneDecimalDb(it)} dB" }.orEmpty()
                            val rmsPart = " · ${stringResource(R.string.autoeq_fit_rms, res.rmsErrorDb)}"
                            val rmsHiPart = res.rmsAbove10kDb.takeIf { it >= 0.05 }?.let { " · ${stringResource(R.string.autoeq_fit_rms_hi, it)}" }.orEmpty()
                            Text(
                                pluralStringResource(R.plurals.autoeq_fit_filters, res.eq.bands.size, res.eq.bands.size) + preampPart + rmsPart + rmsHiPart,
                                style = Type.small,
                                color = c.text,
                            )
                            if (mode == FrImportMode.MEASUREMENT) {
                                Text(stringResource(R.string.fr_import_above_10k_note), style = Type.small, color = c.textMute)
                            }
                        }
                    }
                }

                val ready = fitResult?.takeIf { it.eq.bands.isNotEmpty() && !fitting }
                if (ready != null) {
                    OutlinedTextField(
                        value = profileName,
                        onValueChange = { profileName = it.take(AppModel.NAME_MAX) },
                        label = { Text(stringResource(R.string.edit_name)) },
                        singleLine = true,
                        shape = FIELD,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { keyboard?.hide() }),
                        modifier = Modifier.fillMaxWidth().testTag("fr_import_name"),
                    )
                    val rigShort = rigLabel(rig)
                    val targetShort = targetCurve?.suggestedName ?: stringResource(R.string.fr_import_target_flat)
                    val subText = if (mode == FrImportMode.CORRECTION) {
                        formatLabel(loaded.format)
                    } else {
                        "${formatLabel(loaded.format)} · $rigShort → $targetShort"
                    }.take(40)
                    AppButton(
                        text = stringResource(R.string.autoeq_import),
                        onClick = {
                            if (!featureGate.canSaveNewCustomProfile(model.customProfileCount())) {
                                onUpgradePro()
                                return@AppButton
                            }
                            val chosenName = profileName.trim().ifEmpty { loaded.suggestedName ?: "FR Import" }
                            model.create(
                                bands = ready.eq.bands,
                                preampDb = ready.eq.preampDb,
                                name = chosenName,
                                sub = subText,
                                icon = "wave",
                                open = true,
                                headphone = connectedHeadphone,
                                dacSettings = currentDacSettings,
                            )
                            val n = ready.eq.bands.size
                            model.notice = Notice(UiText.plural(R.plurals.import_imported, n, n))
                            onDone()
                        },
                        enabled = profileName.isNotBlank(),
                        primary = true,
                        modifier = Modifier.fillMaxWidth().testTag("fr_import_confirm"),
                    )
                }
            }
        }
    }
}
