package com.bansify.wrap

import android.content.Context
import android.content.pm.ApplicationInfo
import android.os.Bundle

/**
 * Reads the per-app values a wrapper needs, all of them from the host app's
 * own manifest and resources, so the library never hardcodes a domain, a name
 * or a colour.
 */
object BansifyWrap {

    /** Same key android-browser-helper reads: the page the wrapper opens. */
    const val META_DEFAULT_URL = "android.support.customtabs.trusted.DEFAULT_URL"

    /** How long the branded launch screen stays up, in milliseconds. */
    const val META_SPLASH_DURATION = "com.bansify.wrap.SPLASH_DURATION_MS"

    /**
     * Optional https URL returning {"minVersionCode": N}. When the installed
     * version code is lower, the app shows an update screen instead of the site.
     * Absent or unreachable means "no gate", so a network problem never blocks
     * the app.
     */
    const val META_VERSION_URL = "com.bansify.wrap.VERSION_URL"

    /** Optional Play Store URL used by the update screen. */
    const val META_STORE_URL = "com.bansify.wrap.STORE_URL"

    /** "webview" or "customtab" (default): what to open when no TWA is possible. */
    const val META_FALLBACK = "com.bansify.wrap.FALLBACK"

    private const val DEFAULT_SPLASH_DURATION_MS = 700L

    /** The launch URL declared by the app, or null when it forgot the meta-data. */
    fun launchUrl(context: Context): String? = metaString(context, META_DEFAULT_URL)

    /** Splash duration in milliseconds; apps override it with a meta-data value. */
    fun splashDurationMs(context: Context): Long {
        val value = metaData(context)?.getInt(META_SPLASH_DURATION) ?: 0
        return if (value > 0) value.toLong() else DEFAULT_SPLASH_DURATION_MS
    }

    /** Any string meta-data, or null when missing or blank. */
    fun metaString(context: Context, key: String): String? =
        metaData(context)?.getString(key)?.takeIf { it.isNotBlank() }

    /** True when the app asked for the in-app WebView fallback. */
    fun prefersWebViewFallback(context: Context): Boolean =
        metaString(context, META_FALLBACK)?.equals("webview", ignoreCase = true) == true

    /** The installed version code, or 0 when the package manager cannot say. */
    @Suppress("DEPRECATION")
    fun installedVersionCode(context: Context): Int = try {
        context.packageManager.getPackageInfo(context.packageName, 0).versionCode
    } catch (t: Throwable) {
        0
    }

    private fun metaData(context: Context): Bundle? {
        val info: ApplicationInfo = context.applicationInfo
        return info.metaData
    }
}
