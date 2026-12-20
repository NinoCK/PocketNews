package com.pocketnews.app.ui.sources

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pocketnews.app.data.NewsRepository
import com.pocketnews.app.data.model.Article
import com.pocketnews.app.data.model.Category
import com.pocketnews.app.data.model.NewsLanguage
import com.pocketnews.app.data.model.NewsSource
import com.pocketnews.app.data.model.Region
import com.pocketnews.app.ui.feed.searchFold
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** A block of rows in the Sources list; `category == null` is the "Switched on" block at the top. */
data class SourceGroup(val category: Category?, val sources: List<NewsSource>)

data class SourcesUiState(
    val groups: List<SourceGroup> = emptyList(),
    val enabled: Set<String> = emptySet(),
    val language: NewsLanguage? = null,
    val query: String = "",
    /** Sources available in the followed languages/topics, and how many of them are on. */
    val totalCount: Int = 0,
    val enabledCount: Int = 0,
    val languages: List<NewsLanguage> = emptyList(),
)

sealed interface AddSourceState {
    data object Idle : AddSourceState
    data object Working : AddSourceState
    data class Done(val source: NewsSource) : AddSourceState
    data class Failed(val message: String?) : AddSourceState
}

private data class SourceFilters(val language: NewsLanguage?, val query: String, val pinned: Set<String>?)

private data class Following(val languages: Set<NewsLanguage>, val categories: Set<Category>)

class SourcesViewModel(private val repo: NewsRepository) : ViewModel() {

    private val language = MutableStateFlow<NewsLanguage?>(null)
    private val query = MutableStateFlow("")

    /**
     * Which sources sit in the "Switched on" block. It's a snapshot taken when the screen opens, so
     * a row doesn't jump away the moment you flip its switch; it moves the next time you visit.
     */
    private val pinned = MutableStateFlow<Set<String>?>(null)

    private val filters = combine(language, query, pinned) { l, q, p -> SourceFilters(l, q, p) }
    private val following = combine(repo.followedLanguages, repo.fetchedCategories) { l, c -> Following(l, c) }

    val state: StateFlow<SourcesUiState> =
        combine(repo.sources, repo.enabledSourceIds, filters, following) { all, enabled, f, fol ->
            val visible = all.filter { it.shownFor(fol.languages) && it.category in fol.categories }
            val activeLang = f.language?.takeIf { it in fol.languages && fol.languages.size > 1 }
            val pin = f.pinned ?: enabled
            val fq = f.query.trim().searchFold()
            val filtered = visible.filter { s ->
                (activeLang == null || s.language == activeLang) &&
                    (fq.isEmpty() || s.name.searchFold().contains(fq) || s.domain.contains(fq))
            }
            val order = compareByDescending<NewsSource> { it.isCustom }
                .thenBy { it.language.ordinal }
                .thenBy { it.region.ordinal }
                .thenBy { it.name.searchFold() }
            val groups = buildList {
                filtered.filter { it.id in pin }
                    .sortedWith(compareBy<NewsSource> { it.category.ordinal }.then(order))
                    .takeIf { it.isNotEmpty() }?.let { add(SourceGroup(null, it)) }
                Category.entries.forEach { c ->
                    filtered.filter { it.category == c && it.id !in pin }.sortedWith(order)
                        .takeIf { it.isNotEmpty() }?.let { add(SourceGroup(c, it)) }
                }
            }
            SourcesUiState(
                groups = groups,
                enabled = enabled,
                language = activeLang,
                query = f.query,
                totalCount = visible.size,
                enabledCount = visible.count { it.id in enabled },
                languages = fol.languages.sortedBy { it.ordinal },
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SourcesUiState())

    /** Re-pins the currently switched-on sources to the top (called whenever the screen opens). */
    fun resort() {
        viewModelScope.launch { pinned.value = repo.enabledSourceIds.first() }
    }

    private val _add = MutableStateFlow<AddSourceState>(AddSourceState.Idle)
    val addState: StateFlow<AddSourceState> = _add.asStateFlow()

    fun setLanguage(l: NewsLanguage?) { language.value = l }
    fun setQuery(q: String) { query.value = q }

    fun setEnabled(id: String, enabled: Boolean) {
        viewModelScope.launch { repo.setSourceEnabled(id, enabled) }
    }

    fun setGroupEnabled(ids: List<String>, enabled: Boolean) {
        viewModelScope.launch { repo.setSourcesEnabled(ids, enabled) }
    }

    fun addSource(url: String, name: String?, language: NewsLanguage?, region: Region, category: Category) {
        if (_add.value is AddSourceState.Working) return
        _add.value = AddSourceState.Working
        viewModelScope.launch {
            _add.value = runCatching { repo.addCustomSource(url, name, language, region, category) }
                .fold({ AddSourceState.Done(it) }, { AddSourceState.Failed(it.message) })
            resort()
        }
    }

    fun resetAdd() { _add.value = AddSourceState.Idle }

    fun removeSource(id: String) {
        viewModelScope.launch { repo.removeCustomSource(id) }
    }
}

data class SourceFeedUiState(
    val source: NewsSource? = null,
    val articles: List<Article> = emptyList(),
    val savedIds: Set<String> = emptySet(),
    val enabled: Boolean = false,
    val loading: Boolean = false,
    val error: Boolean = false,
)

class SourceFeedViewModel(private val sourceId: String, private val repo: NewsRepository) : ViewModel() {
    private val loading = MutableStateFlow(true)
    private val error = MutableStateFlow(false)

    val state: StateFlow<SourceFeedUiState> = combine(
        repo.sourceFeed(sourceId), repo.savedIds, repo.enabledSourceIds.map { sourceId in it }, loading, error,
    ) { items, saved, enabled, l, e ->
        SourceFeedUiState(repo.source(sourceId), items, saved, enabled, l, e)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SourceFeedUiState(source = repo.source(sourceId)))

    init { refresh() }

    fun refresh() {
        loading.value = true
        viewModelScope.launch {
            error.value = repo.refreshSource(sourceId).isFailure
            loading.value = false
        }
    }

    fun setEnabled(enabled: Boolean) {
        viewModelScope.launch { repo.setSourceEnabled(sourceId, enabled) }
    }

    fun toggleSave(article: Article, saved: Boolean) {
        viewModelScope.launch { repo.toggleSaved(article, saved) }
    }

    fun needImage(article: Article) = repo.resolveImage(article)
}
