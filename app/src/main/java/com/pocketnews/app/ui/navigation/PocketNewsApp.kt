package com.pocketnews.app.ui.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import com.pocketnews.app.ui.components.LocalNow
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.pocketnews.app.R
import com.pocketnews.app.appContainer
import com.pocketnews.app.data.model.Article
import com.pocketnews.app.data.settings.OpenMode
import com.pocketnews.app.pocketcards.SavedRequest
import com.pocketnews.app.ui.feed.FeedScreen
import com.pocketnews.app.ui.reader.ReaderScreen
import com.pocketnews.app.ui.saved.SavedScreen
import com.pocketnews.app.ui.settings.SettingsScreen
import com.pocketnews.app.ui.sources.SourceFeedScreen
import com.pocketnews.app.ui.sources.SourcesScreen
import com.pocketnews.app.util.openInBrowser
import kotlinx.serialization.Serializable
import kotlin.reflect.KClass

val LocalSnackbarHost = staticCompositionLocalOf<SnackbarHostState> { error("SnackbarHostState not provided") }

@Serializable data object FeedRoute
@Serializable data object SourcesRoute
@Serializable data object SavedRoute
@Serializable data object SettingsRoute
@Serializable data class ReaderRoute(val id: String)
@Serializable data class SourceFeedRoute(val id: String)

private enum class Tab(val route: Any, val routeClass: KClass<*>, val label: Int, val icon: ImageVector, val selectedIcon: ImageVector) {
    Feed(FeedRoute, FeedRoute::class, R.string.tab_headlines, Icons.Outlined.Newspaper, Icons.Rounded.Newspaper),
    Sources(SourcesRoute, SourcesRoute::class, R.string.tab_sources, Icons.Outlined.Public, Icons.Rounded.Public),
    Saved(SavedRoute, SavedRoute::class, R.string.tab_saved, Icons.Outlined.BookmarkBorder, Icons.Rounded.Bookmark),
}

private fun NavHostController.switchTab(tab: Tab) = navigate(tab.route) {
    popUpTo(graph.findStartDestination().id) { saveState = true }
    launchSingleTop = true
    restoreState = true
}

@Composable
fun PocketNewsApp(
    openMode: OpenMode,
    sharedUrl: String?,
    onSharedUrlHandled: () -> Unit,
    savedRequest: SavedRequest?,
    onSavedRequestHandled: () -> Unit,
) {
    val nav = rememberNavController()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    val repo = context.appContainer.repository
    val backStack by nav.currentBackStackEntryAsState()
    val destination = backStack?.destination
    val currentTab = Tab.entries.firstOrNull { t -> destination?.hasRoute(t.routeClass) == true }

    val openArticle: (Article) -> Unit = { a ->
        if (openMode == OpenMode.BROWSER) context.openInBrowser(a.link) else nav.navigate(ReaderRoute(a.id))
    }
    // Saved stories always open in the reader so they work offline.
    val openSaved: (Article) -> Unit = { a -> nav.navigate(ReaderRoute(a.id)) }

    // "Share → PocketNews" from any browser or app saves the page for later.
    // The work runs in its own scope: clearing [sharedUrl] must not cancel it.
    val shareScope = rememberCoroutineScope()
    LaunchedEffect(sharedUrl) {
        val url = sharedUrl ?: return@LaunchedEffect
        onSharedUrlHandled()
        shareScope.launch {
            val progress = launch {
                snackbar.showSnackbar(context.getString(R.string.saving_shared_link), duration = SnackbarDuration.Indefinite)
            }
            val saved = runCatching { repo.saveFromUrl(url) }.getOrNull()
            progress.cancel()
            if (saved == null) {
                snackbar.showSnackbar(context.getString(R.string.saving_shared_failed))
            } else {
                val result = snackbar.showSnackbar(
                    context.getString(R.string.saved_shared_link, saved.title),
                    actionLabel = context.getString(R.string.action_read),
                    duration = SnackbarDuration.Long,
                )
                if (result == SnackbarResult.ActionPerformed) nav.navigate(ReaderRoute(saved.id))
            }
        }
    }

    // A Pocket card in PocketLauncher opens the Saved list, or one saved story in the reader.
    LaunchedEffect(savedRequest) {
        val request = savedRequest ?: return@LaunchedEffect
        onSavedRequestHandled()
        nav.switchTab(Tab.Saved)
        request.articleId?.let { nav.navigate(ReaderRoute(it)) }
    }

    val now by produceState(System.currentTimeMillis()) {
        while (true) {
            delay(30_000)
            value = System.currentTimeMillis()
        }
    }

    CompositionLocalProvider(LocalSnackbarHost provides snackbar, LocalNow provides now) {
        Scaffold(
            contentWindowInsets = WindowInsets(0),
            snackbarHost = { SnackbarHost(snackbar) },
            bottomBar = {
                AnimatedVisibility(
                    visible = currentTab != null,
                    enter = slideInVertically { it } + fadeIn(),
                    exit = slideOutVertically { it } + fadeOut(),
                ) {
                    ShortNavigationBar {
                        Tab.entries.forEach { tab ->
                            val selected = tab == currentTab
                            ShortNavigationBarItem(
                                selected = selected,
                                onClick = { if (!selected) nav.switchTab(tab) },
                                icon = { Icon(if (selected) tab.selectedIcon else tab.icon, null) },
                                label = { Text(stringResource(tab.label)) },
                            )
                        }
                    }
                }
            },
        ) { padding ->
            NavHost(
                navController = nav,
                startDestination = FeedRoute,
                modifier = Modifier.padding(bottom = padding.calculateBottomPadding()),
                enterTransition = { fadeIn(tween(260)) + scaleIn(tween(320), initialScale = 0.96f) },
                exitTransition = { fadeOut(tween(160)) },
                popEnterTransition = { fadeIn(tween(240)) },
                popExitTransition = { fadeOut(tween(180)) + scaleOut(tween(220), targetScale = 0.96f) },
            ) {
                composable<FeedRoute> {
                    FeedScreen(
                        onOpenArticle = openArticle,
                        onOpenSettings = { nav.navigate(SettingsRoute) },
                        onManageSources = { nav.switchTab(Tab.Sources) },
                    )
                }
                composable<SourcesRoute> {
                    SourcesScreen(onOpenSource = { nav.navigate(SourceFeedRoute(it)) })
                }
                composable<SavedRoute> {
                    SavedScreen(onOpenArticle = openSaved)
                }
                composable<SettingsRoute>(
                    enterTransition = { slideInHorizontally(tween(320)) { it / 3 } + fadeIn(tween(260)) },
                    popExitTransition = { slideOutHorizontally(tween(260)) { it / 3 } + fadeOut(tween(200)) },
                ) {
                    SettingsScreen(onBack = { nav.popBackStack() })
                }
                composable<SourceFeedRoute>(
                    enterTransition = { slideInHorizontally(tween(320)) { it / 3 } + fadeIn(tween(260)) },
                    popExitTransition = { slideOutHorizontally(tween(260)) { it / 3 } + fadeOut(tween(200)) },
                ) { entry ->
                    SourceFeedScreen(
                        sourceId = entry.toRoute<SourceFeedRoute>().id,
                        onBack = { nav.popBackStack() },
                        onOpenArticle = openArticle,
                    )
                }
                composable<ReaderRoute>(
                    enterTransition = { slideInVertically(tween(340)) { it / 6 } + fadeIn(tween(260)) },
                    popExitTransition = { slideOutVertically(tween(260)) { it / 6 } + fadeOut(tween(200)) },
                ) { entry ->
                    ReaderScreen(articleId = entry.toRoute<ReaderRoute>().id, onBack = { nav.popBackStack() })
                }
            }
        }
    }
}
