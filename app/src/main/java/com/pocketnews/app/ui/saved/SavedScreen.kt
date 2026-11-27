package com.pocketnews.app.ui.saved

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pocketnews.app.R
import com.pocketnews.app.appContainer
import com.pocketnews.app.data.NewsRepository
import com.pocketnews.app.data.model.Article
import com.pocketnews.app.data.model.ContentStatus
import com.pocketnews.app.data.model.NewsLanguage
import com.pocketnews.app.data.model.SavedArticle
import com.pocketnews.app.ui.components.ArticleImage
import com.pocketnews.app.ui.components.EmptyState
import com.pocketnews.app.ui.components.LanguageFilter
import com.pocketnews.app.ui.components.icon
import com.pocketnews.app.data.model.Category
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import com.pocketnews.app.ui.components.Pill
import com.pocketnews.app.ui.components.SourceLine
import com.pocketnews.app.ui.feed.searchFold
import com.pocketnews.app.ui.navigation.LocalSnackbarHost
import com.pocketnews.app.ui.components.relativeTimeText
import com.pocketnews.app.util.shareText
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SavedUiState(
    val loaded: Boolean = false,
    val items: List<SavedArticle> = emptyList(),
    val total: Int = 0,
    val offline: Int = 0,
    val language: NewsLanguage? = null,
    val query: String = "",
    val category: Category? = null,
    /** Languages and sections that actually occur among saved stories (for the filters). */
    val languages: List<NewsLanguage> = emptyList(),
    val categories: List<Category> = emptyList(),
)

class SavedViewModel(private val repo: NewsRepository) : ViewModel() {
    private val language = MutableStateFlow<NewsLanguage?>(null)
    private val category = MutableStateFlow<Category?>(null)
    private val query = MutableStateFlow("")

    val state: StateFlow<SavedUiState> = combine(repo.saved, language, category, query) { all, lang, cat, q ->
        val fq = q.trim().searchFold()
        val items = all.filter { s ->
            (lang == null || s.article.language == lang) &&
                (cat == null || s.article.category == cat) &&
                (fq.isEmpty() || s.article.title.searchFold().contains(fq) || s.article.sourceName.searchFold().contains(fq) ||
                    s.note.orEmpty().searchFold().contains(fq) || s.article.summary.searchFold().contains(fq))
        }
        SavedUiState(
            loaded = true,
            items = items,
            total = all.size,
            offline = all.count { it.contentStatus == ContentStatus.READY },
            language = lang,
            query = q,
            category = cat,
            languages = all.map { it.article.language }.distinct().sortedBy { it.ordinal },
            categories = all.map { it.article.category }.distinct().sortedBy { it.ordinal },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SavedUiState())

    fun setLanguage(l: NewsLanguage?) { language.value = l }
    fun setCategory(c: Category?) { category.value = c }
    fun setQuery(q: String) { query.value = q }
    fun delete(item: SavedArticle) = viewModelScope.launch { repo.unsave(item.article.id) }
    fun restore(item: SavedArticle) = viewModelScope.launch { repo.restoreSaved(item) }
}

@Composable
fun SavedScreen(onOpenArticle: (Article) -> Unit) {
    val context = LocalContext.current
    val container = context.appContainer
    val vm: SavedViewModel = viewModel { SavedViewModel(container.repository) }
    val state by vm.state.collectAsStateWithLifecycle()
    val snackbar = LocalSnackbarHost.current
    val scope = rememberCoroutineScope()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    var searching by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0),
        topBar = {
            LargeFlexibleTopAppBar(
                title = { Text(stringResource(R.string.title_saved), fontWeight = FontWeight.Black) },
                subtitle = {
                    Text(
                        pluralStringResource(R.plurals.saved_count, state.total, state.total) + " · " +
                            stringResource(R.string.saved_offline_count, state.offline),
                    )
                },
                actions = {
                    if (state.total > 0) {
                        IconButton(onClick = { searching = !searching; if (!searching) vm.setQuery("") }) {
                            Icon(if (searching) Icons.Rounded.Close else Icons.Rounded.Search, stringResource(R.string.action_search))
                        }
                        IconButton(onClick = {
                            val text = state.items.joinToString("\n\n") { s ->
                                buildString {
                                    append(s.article.title).append('\n')
                                    append(s.article.sourceName).append(" — ").append(s.article.link)
                                    s.note?.let { append("\n✎ ").append(it) }
                                }
                            }
                            context.shareText(context.getString(R.string.share_list_subject), text)
                        }) { Icon(Icons.Rounded.Share, stringResource(R.string.action_share_list)) }
                    }
                },
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.topAppBarColors(scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer),
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (state.total > 0) {
                item(key = "filters") {
                    Column {
                        if (searching) {
                            OutlinedTextField(
                                value = state.query,
                                onValueChange = vm::setQuery,
                                placeholder = { Text(stringResource(R.string.search_saved_hint)) },
                                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                                singleLine = true,
                                shape = CircleShape,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(Modifier.height(10.dp))
                        }
                        LanguageFilter(
                            languages = state.languages,
                            selected = state.language,
                            onSelect = vm::setLanguage,
                            contentPadding = PaddingValues(0.dp),
                        )
                        if (state.categories.size > 1) {
                            Spacer(Modifier.height(8.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                item {
                                    FilterChip(
                                        selected = state.category == null,
                                        onClick = { vm.setCategory(null) },
                                        label = { Text(stringResource(R.string.cat_all)) },
                                        shape = CircleShape,
                                    )
                                }
                                items(state.categories, key = { it.name }) { c ->
                                    FilterChip(
                                        selected = state.category == c,
                                        onClick = { vm.setCategory(if (state.category == c) null else c) },
                                        label = { Text(stringResource(c.label)) },
                                        leadingIcon = { Icon(c.icon, null, Modifier.size(FilterChipDefaults.IconSize)) },
                                        shape = CircleShape,
                                    )
                                }
                            }
                        }
                    }
                }
            }
            if (state.loaded && state.total == 0) {
                item(key = "empty") {
                    EmptyState(
                        icon = Icons.Rounded.BookmarkAdded,
                        title = stringResource(R.string.empty_saved_title),
                        message = stringResource(R.string.empty_saved_message),
                    )
                }
            } else if (state.loaded && state.items.isEmpty()) {
                item(key = "nomatch") {
                    EmptyState(
                        icon = Icons.Rounded.Search,
                        title = stringResource(R.string.empty_no_match_title),
                        message = stringResource(R.string.empty_saved_no_match),
                    )
                }
            }
            items(state.items, key = { it.article.id }) { item ->
                val dismissState = rememberSwipeToDismissBoxState()
                SwipeToDismissBox(
                    state = dismissState,
                    modifier = Modifier.animateItem(),
                    backgroundContent = {
                        val active = dismissState.dismissDirection != SwipeToDismissBoxValue.Settled
                        Box(
                            Modifier.fillMaxSize()
                                .clip(MaterialTheme.shapes.large)
                                .background(if (active) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surface)
                                .padding(horizontal = 24.dp),
                            contentAlignment = if (dismissState.dismissDirection == SwipeToDismissBoxValue.StartToEnd) {
                                Alignment.CenterStart
                            } else Alignment.CenterEnd,
                        ) {
                            if (active) {
                                Icon(Icons.Rounded.DeleteOutline, null, tint = MaterialTheme.colorScheme.onErrorContainer)
                            }
                        }
                    },
                    onDismiss = {
                        vm.delete(item)
                        scope.launch {
                            val result = snackbar.showSnackbar(
                                context.getString(R.string.removed_from_saved),
                                actionLabel = context.getString(R.string.action_undo),
                                duration = SnackbarDuration.Short,
                            )
                            if (result == SnackbarResult.ActionPerformed) vm.restore(item)
                        }
                    },
                ) {
                    SavedCard(item, onClick = { onOpenArticle(item.article) })
                }
            }
        }
    }
}

@Composable
private fun SavedCard(item: SavedArticle, onClick: () -> Unit) {
    val a = item.article
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            ArticleImage(a, Modifier.size(84.dp).clip(MaterialTheme.shapes.medium), placeholderAvatarSize = 42.dp)
            Column(Modifier.weight(1f)) {
                SourceLine(a)
                Spacer(Modifier.height(4.dp))
                Text(a.title, style = MaterialTheme.typography.titleMedium, maxLines = 3, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    when (item.contentStatus) {
                        ContentStatus.READY -> Pill(
                            stringResource(R.string.badge_offline),
                            MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                        ContentStatus.PENDING -> Pill(
                            stringResource(R.string.badge_downloading),
                            MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                        ContentStatus.FAILED -> Pill(
                            stringResource(R.string.badge_online_only),
                            MaterialTheme.colorScheme.surfaceContainerHighest, MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        stringResource(R.string.saved_ago, relativeTimeText(item.savedAt).replaceFirstChar { it.lowercase() }),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
                item.note?.let { note ->
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(Icons.Rounded.EditNote, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            note,
                            style = MaterialTheme.typography.bodySmall,
                            fontStyle = FontStyle.Italic,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
