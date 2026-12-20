package com.pocketnews.app.data.settings

import android.content.Context
import android.content.res.Resources
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.pocketnews.app.data.feed.SourceCatalog
import com.pocketnews.app.data.model.Category
import com.pocketnews.app.data.model.NewsLanguage
import com.pocketnews.app.data.model.TopicTabs
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

enum class ThemeMode { SYSTEM, LIGHT, DARK }

enum class OpenMode { READER, BROWSER }

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = false,
    val openMode: OpenMode = OpenMode.READER,
    val loadMissingImages: Boolean = true,
    val readerTextScale: Float = 1f,
)

private val Context.dataStore by preferencesDataStore(name = "settings")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val theme = stringPreferencesKey("theme_mode")
        val dynamic = booleanPreferencesKey("dynamic_color")
        val openMode = stringPreferencesKey("open_mode")
        val loadImages = booleanPreferencesKey("load_missing_images")
        val textScale = stringPreferencesKey("reader_text_scale")
        val enabled = stringSetPreferencesKey("enabled_sources")
        val lastRefresh = longPreferencesKey("last_refresh")
        val feedLanguage = stringPreferencesKey("feed_language")
        val languages = stringSetPreferencesKey("followed_languages")
        val catalogVersion = intPreferencesKey("catalog_version")
        val hiddenCategories = stringSetPreferencesKey("hidden_categories")
        val categoryOrder = stringPreferencesKey("category_order")

        /** The launcher panel's own topics, used while [panelOwn] is on (not synced). */
        val panelOwn = booleanPreferencesKey("panel_own_topics")
        val panelHidden = stringSetPreferencesKey("panel_hidden_categories")
        val panelOrder = stringPreferencesKey("panel_category_order")

        /** Whether PocketLauncher's panel may show the newest saved stories (Pocket cards). Off until the user says so. */
        val pocketCards = booleanPreferencesKey("pocket_cards_saved")
    }

    private val prefs = context.dataStore.data

    /**
     * Languages followed on a fresh install: the phone's own system languages plus English.
     * (Existing installs keep whatever they had; see [migrateCatalog].)
     */
    private val defaultLanguages: Set<NewsLanguage> by lazy {
        val locales = Resources.getSystem().configuration.locales
        NewsLanguage.forDevice((0 until locales.size()).map { locales[it].language })
    }

    /** Recommended sources for the default languages: what's switched on until the user changes it. */
    private val defaultEnabled: Set<String> by lazy { SourceCatalog.recommendedFor(defaultLanguages) }

    private fun followedIn(p: Preferences): Set<NewsLanguage> =
        p[Keys.languages]?.map { NewsLanguage.fromCode(it) }?.toSet()?.takeIf { it.isNotEmpty() } ?: defaultLanguages

    val settings: Flow<AppSettings> = prefs.map { p ->
        AppSettings(
            themeMode = p[Keys.theme]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.SYSTEM,
            dynamicColor = p[Keys.dynamic] ?: false,
            openMode = p[Keys.openMode]?.let { runCatching { OpenMode.valueOf(it) }.getOrNull() } ?: OpenMode.READER,
            loadMissingImages = p[Keys.loadImages] ?: true,
            readerTextScale = p[Keys.textScale]?.toFloatOrNull() ?: 1f,
        )
    }.distinctUntilChanged()

    /** Enabled source ids; falls back to the recommended ones until the user changes anything. */
    val enabledSourceIds: Flow<Set<String>> =
        prefs.map { it[Keys.enabled] ?: defaultEnabled }.distinctUntilChanged()

    val lastRefresh: Flow<Long?> = prefs.map { it[Keys.lastRefresh] }.distinctUntilChanged()

    /** "all" or a language code. */
    val feedLanguage: Flow<String> = prefs.map { it[Keys.feedLanguage] ?: "all" }.distinctUntilChanged()

    suspend fun currentEnabled(): Set<String> = enabledSourceIds.first()

    /** Topics shown as tabs (and included in the headlines). Hidden ones are left out entirely. */
    val topics: Flow<TopicTabs> = prefs.map { it.topics(panel = false) }.distinctUntilChanged()
    val visibleCategories: Flow<Set<Category>> = topics.map { it.visible.toSet() }.distinctUntilChanged()

    /** Whether the launcher's News panel shows the app's topics; otherwise it has its own choice and order. */
    val topicsSynced: Flow<Boolean> = prefs.map { it[Keys.panelOwn] != true }.distinctUntilChanged()

    /** The topics of the launcher's News panel: the app's own while synced. */
    val panelTopics: Flow<TopicTabs> = prefs.map { it.topics(panel = true) }.distinctUntilChanged()

    /** The topics whose sources are downloaded: shown in the app or in the launcher's panel. */
    val fetchedCategories: Flow<Set<Category>> =
        prefs.map { (it.topics(panel = false).visible + it.topics(panel = true).visible).toSet() }.distinctUntilChanged()

    private fun Preferences.topics(panel: Boolean): TopicTabs =
        if (panel && this[Keys.panelOwn] == true) TopicTabs.of(this[Keys.panelOrder], this[Keys.panelHidden])
        else TopicTabs.of(this[Keys.categoryOrder], this[Keys.hiddenCategories])

    private fun MutablePreferences.storePanel(topics: TopicTabs) {
        this[Keys.panelOrder] = topics.order.joinToString(",") { it.name }
        this[Keys.panelHidden] = topics.hidden.map { it.name }.toSet()
    }

    /** Changes the app's topics, or with [panel] the launcher panel's (the same ones while synced). */
    suspend fun changeTopics(panel: Boolean, change: (TopicTabs) -> TopicTabs) = context.dataStore.edit { p ->
        val next = change(p.topics(panel))
        if (panel && p[Keys.panelOwn] == true) {
            p.storePanel(next)
        } else {
            p[Keys.categoryOrder] = next.order.joinToString(",") { it.name }
            p[Keys.hiddenCategories] = next.hidden.map { it.name }.toSet()
        }
    }

    /** Unsyncing brings back the panel's own topics from last time, or starts them as a copy of the app's. */
    suspend fun setTopicsSynced(synced: Boolean) = context.dataStore.edit { p ->
        if (!synced && p[Keys.panelOrder] == null) p.storePanel(p.topics(panel = false))
        p[Keys.panelOwn] = !synced
    }

    /** Whether the Pocket card of saved stories is offered to the home app; off by default, saved stories are private. */
    val pocketCardsEnabled: Flow<Boolean> = prefs.map { it[Keys.pocketCards] ?: false }.distinctUntilChanged()

    suspend fun setPocketCardsEnabled(on: Boolean) = context.dataStore.edit { it[Keys.pocketCards] = on }

    /** Languages the user follows ("My languages"). */
    val followedLanguages: Flow<Set<NewsLanguage>> = prefs.map { followedIn(it) }.distinctUntilChanged()

    /**
     * Follows or unfollows a language. Following one also switches on its recommended sources;
     * unfollowing only hides them, so their on/off choices come back if it's followed again.
     */
    suspend fun setLanguageFollowed(language: NewsLanguage, followed: Boolean) = context.dataStore.edit { p ->
        val current = followedIn(p)
        val next = if (followed) current + language else current - language
        if (next.isEmpty()) return@edit
        p[Keys.languages] = next.map { it.code }.toSet()
        if (followed && language !in current) {
            val enabled = p[Keys.enabled] ?: defaultEnabled
            p[Keys.enabled] = enabled + SourceCatalog.recommendedFor(setOf(language))
        }
    }

    /**
     * Brings an existing install up to the current catalogue: recommended sources added since the
     * user's last version are switched on (for the languages they follow), without touching
     * anything they changed themselves. Returns true when the catalogue was upgraded.
     */
    suspend fun migrateCatalog(): Boolean {
        var upgraded = false
        context.dataStore.edit { p ->
            val existingInstall = p[Keys.catalogVersion] != null || p[Keys.lastRefresh] != null || p[Keys.enabled] != null
            val stored = p[Keys.catalogVersion] ?: 1
            if (stored >= SourceCatalog.VERSION) return@edit
            if (existingInstall) {
                // Up to 1.7.0 the defaults were Greek/English/French; pin them so an update never
                // changes what an existing user sees (fresh installs use the device languages).
                if (p[Keys.languages] == null) p[Keys.languages] = NewsLanguage.LEGACY_DEFAULT.map { it.code }.toSet()
                val langs = followedIn(p)
                val explicit = p[Keys.enabled]
                p[Keys.enabled] = when {
                    explicit == null -> SourceCatalog.recommendedFor(langs) +
                        SourceCatalog.DROPPED_RECOMMENDATIONS.filter { SourceCatalog.byId[it]?.language in langs }
                    // Recommended sources new since the user's version (v4: the enthusiast topics; v5: their
                    // English for every reader); ones recommended before stay as the user set them.
                    else -> explicit + SourceCatalog.newlyRecommended(stored, langs)
                }
            }
            p[Keys.catalogVersion] = SourceCatalog.VERSION
            upgraded = true
        }
        return upgraded
    }

    suspend fun setEnabled(ids: Set<String>) = context.dataStore.edit { it[Keys.enabled] = ids }

    suspend fun setSourceEnabled(id: String, enabled: Boolean) = context.dataStore.edit { p ->
        val current = p[Keys.enabled] ?: defaultEnabled
        p[Keys.enabled] = if (enabled) current + id else current - id
    }

    suspend fun setSourcesEnabled(ids: Collection<String>, enabled: Boolean) = context.dataStore.edit { p ->
        val current = p[Keys.enabled] ?: defaultEnabled
        p[Keys.enabled] = if (enabled) current + ids else current - ids.toSet()
    }

    suspend fun setLastRefresh(ts: Long) = context.dataStore.edit { it[Keys.lastRefresh] = ts }
    suspend fun setThemeMode(mode: ThemeMode) = context.dataStore.edit { it[Keys.theme] = mode.name }
    suspend fun setDynamicColor(on: Boolean) = context.dataStore.edit { it[Keys.dynamic] = on }
    suspend fun setOpenMode(mode: OpenMode) = context.dataStore.edit { it[Keys.openMode] = mode.name }
    suspend fun setLoadMissingImages(on: Boolean) = context.dataStore.edit { it[Keys.loadImages] = on }
    suspend fun setReaderTextScale(scale: Float) = context.dataStore.edit { it[Keys.textScale] = scale.toString() }
    suspend fun setFeedLanguage(code: String) = context.dataStore.edit { it[Keys.feedLanguage] = code }
}
