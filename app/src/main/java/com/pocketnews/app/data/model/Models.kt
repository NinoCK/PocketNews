package com.pocketnews.app.data.model

import androidx.annotation.StringRes
import com.pocketnews.app.R

/**
 * Languages that news sources can be in. Each source has exactly one language; the user picks
 * which languages they follow ("My languages") and only sources in those languages are shown.
 */
enum class NewsLanguage(val code: String, val nativeName: String, val shortLabel: String) {
    EL("el", "Ελληνικά", "ΕΛ"),
    EN("en", "English", "EN"),
    FR("fr", "Français", "FR"),
    ES("es", "Español", "ES"),
    DE("de", "Deutsch", "DE"),
    IT("it", "Italiano", "IT"),
    PT("pt", "Português", "PT"),
    NL("nl", "Nederlands", "NL"),
    PL("pl", "Polski", "PL"),
    RU("ru", "Русский", "RU"),
    UK("uk", "Українська", "UK"),
    TR("tr", "Türkçe", "TR"),
    AR("ar", "العربية", "AR"),
    FA("fa", "فارسی", "FA"),
    HE("he", "עברית", "HE"),
    HI("hi", "हिन्दी", "HI"),
    ZH("zh", "中文", "ZH"),
    JA("ja", "日本語", "JA"),
    KO("ko", "한국어", "KO");

    /** The language's name in the app's current UI language (e.g. "Γερμανικά"). */
    fun localizedName(): String =
        java.util.Locale.forLanguageTag(code).getDisplayLanguage(java.util.Locale.getDefault())
            .replaceFirstChar { it.titlecase(java.util.Locale.getDefault()) }

    companion object {
        /** What versions before 1.2.1 followed by default; only used to keep existing installs unchanged. */
        val LEGACY_DEFAULT: Set<NewsLanguage> = setOf(EL, EN, FR)

        fun fromCode(code: String?): NewsLanguage = entries.firstOrNull { it.code == code } ?: EN

        /**
         * Languages to follow on a fresh install: the device's own languages (in the order the user
         * set them) plus English, so international outlets are always there.
         */
        fun forDevice(languageCodes: List<String>): Set<NewsLanguage> {
            val normalized = languageCodes.map { code ->
                when (code.lowercase()) {
                    "iw" -> "he" // legacy Java code for Hebrew
                    else -> code.lowercase()
                }
            }
            val matched = normalized.mapNotNull { c -> entries.firstOrNull { it.code == c } }
            return (matched + EN).toCollection(LinkedHashSet())
        }
    }
}

/** Sections of the news, shown as tabs on the Headlines screen. */
enum class Category(@StringRes val label: Int) {
    TOP(R.string.cat_top),
    WORLD(R.string.cat_world),
    POLITICS(R.string.cat_politics),
    BUSINESS(R.string.cat_business),
    TECH(R.string.cat_tech),
    /** Smartphones: phones of every make (the id is older than the name). */
    ANDROID(R.string.cat_android),
    /** Computers: PCs, laptops, parts, Linux and Raspberry Pi (the id is older than the name). */
    HARDWARE(R.string.cat_hardware),
    DIY(R.string.cat_diy),
    SMART_HOME(R.string.cat_smart_home),
    GAMING(R.string.cat_gaming),
    SCIENCE(R.string.cat_science),
    HEALTH(R.string.cat_health),
    SPORTS(R.string.cat_sports),
    CULTURE(R.string.cat_culture);

    /**
     * Enthusiast topics: few outlets cover them outside English, so they also show English sources,
     * whatever languages the user follows.
     */
    val alsoInEnglish: Boolean
        get() = this == ANDROID || this == HARDWARE || this == DIY || this == SMART_HOME || this == GAMING

    companion object {
        fun fromName(name: String?): Category = entries.firstOrNull { it.name == name } ?: TOP
    }
}

/** The topics as tabs: every topic in the order the user put them in, and the ones hidden. */
data class TopicTabs(val order: List<Category> = Category.entries, val hidden: Set<Category> = emptySet()) {
    /** The topics shown, in order. */
    val visible: List<Category> get() = order.filter { it !in hidden }

    fun with(category: Category, visible: Boolean) = copy(hidden = if (visible) hidden - category else hidden + category)

    /** In the order [first]; topics it leaves out keep their order after them. */
    fun ordered(first: List<Category>) = copy(order = (first + order).distinct())

    companion object {
        /** From the stored names: unknown ones are dropped, topics added since come last. */
        fun of(order: String?, hidden: Set<String>?): TopicTabs = TopicTabs(hidden = categories(hidden.orEmpty()).toSet())
            .ordered(categories(order.orEmpty().split(',')))

        fun categories(names: Collection<String>): List<Category> =
            names.mapNotNull { n -> Category.entries.firstOrNull { it.name.equals(n.trim(), ignoreCase = true) } }
    }
}

enum class Region(@StringRes val label: Int) {
    WORLD(R.string.region_world),
    EUROPE(R.string.region_europe),
    GREECE_CYPRUS(R.string.region_greece_cyprus),
    AMERICAS(R.string.region_americas),
    MIDDLE_EAST(R.string.region_middle_east),
    AFRICA(R.string.region_africa),
    ASIA_PACIFIC(R.string.region_asia_pacific);

    companion object {
        fun fromName(name: String?): Region = entries.firstOrNull { it.name == name } ?: WORLD
    }
}

data class NewsSource(
    val id: String,
    val name: String,
    val feedUrl: String,
    val language: NewsLanguage,
    val region: Region,
    /** ISO 3166 alpha-2 country of the outlet, "UN" for the UN, "" for pan-regional. */
    val country: String,
    val category: Category = Category.WORLD,
    /** Recommended: switched on automatically when the user follows this language. */
    val defaultEnabled: Boolean = false,
    val isCustom: Boolean = false,
) {
    val domain: String = domainOf(feedUrl)

    /** Shown to someone who follows [languages]: one of theirs, or English in a topic that is [Category.alsoInEnglish]. */
    fun shownFor(languages: Set<NewsLanguage>): Boolean =
        language in languages || (language == NewsLanguage.EN && category.alsoInEnglish)
}

data class Article(
    val id: String,
    val sourceId: String,
    val sourceName: String,
    val language: NewsLanguage,
    val region: Region,
    val country: String,
    val title: String,
    val summary: String,
    val link: String,
    val imageUrl: String?,
    val author: String?,
    /** Epoch millis, or null when the feed gave no usable date. */
    val publishedAt: Long?,
    val imageResolved: Boolean = true,
    val category: Category = Category.TOP,
)

data class SavedArticle(
    val article: Article,
    val savedAt: Long,
    val content: List<ContentBlock>,
    val contentStatus: ContentStatus,
    val note: String?,
)

enum class ContentStatus { PENDING, READY, FAILED }

sealed interface ContentBlock {
    val text: String

    data class Paragraph(override val text: String) : ContentBlock
    data class Heading(override val text: String) : ContentBlock
    data class Quote(override val text: String) : ContentBlock
}

fun domainOf(url: String): String {
    val host = runCatching { java.net.URI(url.trim()).host }.getOrNull() ?: return url
    return host.removePrefix("www.").removePrefix("feeds.").removePrefix("rss.")
        .removePrefix("moxie.").removePrefix("syndication.")
}
