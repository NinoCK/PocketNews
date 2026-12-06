package com.pocketnews.app.pocketcards

import com.pocketnews.app.data.db.SavedStory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SavedCardTest {

    private fun story(n: Int, source: String = "Source $n", publishedAt: Long? = n * 1000L) =
        SavedStory(id = "%024x".format(n), sourceName = source, title = " Title $n ", publishedAt = publishedAt, savedAt = n.toLong())

    private val time: (Long?) -> String = { if (it == null) "" else "${it / 1000} h ago" }

    /** These strings are what PocketLauncher uses (pocket-cards contract v1); a rename here breaks it. */
    @Test fun namesMatchTheContract() {
        assertEquals(1, PocketCardsContract.VERSION)
        assertEquals("io.github.ninock.pocket.action.POCKET_CARDS", PocketCardsContract.ACTION_POCKET_CARDS)
        assertEquals("com.pocketnews.app.pocketcards", PocketCardsContract.authority("com.pocketnews.app"))
        assertEquals("com.pocketnews.app.debug.pocketcards", PocketCardsContract.authority("com.pocketnews.app.debug"))
        assertEquals("cards", PocketCardsContract.METHOD_CARDS)
        assertEquals("cards", PocketCardsContract.PATH_CARDS)
        assertEquals("saved", PocketCardsContract.CARD_SAVED)
        assertEquals(
            listOf("version", "cards", "id", "title", "intent", "lines", "actions", "empty", "text", "secondary", "image", "label"),
            listOf(
                PocketCardsContract.KEY_VERSION, PocketCardsContract.KEY_CARDS, PocketCardsContract.KEY_ID,
                PocketCardsContract.KEY_TITLE, PocketCardsContract.KEY_INTENT, PocketCardsContract.KEY_LINES,
                PocketCardsContract.KEY_ACTIONS, PocketCardsContract.KEY_EMPTY, PocketCardsContract.KEY_TEXT,
                PocketCardsContract.KEY_SECONDARY, PocketCardsContract.KEY_IMAGE, PocketCardsContract.KEY_LABEL,
            ),
        )
    }

    @Test fun noStoriesMakeNoLines() {
        assertTrue(SavedCard.lines(emptyList(), time).isEmpty())
    }

    @Test fun aLineHasTheTitleAndTheSourceWithItsTime() {
        val line = SavedCard.lines(listOf(story(3)), time).single()
        assertEquals("%024x".format(3), line.articleId)
        assertEquals("Title 3", line.title)
        assertEquals("Source 3 · 3 h ago", line.secondary)
    }

    @Test fun anUndatedStoryShowsOnlyItsSource() {
        assertEquals("Source 1", SavedCard.lines(listOf(story(1, publishedAt = null)), time).single().secondary)
    }

    @Test fun aStoryWithoutSourceOrDateHasNoSecondLine() {
        assertNull(SavedCard.lines(listOf(story(1, source = " ", publishedAt = null)), time).single().secondary)
    }

    @Test fun atMostFiveLinesInTheGivenOrder() {
        val lines = SavedCard.lines((1..8).map { story(it) }, time)
        assertEquals(PocketCardsContract.MAX_LINES, lines.size)
        assertEquals(listOf("Title 1", "Title 2", "Title 3", "Title 4", "Title 5"), lines.map { it.title })
    }

    @Test fun onlyTheHomeAppMayRead() {
        assertTrue(isHomeApp("io.github.ninock.pocketlauncher", "io.github.ninock.pocketlauncher"))
        assertFalse(isHomeApp("com.example.other", "io.github.ninock.pocketlauncher"))
    }

    @Test fun nobodyMayReadWithoutAKnownCallerOrHome() {
        assertFalse(isHomeApp(null, "io.github.ninock.pocketlauncher"))
        assertFalse(isHomeApp("io.github.ninock.pocketlauncher", null))
        assertFalse(isHomeApp(null, null))
    }

    @Test fun theChooserIsNoHomeApp() {
        assertFalse(isHomeApp("android", "android"))
    }

    @Test fun imagesAreScaledDownToTheLimitAndNeverUp() {
        assertEquals(256 to 128, SavedCard.imageSize(512, 256))
        assertEquals(128 to 256, SavedCard.imageSize(256, 512))
        assertEquals(256 to 1, SavedCard.imageSize(5000, 3))
        assertEquals(200 to 100, SavedCard.imageSize(200, 100))
        assertEquals(256 to 256, SavedCard.imageSize(256, 256))
    }
}
