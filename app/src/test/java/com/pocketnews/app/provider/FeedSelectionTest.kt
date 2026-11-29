package com.pocketnews.app.provider

import com.pocketnews.app.data.db.CustomSourceEntity
import com.pocketnews.app.data.db.FeedItemEntity
import com.pocketnews.app.data.model.Category
import com.pocketnews.app.data.model.NewsLanguage
import com.pocketnews.app.data.model.NewsSource
import com.pocketnews.app.data.model.Region
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FeedSelectionTest {

    private fun source(id: String, language: NewsLanguage, category: Category) = NewsSource(
        id = id, name = "Source $id", feedUrl = "https://$id.example/rss", language = language,
        region = Region.WORLD, country = "", category = category,
    )

    private fun item(id: String, sourceId: String, publishedAt: Long? = 1_000L, imageUrl: String? = null) = FeedItemEntity(
        id = id, sourceId = sourceId, title = "Title $id", summary = "Summary $id", link = "https://example.com/$id",
        imageUrl = imageUrl, author = null, publishedAt = publishedAt, fetchedAt = 5_000L, imageResolved = imageUrl != null,
    )

    private val sources = listOf(
        source("en_world", NewsLanguage.EN, Category.WORLD),
        source("en_tech", NewsLanguage.EN, Category.TECH),
        source("el_top", NewsLanguage.EL, Category.TOP),
        source("de_world", NewsLanguage.DE, Category.WORLD),
        source("en_sports", NewsLanguage.EN, Category.SPORTS),
        source("en_off", NewsLanguage.EN, Category.WORLD),
    ).associateBy { it.id }

    private val choices = FeedChoices(
        enabledSourceIds = setOf("en_world", "en_tech", "el_top", "de_world", "en_sports", "gone"),
        languages = setOf(NewsLanguage.EN, NewsLanguage.EL),
        categories = Category.entries.toSet() - Category.SPORTS,
    )

    // Newest first, as FeedDao.observeAll() returns them.
    private val items = listOf(
        item("a1", "en_world", publishedAt = 9_000L, imageUrl = "https://img.example/a1.jpg"),
        item("b1", "en_sports", publishedAt = 8_000L), // hidden topic
        item("c1", "de_world", publishedAt = 7_000L), // language not followed
        item("d1", "en_off", publishedAt = 6_000L), // source switched off
        item("e1", "gone", publishedAt = 5_500L), // source no longer exists
        item("f1", "el_top", publishedAt = 5_000L),
        item("g1", "en_tech", publishedAt = 4_000L),
        item("h1", "en_world", publishedAt = null), // undated: last
    )

    @Test fun allTabKeepsOnlyFollowedSourcesLanguagesAndTopics() {
        val rows = FeedSelection.headlines(items, sources, choices, TopicFilter.All, 100)
        assertEquals(listOf("a1", "f1", "g1", "h1"), rows.map { it.id })
    }

    @Test fun oneTopic() {
        val world = FeedSelection.headlines(items, sources, choices, TopicFilter.One(Category.WORLD), 100)
        assertEquals(listOf("a1", "h1"), world.map { it.id })
        val tech = FeedSelection.headlines(items, sources, choices, TopicFilter.One(Category.TECH), 100)
        assertEquals(listOf("g1"), tech.map { it.id })
    }

    @Test fun hiddenOrUnknownTopicMatchesNothing() {
        assertTrue(FeedSelection.headlines(items, sources, choices, TopicFilter.One(Category.SPORTS), 100).isEmpty())
        assertTrue(FeedSelection.headlines(items, sources, choices, TopicFilter.Unknown, 100).isEmpty())
    }

    @Test fun limitKeepsTheNewest() {
        assertEquals(listOf("a1", "f1"), FeedSelection.headlines(items, sources, choices, TopicFilter.All, 2).map { it.id })
        assertTrue(FeedSelection.headlines(items, sources, choices, TopicFilter.All, 0).isEmpty())
    }

    @Test fun rowMapping() {
        val rows = FeedSelection.headlines(items, sources, choices, TopicFilter.All, 100).associateBy { it.id }
        val a1 = rows.getValue("a1")
        assertEquals("Title a1", a1.title)
        assertEquals("Source en_world", a1.sourceName)
        assertEquals("en", a1.language)
        assertEquals(9_000L, a1.publishedAt)
        assertEquals("https://example.com/a1", a1.link)
        assertTrue(a1.hasImage)
        assertEquals(1, a1.value(FeedContract.Headlines.HAS_IMAGE))
        assertEquals("el", rows.getValue("f1").language)
        assertFalse(rows.getValue("f1").hasImage)
        assertEquals(0, rows.getValue("f1").value(FeedContract.Headlines.HAS_IMAGE))
        assertNull(rows.getValue("h1").publishedAt)
        assertNull(rows.getValue("h1").value(FeedContract.Headlines.PUBLISHED_AT))
        assertEquals(
            listOf("a1", "Title a1", "Source en_world", "en", 9_000L, "https://example.com/a1", 1),
            FeedContract.Headlines.COLUMNS.map { a1.value(it) },
        )
    }

    @Test fun topicsInTabOrderWithGaplessPositions() {
        val visible = setOf(Category.TECH, Category.TOP, Category.CULTURE, Category.WORLD)
        val rows = FeedSelection.topics(visible) { "label-${it.name.lowercase()}" }
        assertEquals(listOf("TOP", "WORLD", "TECH", "CULTURE"), rows.map { it.id })
        assertEquals(listOf(0, 1, 2, 3), rows.map { it.position })
        assertEquals("label-tech", rows[2].label)
        assertEquals(listOf("TECH", "label-tech", 2), FeedContract.Topics.COLUMNS.map { rows[2].value(it) })
        assertTrue(FeedSelection.topics(emptySet()) { it.name }.isEmpty())
    }

    @Test fun topicIdsRoundTripThroughTheTopicParameter() {
        FeedSelection.topics(Category.entries.toSet()) { it.name }.forEach { row ->
            assertEquals(TopicFilter.One(Category.valueOf(row.id)), TopicFilter.parse(row.id))
        }
    }

    @Test fun projection() {
        val all = FeedContract.Headlines.COLUMNS
        assertEquals(all, FeedSelection.projection(null, all))
        assertEquals(all, FeedSelection.projection(emptyArray(), all))
        assertEquals(listOf("title", "id"), FeedSelection.projection(arrayOf("title", "id"), all))
        val error = runCatching { FeedSelection.projection(arrayOf("id", "note"), all) }.exceptionOrNull()
        assertTrue(error is IllegalArgumentException)
    }

    @Test fun customFeedsJoinTheBuiltInSources() {
        val custom = CustomSourceEntity(
            id = "custom_abc", name = "My blog", feedUrl = "https://blog.example/feed", language = "fr",
            region = "EUROPE", addedAt = 1L, category = "TECH",
        )
        val all = FeedSelection.sourcesById(sources, listOf(custom))
        val src = all.getValue("custom_abc")
        assertEquals("My blog", src.name)
        assertEquals(NewsLanguage.FR, src.language)
        assertEquals(Category.TECH, src.category)
        assertEquals(Region.EUROPE, src.region)
        assertTrue(src.isCustom)
        assertEquals(sources.size + 1, all.size)
    }

    @Test fun articleForSaving() {
        val e = item("a1", "en_world", publishedAt = 9_000L, imageUrl = "https://img.example/a1.jpg")
        val article = FeedSelection.article(e, sources.getValue("en_world"))
        assertEquals("a1", article.id)
        assertEquals("en_world", article.sourceId)
        assertEquals("Source en_world", article.sourceName)
        assertEquals(NewsLanguage.EN, article.language)
        assertEquals(Category.WORLD, article.category)
        assertEquals("Summary a1", article.summary)
        assertEquals("https://img.example/a1.jpg", article.imageUrl)
        assertEquals(9_000L, article.publishedAt)
    }
}
