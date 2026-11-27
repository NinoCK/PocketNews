package com.pocketnews.app.data.feed

import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import org.jsoup.parser.Parser
import java.io.ByteArrayInputStream
import java.nio.charset.Charset

data class ParsedItem(
    val title: String,
    val link: String,
    val summary: String,
    val imageUrl: String?,
    val author: String?,
    val publishedAt: Long?,
)

data class ParsedFeed(val title: String?, val items: List<ParsedItem>)

/**
 * Parses RSS 2.0, RSS 1.0 (RDF) and Atom using jsoup's forgiving XML parser, so feeds with
 * broken entities or stray markup still produce headlines.
 */
object FeedParser {

    fun parse(bytes: ByteArray, headerCharset: String?, baseUrl: String): ParsedFeed {
        val head = String(bytes, 0, minOf(bytes.size, 512), Charsets.ISO_8859_1)
        val declaresEncoding = Regex("<\\?xml[^>]*encoding=", RegexOption.IGNORE_CASE).containsMatchIn(head)
        val charset = when {
            declaresEncoding -> null // let jsoup honour the XML declaration / BOM
            headerCharset != null && runCatching { Charset.isSupported(headerCharset) }.getOrDefault(false) -> headerCharset
            else -> "UTF-8"
        }
        val doc = Jsoup.parse(ByteArrayInputStream(bytes), charset, baseUrl, Parser.xmlParser())
        return parse(doc)
    }

    fun parse(doc: Document): ParsedFeed {
        val feedTitle = (doc.selectFirst("channel > title") ?: doc.selectFirst("feed > title"))
            ?.text()?.let(::cleanText)
        val entries = doc.getElementsByTag("item").ifEmpty { doc.getElementsByTag("entry") }
        val items = entries.mapNotNull(::parseItem)
        return ParsedFeed(feedTitle, items)
    }

    private fun parseItem(item: Element): ParsedItem? {
        val title = cleanText(htmlToText(child(item, "title")))
        val link = linkOf(item) ?: return null
        if (title.isBlank()) return null

        val descriptionHtml = child(item, "description").ifBlank { child(item, "summary") }
        val contentHtml = child(item, "content:encoded").ifBlank { child(item, "content") }
        val mediaDescription = child(item, "media:description")
        val summary = tidySummary(
            htmlToText(descriptionHtml).ifBlank { htmlToText(contentHtml) }.ifBlank { htmlToText(mediaDescription) },
            title,
        )

        val image = imageOf(item, descriptionHtml, contentHtml)
        val author = child(item, "dc:creator").ifBlank {
            item.getElementsByTag("author").firstOrNull()?.let { a ->
                a.getElementsByTag("name").firstOrNull()?.text() ?: a.text()
            }.orEmpty()
        }.let(::cleanText).takeIf { it.isNotBlank() && it.length < 80 && !it.contains('@') }

        val dateText = listOf("pubDate", "published", "dc:date", "updated", "a10:updated", "lastBuildDate")
            .firstNotNullOfOrNull { tag -> child(item, tag).takeIf { it.isNotBlank() } }
        val published = DateParser.parse(dateText)?.let { ts ->
            // Some feeds stamp local time as UTC and end up in the future: clamp to now.
            minOf(ts, System.currentTimeMillis())
        }

        return ParsedItem(title, link, summary, image, author, published)
    }

    private fun child(item: Element, tag: String): String =
        item.getElementsByTag(tag).firstOrNull { it.parent() == item }?.text()?.trim().orEmpty()

    private fun linkOf(item: Element): String? {
        // Atom: <link rel="alternate" href="..."/>
        item.getElementsByTag("link").forEach { l ->
            val href = l.attr("href").trim()
            val rel = l.attr("rel")
            if (href.startsWith("http") && (rel.isEmpty() || rel == "alternate")) return href
        }
        child(item, "feedburner:origLink").takeIf { it.startsWith("http") }?.let { return it }
        child(item, "link").takeIf { it.startsWith("http") }?.let { return it.trim() }
        item.getElementsByTag("guid").firstOrNull()?.let { g ->
            val text = g.text().trim()
            if (text.startsWith("http") && g.attr("isPermaLink") != "false") return text
        }
        item.attr("rdf:about").takeIf { it.startsWith("http") }?.let { return it }
        return null
    }

    private fun imageOf(item: Element, descriptionHtml: String, contentHtml: String): String? {
        // media:content / media:thumbnail — prefer the widest image.
        val media = (item.getElementsByTag("media:content") + item.getElementsByTag("media:thumbnail"))
            .filter { el ->
                val url = el.attr("url")
                val type = el.attr("type")
                val medium = el.attr("medium")
                url.startsWith("http") && (medium == "image" || type.startsWith("image") ||
                    (medium.isEmpty() && type.isEmpty()) && !url.endsWith(".mp4") && !url.endsWith(".mp3"))
            }
        media.maxByOrNull { it.attr("width").toIntOrNull() ?: 0 }?.let { return it.attr("url") }

        item.getElementsByTag("enclosure").firstOrNull {
            it.attr("type").startsWith("image") || it.attr("url").contains(Regex("\\.(jpe?g|png|webp)", RegexOption.IGNORE_CASE))
        }?.attr("url")?.takeIf { it.startsWith("http") }?.let { return it }

        item.getElementsByTag("itunes:image").firstOrNull()?.attr("href")?.takeIf { it.startsWith("http") }?.let { return it }
        item.getElementsByTag("image").firstOrNull { it.parent() == item }?.let { img ->
            val url = img.attr("url").ifBlank { img.getElementsByTag("url").firstOrNull()?.text().orEmpty() }.ifBlank { img.text() }
            if (url.startsWith("http")) return url.trim()
        }

        for (html in listOf(descriptionHtml, contentHtml)) {
            if (!html.contains("<img", ignoreCase = true)) continue
            val src = Jsoup.parseBodyFragment(html).selectFirst("img[src]")?.let { img ->
                img.attr("data-src").ifBlank { img.attr("src") }
            }
            if (src != null && src.startsWith("http") && !isTrackingPixel(src)) return src
        }
        return null
    }

    private fun isTrackingPixel(url: String) =
        url.contains("feeds.feedburner.com/~r") || url.contains("pixel") || url.endsWith(".gif")

    private fun htmlToText(html: String): String =
        if (html.contains('<')) Jsoup.parseBodyFragment(html).text() else Parser.unescapeEntities(html, false)

    private val boilerplate = listOf(
        Regex("The post .* appeared first on .*\\.?$"),
        Regex("Το άρθρο .* εμφανίστηκε πρώτα στο .*\\.?$"),
        Regex("L’article .* est apparu en premier sur .*\\.?$"),
        Regex("L'article .* est apparu en premier sur .*\\.?$"),
        Regex("(Continue reading|Read more|Read More|Lire la suite|Διαβάστε περισσότερα|Περισσότερα)\\s*(\\.\\.\\.|…|»)?\\s*$"),
        Regex("\\[(…|\\.\\.\\.)\\]\\s*$"),
    )

    private fun tidySummary(text: String, title: String): String {
        var t = cleanText(text)
        boilerplate.forEach { t = t.replace(it, "").trim() }
        if (t.equals(title, ignoreCase = true)) return ""
        // Some feeds repeat the headline at the start of the description.
        if (title.length > 20 && t.startsWith(title, ignoreCase = true)) {
            t = t.substring(title.length).trimStart(' ', '.', ':', '-', '–', '—', '|').trim()
        }
        return if (t.length > 420) t.take(417).substringBeforeLast(' ') + "…" else t
    }

    fun cleanText(text: String): String = text
        .replace(' ', ' ')
        .replace(Regex("[\\u200B-\\u200D\\u2060\\uFEFF]"), "")
        .replace(Regex("\\s+"), " ")
        .trim()
}
