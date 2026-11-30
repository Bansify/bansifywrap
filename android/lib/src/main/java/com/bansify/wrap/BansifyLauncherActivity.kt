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
 * screen in front of it: the app's mark alone, and one ecosystem line below it.
 *
 * The toolbar stays hidden only while Digital Asset Links verify; when they do
 * not, the browser shows its own toolbar. When no Trusted Web Activity browser
 * exists at all, [fallbackStrategy] decides what happens: a Custom Tab by
 * default, or the in-app WebView when the app asks for it.
 */
open class BansifyLauncherActivity : LauncherActivity() {

    private val handler = Handler(Looper.getMainLooper())
    private val launchRunnable = Runnable { launchWhenReady() }

    /** True when the launcher icon re-entered this Activity while it was stopped. */
    private var reenteredFromLauncher = false

    override fun shouldLaunchImmediately(): Boolean = false

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        reenteredFromLauncher = true
    }

    /**
     * [LauncherActivity] finishes itself here ("the user closed the Trusted Web Activity
     * and ended up here"). That is right after a Back press inside the TWA, but wrong when
     * the launcher icon brings the task back and the browser Activity was destroyed in the
     * background: the task closes, nothing opens, and the icon looks dead for a tap or two
     * until the process is recreated. When the icon is what brought us back, open the TWA
     * again instead of closing.
     */
    override fun onRestart() {
        if (reenteredFromLauncher) {
            reenteredFromLauncher = false
            // Deliberately not calling super: it would finish the Activity.
            handler.post(launchRunnable)
            return
        }
        super.onRestart()
    }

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
        findViewById<ImageView>(R.id.bansify_wrap_update_icon)
            .setImageResource(R.drawable.bansify_wrap_mark)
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

    /**
     * The mark is a drawable the app overrides by name, not the launcher icon:
     * the launcher icon carries its own background square, and the launch
     * screen wants the bare mark on the splash colour.
     */
    private fun bindBranding() {
        findViewById<ImageView>(R.id.bansify_wrap_mark)
            .setImageResource(R.drawable.bansify_wrap_mark)

        bindOptionalText(R.id.bansify_wrap_brand, R.string.bansify_wrap_brand)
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
