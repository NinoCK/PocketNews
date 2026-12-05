package com.pocketnews.app.provider

import android.annotation.SuppressLint
import android.app.LocaleManager
import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.content.res.Resources
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Looper
import android.os.ParcelFileDescriptor
import com.pocketnews.app.AppContainer
import com.pocketnews.app.BuildConfig
import com.pocketnews.app.R
import com.pocketnews.app.appContainer
import com.pocketnews.app.data.NewsRepository
import com.pocketnews.app.data.feed.SourceCatalog
import com.pocketnews.app.data.model.TopicTabs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException

/**
 * PocketNews's topics and headlines for other apps, guarded by
 * [BuildConfig.FEED_PERMISSION]: the launcher feed contract v4 (PocketLauncher spec §6.9,
 * `docs/contracts/pocketnews-feed.md`), and v1 for clients that don't ask for v2 (the `contract`
 * parameter). Saved articles and notes are never exposed.
 *
 * Database and settings reads run on [Dispatchers.IO], not on the calling thread. Queries only read
 * the local cache; the network is used only by `refresh` (in the background) and by thumbnails.
 */
class FeedProvider : ContentProvider() {

    // The app container is created on first use: binder calls can arrive while Application.onCreate runs.
    private val container: AppContainer get() = requireNotNull(context).appContainer
    private val thumbnails by lazy { FeedThumbnails(requireNotNull(context).applicationContext, container.database.feedDao()) }

    @Volatile private var refreshJob: Job? = null
    @Volatile private var locales: String? = null

    override fun onCreate(): Boolean {
        locales = context?.resources?.configuration?.locales?.toLanguageTags()
        return true
    }

    // ── Rows ────────────────────────────────────────────────────────────────

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor? {
        val ctx = context ?: return null
        val version = parseContract(uri.getQueryParameter(FeedContract.PARAM_CONTRACT))
        return when (FeedPath.match(uri.pathSegments)) {
            FeedPath.Topics -> {
                val columns = FeedSelection.projection(projection, FeedContract.Topics.COLUMNS)
                // The labels the app shows: in its own language, which may be a per-app one.
                val res = uiResources(ctx)
                val rows = io {
                    val visible = container.settings.panelTopics.first().visible
                    if (version >= 2) {
                        FeedSelection.tabs(visible, res.getString(R.string.cat_all)) { res.getString(it.label) }
                    } else {
                        FeedSelection.topics(visible) { res.getString(it.label) }
                    }
                }
                MatrixCursor(columns.toTypedArray(), rows.size).apply {
                    rows.forEach { row -> addRow(columns.map(row::value)) }
                    setNotificationUri(ctx.contentResolver, container.feedNotifier.topicsUri)
                }
            }
            FeedPath.TopicChoices -> {
                val columns = FeedSelection.projection(projection, FeedContract.TopicChoices.COLUMNS)
                val res = uiResources(ctx)
                val rows = FeedSelection.topicChoices(io { container.settings.panelTopics.first() }) { res.getString(it.label) }
                MatrixCursor(columns.toTypedArray(), rows.size).apply {
                    rows.forEach { row -> addRow(columns.map(row::value)) }
                    setNotificationUri(ctx.contentResolver, container.feedNotifier.topicsUri)
                }
            }
            FeedPath.Headlines -> {
                val available = if (version >= 2) FeedContract.Headlines.COLUMNS_V2 else FeedContract.Headlines.COLUMNS
                val columns = FeedSelection.projection(projection, available)
                val topic = TopicFilter.parse(uri.getQueryParameter(FeedContract.PARAM_TOPIC))
                val limit = parseLimit(uri.getQueryParameter(FeedContract.PARAM_LIMIT))
                val rows = io { headlines(topic, limit, version) }
                MatrixCursor(columns.toTypedArray(), rows.size).apply {
                    rows.forEach { row -> addRow(columns.map(row::value)) }
                    setNotificationUri(ctx.contentResolver, container.feedNotifier.headlinesUri)
                }
            }
            else -> null
        }
    }

    private suspend fun headlines(topic: TopicFilter, limit: Int, version: Int): List<HeadlineRow> {
        if (topic is TopicFilter.Unknown) return emptyList()
        val db = container.database
        val items = db.feedDao().observeAll().first()
        val sources = FeedSelection.sourcesById(SourceCatalog.byId, db.customSourceDao().observeAll().first())
        return if (version >= 2) {
            FeedSelection.tabHeadlines(items, sources, choices(), topic, limit)
        } else {
            FeedSelection.headlines(items, sources, choices(), topic, limit)
        }
    }

    private suspend fun choices(): FeedChoices {
        val settings = container.settings
        val languages = settings.followedLanguages.first()
        return FeedChoices(
            enabledSourceIds = settings.enabledSourceIds.first(),
            languages = languages,
            categories = settings.panelTopics.first().visible.toSet(),
            language = FeedSelection.languageFilter(settings.feedLanguage.first(), languages),
        )
    }

    /**
     * The resources of PocketNews's own UI: in its per-app language when one is set (Settings ›
     * App language, Android 13+), else the system's, as its screens are. Asked of [LocaleManager]
     * on every call rather than taken from the process, so a language just chosen is used at once.
     *
     * AppBundleLocaleChanges: this changes no language, it reads the strings of the one the user
     * picked; PocketNews ships as APKs holding all three translations (`localeFilters`).
     */
    @SuppressLint("AppBundleLocaleChanges")
    private fun uiResources(ctx: Context): Resources {
        val appLocales = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { ctx.getSystemService(LocaleManager::class.java)?.applicationLocales }.getOrNull()
        } else {
            null
        }
        if (appLocales == null || appLocales.isEmpty) return ctx.resources
        val config = Configuration(ctx.resources.configuration).apply { setLocales(appLocales) }
        return ctx.createConfigurationContext(config).resources
    }

    override fun getType(uri: Uri): String? = when (FeedPath.match(uri.pathSegments)) {
        FeedPath.Topics -> "vnd.android.cursor.dir/vnd.${uri.authority}.topic"
        FeedPath.TopicChoices -> "vnd.android.cursor.dir/vnd.${uri.authority}.topic_choice"
        FeedPath.Headlines -> "vnd.android.cursor.dir/vnd.${uri.authority}.headline"
        is FeedPath.Thumbnail -> FeedContract.THUMBNAIL_MIME_TYPE
        FeedPath.Unknown -> null
    }

    // ── Thumbnails ──────────────────────────────────────────────────────────

    /**
     * A cached thumbnail is served as its file. On a miss the caller gets a pipe at once, filled
     * in the app's background scope once the image is made (or closed with an error), so a list
     * of thumbnails never ties up the binder threads waiting for the network.
     */
    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
        if (mode != "r") throw FileNotFoundException("Read-only: $uri")
        val id = (FeedPath.match(uri.pathSegments) as? FeedPath.Thumbnail)?.articleId
            ?: throw FileNotFoundException("Not a thumbnail: $uri")
        thumbnails.cached(id)?.let { return ParcelFileDescriptor.open(it, ParcelFileDescriptor.MODE_READ_ONLY) }

        val url = io { thumbnails.imageUrl(id) } ?: throw FileNotFoundException("No image for $id")
        if (thumbnails.recentlyFailed(id, url)) throw FileNotFoundException("Image failed recently: $id")
        val (read, write) = ParcelFileDescriptor.createReliablePipe()
        container.appScope.launch { deliver(runCatching { thumbnails.render(id, url) }.getOrNull(), write, id) }
        return read
    }

    private fun deliver(file: File?, write: ParcelFileDescriptor, id: String) {
        val input = file?.let { runCatching { it.inputStream() }.getOrNull() }
        if (input == null) {
            runCatching { write.closeWithError("No image for $id") }
            return
        }
        // The reader may have gone away meanwhile; the thumbnail stays cached for next time.
        runCatching { input.use { from -> ParcelFileDescriptor.AutoCloseOutputStream(write).use { from.copyTo(it) } } }
    }

    // ── Calls ───────────────────────────────────────────────────────────────

    override fun call(method: String, arg: String?, extras: Bundle?): Bundle? {
        val ctx = context ?: return null
        // Unlike query and openFile, call() is not covered by the manifest permission. The name is
        // this build's own (debug builds use their own, see FeedContract.PERMISSION_READ_FEED).
        if (ctx.checkCallingOrSelfPermission(BuildConfig.FEED_PERMISSION) != PackageManager.PERMISSION_GRANTED) {
            throw SecurityException("$method requires ${BuildConfig.FEED_PERMISSION}")
        }
        return when (method) {
            FeedContract.METHOD_INFO -> io { info() }
            FeedContract.METHOD_REFRESH -> {
                refreshIfStale()
                io { info() }
            }
            FeedContract.METHOD_SAVE -> {
                val id = arg ?: extras?.getString(FeedContract.KEY_ID) ?: extras?.getString(FeedContract.EXTRA_ARTICLE_ID)
                Bundle().apply { putBoolean(FeedContract.KEY_SAVED, io { save(id) }) }
            }
            FeedContract.METHOD_SET_TOPIC -> Bundle().apply { putBoolean(FeedContract.KEY_CHANGED, setTopic(arg, extras)) }
            FeedContract.METHOD_SET_TOPIC_ORDER -> Bundle().apply { putBoolean(FeedContract.KEY_CHANGED, setTopicOrder(arg)) }
            FeedContract.METHOD_SET_TOPICS_SYNCED -> Bundle().apply { putBoolean(FeedContract.KEY_CHANGED, setTopicsSynced(extras)) }
            else -> null
        }
    }

    /** Switches a topic on or off, as the topic picker does; one switched on is fetched right away. */
    private fun setTopic(id: String?, extras: Bundle?): Boolean {
        val category = (TopicFilter.parse(id) as? TopicFilter.One)?.category ?: return false
        val enabled = enabled(extras) ?: return false
        return change { changeTopics(panel = true) { it.with(category, enabled) } }
    }

    private fun setTopicOrder(ids: String?): Boolean {
        val order = TopicTabs.categories(ids.orEmpty().split(','))
        return order.isNotEmpty() && change { changeTopics(panel = true) { it.ordered(order) } }
    }

    private fun setTopicsSynced(extras: Bundle?): Boolean {
        val synced = enabled(extras) ?: return false
        return change { setTopicsSynced(synced) }
    }

    private fun enabled(extras: Bundle?): Boolean? =
        extras?.takeIf { it.containsKey(FeedContract.KEY_ENABLED) }?.getBoolean(FeedContract.KEY_ENABLED)

    private fun change(edit: suspend NewsRepository.() -> Job?): Boolean {
        io { container.repository.edit() }?.let { refreshJob = it }
        return true
    }

    private suspend fun info(): Bundle = Bundle().apply {
        putInt(FeedContract.KEY_CONTRACT_VERSION, FeedContract.VERSION)
        putLong(FeedContract.KEY_LAST_REFRESHED_AT, container.settings.lastRefresh.first() ?: 0L)
        putBoolean(
            FeedContract.KEY_REFRESHING,
            container.repository.refreshState.value.running || refreshJob?.isActive == true,
        )
        putBoolean(FeedContract.KEY_TOPICS_SYNCED, container.settings.topicsSynced.first())
        val ctx = context
        if (ctx != null) {
            putString(FeedContract.KEY_UI_LOCALE, FeedSelection.uiLanguage(uiResources(ctx).configuration.locales.toLanguageTags()))
        }
    }

    /**
     * As the app's own `refreshIfStale`: refreshes only when the last refresh is over 15 minutes
     * old, and returns as soon as it has started (the refresh runs in the app's background scope).
     */
    private fun refreshIfStale() {
        val last = io { container.settings.lastRefresh.first() } ?: 0L
        if (System.currentTimeMillis() - last > FeedContract.REFRESH_STALE_AFTER_MS) {
            // Started on the main thread like the app's own refreshes; refreshAll() then hands back
            // the running refresh instead of starting a second one.
            refreshJob = onMainThread { container.repository.refreshAll() }
        }
    }

    /**
     * Runs [block] on [Dispatchers.IO] and waits. Failures other than the ones a provider may throw
     * (a settings file that can't be read, say) reach the caller as IllegalStateException, which
     * Binder can carry, instead of breaking the binder call.
     */
    private fun <T> io(block: suspend () -> T): T =
        try {
            runBlocking(Dispatchers.IO) { block() }
        } catch (e: IOException) {
            throw IllegalStateException(e.message, e)
        }

    private fun <T> onMainThread(block: () -> T): T =
        if (Looper.myLooper() == Looper.getMainLooper()) block() else runBlocking(Dispatchers.Main) { block() }

    /** Saves a cached headline for later, as Save does in the app. Only headlines can be saved this way. */
    private suspend fun save(id: String?): Boolean {
        val articleId = id?.trim()?.takeIf(::isArticleId) ?: return false
        val db = container.database
        val item = db.feedDao().get(articleId) ?: return false
        if (db.savedDao().get(articleId) != null) return true
        val sources = FeedSelection.sourcesById(SourceCatalog.byId, db.customSourceDao().observeAll().first())
        val source = sources[item.sourceId] ?: return false
        container.repository.save(FeedSelection.article(item, source))
        return true
    }

    // ── Language changes rename the topics ──────────────────────────────────

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        val tags = newConfig.locales.toLanguageTags()
        if (locales != null && tags != locales) container.feedNotifier.topicsChanged()
        locales = tags
    }

    // ── Read-only ───────────────────────────────────────────────────────────

    override fun insert(uri: Uri, values: ContentValues?): Uri? = throw UnsupportedOperationException("Read-only")

    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int =
        throw UnsupportedOperationException("Read-only")

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int =
        throw UnsupportedOperationException("Read-only")
}
