package com.bansify.wrap

import android.content.Context
import android.content.pm.ApplicationInfo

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

    private const val DEFAULT_SPLASH_DURATION_MS = 700L

    /** The launch URL declared by the app, or null when it forgot the meta-data. */
    fun launchUrl(context: Context): String? {
        val data = metaData(context) ?: return null
        return data.getString(META_DEFAULT_URL)?.takeIf { it.isNotBlank() }
    }

    /** Splash duration in milliseconds; apps override it with a meta-data value. */
    fun splashDurationMs(context: Context): Long {
        val value = metaData(context)?.getInt(META_SPLASH_DURATION) ?: 0
        return if (value > 0) value.toLong() else DEFAULT_SPLASH_DURATION_MS
    }

    private fun metaData(context: Context): android.os.Bundle? {
        val info: ApplicationInfo = context.applicationInfo
        return info.metaData
    }
}
