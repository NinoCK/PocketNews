package com.pocketnews.app.provider

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.core.net.toUri
import com.pocketnews.app.data.NewsRepository
import com.pocketnews.app.data.db.PocketNewsDatabase
import com.pocketnews.app.data.settings.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Tells other apps (the launcher's content observer) when the shared headlines change: when a
 * refresh starts and ends, when topics, sources or languages change, and when the cache changes
 * outside a refresh (a single source fetched, an image found, a feed added or removed). Bursts are
 * merged into one notice.
 */
class FeedChangeNotifier(
    private val context: Context,
    private val repository: NewsRepository,
    private val settings: SettingsRepository,
    private val database: PocketNewsDatabase,
    private val scope: CoroutineScope,
) {
    private val authority = FeedContract.authority(context.packageName)
    val headlinesUri: Uri = "content://$authority/${FeedContract.PATH_HEADLINES}".toUri()
    val topicsUri: Uri = "content://$authority/${FeedContract.PATH_TOPICS}".toUri()

    private val wake = Channel<Unit>(Channel.CONFLATED)
    private val topicsPending = AtomicBoolean(false)

    fun start() {
        scope.launch {
            merge(
                repository.refreshState.map { it.running }.distinctUntilChanged().drop(1).map { false },
                settings.visibleCategories.drop(1).map { true },
                settings.enabledSourceIds.drop(1).map { false },
                settings.followedLanguages.drop(1).map { false },
                database.invalidationTracker.createFlow(FEED_TABLE, CUSTOM_SOURCES_TABLE, emitInitialState = false)
                    // During a refresh the notices at its start and end are enough.
                    .filter { !repository.refreshState.value.running }
                    .map { false },
            )
                // Notices are best effort: a failing source of changes must not take the app down.
                .catch { Log.w(TAG, "Feed change notices stopped", it) }
                .collect { topics -> post(topics) }
        }
        scope.launch {
            while (true) {
                wake.receive()
                delay(COALESCE_MS)
                runCatching {
                    val resolver = context.contentResolver
                    if (topicsPending.getAndSet(false)) resolver.notifyChange(topicsUri, null, 0)
                    resolver.notifyChange(headlinesUri, null, 0)
                }.onFailure { Log.w(TAG, "notifyChange failed", it) }
            }
        }
    }

    /** Topic labels changed (the app's language changed). */
    fun topicsChanged() = post(topics = true)

    private fun post(topics: Boolean) {
        if (topics) topicsPending.set(true)
        wake.trySend(Unit)
    }

    private companion object {
        const val TAG = "FeedChangeNotifier"
        const val FEED_TABLE = "feed_items"
        const val CUSTOM_SOURCES_TABLE = "custom_sources"
        const val COALESCE_MS = 500L
    }
}
