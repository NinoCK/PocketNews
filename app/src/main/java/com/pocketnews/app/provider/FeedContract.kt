package com.pocketnews.app.provider

import com.pocketnews.app.data.model.Category

/**
 * The launcher feed contract, version 4 (PocketLauncher spec §6.9; described for other apps in
 * `docs/contracts/pocketnews-feed.md`). Every name and value here is part of the contract: other
 * apps keep their own copy of these strings, so changing one breaks them.
 *
 * Version 2 mirrors the Headlines screen: its tab row (All included) and what each tab shows. A
 * client asks for it with [PARAM_CONTRACT]; without it, the topics and headlines URIs answer as in
 * version 1, so version 1 clients see no change. Version 3 adds the topic picker: every topic with
 * whether it is on ([PATH_TOPIC_CHOICES]), and switching one ([METHOD_SET_TOPIC]).
 * Version 4 adds their order ([METHOD_SET_TOPIC_ORDER]) and whether they are the app's own or the
 * client's ([METHOD_SET_TOPICS_SYNCED]).
 */
object FeedContract {

    /** Reported by the `info` call: the newest version this provider speaks. Bump it only when the contract changes. */
    const val VERSION = 4

    /** The authority is the application id plus this suffix, so debug and release don't collide. */
    const val AUTHORITY_SUFFIX = ".feed"

    /**
     * Normal-level permission that guards the provider and its calls (release builds). Debug
     * builds declare and enforce [PERMISSION_READ_FEED_DEBUG] instead: Android refuses to install
     * two apps that declare the same permission with different signing keys, and debug and release
     * must install side by side. The build's own name is `BuildConfig.FEED_PERMISSION`.
     */
    const val PERMISSION_READ_FEED = "com.pocketnews.permission.READ_FEED"
    const val PERMISSION_READ_FEED_DEBUG = "com.pocketnews.debug.permission.READ_FEED"

    // ── Paths ───────────────────────────────────────────────────────────────
    const val PATH_TOPICS = "topics"
    const val PATH_HEADLINES = "headlines"
    const val PATH_THUMBNAILS = "thumbnails"

    /** Version 3: every topic, switched on or not, as the topic picker lists them. */
    const val PATH_TOPIC_CHOICES = "topic_choices"

    /** Query parameters of the headlines URI. */
    const val PARAM_TOPIC = "topic"
    const val PARAM_LIMIT = "limit"

    /**
     * Query parameter of the topics and headlines URIs: the contract version the client speaks
     * (see [parseContract]). Left out, they answer as in version 1.
     */
    const val PARAM_CONTRACT = "contract"

    /** Columns of the topics URI, in this order (the same in both versions). */
    object Topics {
        const val ID = "id"
        const val LABEL = "label"
        const val POSITION = "position"
        val COLUMNS = listOf(ID, LABEL, POSITION)

        /** Version 2: the id of the All tab's row, the first one (a value of the `topic` parameter, like the topic ids). */
        const val ALL_ID = "ALL"
    }

    /** Version 3: columns of the topic choices URI, in this order (ids and labels as in [Topics]). */
    object TopicChoices {
        /** 1 when the topic is switched on, else 0. */
        const val ENABLED = "enabled"
        val COLUMNS = listOf(Topics.ID, Topics.LABEL, Topics.POSITION, ENABLED)
    }

    /** Columns of the headlines URI, in this order. */
    object Headlines {
        const val ID = "id"
        const val TITLE = "title"
        const val SOURCE_NAME = "source_name"
        const val LANGUAGE = "language"
        const val PUBLISHED_AT = "published_at"
        const val LINK = "link"
        const val HAS_IMAGE = "has_image"
        val COLUMNS = listOf(ID, TITLE, SOURCE_NAME, LANGUAGE, PUBLISHED_AT, LINK, HAS_IMAGE)

        /** Version 2: 1 for the tab's top story (the first row, the screen's large card), else 0. */
        const val FEATURED = "featured"
        val COLUMNS_V2 = COLUMNS + FEATURED
    }

    // ── Calls ───────────────────────────────────────────────────────────────
    const val METHOD_INFO = "info"
    const val METHOD_REFRESH = "refresh"
    const val METHOD_SAVE = "save"

    /**
     * Version 3: switches a topic on or off, as the topic picker does. The topic id comes in `arg`,
     * the new state in the Boolean extra [KEY_ENABLED]. Result: [KEY_CHANGED].
     */
    const val METHOD_SET_TOPIC = "set_topic"
    const val KEY_ENABLED = "enabled"

    /** Version 4: puts the topics in the order of the ids in `arg`, comma-separated. Result: [KEY_CHANGED]. */
    const val METHOD_SET_TOPIC_ORDER = "set_topic_order"

    /**
     * Version 4: whether other apps show PocketNews's own topics ([KEY_ENABLED] true) or have a choice
     * and order of their own (false). Result: [KEY_CHANGED]; `info` says which under [KEY_TOPICS_SYNCED].
     */
    const val METHOD_SET_TOPICS_SYNCED = "set_topics_synced"
    const val KEY_TOPICS_SYNCED = "topics_synced"

    /** Result key (Boolean) of the calls that change topics: they are now as asked. */
    const val KEY_CHANGED = "changed"

    /** `info` (and `refresh`) result keys: Int, Long (epoch millis, 0 = never), Boolean. */
    const val KEY_CONTRACT_VERSION = "contract_version"
    const val KEY_LAST_REFRESHED_AT = "last_refreshed_at"
    const val KEY_REFRESHING = "refreshing"

    /** Version 2 `info` (and `refresh`) key, String: the language of PocketNews's UI and labels, `en`, `el` or `fr`. */
    const val KEY_UI_LOCALE = "ui_locale"

    /** The languages PocketNews's UI is translated into; English is the default (`values/`). */
    val UI_LANGUAGES = listOf("en", "el", "fr")

    /** `save` result key (Boolean). The id comes in `arg`, or in an extra under [KEY_ID]. */
    const val KEY_SAVED = "saved"
    const val KEY_ID = "id"

    // ── Opening an article ──────────────────────────────────────────────────
    const val ACTION_OPEN_ARTICLE = "com.pocketnews.app.action.OPEN_ARTICLE"
    const val EXTRA_ARTICLE_ID = "article_id"
    const val EXTRA_LINK = "link"

    // ── Limits ──────────────────────────────────────────────────────────────
    /** `refresh` only refreshes when the last refresh is older than this (as the app does). */
    const val REFRESH_STALE_AFTER_MS = 15 * 60 * 1000L
    const val DEFAULT_LIMIT = 100
    const val MAX_LIMIT = 500

    /** Thumbnails: shorter side at most this many pixels, longer side at most twice that (2:1). */
    const val THUMBNAIL_SIZE_PX = 256
    const val THUMBNAIL_MAX_ASPECT = 2
    /** An image that couldn't be fetched or decoded isn't tried again for this long. */
    const val THUMBNAIL_RETRY_AFTER_MS = 15 * 60 * 1000L
    const val THUMBNAIL_MIME_TYPE = "image/webp"

    fun authority(applicationId: String): String = applicationId + AUTHORITY_SUFFIX
}

/** What a provider URI points at, decided from its path segments alone. */
sealed interface FeedPath {
    data object Topics : FeedPath
    data object TopicChoices : FeedPath
    data object Headlines : FeedPath
    data class Thumbnail(val articleId: String) : FeedPath
    data object Unknown : FeedPath

    companion object {
        /** Matches decoded path segments (`Uri.getPathSegments()`, which drops empty segments). */
        fun match(segments: List<String>): FeedPath = when {
            segments.size == 1 && segments[0] == FeedContract.PATH_TOPICS -> Topics
            segments.size == 1 && segments[0] == FeedContract.PATH_TOPIC_CHOICES -> TopicChoices
            segments.size == 1 && segments[0] == FeedContract.PATH_HEADLINES -> Headlines
            segments.size == 2 && segments[0] == FeedContract.PATH_THUMBNAILS && isArticleId(segments[1]) ->
                Thumbnail(segments[1])
            else -> Unknown
        }
    }
}

/** The `topic` parameter of the headlines URI. */
sealed interface TopicFilter {
    /** No topic (or an empty one, or `all`, the All row's id): every enabled topic, as in the app's *All* tab. */
    data object All : TopicFilter
    data class One(val category: Category) : TopicFilter
    /** Not a topic PocketNews knows: matches nothing. */
    data object Unknown : TopicFilter

    companion object {
        fun parse(value: String?): TopicFilter {
            val v = value?.trim().orEmpty()
            if (v.isEmpty() || v.equals(FeedContract.Topics.ALL_ID, ignoreCase = true)) return All
            return Category.entries.firstOrNull { it.name.equals(v, ignoreCase = true) }?.let(::One) ?: Unknown
        }
    }
}

/**
 * The `contract` parameter: the version the client speaks. A whole number of 2 or more gets
 * version 2's rows (at most [FeedContract.VERSION], the newest this provider knows); left out, or
 * anything else, version 1's, so a version 1 client sees exactly what it always did.
 */
fun parseContract(value: String?): Int =
    value?.trim()?.toLongOrNull()?.takeIf { it >= 2 }?.coerceAtMost(FeedContract.VERSION.toLong())?.toInt() ?: 1

/**
 * The `limit` parameter: a positive whole number, where anything above [FeedContract.MAX_LIMIT]
 * counts as the maximum; anything else (missing, zero, negative, not a number) means the default.
 */
fun parseLimit(value: String?): Int =
    value?.trim()?.toLongOrNull()?.takeIf { it > 0 }?.coerceAtMost(FeedContract.MAX_LIMIT.toLong())?.toInt()
        ?: FeedContract.DEFAULT_LIMIT

/**
 * Article ids are lowercase hex (a SHA-256 prefix of the link). Checking the shape keeps ids that
 * arrive from other apps from naming anything but a cached thumbnail file.
 */
fun isArticleId(value: String?): Boolean =
    value != null && value.length in 1..64 && value.all { it in '0'..'9' || it in 'a'..'f' }

/** The trimmed link when it is a plain http(s) web address, else null: only those are opened for other apps. */
fun webLinkOrNull(value: String?): String? {
    val v = value?.trim() ?: return null
    val rest = when {
        v.startsWith("https://", ignoreCase = true) -> v.substring("https://".length)
        v.startsWith("http://", ignoreCase = true) -> v.substring("http://".length)
        else -> return null
    }
    return v.takeIf { rest.isNotEmpty() && rest[0] != '/' && v.none(Char::isWhitespace) }
}

/**
 * The link `ReaderActivity` may open in Custom Tabs when [articleId] isn't cached: only a web link
 * whose own article id is [articleId]. An app can't make PocketNews open some other address, and
 * pairing a probed id with a link of its choosing tells it nothing.
 */
fun fallbackLink(articleId: String?, link: String?, idOf: (String) -> String): String? {
    if (articleId == null) return null
    return webLinkOrNull(link)?.takeIf { idOf(it) == articleId }
}
