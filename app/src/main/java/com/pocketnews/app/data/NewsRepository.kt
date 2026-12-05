package com.pocketnews.app.data

import com.pocketnews.app.data.db.CustomSourceEntity
import com.pocketnews.app.data.db.FeedItemEntity
import com.pocketnews.app.data.db.PocketNewsDatabase
import com.pocketnews.app.data.db.SavedArticleEntity
import com.pocketnews.app.data.feed.FeedParser
import com.pocketnews.app.data.feed.ParsedFeed
import com.pocketnews.app.data.feed.SourceCatalog
import com.pocketnews.app.data.model.Article
import com.pocketnews.app.data.model.Category
import com.pocketnews.app.data.model.TopicTabs
import com.pocketnews.app.data.model.ContentStatus
import com.pocketnews.app.data.model.NewsLanguage
import com.pocketnews.app.data.model.NewsSource
import com.pocketnews.app.data.model.Region
import com.pocketnews.app.data.model.SavedArticle
import com.pocketnews.app.data.model.domainOf
import com.pocketnews.app.data.net.Http
import com.pocketnews.app.data.reader.ArticleExtractor
import com.pocketnews.app.data.reader.ReadableArticle
import com.pocketnews.app.data.settings.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import java.io.ByteArrayInputStream
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap

data class RefreshState(
    val running: Boolean = false,
    val done: Int = 0,
    val total: Int = 0,
    val failedSourceIds: List<String> = emptyList(),
    val finishedAt: Long? = null,
)

class NewsRepository(
    private val db: PocketNewsDatabase,
    private val http: Http,
    private val settings: SettingsRepository,
    private val appScope: CoroutineScope,
) {
    private val feedDao = db.feedDao()
    private val savedDao = db.savedDao()
    private val customDao = db.customSourceDao()

    // ── Sources ───────────────────────────────────────────────────────────

    val sources: StateFlow<List<NewsSource>> = customDao.observeAll()
        .map { customs -> SourceCatalog.sources + customs.map { it.toSource() } }
        .stateIn(appScope, SharingStarted.Eagerly, SourceCatalog.sources)

    private val sourcesById: StateFlow<Map<String, NewsSource>> = sources
        .map { list -> list.associateBy { it.id } }
        .stateIn(appScope, SharingStarted.Eagerly, SourceCatalog.byId)

    val enabledSourceIds: Flow<Set<String>> = settings.enabledSourceIds

    val followedLanguages: Flow<Set<NewsLanguage>> = settings.followedLanguages

    val visibleCategories: Flow<Set<Category>> = settings.visibleCategories

    val topics: Flow<TopicTabs> = settings.topics

    val fetchedCategories: Flow<Set<Category>> = settings.fetchedCategories

    /**
     * Changes the app's topics (shown or hidden, their order), or with [panel] the launcher panel's. Topics newly
     * shown are fetched right away: the refresh is returned.
     */
    suspend fun changeTopics(panel: Boolean = false, change: (TopicTabs) -> TopicTabs): Job? =
        fetchingNewTopics { settings.changeTopics(panel, change) }

    /** Whether the launcher's panel shows the app's topics. */
    suspend fun setTopicsSynced(synced: Boolean): Job? = fetchingNewTopics { settings.setTopicsSynced(synced) }

    private suspend fun fetchingNewTopics(edit: suspend () -> Unit): Job? {
        val before = settings.fetchedCategories.first()
        edit()
        val added = settings.fetchedCategories.first() - before
        return if (added.isEmpty()) null else refreshShownTopics(added)
    }

    /**
     * Fetches the headlines after [added] were switched on. A refresh that is already running may have
     * picked its sources before that, so the topics' own are then fetched beside it.
     */
    private fun refreshShownTopics(added: Set<Category>): Job {
        val running = refreshJob?.isActive == true
        val refresh = refreshAll()
        if (!running) return refresh
        return appScope.launch {
            val enabled = settings.currentEnabled()
            val langs = followedLanguages.first()
            val gate = Semaphore(MAX_PARALLEL_FETCHES)
            coroutineScope {
                sources.value.filter { it.category in added && it.id in enabled && it.language in langs }
                    .map { src -> async { gate.withPermit { runCatching { fetchSource(src) } } } }
                    .awaitAll()
            }
        }
    }

    /** Applies catalogue upgrades (new recommended sources) for existing installs. */
    suspend fun migrate() {
        // New recommended sources were switched on: fetch them now so the new sections fill up.
        if (settings.migrateCatalog()) refreshAll()
    }

    /** Follow/unfollow a language; newly switched-on sources are fetched right away. */
    suspend fun setLanguageFollowed(language: NewsLanguage, followed: Boolean) {
        val before = settings.currentEnabled()
        settings.setLanguageFollowed(language, followed)
        if (followed) {
            val added = settings.currentEnabled() - before
            appScope.launch {
                val gate = Semaphore(MAX_PARALLEL_FETCHES)
                coroutineScope {
                    added.mapNotNull(::source)
                        .map { src -> async { gate.withPermit { runCatching { fetchSource(src) } } } }
                        .awaitAll()
                }
            }
        }
    }

    fun source(id: String): NewsSource? = sourcesById.value[id]

    suspend fun setSourceEnabled(id: String, enabled: Boolean) {
        settings.setSourceEnabled(id, enabled)
        if (enabled) appScope.launch { source(id)?.let { runCatching { fetchSource(it) } } }
    }

    suspend fun setSourcesEnabled(ids: Collection<String>, enabled: Boolean) = settings.setSourcesEnabled(ids, enabled)

    // ── Headlines ─────────────────────────────────────────────────────────

    val feed: Flow<List<Article>> =
        combine(feedDao.observeAll(), sourcesById, enabledSourceIds, followedLanguages, visibleCategories) {
                items, map, enabled, langs, cats ->
            items.mapNotNull { e ->
                if (e.sourceId !in enabled) return@mapNotNull null
                val src = map[e.sourceId] ?: return@mapNotNull null
                if (src.language in langs && src.category in cats) e.toArticle(src) else null
            }
        }.flowOn(Dispatchers.Default)

    fun sourceFeed(sourceId: String): Flow<List<Article>> = combine(feedDao.observeBySource(sourceId), sourcesById) { items, map ->
        val src = map[sourceId] ?: return@combine emptyList()
        items.map { it.toArticle(src) }
    }

    private val _refresh = MutableStateFlow(RefreshState())
    val refreshState: StateFlow<RefreshState> = _refresh.asStateFlow()
    private var refreshJob: Job? = null

    /** Refreshes every enabled source in the background. Safe to call repeatedly. */
    @Synchronized
    fun refreshAll(): Job {
        refreshJob?.takeIf { it.isActive }?.let { return it }
        return appScope.launch {
            settings.migrateCatalog()
            val enabled = settings.currentEnabled()
            val langs = followedLanguages.first()
            val cats = settings.fetchedCategories.first()
            val targets = sources.value.filter { it.id in enabled && it.language in langs && it.category in cats }
            _refresh.value = RefreshState(running = true, total = targets.size)
            val failed = ConcurrentHashMap.newKeySet<String>()
            val gate = Semaphore(MAX_PARALLEL_FETCHES)
            coroutineScope {
                targets.map { src ->
                    async {
                        gate.withPermit {
                            val ok = runCatching { fetchSource(src) }.isSuccess
                            if (!ok) failed += src.id
                            _refresh.update { it.copy(done = it.done + 1) }
                        }
                    }
                }.awaitAll()
            }
            val now = System.currentTimeMillis()
            feedDao.deleteFetchedBefore(now - STALE_AFTER_MS)
            settings.setLastRefresh(now)
            _refresh.value = RefreshState(
                running = false, done = targets.size, total = targets.size,
                failedSourceIds = failed.toList(), finishedAt = now,
            )
        }.also { refreshJob = it }
    }

    suspend fun refreshIfStale(maxAgeMs: Long = 15 * 60 * 1000L) {
        val last = settings.lastRefresh.first() ?: 0L
        if (System.currentTimeMillis() - last > maxAgeMs) refreshAll()
    }

    suspend fun refreshSource(sourceId: String): Result<Int> {
        val src = source(sourceId) ?: return Result.failure(IOException("Unknown source"))
        return runCatching { fetchSource(src) }
    }

    private suspend fun downloadFeed(url: String): ParsedFeed {
        val body = http.fetch(url, accept = Http.ACCEPT_FEED)
        return withContext(Dispatchers.Default) { FeedParser.parse(body.bytes, body.charset, body.finalUrl) }
    }

    private suspend fun fetchSource(source: NewsSource): Int {
        val parsed = downloadFeed(source.feedUrl)
        if (parsed.items.isEmpty()) throw IOException("Feed has no items")
        val now = System.currentTimeMillis()
        val entities = parsed.items
            .distinctBy { articleId(it.link) }
            .sortedByDescending { it.publishedAt ?: 0L }
            .take(MAX_ITEMS_PER_SOURCE)
            .map { item ->
                FeedItemEntity(
                    id = articleId(item.link),
                    sourceId = source.id,
                    title = item.title,
                    summary = item.summary,
                    link = item.link,
                    imageUrl = item.imageUrl,
                    author = item.author,
                    publishedAt = item.publishedAt,
                    fetchedAt = now,
                    imageResolved = item.imageUrl != null,
                )
            }
        feedDao.replaceSource(source.id, entities)
        return entities.size
    }

    suspend fun clearHeadlineCache() {
        feedDao.clear()
        settings.setLastRefresh(0L)
    }

    // ── Missing images (og:image) ─────────────────────────────────────────

    private val imageGate = Semaphore(3)
    private val resolving = ConcurrentHashMap.newKeySet<String>()

    fun resolveImage(article: Article) {
        if (article.imageUrl != null || article.imageResolved || !resolving.add(article.id)) return
        appScope.launch {
            imageGate.withPermit {
                val url = runCatching { findPreviewImage(article.link) }.getOrNull()
                feedDao.setImage(article.id, url)
            }
        }
    }

    private suspend fun findPreviewImage(link: String): String? {
        val body = http.fetch(link, maxBytes = 200 * 1024)
        return withContext(Dispatchers.Default) {
            val doc = Jsoup.parse(String(body.bytes, charsetOf(body.charset)), body.finalUrl)
            doc.selectFirst("meta[property=og:image], meta[name=og:image], meta[property=og:image:url], meta[name=twitter:image]")
                ?.attr("abs:content")?.takeIf { it.startsWith("http") }
        }
    }

    // ── Reader / saving ───────────────────────────────────────────────────

    val savedIds: Flow<Set<String>> = savedDao.observeIds().map { it.toSet() }

    val saved: Flow<List<SavedArticle>> = savedDao.observeAll().map { list -> list.map { it.toSaved() } }
        .flowOn(Dispatchers.Default)

    fun observeSaved(id: String): Flow<SavedArticle?> = savedDao.observe(id).map { it?.toSaved() }

    suspend fun findArticle(id: String): Article? =
        savedDao.get(id)?.toArticle() ?: feedDao.get(id)?.let { e -> source(e.sourceId)?.let { e.toArticle(it) } }

    suspend fun loadReadable(link: String): ReadableArticle {
        val body = http.fetch(link)
        return withContext(Dispatchers.Default) { ArticleExtractor.extract(parseHtml(body.bytes, body.charset, body.finalUrl)) }
    }

    suspend fun save(article: Article, readable: ReadableArticle? = null) {
        val existing = savedDao.get(article.id)
        val hasContent = readable != null && readable.blocks.isNotEmpty()
        savedDao.upsert(
            SavedArticleEntity(
                id = article.id,
                sourceId = article.sourceId,
                sourceName = article.sourceName,
                language = article.language.code,
                region = article.region.name,
                country = article.country,
                title = article.title,
                summary = article.summary.ifBlank { readable?.description.orEmpty() },
                link = article.link,
                imageUrl = article.imageUrl ?: readable?.imageUrl,
                author = article.author ?: readable?.author,
                publishedAt = article.publishedAt,
                savedAt = existing?.savedAt ?: System.currentTimeMillis(),
                content = if (hasContent) ArticleExtractor.encode(readable.blocks) else existing?.content,
                contentStatus = when {
                    hasContent -> STATUS_READY
                    existing?.contentStatus == STATUS_READY -> STATUS_READY
                    else -> STATUS_PENDING
                },
                note = existing?.note,
            ),
        )
        if (!hasContent && existing?.contentStatus != STATUS_READY) appScope.launch { downloadContent(article.id) }
    }

    suspend fun unsave(id: String) = savedDao.delete(id)

    suspend fun restoreSaved(saved: SavedArticle) {
        savedDao.upsert(saved.toEntity())
    }

    suspend fun toggleSaved(article: Article, isSaved: Boolean) {
        if (isSaved) unsave(article.id) else save(article)
    }

    suspend fun setNote(id: String, note: String?) = savedDao.setNote(id, note?.trim()?.takeIf { it.isNotEmpty() })

    fun retryPendingDownloads() {
        appScope.launch { savedDao.pending().forEach { downloadContent(it.id) } }
    }

    fun downloadContentAsync(id: String) {
        appScope.launch { downloadContent(id) }
    }

    private suspend fun downloadContent(id: String) {
        val entity = savedDao.get(id) ?: return
        val result = runCatching { loadReadable(entity.link) }
        val readable = result.getOrNull()
        if (readable != null && readable.blocks.isNotEmpty()) {
            savedDao.setContent(id, ArticleExtractor.encode(readable.blocks), STATUS_READY, readable.imageUrl)
        } else {
            savedDao.setContent(id, null, STATUS_FAILED, readable?.imageUrl)
        }
    }

    /** Saves any web page shared to the app (e.g. from a browser). */
    suspend fun saveFromUrl(url: String): Article {
        val readable = loadReadable(url)
        val domain = domainOf(url)
        val src = sources.value.firstOrNull { s ->
            domain == s.domain || domain.endsWith("." + s.domain) || s.domain.endsWith(".$domain")
        }
        val text = listOfNotNull(readable.title, readable.description, readable.blocks.firstOrNull()?.text).joinToString(" ")
        val article = Article(
            id = articleId(url),
            sourceId = src?.id ?: "web:$domain",
            sourceName = src?.name ?: readable.siteName ?: domain,
            language = src?.language ?: detectLanguage(text),
            region = src?.region ?: Region.WORLD,
            category = src?.category ?: Category.TOP,
            country = src?.country ?: "",
            title = readable.title ?: domain,
            summary = readable.description.orEmpty(),
            link = url,
            imageUrl = readable.imageUrl,
            author = readable.author,
            publishedAt = readable.publishedAt?.let { com.pocketnews.app.data.feed.DateParser.parse(it) },
        )
        save(article, readable)
        return article
    }

    // ── Custom sources ────────────────────────────────────────────────────

    /**
     * Adds a feed by URL. Accepts a feed URL directly, or a site's homepage — in that case the
     * page's advertised RSS/Atom feed is discovered automatically.
     */
    suspend fun addCustomSource(
        rawUrl: String, name: String?, language: NewsLanguage?, region: Region, category: Category,
    ): NewsSource {
        var url = rawUrl.trim().let { if (it.startsWith("http")) it else "https://$it" }
        val body = http.fetch(url, accept = Http.ACCEPT_FEED)
        var parsed = withContext(Dispatchers.Default) { FeedParser.parse(body.bytes, body.charset, body.finalUrl) }
        if (parsed.items.isEmpty()) {
            val discovered = withContext(Dispatchers.Default) {
                parseHtml(body.bytes, body.charset, body.finalUrl)
                    .select("link[rel=alternate][type*=rss], link[rel=alternate][type*=atom], link[rel=alternate][type*=xml]")
                    .firstOrNull()?.attr("abs:href")?.takeIf { it.startsWith("http") }
            } ?: throw IOException("No RSS or Atom feed found at this address")
            url = discovered
            parsed = downloadFeed(url)
            if (parsed.items.isEmpty()) throw IOException("The feed has no articles")
        }
        val detected = language ?: detectLanguage(parsed.items.take(10).joinToString(" ") { it.title + " " + it.summary })
        val entity = CustomSourceEntity(
            id = "custom_" + sha(url).take(12),
            name = name?.trim()?.takeIf { it.isNotEmpty() } ?: parsed.title?.takeIf { it.isNotBlank() } ?: domainOf(url),
            feedUrl = url,
            language = detected.code,
            region = region.name,
            addedAt = System.currentTimeMillis(),
            category = category.name,
        )
        customDao.upsert(entity)
        settings.setSourceEnabled(entity.id, true)
        settings.setLanguageFollowed(detected, true)
        val src = entity.toSource()
        runCatching { fetchSource(src) }
        return src
    }

    suspend fun removeCustomSource(id: String) {
        customDao.delete(id)
        feedDao.deleteBySource(id)
        settings.setSourceEnabled(id, false)
    }

    // ── Mapping helpers ───────────────────────────────────────────────────

    private fun FeedItemEntity.toArticle(src: NewsSource) = Article(
        id = id, sourceId = sourceId, sourceName = src.name, language = src.language, region = src.region,
        country = src.country, title = title, summary = summary, link = link, imageUrl = imageUrl,
        author = author, publishedAt = publishedAt, imageResolved = imageResolved, category = src.category,
    )

    private fun SavedArticleEntity.toArticle() = Article(
        id = id, sourceId = sourceId, sourceName = sourceName, language = NewsLanguage.fromCode(language),
        region = Region.fromName(region), country = country, title = title, summary = summary, link = link,
        imageUrl = imageUrl, author = author, publishedAt = publishedAt,
        category = source(sourceId)?.category ?: Category.TOP,
    )

    private fun SavedArticleEntity.toSaved() = SavedArticle(
        article = toArticle(),
        savedAt = savedAt,
        content = ArticleExtractor.decode(content),
        contentStatus = when (contentStatus) {
            STATUS_READY -> ContentStatus.READY
            STATUS_FAILED -> ContentStatus.FAILED
            else -> ContentStatus.PENDING
        },
        note = note,
    )

    private fun SavedArticle.toEntity() = SavedArticleEntity(
        id = article.id, sourceId = article.sourceId, sourceName = article.sourceName,
        language = article.language.code, region = article.region.name, country = article.country,
        title = article.title, summary = article.summary, link = article.link, imageUrl = article.imageUrl,
        author = article.author, publishedAt = article.publishedAt, savedAt = savedAt,
        content = if (content.isEmpty()) null else ArticleExtractor.encode(content),
        contentStatus = when (contentStatus) {
            ContentStatus.READY -> STATUS_READY
            ContentStatus.FAILED -> STATUS_FAILED
            ContentStatus.PENDING -> STATUS_PENDING
        },
        note = note,
    )

    private fun CustomSourceEntity.toSource() = NewsSource(
        id = id, name = name, feedUrl = feedUrl, language = NewsLanguage.fromCode(language),
        region = Region.fromName(region), country = "", category = Category.fromName(category),
        defaultEnabled = false, isCustom = true,
    )

    companion object {
        private const val MAX_PARALLEL_FETCHES = 10
        private const val MAX_ITEMS_PER_SOURCE = 40
        private const val STALE_AFTER_MS = 4L * 24 * 60 * 60 * 1000
        private const val STATUS_PENDING = 0
        private const val STATUS_READY = 1
        private const val STATUS_FAILED = 2

        private val trackingParams = Regex(
            "^(utm_.*|traffic_source|maca|at_.*|xtor|ito|cmp|CMP|fbclid|gclid|ns_.*|ocid|ref|rss|feed|partner|source|mc_.*)$",
        )

        fun articleId(link: String): String {
            val normalized = runCatching {
                val uri = java.net.URI(link.trim())
                val query = uri.rawQuery?.split('&')
                    ?.filterNot { trackingParams.matches(it.substringBefore('=')) }
                    ?.joinToString("&")?.takeIf { it.isNotEmpty() }
                val host = uri.host?.removePrefix("www.").orEmpty()
                host + uri.rawPath.orEmpty().trimEnd('/') + (query?.let { "?$it" } ?: "")
            }.getOrDefault(link)
            return sha(normalized).take(24)
        }

        private fun sha(text: String): String =
            MessageDigest.getInstance("SHA-256").digest(text.toByteArray()).joinToString("") { "%02x".format(it) }

        private fun charsetOf(name: String?) =
            runCatching { name?.let { charset(it) } }.getOrNull() ?: Charsets.UTF_8

        fun parseHtml(bytes: ByteArray, charset: String?, url: String): Document =
            Jsoup.parse(ByteArrayInputStream(bytes), charset, url)

        fun detectLanguage(text: String): NewsLanguage {
            if (text.isBlank()) return NewsLanguage.EN
            val letters = text.count { it.isLetter() }.coerceAtLeast(1)
            fun share(range: CharRange) = text.count { it in range }.toDouble() / letters
            when {
                share('\u0370'..'\u03FF') + share('\u1F00'..'\u1FFF') > 0.15 -> return NewsLanguage.EL
                share('\u3040'..'\u30FF') > 0.05 -> return NewsLanguage.JA
                share('\uAC00'..'\uD7AF') > 0.15 -> return NewsLanguage.KO
                share('\u4E00'..'\u9FFF') > 0.15 -> return NewsLanguage.ZH
                share('\u0590'..'\u05FF') > 0.15 -> return NewsLanguage.HE
                share('\u0900'..'\u097F') > 0.15 -> return NewsLanguage.HI
                share('\u0600'..'\u06FF') > 0.15 -> {
                    val persian = text.any { it in "\u067E\u0686\u0698\u06AF" } ||
                        text.count { it == '\u06CC' } > text.count { it == '\u064A' }
                    return if (persian) NewsLanguage.FA else NewsLanguage.AR
                }
                share('\u0400'..'\u04FF') > 0.15 ->
                    return if (text.any { it in "\u0456\u0457\u0454\u0491\u0406\u0407\u0404\u0490" }) NewsLanguage.UK
                    else NewsLanguage.RU
            }
            val lower = " " + text.lowercase().replace(Regex("[^\\p{L}' ]"), " ") + " "
            fun score(words: List<String>) = words.sumOf { w -> lower.split(" $w ").size - 1 }
            val scores = mapOf(
                NewsLanguage.EN to score(listOf("the", "and", "of", "to", "in", "is", "for", "on", "with", "that", "by")),
                NewsLanguage.FR to score(listOf("le", "la", "les", "des", "est", "une", "du", "et", "pour", "dans", "sur", "au", "qui")),
                NewsLanguage.ES to score(listOf("el", "los", "las", "del", "y", "que", "por", "con", "una", "para", "es", "se")),
                NewsLanguage.DE to score(listOf("der", "die", "das", "und", "ist", "nicht", "mit", "den", "von", "zu", "auf", "ein")),
                NewsLanguage.IT to score(listOf("il", "di", "che", "della", "per", "non", "sono", "gli", "nel", "anche", "una", "con")),
                NewsLanguage.PT to score(listOf("o", "os", "do", "da", "dos", "que", "n\u00e3o", "em", "para", "com", "uma")),
                NewsLanguage.NL to score(listOf("de", "het", "een", "van", "en", "niet", "op", "voor", "met", "zijn", "dat", "ook")),
                NewsLanguage.PL to score(listOf("i", "w", "na", "si\u0119", "nie", "z", "do", "\u017ce", "jest", "o", "jak", "po")),
                NewsLanguage.TR to score(listOf("ve", "bir", "bu", "i\u00e7in", "ile", "olarak", "\u00e7ok", "daha", "gibi")),
            )
            return scores.maxByOrNull { it.value }?.takeIf { it.value > 0 }?.key ?: NewsLanguage.EN
        }
    }
}
