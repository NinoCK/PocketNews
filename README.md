# PocketNews

News from around the world, in your pocket — an Android news reader built with Kotlin and Jetpack
Compose in **Material 3 Expressive**. Hundreds of verified sources in 19 languages, organised by
topic, readable offline. Follow whichever languages and topics you like.

Current version: **1.7.1** (Android 8.0+, ~2.3 MB). Signed APKs are built locally into
`release/` and are not committed to git; build your own with `assembleRelease` (see below).
Updates install over earlier versions without losing saved stories.

## Features

- **543 built-in sources in 19 languages**: 210 English, 86 Greek, 104 French, plus Spanish,
  German, Italian, Portuguese, Dutch, Polish, Russian, Ukrainian, Turkish, Arabic, Persian, Hebrew,
  Hindi, Chinese, Japanese and Korean. Every feed was checked live through the app's own parser.
- **Topics as tabs:** All · Top stories · World · Politics · Business · Technology ·
  Smartphones · Computers · DIY & electronics · Smart home · Gaming ·
  Science & environment · Health · Sports · Culture. Choose which topics you see (the sliders icon at the
  end of the bar, or Settings → Topics); hidden topics are left out of the headlines and their
  sources aren't downloaded.
- **Sources at a glance:** switched-on sources are pinned in a "Switched on" block at the top of
  the Sources tab; everything else is grouped by topic.
- **My languages:** each source has its own language; you choose which languages you follow.
  A fresh install starts with your phone's languages plus English. Following a language switches
  on a few recommended outlets in it; unfollowing hides them but keeps your on/off choices.
  Smartphones, Computers, DIY & electronics, Smart home and Gaming also show English sources,
  whatever languages you follow: few outlets cover them in other languages.
- **Filters** by language and region (World, Europe, Greece & Cyprus, Americas, Middle East,
  Africa, Asia-Pacific), plus full-text search that ignores accents (Greek tonos, French accents, …).
- **Save for later, offline:** saving a story also downloads its full text, so the Saved list
  can be read without a connection. Swipe to delete (with undo), search, filter by language,
  add personal **notes** to any saved story, and share the whole list.
- **Save from anywhere:** in any browser or app, *Share → PocketNews* saves that page.
- **Reader view:** clean serif reading layout extracted from the article page, adjustable text
  size, floating Expressive toolbar, one-tap **translate** into your app language or any language you
  follow (via Google Translate), open in browser (Custom Tabs), copy link, share.
- **Add any feed:** paste an RSS/Atom URL *or just a site address* — the feed is discovered
  automatically and its language detected.
- Images recovered from the article page when a feed has none, pull-to-refresh with the Expressive
  loading indicator, wavy progress while fetching, day-grouped headlines with sticky headers.
- **Headlines for your launcher:** PocketLauncher (or any app holding
  `com.pocketnews.permission.READ_FEED`, or `com.pocketnews.debug.permission.READ_FEED` for the
  debug build) can show your topics and headlines with their images, ask
  PocketNews to refresh, save stories, and open them in PocketNews's reader. Since 1.4.0
  (contract version 2) it can mirror the Headlines screen exactly: the same tabs in the same
  order with PocketNews's own labels, each holding what that tab shows here, in the languages and
  with the language filter you chose; it updates as soon as you change them. Since 1.5.0
  (version 3) it can also choose the topics, and since 1.6.0 (version 4) their order, for both apps at
  once or, with syncing off, for the launcher alone. The feed never includes saved stories or notes. The contract is described in
  [docs/contracts/pocketnews-feed.md](docs/contracts/pocketnews-feed.md).
- **A card of saved stories for PocketLauncher (opt-in):** your saved stories are private, so they are shared
  only if you switch on Settings → PocketLauncher → *Show saved stories in PocketLauncher* (off by default). Then
  only the phone's home app (PocketLauncher) can ask PocketNews for a "Saved stories" card for its panel: the newest
  five saved stories with source, time and, when PocketNews already has one, the picture; a tap opens the story
  here, and *Open saved* opens the Saved list. Notes and the stories' text are never shared. Described in
  [docs/contracts/pocket-cards.md](docs/contracts/pocket-cards.md).
- Interface currently translated into English, Greek and French (other phone languages fall back
  to English; on Android 13+ the app language can be chosen in Settings), light/dark theme,
  optional wallpaper (dynamic) colours.

Some publishers (e.g. NYT, France 24, RFI, TV5MONDE) block automated readers; for those the reader
shows the summary and an *Open original* button.

## Installing on a phone

1. Copy `release/PocketNews-v1.7.1.apk` (built locally) to the phone (USB, email, cloud drive…).
2. Open it and allow *Install unknown apps* for the app you opened it from when asked.

## Signing key — back it up!

The release is signed with `keystore/pocketnews-release.jks`; its passwords are in
`keystore.properties`. Both are git-ignored. **Keep a safe copy of both files**: future updates
must be signed with the same key or Android will refuse to install them over the existing app
(and saved articles would be lost on reinstall).

## Building

Requirements: JDK 17+, Android SDK (platform 37.2 is downloaded automatically by the build).

```powershell
.\gradlew.bat assembleRelease      # signed APK → app\build\outputs\apk\release\app-release.apk
.\gradlew.bat assembleDebug        # debug build (installs side-by-side as com.pocketnews.app.debug)
.\gradlew.bat lintDebug            # lint (app/lint-baseline.xml holds errors that predate 1.3.0)
.\gradlew.bat testDebugUnitTest    # unit tests
.\gradlew.bat testDebugUnitTest -Plive=true   # also checks every built-in feed over the network
```

Debug and release builds install side by side. Each declares its own launcher-feed permission:
`com.pocketnews.permission.READ_FEED` in release, `com.pocketnews.debug.permission.READ_FEED` in
debug. Android won't install two apps that declare the same permission with different signing keys.

Stack: Kotlin 2.4, AGP 9.5, Compose BOM 2026.11 (Material 3 1.5 Expressive), Navigation Compose,
Room, DataStore, OkHttp, jsoup, Coil 3.

## Project layout

```
app/src/main/java/com/pocketnews/app/
  data/feed/SourceCatalog.kt    built-in sources (edit here to add/remove outlets; when adding
                                recommended ones, bump VERSION so existing installs pick them up)
  data/feed/FeedParser.kt       RSS / RDF / Atom parsing
  data/feed/DateParser.kt       lenient date parsing (RFC 822, ISO 8601, FR/EL months)
  data/reader/ArticleExtractor  reader-mode text extraction
  data/NewsRepository.kt        refresh, cache, saving, custom feeds
  data/db/Database.kt           Room tables (headlines cache, saved articles, custom feeds)
  provider/                     launcher feed: FeedProvider (topics, headlines, thumbnails, calls),
                                FeedContract (every shared name), change notices
  pocketcards/                  the opt-in "Saved stories" Pocket card for the home app: PocketCardsProvider,
                                PocketCardsContract (every shared name), change notices
  ReaderActivity.kt             reader-only screen other apps open with OPEN_ARTICLE
  ui/…                          Compose screens: feed, sources, saved, reader, settings
```
