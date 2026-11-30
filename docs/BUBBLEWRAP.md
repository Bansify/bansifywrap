# Bubblewrap and bansifywrap

`bansifywrap` exists because of Bubblewrap, is built on the same foundation, and
is not a drop-in replacement for it. This page records what each one does, where
they differ, and when Bubblewrap is still the better tool.

Read [POSITIONING.md](POSITIONING.md) for why this library exists at all.

## The short version

**Bubblewrap** is Google's command line tool. It reads a web manifest, asks a
few questions, and generates a complete Android Studio project — Gradle files,
manifest, resources, `twa-manifest.json` — that wraps one origin in a Trusted
Web Activity. You keep the generated project, rebuild it with `bubblewrap
build`, and regenerate it with `bubblewrap update` when the configuration
changes.

**bansifywrap** is a published Android library. There is no generated project.
The app repo is written by hand, depends on
`com.github.Bansify:bansifywrap`, and gets the launcher activity, the branded
launch screen, the version gate and the WebView fallback from the dependency.
Releases run through a reusable GitHub workflow that lives in this repository.

Same substrate — `androidx.browser` and `androidbrowserhelper` do the actual
Trusted Web Activity work in both cases. Different packaging.

## How Bubblewrap works

```
bubblewrap init --manifest=https://app.example/manifest.json
      │
      ├─ reads the web manifest: name, icons, colours, start_url, scope
      ├─ prompts for package id, versions, signing key
      └─ writes  twa-manifest.json  +  a full Android project
                          │
bubblewrap build ─────────┘  builds and signs APK + AAB
      │                     (keystore password from prompt, or
      │                      BUBBLEWRAP_KEYSTORE_PASSWORD / BUBBLEWRAP_KEY_PASSWORD)
      │
bubblewrap update ────────►  regenerates the Android project from twa-manifest.json
                             ⚠ any file added by hand is deleted or overwritten
```

Key consequences of that shape:

- The **web manifest is the source of truth** for name, icons, theme colour,
  background colour, `start_url` and `scope`. Good for a PWA that already has
  one; a duplication problem for an app whose splash text lives nowhere.
- **Configuration is centralised** in `twa-manifest.json` — versions, signing
  key path and alias, display mode, orientation, notification delegation,
  shortcuts, share target, protocol and file handlers, `additionalTrustedOrigins`,
  `minSdkVersion`, ChromeOS and Meta Quest targeting.
- **Customisation is fragile.** Anything the template does not express has to be
  edited into the generated project, where the next `update` will overwrite it.
- **The tool runs on your machine.** Node 18+, a JDK and the Android SDK, with
  build tools downloaded into the CLI's own directory on first build. CI is
  whatever you write around it.

## How bansifywrap works

```
app repo                              bansifywrap (JitPack)
  AndroidManifest.xml ─── declares com.bansify.wrap.BansifyLauncherActivity
      │                    + DEFAULT_URL, SPLASH_DURATION_MS,
      │                      VERSION_URL, STORE_URL, FALLBACK
      │
      ├─ build.gradle.kts ── implementation("com.github.Bansify:bansifywrap:1.1.0")
      │
      └─ .github/workflows/build-twa.yml
               uses: Bansify/bansifywrap/.github/workflows/twa-release.yml@main
               with: app_slug, version_name, version_code
               secrets: inherit
```

The library itself:

| Class | Role |
| --- | --- |
| `BansifyLauncherActivity` | `open` subclass of `androidbrowserhelper`'s `LauncherActivity`. Draws `bansify_wrap_splash`, waits, runs the gate, then launches the TWA. |
| `BansifyWrap` | Reads every per-app value from the host app's manifest meta-data and resources. Hardcodes no domain, name or colour. |
| `VersionGate` | Fetches `{"minVersionCode": N}` over HTTPS, 2.5 s connect and read timeouts, returns `null` on any failure. |
| `BansifyWebViewActivity` | Optional in-app fallback, used only when `FALLBACK` is `webview`. Keeps the app's own https origin inside; everything else opens in the browser. |

Two things follow from this shape: the app repo contains **no generated code**,
so nothing can be overwritten; and the release path is **shared**, so a fix to
signing or versioning lands in every app at once.

## Side by side

| | Bubblewrap | bansifywrap |
| --- | --- | --- |
| What you install | `npm i -g @bubblewrap/cli` | One Gradle dependency from JitPack |
| Node required to build | Yes, 18+ | No |
| Output | A generated Android project per app | A library; the app project is hand-written |
| Regeneration | `bubblewrap update` rewrites the project | Nothing to regenerate |
| Hand edits survive an update | No, documented as unsupported | Yes, there is no update step |
| Config source | `twa-manifest.json`, derived from the web manifest | App manifest meta-data and app resources |
| Launch screen | Launcher icon on one background colour, fade out (300 ms default) | Native layout: the app's mark alone at ~44% height, one ecosystem line near the bottom; 700 ms default dwell |
| Brand text on the launch screen | No | Yes, two optional lines |
| Splash replay on rotation | n/a (browser-owned) | Prevented: once per process |
| Icon generation | Yes: densities, adaptive, maskable, monochrome | No: mipmaps committed in the app repo |
| Notification delegation | Yes | No |
| Shortcuts, share target, protocol/file handlers | Yes | No |
| Display mode, orientation, `additionalTrustedOrigins` | Yes | No |
| ChromeOS / Meta Quest targeting | Yes | No |
| Force-update gate | Not built in | Yes, fail-open, native update screen |
| Fallback when no TWA browser | `customtabs` (default) or `webview` | `customtab` (default) or `webview`, with an own-origin-only WebView |
| `assetlinks.json` | Generated from `fingerprints` in `twa-manifest.json` | `tools/assetlinks.mjs`, run by hand |
| Live-origin check | `bubblewrap doctor` checks the *environment* (JDK/SDK) | `tools/doctor.mjs` checks a *live origin*: 200, no redirect, `application/json`, package + fingerprint present |
| Signing in CI | Passwords via environment variables; keystore path in `twa-manifest.json` | Keystore decoded from organisation secrets, alias verified, no throwaway key ever generated |
| Version numbering | `appVersion` / `appVersionCode` in `twa-manifest.json`; `update` bumps them | Typed per dispatch run, validated as dotted digits and a positive integer, never derived from a run number |
| Release output | Signed APK and AAB | Signed APK, signed AAB, `SHA256SUMS.txt`, GitHub Release |
| Reuse across repos | Each app carries its own copy of the project | `workflow_call` + library version; ~30-line caller per app |
| `minSdk` | 19 (23 for Meta Quest) | 24 |
| Who it is for | Any PWA | Bansify apps only |

## The four differences that matter

**1. A dependency instead of a generated project.** With Bubblewrap, the thing
you customise is the thing that gets regenerated. With a library, the shared
behaviour is versioned, and the app repo holds only its identity. The cost is
that the library must expose every knob an app needs — a knob that is missing is
a library change and a version bump, not a local edit.

**2. The launch screen.** This is why the project exists. Bubblewrap's splash is
an image on a background colour, and by web-manifest design the splash image and
the launcher icon are the same asset — background square included — so there is
no way to show a bare mark at a chosen size.

`bansifywrap` draws a real layout instead, modelled on the Google Workspace
launch screens: the app's mark, transparent background, 112 dp, centred and
sitting at about 44% of the screen height on `#FFFFFF` (light) or `#212121`
(dark), with a single grey "Bansify Ecosystem" line in 28 sp Roboto regular,
56 dp above the bottom, and nothing else. The mark is a
drawable the app overrides by name (`bansify_wrap_mark`), which is why the
launcher icon can be a square badge and the splash can still show the bare
glyph. Sizes, colours and the line itself are resources, overridable per app.

**3. One fix, five apps.** Changing the fallback strategy or the gate means
editing one Kotlin file and tagging a release; the apps move by changing one
version string. Under Bubblewrap, the same change is an edit in each generated
project that the next `update` may revert.

**4. Release plumbing is part of the product.** The workflow waits for JitPack
to serve the library version before Gradle runs: JitPack builds a tag on the
first request and answers 404 until it finishes, which otherwise fails the whole
release with "Could not find com.github.Bansify:bansifywrap".  `twa-release.yml` validates the
version inputs, installs the SDK platforms it needs, decodes the keystore from
organisation secrets and refuses to continue if any of the four are missing or
the alias does not exist, builds APK and AAB with the version passed in as
Gradle properties, writes checksums, uploads an artifact and publishes a GitHub
Release. An app repo gets all of that from a `workflow_dispatch` file it can
read in one screen.

## Where Bubblewrap is ahead

Honest list, because these are the reasons to reach for it:

- **Manifest-driven configuration.** Name, icons, colours and start URL come
  from the PWA's own manifest, so a rebrand is a web change, not an Android one.
- **Icons.** Density buckets, adaptive icons, maskable and monochrome variants,
  all generated from a 512 px source. Here you commit five PNGs by hand.
- **Platform features.** Notification delegation, shortcuts, share target,
  protocol and file handlers, display mode, orientation, extra trusted origins.
- **Device targeting.** ChromeOS-only and Meta Quest builds, and `minSdk` down
  to 19.
- **Environment checks.** `bubblewrap doctor` tells you why a local build will
  fail before it fails.
- **It works for any PWA**, with no organisation attached.

If a Bansify app needs one of those, the answer is not "fork the library" — it
is a considered decision, recorded in the issue, on whether to add the knob
here or keep that app on Bubblewrap.

## What we deliberately did not copy

- **A project generator.** The failure mode — regenerating over hand edits — is
  the thing this library was built to remove.
- **A `twa-manifest.json` equivalent.** A second config file beside the Android
  manifest would be two places to look; meta-data in the app manifest is one.
- **Web manifest ingestion.** The bare mark and the ecosystem line do not exist
  in a web manifest, so the manifest cannot be the single source of truth here.

## When to use which

**Use Bubblewrap** when the app is not a Bansify app, or when it needs
notification delegation, shortcuts, a share target, protocol/file handlers,
display-mode or orientation control, ChromeOS or Meta Quest targeting, or
`minSdk` below 24 — and when nobody needs brand text on the launch screen.

**Use bansifywrap** when it is a Bansify product on a Bansify origin, it should
look like the rest of the ecosystem on launch, it may need a forced update, and
its release should go through the shared workflow.

## Migrating a Bubblewrap project

1. Keep the generated project in git history as reference; stop running
   `bubblewrap update` against it.
2. In the app repo, add JitPack to `android/settings.gradle.kts` under
   `dependencyResolutionManagement` and the dependency to
   `android/app/build.gradle.kts` (see [QUICKSTART.md](QUICKSTART.md)).
3. Replace the generated `LauncherActivity` declaration with
   `com.bansify.wrap.BansifyLauncherActivity`, keeping `exported`,
   `launchMode="singleTask"` and the two intent filters.
4. Move `host` and `startUrl` from `twa-manifest.json` into the
   `DEFAULT_URL` meta-data and `launcherName` into `app_name`.
5. Copy the app's mark — the transparent-background glyph, not the launcher
   icon — into `android/app/src/main/res/drawable-nodpi/bansify_wrap_mark.png`.
5. Copy `themeColor`, `navigationColor` and `backgroundColor` values into the
   app's own `values/bansify_wrap.xml` overrides if they differ from the
   defaults.
6. Publish `app-version.json` at the origin with `{"minVersionCode": 0}` and
   declare `VERSION_URL` only once the file is live.
7. Regenerate `assetlinks.json` with `node tools/assetlinks.mjs` using the
   **release** certificate's SHA-256, and confirm it with `tools/doctor.mjs`
   against the live origin.
8. Add `.github/workflows/build-twa.yml` calling `twa-release.yml@main` with
   `permissions: contents: write` and `secrets: inherit`.
9. Delete the generated project once one release has been built and installed
   from the new path.

Nothing in the migration changes the package name or the signing certificate, so
an existing Play Store listing keeps updating — as long as the same keystore is
used, which is why the workflow refuses to generate a throwaway one.

## To verify on a device

Not established by reading the code, so not claimed here:

- Whether the browser-side TWA splash also draws after the 700 ms native screen
  on a cold start, and how that reads next to the Android 12+ system splash.
- Whether `?wrap=webview`, appended to the URL when the WebView fallback opens,
  is read by any of the web apps or is only a marker for logs.
- Whether 700 ms is the right dwell on a warm start, where the TWA may already
  be ready.
