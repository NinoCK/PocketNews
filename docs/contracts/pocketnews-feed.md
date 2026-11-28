# PocketNews feed contract, version 1

PocketNews 1.3.0 shares its topics and headlines with other apps so a launcher (PocketLauncher's
News tab) can draw them itself. This is the contract as implemented; it follows PocketLauncher's
design spec §6.9. The names and values in `app/src/main/java/com/pocketnews/app/provider/FeedContract.kt`
are the source of truth, and `FeedContractTest` pins them.

Only public data is shared: topics and headlines. Saved articles and notes are never exposed.

## At a glance

| What | Value |
| --- | --- |
| Contract version | `1` (from the `info` call) |
| Permission | `com.pocketnews.permission.READ_FEED`, `protectionLevel="normal"`, declared by PocketNews |
| Authority | the PocketNews package name + `.feed`: `com.pocketnews.app.feed` (release), `com.pocketnews.app.debug.feed` (debug) |
| Topics | `content://<authority>/topics` |
| Headlines | `content://<authority>/headlines?topic=<id>&limit=<n>` |
| Thumbnails | `content://<authority>/thumbnails/<id>` (via `openFile`) |
| Calls | `info`, `refresh`, `save` |
| Change notices | `notifyChange` on `content://<authority>/headlines` |
| Open an article | action `com.pocketnews.app.action.OPEN_ARTICLE`, extras `article_id`, `link` |

## Permission

The client declares `<uses-permission android:name="com.pocketnews.permission.READ_FEED" />`.
It is a normal permission, so it is granted at install time with no prompt. It guards every part
of the contract: `query` and `openFile` through the provider's `android:permission`, and `call`
by an explicit check (`SecurityException` without it). `getType` is open, as on every provider.

Why not signature-level: each Pocket app is signed with its own key, and forks will be signed by
others.

## Provider

An exported, read-only `ContentProvider` (`com.pocketnews.app.provider.FeedProvider`). Queries
read only PocketNews's local cache and settings, on a background thread inside PocketNews; they
never wait for the network. `selection`, `selectionArgs` and `sortOrder` are ignored. A
`projection` may pick and order columns from the lists below; an unknown column is an
`IllegalArgumentException`; no projection means all columns in the order listed. An unknown path
returns a `null` cursor. `insert`, `update` and `delete` throw `UnsupportedOperationException`.

### `content://<authority>/topics`

The topics switched on in PocketNews, in the order of its tabs. *All* is not a row: it is the
client's own chip, and leaving out `topic` on the headlines URI means All.

| Column | Type | Meaning |
| --- | --- | --- |
| `id` | TEXT | Stable topic id, the name of PocketNews's `Category`: `TOP`, `WORLD`, `POLITICS`, `BUSINESS`, `TECH`, `SCIENCE`, `HEALTH`, `SPORTS`, `CULTURE` |
| `label` | TEXT | The topic's name in PocketNews's current language (English, Greek or French; per-app language on Android 13+) |
| `position` | INTEGER | 0, 1, 2, … in tab order, without gaps |

The cursor's notification URI is the topics URI. MIME type
`vnd.android.cursor.dir/vnd.<authority>.topic`.

### `content://<authority>/headlines?topic=<id>&limit=<n>`

Cached headlines, newest first, filtered exactly like PocketNews's *All* tab: only switched-on
sources, in the languages the user follows, in topics that are switched on.

Parameters:

- `topic`: a topic `id` (case-insensitive). Left out, empty or `all` means All. A topic that is
  switched off, or an id PocketNews doesn't know, returns no rows.
- `limit`: the most rows to return, 1 to 500. Left out, not a positive number, or too large for an
  int means 100; larger values are capped at 500.

| Column | Type | Meaning |
| --- | --- | --- |
| `id` | TEXT | Article id: 24 lowercase hex characters, stable for the same link |
| `title` | TEXT | Headline |
| `source_name` | TEXT | The outlet's name |
| `language` | TEXT | ISO 639-1 code of the source's language, e.g. `el`, `en`, `fr` |
| `published_at` | INTEGER or NULL | Publication time in epoch milliseconds; NULL when the feed gave no usable date |
| `link` | TEXT | The article's web address (http or https) |
| `has_image` | INTEGER | `1` when PocketNews knows an image for the story, so a thumbnail can be asked for; `0` otherwise |

Order: newest `published_at` first; undated stories come last (then by when they were fetched).
`has_image` covers images given by the feed and page images PocketNews has already found while
showing the story; the provider does not go looking for missing images itself.

The cursor's notification URI is the headlines URI (without parameters). MIME type
`vnd.android.cursor.dir/vnd.<authority>.headline`.

### `content://<authority>/thumbnails/<id>`

Open with `ContentResolver.openInputStream`, `openFileDescriptor(uri, "r")` or
`ImageDecoder.createSource(resolver, uri)`. Only mode `"r"` is accepted. MIME type `image/webp`.

- A WebP image whose shorter side is 256 px (smaller originals are not enlarged).
- Made on first request: PocketNews downloads the story's image through its own image loader (its
  HTTP client and image disk cache), scales it, and keeps the result in its cache directory for
  about four days. This is how the client shows images without the network permission.
- The call blocks while that happens (up to 30 s), so open thumbnails off the main thread.
- `FileNotFoundException` when the id is not a cached headline, the headline has no image, or the
  image can't be fetched or decoded. Ids that are not 1–64 lowercase hex characters never match.

## Calls

`ContentResolver.call(Uri.parse("content://<authority>"), method, arg, extras)`. All three need the
permission. An unknown method returns `null`.

### `info`

Returns a `Bundle`:

| Key | Type | Meaning |
| --- | --- | --- |
| `contract_version` | Int | `1` for this contract |
| `last_refreshed_at` | Long | When the last refresh finished, epoch milliseconds; `0` when never (or after the cache was cleared) |
| `refreshing` | Boolean | A refresh is running in PocketNews |

### `refresh`

Starts a refresh in PocketNews's process if the headlines are stale — the last refresh finished
more than 15 minutes ago — and returns at once, without waiting for the network. A refresh that is
already running is not started twice. Returns the same `Bundle` as `info`; `refreshing` is `true`
when a refresh was started or was already running. When the refresh ends, a change notice follows.

### `save`

Saves a headline for later, exactly as Save does in PocketNews (the story's text is then downloaded
for offline reading in the background). The article id goes in `arg` (or, if `arg` is null, in the
extra `id` or `article_id`). Returns a `Bundle` with `saved` (Boolean): `true` when the story is now
saved (also when it already was), `false` when the id is not a cached headline. Only headlines can
be saved this way, and nothing about saved stories is returned.

## Change notices

PocketNews calls `ContentResolver.notifyChange` on `content://<authority>/headlines` (no
parameters) when:

- a refresh starts, and when it ends;
- a topic is switched on or off (the topics URI is notified too);
- the user switches sources on or off, or follows or unfollows a language;
- the cache changes outside a refresh: one source fetched after it was switched on, an image found
  for a story, a feed added or removed, the cache cleared;
- PocketNews's language changes (topic labels; the topics URI is notified too).

Bursts are merged: at most one notice every half second. Register a `ContentObserver` on the
headlines URI; `notifyForDescendants` may be either value. The notices come from PocketNews's
process, so they only arrive while that process is running (it starts when the provider is used).

## Opening an article

```kotlin
context.startActivity(
    Intent("com.pocketnews.app.action.OPEN_ARTICLE")
        .setPackage("com.pocketnews.app") // or com.pocketnews.app.debug
        .putExtra("article_id", id)       // from the headlines cursor
        .putExtra("link", link)           // from the headlines cursor
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
)
```

- Handled by `com.pocketnews.app.ReaderActivity`, a small reader-only activity, not by PocketNews's
  main activity. It shows PocketNews's reader screen for that article.
- It runs in a task of its own (`launchMode="singleTask"`, empty `taskAffinity`) that is excluded
  from recents, whether or not the caller adds `FLAG_ACTIVITY_NEW_TASK`. Back (or the reader's back
  arrow) finishes it, which returns to the caller.
- If a reader was left in the background (for example the user pressed Home), the next article
  reuses it.
- When `article_id` is no longer cached (a refresh can drop old stories), `link` opens in Custom
  Tabs instead. Only `http`/`https` links are opened. With neither, the activity just closes.
- PocketNews's own *Open articles in browser* setting does not apply here: the launcher's tap
  always opens the reader.

## Versioning

The client reads `contract_version` from `info`. No provider (PocketNews missing, or older than
1.3.0), or a version below what the client needs, means PocketNews is missing or too old. A
later version only adds things; anything that removes or changes a name gets a new number.

## Notes for clients

- **Presence:** PocketLauncher names both packages in `<queries>` and checks with
  `PackageManager.resolveContentProvider(authority, 0)`.
- **Install order:** Android grants a normal permission when the requesting app is installed or
  updated. If the client was installed before any PocketNews 1.3.0+, check
  `checkSelfPermission(READ_FEED)`: it may need an update or reinstall to receive it.
- **Debug and release side by side:** both builds declare the same permission name. Android refuses
  to install a second app that declares a permission already declared by an app with a different
  signing key (`INSTALL_FAILED_DUPLICATE_PERMISSION`), so a debug and a release PocketNews 1.3.0+
  can only be installed together when signed with the same key.
- **Keeping a refresh alive:** PocketNews has no foreground service. A refresh started with
  `refresh` runs in its process; holding a `ContentProviderClient` for the authority while the
  News tab is visible keeps that process at the client's priority (and out of the cached-app
  freezer) until the refresh ends.
- **adb:** the shell user cannot hold `READ_FEED`, so `adb shell content query` and
  `adb shell content call` against the provider are refused with a permission denial; that is the
  guard working. Check data from an app that holds the permission.
