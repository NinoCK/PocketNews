package com.pocketnews.app.provider

import com.pocketnews.app.data.db.CustomSourceEntity
import com.pocketnews.app.data.db.FeedItemEntity
import com.pocketnews.app.data.model.Article
import com.pocketnews.app.data.model.Category
import com.pocketnews.app.data.model.NewsLanguage
import com.pocketnews.app.data.model.NewsSource
import com.pocketnews.app.data.model.Region
import com.pocketnews.app.data.model.TopicTabs

/** One row of the topics URI. */
data class TopicRow(val id: String, val label: String, val position: Int) {
    fun value(column: String): Any = when (column) {
        FeedContract.Topics.ID -> id
        FeedContract.Topics.LABEL -> label
        FeedContract.Topics.POSITION -> position
        else -> throw IllegalArgumentException("Unknown column: $column")
    }
}

/** One row of the topic choices URI (version 3). */
data class TopicChoiceRow(val topic: TopicRow, val enabled: Boolean) {
    fun value(column: String): Any =
        if (column == FeedContract.TopicChoices.ENABLED) (if (enabled) 1 else 0) else topic.value(column)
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
    /** Version 2: the tab's top story, shown first as the Headlines screen's large card. */
    val featured: Boolean = false,
) {
    fun value(column: String): Any? = when (column) {
        FeedContract.Headlines.ID -> id
        FeedContract.Headlines.TITLE -> title
        FeedContract.Headlines.SOURCE_NAME -> sourceName
        FeedContract.Headlines.LANGUAGE -> language
        FeedContract.Headlines.PUBLISHED_AT -> publishedAt
        FeedContract.Headlines.LINK -> link
        FeedContract.Headlines.HAS_IMAGE -> if (hasImage) 1 else 0
        FeedContract.Headlines.FEATURED -> if (featured) 1 else 0
        else -> throw IllegalArgumentException("Unknown column: $column")
    }
}

/** What the user follows, read from PocketNews's settings. */
data class FeedChoices(
    val enabledSourceIds: Set<String>,
    val languages: Set<NewsLanguage>,
    val categories: Set<Category>,
    /**
     * The Headlines screen's language filter (All · Ελληνικά · English…, which the app remembers),
     * already narrowed by [languageFilter]: null for all followed languages. Version 2 only.
     */
    val language: NewsLanguage? = null,
)

/**
 * Pure mapping from PocketNews's cache and settings to the provider's rows. The filtering mirrors
 * `NewsRepository.feed` (the *All* tab) and, for version 2, `FeedViewModel` and `FeedScreen` (each
 * tab as the Headlines screen shows it): keep in step with them.
 */
object FeedSelection {

    /** The [visible] topics in their tab order; positions count from 0 without gaps. */
    fun topics(visible: List<Category>, label: (Category) -> String): List<TopicRow> =
        visible.mapIndexed { i, c -> TopicRow(c.name, label(c), i) }

    /**
     * Version 2: the Headlines screen's tab row as `CategoryTabs` draws it: All ([allLabel]) first,
     * then the enabled topics in the app's order; positions count from 0 without gaps. The trailing
     * edit tab only opens the topic picker, so it isn't a row.
     */
    fun tabs(visible: List<Category>, allLabel: String, label: (Category) -> String): List<TopicRow> =
        listOf(TopicRow(FeedContract.Topics.ALL_ID, allLabel, 0)) +
            topics(visible, label).map { it.copy(position = it.position + 1) }

    /** Version 3: every topic in order, with whether it is switched on, as `TopicsPickerSheet` lists them. */
    fun topicChoices(topics: TopicTabs, label: (Category) -> String): List<TopicChoiceRow> =
        topics.order.mapIndexed { i, c -> TopicChoiceRow(TopicRow(c.name, label(c), i), c !in topics.hidden) }

    /**
     * Version 1: headlines from enabled sources in followed languages and visible topics,
     * optionally one topic, at most [limit]. [items] must already be newest first
     * (`FeedDao.observeAll()` order), which is kept. [FeedChoices.language] is not applied.
     */
    fun headlines(
        items: List<FeedItemEntity>,
        sources: Map<String, NewsSource>,
        choices: FeedChoices,
        topic: TopicFilter,
        limit: Int,
    ): List<HeadlineRow> {
        if (topic is TopicFilter.Unknown || limit <= 0) return emptyList()
        return matching(items, sources, choices, topic, language = null).take(limit).toList()
    }

    /**
     * Version 2: one tab's headlines as the Headlines screen shows them, at most [limit]: as
     * [headlines], narrowed to the screen's language filter ([FeedChoices.language]), and with the
     * screen's top story first: the newest story with an image (the large card) is the first row,
     * [HeadlineRow.featured], wherever it was, and the others follow newest first. The screen opens
     * with every region and no search, so neither narrows anything.
     */
    fun tabHeadlines(
        items: List<FeedItemEntity>,
        sources: Map<String, NewsSource>,
        choices: FeedChoices,
        topic: TopicFilter,
        limit: Int,
    ): List<HeadlineRow> {
        if (topic is TopicFilter.Unknown || limit <= 0) return emptyList()
        var top: HeadlineRow? = null
        val rest = ArrayList<HeadlineRow>(minOf(limit, 64))
        for (row in matching(items, sources, choices, topic, choices.language)) {
            if (top == null && row.hasImage) top = row.copy(featured = true)
            else if (rest.size < limit) rest += row
            // The top story may come after the first [limit] rows: look on until it is found.
            if (top != null && rest.size >= limit) break
        }
        return (listOfNotNull(top) + rest).take(limit)
    }

    /**
     * The language filter the Headlines screen opens with, as `FeedViewModel` reads it: [stored]
     * is the remembered choice (`all` or a language code; an unknown code reads as English, as
     * [NewsLanguage.fromCode] does), and a language no longer [followed] means all of them. With one
     * language followed there is no filter: the screen has no language chips then, and the topics
     * that are [com.pocketnews.app.data.model.Category.alsoInEnglish] keep their English.
     */
    fun languageFilter(stored: String, followed: Set<NewsLanguage>): NewsLanguage? =
        if (stored == "all" || followed.size < 2) null else NewsLanguage.fromCode(stored).takeIf { it in followed }

    /**
     * The language PocketNews's UI is in for the locales [localeTags] (a `LocaleList`'s tags,
     * comma-separated, in order): the first one it is translated into
     * ([FeedContract.UI_LANGUAGES]), else English, its default, as Android picks its resources.
     */
    fun uiLanguage(localeTags: String): String =
        localeTags.split(',')
            .map { it.trim().substringBefore('-').substringBefore('_').lowercase() }
            .firstOrNull { it in FeedContract.UI_LANGUAGES }
            ?: FeedContract.UI_LANGUAGES.first()

    /** Rows of [items] the app shows in [topic]: enabled sources, followed languages (or just [language]), visible topics. */
    private fun matching(
        items: List<FeedItemEntity>,
        sources: Map<String, NewsSource>,
        choices: FeedChoices,
        topic: TopicFilter,
        language: NewsLanguage?,
    ): Sequence<HeadlineRow> {
        val only = (topic as? TopicFilter.One)?.category
        return items.asSequence().mapNotNull { e ->
            if (e.sourceId !in choices.enabledSourceIds) return@mapNotNull null
            val src = sources[e.sourceId] ?: return@mapNotNull null
            if (!src.shownFor(choices.languages) || src.category !in choices.categories) return@mapNotNull null
            if (language != null && src.language != language) return@mapNotNull null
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
