package com.pocketnews.app.provider

import java.util.concurrent.ConcurrentHashMap
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** Where to crop a source image and how big the thumbnail is. Pure, so it can be unit-tested. */
data class ThumbnailGeometry(
    val cropX: Int,
    val cropY: Int,
    val cropWidth: Int,
    val cropHeight: Int,
    val width: Int,
    val height: Int,
)

/**
 * Centre-crops to at most [maxAspect]:1, then scales so the shorter side is at most [shortSide]
 * (never enlarged). The longer side therefore ends up at most `shortSide * maxAspect`.
 */
fun thumbnailGeometry(
    sourceWidth: Int,
    sourceHeight: Int,
    shortSide: Int = FeedContract.THUMBNAIL_SIZE_PX,
    maxAspect: Int = FeedContract.THUMBNAIL_MAX_ASPECT,
): ThumbnailGeometry {
    require(sourceWidth > 0 && sourceHeight > 0) { "Empty image" }
    val shorter = min(sourceWidth, sourceHeight)
    val longest = shorter.toLong() * maxAspect
    val cropW = if (sourceWidth > sourceHeight) min(sourceWidth.toLong(), longest).toInt() else sourceWidth
    val cropH = if (sourceHeight > sourceWidth) min(sourceHeight.toLong(), longest).toInt() else sourceHeight
    val scale = min(1.0, shortSide.toDouble() / shorter)
    return ThumbnailGeometry(
        cropX = (sourceWidth - cropW) / 2,
        cropY = (sourceHeight - cropH) / 2,
        cropWidth = cropW,
        cropHeight = cropH,
        width = max(1, (cropW * scale).roundToInt()),
        height = max(1, (cropH * scale).roundToInt()),
    )
}

/**
 * Remembers keys that failed, for [retryAfterMs], so a broken image isn't fetched again on every
 * request. Bounded: once [maxEntries] is reached, expired entries are dropped, then the oldest.
 */
class FailureMemory(
    private val retryAfterMs: Long = FeedContract.THUMBNAIL_RETRY_AFTER_MS,
    private val maxEntries: Int = 1_000,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private val failedAt = ConcurrentHashMap<String, Long>()

    fun markFailed(key: String) {
        val now = clock()
        if (failedAt.size >= maxEntries) {
            failedAt.entries.removeIf { now - it.value >= retryAfterMs }
            while (failedAt.size >= maxEntries) {
                val oldest = failedAt.entries.minByOrNull { it.value } ?: break
                failedAt.remove(oldest.key, oldest.value)
            }
        }
        failedAt[key] = now
    }

    fun hasFailed(key: String): Boolean {
        val at = failedAt[key] ?: return false
        if (clock() - at < retryAfterMs) return true
        failedAt.remove(key, at)
        return false
    }

    fun forget(key: String) {
        failedAt.remove(key)
    }

    val size: Int get() = failedAt.size
}
