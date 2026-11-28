package com.bansify.wrap

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.ViewGroup
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.appcompat.app.AppCompatActivity

/**
 * In-app fallback for devices with no browser that supports Trusted Web
 * Activities. Only used when the app sets `com.bansify.wrap.FALLBACK` to
 * "webview".
 *
 * Storage here is separate from the user's browser, so a session started in
 * Chrome does not carry over — that is the price of not depending on a browser.
 */
open class BansifyWebViewActivity : AppCompatActivity() {

    private var webView: WebView? = null

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val startUrl = intent.getStringExtra(EXTRA_URL)
            ?: BansifyWrap.launchUrl(this)
            ?: run { finish(); return }

        val view = WebView(this)
        view.layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
        view.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            allowFileAccess = false
            allowContentAccess = false
            setSupportZoom(false)
        }
        view.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView,
                request: WebResourceRequest
            ): Boolean = openExternally(request.url)

            @Deprecated("Kept for API < 24 callers")
            override fun shouldOverrideUrlLoading(view: WebView, url: String): Boolean =
                openExternally(Uri.parse(url))

            /** Only our own https origin stays inside; everything else leaves. */
            private fun openExternally(uri: Uri): Boolean {
                if (uri.scheme == "https" && uri.host == startHost) return false
                return try {
                    startActivity(Intent(Intent.ACTION_VIEW, uri))
                    true
                } catch (t: Throwable) {
                    true
                }
            }
        }
        webView = view
        setContentView(view)
        view.loadUrl(startUrl)
    }

    private val startHost: String?
        get() = BansifyWrap.launchUrl(this)?.let { Uri.parse(it).host }

    override fun onBackPressed() {
        val view = webView
        if (view != null && view.canGoBack()) {
            view.goBack()
        } else {
            super.onBackPressed()
        }
    }

    override fun onDestroy() {
        webView?.destroy()
        webView = null
        super.onDestroy()
    }

    companion object {
        const val EXTRA_URL = "com.bansify.wrap.EXTRA_URL"
    }
}
