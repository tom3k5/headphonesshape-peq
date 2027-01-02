package io.github.tom3k5.headphonesshapepeq.ui

import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import io.github.tom3k5.headphonesshapepeq.BuildConfig
import io.github.tom3k5.headphonesshapepeq.R
import io.github.tom3k5.headphonesshapepeq.ui.kit.LocalHaptics
import io.github.tom3k5.headphonesshapepeq.ui.kit.MaterialIcons
import io.github.tom3k5.headphonesshapepeq.ui.layout.LocalAdaptiveMetrics
import io.github.tom3k5.headphonesshapepeq.usb.DeviceReport
import io.github.tom3k5.headphonesshapepeq.usb.ReportLink

/** Apache-2.0 notice files copied into assets/licences/ by app/build.gradle.kts. */
private val LICENCE_FILES = listOf(
    "NOTICE" to R.string.licence_doc_notice,
    "THIRD_PARTY_NOTICES.md" to R.string.licence_doc_third_party,
    "LICENSE" to R.string.licence_doc_apache,
)

/**
 * Clean-slate About, Privacy & Licences screen styled identically to the rest of the M3 + InnoVibe UI:
 * unified `ProtoCard` hierarchy, `>= 48.dp` uniform action rows, adaptive max-width centering, and
 * scalable body/licence typography.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LicencesScreen(onClose: () -> Unit) {
    BackHandler(onBack = onClose)
    val c = pal
    val haptics = LocalHaptics.current
    val metrics = LocalAdaptiveMetrics.current
    val context = LocalContext.current
    val resources = LocalResources.current
    val notFound = stringResource(R.string.licences_not_found)
    val websiteUrl = stringResource(R.string.website_url)
    val privacyUrl = stringResource(R.string.privacy_url)
    val feedbackUrl = stringResource(R.string.feedback_url)
    val sourceCodeUrl = stringResource(R.string.source_code_url)
    val rawFiles = remember {
        LICENCE_FILES.map { (name, titleRes) ->
            val content = runCatching { context.assets.open("licences/$name").bufferedReader().use { it.readText() } }
                .getOrDefault(notFound)
            Triple(name, titleRes, content.trim())
        }
    }
    val files = remember(rawFiles, c.text) {
        rawFiles.map { (name, titleRes, raw) ->
            Triple(name, titleRes, formatLicenceAnnotated(raw, headingColor = c.text))
        }
    }
    val expanded = remember { mutableStateMapOf<String, Boolean>() }
    val version = appVersionLabel
    val bodyStyle = Type.small.copy(lineHeight = 17.sp, lineBreak = LineBreak.Simple)
    val licenceTextStyle = Type.small.copy(fontSize = 12.sp, lineHeight = 18.sp, lineBreak = LineBreak.Simple)
    val closeShape = RoundedCornerShape(Radii.S)

    Surface(Modifier.fillMaxSize(), color = c.bg, contentColor = c.text) {
        Box(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .testTag("licences_list"),
                contentPadding = PaddingValues(
                    horizontal = metrics.outerMargin,
                    vertical = 12.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(Grid.GAP),
            ) {
                item(key = "about-header") {
                    Row(
                        Modifier.fillMaxWidth().padding(bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        TabTitleBlock(
                            title = stringResource(R.string.licences_title),
                            subtitle = AnnotatedString("HeadphonesShape PEQ · $version"),
                            modifier = Modifier.weight(1f),
                            titleTag = "about_title",
                        )
                        Box(
                            Modifier
                                .heightIn(min = 48.dp)
                                .clickable(role = Role.Button) { haptics.tap(); onClose() }
                                .testTag("about_close"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                Modifier
                                    .height(34.dp)
                                    .clip(closeShape)
                                    .background(c.surface2)
                                    .border(1.dp, c.grid, closeShape)
                                    .padding(horizontal = 12.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    stringResource(R.string.action_close),
                                    style = Type.small,
                                    color = c.text,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                }

                item(key = "about-identity") {
                    val feedbackIssueUrl = remember(version, feedbackUrl) {
                        DeviceReport.reportDestinationUrl(
                            base = feedbackUrl,
                            title = "[Feedback / Bug] HeadphonesShape PEQ $version",
                            body = "App: HeadphonesShape PEQ $version (${context.packageName})\nDevice: ${Build.MANUFACTURER} ${Build.MODEL}\nAndroid: ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})\n\nDescribe the issue or feedback:",
                        )
                    }
                    ProtoCard(spacing = 10.dp, modifier = Modifier.testTag("about_identity_card")) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            AboutMetaPill("v$version", accent = true)
                            AboutMetaPill("Apache-2.0")
                            AboutMetaPill("© 2026–2027 tom3k5")
                        }
                        Text(
                            text = stringResource(R.string.licences_about, version),
                            style = bodyStyle,
                            color = c.textDim,
                        )
                        Box(Modifier.fillMaxWidth().height(1.dp).background(c.grid))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            AboutActionRow(
                                label = stringResource(R.string.website_url_label),
                                onClick = {
                                    val _ = runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, websiteUrl.toUri())) }
                                },
                                modifier = Modifier.testTag("about_website"),
                            )
                            AboutActionRow(
                                label = stringResource(R.string.feedback_url_label),
                                onClick = { ReportLink.open(context, feedbackIssueUrl) },
                                modifier = Modifier.testTag("about_feedback"),
                            )
                            if (!BuildConfig.IS_PLAY_DISTRIBUTION && sourceCodeUrl.isNotBlank()) {
                                AboutActionRow(
                                    label = stringResource(R.string.source_code_label),
                                    onClick = {
                                        val _ = runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, sourceCodeUrl.toUri())) }
                                    },
                                    modifier = Modifier.testTag("about_source"),
                                )
                            }
                        }
                    }
                }

                if (BuildConfig.SHOW_DONATE_LINKS) {
                    item(key = "about-support") {
                        SupportCoffeeCard(
                            onOpenFailed = { url ->
                                Toast.makeText(context, resources.getString(R.string.support_open_failed, url), Toast.LENGTH_LONG).show()
                            },
                        )
                    }
                }

                item(key = "about-privacy") {
                    ProtoCard(spacing = 10.dp, modifier = Modifier.testTag("about_privacy_card")) {
                        Text(
                            stringResource(R.string.privacy_section_title),
                            style = Type.paramLabel,
                            color = c.textDim,
                        )
                        Text(
                            stringResource(R.string.privacy_minimal_body),
                            style = bodyStyle,
                            color = c.textDim,
                        )
                        AboutActionRow(
                            label = stringResource(R.string.privacy_url_label),
                            onClick = {
                                val _ = runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, privacyUrl.toUri())) }
                            },
                            modifier = Modifier.testTag("about_privacy_link"),
                        )
                    }
                }

                item(key = "about-licences") {
                    ProtoCard(spacing = 8.dp, modifier = Modifier.testTag("about_licences_card")) {
                        Text(
                            stringResource(R.string.licences_section_title),
                            style = Type.paramLabel,
                            color = c.textDim,
                        )
                        files.forEach { (name, titleRes, text) ->
                            val isOpen = expanded[name] == true
                            val subShape = RoundedCornerShape(Radii.M)
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(subShape)
                                    .background(c.surface2)
                                    .border(1.dp, c.grid, subShape)
                                    .animateContentSize(),
                            ) {
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clickable(role = Role.Button) {
                                            haptics.tap()
                                            expanded[name] = !isOpen
                                        }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                        Text(
                                            stringResource(titleRes),
                                            style = Type.segment,
                                            color = c.text,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            stringResource(if (isOpen) R.string.licences_tap_collapse else R.string.licences_tap_expand),
                                            style = Type.small,
                                            color = c.textDim,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Icon(
                                        imageVector = if (isOpen) MaterialIcons.Rounded.ExpandLess else MaterialIcons.Rounded.ExpandMore,
                                        contentDescription = null,
                                        tint = c.accent,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                if (isOpen) {
                                    Box(Modifier.fillMaxWidth().height(1.dp).background(c.grid))
                                    Box(
                                        Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp)
                                            .clip(RoundedCornerShape(Radii.S))
                                            .background(c.bg.copy(alpha = 0.55f))
                                            .padding(10.dp),
                                    ) {
                                        Text(
                                            text = text,
                                            style = licenceTextStyle,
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
        }
    }
}

@Composable
private fun AboutMetaPill(text: String, accent: Boolean = false) {
    val c = pal
    val shape = RoundedCornerShape(Radii.S)
    Box(
        Modifier
            .clip(shape)
            .background(if (accent) c.accent.copy(alpha = 0.14f) else c.surface2)
            .border(1.dp, if (accent) c.accent else c.grid, shape)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = Type.small,
            color = if (accent) c.accent else c.textDim,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
private fun AboutActionRow(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = pal
    val haptics = LocalHaptics.current
    val shape = RoundedCornerShape(Radii.M)
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(c.surface2)
            .border(1.dp, c.grid, shape)
            .clickable(role = Role.Button) { haptics.tap(); onClick() }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = label,
            style = Type.segment,
            color = c.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = "↗",
            style = Type.segment,
            color = c.accent,
            maxLines = 1,
            softWrap = false,
        )
    }
}

private val LIST_OR_CLAUSE_RE = Regex("""^(?:[-*•]|(?:\d+\.)|(?:\([a-z0-9]+\)))\s+.*""", RegexOption.IGNORE_CASE)
private val LEADING_NUMBERED_SECTION_RE = Regex("""^\d+\.\s+[^.]+\.""")
private val MARKDOWN_HEADING_RE = Regex("""^#{1,3}\s+""")
private val BULLET_PREFIX_RE = Regex("""^[-*]\s+""")

private data class LicenceLine(
    val text: String,
    val isHeading: Boolean = false,
    val boldPrefixLength: Int = 0,
)

/**
 * Unwraps 80-column prose line breaks across NOTICE, THIRD_PARTY_NOTICES.md, and LICENSE,
 * strips raw Markdown markers and fixed-column padding, and styles section headings consistently.
 */
private fun formatLicenceAnnotated(raw: String, headingColor: Color): AnnotatedString {
    val lines = raw.replace("\r\n", "\n").split('\n')
    val out = ArrayList<LicenceLine>(lines.size)
    var prevBreak = true
    for (line in lines) {
        val trimmed = line.trim()
        if (trimmed.isEmpty()) {
            if (out.isNotEmpty() && out.last().text.isNotEmpty()) out.add(LicenceLine(""))
            prevBreak = true
            continue
        }
        val indent = line.indexOfFirst { !it.isWhitespace() }.coerceAtLeast(0)
        val isMarkdownHeading = MARKDOWN_HEADING_RE.containsMatchIn(trimmed)
        val isWholeHeading = isMarkdownHeading ||
            trimmed == "Apache License" ||
            trimmed.startsWith("Version 2.0,") ||
            trimmed == "MIT License" ||
            trimmed.startsWith("TERMS AND CONDITIONS") ||
            trimmed.startsWith("END OF TERMS") ||
            trimmed.startsWith("APPENDIX:") ||
            trimmed == "Summary:" ||
            trimmed == "Other:" ||
            trimmed.startsWith("Google Play (`play`") ||
            trimmed.startsWith("Google Play (play")
        val isStandaloneUrl = trimmed.startsWith("http://") || trimmed.startsWith("https://")
        val isStructural = isWholeHeading ||
            isStandaloneUrl ||
            indent >= 15 ||
            trimmed.startsWith("Copyright ", ignoreCase = true) ||
            LIST_OR_CLAUSE_RE.matches(trimmed) ||
            LEADING_NUMBERED_SECTION_RE.containsMatchIn(trimmed)

        val cleaned = trimmed
            .replace(MARKDOWN_HEADING_RE, "")
            .replace(BULLET_PREFIX_RE, "• ")
            .replace("`", "")

        if (prevBreak || isStructural) {
            val numberedTitle = if (!isWholeHeading) LEADING_NUMBERED_SECTION_RE.find(cleaned)?.value else null
            out.add(
                LicenceLine(
                    text = cleaned,
                    isHeading = isWholeHeading,
                    boldPrefixLength = numberedTitle?.length ?: 0,
                ),
            )
            prevBreak = isWholeHeading || isStandaloneUrl || indent >= 15
        } else {
            val last = out.last()
            out[out.lastIndex] = last.copy(text = "${last.text} $cleaned")
        }
    }

    val headingStyle = SpanStyle(color = headingColor, fontWeight = FontWeight.SemiBold)
    return buildAnnotatedString {
        out.forEachIndexed { index, entry ->
            if (index > 0) append('\n')
            when {
                entry.isHeading -> withStyle(headingStyle) { append(entry.text) }
                entry.boldPrefixLength > 0 && entry.boldPrefixLength <= entry.text.length -> {
                    withStyle(headingStyle) { append(entry.text.substring(0, entry.boldPrefixLength)) }
                    append(entry.text.substring(entry.boldPrefixLength))
                }
                else -> append(entry.text)
            }
        }
    }
}
