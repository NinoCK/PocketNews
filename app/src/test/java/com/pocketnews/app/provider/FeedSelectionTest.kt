package com.pocketnews.app.provider

import com.pocketnews.app.data.db.CustomSourceEntity
import com.pocketnews.app.data.db.FeedItemEntity
import com.pocketnews.app.data.model.Category
import com.pocketnews.app.data.model.NewsLanguage
import com.pocketnews.app.data.model.NewsSource
import com.pocketnews.app.data.model.Region
import com.pocketnews.app.data.model.TopicTabs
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

    /** Version 3: the topic picker lists every topic, hidden ones too, in the app's order. */
    @Test fun topicChoicesListEveryTopicWithItsState() {
        val rows = FeedSelection.topicChoices(TopicTabs(hidden = Category.entries.toSet() - Category.TOP - Category.TECH)) { it.name.lowercase() }
        assertEquals(Category.entries.map { it.name }, rows.map { it.value("id") })
        assertEquals(Category.entries.indices.toList(), rows.map { it.value("position") })
        assertEquals("tech", rows.first { it.topic.id == "TECH" }.value("label"))
        assertEquals(listOf("TOP", "TECH"), rows.filter { it.value("enabled") == 1 }.map { it.topic.id })
        assertEquals(Category.entries.size - 2, rows.count { it.value("enabled") == 0 })
    }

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
        val visible = listOf(Category.TOP, Category.WORLD, Category.TECH, Category.CULTURE)
        val rows = FeedSelection.topics(visible) { "label-${it.name.lowercase()}" }
        assertEquals(listOf("TOP", "WORLD", "TECH", "CULTURE"), rows.map { it.id })
        assertEquals(listOf(0, 1, 2, 3), rows.map { it.position })
        assertEquals("label-tech", rows[2].label)
        assertEquals(listOf("TECH", "label-tech", 2), FeedContract.Topics.COLUMNS.map { rows[2].value(it) })
        assertTrue(FeedSelection.topics(emptyList()) { it.name }.isEmpty())
    }

    @Test fun topicTabsKeepTheUsersOrder() {
        val tabs = TopicTabs.of("TECH,gone,TOP", setOf("WORLD", "gone"))
        assertEquals(Category.entries.toSet(), tabs.order.toSet())
        assertEquals(listOf(Category.TECH, Category.TOP, Category.WORLD), tabs.order.take(3))
        assertEquals(listOf(Category.TECH, Category.TOP, Category.POLITICS), tabs.visible.take(3))
        assertEquals("nothing stored: the app's own order", TopicTabs(), TopicTabs.of(null, null))
        assertEquals(Category.WORLD, tabs.with(Category.WORLD, true).visible[2])
        assertEquals(Category.CULTURE, tabs.ordered(listOf(Category.CULTURE)).order.first())
        assertEquals(listOf("TECH", "TOP"), FeedSelection.topicChoices(tabs) { it.name }.take(2).map { it.topic.id })
    }

    @Test fun topicIdsRoundTripThroughTheTopicParameter() {
        FeedSelection.topics(Category.entries) { it.name }.forEach { row ->
            assertEquals(TopicFilter.One(Category.valueOf(row.id)), TopicFilter.parse(row.id))
        }
    }

    // ── Version 2: the Headlines screen's tabs and what each shows ─────────────

    @Test fun tabsStartWithAllThenTheTopicsInTabOrder() {
        val visible = listOf(Category.TOP, Category.WORLD, Category.TECH, Category.CULTURE)
        val rows = FeedSelection.tabs(visible, "Όλα") { "label-${it.name.lowercase()}" }
        assertEquals(listOf("ALL", "TOP", "WORLD", "TECH", "CULTURE"), rows.map { it.id })
        assertEquals(listOf(0, 1, 2, 3, 4), rows.map { it.position })
        assertEquals(listOf("Όλα", "label-top", "label-world", "label-tech", "label-culture"), rows.map { it.label })
        assertEquals(listOf("ALL", "Όλα", 0), FeedContract.Topics.COLUMNS.map { rows[0].value(it) })
        // Every topic hidden: the screen still has its All tab.
        assertEquals(listOf(TopicRow("ALL", "All", 0)), FeedSelection.tabs(emptyList(), "All") { it.name })
    }

    @Test fun tabIdsRoundTripThroughTheTopicParameter() {
        val rows = FeedSelection.tabs(Category.entries, "All") { it.name }
        assertEquals(TopicFilter.All, TopicFilter.parse(rows.first().id))
        rows.drop(1).forEach { row -> assertEquals(TopicFilter.One(Category.valueOf(row.id)), TopicFilter.parse(row.id)) }
    }

    @Test fun tabsFollowTheScreensLanguageFilter_version1DoesNot() {
        val greek = choices.copy(language = NewsLanguage.EL)
        assertEquals(listOf("f1"), FeedSelection.tabHeadlines(items, sources, greek, TopicFilter.All, 100).map { it.id })
        assertTrue(FeedSelection.tabHeadlines(items, sources, greek, TopicFilter.One(Category.WORLD), 100).isEmpty())
        val english = choices.copy(language = NewsLanguage.EN)
        assertEquals(listOf("a1", "g1", "h1"), FeedSelection.tabHeadlines(items, sources, english, TopicFilter.All, 100).map { it.id })
        // Version 1 is the All tab of every followed language, whatever the screen is filtered to.
        assertEquals(listOf("a1", "f1", "g1", "h1"), FeedSelection.headlines(items, sources, greek, TopicFilter.All, 100).map { it.id })
    }

    @Test fun tabsWithoutALanguageFilterMatchVersion1sRows() {
        val v2 = FeedSelection.tabHeadlines(items, sources, choices, TopicFilter.All, 100)
        assertEquals(listOf("a1", "f1", "g1", "h1"), v2.map { it.id })
        assertEquals(listOf(true, false, false, false), v2.map { it.featured })
        assertTrue(FeedSelection.tabHeadlines(items, sources, choices, TopicFilter.One(Category.SPORTS), 100).isEmpty())
        assertTrue(FeedSelection.tabHeadlines(items, sources, choices, TopicFilter.Unknown, 100).isEmpty())
        assertTrue(FeedSelection.tabHeadlines(items, sources, choices, TopicFilter.All, 0).isEmpty())
        assertTrue(FeedSelection.headlines(items, sources, choices, TopicFilter.All, 100).none { it.featured })
    }

    @Test fun theTopStoryComesFirst() {
        // Newest first, as FeedDao.observeAll() returns them; the newest stories have no image.
        val stories = listOf(
            item("x1", "en_world", publishedAt = 9_000L),
            item("x2", "en_tech", publishedAt = 8_000L),
            item("x3", "en_world", publishedAt = 7_000L, imageUrl = "https://img.example/x3.jpg"),
            item("x4", "en_world", publishedAt = 6_000L, imageUrl = "https://img.example/x4.jpg"),
        )
        val all = FeedSelection.tabHeadlines(stories, sources, choices, TopicFilter.All, 100)
        assertEquals(listOf("x3", "x1", "x2", "x4"), all.map { it.id })
        assertEquals(listOf(true, false, false, false), all.map { it.featured })
        // The limit counts the top story, which is found even past it.
        assertEquals(listOf("x3", "x1"), FeedSelection.tabHeadlines(stories, sources, choices, TopicFilter.All, 2).map { it.id })
        assertEquals(listOf("x3"), FeedSelection.tabHeadlines(stories, sources, choices, TopicFilter.All, 1).map { it.id })
        // A tab without any image has no top story: newest first.
        val tech = FeedSelection.tabHeadlines(stories, sources, choices, TopicFilter.One(Category.TECH), 100)
        assertEquals(listOf("x2"), tech.map { it.id })
        assertFalse(tech.single().featured)
        // Version 1 keeps the plain order.
        assertEquals(listOf("x1", "x2", "x3", "x4"), FeedSelection.headlines(stories, sources, choices, TopicFilter.All, 100).map { it.id })
    }

    @Test fun featuredColumn() {
        val rows = FeedSelection.tabHeadlines(items, sources, choices, TopicFilter.All, 100)
        assertEquals(1, rows[0].value(FeedContract.Headlines.FEATURED))
        assertEquals(0, rows[1].value(FeedContract.Headlines.FEATURED))
        assertEquals(
            listOf("a1", "Title a1", "Source en_world", "en", 9_000L, "https://example.com/a1", 1, 1),
            FeedContract.Headlines.COLUMNS_V2.map { rows[0].value(it) },
        )
        // Version 1 projections can't ask for it.
        val error = runCatching { FeedSelection.projection(arrayOf("featured"), FeedContract.Headlines.COLUMNS) }.exceptionOrNull()
        assertTrue(error is IllegalArgumentException)
        assertEquals(listOf("featured", "id"), FeedSelection.projection(arrayOf("featured", "id"), FeedContract.Headlines.COLUMNS_V2))
    }

    @Test fun theLanguageFilterIsTheScreensRememberedChoice() {
        val followed = setOf(NewsLanguage.EN, NewsLanguage.EL)
        assertNull(FeedSelection.languageFilter("all", followed))
        assertEquals(NewsLanguage.EL, FeedSelection.languageFilter("el", followed))
        // No longer followed: the screen shows all languages.
        assertNull(FeedSelection.languageFilter("de", followed))
        // As NewsLanguage.fromCode reads it, an unknown code is English.
        assertEquals(NewsLanguage.EN, FeedSelection.languageFilter("xx", followed))
        assertNull(FeedSelection.languageFilter("xx", setOf(NewsLanguage.FR)))
        // One language followed: there are no language chips, so no filter (the five topics' English stays).
        assertNull(FeedSelection.languageFilter("el", setOf(NewsLanguage.EL)))
    }

    @Test fun uiLanguageIsTheFirstTranslatedLocale() {
        assertEquals("el", FeedSelection.uiLanguage("el"))
        assertEquals("el", FeedSelection.uiLanguage("el-GR"))
        assertEquals("fr", FeedSelection.uiLanguage("de-DE,fr-FR"))
        assertEquals("fr", FeedSelection.uiLanguage("FR-ca"))
        assertEquals("en", FeedSelection.uiLanguage("en-US,el-GR"))
        // Nothing PocketNews is translated into: its default, English.
        assertEquals("en", FeedSelection.uiLanguage("de-DE"))
        assertEquals("en", FeedSelection.uiLanguage(""))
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
