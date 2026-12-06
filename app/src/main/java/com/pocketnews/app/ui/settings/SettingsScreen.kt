package com.pocketnews.app.ui.settings

import android.app.LocaleManager
import android.os.Build
import android.os.LocaleList
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ChromeReaderMode
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pocketnews.app.BuildConfig
import com.pocketnews.app.R
import com.pocketnews.app.appContainer
import com.pocketnews.app.data.feed.SourceCatalog
import com.pocketnews.app.data.settings.AppSettings
import com.pocketnews.app.data.settings.OpenMode
import com.pocketnews.app.data.settings.ThemeMode
import com.pocketnews.app.ui.navigation.LocalSnackbarHost
import kotlinx.coroutines.launch
import androidx.compose.material.icons.rounded.Translate
import com.pocketnews.app.data.model.NewsLanguage
import com.pocketnews.app.ui.components.LanguagePickerSheet
import com.pocketnews.app.ui.components.TopicsPickerSheet
import com.pocketnews.app.data.model.TopicTabs
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.OpenInBrowser
import com.pocketnews.app.util.BrowserChoice

@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val container = context.appContainer
    val settingsRepo = container.settings
    val settings by settingsRepo.settings.collectAsStateWithLifecycle(AppSettings())
    val scope = rememberCoroutineScope()
    val snackbar = LocalSnackbarHost.current
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    var confirmClear by remember { mutableStateOf(false) }
    var showLanguages by remember { mutableStateOf(false) }
    val followed by settingsRepo.followedLanguages.collectAsStateWithLifecycle(NewsLanguage.DEFAULT_SELECTED)
    if (showLanguages) LanguagePickerSheet(onDismiss = { showLanguages = false })
    var showTopics by remember { mutableStateOf(false) }
    val topics by settingsRepo.topics.collectAsStateWithLifecycle(TopicTabs())
    if (showTopics) TopicsPickerSheet(onDismiss = { showTopics = false })

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            MediumFlexibleTopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.action_back)) }
                },
                title = { Text(stringResource(R.string.title_settings), fontWeight = FontWeight.Black) },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { padding ->
        LazyColumn(
            Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                SettingsGroup(stringResource(R.string.settings_appearance)) {
                    SettingLabel(Icons.Rounded.DarkMode, stringResource(R.string.settings_theme))
                    Segmented(
                        options = listOf(
                            ThemeMode.SYSTEM to stringResource(R.string.theme_system),
                            ThemeMode.LIGHT to stringResource(R.string.theme_light),
                            ThemeMode.DARK to stringResource(R.string.theme_dark),
                        ),
                        selected = settings.themeMode,
                        onSelect = { scope.launch { settingsRepo.setThemeMode(it) } },
                    )
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        SwitchRow(
                            icon = Icons.Rounded.Palette,
                            title = stringResource(R.string.settings_dynamic_color),
                            subtitle = stringResource(R.string.settings_dynamic_color_sub),
                            checked = settings.dynamicColor,
                            onChange = { scope.launch { settingsRepo.setDynamicColor(it) } },
                        )
                    }
                }
            }

            item {
                SettingsGroup(stringResource(R.string.settings_news_languages)) {
                    ListItem(
                        onClick = { showLanguages = true },
                        leadingContent = { Icon(Icons.Rounded.Translate, null) },
                        supportingContent = {
                            Text(followed.sortedBy { it.ordinal }.joinToString(" · ") { it.nativeName })
                        },
                        trailingContent = {
                            TextButton(onClick = { showLanguages = true }) { Text(stringResource(R.string.action_choose)) }
                        },
                        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    ) { Text(stringResource(R.string.settings_news_languages_sub)) }
                }
            }

            item {
                SettingsGroup(stringResource(R.string.settings_topics)) {
                    ListItem(
                        onClick = { showTopics = true },
                        leadingContent = { Icon(Icons.Rounded.Tune, null) },
                        supportingContent = {
                            Text(
                                if (topics.hidden.isEmpty()) stringResource(R.string.topics_all_shown)
                                else topics.visible.map { stringResource(it.label) }.joinToString(" · "),
                            )
                        },
                        trailingContent = {
                            TextButton(onClick = { showTopics = true }) { Text(stringResource(R.string.action_choose)) }
                        },
                        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    ) { Text(stringResource(R.string.settings_topics_sub)) }
                }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                item {
                    val localeManager = remember { context.getSystemService(LocaleManager::class.java) }
                    var current by remember {
                        mutableStateOf(localeManager?.applicationLocales?.takeIf { !it.isEmpty }?.get(0)?.language ?: "")
                    }
                    SettingsGroup(stringResource(R.string.settings_app_language)) {
                        SettingLabel(Icons.Rounded.Language, stringResource(R.string.settings_app_language_sub))
                        Segmented(
                            options = listOf(
                                "" to stringResource(R.string.theme_system),
                                "el" to "Ελληνικά",
                                "en" to "English",
                                "fr" to "Français",
                            ),
                            selected = current,
                            onSelect = { tag ->
                                current = tag
                                localeManager?.applicationLocales =
                                    if (tag.isEmpty()) LocaleList.getEmptyLocaleList() else LocaleList.forLanguageTags(tag)
                                // The launcher's tabs show PocketNews's labels: tell it they changed.
                                container.feedNotifier.topicsChanged()
                                container.pocketCardsNotifier.languageChanged()
                            },
                        )
                    }
                }
            }

            item {
                SettingsGroup(stringResource(R.string.settings_reading)) {
                    SettingLabel(Icons.AutoMirrored.Rounded.ChromeReaderMode, stringResource(R.string.settings_open_in))
                    Segmented(
                        options = listOf(
                            OpenMode.READER to stringResource(R.string.open_reader),
                            OpenMode.BROWSER to stringResource(R.string.open_browser),
                        ),
                        selected = settings.openMode,
                        onSelect = { scope.launch { settingsRepo.setOpenMode(it) } },
                    )
                    var defaultBrowser by remember { mutableStateOf(BrowserChoice.useDefaultBrowser(context)) }
                    SwitchRow(
                        icon = Icons.Rounded.OpenInBrowser,
                        title = stringResource(R.string.settings_default_browser),
                        subtitle = stringResource(R.string.settings_default_browser_sub),
                        checked = defaultBrowser,
                        onChange = {
                            defaultBrowser = it
                            BrowserChoice.setUseDefaultBrowser(context, it)
                        },
                    )
                    SwitchRow(
                        icon = Icons.Rounded.Image,
                        title = stringResource(R.string.settings_missing_images),
                        subtitle = stringResource(R.string.settings_missing_images_sub),
                        checked = settings.loadMissingImages,
                        onChange = { scope.launch { settingsRepo.setLoadMissingImages(it) } },
                    )
                }
            }

            item {
                SettingsGroup(stringResource(R.string.settings_launcher)) {
                    val showSaved by settingsRepo.pocketCardsEnabled.collectAsStateWithLifecycle(false)
                    SwitchRow(
                        icon = Icons.Rounded.Bookmark,
                        title = stringResource(R.string.settings_pocket_cards),
                        subtitle = stringResource(R.string.settings_pocket_cards_sub),
                        checked = showSaved,
                        onChange = { scope.launch { settingsRepo.setPocketCardsEnabled(it) } },
                    )
                }
            }

            item {
                SettingsGroup(stringResource(R.string.settings_data)) {
                    ListItem(
                        leadingContent = { Icon(Icons.Rounded.CleaningServices, null) },
                        content = { Text(stringResource(R.string.settings_clear_cache)) },
                        supportingContent = { Text(stringResource(R.string.settings_clear_cache_sub)) },
                        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        modifier = Modifier.fillMaxWidth(),
                        trailingContent = {
                            TextButton(onClick = { confirmClear = true }) { Text(stringResource(R.string.action_clear)) }
                        },
                    )
                }
            }

            item {
                SettingsGroup(stringResource(R.string.settings_about)) {
                    ListItem(
                        leadingContent = { Icon(Icons.Rounded.Public, null) },
                        content = { Text("PocketNews ${BuildConfig.VERSION_NAME}") },
                        supportingContent = {
                            Text(stringResource(R.string.about_text, SourceCatalog.sources.size, NewsLanguage.entries.size))
                        },
                        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    )
                    ListItem(
                        leadingContent = { Icon(Icons.Rounded.IosShare, null) },
                        content = { Text(stringResource(R.string.tip_share_title)) },
                        supportingContent = { Text(stringResource(R.string.tip_share_text)) },
                        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    )
                }
            }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            icon = { Icon(Icons.Rounded.CleaningServices, null) },
            title = { Text(stringResource(R.string.settings_clear_cache)) },
            text = { Text(stringResource(R.string.clear_cache_confirm)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmClear = false
                    scope.launch {
                        container.repository.clearHeadlineCache()
                        snackbar.showSnackbar(context.getString(R.string.cache_cleared))
                    }
                }) { Text(stringResource(R.string.action_clear)) }
            },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
}

@Composable
private fun SettingsGroup(title: String, content: @Composable () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.extraLarge,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(vertical = 14.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.titleSmallEmphasized,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 20.dp),
            )
            Spacer(Modifier.height(6.dp))
            content()
        }
    }
}

@Composable
private fun SettingLabel(icon: ImageVector, text: String) {
    Row(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
        Icon(icon, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.size(12.dp))
        Text(text, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun <T> Segmented(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
    ) {
        options.forEachIndexed { index, (value, label) ->
            ToggleButton(
                checked = value == selected,
                onCheckedChange = { onSelect(value) },
                shapes = when (index) {
                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                    options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                },
                contentPadding = PaddingValues(horizontal = 6.dp),
                modifier = Modifier.weight(1f).semantics { role = Role.RadioButton },
            ) {
                Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun SwitchRow(icon: ImageVector, title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    ListItem(
        leadingContent = { Icon(icon, null) },
        content = { Text(title) },
        supportingContent = { Text(subtitle) },
        trailingContent = {
            Switch(
                checked = checked,
                onCheckedChange = onChange,
                thumbContent = if (checked) {
                    { Icon(Icons.Rounded.Check, null, Modifier.size(SwitchDefaults.IconSize)) }
                } else null,
            )
        },
        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    )
}
