package io.github.tom3k5.headphonesshapepeq.usb

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import androidx.core.net.toUri
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import io.github.tom3k5.headphonesshapepeq.core.BuildChannel
import io.github.tom3k5.headphonesshapepeq.core.Proven
import io.github.tom3k5.headphonesshapepeq.R

/**
 * Opens a report link: the browser takes the page; when nothing takes it (no browser, a link the browser refuses), the same link goes to the system share menu,
 * which has Copy too, so a REPORT never ends with nothing (audit point 3 of the reporting review, 09.12.2026; owner preference: open system share menu as fallback).
 * Every REPORT and SEND REPORT goes through here: the sheet after the unplug check and the TEST DAC page ([TestWatch.open]), REPORT THIS DAC and ADD DAC.
 * A [Context] that is not an Activity starts both in a new task (application context without it caused Android to refuse the page).
 */
object ReportLink {
    enum class Opened { PAGE, SHARED, NONE }

    /** Review hook only (`--es reportpage none`, perf builds): the page is treated as not opened, so the share menu shows. */
    @Volatile var reviewNoPage = false

    internal data class ShareFallback(val recipient: String?, val subject: String?, val text: String)

    /**
     * Converts a `mailto:` URI into readable plain-text share content when no email client is installed,
     * keeping HTTPS/other URLs unchanged.
     */
    internal fun shareFallback(url: String): ShareFallback {
        if (!url.startsWith("mailto:", ignoreCase = true)) return ShareFallback(null, null, url)
        val withoutScheme = url.substring("mailto:".length)
        val qIdx = withoutScheme.indexOf('?')
        val recipient = decodeComponent(if (qIdx >= 0) withoutScheme.substring(0, qIdx) else withoutScheme).trim().ifEmpty { null }
        var subject: String? = null
        var body: String? = null
        if (qIdx >= 0) {
            for (pair in withoutScheme.substring(qIdx + 1).split('&')) {
                if (pair.isEmpty()) continue
                val eq = pair.indexOf('=')
                val key = (if (eq >= 0) pair.substring(0, eq) else pair).lowercase()
                val rawVal = if (eq >= 0) pair.substring(eq + 1) else ""
                val decoded = decodeComponent(rawVal)
                when (key) {
                    "subject" -> subject = decoded
                    "body" -> body = decoded
                }
            }
        }
        val text = buildString {
            recipient?.let { append("To: ").append(it).append('\n') }
            subject?.takeIf { it.isNotBlank() }?.let { append("Subject: ").append(it).append('\n') }
            if (isNotEmpty() && !body.isNullOrBlank()) append('\n')
            body?.let { append(it) }
        }.trim().ifEmpty { url }
        return ShareFallback(recipient, subject, text)
    }

    private fun decodeComponent(raw: String): String =
        runCatching { URLDecoder.decode(raw.replace("+", "%2B"), StandardCharsets.UTF_8.name()) }.getOrDefault(raw)

    fun open(context: Context, url: String): Opened {
        val newTask = context.activity() == null
        val action = if (url.startsWith("mailto:", ignoreCase = true)) Intent.ACTION_SENDTO else Intent.ACTION_VIEW
        val page = Intent(action, url.toUri()).apply { if (newTask) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        val skipPage = reviewNoPage && Proven.channel == BuildChannel.PERF
        if (!skipPage && runCatching { context.startActivity(page) }.isSuccess) return Opened.PAGE
        val fallback = shareFallback(url)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            fallback.recipient?.let { putExtra(Intent.EXTRA_EMAIL, arrayOf(it)) }
            fallback.subject?.takeIf { it.isNotBlank() }?.let { putExtra(Intent.EXTRA_SUBJECT, it) }
            putExtra(Intent.EXTRA_TEXT, fallback.text)
        }
        val menu = Intent.createChooser(send, null).apply { if (newTask) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        return if (runCatching { context.startActivity(menu) }.isSuccess) Opened.SHARED else Opened.NONE
    }

    /**
     * Opens an external URL in the system browser; if no browser can handle it, copies [url] to the clipboard and returns false.
     */
    fun openExternal(context: Context, url: String): Boolean {
        val newTask = context.activity() == null
        val page = Intent(Intent.ACTION_VIEW, url.toUri()).apply { if (newTask) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        if (runCatching { context.startActivity(page) }.isSuccess) return true
        val _ = runCatching {
            context.getSystemService(ClipboardManager::class.java)
                ?.setPrimaryClip(ClipData.newPlainText(url, url))
        }
        return false
    }

    /** The message after a REPORT: none when the page opened, [R.string.report_link_shared] when the link went to the share menu, [none] when nothing opened. */
    fun message(opened: Opened, none: Int): Int? = when (opened) {
        Opened.PAGE -> null
        Opened.SHARED -> R.string.report_link_shared
        Opened.NONE -> none
    }

    private tailrec fun Context.activity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.activity()
        else -> null
    }
}
