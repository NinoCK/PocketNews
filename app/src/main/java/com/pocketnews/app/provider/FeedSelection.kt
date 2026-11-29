package com.pocketnews.app.provider

import com.pocketnews.app.data.db.CustomSourceEntity
import com.pocketnews.app.data.db.FeedItemEntity
import com.pocketnews.app.data.model.Article
import com.pocketnews.app.data.model.Category
import com.pocketnews.app.data.model.NewsLanguage
import com.pocketnews.app.data.model.NewsSource
import com.pocketnews.app.data.model.Region

/** One row of the topics URI. */
data class TopicRow(val id: String, val label: String, val position: Int) {
    fun value(column: String): Any = when (column) {
        FeedContract.Topics.ID -> id
        FeedContract.Topics.LABEL -> label
        FeedContract.Topics.POSITION -> position
        else -> throw IllegalArgumentException("Unknown column: $column")
    }
}

/** One row of the headlines URI. */
data class HeadlineRow(
    val id: String,
    val title: String,
    val sourceName: String,
    /** ISO 639-1 code of the source's language, e.g. "el". */
    val language: String,
    /** Epoch millis, or null when the feed gave no usable date. */
    val publishedAt: Long?,
    val link: String,
    val hasImage: Boolean,
) {
    fun value(column: String): Any? = when (column) {
        FeedContract.Headlines.ID -> id
        FeedContract.Headlines.TITLE -> title
        FeedContract.Headlines.SOURCE_NAME -> sourceName
        FeedContract.Headlines.LANGUAGE -> language
        FeedContract.Headlines.PUBLISHED_AT -> publishedAt
        FeedContract.Headlines.LINK -> link
        FeedContract.Headlines.HAS_IMAGE -> if (hasImage) 1 else 0
        else -> throw IllegalArgumentException("Unknown column: $column")
    }
}

/** What the user follows, read from PocketNews's settings. */
data class FeedChoices(
    val enabledSourceIds: Set<String>,
    val languages: Set<NewsLanguage>,
    val categories: Set<Category>,
)

/**
 * Pure mapping from PocketNews's cache and settings to the provider's rows. The filtering mirrors
 * `NewsRepository.feed` (the *All* tab): keep in step with it.
 */
object FeedSelection {

    /** The enabled topics in the app's tab order; positions count from 0 without gaps. */
    fun topics(visible: Set<Category>, label: (Category) -> String): List<TopicRow> =
        Category.entries.filter { it in visible }.mapIndexed { i, c -> TopicRow(c.name, label(c), i) }

    /**
     * Headlines from enabled sources in followed languages and visible topics, optionally one
     * topic, at most [limit]. [items] must already be newest first (`FeedDao.observeAll()` order),
     * which is kept.
     */
    fun headlines(
        items: List<FeedItemEntity>,
        sources: Map<String, NewsSource>,
        choices: FeedChoices,
        topic: TopicFilter,
        limit: Int,
    ): List<HeadlineRow> {
        if (topic is TopicFilter.Unknown || limit <= 0) return emptyList()
        val only = (topic as? TopicFilter.One)?.category
        return items.asSequence()
            .mapNotNull { e ->
                if (e.sourceId !in choices.enabledSourceIds) return@mapNotNull null
                val src = sources[e.sourceId] ?: return@mapNotNull null
                if (src.language !in choices.languages || src.category !in choices.categories) return@mapNotNull null
                if (only != null && src.category != only) return@mapNotNull null
                HeadlineRow(
                    id = e.id,
                    title = e.title,
                    sourceName = src.name,
                    language = src.language.code,
                    publishedAt = e.publishedAt,
                    link = e.link,
                    hasImage = e.imageUrl != null,
                )
            }
            .take(limit)
            .toList()
    }

    /** The columns to return: all of [available] when none are asked for; unknown names are an error. */
    fun projection(requested: Array<out String>?, available: List<String>): List<String> {
        if (requested == null || requested.isEmpty()) return available
        requested.forEach { require(it in available) { "Unknown column: $it" } }
        return requested.toList()
    }

    /** Built-in sources plus the user's own feeds, by id (as `NewsRepository.sources`). */
    fun sourcesById(builtIn: Map<String, NewsSource>, custom: List<CustomSourceEntity>): Map<String, NewsSource> =
        builtIn + custom.associate { it.id to customSource(it) }

    /** Mirrors the private `CustomSourceEntity.toSource()` in `NewsRepository`. */
    fun customSource(e: CustomSourceEntity) = NewsSource(
        id = e.id, name = e.name, feedUrl = e.feedUrl, language = NewsLanguage.fromCode(e.language),
        region = Region.fromName(e.region), country = "", category = Category.fromName(e.category),
        defaultEnabled = false, isCustom = true,
    )

    /** Mirrors the private `FeedItemEntity.toArticle()` in `NewsRepository`, so Save stores the same thing. */
    fun article(e: FeedItemEntity, src: NewsSource) = Article(
        id = e.id, sourceId = e.sourceId, sourceName = src.name, language = src.language, region = src.region,
        country = src.country, title = e.title, summary = e.summary, link = e.link, imageUrl = e.imageUrl,
        author = e.author, publishedAt = e.publishedAt, imageResolved = e.imageResolved, category = src.category,
    )
}
