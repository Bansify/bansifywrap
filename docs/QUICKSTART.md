# Quick start

## 1. Declare the launcher activity

In the app's `AndroidManifest.xml`, inside `<application>`:

```xml
<activity
    android:name="com.bansify.wrap.BansifyLauncherActivity"
    android:exported="true"
    android:launchMode="singleTask"
    android:theme="@style/BansifyWrap.Splash">

    <!-- The page the wrapper opens. -->
    <meta-data
        android:name="android.support.customtabs.trusted.DEFAULT_URL"
        android:value="https://accounts.bansify.com/" />

    <!-- Optional: how long the launch screen stays up (default 700 ms). -->
    <meta-data
        android:name="com.bansify.wrap.SPLASH_DURATION_MS"
        android:value="700" />

    <intent-filter>
        <action android:name="android.intent.action.MAIN" />
        <category android:name="android.intent.category.LAUNCHER" />
    </intent-filter>

    <intent-filter>
        <action android:name="android.intent.action.VIEW" />
        <category android:name="android.intent.category.DEFAULT" />
        <category android:name="android.intent.category.BROWSABLE" />
        <data android:scheme="https" android:host="accounts.bansify.com" />
    </intent-filter>
</activity>
```

## 2. Add the mark

The launch screen shows the app's **mark** — the glyph on its own, no background
square — not the launcher icon. The library ships a Bansify fallback; an app
overrides it by declaring a drawable with the same name:

```
android/app/src/main/res/drawable-nodpi/bansify_wrap_mark.png
```

Use the transparent-background layer from `Bansify/icons`
(`mipmap-*/ic_launcher_foreground.png`), cropped to the glyph and exported at
512 px. A vector works too: put `bansify_wrap_mark.xml` in `res/drawable/`
instead.

## 3. The line under it

Every app shows the same line, "Bansify Ecosystem", from the library's own
`bansify_wrap_brand` string. Do not set it in the app unless a product genuinely
needs different words.

Colours and sizes live in `res/values/bansify_wrap.xml` (light) and
`res/values-night/bansify_wrap.xml` (dark) in the library
(`bansify_wrap_splash_background`, `bansify_wrap_brand_color`,
`bansify_wrap_mark_size`, `bansify_wrap_brand_margin_bottom`); override any of
them in the app's own `values/` file with the same name. Do not set the
background in one theme only: the splash has to stay legible in both.

## 4. Digital Asset Links are still required

The toolbar disappears only when the site publishes `assetlinks.json` with the
app's package name and the SHA-256 of the **release** certificate. Without it,
the wrapper opens as a normal Custom Tab with a toolbar — that is Chrome's
behaviour, not a bug in this library.

## What the library does not do

- It does not write `assetlinks.json` into your repo; `tools/assetlinks.mjs`
  prints or writes it, and you commit it to the origin.
- It does not build or sign APKs; that stays in the reusable release workflow
  (`twa-release.yml`) or in each app's own workflow.
- It does not wrap WebView by default. It launches a Trusted Web Activity, or a
  Custom Tab when the site cannot be verified; the in-app WebView is opt-in
  through `com.bansify.wrap.FALLBACK`.
