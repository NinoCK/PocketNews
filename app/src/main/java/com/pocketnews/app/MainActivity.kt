package com.pocketnews.app

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pocketnews.app.data.settings.ThemeMode
import com.pocketnews.app.pocketcards.PocketCardsContract
import com.pocketnews.app.pocketcards.SavedRequest
import com.pocketnews.app.provider.isArticleId
import com.pocketnews.app.ui.navigation.PocketNewsApp
import com.pocketnews.app.ui.theme.PocketNewsTheme
import com.pocketnews.app.util.extractUrl

class MainActivity : ComponentActivity() {

    private var sharedUrl by mutableStateOf<String?>(null)
    private var savedRequest by mutableStateOf<SavedRequest?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) handleIntent(intent)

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
                PocketNewsApp(
                    openMode = current.openMode,
                    sharedUrl = sharedUrl,
                    onSharedUrlHandled = { sharedUrl = null },
                    savedRequest = savedRequest,
                    onSavedRequestHandled = { savedRequest = null },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND && intent.type?.startsWith("text/") == true) {
            sharedUrl = extractUrl(intent.getStringExtra(Intent.EXTRA_TEXT))
        }
        // From a Pocket card in PocketLauncher: the Saved list, or one saved story in the reader.
        if (intent?.action == PocketCardsContract.ACTION_OPEN_SAVED) {
            val id = runCatching { intent.getStringExtra(PocketCardsContract.EXTRA_ARTICLE_ID) }.getOrNull()?.trim()
            savedRequest = SavedRequest(id?.takeIf(::isArticleId))
        }
    }

    private companion object {
        val LIGHT_SCRIM = Color.argb(0xe6, 0xFF, 0xFF, 0xFF)
        val DARK_SCRIM = Color.argb(0x80, 0x1b, 0x1b, 0x1b)
    }
}
