# Offline News Application

An offline-first news reader built with Kotlin Multiplatform + Compose Multiplatform (Android + iOS), backed by [NewsAPI.org](https://newsapi.org/). Room is the single source of truth: the network only ever refreshes the local database, and every screen reads from Room via Paging.

This is a portfolio/practice project — smallest reasonable module count, no abstraction layers built ahead of a second use case.

## About this project

The goal here is to demonstrate a real, working **offline-first sync pattern** shared across Android and iOS from one codebase, rather than to build out a large feature surface. Every screen — Feed, Search, Bookmarks, Article Detail — reads exclusively from Room via Paging; the network's only job is to refresh what's on disk. That single rule is what lets the app work fully offline, survive process death, and stay consistent whether you're online, offline, or flaky-network.

It's intentionally scoped as a **single Gradle module** with no domain/mapper layer: `ArticleEntity` is the UI model end-to-end. That's a deliberate choice for a project this size — a domain layer here would be indirection with no payoff, since there's exactly one data shape and no business rules to isolate it from. The full design rationale (Room schema decisions, sealed UI state design, Koin wiring, phased task breakdown) is documented in `.claude/_plan/news.md`.

## Features

- **Feed** — top headlines, pull-to-refresh, offline-cached
- **Search** — full-text search via NewsAPI's `everything` endpoint
- **Bookmarks** — save-for-offline (stores the ~200-char free-tier snippet, not the full article — the Article Detail screen shows a "Read full article" outbound link rather than pretending it has the complete body)
- **Article Detail** — full cached content + bookmark toggle

## Tech stack

| Layer | Library |
|---|---|
| Language | Kotlin 2.4.0 (Kotlin Multiplatform) |
| UI | Compose Multiplatform 1.11.1 |
| Navigation | Navigation Compose (JetBrains multiplatform fork) 2.9.2, type-safe `@Serializable` routes |
| DI | Koin 4.2.2 |
| Networking | Ktor 3.5.1 (OkHttp engine on Android, Darwin engine on iOS) |
| Persistence | Room 2.8.4 (KMP, Bundled SQLite driver) — single source of truth |
| Paging | Paging 3.5.0, backed directly by Room `PagingSource` |
| Image loading | Coil 3.5.0 |
| iOS project generation | XcodeGen |

## Architecture

**Data flow.** `NewsRepository` is the only sync point between network and database — screens never talk to the network directly. On every refresh, it fetches DTOs from `NewsApiService`, merges them with existing rows (`dao.getByUrls`, carrying forward `isBookmarked`/`bookmarkedAt`/`searchQuery`/`searchPosition`), and upserts. This merge step matters: Room's `@Upsert` replaces the whole row, so a naive upsert would silently un-bookmark articles or clobber another search's ranking on any overlapping URL.

- Ordering is server-rank, not time — `feedPosition`/`searchPosition` columns preserve NewsAPI's response order; `publishedAt` is display-only and never used to sort.
- `ArticleDao` is an abstract class (not an interface) so its `@Transaction` methods can compose other `@Query` calls atomically. `purgeOrphans()` removes rows that are neither bookmarked nor positioned in any current feed/search set, run opportunistically after each refresh.
- Because Room's `PagingSource` hooks into `InvalidationTracker`, any DAO write auto-invalidates open Paging streams — there's no manual `refresh()` call anywhere in the app.

**Screen state (MVI-ish).** Every screen follows `<Screen>UiState` (sealed interface) + `<Screen>ViewModel` + `<Screen>Screen` composable, each wired through its own Koin module. Paging's own `LoadState` only drives item-level (append/DB-read) spinners inside the list; the screen-level state instead reflects refresh-vs-cache status:

```kotlin
sealed interface FeedUiState {
    data object Loading : FeedUiState                              // first-ever refresh, no cache yet
    data object Content : FeedUiState                               // cache present, no error
    data class OfflineWithCache(val message: String) : FeedUiState  // refresh failed, cache exists — stale list + banner
    data class Error(val message: String) : FeedUiState             // refresh failed, nothing cached
}
```

**DI (Koin).** `di/AppModule.kt` aggregates `platformModule()` (expect/actual), `networkModule`, `daoModule`, `repositoryModule`, and one `viewModel {}` module per screen. Android starts Koin in `Application.onCreate`; iOS starts it lazily (with an idempotency guard) before the first Compose view controller is created.

**Platform-specific surface.** Only three things are `expect`/`actual`: `platformModule()`, `AppDatabase` construction (Context-based path on Android, `NSFileManager` Documents-dir path on iOS), and the Ktor engine (OkHttp / Darwin). Everything else — UI, ViewModels, repository, DAO, DTOs — lives in `commonMain`.

```
composeApp/src/
├── commonMain/kotlin/.../offlinenewsapplication/
│   ├── data/
│   │   ├── local/          # ArticleEntity, ArticleDao, AppDatabase
│   │   ├── remote/dto/     # NewsApiService, NewsAPI response DTOs
│   │   └── repository/     # NewsRepository (network/DB merge point)
│   ├── di/                 # Koin modules (network, dao, repository, per-screen)
│   ├── image/               # Coil3 platform image loading setup
│   └── ui/
│       ├── feed/            # Feed screen (UiState + ViewModel + composable)
│       ├── search/          # Search screen
│       ├── bookmarks/        # Bookmarks screen
│       ├── articledetail/    # Article Detail screen
│       ├── components/       # Shared list/state composables
│       ├── navigation/       # Type-safe nav graph (Destination.kt)
│       └── theme/
├── androidMain/…/di/         # Android platformModule() actual
└── iosMain/…/di/             # iOS platformModule() actual
```

## Clean code practices

- **Single source of truth** — Room, not the network or ViewModel state, is authoritative; this eliminates a whole class of "stale UI vs. stale cache" bugs.
- **No premature abstraction** — no domain/mapper/use-case layer, no per-feature Gradle modules. The abstractions that do exist (repository interface, sealed UI state, expect/actual) each earn their place by isolating something that genuinely varies (data source, screen mode, platform).
- **Explicit merge logic over implicit convenience** — the repository's upsert-merge step is deliberately spelled out rather than relying on Room defaults, because the correctness cost of getting it wrong (silently dropping bookmarks) is higher than the verbosity cost of writing it out.
- **Type-safe navigation** — routes are `@Serializable` data classes/objects, not string paths, so destination arguments are compile-time checked.
- **Consistent screen shape** — every screen repeats the same `UiState` + `ViewModel` + Koin module pattern, keeping the codebase predictable to navigate even as it grows.

## Compose Multiplatform

The UI, navigation graph, ViewModels, and DI wiring all live in `commonMain` and render identically on Android and iOS — only three narrow seams (`platformModule()`, `AppDatabase` construction, Ktor engine) are platform-specific. On iOS, `MainViewController()` initializes Koin idempotently and hands back a `ComposeUIViewController { App() }`; the Xcode project is a thin, generated shell (via XcodeGen) around the shared Kotlin framework, with its own pre-build phase invoking Gradle so no manual build step is needed.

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
