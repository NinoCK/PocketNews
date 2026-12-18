package com.pocketnews.app.ui.feed

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pocketnews.app.R
import com.pocketnews.app.appContainer
import com.pocketnews.app.data.model.Article
import androidx.compose.material.icons.rounded.Translate
import com.pocketnews.app.ui.components.ArticleCard
import com.pocketnews.app.ui.components.CategoryTabs
import com.pocketnews.app.ui.components.LanguagePickerSheet
import com.pocketnews.app.ui.components.TopicsPickerSheet
import com.pocketnews.app.ui.components.appBarColor
import com.pocketnews.app.ui.components.EmptyState
import com.pocketnews.app.ui.components.HeroArticleCard
import com.pocketnews.app.ui.components.LanguageFilter
import com.pocketnews.app.ui.components.RegionChips
import com.pocketnews.app.ui.components.SectionHeader
import com.pocketnews.app.ui.navigation.LocalSnackbarHost
import com.pocketnews.app.util.DayBucket
import com.pocketnews.app.util.dayBucket
import com.pocketnews.app.ui.components.relativeTimeText
import kotlinx.coroutines.launch

@Composable
fun FeedScreen(
    onOpenArticle: (Article) -> Unit,
    onOpenSettings: () -> Unit,
    onManageSources: () -> Unit,
) {
    val container = LocalContext.current.appContainer
    val vm: FeedViewModel = viewModel { FeedViewModel(container.repository, container.settings) }
    val state by vm.state.collectAsStateWithLifecycle()
    val snackbar = LocalSnackbarHost.current
    val context = LocalContext.current

    var searching by rememberSaveable { mutableStateOf(false) }
    var showLanguages by rememberSaveable { mutableStateOf(false) }
    val listState = rememberLazyListState()
    if (showLanguages) LanguagePickerSheet(onDismiss = { showLanguages = false })
    var showTopics by rememberSaveable { mutableStateOf(false) }
    if (showTopics) TopicsPickerSheet(onDismiss = { showTopics = false })
    val scope = rememberCoroutineScope()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val pullState = rememberPullToRefreshState()

    // Tell the user once per refresh if some outlets could not be reached.
    LaunchedEffect(state.refresh.finishedAt) {
        val failed = state.refresh.failedSourceIds.size
        if (state.refresh.finishedAt != null && failed > 0 && state.refresh.total > 0) {
            snackbar.showSnackbar(context.resources.getQuantityString(R.plurals.sources_failed, failed, failed))
        }
    }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0),
        topBar = {
            Column {
                if (searching) {
                    SearchBarTop(
                        query = state.filters.query,
                        onQuery = vm::setQuery,
                        onClose = { vm.setQuery(""); searching = false },
                    )
                } else {
                    LargeFlexibleTopAppBar(
                        title = { Text(stringResource(R.string.app_name), fontWeight = FontWeight.Black) },
                        subtitle = { Text(statusLine(state)) },
                        actions = {
                            IconButton(onClick = { searching = true }) {
                                Icon(Icons.Rounded.Search, stringResource(R.string.action_search))
                            }
                            IconButton(onClick = { showLanguages = true }) {
                                Icon(Icons.Rounded.Translate, stringResource(R.string.languages_title))
                            }
                            IconButton(onClick = onOpenSettings) {
                                Icon(Icons.Rounded.Settings, stringResource(R.string.title_settings))
                            }
                        },
                        scrollBehavior = scrollBehavior,
                        colors = TopAppBarDefaults.topAppBarColors(scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer),
                    )
                }
                CategoryTabs(
                    categories = state.categories,
                    selected = state.filters.category,
                    onSelect = { vm.setCategory(it); scope.launch { listState.scrollToItem(0) } },
                    onEdit = { showTopics = true },
                    containerColor = if (searching) MaterialTheme.colorScheme.surface else appBarColor(scrollBehavior),
                )
            }
        },
        floatingActionButton = {
            val showTop by remember { derivedStateOf { listState.firstVisibleItemIndex > 6 } }
            AnimatedVisibility(showTop, enter = scaleIn() + fadeIn(), exit = scaleOut() + fadeOut()) {
                FloatingActionButton(onClick = { scope.launch { listState.animateScrollToItem(0) } }) {
                    Icon(Icons.Rounded.ArrowUpward, stringResource(R.string.action_back_to_top))
                }
            }
        },
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = state.refresh.running,
            onRefresh = vm::refresh,
            state = pullState,
            modifier = Modifier.padding(padding).fillMaxSize(),
            indicator = {
                PullToRefreshDefaults.LoadingIndicator(
                    state = pullState,
                    isRefreshing = state.refresh.running,
                    modifier = Modifier.align(Alignment.TopCenter),
                )
            },
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item(key = "filters", contentType = "filters") {
                    Column(Modifier.padding(top = 12.dp)) {
                        LanguageFilter(
                            languages = state.languages,
                            selected = state.filters.language,
                            onSelect = vm::setLanguage,
                        )
                        if (state.languages.size > 1) Spacer(Modifier.height(8.dp))
                        if (state.regions.size > 1 || state.filters.region != null) {
                            RegionChips(selected = state.filters.region, onSelect = vm::setRegion, available = state.regions)
                        }
                        AnimatedVisibility(state.refresh.running && state.refresh.total > 0) {
                            Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                                LinearWavyProgressIndicator(
                                    progress = { state.refresh.done / state.refresh.total.coerceAtLeast(1).toFloat() },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    stringResource(R.string.refreshing_progress, state.refresh.done, state.refresh.total),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                when {
                    !state.loaded -> Unit
                    state.enabledCount == 0 -> item(key = "no-sources") {
                        EmptyState(
                            icon = Icons.Rounded.Newspaper,
                            title = stringResource(R.string.empty_no_sources_title),
                            message = stringResource(R.string.empty_no_sources_message),
                            action = {
                                Button(onClick = onManageSources, shapes = ButtonDefaults.shapes()) {
                                    Text(stringResource(R.string.action_choose_sources))
                                }
                            },
                        )
                    }
                    state.articles.isEmpty() && state.hasAnyHeadlines -> item(key = "no-match") {
                        val filtered = state.filters.region != null || state.filters.language != null ||
                            state.filters.category != null
                        EmptyState(
                            icon = Icons.Rounded.SearchOff,
                            title = stringResource(R.string.empty_no_match_title),
                            message = stringResource(
                                if (filtered && state.filters.query.isBlank()) R.string.empty_filter_message
                                else R.string.empty_no_match_message,
                            ),
                            action = if (filtered && state.filters.query.isBlank()) {
                                {
                                    Button(onClick = onManageSources, shapes = ButtonDefaults.shapes()) {
                                        Text(stringResource(R.string.action_choose_sources))
                                    }
                                }
                            } else null,
                        )
                    }
                    state.articles.isEmpty() && !state.refresh.running -> item(key = "empty") {
                        EmptyState(
                            icon = Icons.Rounded.Newspaper,
                            title = stringResource(R.string.empty_feed_title),
                            message = stringResource(R.string.empty_feed_message),
                            action = {
                                Button(onClick = vm::refresh, shapes = ButtonDefaults.shapes()) {
                                    Text(stringResource(R.string.action_refresh))
                                }
                            },
                        )
                    }
                    else -> {
                        val hero = state.articles.firstOrNull { it.imageUrl != null && state.filters.query.isBlank() }
                        if (hero != null) {
                            item(key = "hero-" + hero.id, contentType = "hero") {
                                HeroArticleCard(
                                    article = hero,
                                    saved = hero.id in state.savedIds,
                                    onClick = { onOpenArticle(hero) },
                                    onToggleSave = { vm.toggleSave(hero, hero.id in state.savedIds) },
                                    onNeedImage = vm::needImage,
                                    modifier = Modifier.padding(horizontal = 16.dp).animateItem(),
                                )
                            }
                        }
                        val rest = state.articles.filter { it.id != hero?.id }
                        val groups = rest.groupBy { dayBucket(it.publishedAt) }
                        for (bucket in DayBucket.entries) {
                            val items = groups[bucket] ?: continue
                            stickyHeader(key = "h-" + bucket.name, contentType = "header") {
                                SectionHeader(bucketLabel(bucket, items.size))
                            }
                            items(items, key = { it.id }, contentType = { "article" }) { article ->
                                val saved = article.id in state.savedIds
                                ArticleCard(
                                    article = article,
                                    saved = saved,
                                    onClick = { onOpenArticle(article) },
                                    onToggleSave = { vm.toggleSave(article, saved) },
                                    onNeedImage = vm::needImage,
                                    modifier = Modifier.padding(horizontal = 16.dp).animateItem(),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun bucketLabel(bucket: DayBucket, count: Int): String {
    val label = when (bucket) {
        DayBucket.TODAY -> stringResource(R.string.bucket_today)
        DayBucket.YESTERDAY -> stringResource(R.string.bucket_yesterday)
        DayBucket.EARLIER -> stringResource(R.string.bucket_earlier)
        DayBucket.UNDATED -> stringResource(R.string.bucket_undated)
    }
    return "$label · $count"
}

@Composable
private fun statusLine(state: FeedUiState): String = when {
    state.refresh.running -> stringResource(R.string.status_refreshing)
    state.lastRefresh != null && state.lastRefresh > 0 ->
        stringResource(R.string.status_updated, relativeTimeText(state.lastRefresh).replaceFirstChar { it.lowercase() }) + " · " +
            pluralStringResource(R.plurals.sources_count, state.enabledCount, state.enabledCount)
    else -> pluralStringResource(R.plurals.sources_count, state.enabledCount, state.enabledCount)
}

@Composable
private fun SearchBarTop(query: String, onQuery: (String) -> Unit, onClose: () -> Unit) {
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(Unit) { focus.requestFocus() }
    TopAppBar(
        navigationIcon = {
            IconButton(onClick = onClose) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.action_back))
            }
        },
        title = {
            TextField(
                value = query,
                onValueChange = onQuery,
                placeholder = { Text(stringResource(R.string.search_headlines_hint)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                ),
                modifier = Modifier.fillMaxWidth().focusRequester(focus),
            )
        },
        actions = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQuery("") }) { Icon(Icons.Rounded.Close, stringResource(R.string.action_clear)) }
            }
        },
    )
}
