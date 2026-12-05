package com.pocketnews.app.provider

import com.pocketnews.app.BuildConfig
import com.pocketnews.app.data.NewsRepository
import com.pocketnews.app.data.model.Category
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FeedContractTest {

    /** These strings are what PocketLauncher uses (spec §6.9); a rename here breaks it. */
    @Test fun namesMatchTheSpec() {
        assertEquals(4, FeedContract.VERSION)
        assertEquals("com.pocketnews.permission.READ_FEED", FeedContract.PERMISSION_READ_FEED)
        assertEquals("com.pocketnews.debug.permission.READ_FEED", FeedContract.PERMISSION_READ_FEED_DEBUG)
        assertEquals("com.pocketnews.app.feed", FeedContract.authority("com.pocketnews.app"))
        assertEquals("com.pocketnews.app.debug.feed", FeedContract.authority("com.pocketnews.app.debug"))
        assertEquals(listOf("id", "label", "position"), FeedContract.Topics.COLUMNS)
        assertEquals(
            listOf("id", "title", "source_name", "language", "published_at", "link", "has_image"),
            FeedContract.Headlines.COLUMNS,
        )
        assertEquals("topic", FeedContract.PARAM_TOPIC)
        assertEquals("limit", FeedContract.PARAM_LIMIT)
        assertEquals("info", FeedContract.METHOD_INFO)
        assertEquals("refresh", FeedContract.METHOD_REFRESH)
        assertEquals("save", FeedContract.METHOD_SAVE)
        assertEquals("contract_version", FeedContract.KEY_CONTRACT_VERSION)
        assertEquals("last_refreshed_at", FeedContract.KEY_LAST_REFRESHED_AT)
        assertEquals("refreshing", FeedContract.KEY_REFRESHING)
        assertEquals("com.pocketnews.app.action.OPEN_ARTICLE", FeedContract.ACTION_OPEN_ARTICLE)
        assertEquals("article_id", FeedContract.EXTRA_ARTICLE_ID)
        assertEquals("link", FeedContract.EXTRA_LINK)
        assertEquals(15 * 60 * 1000L, FeedContract.REFRESH_STALE_AFTER_MS)
    }

    /** Version 2's additions: a version 1 client never meets them unless it asks with `contract`. */
    @Test fun versionTwoNames() {
        assertEquals("contract", FeedContract.PARAM_CONTRACT)
        assertEquals("ALL", FeedContract.Topics.ALL_ID)
        assertEquals("featured", FeedContract.Headlines.FEATURED)
        assertEquals(FeedContract.Headlines.COLUMNS + "featured", FeedContract.Headlines.COLUMNS_V2)
        assertEquals("ui_locale", FeedContract.KEY_UI_LOCALE)
        assertEquals(listOf("en", "el", "fr"), FeedContract.UI_LANGUAGES)
    }

    /** Version 3's additions: the topic picker. */
    @Test fun versionThreeNames() {
        assertEquals("topic_choices", FeedContract.PATH_TOPIC_CHOICES)
        assertEquals(listOf("id", "label", "position", "enabled"), FeedContract.TopicChoices.COLUMNS)
        assertEquals("set_topic", FeedContract.METHOD_SET_TOPIC)
        assertEquals("enabled", FeedContract.KEY_ENABLED)
        assertEquals("changed", FeedContract.KEY_CHANGED)
        assertEquals(FeedPath.TopicChoices, FeedPath.match(listOf("topic_choices")))
    }

    /** Version 4's additions: the topics' order, and syncing them. */
    @Test fun versionFourNames() {
        assertEquals("set_topic_order", FeedContract.METHOD_SET_TOPIC_ORDER)
        assertEquals("set_topics_synced", FeedContract.METHOD_SET_TOPICS_SYNCED)
        assertEquals("topics_synced", FeedContract.KEY_TOPICS_SYNCED)
    }

    @Test fun contractParameter() {
        // Left out, or anything but a whole number from 2 up: version 1, as before.
        assertEquals(1, parseContract(null))
        assertEquals(1, parseContract(""))
        assertEquals(1, parseContract("1"))
        assertEquals(1, parseContract("0"))
        assertEquals(1, parseContract("-2"))
        assertEquals(1, parseContract("two"))
        assertEquals(1, parseContract("2.0"))
        assertEquals(2, parseContract("2"))
        assertEquals(2, parseContract(" 2 "))
        // A newer client gets the newest this provider knows.
        assertEquals(FeedContract.VERSION, parseContract("5"))
        assertEquals(FeedContract.VERSION, parseContract("99999999999"))
    }

    /** Version 2's All row asks for the All tab through the same `topic` parameter. */
    @Test fun theAllRowIdIsTheAllTopic() {
        assertEquals(TopicFilter.All, TopicFilter.parse(FeedContract.Topics.ALL_ID))
        assertEquals(TopicFilter.All, TopicFilter.parse("All"))
    }

    /** The provider's call() check and the manifest use the build's own name (debug has its own). */
    @Test fun eachBuildEnforcesItsOwnPermissionName() {
        val expected = if (BuildConfig.DEBUG) FeedContract.PERMISSION_READ_FEED_DEBUG else FeedContract.PERMISSION_READ_FEED
        assertEquals(expected, BuildConfig.FEED_PERMISSION)
    }

    @Test fun matchesTheThreePaths() {
        assertEquals(FeedPath.Topics, FeedPath.match(listOf("topics")))
        assertEquals(FeedPath.Headlines, FeedPath.match(listOf("headlines")))
        assertEquals(FeedPath.Thumbnail("0123abcdef0123abcdef0123"), FeedPath.match(listOf("thumbnails", "0123abcdef0123abcdef0123")))
    }

    @Test fun rejectsOtherPaths() {
        assertEquals(FeedPath.Unknown, FeedPath.match(emptyList()))
        assertEquals(FeedPath.Unknown, FeedPath.match(listOf("saved")))
        assertEquals(FeedPath.Unknown, FeedPath.match(listOf("notes")))
        assertEquals(FeedPath.Unknown, FeedPath.match(listOf("Topics")))
        assertEquals(FeedPath.Unknown, FeedPath.match(listOf("topics", "extra")))
        assertEquals(FeedPath.Unknown, FeedPath.match(listOf("headlines", "abc")))
        assertEquals(FeedPath.Unknown, FeedPath.match(listOf("thumbnails")))
        assertEquals(FeedPath.Unknown, FeedPath.match(listOf("thumbnails", "abc", "def")))
    }

    @Test fun thumbnailIdsCannotEscapeTheCache() {
        // Uri.getPathSegments() decodes %2F, so a segment can contain slashes and dots.
        assertEquals(FeedPath.Unknown, FeedPath.match(listOf("thumbnails", "../../databases/pocketnews.db")))
        assertEquals(FeedPath.Unknown, FeedPath.match(listOf("thumbnails", "..")))
        assertEquals(FeedPath.Unknown, FeedPath.match(listOf("thumbnails", "ABCDEF")))
        assertEquals(FeedPath.Unknown, FeedPath.match(listOf("thumbnails", "abc.webp")))
        assertEquals(FeedPath.Unknown, FeedPath.match(listOf("thumbnails", "a".repeat(65))))
    }

    @Test fun articleIdShape() {
        assertTrue(isArticleId("0123456789abcdef01234567"))
        assertTrue(isArticleId("a"))
        assertFalse(isArticleId(null))
        assertFalse(isArticleId(""))
        assertFalse(isArticleId("0123456789ABCDEF"))
        assertFalse(isArticleId("abc/def"))
        assertFalse(isArticleId("abc def"))
    }

    @Test fun topicParameter() {
        assertEquals(TopicFilter.All, TopicFilter.parse(null))
        assertEquals(TopicFilter.All, TopicFilter.parse(""))
        assertEquals(TopicFilter.All, TopicFilter.parse("  "))
        assertEquals(TopicFilter.All, TopicFilter.parse("all"))
        assertEquals(TopicFilter.One(Category.WORLD), TopicFilter.parse("WORLD"))
        assertEquals(TopicFilter.One(Category.TECH), TopicFilter.parse("tech"))
        assertEquals(TopicFilter.One(Category.TOP), TopicFilter.parse(" TOP "))
        assertEquals(TopicFilter.Unknown, TopicFilter.parse("weather"))
    }

    @Test fun limitParameter() {
        assertEquals(FeedContract.DEFAULT_LIMIT, parseLimit(null))
        assertEquals(FeedContract.DEFAULT_LIMIT, parseLimit(""))
        assertEquals(FeedContract.DEFAULT_LIMIT, parseLimit("abc"))
        assertEquals(FeedContract.DEFAULT_LIMIT, parseLimit("0"))
        assertEquals(FeedContract.DEFAULT_LIMIT, parseLimit("-5"))
        assertEquals(1, parseLimit("1"))
        assertEquals(30, parseLimit(" 30 "))
        assertEquals(FeedContract.MAX_LIMIT, parseLimit("500"))
        assertEquals(FeedContract.MAX_LIMIT, parseLimit("501"))
        assertEquals(FeedContract.MAX_LIMIT, parseLimit("100000"))
        // Too big for an int is still just "over 500"; too big for a long isn't a number.
        assertEquals(FeedContract.MAX_LIMIT, parseLimit("99999999999"))
        assertEquals(FeedContract.MAX_LIMIT, parseLimit(Long.MAX_VALUE.toString()))
        assertEquals(FeedContract.DEFAULT_LIMIT, parseLimit("99999999999999999999"))
        assertEquals(FeedContract.DEFAULT_LIMIT, parseLimit("-99999999999"))
        assertEquals(FeedContract.DEFAULT_LIMIT, parseLimit("12.5"))
    }

    @Test fun onlyWebLinksAreOpened() {
        assertEquals("https://example.com/a", webLinkOrNull("https://example.com/a"))
        assertEquals("http://example.com", webLinkOrNull("  http://example.com "))
        assertEquals("HTTPS://EXAMPLE.COM", webLinkOrNull("HTTPS://EXAMPLE.COM"))
        assertNull(webLinkOrNull(null))
        assertNull(webLinkOrNull(""))
        assertNull(webLinkOrNull("https://"))
        assertNull(webLinkOrNull("https:///etc/passwd"))
        assertNull(webLinkOrNull("javascript:alert(1)"))
        assertNull(webLinkOrNull("intent://x#Intent;end"))
        assertNull(webLinkOrNull("file:///sdcard/a.html"))
        assertNull(webLinkOrNull("content://com.pocketnews.app.feed/topics"))
        assertNull(webLinkOrNull("https://example.com/a b"))
    }

    @Test fun readerOpensOnlyTheArticlesOwnLink() {
        val link = "https://example.com/news/story-1"
        val id = NewsRepository.articleId(link)
        assertEquals(link, fallbackLink(id, link) { NewsRepository.articleId(it) })
        assertEquals(link, fallbackLink(id, "  $link ") { NewsRepository.articleId(it) })
        // The same story with tracking parameters has the same id.
        assertEquals("$link?utm_source=x", fallbackLink(id, "$link?utm_source=x") { NewsRepository.articleId(it) })
        assertNull(fallbackLink(id, "https://example.com/news/other") { NewsRepository.articleId(it) })
        assertNull(fallbackLink(null, link) { NewsRepository.articleId(it) })
        assertNull(fallbackLink(id, null) { NewsRepository.articleId(it) })
        assertNull(fallbackLink(NewsRepository.articleId("javascript:alert(1)"), "javascript:alert(1)") { NewsRepository.articleId(it) })
    }
}
