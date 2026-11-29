package com.pocketnews.app.util

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.text.format.DateUtils
import androidx.browser.customtabs.CustomTabColorSchemeParams
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.pocketnews.app.R
import java.net.URLEncoder
import java.text.DateFormat
import java.util.Calendar
import java.util.Date

/** 🇬🇷-style flag from an ISO country code; 🌐 when the outlet is pan-regional. */
fun flagEmoji(country: String): String {
    if (country.length != 2) return "🌐"
    val base = 0x1F1E6 - 'A'.code
    return String(Character.toChars(base + country[0].uppercaseChar().code)) +
        String(Character.toChars(base + country[1].uppercaseChar().code))
}

fun relativeTime(time: Long?, now: Long = System.currentTimeMillis()): String {
    if (time == null || time <= 0) return ""
    val diff = now - time
    if (diff < DateUtils.MINUTE_IN_MILLIS) return DateUtils.getRelativeTimeSpanString(time, now, DateUtils.SECOND_IN_MILLIS).toString()
    return DateUtils.getRelativeTimeSpanString(time, now, DateUtils.MINUTE_IN_MILLIS, DateUtils.FORMAT_ABBREV_RELATIVE).toString()
}

fun fullDateTime(time: Long?): String =
    if (time == null || time <= 0) "" else DateFormat.getDateTimeInstance(DateFormat.LONG, DateFormat.SHORT).format(Date(time))

enum class DayBucket { TODAY, YESTERDAY, EARLIER, UNDATED }

fun dayBucket(time: Long?, now: Long = System.currentTimeMillis()): DayBucket {
    if (time == null || time <= 0) return DayBucket.UNDATED
    val cal = Calendar.getInstance().apply {
        timeInMillis = now
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }
    val startToday = cal.timeInMillis
    return when {
        time >= startToday -> DayBucket.TODAY
        time >= startToday - DateUtils.DAY_IN_MILLIS -> DayBucket.YESTERDAY
        else -> DayBucket.EARLIER
    }
}

fun readingMinutes(wordCount: Int): Int = maxOf(1, (wordCount + 199) / 220)

/**
 * Settings › Reading's "Use the default browser": links open in the phone's own browser app instead of a browser
 * tab inside PocketNews. Kept in plain SharedPreferences so [openInBrowser] can read it at once, from anywhere.
 */
object BrowserChoice {
    private const val PREFS = "links"
    private const val KEY_DEFAULT_BROWSER = "use_default_browser"

    fun useDefaultBrowser(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_DEFAULT_BROWSER, false)

    fun setUseDefaultBrowser(context: Context, on: Boolean) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_DEFAULT_BROWSER, on).apply()
}

/**
 * Opens [url] in a browser tab inside PocketNews (Custom Tabs), or in the phone's default browser app when
 * [BrowserChoice] says so.
 */
fun Context.openInBrowser(url: String, toolbarColor: Color? = null) {
    val uri = Uri.parse(url)
    if (BrowserChoice.useDefaultBrowser(this) && openInDefaultBrowser(uri)) return
    try {
        val builder = CustomTabsIntent.Builder().setShowTitle(true).setShareState(CustomTabsIntent.SHARE_STATE_ON)
        toolbarColor?.let {
            builder.setDefaultColorSchemeParams(CustomTabColorSchemeParams.Builder().setToolbarColor(it.toArgb()).build())
        }
        builder.build().launchUrl(this, uri)
    } catch (_: ActivityNotFoundException) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: ActivityNotFoundException) {
        }
    }
}

/**
 * Hands [uri] to the default browser app, pinned to it so a site's own app (an app link) doesn't take it instead;
 * with no default browser chosen, the system asks as for any link. False when nothing could open it.
 */
private fun Context.openInDefaultBrowser(uri: Uri): Boolean {
    val view = Intent(Intent.ACTION_VIEW, uri).addCategory(Intent.CATEGORY_BROWSABLE).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    // A link no app claims resolves to the default browser, or to the system's chooser ("android") without one.
    val probe = Intent(Intent.ACTION_VIEW, Uri.parse("https://")).addCategory(Intent.CATEGORY_BROWSABLE)
    val browser = runCatching {
        packageManager.resolveActivity(probe, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName
    }.getOrNull()
    if (browser != null && browser != "android" && browser != packageName) view.setPackage(browser)
    return try {
        startActivity(view)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }
}

fun Context.shareArticle(title: String, url: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, title)
        putExtra(Intent.EXTRA_TEXT, "$title\n$url")
    }
    startActivity(Intent.createChooser(send, getString(R.string.action_share)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

fun Context.shareText(subject: String, text: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, text)
    }
    startActivity(Intent.createChooser(send, getString(R.string.action_share)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

fun Context.copyToClipboard(label: String, text: String) {
    val cm = getSystemService(ClipboardManager::class.java)
    cm?.setPrimaryClip(ClipData.newPlainText(label, text))
}

fun translateUrl(url: String, targetLanguage: String): String =
    "https://translate.google.com/translate?sl=auto&tl=$targetLanguage&u=" + URLEncoder.encode(url, "UTF-8")

/** Pulls the first http(s) URL out of shared text such as "Headline https://example.com/story". */
fun extractUrl(text: String?): String? =
    text?.let { Regex("https?://[^\\s<>\"']+").find(it)?.value?.trimEnd('.', ',', ')', ']', '»', '"') }
