package com.pocketnews.app.ui.sources

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pocketnews.app.R
import com.pocketnews.app.appContainer
import com.pocketnews.app.data.model.Article
import com.pocketnews.app.ui.components.ArticleCard
import com.pocketnews.app.ui.components.EmptyState
import com.pocketnews.app.ui.components.SourceAvatar
import com.pocketnews.app.util.flagEmoji

@Composable
fun SourceFeedScreen(sourceId: String, onBack: () -> Unit, onOpenArticle: (Article) -> Unit) {
    val container = LocalContext.current.appContainer
    val vm: SourceFeedViewModel = viewModel(key = "source-$sourceId") { SourceFeedViewModel(sourceId, container.repository) }
    val state by vm.state.collectAsStateWithLifecycle()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val pullState = rememberPullToRefreshState()
    val source = state.source

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            MediumFlexibleTopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.action_back)) }
                },
                title = { Text(source?.name.orEmpty(), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                subtitle = {
                    if (source != null) Text("${flagEmoji(source.country)}  ${source.domain} · ${source.language.nativeName}")
                },
                actions = {
                    if (source != null) SourceAvatar(source.id, source.name, Modifier.padding(end = 12.dp), size = 36.dp)
                },
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.topAppBarColors(scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer),
            )
        },
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = state.loading,
            onRefresh = vm::refresh,
            state = pullState,
            modifier = Modifier.padding(padding).fillMaxSize(),
            indicator = {
                PullToRefreshDefaults.LoadingIndicator(pullState, state.loading, Modifier.align(Alignment.TopCenter))
            },
        ) {
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item(key = "toggle") {
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.Start) {
                        ToggleButton(checked = state.enabled, onCheckedChange = vm::setEnabled) {
                            Icon(if (state.enabled) Icons.Rounded.Check else Icons.Rounded.Add, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(if (state.enabled) R.string.source_in_feed else R.string.source_add_to_feed))
                        }
                    }
                }
                if (state.articles.isEmpty() && !state.loading) {
                    item(key = "empty") {
                        EmptyState(
                            icon = Icons.Rounded.CloudOff,
                            title = stringResource(if (state.error) R.string.source_error_title else R.string.empty_feed_title),
                            message = stringResource(if (state.error) R.string.source_error_message else R.string.empty_feed_message),
                        )
                    }
                }
                items(state.articles, key = { it.id }) { article ->
                    val saved = article.id in state.savedIds
                    ArticleCard(
                        article = article,
                        saved = saved,
                        onClick = { onOpenArticle(article) },
                        onToggleSave = { vm.toggleSave(article, saved) },
                        onNeedImage = vm::needImage,
                        modifier = Modifier.animateItem(),
                    )
                }
            }
        }
    }
}
