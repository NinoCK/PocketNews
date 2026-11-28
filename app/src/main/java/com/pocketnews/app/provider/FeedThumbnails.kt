package com.pocketnews.app.provider

import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import androidx.core.graphics.scale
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
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Small WebP copies of headline images for other apps (the launcher has no network permission).
 * Made on first request through the app's own image loader (same HTTP client and disk cache),
 * then kept in the cache directory for a few days.
 */
class FeedThumbnails(private val context: Context, private val feedDao: FeedDao) {

    private val dir = File(context.cacheDir, DIR_NAME)
    private val locks = ConcurrentHashMap<String, Mutex>()
    private val gate = Semaphore(MAX_PARALLEL_FETCHES)
    private val lastPrune = AtomicLong(0L)

    /** The thumbnail file for [articleId], or null when the headline is gone or has no image. */
    suspend fun get(articleId: String): File? {
        require(isArticleId(articleId)) { "Not an article id" }
        val target = File(dir, "$articleId.webp")
        if (target.length() > 0) return target
        val lock = locks.computeIfAbsent(articleId) { Mutex() }
        val file = try {
            lock.withLock {
                if (target.length() > 0) return@withLock target
                val url = feedDao.get(articleId)?.imageUrl ?: return@withLock null
                gate.withPermit { render(url, target) }
            }
        } finally {
            locks.remove(articleId, lock)
        }
        if (file != null) pruneIfDue()
        return file
    }

    private suspend fun render(url: String, target: File): File? {
        val request = ImageRequest.Builder(context)
            .data(url)
            .size(FeedContract.THUMBNAIL_SIZE_PX, FeedContract.THUMBNAIL_SIZE_PX)
            .scale(Scale.FILL)
            .precision(Precision.INEXACT)
            .allowHardware(false)
            .memoryCachePolicy(CachePolicy.DISABLED)
            .build()
        val result = SingletonImageLoader.get(context).execute(request) as? SuccessResult ?: return null
        val bitmap = downscale(result.image.toBitmap())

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

    /** Shorter side down to [FeedContract.THUMBNAIL_SIZE_PX]; never scaled up. */
    private fun downscale(bitmap: Bitmap): Bitmap {
        val shorter = min(bitmap.width, bitmap.height)
        if (shorter <= FeedContract.THUMBNAIL_SIZE_PX) return bitmap
        val f = FeedContract.THUMBNAIL_SIZE_PX.toFloat() / shorter
        val w = (bitmap.width * f).roundToInt().coerceAtLeast(1)
        val h = (bitmap.height * f).roundToInt().coerceAtLeast(1)
        return bitmap.scale(w, h)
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

    private companion object {
        const val DIR_NAME = "feed_thumbnails"
        const val QUALITY = 80
        const val MAX_PARALLEL_FETCHES = 4
        const val PRUNE_EVERY_MS = 6L * 60 * 60 * 1000
        const val KEEP_FOR_MS = 4L * 24 * 60 * 60 * 1000
    }
}
