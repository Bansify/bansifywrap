# bansifywrap

A small, opinionated replacement for the Bubblewrap-generated TWA project.

Instead of regenerating a full Android project on every build, `bansifywrap`
ships one Android library that every Bansify app depends on. A wrapper app then
only carries its identity: package name, launch URL, icons and a few strings.

## Why

- **One launch screen, defined in Android.** The branded splash (mark, app name,
  tagline, credit line) is a real View, so it appears instantly and never flashes
  the web page first.
- **One place to fix things.** Edge-to-edge insets, system bars and the
  Custom Tab fallback are handled once for every app.
- **Fast builds.** No project generation step: the app repo runs Gradle and
  nothing else.

## Layout

```
android/          Gradle project that builds the library
  lib/            com.bansify.wrap — the only module for now
docs/             usage notes
.github/          CI that assembles the library
```

## Status

Step 1 — the library module itself. It is not published yet, and no app depends
on it yet; `Bansify/accounts` still builds its TWA with Bubblewrap until the
migration lands.

## Using it (once published)

See [docs/QUICKSTART.md](docs/QUICKSTART.md).
