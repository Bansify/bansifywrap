# docs

Written for two readers: someone using the library in an app repo, and someone
changing the library itself. Start with whichever describes your job.

| Page | Read it when |
| --- | --- |
| [POSITIONING.md](POSITIONING.md) | You want to know why this exists, what it aims at, what it deliberately is not, and where the gaps are. **Start here.** |
| [BUBBLEWRAP.md](BUBBLEWRAP.md) | You are deciding between this library and Bubblewrap, migrating an app off a generated TWA project, or wondering whether a missing feature is a bug or a decision. |
| [QUICKSTART.md](QUICKSTART.md) | You are wiring a new app: manifest block, strings, dependency, Digital Asset Links. |
| [VERSION_GATE.md](VERSION_GATE.md) | You want to force an update on old installs without shipping a broken screen. |

## The one-paragraph summary

Every Bansify product is a website with a thin Android shell. `bansifywrap` is
that shell, written once: a library that draws a branded native launch screen,
runs an optional fail-open version gate, falls back to a Custom Tab or an
in-app WebView, and comes with a reusable GitHub workflow that builds, signs and
releases the app. An app repo carries only its identity — package name, URL,
icons and a few strings — and no generated code.

## Keeping these pages true

These are engineering notes, not marketing. When behaviour changes, change the
page in the same commit:

| Change | Page to update |
| --- | --- |
| A new meta-data key or a changed default | `QUICKSTART.md`, and the table in the main `README.md` |
| Splash layout, dwell time or theme | `BUBBLEWRAP.md` (launch screen row), `POSITIONING.md` (launch diagram) |
| Gate behaviour, timeouts or fail-open rules | `VERSION_GATE.md` |
| Release workflow inputs, secrets or outputs | `POSITIONING.md` (aim), `BUBBLEWRAP.md` (release row) |
| A new app migrates, or one is retired | `POSITIONING.md` (apps on 1.1.0 / not migrated) |
| A gap in `POSITIONING.md` is closed | Remove it from **Open gaps** rather than adding a changelog |
