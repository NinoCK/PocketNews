package com.pocketnews.app

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.pocketnews.app.data.NewsRepository
import com.pocketnews.app.data.settings.ThemeMode
import com.pocketnews.app.provider.FeedContract
import com.pocketnews.app.provider.isArticleId
import com.pocketnews.app.provider.fallbackLink
import com.pocketnews.app.ui.navigation.LocalSnackbarHost
import com.pocketnews.app.ui.reader.ReaderScreen
import com.pocketnews.app.ui.theme.PocketNewsTheme
import com.pocketnews.app.util.openInBrowser
import kotlinx.coroutines.launch

/**
 * Reader-only screen for other apps (launcher feed contract, since v1): [FeedContract.ACTION_OPEN_ARTICLE]
 * with the extras [FeedContract.EXTRA_ARTICLE_ID] and [FeedContract.EXTRA_LINK] shows the existing
 * reader for that article, in a task of its own that stays out of recents. Back finishes it, which
 * returns to the app that opened it. When the id is no longer in the headline cache, the link opens
 * in Custom Tabs, but only if it is that article's own link.
 *
 * Only the headline cache is consulted, never the saved list, so another app can't tell from what
 * opens whether a story is saved.
 *
 * Deliberately not [MainActivity]: that one is singleTask, so the reader would open on top of
 * whatever PocketNews last showed and Back would go there.
 */
class ReaderActivity : ComponentActivity() {

    private var articleId by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val restored = savedInstanceState?.getString(STATE_ARTICLE_ID)
        if (restored != null) articleId = restored else open(intent)

        setContent {
            val settings by appContainer.settings.settings.collectAsStateWithLifecycle(initialValue = null)
            val current = settings ?: return@setContent // wait for preferences so the theme doesn't flash

            val dark = when (current.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            DisposableEffect(dark) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark },
                    navigationBarStyle = SystemBarStyle.auto(LIGHT_SCRIM, DARK_SCRIM) { dark },
                )
                onDispose {}
            }

            PocketNewsTheme(themeMode = current.themeMode, dynamicColor = current.dynamicColor) {
                val id = articleId
                if (id == null) {
                    // Only while the id is being looked up (a quick local read).
                    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface))
                } else {
                    ReaderHost(id, onBack = ::finish)
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        // A reader left in the background is reused for the next article; drop the last one's
        // view model so they don't pile up.
        articleId = null
        viewModelStore.clear()
        open(intent)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        articleId?.let { outState.putString(STATE_ARTICLE_ID, it) }
    }

    private fun open(intent: Intent) {
        // Extras come from another app: read them defensively.
        val id = runCatching { intent.getStringExtra(FeedContract.EXTRA_ARTICLE_ID) }.getOrNull()
            ?.trim()?.takeIf(::isArticleId)
        val extraLink = runCatching { intent.getStringExtra(FeedContract.EXTRA_LINK) }.getOrNull()
        val link = fallbackLink(id, extraLink) { NewsRepository.articleId(it) }
        lifecycleScope.launch {
            val cached = id != null && appContainer.database.feedDao().get(id) != null
            when {
                cached -> articleId = id
                link != null -> {
                    openInBrowser(link)
                    finish()
                }
                else -> finish()
            }
        }
    }

    private companion object {
        const val STATE_ARTICLE_ID = "reader_article_id"
        val LIGHT_SCRIM = Color.argb(0xe6, 0xFF, 0xFF, 0xFF)
        val DARK_SCRIM = Color.argb(0x80, 0x1b, 0x1b, 0x1b)
    }
}

/** What the main app's navigation host gives the reader screen: a snackbar host. */
@Composable
private fun ReaderHost(articleId: String, onBack: () -> Unit) {
    val snackbar = remember { SnackbarHostState() }
    CompositionLocalProvider(LocalSnackbarHost provides snackbar) {
        Scaffold(
            contentWindowInsets = WindowInsets(0),
            snackbarHost = { SnackbarHost(snackbar) },
        ) { padding ->
            Box(Modifier.padding(padding)) {
                ReaderScreen(articleId = articleId, onBack = onBack)
            }
        }
    }
}
