package com.pocketnews.app.ui.sources

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.RssFeed
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pocketnews.app.R
import com.pocketnews.app.appContainer
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.ui.res.pluralStringResource
import com.pocketnews.app.data.model.Category
import com.pocketnews.app.data.model.NewsLanguage
import com.pocketnews.app.data.model.NewsSource
import com.pocketnews.app.data.model.Region
import com.pocketnews.app.ui.components.EmptyState
import com.pocketnews.app.ui.components.LanguageFilter
import com.pocketnews.app.ui.components.LanguagePickerSheet
import com.pocketnews.app.ui.components.icon
import com.pocketnews.app.ui.components.Pill
import com.pocketnews.app.ui.components.SectionHeader
import com.pocketnews.app.ui.components.SourceAvatar
import com.pocketnews.app.ui.navigation.LocalSnackbarHost
import com.pocketnews.app.util.flagEmoji

@Composable
fun SourcesScreen(onOpenSource: (String) -> Unit) {
    val container = LocalContext.current.appContainer
    val vm: SourcesViewModel = viewModel { SourcesViewModel(container.repository) }
    val state by vm.state.collectAsStateWithLifecycle()
    val addState by vm.addState.collectAsStateWithLifecycle()
    val snackbar = LocalSnackbarHost.current
    val context = LocalContext.current

    var showAdd by rememberSaveable { mutableStateOf(false) }
    var showLanguages by rememberSaveable { mutableStateOf(false) }
    // Pin whatever is switched on now to the top each time the tab is opened.
    LaunchedEffect(Unit) { vm.resort() }
    if (showLanguages) LanguagePickerSheet(onDismiss = { showLanguages = false })
    var confirmDelete by remember { mutableStateOf<NewsSource?>(null) }
    val listState = rememberLazyListState()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val fabExpanded by remember { derivedStateOf { listState.firstVisibleItemIndex < 2 } }

    LaunchedEffect(addState) {
        val s = addState
        if (s is AddSourceState.Done) {
            showAdd = false
            vm.resetAdd()
            snackbar.showSnackbar(context.getString(R.string.source_added, s.source.name))
        }
    }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0),
        topBar = {
            MediumFlexibleTopAppBar(
                title = { Text(stringResource(R.string.title_sources), fontWeight = FontWeight.Black) },
                subtitle = { Text(stringResource(R.string.sources_enabled_of, state.enabledCount, state.totalCount)) },
                actions = {
                    TextButton(onClick = { showLanguages = true }) {
                        Icon(Icons.Rounded.Translate, null, Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(pluralStringResource(R.plurals.languages_count, state.languages.size, state.languages.size))
                    }
                },
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.topAppBarColors(scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer),
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                text = { Text(stringResource(R.string.action_add_feed)) },
                icon = { Icon(Icons.Rounded.Add, null) },
                onClick = { showAdd = true },
                expanded = fabExpanded,
            )
        },
    ) { padding ->
        LazyColumn(
            state = listState,
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(bottom = 112.dp),
        ) {
            item(key = "search") {
              Column {
                Column(Modifier.padding(horizontal = 16.dp)) {
                    OutlinedTextField(
                        value = state.query,
                        onValueChange = vm::setQuery,
                        placeholder = { Text(stringResource(R.string.search_sources_hint)) },
                        leadingIcon = { Icon(Icons.Rounded.Search, null) },
                        trailingIcon = if (state.query.isNotEmpty()) {
                            { IconButton(onClick = { vm.setQuery("") }) { Icon(Icons.Rounded.Close, stringResource(R.string.action_clear)) } }
                        } else null,
                        singleLine = true,
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(10.dp))
                }
                LanguageFilter(languages = state.languages, selected = state.language, onSelect = vm::setLanguage)
                Spacer(Modifier.height(4.dp))
              }
            }
            if (state.groups.isEmpty()) {
                item(key = "empty") {
                    EmptyState(
                        icon = Icons.Rounded.RssFeed,
                        title = stringResource(R.string.empty_no_match_title),
                        message = stringResource(R.string.empty_sources_search),
                    )
                }
            }
            state.groups.forEach { group ->
                val sources = group.sources
                val category = group.category
                val onCount = sources.count { it.id in state.enabled }
                stickyHeader(key = "grp-" + (category?.name ?: "on")) {
                    if (category == null) {
                        SectionHeader(
                            text = "${stringResource(R.string.sources_switched_on)} · $onCount",
                            icon = Icons.Rounded.CheckCircle,
                        )
                    } else {
                        SectionHeader(
                            text = "${stringResource(category.label)} · ${sources.size}",
                            icon = category.icon,
                            trailing = {
                                if (onCount < sources.size) {
                                    TextButton(onClick = { vm.setGroupEnabled(sources.map { it.id }, true) }) {
                                        Text(stringResource(R.string.action_all_on))
                                    }
                                }
                            },
                        )
                    }
                }
                items(sources, key = { "src-" + it.id }) { source ->
                    SourceRow(
                        source = source,
                        enabled = source.id in state.enabled,
                        showCategory = category == null,
                        onToggle = { vm.setEnabled(source.id, it) },
                        onClick = { onOpenSource(source.id) },
                        onDelete = { confirmDelete = source },
                        modifier = Modifier.animateItem(),
                    )
                }
            }
        }
    }

    if (showAdd) {
        AddSourceDialog(
            state = addState,
            onDismiss = { showAdd = false; vm.resetAdd() },
            onAdd = vm::addSource,
        )
    }

    confirmDelete?.let { src ->
        AlertDialog(
            onDismissRequest = { confirmDelete = null },
            icon = { Icon(Icons.Rounded.DeleteOutline, null) },
            title = { Text(stringResource(R.string.remove_source_title)) },
            text = { Text(stringResource(R.string.remove_source_message, src.name)) },
            confirmButton = {
                TextButton(onClick = { vm.removeSource(src.id); confirmDelete = null }) {
                    Text(stringResource(R.string.action_remove))
                }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = null }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
}

@Composable
private fun SourceRow(
    source: NewsSource,
    enabled: Boolean,
    showCategory: Boolean,
    onToggle: (Boolean) -> Unit,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ListItem(
        onClick = onClick,
        modifier = modifier,
        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surface),
        leadingContent = { SourceAvatar(source.id, source.name, size = 44.dp) },
        content = {
            Text(source.name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleMedium)
        },
        supportingContent = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                val extra = if (showCategory) " · " + stringResource(source.category.label) else ""
                Text("${flagEmoji(source.country)}  ${source.domain}$extra", maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false))
                Pill(
                    source.language.shortLabel,
                    MaterialTheme.colorScheme.secondaryContainer,
                    MaterialTheme.colorScheme.onSecondaryContainer,
                )
                if (source.isCustom) {
                    Pill(
                        stringResource(R.string.label_custom),
                        MaterialTheme.colorScheme.tertiaryContainer,
                        MaterialTheme.colorScheme.onTertiaryContainer,
                    )
                }
            }
        },
        trailingContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (source.isCustom) {
                    IconButton(onClick = onDelete) { Icon(Icons.Rounded.DeleteOutline, stringResource(R.string.action_remove)) }
                }
                Switch(
                    checked = enabled,
                    onCheckedChange = onToggle,
                    thumbContent = if (enabled) {
                        { Icon(Icons.Rounded.Check, null, Modifier.size(SwitchDefaults.IconSize)) }
                    } else null,
                )
            }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddSourceDialog(
    state: AddSourceState,
    onDismiss: () -> Unit,
    onAdd: (url: String, name: String?, language: NewsLanguage?, region: Region, category: Category) -> Unit,
) {
    var url by rememberSaveable { mutableStateOf("") }
    var name by rememberSaveable { mutableStateOf("") }
    var language by rememberSaveable { mutableStateOf<NewsLanguage?>(null) }
    var region by rememberSaveable { mutableStateOf(Region.WORLD) }
    var category by rememberSaveable { mutableStateOf(Category.TOP) }
    var languageMenu by remember { mutableStateOf(false) }
    val working = state is AddSourceState.Working

    AlertDialog(
        onDismissRequest = { if (!working) onDismiss() },
        icon = { Icon(Icons.Rounded.RssFeed, null) },
        title = { Text(stringResource(R.string.add_feed_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(R.string.add_feed_message), style = MaterialTheme.typography.bodyMedium)
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text(stringResource(R.string.add_feed_url)) },
                    placeholder = { Text("https://example.com/rss") },
                    singleLine = true,
                    enabled = !working,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.add_feed_name)) },
                    singleLine = true,
                    enabled = !working,
                    modifier = Modifier.fillMaxWidth(),
                )
                ExposedDropdownMenuBox(expanded = languageMenu, onExpandedChange = { languageMenu = it && !working }) {
                    OutlinedTextField(
                        value = language?.nativeName ?: stringResource(R.string.language_auto),
                        onValueChange = {},
                        readOnly = true,
                        enabled = !working,
                        label = { Text(stringResource(R.string.add_feed_language)) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = languageMenu) },
                        modifier = Modifier.fillMaxWidth()
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
                    )
                    ExposedDropdownMenu(expanded = languageMenu, onDismissRequest = { languageMenu = false }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.language_auto)) },
                            onClick = { language = null; languageMenu = false },
                        )
                        NewsLanguage.entries.forEach { l ->
                            DropdownMenuItem(
                                text = { Text("${l.nativeName}  ·  ${l.localizedName()}") },
                                onClick = { language = l; languageMenu = false },
                            )
                        }
                    }
                }
                Text(stringResource(R.string.add_feed_category), style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Category.entries.forEach { c ->
                        FilterChip(
                            selected = category == c,
                            onClick = { category = c },
                            label = { Text(stringResource(c.label)) },
                            leadingIcon = { Icon(c.icon, null, Modifier.size(FilterChipDefaults.IconSize)) },
                        )
                    }
                }
                Text(stringResource(R.string.add_feed_region), style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Region.entries.forEach { r ->
                        FilterChip(selected = region == r, onClick = { region = r }, label = { Text(stringResource(r.label)) })
                    }
                }
                if (state is AddSourceState.Failed) {
                    Text(
                        stringResource(R.string.add_feed_failed) + (state.message?.let { "\n$it" } ?: ""),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        },
        confirmButton = {
            if (working) {
                LoadingIndicator(Modifier.size(40.dp))
            } else {
                Button(
                    onClick = { onAdd(url, name.ifBlank { null }, language, region, category) },
                    enabled = url.isNotBlank(),
                    shapes = ButtonDefaults.shapes(),
                ) { Text(stringResource(R.string.action_add)) }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !working) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}
