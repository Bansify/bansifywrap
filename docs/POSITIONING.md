# What bansifywrap is for

Aim, motive, position and limits of this repository. Read this first if you are
new to the code; read [BUBBLEWRAP.md](BUBBLEWRAP.md) if you are deciding between
this library and the tool it replaces.

## One line

`bansifywrap` is the shared Android shell for Bansify's web apps: one library,
one launch screen, one release workflow, so an app repo carries only its
identity.

## The problem it solves

Every Bansify product is a website first and an Android app second. The app
exists so the product has an icon on the home screen, opens without a URL bar,
and can be updated through the Play Store. That job — wrapping an origin in a
Trusted Web Activity — is already solved by Google's Bubblewrap, which
generates a full Android project per app.

Bubblewrap's model breaks down at ecosystem scale for three reasons:

1. **The launch screen is one image.** Bubblewrap builds it from the launcher
   icon and one background colour, with a fade — and by web-manifest design the
   splash image *is* the launcher icon, background square included. Bansify's
   launch screen wants the opposite: the bare mark on near-black, large, at a
   chosen height, with one ecosystem line low on the screen. None of that fits
   in a generated image.
2. **The project is generated, not written.** `bubblewrap update` regenerates
   the Android project from `twa-manifest.json` and, as its own README warns,
   deletes or overwrites any file added by hand. Every customisation has to be
   re-applied, or kept out of the project entirely.
3. **Thirty apps, thirty copies.** Build, signing, versioning and release
   plumbing live inside each generated project. A fix to the fallback strategy,
   the insets or the signing steps is a fix in thirty places.

## The motive

It started with the splash screen. The first version existed to replace
Bubblewrap's icon-only launch screen with a branded one that appears instantly,
because a native View draws before the browser process is warm, and because a
flash of the web page before the brand is the wrong first frame for a product.

The version gate, the WebView fallback and the reusable release workflow came
later, each for the same reason: something that was being copy-pasted across app
repos was better fixed once.

## The aim

A new Bansify app should ship with four small files and nothing else:

| File | Lines (typical) | What it holds |
| --- | --- | --- |
| `android/app/src/main/AndroidManifest.xml` | ~50 | The launcher activity, `DEFAULT_URL`, splash duration, version URL, intent filters |
| `android/app/src/main/res/values/strings.xml` | ~10 | App name, `asset_statements` |
| `android/app/src/main/res/drawable-nodpi/bansify_wrap_mark.png` | one file | The app's mark, transparent background |
| `android/app/build.gradle.kts` | ~65 | `applicationId`, `versionCode`/`versionName` from properties, signing from environment |
| `.github/workflows/build-twa.yml` | ~30 | A `workflow_dispatch` that calls the shared release workflow |

Done looks like this:

- **One launch experience.** Every app shows the same branded screen, built the
  same way, with its own mark and words.
- **One place to fix things.** Insets, fallback, gate and signing change once,
  then five apps pick it up by moving a version number.
- **No generated code.** The app repo is written by hand; nothing regenerates
  over it, so nothing is lost on an update.
- **A release is a deliberate act.** Versions are typed per run and validated,
  never derived from a run number, and a release always produces a signed APK,
  a signed AAB, checksums and a GitHub Release.

## How a launch works

```
launcher tap
   │
   ├─ system splash (Android 12+, drawn by the OS from the app theme)
   │
   ├─ BansifyLauncherActivity.onCreate
   │     ├─ Activity recreated? ─────────────────────► launch now
   │     ├─ draw bansify_wrap_splash: mark at 44% height, brand line at the bottom
   │     └─ VERSION_URL declared?
   │           ├─ no ────────────────────────────────► wait SPLASH_DURATION_MS
   │           └─ yes ─ background fetch, 2.5 s timeouts, fail open
   │                     ├─ installed >= minVersionCode ──► wait, then launch
   │                     └─ installed <  minVersionCode ──► native update screen
   │                                                          (STORE_URL or market://)
   └─ launchTwa()
         ├─ Digital Asset Links verified ──► full screen, no URL bar
         ├─ not verified ─────────────────► Custom Tab with a toolbar (Chrome's behaviour)
         └─ no TWA-capable browser
               ├─ FALLBACK unset/"customtab" ──► Custom Tab
               └─ FALLBACK="webview" ─────────► BansifyWebViewActivity,
                                                own origin only, rest leaves the app
```

The splash is shown once per process, not once per Activity, so a rotation or a
recreated Activity never replays it.

**Coming back from the background.** `LauncherActivity` finishes itself in
`onRestart()` — "the user closed the Trusted Web Activity and ended up here" —
which is right after a Back press inside the TWA, but wrong when the launcher
icon brings the task back and the browser Activity was destroyed while the app
was in the background: the task closes and the icon looks dead for a tap or two.
`BansifyLauncherActivity` overrides `onNewIntent` and `onRestart` to tell the two
apart, and reopens the TWA when the icon was what brought the app back.

## The launch screen, exactly

Settled, so a redesign is a deliberate decision rather than a drift:

| | Value | Where |
| --- | --- | --- |
| Background | Light `#FFFFFF`, dark `#212121`; status and navigation bars match | `bansify_wrap_splash_background`, `values-night/` |
| Mark | 112 dp box, `fitCenter`, transparent background, no frame or clip | `@drawable/bansify_wrap_mark`, `bansify_wrap_mark_size` |
| Mark position | centred horizontally, centre at ~44% of screen height (44/56 weight split) | `bansify_wrap_splash.xml` |
| Line under it | "Bansify Ecosystem", 28 sp Roboto regular (not bold), light `#5F6368` / dark `#BDBDBD`, centred, 56 dp above the bottom | `bansify_wrap_brand`, `bansify_wrap_brand_color`, `bansify_wrap_brand_margin_bottom` |
| Dwell | 700 ms, then the TWA launches | `com.bansify.wrap.SPLASH_DURATION_MS` |
| Shown | once per process | `BansifyLauncherActivity` |

The app name and tagline are deliberately **not** on this screen: the mark
carries the identity, and the bottom line is the same in every app. An app that
wants the old two-line layout overrides the layout resource.

## Position

`bansifywrap` is not a general-purpose TWA tool and does not try to be one. Its
position is the last mile of Bansify's own stack.

| Approach | What it is | Why not it |
| --- | --- | --- |
| **Bubblewrap** | Google's CLI that generates a per-app Android project from a web manifest | Right tool for a single PWA; the launch screen cannot carry brand text, and `update` overwrites hand edits |
| **PWABuilder** | Hosted project generator, same TWA output | Same limits as Bubblewrap, plus a download step instead of a dependency |
| **Capacitor / Cordova** | Real native shell with a plugin bridge | Native build weight and a JS bridge for an app that is only a website in a frame |
| **A hand-written WebView app** | Your own Activity around `WebView` | No shared cookies with the browser, no TWA polish, and every app re-implements the same shell |
| **`bansifywrap`** | A library that every Bansify app depends on, plus one reusable release workflow | The Bansify answer: identity in the app, behaviour in the library |

It sits on top of the same foundation Bubblewrap uses — `androidx.browser` and
`androidbrowserhelper` — so it inherits Chrome's TWA behaviour rather than
reimplementing it. The difference is packaging: a versioned dependency and a
native launch screen, instead of a generated project.

## Who it serves

- **Bansify app repos** — the five below today; any new one tomorrow.
- **Whoever ships those apps** — one dispatch, four required secrets at
  organisation level, no local Android toolchain needed to release.

### Apps on 1.1.0

`accounts`, `mail`, `pay`, `ai`, `gitplus`

### Not migrated

| App | Why |
| --- | --- |
| `meet` | No icon asset in the repo yet |
| `drive` | Repository is archived |
| `store`, `files`, `docs` | No wrapper app planned yet |

## Non-goals

Written down so they are not re-litigated in every pull request:

- **Not a PWA generator.** The library does not read a web manifest. Name,
  mark, icons and URL are declared by the app, on purpose: the mark and the
  ecosystem line are not in any manifest, and a second source of truth would
  drift.
- **Not an icon pipeline.** Mipmaps are committed in the app repo. There is no
  `bubblewrap`-style icon generation.
- **Not a Play Console publisher.** The workflow builds and releases on GitHub;
  uploading to Play stays a manual step.
- **Not a native bridge.** No JavaScript interface, no plugins. If an app needs
  native capability, it is no longer a wrapper app.
- **Not licensed for reuse yet.** There is no `LICENSE` file, so the code is
  public but not granted for reuse. That is a gap, not a position.

## Open gaps

Known and not yet done, in rough order of how much they cost:

1. **No license.** Blocks any external use and makes the repo's status
   ambiguous.
2. **No CLI.** `bansifywrap init` would generate the four files above from a
   slug, a URL and a name.
3. **`assetlinks.json` is manual.** `tools/assetlinks.mjs` generates it, but
   nothing writes it into an app repo or checks it in CI; a wrong certificate
   fingerprint only shows up as a URL bar on a real device.
4. **No tests.** `VersionGate` parsing, the meta-data defaults and the fallback
   choice are untested; the library CI only assembles the release variant.
5. **Public docs.** This folder is the start; `README.md` still lists
   documentation as unbuilt.
6. **Double splash on cold start.** The library draws its own screen for 700 ms
   and then hands over to the TWA, and Android 12+ draws a system splash before
   either. Whether the browser-side TWA splash also appears after ours needs
   checking on a low-end device.

## How to judge a change

Rules that follow from the above, useful in review:

- **Nothing app-specific in the library.** No domain, no name, no colour, no
  drawable. If it differs per app, it is meta-data or a resource the app
  overrides.
- **Fail open.** A network problem, a missing file or a malformed response must
  never stop someone opening their app. The version gate is the only network
  call and it treats every error as "no gate".
- **The app owns its identity, the library owns behaviour.** Splash layout,
  fallback strategy and gate logic are library; text, icons and URLs are app.
- **One launch screen per process.** Anything that could replay the splash on a
  recreate is a bug.
- **Versions are typed, never derived.** A release exists because a person chose
  a version, not because a counter moved.
