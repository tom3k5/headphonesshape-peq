package io.github.tom3k5.headphonesshapepeq.ui

import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.core.net.toUri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.tom3k5.headphonesshapepeq.BuildConfig
import io.github.tom3k5.headphonesshapepeq.R
import io.github.tom3k5.headphonesshapepeq.usb.DeviceReport
import io.github.tom3k5.headphonesshapepeq.usb.ReportLink

/** The Apache-2.0 required notice files copied into assets/licences/ by app/build.gradle.kts, mapped to localized UI titles. */
private val LICENCE_FILES = listOf(
    "NOTICE" to R.string.licence_doc_notice,
    "THIRD_PARTY_NOTICES.md" to R.string.licence_doc_third_party,
    "LICENSE" to R.string.licence_doc_apache,
)

/** About, minimal privacy note & Apache-2.0 licences, styled in the active InnoVibe palette. */
@Composable
fun LicencesScreen(onClose: () -> Unit) {
    BackHandler(onBack = onClose)
    val c = pal
    val context = LocalContext.current
    val resources = LocalResources.current
    val notFound = stringResource(R.string.licences_not_found)
    val websiteUrl = stringResource(R.string.website_url)
    val privacyUrl = stringResource(R.string.privacy_url)
    val feedbackUrl = stringResource(R.string.feedback_url)
    val sourceCodeUrl = stringResource(R.string.source_code_url)
    val files = remember {
        LICENCE_FILES.map { (name, titleRes) ->
            val content = runCatching { context.assets.open("licences/$name").bufferedReader().use { it.readText() } }
                .getOrDefault(notFound)
            Triple(name, titleRes, formatLicenceText(content.trim()))
        }
    }
    val expanded = remember { mutableStateMapOf<String, Boolean>() }
    val version = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: ""
    }
    val cardShape = RoundedCornerShape(Radii.L)
    val proseStyle = Type.notice.copy(lineBreak = LineBreak.Simple)

    Surface(Modifier.fillMaxSize(), color = c.bg, contentColor = c.text) {
        LazyColumn(
            Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing),
            contentPadding = PaddingValues(horizontal = Grid.SIDE, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(Grid.GAP),
        ) {
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.licences_title), style = Type.rowName, color = c.text, modifier = Modifier.weight(1f))
                    TextButton(onClick = onClose) {
                        Text(stringResource(R.string.action_close), style = Type.segment, color = c.accent)
                    }
                }
            }

            item {
                val feedbackIssueUrl = remember(version, feedbackUrl) {
                    DeviceReport.reportDestinationUrl(
                        base = feedbackUrl,
                        title = "[Feedback / Bug] HeadphonesShape PEQ $version",
                        body = "App: HeadphonesShape PEQ $version (${context.packageName})\nDevice: ${Build.MANUFACTURER} ${Build.MODEL}\nAndroid: ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})\n\nDescribe the issue or feedback:",
                    )
                }
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(cardShape)
                        .background(c.surface)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        stringResource(R.string.licences_about, version),
                        style = proseStyle,
                        color = c.textDim,
                    )
                    Text(
                        stringResource(R.string.website_url_label),
                        style = Type.segment,
                        color = c.accent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(Radii.S))
                            .clickable(role = Role.Button) {
                                val _ = runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, websiteUrl.toUri())) }
                            }
                            .padding(vertical = 12.dp),
                    )
                    Text(
                        stringResource(R.string.feedback_url_label),
                        style = Type.segment,
                        color = c.accent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(Radii.S))
                            .clickable(role = Role.Button) { ReportLink.open(context, feedbackIssueUrl) }
                            .padding(vertical = 12.dp),
                    )
                    if (!BuildConfig.IS_PLAY_DISTRIBUTION && sourceCodeUrl.isNotBlank()) {
                        Text(
                            stringResource(R.string.source_code_label),
                            style = Type.segment,
                            color = c.accent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(Radii.S))
                                .clickable(role = Role.Button) {
                                    val _ = runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, sourceCodeUrl.toUri())) }
                                }
                                .padding(vertical = 12.dp),
                        )
                    }
                }
            }

            if (BuildConfig.SHOW_DONATE_LINKS) {
                item {
                    SupportCoffeeCard(
                        onOpenFailed = { url ->
                            Toast.makeText(context, resources.getString(R.string.support_open_failed, url), Toast.LENGTH_LONG).show()
                        },
                    )
                }
            }

            item {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(cardShape)
                        .background(c.surface)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(stringResource(R.string.privacy_section_title), style = Type.segment, color = c.text)
                    Text(
                        stringResource(R.string.privacy_minimal_body),
                        style = proseStyle,
                        color = c.textDim,
                    )
                    Text(
                        stringResource(R.string.privacy_url_label),
                        style = Type.segment,
                        color = c.accent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(Radii.S))
                            .clickable(role = Role.Button) {
                                val _ = runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, privacyUrl.toUri())) }
                            }
                            .padding(vertical = 12.dp),
                    )
                }
            }

            item {
                Text(
                    stringResource(R.string.licences_section_title),
                    style = Type.sub,
                    color = c.textMute,
                    modifier = Modifier.padding(top = 4.dp, start = 4.dp),
                )
            }

            files.forEach { (name, titleRes, text) ->
                item(key = "licence-$name") {
                    val isOpen = expanded[name] == true
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(cardShape)
                            .background(c.surface)
                            .animateContentSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .heightIn(min = 36.dp)
                                .clip(RoundedCornerShape(Radii.S))
                                .clickable(role = Role.Button) { expanded[name] = !isOpen }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(stringResource(titleRes), style = Type.segment, color = c.text)
                                Text(
                                    stringResource(if (isOpen) R.string.licences_tap_collapse else R.string.licences_tap_expand),
                                    style = Type.small,
                                    color = c.accent,
                                )
                            }
                            Text(
                                if (isOpen) "\u25B4" else "\u25BE",
                                style = Type.value,
                                color = c.accent,
                            )
                        }
                        if (isOpen) {
                            Text(
                                text = text,
                                style = if (name == "LICENSE") {
                                    Type.notice.copy(fontFamily = FontFamily.Monospace, fontSize = 11.sp, lineHeight = 15.sp, lineBreak = LineBreak.Simple)
                                } else {
                                    proseStyle
                                },
                                color = c.textDim,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }
    }
}

private val LIST_OR_CLAUSE_RE = Regex("""^(?:[-*•]|(?:\d+\.)|(?:\([a-z0-9]+\)))\s+.*""", RegexOption.IGNORE_CASE)
private val LEADING_NUMBERED_SECTION_RE = Regex("""^\d+\.\s+.*""")

/** Unwraps 80-column hard line breaks inside plain prose paragraphs while keeping structure intact. */
private fun formatLicenceText(raw: String): String {
    val lines = raw.replace("\r\n", "\n").split('\n')
    val out = ArrayList<String>(lines.size)
    var prevBreak = true
    for (line in lines) {
        val trimmed = line.trim()
        if (trimmed.isEmpty()) {
            if (out.isNotEmpty() && out.last().isNotEmpty()) out.add("")
            prevBreak = true
            continue
        }
        val indent = line.indexOfFirst { !it.isWhitespace() }.coerceAtLeast(0)
        val isStructural = indent >= 15 ||
            trimmed.startsWith("#") ||
            trimmed.startsWith("Copyright ", ignoreCase = true) ||
            trimmed.startsWith("TERMS AND CONDITIONS") ||
            trimmed.startsWith("END OF TERMS") ||
            trimmed.startsWith("APPENDIX:") ||
            trimmed == "Summary:" ||
            trimmed == "Other:" ||
            LIST_OR_CLAUSE_RE.matches(trimmed) ||
            LEADING_NUMBERED_SECTION_RE.matches(trimmed)
        if (prevBreak || isStructural) {
            out.add(if (indent >= 15) line.trimEnd() else trimmed)
            prevBreak = indent >= 15 || trimmed.startsWith("#") || trimmed.startsWith("TERMS AND CONDITIONS") || trimmed.startsWith("END OF TERMS") || trimmed.startsWith("APPENDIX:")
        } else {
            out[out.lastIndex] = "${out.last()} $trimmed"
        }
    }
    return out.joinToString("\n")
}
