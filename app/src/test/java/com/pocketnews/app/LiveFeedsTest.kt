package com.pocketnews.app

import com.pocketnews.app.data.feed.FeedParser
import com.pocketnews.app.data.feed.SourceCatalog
import com.pocketnews.app.data.reader.ArticleExtractor
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jsoup.Jsoup
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * Network smoke test: runs every built-in feed through the app's real parser, then tries reader
 * mode on one article per language. Skipped unless run with -Plive=true.
 */
class LiveFeedsTest {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS).readTimeout(20, TimeUnit.SECONDS).build()
    private val ua = "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0 Mobile Safari/537.36"

    private fun get(url: String): Pair<ByteArray, String?> {
        val req = Request.Builder().url(url).header("User-Agent", ua)
            .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
            .header("Accept-Language", "en,el;q=0.8,fr;q=0.8").build()
        client.newCall(req).execute().use { r ->
            check(r.isSuccessful) { "HTTP ${r.code}" }
            return r.body.bytes() to r.body.contentType()?.charset()?.name()
        }
    }

    @Test fun allCatalogueFeedsParse() {
        assumeTrue(System.getProperty("live") == "true")
        val pool = Executors.newFixedThreadPool(16)
        val results = SourceCatalog.sources.map { s ->
            pool.submit<String> {
                try {
                    val (bytes, cs) = get(s.feedUrl)
                    val feed = FeedParser.parse(bytes, cs, s.feedUrl)
                    val n = feed.items.size
                    val dated = feed.items.count { it.publishedAt != null }
                    val img = feed.items.count { it.imageUrl != null }
                    val newest = feed.items.mapNotNull { it.publishedAt }.maxOrNull()
                    val ageH = newest?.let { (System.currentTimeMillis() - it) / 3_600_000 }
                    val flag = when {
                        n == 0 -> "FAIL"
                        dated < n / 2 -> "NODATE"
                        ageH != null && ageH > 72 -> "STALE"
                        else -> "OK"
                    }
                    "%-6s %-20s items=%3d dated=%3d img=%3d newest=%sh  %s".format(
                        flag, s.id, n, dated, img, ageH, feed.items.firstOrNull()?.title?.take(60),
                    )
                } catch (e: Exception) {
                    "%-6s %-20s %s".format("ERROR", s.id, e.message)
                }
            }
        }.map { it.get() }
        pool.shutdown()
        results.sorted().forEach(::println)
        val bad = results.count { !it.startsWith("OK") }
        println("TOTAL=${results.size} NOT_OK=$bad")
    }

    @Test fun readerModeExtractsText() {
        assumeTrue(System.getProperty("live") == "true")
        val ids = SourceCatalog.sources.filter { it.defaultEnabled }.map { it.id } +
            listOf("tanea", "naftemporiki", "newsit", "lifo", "ethnos", "sigmalive", "liberation_intl", "lacroix_monde")
        var good = 0
        for (id in ids) {
            val s = SourceCatalog.byId.getValue(id)
            val line = try {
                val (bytes, cs) = get(s.feedUrl)
                // Try the second item: the first is sometimes a live blog or video.
                val items = FeedParser.parse(bytes, cs, s.feedUrl).items
                val item = items.getOrElse(1) { items.first() }
                val (html, hcs) = get(item.link)
                val doc = Jsoup.parse(ByteArrayInputStream(html), hcs, item.link)
                val r = ArticleExtractor.extract(doc)
                val words = r.blocks.sumOf { it.text.split(' ').size }
                if (words >= 120) good++
                "%-5s %-18s blocks=%3d words=%5d img=%s".format(if (words >= 120) "FULL" else "THIN", id, r.blocks.size, words, r.imageUrl != null)
            } catch (e: Exception) {
                "%-5s %-18s %s".format("ERR", id, e.message)
            }
            println(line)
        }
        println("READER_FULL=$good of ${ids.size}")
    }
}
