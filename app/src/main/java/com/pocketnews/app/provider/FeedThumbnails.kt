package com.pocketnews.app.provider

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import android.os.Build
import coil3.SingletonImageLoader
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.size.Precision
import coil3.size.Scale
import coil3.toBitmap
import com.pocketnews.app.data.db.FeedDao
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

/**
 * Small WebP copies of headline images for other apps (the launcher has no network permission).
 * Made on first request through the app's own image loader (same HTTP client and disk cache),
 * then kept in the cache directory for a few days. Images that fail are not retried for a while.
 */
class FeedThumbnails(private val context: Context, private val feedDao: FeedDao) {

    private val dir = File(context.cacheDir, DIR_NAME)
    private val locks = ConcurrentHashMap<String, Mutex>()
    private val gate = Semaphore(MAX_PARALLEL_FETCHES)
    private val failures = FailureMemory()
    private val lastPrune = AtomicLong(0L)

    /** The finished thumbnail for [articleId], if there is one. A file check only. */
    fun cached(articleId: String): File? {
        require(isArticleId(articleId)) { "Not an article id" }
        return File(dir, "$articleId.webp").takeIf { it.length() > 0 }
    }

    /** The headline's image address, or null when the headline is gone or has no image. */
    suspend fun imageUrl(articleId: String): String? = feedDao.get(articleId)?.imageUrl

    /** True when this image failed recently; it isn't tried again until the retry delay is over. */
    fun recentlyFailed(articleId: String, url: String): Boolean = failures.hasFailed(failureKey(articleId, url))

    /** Makes (or finds) the thumbnail for [articleId] from [url]; null, and remembered, on failure. */
    suspend fun render(articleId: String, url: String): File? {
        cached(articleId)?.let { return it }
        val lock = locks.computeIfAbsent(articleId) { Mutex() }
        val file = try {
            lock.withLock {
                cached(articleId) ?: if (recentlyFailed(articleId, url)) {
                    null
                } else {
                    gate.withPermit {
                        withTimeoutOrNull(RENDER_TIMEOUT_MS) { runCatching { draw(url, File(dir, "$articleId.webp")) }.getOrNull() }
                    }.also { if (it == null) failures.markFailed(failureKey(articleId, url)) }
                }
            }
        } finally {
            locks.remove(articleId, lock)
        }
        if (file != null) pruneIfDue()
        return file
    }

    private suspend fun draw(url: String, target: File): File? {
        val request = ImageRequest.Builder(context)
            .data(url)
            .size(FeedContract.THUMBNAIL_SIZE_PX, FeedContract.THUMBNAIL_SIZE_PX)
            .scale(Scale.FILL)
            .precision(Precision.INEXACT)
            .allowHardware(false)
            .memoryCachePolicy(CachePolicy.DISABLED)
            .build()
        val result = SingletonImageLoader.get(context).execute(request) as? SuccessResult ?: return null
        val bitmap = fit(result.image.toBitmap())

        if (!dir.isDirectory && !dir.mkdirs()) return null
        val tmp = File.createTempFile(target.name, ".tmp", dir)
        try {
            val written = tmp.outputStream().use { bitmap.compress(webp(), QUALITY, it) }
            if (!written || tmp.length() == 0L || !tmp.renameTo(target)) return null
        } finally {
            tmp.delete()
        }
        return target
    }

    /** Centre-crop to at most 2:1 and scale down per [thumbnailGeometry]. */
    private fun fit(bitmap: Bitmap): Bitmap {
        val g = thumbnailGeometry(bitmap.width, bitmap.height)
        if (g.cropWidth == bitmap.width && g.cropHeight == bitmap.height &&
            g.width == bitmap.width && g.height == bitmap.height
        ) return bitmap
        val matrix = Matrix().apply {
            setScale(g.width.toFloat() / g.cropWidth, g.height.toFloat() / g.cropHeight)
        }
        return Bitmap.createBitmap(bitmap, g.cropX, g.cropY, g.cropWidth, g.cropHeight, matrix, true)
    }

    private fun webp(): Bitmap.CompressFormat =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Bitmap.CompressFormat.WEBP_LOSSY
        } else {
            @Suppress("DEPRECATION")
            Bitmap.CompressFormat.WEBP
        }

    /** Drops thumbnails older than the headline cache keeps stories (at most every few hours). */
    private fun pruneIfDue() {
        val now = System.currentTimeMillis()
        val last = lastPrune.get()
        if (now - last < PRUNE_EVERY_MS || !lastPrune.compareAndSet(last, now)) return
        dir.listFiles()?.forEach { f -> if (now - f.lastModified() > KEEP_FOR_MS) f.delete() }
    }

    private fun failureKey(articleId: String, url: String) = "$articleId $url"

    private companion object {
        const val DIR_NAME = "feed_thumbnails"
        const val QUALITY = 80
        const val MAX_PARALLEL_FETCHES = 4
        const val RENDER_TIMEOUT_MS = 30_000L
        const val PRUNE_EVERY_MS = 6L * 60 * 60 * 1000
        const val KEEP_FOR_MS = 4L * 24 * 60 * 60 * 1000
    }
}
