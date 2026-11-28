package com.bansify.wrap

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Optional launch gate: the app asks a small JSON file how old it is allowed to
 * be. Everything here fails open — a slow or broken endpoint must never stop
 * someone opening their mail.
 */
internal object VersionGate {

    private const val CONNECT_TIMEOUT_MS = 2500
    private const val READ_TIMEOUT_MS = 2500

    /** Minimum allowed version code, or null when the check cannot run. */
    fun minimumVersionCode(versionUrl: String): Int? = try {
        val connection = (URL(versionUrl).openConnection() as HttpURLConnection).apply {
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            requestMethod = "GET"
        }
        try {
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            JSONObject(body).optInt("minVersionCode", 0).takeIf { it > 0 }
        } finally {
            connection.disconnect()
        }
    } catch (t: Throwable) {
        null
    }
}
