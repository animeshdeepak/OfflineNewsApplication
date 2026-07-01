# Offline News Application

An offline-first news reader built with Kotlin Multiplatform + Compose Multiplatform (Android + iOS), backed by [NewsAPI.org](https://newsapi.org/). Room is the single source of truth: the network only ever refreshes the local database, and every screen reads from Room via Paging.

This is a portfolio/practice project — smallest reasonable module count, no abstraction layers built ahead of a second use case.

## Features

- **Feed** — top headlines, pull-to-refresh, offline-cached
- **Search** — full-text search via NewsAPI's `everything` endpoint
- **Bookmarks** — save-for-offline (stores the ~200-char free-tier snippet, not the full article — the Article Detail screen shows a "Read full article" outbound link rather than pretending it has the complete body)
- **Article Detail** — full cached content + bookmark toggle

## Tech stack

Kotlin 2.4.0 · Compose Multiplatform 1.11.1 · Koin 4.2.2 · Ktor 3.5.1 · Room 2.8.4 (KMP, Bundled SQLite) · Paging 3.5.0 · Coil 3.5.0 · Navigation Compose (JetBrains multiplatform fork) 2.9.2

## Setup

1. Get a free API key at [newsapi.org](https://newsapi.org/register). The free Developer plan is dev/local use only and truncates article content to ~200 characters — this is expected and handled by the UI.
2. Add it to `local.properties` (git-ignored, never committed) at the repo root:
   ```
   NEWS_API_KEY=your_key_here
   ```
   Alternatively, set a `NEWS_API_KEY` environment variable (useful for CI) — `local.properties` takes precedence if both are set. If neither is set, the build succeeds but every NewsAPI call fails with 401.

## Running on Android

```
./gradlew :composeApp:assembleDebug
```
Or open the project in Android Studio and run the `composeApp` configuration on an emulator or device (minSdk 24).

## Running on iOS

The `iosApp/` folder is a thin Xcode project generated with [XcodeGen](https://github.com/yonaskolb/XcodeGen) from `iosApp/project.yml`. To regenerate it after changing `project.yml`:
```
cd iosApp && xcodegen generate
```
Then open `iosApp/iosApp.xcodeproj` in Xcode and run on an iOS 15.0+ simulator or device. The project's pre-build phase runs `./gradlew :composeApp:embedAndSignAppleFrameworkForXcode` automatically, so no manual Gradle step is needed before building in Xcode.

Only an `arm64` iOS Simulator target is built (no Intel/`x86_64` simulator support) — Compose Multiplatform, Paging, and Coil no longer publish `iosX64` artifacts as of the versions used here.

## Architecture

Single `:composeApp` module (`commonMain`/`androidMain`/`iosMain`) — no per-feature modules, no domain/mapper layer. `ArticleEntity` is used directly as the UI model end-to-end since it's a flat data class with no business logic of its own. See `.claude/_plan/news.md` for the full implementation plan, including the Room schema, sealed UI state design, and Koin wiring.
