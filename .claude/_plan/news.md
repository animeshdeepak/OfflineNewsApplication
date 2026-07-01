# Offline-First News App — KMP/CMP Implementation Plan

## Context

The repo currently contains a plain single-module Android app scaffold (`:app`, AGP 9.1.1, Kotlin 2.2.10, default "Hello Android" Compose template — no repositories, ViewModels, networking, or DB). The goal is to turn this into a Kotlin Multiplatform + Compose Multiplatform offline-first news app (Android + iOS) backed by NewsAPI.org, per the project brief. This is a portfolio MVP: smallest module count, no premature abstraction, Room as the single source of truth, network only ever refreshes the DB.

## Decisions made during planning (confirmed with user, do not re-litigate)

1. **Module layout**: single `:composeApp` module (official CMP wizard shape) with commonMain/androidMain/iosMain. androidMain holds the Activity and produces the Android app directly — no separate `:androidApp` module. Thin `iosApp/` Xcode project consumes composeApp as a framework. `:app` is deleted; its boilerplate (MainActivity, Theme/Color/Type) is migrated into composeApp.
2. **Pagination**: simple Room-backed `Pager`/`PagingSource` (via Room's native `PagingSource<Int, T>` query support), **no RemoteMediator**. Refresh (pull-to-refresh / search-submit) does one bounded network fetch (up to 100 articles), upserts into Room; Paging only ever reads Room.
3. **Navigation**: bottom nav with **Feed** and **Bookmarks** tabs. Feed's top app bar has a search icon → dedicated **Search** screen (separate route, `everything` endpoint). **Article Detail** is pushed from any of the three, keyed by the article's Room `url`.

## Confirmed library versions (verified current as of 2026-07-01)

| Library | Version | Notes |
|---|---|---|
| Kotlin | 2.4.0 | |
| Compose Multiplatform (org.jetbrains.compose) | 1.11.0 | |
| AGP | 9.2.0 (fallback 9.1.1 if friction) | |
| Koin | 4.2.2 | `koin-core`, `koin-compose`, `koin-compose-viewmodel` |
| Ktor client | 3.5.1 | `ktor-client-darwin` (iOS), `ktor-client-okhttp` (Android), content-negotiation + kotlinx-json |
| Room | 2.8.4 | `room-runtime`, `room-compiler` (KSP), `androidx.sqlite:sqlite-bundled:2.6.2` — KSP needed for PagingSource codegen, no RemoteMediator classes used |
| androidx.paging | 3.4.2 | `paging-common`, `paging-compose` only (NOT `paging-runtime`, Android-only) |
| Coil3 | 3.5.0 | `coil-compose`, `coil-network-ktor3` (required cross-platform engine) |
| Navigation | `org.jetbrains.androidx.navigation:navigation-compose` 2.9.2 | JetBrains multiplatform fork, NOT androidx.navigation3 (its UI layer is Android-only) |
| kotlinx-serialization-json | 1.11.0 | |
| kotlinx-datetime | 0.8.0 | used only for `bookmarkedAt` timestamp |

NewsAPI: feed = `GET /v2/top-headlines?country=us` (no category filter, MVP default), search = `GET /v2/everything?q=&sortBy=`. Free-tier: dev/local only, content truncated ~200 chars — Article Detail UI must show a "Read full article" outbound link, not pretend it's the full body.

## Architecture

### Package structure (composeApp, root package `com.deepak.offlinenewsapplication`)

No domain/mapping layer — `ArticleEntity` is used directly as the UI model end-to-end (deliberate MVP simplification; it's a flat 13-field data class with no business logic, a mapping layer buys nothing here).

```
commonMain/.../
  App.kt                          // theme + Scaffold + NavHost + bottom bar
  di/{AppModule,NetworkModule,DaoModule,RepositoryModule,FeedModule,SearchModule,BookmarksModule,ArticleDetailModule}.kt
  data/local/{ArticleEntity,ArticleDao,AppDatabase,RoomDatabaseFactory}.kt
  data/remote/dto/{ArticleDto,SourceDto,NewsApiResponseDto}.kt
  data/remote/{NewsApiService,HttpClientFactory}.kt
  data/repository/{NewsRepository,NewsRepositoryImpl}.kt
  ui/theme/{Color,Theme,Type}.kt  // ported from app/
  ui/navigation/{Destination,NavGraph,NewsBottomBar}.kt
  ui/components/{ArticleListItem,ErrorView,OfflineBanner,FullScreenLoading}.kt
  ui/feed/{FeedScreen,FeedViewModel,FeedUiState}.kt
  ui/search/{SearchScreen,SearchViewModel,SearchUiState}.kt
  ui/bookmarks/{BookmarksScreen,BookmarksViewModel,BookmarksUiState}.kt
  ui/articledetail/{ArticleDetailScreen,ArticleDetailViewModel,ArticleDetailUiState}.kt
androidMain/.../
  MainActivity.kt, NewsApplication.kt, di/PlatformModule.android.kt, AndroidManifest.xml
iosMain/.../
  di/PlatformModule.ios.kt, MainViewController.kt
iosApp/  // Xcode project: iOSApp.swift, ContentView.swift, Info.plist
```

### Room schema (single entity, single DAO)

```kotlin
@Entity(tableName = "articles", indices = [Index("feedPosition"), Index("searchQuery","searchPosition")])
data class ArticleEntity(
    @PrimaryKey val url: String,       // NewsAPI has no stable numeric id; url is the natural key
    val sourceName: String?, val author: String?, val title: String,
    val description: String?, val urlToImage: String?, val publishedAt: String?, val content: String?,
    val isBookmarked: Boolean = false, val bookmarkedAt: Long? = null,
    val feedPosition: Int? = null,               // non-null only while in current top-headlines result set
    val searchQuery: String? = null, val searchPosition: Int? = null,  // non-null only for the most recent search
)
```

`publishedAt` stays a raw ISO string (display-only, never used for ordering — server rank via `feedPosition`/`searchPosition` is the order).

**Merge-before-upsert is required**: `@Upsert` replaces the whole row, so a feed refresh must carry forward `isBookmarked`/`bookmarkedAt`/`searchQuery`/`searchPosition` from existing rows (via `getByUrls`) before upserting — otherwise a refresh silently un-bookmarks articles or clobbers an unrelated search's positions for any overlapping URL. This merge logic lives in the repository, not the DAO.

DAO (abstract class, not interface — needed for `@Transaction` methods composing other `@Query` calls):
- Writes: `upsertAll`, `getByUrls`, `clearFeedPositions`/`replaceFeed` (transaction), `clearSearchPositions`/`replaceSearch` (transaction — MVP has no multi-query cache, every new search replaces the last), `setBookmarked`, `purgeOrphans` (delete rows that are neither bookmarked nor positioned in any current set — called opportunistically after each refresh, no periodic job needed).
- Paging reads: `pagingSourceFeed()`, `pagingSourceSearch(query)`, `pagingSourceBookmarks()` — each returns `PagingSource<Int, ArticleEntity>`.
- Other reads: `observeArticle(url): Flow<ArticleEntity?>`, `hasFeedCache()`/`hasSearchCache(query): Flow<Boolean>` (drive the sealed UI state, see below).

`AppDatabase` uses Room KMP's `@ConstructedBy` pattern (`expect object AppDatabaseConstructor` — KSP auto-generates the `actual` per target, do not hand-write it). A shared `getRoomDatabase(builder)` helper applies `BundledSQLiteDriver()` identically on both platforms; only the `RoomDatabase.Builder` *construction* (Context+path on Android, `NSFileManager` Documents-dir path on iOS) is platform-specific, isolated in `platformModule()`.

### Network layer

`NewsApiService` (feed: `getTopHeadlines(country="us", pageSize=100)`; search: `searchEverything(query, sortBy="publishedAt", pageSize=100)`) returns `NewsApiResponseDto` (status/totalResults/articles/code/message) built from `ArticleDto`/`SourceDto`, all `@Serializable`. `HttpClient` is built per-platform engine (OkHttp/Darwin) with `ContentNegotiation` + kotlinx-json, and a `DefaultRequest` header injecting `NEWS_API_KEY` (see codegen below). `expectSuccess = true` so non-2xx throws, caught in the repository.

`NewsRepository` interface — the hard sync point between Phase 1 (leaf infra) and Phase 3 (screens):
```kotlin
interface NewsRepository {
    suspend fun refreshFeed()
    suspend fun refreshSearch(query: String)
    suspend fun setBookmarked(url: String, bookmarked: Boolean)
    fun feedPagingSource(): PagingSource<Int, ArticleEntity>
    fun searchPagingSource(query: String): PagingSource<Int, ArticleEntity>
    fun bookmarksPagingSource(): PagingSource<Int, ArticleEntity>
    fun observeArticle(url: String): Flow<ArticleEntity?>
    fun hasFeedCache(): Flow<Boolean>
    fun hasSearchCache(query: String): Flow<Boolean>
}
```
`refreshFeed`/`refreshSearch` do: fetch DTOs → `dao.getByUrls(urls)` → map DTO→Entity carrying forward the *other* operation's fields from existing rows → `dao.replaceFeed/replaceSearch` → `dao.purgeOrphans()`.

### Sealed UI state vs. Paging's LoadState (resolved)

Since Paging only ever reads Room (no RemoteMediator), Paging's own `LoadState` governs only item-level append/DB-read spinners inside the Composable — it is **not** folded into the screen-level sealed state. The sealed state instead reflects the ViewModel-owned network refresh (`isRefreshing`/`refreshError` StateFlows) combined with a DB-existence Flow (`hasFeedCache()`), combined via a single `combine {}` — one source of truth, no duplicated state machine:

```kotlin
sealed interface FeedUiState {
    data object Loading : FeedUiState                              // first-ever refresh in flight, no cache yet
    data object Content : FeedUiState                               // cache present, no error
    data class OfflineWithCache(val message: String) : FeedUiState  // refresh failed, cache exists — stale list + banner
    data class Error(val message: String) : FeedUiState             // refresh failed, nothing cached
}
```
Composable switches on `uiState` for the screen *mode*; only within `Content`/`OfflineWithCache` does it collect `pagingDataFlow.collectAsLazyPagingItems()`. Empty results are `Content` with `itemCount == 0` — no separate empty state. `SearchUiState`/`BookmarksUiState` are structurally identical; `SearchViewModel` rebuilds its Pager via `flatMapLatest` on query change. `ArticleDetailUiState` keeps the same 4-variant shape for cross-screen consistency, though `OfflineWithCache` is structurally unreachable there (detail has no network call of its own, article always pre-exists in Room) — documented explicitly rather than dropped, since uniformity across screens was a stated requirement.

Because Room's `PagingSource` is wired to `InvalidationTracker`, any DAO write auto-invalidates and Paging re-fetches — no manual `pagingItems.refresh()` needed after `repository.refreshFeed()`.

### Koin wiring

`networkModule` (Json, HttpClient, NewsApiService), `daoModule` (ArticleDao from AppDatabase), `repositoryModule` (NewsRepository binding), one small `viewModel {}` module per screen (kept separate to avoid merge conflicts across parallel screen work). Only `AppDatabase` construction and the Ktor engine are platform-different — both isolated in `expect fun platformModule(): Module` / per-platform `actual`. `appModules()` aggregates all; `initKoin()` starts Koin. Android: `NewsApplication.onCreate` calls `initKoin { androidContext(this) }`. iOS: `MainViewController()` calls `initKoin()` lazily with an idempotency guard, then returns `ComposeUIViewController { App() }`.

### API key codegen (Gradle-time, no third-party plugin)

A Gradle task in `composeApp/build.gradle.kts` reads `NEWS_API_KEY` from root `local.properties` (fallback: env var for CI), and writes a generated `ApiKeys.kt` (`internal const val NEWS_API_KEY = "..."`) into `build/generated/apiKeys/commonMain/kotlin/...`, registered via `commonMain.kotlin.srcDir(generateApiKeys)` so the task dependency wires automatically. Output lives under `build/` (excluded by `composeApp/.gitignore`, mirroring `app/.gitignore`'s existing `/build` pattern) — never committed. `HttpClientFactory.kt` imports the constant directly. Warn (not fail) the build if the key is blank.

### Navigation

`org.jetbrains.androidx.navigation` type-safe `@Serializable` routes: `Destination.{Feed, Search, Bookmarks, ArticleDetail(url: String)}`. Bottom bar shows exactly 2 items (Feed, Bookmarks); Search is reached only via Feed's top-bar search icon and hidden from the bottom bar.

## Task breakdown (atomic commits, parallelization noted)

**Phase 0 — Restructuring (sequential, blocks everything)**
1. Add KMP+CMP plugins to root `build.gradle.kts`/`settings.gradle.kts`; update `libs.versions.toml` with all versions above.
2. `composeApp/build.gradle.kts`: androidTarget + iOS targets (iosX64/iosArm64/iosSimulatorArm64) + `com.android.application` + KSP per target (`kspAndroid`, `kspIosArm64`, `kspIosSimulatorArm64`, `kspIosX64` — Room's `@ConstructedBy` actual won't generate on a forgotten iOS target, the most common KMP-Room porting mistake) + framework block.
3. Migrate `MainActivity`/theme files from `app/` into `composeApp`; delete `:app` + its settings.gradle.kts include; add `composeApp/.gitignore`.
4. Hand-write minimal `iosApp/` Xcode project skeleton.
5. Sanity check: `./gradlew :composeApp:assembleDebug` and `:composeApp:linkDebugFrameworkIosSimulatorArm64` succeed on a near-empty "Hello" screen before feature code.

**Phase 1 — Independent leaf infra (parallelize: 3 subagents, disjoint files)**
- Room schema: `ArticleEntity`, `ArticleDao`, `AppDatabase` (commit: "Add Room schema for Article").
- Ktor: `NewsApiService`, DTOs, `HttpClientFactory` (commit: "Add Ktor NewsApiService + DTOs").
- API-key Gradle codegen task (commit: "Add Gradle NEWS_API_KEY codegen task").
- Koin *skeleton only* (expect/actual `platformModule`, `initKoin()`, empty module list, `NewsApplication`/`MainViewController` boilerplate) can scaffold in parallel too — but filling `networkModule`/`daoModule` bodies must wait for the above two.

**Phase 2 — Repository + Koin wiring (sequential, hard sync point)**
6. `NewsRepository` interface + impl (merge-before-upsert logic).
7. Wire Koin: network/dao/repository modules + platformModule bodies (Android/iOS) + initKoin entry points.

**Phase 3 — Screens (parallelize: 4 subagents, each owns one screen package + its own Koin module file)**
8. Feed (`FeedUiState`, `FeedViewModel`, `FeedScreen`, `feedModule`).
9. Search (same shape + query-driven Pager).
10. Bookmarks (same shape).
11. ArticleDetail (same shape + "Read full article" outbound link for the truncated-content caveat).

**Phase 4 — Navigation & app shell (sequential, depends on all 4 screens)**
12. Nav graph + bottom bar + `App()` root, wiring the final `appModules()` list.

**Phase 5 — iOS plumbing (parallelizable with Phase 3/4 once Phase 2 lands)**
13. `PlatformModule.ios.kt` + `MainViewController.kt`.
14. `iosApp/` Swift shell finalization + manual Xcode run verification.

**Phase 6 — Cross-cutting polish (parallelize, after Phase 4)**
15. Coil3 wiring (`SingletonImageLoader.setSafe`, `coil-network-ktor3`, per-platform `ImageLoader.Builder`).
16. Pull-to-refresh (Material3 `PullToRefreshBox`) on Feed/Search.
17. Bookmark toggle end-to-end (list item + detail screen → `repository.setBookmarked`).
18. Shared empty/error/offline-banner components if not already extracted in Phase 3.

**Phase 7 — Cleanup**
19. README (NEWS_API_KEY setup, run instructions for Android + iOS).
20. Final audit: `:app` fully gone, `.gitignore` correct, no generated secrets committed.

## Verification

- After Phase 0: `./gradlew :composeApp:assembleDebug` builds an installable APK with the migrated Hello-world theme; `:composeApp:linkDebugFrameworkIosSimulatorArm64` succeeds (confirms KMP/CMP/Room-KSP toolchain is sound before feature work starts).
- After Phase 2: a small scratch test or temporary debug button verifying `repository.refreshFeed()` populates Room (inspect via `adb shell` sqlite3 on the app's DB, or a temporary log of `dao.pagingSourceFeed()` row count) confirms the merge-before-upsert logic doesn't drop bookmarks.
- After Phase 3/4: run on an Android emulator — verify pull-to-refresh populates Feed, tapping an article opens Detail, bookmarking persists after killing the app and reopening in airplane mode (offline read), Search returns results and Bookmarks tab shows only bookmarked articles offline.
- After Phase 5: run on iOS Simulator via Xcode — same feed/search/bookmark/offline flows, confirming Room+Ktor+Koin all function identically cross-platform.
- Confirm `NEWS_API_KEY` is never present in any git-tracked file (`git grep NEWS_API_KEY` should only show the Gradle task and generated-file *reference*, never a literal key value).
