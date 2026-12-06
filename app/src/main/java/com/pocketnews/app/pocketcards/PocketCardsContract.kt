package com.pocketnews.app.pocketcards

/**
 * The Pocket cards contract, version 1 (`docs/contracts/pocket-cards.md`): PocketNews offers one
 * card, [CARD_SAVED], to the phone's home app. Every name and value here is part of the contract:
 * PocketLauncher keeps its own copy of these strings, so changing one breaks it.
 */
object PocketCardsContract {

    /** Reported in every reply, and what a client asks for in the `version` extra. */
    const val VERSION = 1

    /** The authority is the application id plus this suffix, so debug and release don't collide. */
    const val AUTHORITY_SUFFIX = ".pocketcards"

    /** The action of the provider's intent filter: how a launcher finds the apps that offer cards. */
    const val ACTION_POCKET_CARDS = "io.github.ninock.pocket.action.POCKET_CARDS"

    /** Path of the URI whose change notices tell the launcher to ask for the cards again. */
    const val PATH_CARDS = "cards"

    const val METHOD_CARDS = "cards"

    // Keys of the reply, a card, a line and an action.
    const val KEY_VERSION = "version"
    const val KEY_CARDS = "cards"
    const val KEY_ID = "id"
    const val KEY_TITLE = "title"
    const val KEY_INTENT = "intent"
    const val KEY_LINES = "lines"
    const val KEY_ACTIONS = "actions"
    const val KEY_EMPTY = "empty"
    const val KEY_TEXT = "text"
    const val KEY_SECONDARY = "secondary"
    const val KEY_IMAGE = "image"
    const val KEY_LABEL = "label"

    /** The one card of version 1: the newest saved stories. */
    const val CARD_SAVED = "saved"

    /** The most lines a card may have. */
    const val MAX_LINES = 5

    /** The longest side of a line's thumbnail, in pixels. */
    const val IMAGE_MAX_PX = 256

    /**
     * What the card's intents ask PocketNews's main screen to do: show the Saved list, and with
     * [EXTRA_ARTICLE_ID] open that saved story in the reader. Not part of the contract: the
     * intents are PocketNews's own, explicit and immutable.
     */
    const val ACTION_OPEN_SAVED = "com.pocketnews.app.action.OPEN_SAVED"
    const val EXTRA_ARTICLE_ID = "article_id"

    /** The authority for an application id: `com.pocketnews.app.pocketcards`. */
    fun authority(applicationId: String): String = applicationId + AUTHORITY_SUFFIX

    // Request codes of the card's PendingIntents: distinct per card, line and action, as the
    // contract asks (intents that differ only in extras would otherwise be the same one).
    const val REQUEST_HEADER = 0
    const val REQUEST_OPEN_SAVED = 1
    const val REQUEST_LINE_BASE = 10
}
