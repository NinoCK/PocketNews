package com.pocketnews.app.ui.components

import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material.icons.rounded.TheaterComedy
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Tab
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.LeadingIconTab
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pocketnews.app.R
import com.pocketnews.app.appContainer
import com.pocketnews.app.data.model.Category
import com.pocketnews.app.data.model.NewsLanguage
import kotlinx.coroutines.launch

val Category.icon: ImageVector
    get() = when (this) {
        Category.TOP -> Icons.Rounded.Newspaper
        Category.WORLD -> Icons.Rounded.Public
        Category.POLITICS -> Icons.Rounded.AccountBalance
        Category.BUSINESS -> Icons.AutoMirrored.Rounded.TrendingUp
        Category.TECH -> Icons.Rounded.Memory
        Category.SCIENCE -> Icons.Rounded.Science
        Category.HEALTH -> Icons.Rounded.HealthAndSafety
        Category.SPORTS -> Icons.Rounded.SportsSoccer
        Category.CULTURE -> Icons.Rounded.TheaterComedy
    }

/** Container colour matching a flexible top app bar as it collapses, so tabs blend with it. */
@Composable
fun appBarColor(scrollBehavior: TopAppBarScrollBehavior): Color {
    val fraction = FastOutLinearInEasing.transform(scrollBehavior.state.collapsedFraction)
    return lerp(MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.surfaceContainer, fraction)
}

/**
 * Newspaper-style section tabs: All · the topics the user chose · a trailing "edit" tab that
 * opens the topic picker.
 */
@Composable
fun CategoryTabs(
    categories: List<Category>,
    selected: Category?,
    onSelect: (Category?) -> Unit,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
) {
    val options: List<Category?> = listOf(null) + categories
    PrimaryScrollableTabRow(
        selectedTabIndex = options.indexOf(selected).coerceAtLeast(0),
        modifier = modifier,
        containerColor = containerColor,
        edgePadding = 12.dp,
    ) {
        options.forEach { cat ->
            LeadingIconTab(
                selected = cat == selected,
                onClick = { onSelect(cat) },
                text = { Text(stringResource(cat?.label ?: R.string.cat_all), maxLines = 1) },
                icon = { Icon(cat?.icon ?: Icons.Rounded.AutoAwesome, null, Modifier.size(18.dp)) },
                selectedContentColor = MaterialTheme.colorScheme.primary,
                unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Tab(
            selected = false,
            onClick = onEdit,
            icon = { Icon(Icons.Rounded.Tune, stringResource(R.string.topics_edit), Modifier.size(20.dp)) },
            unselectedContentColor = MaterialTheme.colorScheme.primary,
        )
    }
}

/**
 * "Topics": choose which sections appear as tabs. Hidden topics are left out of the headlines and
 * their sources aren't downloaded, so it also saves data.
 */
@Composable
fun TopicsPickerSheet(onDismiss: () -> Unit) {
    val container = LocalContext.current.appContainer
    val visible by container.settings.visibleCategories.collectAsStateWithLifecycle(Category.entries.toSet())
    val sources by container.repository.sources.collectAsStateWithLifecycle()
    val followed by container.settings.followedLanguages.collectAsStateWithLifecycle(NewsLanguage.DEFAULT_SELECTED)
    val counts = remember(sources, followed) {
        sources.filter { it.language in followed }.groupingBy { it.category }.eachCount()
    }
    val scope = rememberCoroutineScope()
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(Modifier.padding(horizontal = 24.dp)) {
            Text(stringResource(R.string.topics_title), style = MaterialTheme.typography.headlineSmallEmphasized)
            Spacer(Modifier.height(6.dp))
            Text(
                stringResource(R.string.topics_message),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
        }
        LazyColumn(contentPadding = PaddingValues(bottom = 32.dp)) {
            items(Category.entries, key = { it.name }) { cat ->
                val checked = cat in visible
                ListItem(
                    onClick = { scope.launch { container.repository.setCategoryVisible(cat, !checked) } },
                    colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    leadingContent = {
                        Surface(
                            shape = CircleShape,
                            color = if (checked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHighest,
                            contentColor = if (checked) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(40.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) { Icon(cat.icon, null, Modifier.size(22.dp)) }
                        }
                    },
                    supportingContent = {
                        val n = counts[cat] ?: 0
                        Text(pluralStringResource(R.plurals.sources_count, n, n))
                    },
                    trailingContent = { Checkbox(checked = checked, onCheckedChange = null) },
                ) {
                    Text(stringResource(cat.label), style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}

/**
 * "My languages": pick which languages news is shown in. Following a language switches on its
 * recommended outlets; at least one language always stays selected.
 */
@Composable
fun LanguagePickerSheet(onDismiss: () -> Unit) {
    val container = LocalContext.current.appContainer
    val followed by container.settings.followedLanguages.collectAsStateWithLifecycle(NewsLanguage.DEFAULT_SELECTED)
    val sources by container.repository.sources.collectAsStateWithLifecycle()
    val counts = remember(sources) { sources.groupingBy { it.language }.eachCount() }
    val scope = rememberCoroutineScope()
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(Modifier.padding(horizontal = 24.dp)) {
            Text(stringResource(R.string.languages_title), style = MaterialTheme.typography.headlineSmallEmphasized)
            Spacer(Modifier.height(6.dp))
            Text(
                stringResource(R.string.languages_message),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
        }
        LazyColumn(contentPadding = PaddingValues(bottom = 32.dp)) {
            items(NewsLanguage.entries, key = { it.code }) { lang ->
                val checked = lang in followed
                val locked = checked && followed.size == 1
                ListItem(
                    onClick = {
                        if (!locked) scope.launch { container.repository.setLanguageFollowed(lang, !checked) }
                    },
                    colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    leadingContent = {
                        Surface(
                            shape = CircleShape,
                            color = if (checked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHighest,
                            contentColor = if (checked) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(40.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(lang.shortLabel, style = MaterialTheme.typography.labelLargeEmphasized)
                            }
                        }
                    },
                    supportingContent = {
                        val n = counts[lang] ?: 0
                        Text(lang.localizedName() + " · " + pluralStringResource(R.plurals.sources_count, n, n))
                    },
                    trailingContent = { Checkbox(checked = checked, onCheckedChange = null, enabled = !locked) },
                ) {
                    Text(lang.nativeName, style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}
