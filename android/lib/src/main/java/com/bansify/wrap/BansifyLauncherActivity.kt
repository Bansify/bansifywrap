package com.bansify.wrap

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import com.google.androidbrowserhelper.trusted.LauncherActivity
import com.google.androidbrowserhelper.trusted.TwaLauncher

/**
 * Launches the site as a Trusted Web Activity, with a branded native launch
 * screen in front of it.
 *
 * The toolbar stays hidden only while Digital Asset Links verify; when they do
 * not, the browser shows its own toolbar. When no Trusted Web Activity browser
 * exists at all, [fallbackStrategy] decides what happens: a Custom Tab by
 * default, or the in-app WebView when the app asks for it.
 */
open class BansifyLauncherActivity : LauncherActivity() {

    private val handler = Handler(Looper.getMainLooper())
    private val launchRunnable = Runnable { launchWhenReady() }

    override fun shouldLaunchImmediately(): Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // A recreated Activity (rotation, process kept alive) must go straight
        // to the site: replaying the launch screen there looks like a glitch.
        if (savedInstanceState != null || splashAlreadyShown) {
            launchWhenReady()
            return
        }
        splashAlreadyShown = true

        setContentView(R.layout.bansify_wrap_splash)
        bindBranding()
        checkVersionGate()
    }

    override fun onDestroy() {
        handler.removeCallbacks(launchRunnable)
        super.onDestroy()
    }

    /**
     * Keeps the branded launch screen, then either launches or shows the update
     * screen. The check runs off the main thread and fails open.
     */
    private fun checkVersionGate() {
        val versionUrl = BansifyWrap.metaString(this, BansifyWrap.META_VERSION_URL)
        if (versionUrl == null) {
            scheduleLaunch()
            return
        }
        Thread {
            val minimum = VersionGate.minimumVersionCode(versionUrl)
            val installed = BansifyWrap.installedVersionCode(this)
            handler.post {
                if (isFinishing || isDestroyed) return@post
                if (minimum != null && installed > 0 && installed < minimum) {
                    showUpdateScreen()
                } else {
                    scheduleLaunch()
                }
            }
        }.start()
    }

    private fun scheduleLaunch() {
        handler.postDelayed(launchRunnable, BansifyWrap.splashDurationMs(this))
    }

    private fun showUpdateScreen() {
        setContentView(R.layout.bansify_wrap_update)
        findViewById<ImageView>(R.id.bansify_wrap_update_icon).apply {
            setImageDrawable(packageManager.getApplicationIcon(packageName))
            clipToOutline = true
        }
        findViewById<TextView>(R.id.bansify_wrap_update_title).text =
            applicationInfo.loadLabel(packageManager)
        findViewById<TextView>(R.id.bansify_wrap_update_message).text =
            getString(R.string.bansify_wrap_update_message)
        findViewById<View>(R.id.bansify_wrap_update_button).setOnClickListener {
            startActivity(Intent(Intent.ACTION_VIEW, storeUri()))
        }
    }

    private fun storeUri(): Uri {
        val configured = BansifyWrap.metaString(this, BansifyWrap.META_STORE_URL)
        return Uri.parse(configured ?: "market://details?id=$packageName")
    }

    private fun bindBranding() {
        val icon = findViewById<ImageView>(R.id.bansify_wrap_icon)
        icon.setImageDrawable(packageManager.getApplicationIcon(packageName))
        icon.clipToOutline = true

        findViewById<TextView>(R.id.bansify_wrap_name).text =
            applicationInfo.loadLabel(packageManager)

        bindOptionalText(R.id.bansify_wrap_tagline, R.string.bansify_wrap_tagline)
        bindOptionalText(R.id.bansify_wrap_credit, R.string.bansify_wrap_credit)
    }

    /** Blank strings hide the view, so an app that sets none gets a clean screen. */
    private fun bindOptionalText(viewId: Int, stringId: Int) {
        val view = findViewById<TextView>(viewId)
        val text = getString(stringId)
        if (text.isBlank()) {
            view.visibility = View.GONE
        } else {
            view.text = text
        }
    }

    /**
     * Default is a Custom Tab (visible toolbar, so a broken asset-links setup is
     * obvious). Apps that must work on a device without any browser set
     * `com.bansify.wrap.FALLBACK` to "webview".
     */
    override fun getFallbackStrategy(): TwaLauncher.FallbackStrategy =
        if (BansifyWrap.prefersWebViewFallback(this)) {
            TwaLauncher.FallbackStrategy { context, twaBuilder, _, completionCallback ->
                val url = twaBuilder.uri.buildUpon()
                    .appendQueryParameter("wrap", "webview")
                    .build()
                context.startActivity(
                    Intent(context, BansifyWebViewActivity::class.java)
                        .putExtra(BansifyWebViewActivity.EXTRA_URL, url.toString())
                )
                completionCallback?.run()
            }
        } else {
            super.getFallbackStrategy()
        }

    private fun launchWhenReady() {
        if (isFinishing || isDestroyed) return
        launchTwa()
    }

    private companion object {
        /** One launch screen per process, not per Activity instance. */
        var splashAlreadyShown = false
    }
}
