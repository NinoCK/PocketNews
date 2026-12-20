# PocketNews feed contract, version 4

PocketNews shares its topics and headlines with other apps so a launcher (PocketLauncher's News
tab) can draw them itself: version 1 since PocketNews 1.3.0, version 2 since 1.4.0, version 3 since 1.5.0,
version 4 since 1.6.0. This is the
contract as implemented; it follows PocketLauncher's design spec §6.9. The names and values in
`app/src/main/java/com/pocketnews/app/provider/FeedContract.kt` are the source of truth, and
`FeedContractTest` pins them.

Version 2 lets a client mirror PocketNews's Headlines screen exactly: the same tabs, in the same
order, with the labels PocketNews shows (in its own language), and in each tab the stories that tab
shows. A client asks for it with `contract=2` on the topics and headlines URIs; without that, they
answer exactly as in version 1 ([Version 1 and version 2](#version-1-and-version-2)).

Version 3 lets a client choose the topics too: it lists every topic with whether it is on, and
switches one on or off. It is PocketNews's own setting, so a choice made in either app shows in both.
The rows of version 2's URIs are the same in version 3.

Version 4 adds the topics' order, and syncing. While synced (the default) other apps show PocketNews's
own topics, and changes made there are PocketNews's. Otherwise they have a choice and order of their own,
which PocketNews keeps: the topics, topic choices and headlines URIs and `set_topic` then follow that one,
and the sources of both are downloaded. The app's topic picker has the same switch.

Only public data is shared: topics and headlines. Saved articles and notes are never exposed.

## At a glance

| What | Value |
| --- | --- |
| Contract version | `4` (from the `info` call); a client asks for version 2's rows with `contract=2` |
| Permission | `com.pocketnews.permission.READ_FEED` (release), `com.pocketnews.debug.permission.READ_FEED` (debug); `protectionLevel="normal"`, declared by PocketNews |
| Authority | the PocketNews package name + `.feed`: `com.pocketnews.app.feed` (release), `com.pocketnews.app.debug.feed` (debug) |
| Topics (the tabs) | `content://<authority>/topics?contract=2` |
| Topic choices | `content://<authority>/topic_choices` (version 3) |
| Headlines | `content://<authority>/headlines?contract=2&topic=<id>&limit=<n>` |
| Thumbnails | `content://<authority>/thumbnails/<id>` (via `openFile`) |
| Calls | `info`, `refresh`, `save`, `set_topic` (version 3), `set_topic_order` and `set_topics_synced` (version 4) |
| Change notices | `notifyChange` on `content://<authority>/headlines` |
| Open an article | action `com.pocketnews.app.action.OPEN_ARTICLE`, extras `article_id`, `link` |

## What PocketNews shows

Version 2 mirrors these rules of PocketNews's Headlines screen (`FeedScreen`, `FeedViewModel`,
`CategoryTabs`); `FeedSelection` implements them for the provider, and `FeedSelectionTest` pins
them.

- **The tabs:** *All* first, then each topic the user has switched on (Settings › Topics, or the
  sliders tab at the end of the row), in the order the user put them in, at first: Top stories, World,
  Politics, Business, Technology, Smartphones, Computers, DIY & electronics, Smart home,
  Gaming, Science & environment, Health, Sports, Culture. Hidden
  topics have no tab. The sliders tab only opens the topic picker, so it isn't
  a tab here. The screen opens on *All*; a chosen tab whose topic is switched off falls back to it.
- **The labels:** PocketNews's own strings in its UI language: the per-app language chosen in
  Settings › App language (Android 13+), else the system's languages; English, Greek or French,
  English when the system has none of them.
- **What each tab holds:** cached stories of the sources that are switched on, in the languages
  the user follows (Settings › News languages), in topics that are switched on; a topic tab only
  that topic's stories (each source belongs to one topic). Since PocketNews 1.8.1 Smartphones
  (`ANDROID`), Computers (`HARDWARE`), `DIY`, `SMART_HOME` and `GAMING` also hold English sources,
  whatever languages the user follows.
  - **The language filter:** the row of language buttons above the stories (All · Ελληνικά ·
    English · Français…). PocketNews remembers the choice and opens with it, so it narrows every
    tab to that language. A remembered language no longer followed means all of them, and so does
    any remembered language while only one is followed (the screen shows no buttons then).
  - **Regions and search:** the region chips and the search field start empty every time the
    screen opens (they aren't remembered), so they never narrow what a tab shows.
  - **Order:** the top story first, as the screen's large card: the newest story with an image.
    Then the others, newest first; undated ones last.

## Permission

Each build declares and enforces its own name:

| Build | Package | Permission |
| --- | --- | --- |
| release | `com.pocketnews.app` | `com.pocketnews.permission.READ_FEED` |
| debug | `com.pocketnews.app.debug` | `com.pocketnews.debug.permission.READ_FEED` |

Android refuses to install an app that declares a permission already declared by an app with a
different signing key (`INSTALL_FAILED_DUPLICATE_PERMISSION`). Separate names let a debug and a
release PocketNews install side by side. A client that works with both requests both:

```xml
<uses-permission android:name="com.pocketnews.permission.READ_FEED" />
<uses-permission android:name="com.pocketnews.debug.permission.READ_FEED" />
```

It is a normal permission, so it is granted at install time with no prompt. It guards every part
of the contract: `query` and `openFile` through the provider's `android:permission`, and `call`
by an explicit check of the same name (`SecurityException` without it). `getType` is open, as on
every provider.

Why not signature-level: each Pocket app is signed with its own key, and forks will be signed by
others.

## Provider

An exported `ContentProvider` (`com.pocketnews.app.provider.FeedProvider`). Queries
read only PocketNews's local cache and settings, on a background thread inside PocketNews; they
never wait for the network. `selection`, `selectionArgs` and `sortOrder` are ignored. A
`projection` may pick and order columns from the lists below; an unknown column is an
`IllegalArgumentException`; no projection means all columns in the order listed. An unknown path
returns a `null` cursor. `insert`, `update` and `delete` throw `UnsupportedOperationException`.

### `content://<authority>/topics?contract=2`

Exactly the tabs PocketNews's Headlines screen shows, in its order ([What PocketNews
shows](#what-pocketnews-shows)): first *All*, then the topics switched on. Each row's `id` is the
`topic` value that returns that tab's headlines.

| Column | Type | Meaning |
| --- | --- | --- |
| `id` | TEXT | `ALL` for the All tab; otherwise the stable topic id, the name of PocketNews's `Category`: `TOP`, `WORLD`, `POLITICS`, `BUSINESS`, `TECH`, `ANDROID` (Smartphones), `HARDWARE` (Computers), `DIY`, `SMART_HOME`, `GAMING`, `SCIENCE`, `HEALTH`, `SPORTS`, `CULTURE` |
| `label` | TEXT | The tab's name as PocketNews shows it, in its UI language (`ui_locale` from `info`): `All` / `Όλα` / `Tout`, `Top stories` / … |
| `position` | INTEGER | 0, 1, 2, … in tab order, without gaps; the All tab is 0 |

There is always at least the All row (all topics switched off leaves only it). Without
`contract=2` the rows are version 1's: the topics alone, from position 0, with no All row (the
client draws its own *All*, and leaving out `topic` on the headlines URI means All).

The cursor's notification URI is the topics URI. MIME type
`vnd.android.cursor.dir/vnd.<authority>.topic`.

### `content://<authority>/topic_choices`

Version 3. Every topic PocketNews has, in its order, as its topic picker lists them: the columns of
the topics URI (without the All row, so `position` 0 is the first topic), plus `enabled`, INTEGER, `1`
when the topic is switched on and `0` when it is hidden. Its notification URI is the topics URI. An
older PocketNews returns a `null` cursor.

### `content://<authority>/headlines?contract=2&topic=<id>&limit=<n>`

The stories of one tab, as PocketNews's Headlines screen shows them ([What PocketNews
shows](#what-pocketnews-shows)): only switched-on sources, in the languages the user follows (and
English in the five enthusiast topics), in
topics that are switched on, narrowed to the screen's remembered language filter, with the tab's
top story first.

Parameters:

- `contract`: `2` for these rows. Left out (or anything but a whole number from 2 up), the rows are
  version 1's: no language filter, plain newest-first order, no `featured` column. A number above
  2 gets the newest version PocketNews knows.
- `topic`: a row `id` from the topics URI (case-insensitive). `ALL`, left out or empty means All. A
  topic that is switched off, or an id PocketNews doesn't know, returns no rows.
- `limit`: the most rows to return, 1 to 500. Any whole number above 500 counts as 500. Anything
  else (left out, empty, zero, negative, not a whole number) means 100. The top story counts.

| Column | Type | Meaning |
| --- | --- | --- |
| `id` | TEXT | Article id: 24 lowercase hex characters, stable for the same link |
| `title` | TEXT | Headline |
| `source_name` | TEXT | The outlet's name |
| `language` | TEXT | ISO 639-1 code of the source's language, e.g. `el`, `en`, `fr` |
| `published_at` | INTEGER or NULL | Publication time in epoch milliseconds; NULL when the feed gave no usable date |
| `link` | TEXT | The article's web address (http or https) |
| `has_image` | INTEGER | `1` when PocketNews knows an image for the story, so a thumbnail can be asked for; `0` otherwise |
| `featured` | INTEGER | Version 2 only: `1` for the tab's top story (the screen's large card), `0` otherwise. At most one row, always the first |

Order: the top story first (version 2: the newest story with `has_image` 1, wherever it would
fall, even past `limit`); then newest `published_at` first; undated stories come last (then by
when they were fetched). A tab without any image has no top story.
`has_image` covers images given by the feed and page images PocketNews has already found while
showing the story; the provider does not go looking for missing images itself.

The cursor's notification URI is the headlines URI (without parameters). MIME type
`vnd.android.cursor.dir/vnd.<authority>.headline`.

### `content://<authority>/thumbnails/<id>`

Open with `ContentResolver.openInputStream`, `openFileDescriptor(uri, "r")` or
`ImageDecoder.createSource(resolver, uri)`. Only mode `"r"` is accepted. MIME type `image/webp`.

- A WebP image, centre-cropped to at most 2:1, with the shorter side at most 256 px and the longer
  side at most 512 px. Smaller originals are not enlarged.
- Made on first request: PocketNews downloads the story's image through its own image loader (its
  HTTP client and image disk cache), scales it, and keeps the result in its cache directory for
  about four days. This is how the client shows images without the network permission.
- A thumbnail made earlier comes back as a file. Otherwise `openFile` returns at once with a pipe
  that PocketNews fills when the image is ready, so reading it can take a while (each image gets
  up to 30 s, and at most four are made at once); read thumbnails off the main thread. If the image can't be made, the pipe is closed with
  an error, and the read fails with an `IOException`.
- An image that couldn't be fetched or decoded isn't tried again for 15 minutes. Meanwhile
  `openFile` throws `FileNotFoundException` straight away.
- `openFile` also throws `FileNotFoundException` straight away when the id is not a cached
  headline or the headline has no image. Ids that are not 1–64 lowercase hex characters never
  match.

## Calls

`ContentResolver.call(Uri.parse("content://<authority>"), method, arg, extras)`. All of them need the
permission. An unknown method returns `null`.

### `info`

Returns a `Bundle`:

| Key | Type | Meaning |
| --- | --- | --- |
| `contract_version` | Int | `4`: the newest version PocketNews speaks (version 1 clients only check it is at least 1) |
| `last_refreshed_at` | Long | When the last refresh finished, epoch milliseconds; `0` when never (or after the cache was cleared) |
| `refreshing` | Boolean | A refresh is running in PocketNews |
| `ui_locale` | String | Version 2: the language of PocketNews's UI, and so of the topics' labels: `en`, `el` or `fr` (the per-app language when one is set, else the first system language PocketNews is translated into, else `en`) |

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

### `set_topic`

Version 3. Switches a topic on or off, exactly as PocketNews's topic picker does. The topic id goes in
`arg`, the new state in the Boolean extra `enabled`. Returns a `Bundle` with `changed` (Boolean): `true`
when the topic is now as asked (also when it already was), `false` for an unknown topic or without
`enabled`. A topic switched on is fetched right away, and the change notices follow.

### `set_topic_order`

Version 4. Puts the topics in the order of the ids in `arg`, comma-separated (`TECH,TOP,WORLD`); topics
left out follow in their old order. Returns `changed`: `false` without any known topic.

### `set_topics_synced`

Version 4. The Boolean extra `enabled`: `true` to show PocketNews's own topics, `false` for a separate
choice and order (last time's, or at first a copy of PocketNews's). Returns `changed`. `info` says which
it is under `topics_synced` (Boolean).

## Change notices

PocketNews calls `ContentResolver.notifyChange` on `content://<authority>/headlines` (no
parameters) when:

- a refresh starts, and when it ends;
- a topic is switched on or off (the topics URI is notified too);
- the user switches sources on or off, or follows or unfollows a language;
- the user picks another language in the Headlines screen's language filter (version 2's tabs
  follow it);
- the cache changes outside a refresh: one source fetched after it was switched on, an image found
  for a story, a feed added or removed, the cache cleared;
- PocketNews's language changes, the per-app language in Settings › App language or the
  system's (the labels; the topics URI is notified too).

Bursts are merged: at most one notice every half second. If watching for changes fails inside
PocketNews, it starts again after a pause (1 s, doubling up to a minute) and sends one notice for
anything missed. Register a `ContentObserver` on the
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
- Only PocketNews's headline cache is consulted, never its saved list, so what opens tells the
  caller nothing about saved stories.
- When `article_id` is no longer in the cache (a refresh can drop old stories), `link` opens in
  Custom Tabs instead. That happens only when it is an `http`/`https` link whose own article id is
  `article_id`, which the link from the same headline row always is. Otherwise the activity just
  closes.
- PocketNews's own *Open articles in browser* setting does not apply here: the launcher's tap
  always opens the reader.

## Versioning

The client reads `contract_version` from `info`. No provider (PocketNews missing, or older than
1.3.0), or a version below what the client needs, means PocketNews is missing or too old. A
later version only adds things; anything that removes or changes a name gets a new number.

A client speaks the lower of `contract_version` and the newest version it knows: with PocketNews
1.3.0 (`contract_version` 1) a version 2 client falls back to version 1, and a version 1 client
keeps working with PocketNews 1.4.0, which answers it as before.

## Version 1 and version 2

Version 2 (PocketNews 1.4.0) changes nothing a version 1 client asks for: the topics and headlines
URIs answer version 2 only to `contract=2`. Thumbnails, `refresh`, `save`, the change notices, the
permission and the open-article intent are the same in both.

| | Version 1 (no `contract`) | Version 2 (`contract=2`) |
| --- | --- | --- |
| Topics | the switched-on topics, positions from 0; no All row | the Headlines screen's tabs: the `ALL` row at 0, then the topics |
| Labels | PocketNews's language | the same (both now read the per-app language from `LocaleManager` at each query, so a language just chosen shows at once) |
| Headlines | the All tab's filter: sources, followed languages, topics | the same, narrowed to the screen's remembered language filter |
| Order | newest first | the top story first, then newest first |
| Headline columns | `id` … `has_image` | the same plus `featured` |
| `info` | `contract_version` (was `1`), `last_refreshed_at`, `refreshing` | `contract_version` `2`, the same, plus `ui_locale` |
| Change notices | the same for both: PocketNews 1.4.0 also sends one when the language filter changes and when the app language is chosen in Settings | the same |

## Notes for clients

- **Presence:** PocketLauncher names both packages in `<queries>` and checks with
  `PackageManager.resolveContentProvider(authority, 0)`.
- **Install order:** Android grants a normal permission when the requesting app is installed or
  updated. If the client was installed before any PocketNews 1.3.0+, check `checkSelfPermission`
  with the name for the PocketNews build it talks to: it may need an update or reinstall to
  receive it.
- **Keeping a refresh alive:** PocketNews has no foreground service. A refresh started with
  `refresh` runs in its process; holding a `ContentProviderClient` for the authority while the
  News tab is visible keeps that process at the client's priority (and out of the cached-app
  freezer) until the refresh ends.
- **adb:** the shell user cannot hold either permission, so `adb shell content query` and
  `adb shell content call` against the provider are refused with a permission denial; that is the
  guard working. Check data from an app that holds the permission.
