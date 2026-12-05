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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Tells other apps (the launcher's content observer) when the shared headlines change: when a
 * refresh starts and ends, when topics, sources or languages change (the Headlines screen's
 * language filter included), when the app's language changes, and when the cache changes outside a
 * refresh (a single source fetched, an image found, a feed added or removed). Bursts are merged
 * into one notice.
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
            changes()
                // A failing source of changes must neither take the app down nor end the notices:
                // start again after a growing pause, with one notice for whatever was missed.
                .retryWhen { cause, attempt ->
                    Log.w(TAG, "Feed change notices failed; restarting", cause)
                    delay(noticeRetryDelayMs(attempt))
                    post(topics = true)
                    true
                }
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

    /** Emits true when topics changed (headlines may have too), false when only headlines did. */
    private fun changes(): Flow<Boolean> = merge(
        repository.refreshState.map { it.running }.distinctUntilChanged().drop(1).map { false },
        settings.panelTopics.drop(1).map { true },
        settings.topicsSynced.drop(1).map { true },
        settings.enabledSourceIds.drop(1).map { false },
        settings.followedLanguages.drop(1).map { false },
        // Version 2's tabs show only the language the Headlines screen is filtered to.
        settings.feedLanguage.drop(1).map { false },
        database.invalidationTracker.createFlow(FEED_TABLE, CUSTOM_SOURCES_TABLE, emitInitialState = false)
            // During a refresh the notices at its start and end are enough.
            .filter { !repository.refreshState.value.running }
            .map { false },
    )

    /** Topic labels changed (the app's language changed: from the provider's configuration, and from Settings). */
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

/** Pause before restarting the change notices: 1 s, doubling per failure, at most a minute. */
internal fun noticeRetryDelayMs(attempt: Long): Long =
    if (attempt >= 6) 60_000L else (1_000L shl attempt.coerceAtLeast(0).toInt()).coerceAtMost(60_000L)
