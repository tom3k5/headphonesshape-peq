package io.github.tom3k5.headphonesshapepeq.usb

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import androidx.core.net.toUri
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

    fun open(context: Context, url: String): Opened {
        val newTask = context.activity() == null
        val page = Intent(Intent.ACTION_VIEW, url.toUri()).apply { if (newTask) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        val skipPage = reviewNoPage && Proven.channel == BuildChannel.PERF
        if (!skipPage && runCatching { context.startActivity(page) }.isSuccess) return Opened.PAGE
        val send = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, url) }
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
        runCatching {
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
