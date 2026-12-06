package com.pocketnews.app.pocketcards

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.core.net.toUri
import com.pocketnews.app.data.db.PocketNewsDatabase
import com.pocketnews.app.data.settings.SettingsRepository
import com.pocketnews.app.provider.noticeRetryDelayMs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.launch

/**
 * Tells the launcher (its content observer) to ask for the cards again: when the newest saved
 * stories change, when "Show saved stories in PocketLauncher" is switched, and when the app's
 * language changes (the card's texts). While the setting is off, saving and deleting stories
 * send nothing. Bursts are merged into one notice.
 */
class PocketCardsNotifier(
    private val context: Context,
    private val settings: SettingsRepository,
    private val database: PocketNewsDatabase,
    private val scope: CoroutineScope,
) {
    private val cardsUri: Uri = "content://${PocketCardsContract.authority(context.packageName)}/${PocketCardsContract.PATH_CARDS}".toUri()
    private val language = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    fun start() {
        scope.launch {
            merge(shown().drop(1).map { }, language)
                // A failing source of changes must not end the notices: start again after a pause.
                .retryWhen { cause, attempt ->
                    Log.w(TAG, "Pocket cards change notices failed; restarting", cause)
                    delay(noticeRetryDelayMs(attempt))
                    true
                }
                .collectLatest {
                    delay(COALESCE_MS)
                    runCatching { context.contentResolver.notifyChange(cardsUri, null, 0) }
                        .onFailure { Log.w(TAG, "notifyChange failed", it) }
                }
        }
    }

    /** What the card would show: nothing while the setting is off, else the newest saved stories. */
    private fun shown() = combine(
        settings.pocketCardsEnabled,
        database.savedDao().observeNewest(PocketCardsContract.MAX_LINES),
    ) { enabled, stories -> if (enabled) stories else null }.distinctUntilChanged()

    /** The app's language changed: the card's texts did too. */
    fun languageChanged() {
        language.tryEmit(Unit)
    }

    private companion object {
        const val TAG = "PocketCardsNotifier"
        const val COALESCE_MS = 500L
    }
}
