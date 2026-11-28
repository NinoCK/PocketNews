# Launcher feed (PocketLauncher spec §6.9) — build report

Branch `launcher-feed` (from `5676895`, PocketNews 1.2.0). Not merged, not pushed.
Status: **DONE_WITH_CONCERNS**. The contract is implemented, documented and green on the JVM and
in lint. The device checks are **PENDING-DEVICE** (the phone was unreachable), and two platform
behaviours (below) affect how the owner installs builds.

## Commits

| Commit | What |
| --- | --- |
| `82e69b7` | Contract constants (`FeedContract`), URI path matching, `topic`/`limit` parsing, pure row mapping (`FeedSelection`), JVM tests |
| `db2c9bb` | `FeedProvider` (topics, headlines, thumbnails, `info`/`refresh`/`save`), `FeedThumbnails`, `FeedChangeNotifier`, `READ_FEED` permission and its strings (en/el/fr), app container created on first use |
| `4b6c394` | Lint baseline holding only the 11 lint errors that were already on `main` |
| `3fb0146` | `ReaderActivity` for `OPEN_ARTICLE` |
| `06eee40` | `docs/contracts/pocketnews-feed.md`, README, version 1.3.0 (code 5) |
| `968b520` | Hardening: settings read failures reach the caller as `IllegalStateException`; change notices can't crash the app |
| (this file) | Report |

## Verification

`./gradlew testDebugUnitTest assembleDebug lintDebug` (Git Bash, the JBR, the `.gradle/uds`
workaround): **BUILD SUCCESSFUL**.

- Unit tests: 24 in all; 22 pass, 2 skipped (the existing `LiveFeedsTest`, which needs
  `-Plive=true`). New: `FeedContractTest` (8) and `FeedSelectionTest` (10). They cover the URI
  matching (including path traversal through decoded `%2F`), the `topic` and `limit` parameters,
  the *All*-tab filtering (sources, languages, topics, a single topic, a hidden or unknown topic,
  order and limit), the row mapping and column order, projections, custom feeds, the article built
  for Save, the link check, and every contract name pinned to the spec's string.
- `assembleDebug`: OK, no Kotlin warnings. The merged manifest has authority
  `com.pocketnews.app.debug.feed`.
- `lintDebug`: **0 errors, 10 warnings**, all 10 already present on `main` (OldTargetApi,
  4 PluralsCandidate, 2 UnusedAttribute, UnusedResources, UseKtx, LocalContextResourcesRead). The
  new code adds none.
  - `lintDebug` already failed on `main` with 11 errors (Compose's `LocalContextGetResourceValueCall`
    in existing screens). Fixing them would mean changing existing screens, so
    `app/lint-baseline.xml` holds exactly those 11 errors. New errors still fail the build, and
    the warnings were kept out of the baseline, so they still show.

### Device: PENDING-DEVICE

`adb connect 192.168.40.218:41873` got no answer (tried once, as instructed). Not verified on the
phone:

- installing the debug build, and that `ReaderActivity` really opens in its own task, out of
  recents, with Back returning to the caller (including after Home, the reused instance);
- thumbnails decoding through Coil on the device, and their size;
- change notices reaching an observer in another process;
- per-app language: the `label` column following PocketNews's own language.

**The brief's adb checks can't work as written.** The shell user can't hold a third-party
permission, so `adb shell content query --uri content://com.pocketnews.app.debug.feed/headlines`
and `content call --method info` get a *Permission Denial*. That shows the guard works. Reading
data needs an app that holds `READ_FEED`: PocketLauncher's News tab, or a small test client.
`run-as` doesn't help, since the `content` tool needs a permission only the shell has.

## Decisions (not fixed by the spec)

- **Types:**
  - `contract_version` is an Int, `last_refreshed_at` a Long in epoch ms (0 = never), and
    `refreshing` a Boolean.
  - `published_at` is INTEGER epoch ms, or NULL when the feed has no date. `has_image` is
    INTEGER 0/1, and every other column is TEXT.
  - These match what `getInt`/`getLong`/`getBoolean` callers will most likely assume. They are
    written down in the contract doc.
- **Ids:**
  - Topic `id` is the `Category` enum name (`TOP`, `WORLD`, …), which is already what PocketNews
    stores for hidden topics. `position` counts 0…n-1 in tab order.
  - Article `id` is the existing 24-hex id.
- **`topic`:** matched case-insensitively. Empty or `all` also mean All. A hidden or unknown topic
  returns no rows rather than an error.
- **`limit`:** defaults to 100 and is capped at 500. A non-positive or non-numeric value gets the
  default.
- **Filtering:** the provider reads the cache, the custom feeds and the settings itself, and
  filters with `FeedSelection.headlines`.
  - The filter mirrors `NewsRepository.feed` (the *All* tab) instead of collecting that flow. When
    the launcher's query starts the PocketNews process, `NewsRepository.sources` may not have
    loaded the custom feeds yet, and their headlines would go missing.
  - The two small mappings `NewsRepository` keeps private (custom feed → source, cache row →
    article) are mirrored in `FeedSelection`, with comments. `NewsRepository` is untouched.
- **Languages:** "the user's languages" are the followed languages (*My languages*). The
  Headlines screen's language chip is a view filter, so it is not applied.
- **`has_image`:** true when PocketNews knows an image URL (from the feed, or found earlier by the
  app). The provider doesn't go looking for missing images itself; that would mean many page
  downloads per query.
- **Thumbnails:**
  - Made through the app's own Coil `ImageLoader`, so the same OkHttp client and 250 MB image disk
    cache are used and an image the app already shows needs no download.
  - Scaled so the shorter side is 256 px (never enlarged), saved as WebP at quality 80 in
    `cacheDir/feed_thumbnails`, and pruned after 4 days (checked at most every 6 h).
  - At most 4 downloads run at a time, with one per id. `openFile` waits for the thumbnail, up to
    30 s; a failure gives `FileNotFoundException`.
- **Permission on `call()`:** the manifest `android:permission` doesn't cover `call()`, so the
  provider checks `READ_FEED` itself and throws `SecurityException`.
- **`refresh`:**
  - Same rule as `refreshIfStale` (more than 15 minutes old). The staleness read is local, and
    `refreshAll()` is started on the main thread, like the app's own refreshes, so its
    "already running" check isn't raced from a binder thread.
  - Returns the `info` bundle, so `refreshing` is true at once when a refresh was started.
- **`save`:**
  - The id comes in `arg` (or the extras `id` / `article_id`). It returns `saved` (Boolean).
  - Only cached headlines can be saved, so `save` can't be used to test whether an arbitrary link
    is in the user's saved list.
  - It builds the same `Article` the feed shows and calls `NewsRepository.save`, as the app's Save
    does.
- **Change notices** go beyond the spec's minimum (after every refresh or topic change):
  - refresh start and end;
  - topic, source and language changes;
  - cache writes outside a refresh;
  - a change of PocketNews's language.
  Notices are merged to at most one per 500 ms. Topic and language changes also notify the topics
  URI. Writes during a refresh are not announced one by one.
- **App container:** `PocketNewsApplication.container` changed from `lateinit` (set in
  `onCreate`) to `by lazy`. Providers are published before `Application.onCreate` runs, so a
  launcher query could otherwise hit an uninitialised container. The behaviour is otherwise the
  same.
- **`ReaderActivity`:**
  - `singleTask` with an empty `taskAffinity` and `excludeFromRecents`, so it gets its own task
    whether or not the caller adds `FLAG_ACTIVITY_NEW_TASK`. An intent filter (action + DEFAULT)
    makes `setPackage` intents work.
  - A background instance is reused through `onNewIntent`. Back uses the platform default, which
    finishes a non-launcher root activity, so the predictive back-to-home animation is kept.
  - Only http/https `link`s are opened. Extras are read defensively.
  - PocketNews's *Open articles in browser* setting is not applied, because §6.9 says the tap
    opens the reader.
- **Strings:** the permission has a label and description in English, Greek and French.

## Self-review against §6.9, line by line

| §6.9 says | Implemented |
| --- | --- |
| Version **1** of the contract | `FeedContract.VERSION = 1`, returned as `contract_version` |
| Authority = package name + `.feed` | `${applicationId}.feed` in the manifest (`applicationId` is the package name, `.debug` included); `FeedContract.authority(packageName)` in code; test pins both |
| Declares `com.pocketnews.permission.READ_FEED`, `protectionLevel="normal"` | `<permission>` in the manifest, exact name and level |
| Only topics and headlines; saved articles and notes never exposed | No URI, column or call returns saved or note data. Thumbnails and `save` look ids up in the headline cache only |
| Exported `ContentProvider` | `FeedProvider`, `exported="true"`, `android:permission=READ_FEED`; read-only |
| `/topics` → `id`, `label` (PocketNews's language), `position`, enabled topics | Yes; labels from the app's resources (app locale); hidden topics left out |
| `/headlines?topic=<id>&limit=<n>` → `id`, `title`, `source_name`, `language`, `published_at`, `link`, `has_image` | Yes, exactly these names, in this order |
| Newest first | Cache order `COALESCE(publishedAt,0) DESC, fetchedAt DESC`, kept |
| Filtered by sources, languages and topics, as in *All* | `FeedSelection.headlines` mirrors `NewsRepository.feed`; tested |
| Leaving out `topic` means All | Yes (empty or `all` too) |
| `/thumbnails/<id>` via `openFile`, small JPEG or WebP (~256 px), fetched and cached on request | WebP, shorter side 256 px, fetched on first request and cached |
| `info` → `contract_version`, `last_refreshed_at`, `refreshing` | Yes (Int, Long, Boolean) |
| `refresh` starts a refresh if stale, in PocketNews's process, returns at once | Yes; 15-minute rule; returns without waiting for the network |
| `save(id)` saves as Save does | Yes, via `NewsRepository.save` with the feed's `Article` |
| `notifyChange` on the headlines URI after every refresh or topic change | Yes (plus the extra cases above) |
| Explicit intent, action `com.pocketnews.app.action.OPEN_ARTICLE`, extras `article_id` and `link` | Yes, exact strings; test pins them |
| New, small reader-only activity showing the existing reader screen for that id | `ReaderActivity` hosts the existing `ReaderScreen` |
| Its own task, excluded from recents | `singleTask` + `taskAffinity=""` + `excludeFromRecents="true"` (on-device check pending) |
| Back finishes it and returns to the launcher | Back finishes the activity, and with it the task (on-device check pending) |
| Not `MainActivity` (singleTask) | `MainActivity` untouched |
| Id gone from the cache → `link` in Custom Tabs | Yes, via the existing `openInBrowser` |
| Launcher reads `contract_version`; no provider / lower version = missing / too old | `info` always answers with version 1 |
| `docs/contracts/pocketnews-feed.md` (named in §6.1) | Written in this repo |

The brief's other points:

- Versions: 1.2.0 (4) → 1.3.0 (5), and the README is updated.
- Threading: every database and settings read runs on `Dispatchers.IO`, and `query` never waits
  for the network.
- No keystore was created, and only debug was built.

## Concerns and gaps

1. **Debug and release can't be installed side by side once both are 1.3.0+.**
   - Android refuses to install an app that declares a permission already declared by an app with
     a different signing key (`INSTALL_FAILED_DUPLICATE_PERMISSION`), for any protection level.
   - Debug and release declare the same fixed name, `com.pocketnews.permission.READ_FEED`, as the
     spec requires, and are signed with different keys.
   - So with debug 1.3.0 installed, updating the release app to 1.3.0 fails until debug is
     uninstalled, and the other way round.
   - A per-build permission name would avoid this, but the launcher couldn't reach the debug
     build. This is a spec-level choice, left as specified and documented in the README and the
     contract doc.
2. **Install order.** Android grants a normal permission when the requesting app is installed or
   updated. If PocketLauncher is installed before any PocketNews that declares `READ_FEED` (or the
   declaring build is uninstalled and another installed), the launcher may lack it until it is
   reinstalled or updated. The launcher should check `checkSelfPermission` and show
   *Update/Install PocketNews*. This is noted for clients in the contract doc.
3. **Background refreshes can be paused.** PocketNews has no foreground service. Android 14+
   freezes cached processes, so a `refresh` that keeps running after the launcher's last provider
   use could be paused. Android keeps a recently used provider's process out of the cache for
   about 20 s, which covers a typical refresh. Holding a `ContentProviderClient` while the News
   tab is visible keeps it alive; this is suggested in the contract doc.
4. **Device checks** are PENDING-DEVICE (above). The adb commands in the brief will get a
   permission denial by design.
5. **More process starts.** A launcher query now starts PocketNews's process when it isn't
   running, and `Application.onCreate` does what it always did there: catalogue migration and
   retrying pending saved-article downloads. That is unchanged code, but it now runs more often.
