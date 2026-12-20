package com.pocketnews.app.data.feed

import com.pocketnews.app.data.model.Category
import com.pocketnews.app.data.model.NewsLanguage
import com.pocketnews.app.data.model.NewsLanguage.EL
import com.pocketnews.app.data.model.NewsLanguage.EN
import com.pocketnews.app.data.model.NewsLanguage.FR
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SourceCatalogTest {

    private val enFrEl = setOf(EN, FR, EL)
    private val enthusiastTopics = listOf(Category.ANDROID, Category.HARDWARE, Category.DIY, Category.SMART_HOME, Category.GAMING)
    private fun topicOf(id: String) = SourceCatalog.byId.getValue(id).category
    private fun languageOf(id: String) = SourceCatalog.byId.getValue(id).language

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
            val on = SourceCatalog.sources.count { it.category == topic && it.language == EN && it.defaultEnabled }
            assertTrue("$topic has $on recommended English sources", on >= 2)
        }
    }

    @Test fun aGreekOnlyReaderIsRecommendedTheFiveTopicsInEnglishToo() {
        val greek = SourceCatalog.recommendedFor(setOf(EL))
        for (topic in enthusiastTopics) {
            val n = greek.count { topicOf(it) == topic }
            assertTrue("$topic has $n recommended sources for a Greek reader", n >= 2)
        }
        assertTrue("ign" in greek && "homeassistant" in greek && "hackaday" in greek)
        // English stays out of every other topic.
        assertTrue(greek.none { languageOf(it) == EN && topicOf(it) !in enthusiastTopics })
        assertTrue(greek.none { languageOf(it) == FR })
    }

    @Test fun upToDateInstallGetsNothing() {
        assertEquals(emptySet<String>(), SourceCatalog.newlyRecommended(SourceCatalog.VERSION, enFrEl))
    }

    @Test fun version2And3InstallsGetOnlyTheNewTopicsRecommendations() {
        for (stored in 2..3) {
            val added = SourceCatalog.newlyRecommended(stored, enFrEl)
            assertTrue(added.isNotEmpty())
            assertTrue("older recommendations must not come back on", added.all { it in SourceCatalog.V4_IDS || it in SourceCatalog.V5_IDS })
            // A source recommended before (and maybe turned off since) stays as it is.
            assertTrue("bbc_business" !in added && "numerama" !in added && "techgear" !in added && "ekathimerini" !in added)
            // Every topic the new version brings has something switched on for English.
            val topics = added.map(::topicOf).toSet()
            assertTrue(topics.containsAll(enthusiastTopics))
        }
    }

    @Test fun version2InstallGetsItsLanguagesPlusTheFiveTopicsInEnglish() {
        val english = SourceCatalog.newlyRecommended(2, setOf(EN))
        assertTrue(english.isNotEmpty() && english.all { languageOf(it) == EN })
        val french = SourceCatalog.newlyRecommended(2, setOf(FR))
        assertTrue("ign" in french && "frandroid" in french)
        assertTrue(french.all { languageOf(it) == FR || (languageOf(it) == EN && topicOf(it) in enthusiastTopics) })
    }

    @Test fun version4GreekOnlyInstallGetsTheFiveTopicsEnglishPicks() {
        val added = SourceCatalog.newlyRecommended(4, setOf(EL))
        assertTrue("ign" in added && "androidauthority" in added && "homeassistant" in added && "tomshardware" in added)
        // What a Greek reader already had recommended stays as they set it.
        assertTrue("gazzetta_gr" !in added && "techgear" !in added && "ragequit" !in added)
        assertTrue(added.all { it in SourceCatalog.recommendedFor(setOf(EL)) })
    }

    @Test fun version4EnglishInstallDoesNotGetItsVersion4PicksAgain() {
        val added = SourceCatalog.newlyRecommended(4, setOf(EN))
        assertTrue("ign" !in added && "androidauthority" !in added && "homeassistant" !in added)
        assertTrue(added.all { it in SourceCatalog.V5_IDS })
    }

    @Test fun version1InstallStillGetsEverythingRecommendedSinceVersion1() {
        val added = SourceCatalog.newlyRecommended(1, enFrEl)
        assertEquals(SourceCatalog.recommendedFor(enFrEl) - SourceCatalog.V1_IDS, added)
        assertTrue(added.containsAll(SourceCatalog.newlyRecommended(2, enFrEl)))
    }

    @Test fun everyVersionIdIsInTheCatalogue() {
        val missing = (SourceCatalog.V4_IDS + SourceCatalog.V5_IDS) - SourceCatalog.byId.keys
        assertTrue("unknown ids: $missing", missing.isEmpty())
        assertTrue(SourceCatalog.V5_IDS.isNotEmpty())
    }
}
