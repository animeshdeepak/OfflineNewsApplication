# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project

Offline-first news reader built with Kotlin Multiplatform + Compose Multiplatform (Android + iOS), backed by NewsAPI.org. Room is the single source of truth — the network only ever refreshes the local database, and every screen reads from Room via Paging. This is a portfolio/practice project: single module, smallest reasonable abstraction, no domain/mapper layer.

Full original design rationale (Room schema decisions, sealed UI state design, Koin wiring, phased task breakdown) lives in `.claude/_plan/news.md` — read it before making architectural changes, since it documents *why* things are shaped this way, not just what they are.

## Commands

```
./gradlew :composeApp:assembleDebug                          # build Android debug APK
./gradlew :composeApp:linkDebugFrameworkIosSimulatorArm64     # build iOS framework (arm64 sim only, no x86_64)
```

No test source sets exist yet in this repo.

iOS: after changing `iosApp/project.yml`, regenerate the Xcode project with `cd iosApp && xcodegen generate`. Building in Xcode auto-runs `:composeApp:embedAndSignAppleFrameworkForXcode` as a pre-build phase — no manual Gradle step needed.

### NEWS_API_KEY

Required for any NewsAPI call to succeed (build succeeds without it, but calls 401). Set via `local.properties` (`NEWS_API_KEY=...`, git-ignored) or a `NEWS_API_KEY` env var (`local.properties` wins if both set). A Gradle task (`generateApiKeys` in `composeApp/build.gradle.kts`) reads this at build time and codegens `build/generated/apiKeys/commonMain/kotlin/.../ApiKeys.kt` — a `commonMain.kotlin.srcDir` so both Android and iOS Ktor clients share the constant. Never hand-edit or commit the generated file; if you touch key-loading logic, verify with `git grep NEWS_API_KEY` that no literal key value is ever tracked.

## Architecture

Single `:composeApp` module (`commonMain`/`androidMain`/`iosMain`), package root `com.deepak.offlinenewsapplication`. No per-feature Gradle modules, no domain/mapper layer — `ArticleEntity` is used directly as the UI model end-to-end since it's a flat data class with no business logic of its own.

### Data flow

`ArticleEntity` (Room, keyed by NewsAPI article `url` — there's no stable numeric id) is the only model. Screens never talk to the network directly:

- `NewsRepository` (interface in `data/repository/`, impl `NewsRepositoryImpl`) is the sync point between network and DB. `refreshFeed()`/`refreshSearch(query)` fetch DTOs from `NewsApiService`, then **must merge with existing rows before upserting** (`dao.getByUrls` → carry forward `isBookmarked`/`bookmarkedAt`/`searchQuery`/`searchPosition` from the row being replaced) — because Room's `@Upsert` replaces the whole row, a naive upsert would silently un-bookmark articles or clobber another search's ranking on any overlapping URL. This merge logic belongs in the repository, not the DAO.
- Ordering is server-rank, not time: `feedPosition`/`searchPosition` columns record NewsAPI's response order; `publishedAt` is a raw ISO string kept for display only and never used to sort.
- `ArticleDao` is an abstract class (not an interface) because `@Transaction` methods (`replaceFeed`, `replaceSearch`) compose other `@Query` calls. `purgeOrphans()` deletes rows that are neither bookmarked nor positioned in any current feed/search set, and is called opportunistically after every refresh (no periodic job).
- Because Room's `PagingSource` hooks `InvalidationTracker`, any DAO write auto-invalidates and Paging re-fetches — never call `pagingItems.refresh()` manually after a repository write.
- `AppDatabase` uses Room KMP's `@ConstructedBy` pattern (`expect object AppDatabaseConstructor`, actual is KSP-generated per target — never hand-write it). Only DB *construction* (Context+path on Android, `NSFileManager` Documents-dir path on iOS) is platform-specific, isolated in `platformModule()`; `getRoomDatabase(builder)` applies `BundledSQLiteDriver()` identically on both platforms.

### Screen state pattern (MVI-ish, repeated per screen)

Every screen (`Feed`, `Search`, `Bookmarks`, `ArticleDetail`) follows the same shape: `<Screen>UiState` (sealed interface) + `<Screen>ViewModel` + `<Screen>Screen` composable, each with its own Koin module (`di/<Screen>Module.kt`) to avoid merge conflicts across parallel screen work.

Paging's own `LoadState` is deliberately **not** folded into the screen-level state — it only governs item-level append/DB-read spinners inside the composable, since Paging here only ever reads Room (no `RemoteMediator`). The screen-level sealed state instead reflects network refresh status combined with DB-existence, via one `combine {}` of ViewModel-owned `isRefreshing`/`refreshError` StateFlows and a `hasFeedCache()`-style Flow from the repository:

```kotlin
sealed interface FeedUiState {
    data object Loading : FeedUiState                              // first-ever refresh in flight, no cache yet
    data object Content : FeedUiState                               // cache present, no error
    data class OfflineWithCache(val message: String) : FeedUiState  // refresh failed, cache exists — stale list + banner
    data class Error(val message: String) : FeedUiState             // refresh failed, nothing cached
}
```

The composable switches on `uiState` for screen *mode*; only within `Content`/`OfflineWithCache` does it collect `pagingDataFlow.collectAsLazyPagingItems()`. An empty result set is `Content` with `itemCount == 0` — there is no separate empty-state variant. `SearchViewModel` rebuilds its `Pager` via `flatMapLatest` on query change. `ArticleDetailUiState` keeps the same 4-variant shape for cross-screen consistency even though `OfflineWithCache` is structurally unreachable there (no network call of its own — the article is always pre-fetched into Room by whichever list screen linked to it).

### DI (Koin)

`di/AppModule.kt`'s `appModules()` aggregates every module: `platformModule()` (expect/actual — Android/iOS-specific bindings), `networkModule`, `daoModule`, `repositoryModule`, and one `viewModel {}` module per screen. `initKoin()` starts Koin with that list. Android's `NewsApplication.onCreate` calls `initKoin { androidContext(this) }`; iOS's `MainViewController()` calls `initKoin()` lazily with an idempotency guard before returning `ComposeUIViewController { App() }`. When adding a new screen or repository, add its module to both the relevant `di/*Module.kt` file and the `appModules()` list.

### Navigation

`org.jetbrains.androidx.navigation` (JetBrains multiplatform fork — not `androidx.navigation3`, whose UI layer is Android-only), using type-safe `@Serializable` routes defined in `ui/navigation/Destination.kt`. Bottom bar (`NewsBottomBar`) shows only Feed and Bookmarks; Search is reached solely via Feed's top-bar search icon and is not a bottom-bar destination. `ArticleDetail` is pushed from any of the three list screens, keyed by the article's Room `url`.

### Platform-specific code

Only three things are platform-specific, each isolated behind `expect`/`actual`: `platformModule()` (DI), `AppDatabase` construction path, and the Ktor `HttpClient` engine (OkHttp on Android, Darwin on iOS). Everything else — UI, ViewModels, repository, DAO queries, DTOs — lives in `commonMain`.

### Free-tier content truncation

NewsAPI's free Developer plan truncates `content` to ~200 characters. This is expected, not a bug — the Article Detail screen must show a "Read full article" outbound link rather than presenting the truncated snippet as the complete body.
