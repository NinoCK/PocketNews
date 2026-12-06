package com.pocketnews.app.pocketcards

import com.pocketnews.app.data.db.SavedStory
import kotlin.math.max
import kotlin.math.roundToInt

/** One row of the Saved stories card, before it is turned into the contract's bundles. */
data class CardLine(
    val articleId: String,
    val title: String,
    /** "Source · 3 h ago", or whichever part there is; null when neither. */
    val secondary: String?,
)

/**
 * What the Saved stories card shows, built from the newest saved stories. Pure, so it is unit
 * tested; [PocketCardsProvider] turns it into bundles. Only titles, sources and dates take part:
 * notes and the stories' text never reach this code.
 */
object SavedCard {

    /** The rows for [stories] (already newest first): at most [PocketCardsContract.MAX_LINES]. */
    fun lines(stories: List<SavedStory>, relativeTime: (Long?) -> String): List<CardLine> =
        stories.take(PocketCardsContract.MAX_LINES).map { story ->
            val secondary = listOf(story.sourceName.trim(), relativeTime(story.publishedAt))
                .filter { it.isNotEmpty() }
                .joinToString(" · ")
            CardLine(story.id, story.title.trim(), secondary.ifEmpty { null })
        }

    /** The size to scale an image of [width] x [height] to so that neither side passes [maxPx]; never enlarged. */
    fun imageSize(width: Int, height: Int, maxPx: Int = PocketCardsContract.IMAGE_MAX_PX): Pair<Int, Int> {
        val longest = max(width, height)
        if (longest <= maxPx) return width to height
        val scale = maxPx.toDouble() / longest
        return max(1, (width * scale).roundToInt()) to max(1, (height * scale).roundToInt())
    }
}

/**
 * Who may read the cards: only the phone's current home app (contract, "Who may read").
 * [homePackage] is the package of the activity that answers the HOME intent, or null when there is
 * none; the chooser (`android`) means the user has no default home app, so nobody is let in.
 */
fun isHomeApp(callingPackage: String?, homePackage: String?): Boolean =
    callingPackage != null && homePackage != null && homePackage != "android" && callingPackage == homePackage

/** What PocketNews's main screen is asked to show by the card's intents: the Saved list, and maybe one story. */
data class SavedRequest(val articleId: String?)
