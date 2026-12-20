package com.pocketnews.app.data.feed

import com.pocketnews.app.data.model.Category
import com.pocketnews.app.data.model.NewsLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SourceCatalogTest {

    private val enFrEl = setOf(NewsLanguage.EN, NewsLanguage.FR, NewsLanguage.EL)
    private val enthusiastTopics = listOf(Category.ANDROID, Category.HARDWARE, Category.DIY, Category.SMART_HOME, Category.GAMING)

    @Test fun idsAreUnique() {
        val dupes = SourceCatalog.sources.groupBy { it.id }.filterValues { it.size > 1 }.keys
        assertTrue("duplicate ids: $dupes", dupes.isEmpty())
    }

    @Test fun feedUrlsAreUnique() {
        val dupes = SourceCatalog.sources.groupBy { it.feedUrl }.filterValues { it.size > 1 }.keys
        assertTrue("duplicate feeds: $dupes", dupes.isEmpty())
    }

    @Test fun everyNewTopicHasRecommendedEnglishSources() {
        for (topic in enthusiastTopics) {
            val on = SourceCatalog.sources.count { it.category == topic && it.language == NewsLanguage.EN && it.defaultEnabled }
            assertTrue("$topic has $on recommended English sources", on >= 2)
        }
    }

    @Test fun upToDateInstallGetsNothing() {
        assertEquals(emptySet<String>(), SourceCatalog.newlyRecommended(SourceCatalog.VERSION, enFrEl))
    }

    @Test fun version2And3InstallsGetOnlyTheNewTopicsRecommendations() {
        for (stored in 2..3) {
            val added = SourceCatalog.newlyRecommended(stored, enFrEl)
            assertTrue(added.isNotEmpty())
            assertTrue("older recommendations must not come back on", added.all { it in SourceCatalog.V4_IDS })
            // A source recommended before (and maybe turned off since) stays as it is.
            assertTrue("bbc_business" !in added && "numerama" !in added && "techgear" !in added && "ekathimerini" !in added)
            // Every topic the new version brings has something switched on for English.
            val topics = added.map { SourceCatalog.byId.getValue(it).category }.toSet()
            assertTrue(topics.containsAll(enthusiastTopics))
        }
    }

    @Test fun version2InstallOnlyGetsItsOwnLanguages() {
        val added = SourceCatalog.newlyRecommended(2, setOf(NewsLanguage.EN))
        assertTrue(added.isNotEmpty())
        assertTrue(added.all { SourceCatalog.byId.getValue(it).language == NewsLanguage.EN })
    }

    @Test fun version1InstallStillGetsEverythingRecommendedSinceVersion1() {
        val added = SourceCatalog.newlyRecommended(1, enFrEl)
        assertEquals(SourceCatalog.recommendedFor(enFrEl) - SourceCatalog.V1_IDS, added)
        assertTrue(added.containsAll(SourceCatalog.newlyRecommended(2, enFrEl)))
    }

    @Test fun everyV3IdIsInTheCatalogue() {
        val missing = SourceCatalog.V4_IDS - SourceCatalog.byId.keys
        assertTrue("unknown ids in V4_IDS: $missing", missing.isEmpty())
    }
}
