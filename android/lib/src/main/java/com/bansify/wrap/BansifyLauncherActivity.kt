package com.bansify.wrap

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.ImageView
import android.widget.TextView
import com.google.androidbrowserhelper.trusted.LauncherActivity

/**
 * Launches the site as a Trusted Web Activity, with a branded native launch
 * screen in front of it.
 *
 * The toolbar stays hidden only while Digital Asset Links verify; when they do
 * not, android-browser-helper falls back to a Custom Tab, which is the correct
 * behaviour and not something this class can or should override.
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
        handler.postDelayed(launchRunnable, BansifyWrap.splashDurationMs(this))
    }

    override fun onDestroy() {
        handler.removeCallbacks(launchRunnable)
        super.onDestroy()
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
            view.visibility = android.view.View.GONE
        } else {
            view.text = text
        }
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
