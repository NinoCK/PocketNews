package com.pocketnews.app.ui.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.animation.core.animate
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pocketnews.app.R
import com.pocketnews.app.appContainer
import com.pocketnews.app.data.model.Article
import com.pocketnews.app.data.model.ContentBlock
import com.pocketnews.app.data.model.NewsLanguage
import com.pocketnews.app.ui.components.ArticleImage
import com.pocketnews.app.ui.components.EmptyState
import com.pocketnews.app.ui.components.Pill
import com.pocketnews.app.ui.components.SourceAvatar
import com.pocketnews.app.ui.navigation.LocalSnackbarHost
import com.pocketnews.app.ui.theme.readerBodyStyle
import com.pocketnews.app.util.copyToClipboard
import com.pocketnews.app.util.flagEmoji
import com.pocketnews.app.util.fullDateTime
import com.pocketnews.app.util.openInBrowser
import com.pocketnews.app.util.readingMinutes
import com.pocketnews.app.util.shareArticle
import com.pocketnews.app.util.translateUrl
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.ui.unit.sp

@Composable
fun ReaderScreen(articleId: String, onBack: () -> Unit) {
    val context = LocalContext.current
    val container = context.appContainer
    val vm: ReaderViewModel = viewModel(key = "reader-$articleId") {
        ReaderViewModel(articleId, container.repository, container.settings)
    }
    val state by vm.state.collectAsStateWithLifecycle()
    val followed by container.settings.followedLanguages.collectAsStateWithLifecycle(NewsLanguage.DEFAULT_SELECTED)
    val snackbar = LocalSnackbarHost.current
    val scope = rememberCoroutineScope()
    val toolbarHide = remember { HideOnScrollState() }
    val primary = MaterialTheme.colorScheme.surface

    var menuOpen by remember { mutableStateOf(false) }
    var editingNote by rememberSaveable { mutableStateOf(false) }
    val article = state.article

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.action_back)) }
                },
                title = {
                    if (article != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SourceAvatar(article.sourceId, article.sourceName, size = 30.dp)
                            Spacer(Modifier.width(10.dp))
                            Text(article.sourceName, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                },
                actions = {
                    if (article != null) {
                        IconButton(onClick = { context.openInBrowser(article.link, primary) }) {
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, stringResource(R.string.action_open_browser))
                        }
                        Box {
                            IconButton(onClick = { menuOpen = true }) { Icon(Icons.Rounded.MoreVert, stringResource(R.string.action_more)) }
                            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                translateTargets(followed, article.language).forEach { target ->
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.action_translate_to, target.nativeName)) },
                                        leadingIcon = { Icon(Icons.Rounded.Translate, null) },
                                        onClick = {
                                            menuOpen = false
                                            context.openInBrowser(translateUrl(article.link, target.code), primary)
                                        },
                                    )
                                }
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.action_copy_link)) },
                                    leadingIcon = { Icon(Icons.Rounded.ContentCopy, null) },
                                    onClick = {
                                        menuOpen = false
                                        context.copyToClipboard(article.title, article.link)
                                        scope.launch { snackbar.showSnackbar(context.getString(R.string.link_copied)) }
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.action_text_size)) },
                                    leadingIcon = { Icon(Icons.Rounded.FormatSize, null) },
                                    onClick = { vm.cycleTextScale() },
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
            )
        },
    ) { padding ->
        if (state.notFound || article == null) {
            Box(Modifier.padding(padding).fillMaxSize(), contentAlignment = Alignment.Center) {
                if (state.notFound) {
                    EmptyState(
                        icon = Icons.Rounded.ErrorOutline,
                        title = stringResource(R.string.reader_not_found_title),
                        message = stringResource(R.string.reader_not_found_message),
                    )
                } else {
                    ContainedLoadingIndicator()
                }
            }
            return@Scaffold
        }

        Box(Modifier.padding(padding).fillMaxSize()) {
            ArticleBody(
                state = state,
                article = article,
                onRetry = vm::load,
                onOpenOriginal = { context.openInBrowser(article.link, primary) },
                onEditNote = { editingNote = true },
                modifier = Modifier.nestedScroll(toolbarHide.connection),
            )

            HorizontalFloatingToolbar(
                expanded = true,
                colors = FloatingToolbarDefaults.vibrantFloatingToolbarColors(),
                floatingActionButton = {
                    FloatingToolbarDefaults.VibrantFloatingActionButton(onClick = {
                        val wasSaved = state.saved
                        vm.toggleSave()
                        scope.launch {
                            snackbar.showSnackbar(
                                context.getString(if (wasSaved) R.string.removed_from_saved else R.string.added_to_saved),
                            )
                        }
                    }) {
                        Icon(
                            if (state.saved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            stringResource(if (state.saved) R.string.action_unsave else R.string.action_save),
                        )
                    }
                },
                modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding()
                    .offset(y = -FloatingToolbarDefaults.ScreenOffset)
                    .onGloballyPositioned { coords ->
                        // Hide distance = from the toolbar's top edge to the bottom of the window,
                        // so it clears the nav-bar inset and screen offset too.
                        val rootHeight = coords.findRootCoordinates().size.height
                        // Measured before graphicsLayer, so this is the resting (shown) position.
                        val top = coords.positionInRoot().y
                        toolbarHide.limit = (rootHeight - top).coerceAtLeast(0f)
                    }
                    .graphicsLayer { translationY = toolbarHide.offset },
            ) {
                IconButton(onClick = { editingNote = true }) {
                    Icon(Icons.Rounded.EditNote, stringResource(R.string.action_note))
                }
                IconButton(onClick = { context.shareArticle(article.title, article.link) }) {
                    Icon(Icons.Rounded.Share, stringResource(R.string.action_share))
                }
                IconButton(onClick = vm::cycleTextScale) {
                    Icon(Icons.Rounded.FormatSize, stringResource(R.string.action_text_size))
                }
                IconButton(onClick = { context.openInBrowser(article.link, primary) }) {
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, stringResource(R.string.action_open_browser))
                }
            }
        }
    }

    if (editingNote && article != null) {
        NoteDialog(
            initial = state.note.orEmpty(),
            onDismiss = { editingNote = false },
            onSave = { vm.saveNote(it); editingNote = false },
        )
    }
}

/**
 * Scroll-linked hide for the reader's floating toolbar. Material's exitAlways behaviour only
 * slides the toolbar by its own height, which leaves it parked behind the navigation bar;
 * this slides it by [limit], the full distance to the bottom of the window.
 */
@Stable
private class HideOnScrollState {
    /** 0 = fully shown, [limit] = fully off-screen. */
    var offset by mutableFloatStateOf(0f)
    var limit by mutableFloatStateOf(0f)

    val connection = object : NestedScrollConnection {
        override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
            offset = (offset - consumed.y).coerceIn(0f, limit)
            return Offset.Zero
        }

        override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
            val target = if (offset > limit / 2f) limit else 0f
            if (offset != target) animate(offset, target) { value, _ -> offset = value }
            return Velocity.Zero
        }
    }
}

@Composable
private fun ArticleBody(
    state: ReaderUiState,
    article: Article,
    onRetry: () -> Unit,
    onOpenOriginal: () -> Unit,
    onEditNote: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bodyStyle = readerBodyStyle(state.textScale)
    val words = remember(state.blocks) { state.blocks.sumOf { it.text.split(' ').size } }
    val displayArticle = article.copy(imageUrl = state.imageUrl)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 140.dp),
    ) {
        if (displayArticle.imageUrl != null) {
            item(key = "image") {
                ArticleImage(
                    displayArticle,
                    Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(MaterialTheme.shapes.extraLarge),
                    placeholderAvatarSize = 80.dp,
                )
                Spacer(Modifier.height(18.dp))
            }
        }
        item(key = "meta") {
            FlowRow(itemVerticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(flagEmoji(article.country), fontSize = 14.sp)
                Pill(
                    article.language.nativeName,
                    MaterialTheme.colorScheme.secondaryContainer,
                    MaterialTheme.colorScheme.onSecondaryContainer,
                )
                Pill(
                    stringResource(article.category.label),
                    MaterialTheme.colorScheme.tertiaryContainer,
                    MaterialTheme.colorScheme.onTertiaryContainer,
                )
                Pill(
                    stringResource(article.region.label),
                    MaterialTheme.colorScheme.surfaceContainerHighest,
                    MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (state.offlineCopy) {
                    Icon(Icons.Rounded.OfflinePin, stringResource(R.string.badge_offline), Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.tertiary)
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(article.title, style = MaterialTheme.typography.headlineMediumEmphasized)
            Spacer(Modifier.height(10.dp))
            val byline = listOfNotNull(
                state.author?.let { stringResource(R.string.by_author, it) },
                fullDateTime(article.publishedAt).takeIf { it.isNotEmpty() },
                if (words > 60) stringResource(R.string.reading_minutes, readingMinutes(words)) else null,
            ).joinToString(" · ")
            if (byline.isNotEmpty()) {
                Text(byline, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(16.dp))
        }
        state.note?.let { note ->
            item(key = "note") {
                Surface(
                    onClick = onEditNote,
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(Modifier.padding(16.dp)) {
                        Icon(Icons.Rounded.EditNote, null)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(stringResource(R.string.label_your_note), style = MaterialTheme.typography.labelLargeEmphasized)
                            Spacer(Modifier.height(2.dp))
                            Text(note, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }

        when {
            state.blocks.isNotEmpty() -> {
                items(state.blocks.size, key = { "b$it" }) { i ->
                    when (val block = state.blocks[i]) {
                        is ContentBlock.Heading -> Text(
                            block.text,
                            style = MaterialTheme.typography.titleLargeEmphasized,
                            modifier = Modifier.padding(top = 10.dp, bottom = 8.dp),
                        )
                        is ContentBlock.Quote -> Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        ) {
                            Row(Modifier.padding(16.dp).height(IntrinsicSize.Min)) {
                                Box(
                                    Modifier.width(4.dp).fillMaxHeight()
                                        .background(MaterialTheme.colorScheme.primary, MaterialTheme.shapes.extraSmall),
                                )
                                Spacer(Modifier.width(12.dp))
                                Text(block.text, style = bodyStyle.copy(fontStyle = FontStyle.Italic))
                            }
                        }
                        is ContentBlock.Paragraph -> Text(
                            block.text,
                            style = bodyStyle,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(bottom = 14.dp),
                        )
                    }
                }
            }
            state.loading -> item(key = "loading") {
                Column(Modifier.fillMaxWidth().padding(vertical = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    ContainedLoadingIndicator(Modifier.size(64.dp))
                    Spacer(Modifier.height(14.dp))
                    Text(stringResource(R.string.reader_loading), style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            else -> item(key = "failed") {
                if (article.summary.isNotBlank()) {
                    Text(article.summary, style = bodyStyle, modifier = Modifier.padding(bottom = 16.dp))
                }
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(18.dp)) {
                        Text(stringResource(R.string.reader_failed_title), style = MaterialTheme.typography.titleMediumEmphasized)
                        Spacer(Modifier.height(4.dp))
                        Text(stringResource(R.string.reader_failed_message), style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = onRetry) { Text(stringResource(R.string.action_retry)) }
                            TextButton(onClick = onOpenOriginal) { Text(stringResource(R.string.action_open_original)) }
                        }
                    }
                }
            }
        }

        item(key = "footer") {
            Spacer(Modifier.height(20.dp))
            OutlinedButton(onClick = onOpenOriginal, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.read_on_site, com.pocketnews.app.data.model.domainOf(article.link)),
                    maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

/** Translation targets: the app's own language first, then the languages the user follows. */
private fun translateTargets(followed: Set<NewsLanguage>, articleLanguage: NewsLanguage): List<NewsLanguage> {
    val ui = NewsLanguage.entries.firstOrNull { it.code == java.util.Locale.getDefault().language }
    return (listOfNotNull(ui) + followed.sortedBy { it.ordinal }).distinct().filter { it != articleLanguage }
}

@Composable
private fun NoteDialog(initial: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var text by rememberSaveable { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.EditNote, null) },
        title = { Text(stringResource(R.string.note_title)) },
        text = {
            Column {
                Text(stringResource(R.string.note_message), style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    minLines = 3,
                    maxLines = 8,
                    placeholder = { Text(stringResource(R.string.note_hint)) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = { TextButton(onClick = { onSave(text) }) { Text(stringResource(R.string.action_save_note)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}
