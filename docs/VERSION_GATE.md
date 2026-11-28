# Version gate

A wrapped app is a shell around a website that changes every day. Usually that is
the point. Occasionally a release of the site stops working with an old shell —
a renamed route, a removed API, a new permission. The version gate is the way out
that does not involve shipping a broken screen.

## How it works

The app declares one optional meta-data value:

```xml
<meta-data
    android:name="com.bansify.wrap.VERSION_URL"
    android:value="https://accounts.bansify.com/app-version.json" />
```

On launch the wrapper fetches that URL, reads `minVersionCode`, and compares it
with its own version code:

```json
{ "minVersionCode": 42 }
```

- installed `versionCode` **>=** `minVersionCode` → the site opens as usual
- installed `versionCode` **<** `minVersionCode` → a native update screen appears
  with a Play Store button instead of the site

## Rules that keep it safe

- **Fail open.** If the file is missing, slow (2.5 s timeout) or malformed, the
  app opens normally. A network problem must never lock someone out of their mail.
- **Off the main thread.** The check runs on a background thread, so the launch
  screen stays responsive.
- **0 means no gate.** Ship `{"minVersionCode": 0}` until you actually need one.
- **Raise, do not lower.** The value is a floor for old installs, not a target.
  Set it to the first version code that works with the current site.
- **The update screen is native**, so it still appears if the site itself is the
  thing that broke.

## Where the file lives

It has to be served from the app's own origin, next to the rest of the site:

| Repo layout | Path |
| --- | --- |
| Vite project with `public/` | `public/app-version.json` → `/app-version.json` |
| Pages serving a `web/` folder | `web/app-version.json` → `/app-version.json` |
| `dist` copied from `web/` | `web/app-version.json` |

Check it is live before relying on it:

```bash
curl -s https://accounts.bansify.com/app-version.json
```
