package com.pocketnews.app.data.reader

import com.pocketnews.app.data.feed.FeedParser.cleanText
import com.pocketnews.app.data.model.ContentBlock
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import org.jsoup.nodes.Node
import org.jsoup.nodes.TextNode

data class ReadableArticle(
    val title: String?,
    val siteName: String?,
    val imageUrl: String?,
    val author: String?,
    val publishedAt: String?,
    val description: String?,
    val blocks: List<ContentBlock>,
)

/**
 * A small "reader mode": finds the main article text of a news page so it can be read
 * comfortably and stored offline. Uses JSON-LD `articleBody` when present and otherwise
 * scores DOM containers by the amount of paragraph text they hold.
 */
object ArticleExtractor {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    private val junkSelectors = listOf(
        "script", "style", "noscript", "iframe", "form", "nav", "footer", "aside", "button", "svg",
        "select", "input", "template", "dialog",
        "[class*=newsletter]", "[class*=related]", "[class*=share]", "[class*=social]",
        "[class*=advert]", "[class*=promo]", "[class*=comment]", "[id*=comment]", "[class*=cookie]",
        "[class*=subscribe]", "[class*=paywall]", "[class*=recommend]", "[class*=most-read]",
        "[class*=popular]", "[class*=breadcrumb]", "[class*=tags]", "[aria-hidden=true]",
        "[role=navigation]", "[role=complementary]", "[hidden]", "figcaption",
    ).joinToString(", ")

    private val boilerplateLine = Regex(
        "^(advertisement|διαφήμιση|publicité|read more|read also|see also|related|lire aussi|à lire aussi|" +
            "διαβάστε (επίσης|ακόμη|ακόμα)|δείτε (επίσης|ακόμη)|sign up|subscribe|follow us|ακολουθήστε|" +
            "suivez-nous|share this|copyright|©).*",
        RegexOption.IGNORE_CASE,
    )

    fun extract(doc: Document): ReadableArticle {
        val meta = { key: String ->
            doc.selectFirst("meta[property=$key], meta[name=$key]")?.attr("content")?.trim()?.takeIf { it.isNotEmpty() }
        }
        val title = meta("og:title") ?: doc.title().takeIf { it.isNotBlank() }
        val image = meta("og:image") ?: meta("og:image:url") ?: meta("twitter:image") ?: meta("twitter:image:src")
        val site = meta("og:site_name")
        val author = meta("author") ?: meta("article:author")?.takeIf { !it.startsWith("http") }
        val published = meta("article:published_time")
        val description = meta("og:description") ?: meta("description")

        val ldBody = jsonLdArticleBody(doc)
        val domBlocks = domBlocks(doc)
        val domLength = domBlocks.sumOf { it.text.length }

        val blocks = when {
            ldBody != null && ldBody.length > 400 && domLength < ldBody.length * 0.6 -> splitPlainText(ldBody)
            domBlocks.isNotEmpty() -> domBlocks
            ldBody != null -> splitPlainText(ldBody)
            else -> emptyList()
        }
        return ReadableArticle(
            title = title?.let(::cleanText),
            siteName = site,
            imageUrl = image?.let { doc.absUrlOf(it) },
            author = author?.let(::cleanText),
            publishedAt = published,
            description = description?.let(::cleanText),
            blocks = blocks,
        )
    }

    private fun Document.absUrlOf(url: String): String =
        if (url.startsWith("http")) url else runCatching { java.net.URL(java.net.URL(location()), url).toString() }.getOrDefault(url)

    // ── JSON-LD ──────────────────────────────────────────────────────────────

    private fun jsonLdArticleBody(doc: Document): String? {
        for (script in doc.select("script[type=application/ld+json]")) {
            val element = runCatching { json.parseToJsonElement(script.data()) }.getOrNull() ?: continue
            findArticleBody(element)?.let { body ->
                val text = if (body.contains('<')) Jsoup.parse(body).wholeText() else body
                if (text.length > 200) return text
            }
        }
        return null
    }

    private fun findArticleBody(e: JsonElement): String? = when (e) {
        is JsonObject -> (e["articleBody"] as? JsonPrimitive)?.contentOrNull
            ?: e.values.firstNotNullOfOrNull(::findArticleBody)
        is JsonArray -> e.firstNotNullOfOrNull(::findArticleBody)
        else -> null
    }

    private fun splitPlainText(text: String): List<ContentBlock> {
        val lines = text.split(Regex("\\n\\s*\\n|\\r?\\n")).map(::cleanText).filter { it.length > 1 }
        if (lines.size > 1) return lines.map { ContentBlock.Paragraph(it) }
        // One long blob: group sentences into readable paragraphs.
        val sentences = cleanText(text).split(Regex("(?<=[.!?;»”])\\s+(?=[\\p{Lu}«“\"])"))
        return sentences.chunked(3).map { ContentBlock.Paragraph(it.joinToString(" ")) }
    }

    // ── DOM scoring ──────────────────────────────────────────────────────────

    private fun domBlocks(original: Document): List<ContentBlock> {
        val doc = original.clone()
        doc.select(junkSelectors).remove()
        doc.select("header").filter { it.select("p").size < 2 }.forEach { it.remove() }
        normalizeBrParagraphs(doc)

        val preferred = listOf(
            "[itemprop=articleBody]", "[data-component=text-block]", ".article-body", ".article__body",
            ".articleBody", ".article-content", ".article__content", ".entry-content", ".post-content",
            ".story-body", ".story-content", ".content-body", ".body-text", ".article-text", ".td-post-content",
            ".field-name-body", ".main-text", ".article_body", ".single-content", ".article-main",
        )
        // BBC splits text across many text-block components: gather them in order.
        val bbcBlocks = doc.select("[data-component=text-block]")
        if (bbcBlocks.size >= 3) return collectBlocks(bbcBlocks.toList())

        val candidates = mutableMapOf<Element, Double>()
        for (p in doc.select("p")) {
            val text = p.text()
            if (text.length < 40) continue
            val linkText = p.select("a").sumOf { it.text().length }
            if (linkText > text.length * 0.5) continue
            val score = 1.0 + text.length / 100.0 + text.count { it == ',' } * 0.3
            p.parent()?.let { candidates[it] = (candidates[it] ?: 0.0) + score }
            p.parent()?.parent()?.let { candidates[it] = (candidates[it] ?: 0.0) + score / 2 }
        }
        // Boost semantic containers.
        preferred.forEach { sel -> doc.select(sel).forEach { el -> candidates[el] = (candidates[el] ?: 0.0) * 1.5 + 2.0 } }
        doc.select("article").forEach { el -> candidates[el] = (candidates[el] ?: 0.0) * 1.25 }

        val best = candidates.maxByOrNull { it.value }?.key ?: return emptyList()
        return collectBlocks(listOf(best))
    }

    /**
     * Many CMSs (notably several Greek ones) write article text as bare text separated by
     * `<br>` inside a `<div>`. Wrap those runs in `<p>` so they score like normal paragraphs.
     */
    private fun normalizeBrParagraphs(doc: Document) {
        val containers = doc.select("div, section, article, td").filter { el ->
            el.ownText().length >= 120 && el.children().any { it.tagName() == "br" }
        }
        for (el in containers) {
            val rebuilt = mutableListOf<Node>()
            var buffer = mutableListOf<Node>()
            fun flush() {
                val hasText = buffer.any { n -> (n is TextNode && !n.isBlank) || (n is Element && n.text().isNotBlank()) }
                if (hasText) {
                    val p = Element("p")
                    buffer.forEach { p.appendChild(it) }
                    rebuilt.add(p)
                }
                buffer = mutableListOf()
            }
            for (node in el.childNodes().toList()) {
                when {
                    node is Element && node.tagName() == "br" -> flush()
                    node is Element && node.isBlock -> { flush(); rebuilt.add(node) }
                    else -> buffer.add(node)
                }
            }
            flush()
            el.empty()
            rebuilt.forEach { el.appendChild(it) }
        }
    }

    private val nestedContainers = setOf("blockquote", "li")

    private fun hasAncestorIn(el: Element, root: Element, tags: Set<String>): Boolean {
        var a = el.parent()
        while (a != null && a !== root) {
            if (a.tagName() in tags) return true
            a = a.parent()
        }
        return false
    }

    private fun collectBlocks(roots: List<Element>): List<ContentBlock> {
        val out = mutableListOf<ContentBlock>()
        val seen = HashSet<String>()
        for (root in roots) {
            for (el in root.select("p, h2, h3, h4, blockquote, li")) {
                // Skip elements nested in another collected element (e.g. <p> inside <blockquote>).
                if (el.tagName() == "p" && hasAncestorIn(el, root, nestedContainers)) continue
                val text = cleanText(el.text())
                if (text.isEmpty() || !seen.add(text)) continue
                if (boilerplateLine.matches(text) && text.length < 120) continue
                when (el.tagName()) {
                    "h2", "h3", "h4" -> if (text.length in 3..160) out += ContentBlock.Heading(text)
                    "blockquote" -> if (text.length > 20) out += ContentBlock.Quote(text)
                    "li" -> if (text.length > 60 && el.select("a").sumOf { it.text().length } < text.length / 2) {
                        out += ContentBlock.Paragraph("• $text")
                    }
                    else -> if (text.length >= 25 || (out.isNotEmpty() && text.endsWith('.'))) out += ContentBlock.Paragraph(text)
                }
            }
        }
        // Trim trailing headings without content.
        while (out.lastOrNull() is ContentBlock.Heading) out.removeAt(out.lastIndex)
        return out
    }

    // ── Persistence format ──────────────────────────────────────────────────

    fun encode(blocks: List<ContentBlock>): String = blocks.joinToString("\n\n") {
        when (it) {
            is ContentBlock.Heading -> "## " + it.text
            is ContentBlock.Quote -> "> " + it.text
            is ContentBlock.Paragraph -> it.text
        }
    }

    fun decode(text: String?): List<ContentBlock> = text.orEmpty().split("\n\n").filter { it.isNotBlank() }.map {
        when {
            it.startsWith("## ") -> ContentBlock.Heading(it.removePrefix("## "))
            it.startsWith("> ") -> ContentBlock.Quote(it.removePrefix("> "))
            else -> ContentBlock.Paragraph(it)
        }
    }
}
