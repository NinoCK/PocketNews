package com.pocketnews.app.ui.reader

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pocketnews.app.data.NewsRepository
import com.pocketnews.app.data.model.Article
import com.pocketnews.app.data.model.ContentBlock
import com.pocketnews.app.data.model.ContentStatus
import com.pocketnews.app.data.reader.ReadableArticle
import com.pocketnews.app.data.settings.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ReaderUiState(
    val article: Article? = null,
    val notFound: Boolean = false,
    val loading: Boolean = true,
    val failed: Boolean = false,
    val blocks: List<ContentBlock> = emptyList(),
    val imageUrl: String? = null,
    val author: String? = null,
    val saved: Boolean = false,
    val offlineCopy: Boolean = false,
    val note: String? = null,
    val textScale: Float = 1f,
)

class ReaderViewModel(
    private val articleId: String,
    private val repo: NewsRepository,
    private val settings: SettingsRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(ReaderUiState())
    val state: StateFlow<ReaderUiState> = _state.asStateFlow()
    private var readable: ReadableArticle? = null

    init {
        viewModelScope.launch {
            _state.update { it.copy(textScale = settings.settings.first().readerTextScale) }
            val article = repo.findArticle(articleId)
            if (article == null) {
                _state.update { it.copy(notFound = true, loading = false) }
                return@launch
            }
            _state.update { it.copy(article = article, imageUrl = article.imageUrl, author = article.author) }

            // Keep the saved status (and note) live.
            launch {
                repo.observeSaved(articleId).collect { saved ->
                    _state.update { s ->
                        s.copy(
                            saved = saved != null,
                            note = saved?.note,
                            offlineCopy = saved?.contentStatus == ContentStatus.READY,
                            blocks = if (saved?.contentStatus == ContentStatus.READY && s.blocks.isEmpty()) saved.content else s.blocks,
                            loading = if (saved?.contentStatus == ContentStatus.READY) false else s.loading,
                        )
                    }
                }
            }

            val saved = repo.observeSaved(articleId).first()
            if (saved?.contentStatus == ContentStatus.READY && saved.content.isNotEmpty()) {
                _state.update { it.copy(blocks = saved.content, loading = false) }
            } else {
                load()
            }
        }
    }

    fun load() {
        val article = _state.value.article ?: return
        _state.update { it.copy(loading = true, failed = false) }
        viewModelScope.launch {
            val result = runCatching { repo.loadReadable(article.link) }
            val r = result.getOrNull()
            readable = r
            _state.update { s ->
                s.copy(
                    loading = false,
                    failed = r == null || r.blocks.isEmpty(),
                    blocks = r?.blocks?.takeIf { it.isNotEmpty() } ?: s.blocks,
                    imageUrl = s.imageUrl ?: r?.imageUrl,
                    author = s.author ?: r?.author,
                )
            }
            // Upgrade an already-saved article to an offline copy.
            if (r != null && r.blocks.isNotEmpty() && _state.value.saved && !_state.value.offlineCopy) {
                repo.save(article, r)
            }
        }
    }

    fun toggleSave() {
        val article = _state.value.article ?: return
        viewModelScope.launch {
            if (_state.value.saved) repo.unsave(article.id) else repo.save(article, readable)
        }
    }

    fun saveNote(note: String) {
        val article = _state.value.article ?: return
        viewModelScope.launch {
            if (!_state.value.saved) repo.save(article, readable)
            repo.setNote(article.id, note)
        }
    }

    fun cycleTextScale() {
        val next = when (_state.value.textScale) {
            in 0f..0.95f -> 1f
            in 0.95f..1.05f -> 1.15f
            in 1.05f..1.2f -> 1.3f
            else -> 0.9f
        }
        _state.update { it.copy(textScale = next) }
        viewModelScope.launch { settings.setReaderTextScale(next) }
    }
}
