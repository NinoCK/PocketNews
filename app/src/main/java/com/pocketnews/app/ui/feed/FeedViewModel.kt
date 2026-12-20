package com.pocketnews.app.ui.feed

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pocketnews.app.data.NewsRepository
import com.pocketnews.app.data.RefreshState
import com.pocketnews.app.data.model.Article
import com.pocketnews.app.data.model.Category
import com.pocketnews.app.data.model.NewsLanguage
import com.pocketnews.app.data.model.Region
import com.pocketnews.app.data.settings.SettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.Normalizer

data class FeedFilters(
    val category: Category? = null,
    val language: NewsLanguage? = null,
    val region: Region? = null,
    val query: String = "",
)

data class FeedUiState(
    val loaded: Boolean = false,
    val articles: List<Article> = emptyList(),
    val savedIds: Set<String> = emptySet(),
    val filters: FeedFilters = FeedFilters(),
    val refresh: RefreshState = RefreshState(),
    val lastRefresh: Long? = null,
    val enabledCount: Int = 0,
    val hasAnyHeadlines: Boolean = false,
    val loadImages: Boolean = true,
    val languages: List<NewsLanguage> = emptyList(),
    val categories: List<Category> = Category.entries,
    /** Regions that actually have headlines in the current tab/language (drives the region chips). */
    val regions: List<Region> = emptyList(),
)

private data class Followed(val languages: Set<NewsLanguage>, val categories: List<Category>)

fun String.searchFold(): String =
    Normalizer.normalize(lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "")

class FeedViewModel(
    private val repo: NewsRepository,
    private val settings: SettingsRepository,
) : ViewModel() {

    private val filters = MutableStateFlow(FeedFilters())

    init {
        viewModelScope.launch {
            val lang = settings.feedLanguage.first()
            if (lang != "all") filters.value = filters.value.copy(language = NewsLanguage.fromCode(lang))
            repo.refreshIfStale()
        }
    }

    private val followed = combine(repo.followedLanguages, repo.topics) { l, t -> Followed(l, t.visible) }

    private val filtered = combine(repo.feed, filters, followed) { articles, f0, fol ->
        // Filters pointing at a language/topic the user no longer follows fall back to "All".
        val f = f0.copy(category = f0.category?.takeIf { it in fol.categories })
        // With one language followed there are no chips: no filter, so the five topics keep their English.
        val language = f.language?.takeIf { it in fol.languages && fol.languages.size > 1 }
        val q = f.query.trim().searchFold()
        val pool = articles.filter { a ->
            (f.category == null || a.category == f.category) &&
                (language == null || a.language == language) &&
                (q.isEmpty() || a.title.searchFold().contains(q) || a.summary.searchFold().contains(q) ||
                    a.sourceName.searchFold().contains(q))
        }
        val regions = pool.mapTo(HashSet()) { it.region }
        val list = if (f.region == null) pool else pool.filter { it.region == f.region }
        Triple(list.take(MAX_ITEMS), articles.isNotEmpty(), Triple(f.copy(language = language), fol, regions))
    }.flowOn(Dispatchers.Default)

    val state: StateFlow<FeedUiState> = combine(
        filtered, repo.savedIds, repo.refreshState, settings.lastRefresh, repo.enabledSourceIds,
    ) { (list, any, fl), saved, refresh, last, enabled ->
        FeedUiState(
            loaded = true,
            articles = list,
            savedIds = saved,
            filters = fl.first,
            regions = (fl.third + listOfNotNull(fl.first.region)).distinct().sortedBy { it.ordinal },
            refresh = refresh,
            lastRefresh = last,
            enabledCount = repo.sources.value.count {
                it.id in enabled && it.shownFor(fl.second.languages) && it.category in fl.second.categories
            },
            hasAnyHeadlines = any,
            languages = fl.second.languages.sortedBy { it.ordinal },
            categories = fl.second.categories,
        )
    }.combine(settings.settings) { s, app -> s.copy(loadImages = app.loadMissingImages) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FeedUiState())

    fun setCategory(category: Category?) {
        filters.value = filters.value.copy(category = category)
    }

    fun setLanguage(language: NewsLanguage?) {
        filters.value = filters.value.copy(language = language)
        viewModelScope.launch { settings.setFeedLanguage(language?.code ?: "all") }
    }

    fun setRegion(region: Region?) {
        filters.value = filters.value.copy(region = region)
    }

    fun setQuery(query: String) {
        filters.value = filters.value.copy(query = query)
    }

    fun refresh() {
        repo.refreshAll()
    }

    fun toggleSave(article: Article, saved: Boolean) {
        viewModelScope.launch { repo.toggleSaved(article, saved) }
    }

    fun needImage(article: Article) {
        if (state.value.loadImages) repo.resolveImage(article)
    }

    companion object {
        private const val MAX_ITEMS = 2500
    }
}
