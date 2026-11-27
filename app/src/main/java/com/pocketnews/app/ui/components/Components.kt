package com.pocketnews.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.FilledTonalIconToggleButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.SubcomposeAsyncImage
import com.pocketnews.app.R
import com.pocketnews.app.data.model.Article
import com.pocketnews.app.data.model.NewsLanguage
import com.pocketnews.app.data.model.Region
import com.pocketnews.app.util.flagEmoji
import com.pocketnews.app.util.relativeTime

// ── Source avatar: an expressive shape per outlet ────────────────────────

private val avatarShapes = listOf(
    MaterialShapes.Cookie9Sided, MaterialShapes.Sunny, MaterialShapes.Clover4Leaf, MaterialShapes.Pentagon,
    MaterialShapes.Cookie6Sided, MaterialShapes.Gem, MaterialShapes.SoftBurst, MaterialShapes.Flower,
    MaterialShapes.Puffy, MaterialShapes.Cookie4Sided, MaterialShapes.Arch, MaterialShapes.Clover8Leaf,
)

private fun stableHash(s: String) = s.hashCode() and 0x7fffffff

fun initialsOf(name: String): String {
    val words = name.replace(Regex("[·|:()]"), " ").split(' ')
        .filter { it.isNotBlank() && it.first().isLetterOrDigit() }
        .filterNot { it.lowercase() in setOf("the", "le", "la", "les", "l'", "η", "το", "τα", "ο", "des", "de") }
    return when {
        words.isEmpty() -> name.take(1).uppercase()
        words.size == 1 -> words[0].take(2).replaceFirstChar { it.uppercase() }
        else -> (words[0].take(1) + words[1].take(1)).uppercase()
    }
}

@Composable
fun SourceAvatar(sourceId: String, name: String, modifier: Modifier = Modifier, size: Dp = 40.dp) {
    val h = stableHash(sourceId)
    val shape = avatarShapes[h % avatarShapes.size].toShape()
    val scheme = MaterialTheme.colorScheme
    val (bg, fg) = when (h % 5) {
        0 -> scheme.primaryContainer to scheme.onPrimaryContainer
        1 -> scheme.tertiaryContainer to scheme.onTertiaryContainer
        2 -> scheme.secondaryContainer to scheme.onSecondaryContainer
        3 -> scheme.primary to scheme.onPrimary
        else -> scheme.tertiary to scheme.onTertiary
    }
    Box(
        modifier.size(size).clip(shape).background(bg),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            initialsOf(name),
            color = fg,
            fontWeight = FontWeight.Black,
            fontSize = (size.value * 0.34f).sp,
            maxLines = 1,
        )
    }
}

// ── Images ───────────────────────────────────────────────────────────────

@Composable
fun ArticleImage(
    article: Article,
    modifier: Modifier = Modifier,
    placeholderAvatarSize: Dp = 44.dp,
) {
    val placeholder = @Composable {
        Box(
            Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainerHighest),
            contentAlignment = Alignment.Center,
        ) { SourceAvatar(article.sourceId, article.sourceName, size = placeholderAvatarSize) }
    }
    if (article.imageUrl == null) {
        Box(modifier) { placeholder() }
    } else {
        SubcomposeAsyncImage(
            model = article.imageUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerHighest),
            loading = { placeholder() },
            error = { placeholder() },
        )
    }
}

// ── Save toggle with shape morph ─────────────────────────────────────────

/** Current time, ticking every 30 s so "5 min ago" labels stay fresh. */
val LocalNow = compositionLocalOf { System.currentTimeMillis() }

@Composable
fun relativeTimeText(time: Long?): String {
    val now = LocalNow.current
    // The shared clock ticks every 30 s, so a fresh timestamp can be slightly "in the future".
    if (time != null && time > 0 && now - time < 60_000) return stringResource(R.string.just_now)
    return relativeTime(time, now)
}

@Composable
fun SaveToggle(saved: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    FilledTonalIconToggleButton(
        checked = saved,
        onCheckedChange = { onToggle() },
        shapes = IconButtonDefaults.toggleableShapes(),
        colors = IconButtonDefaults.filledTonalIconToggleButtonColors(
            checkedContainerColor = MaterialTheme.colorScheme.primary,
            checkedContentColor = MaterialTheme.colorScheme.onPrimary,
        ),
        modifier = modifier,
    ) {
        Icon(
            if (saved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
            contentDescription = stringResource(if (saved) R.string.action_unsave else R.string.action_save),
        )
    }
}

// ── Article cards ────────────────────────────────────────────────────────

@Composable
fun SourceLine(article: Article, modifier: Modifier = Modifier, showTime: Boolean = true) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Text(flagEmoji(article.country), fontSize = 12.sp)
        Spacer(Modifier.width(6.dp))
        Text(
            article.sourceName,
            style = MaterialTheme.typography.labelMediumEmphasized,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        val time = relativeTimeText(article.publishedAt)
        if (showTime && time.isNotEmpty()) {
            Text(
                "  ·  $time",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun ArticleCard(
    article: Article,
    saved: Boolean,
    onClick: () -> Unit,
    onToggleSave: () -> Unit,
    onNeedImage: (Article) -> Unit,
    modifier: Modifier = Modifier,
) {
    LaunchedEffect(article.id, article.imageResolved) { if (!article.imageResolved) onNeedImage(article) }
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Column(Modifier.weight(1f)) {
                SourceLine(article)
                Spacer(Modifier.height(6.dp))
                Text(
                    article.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                )
                if (article.summary.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        article.summary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                ArticleImage(
                    article,
                    Modifier.size(92.dp).clip(MaterialTheme.shapes.medium),
                    placeholderAvatarSize = 46.dp,
                )
                Spacer(Modifier.height(8.dp))
                SaveToggle(saved, onToggleSave)
            }
        }
    }
}

@Composable
fun HeroArticleCard(
    article: Article,
    saved: Boolean,
    onClick: () -> Unit,
    onToggleSave: () -> Unit,
    onNeedImage: (Article) -> Unit,
    modifier: Modifier = Modifier,
) {
    LaunchedEffect(article.id, article.imageResolved) { if (!article.imageResolved) onNeedImage(article) }
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column {
            Box {
                ArticleImage(
                    article,
                    Modifier.fillMaxWidth().aspectRatio(16f / 9f),
                    placeholderAvatarSize = 88.dp,
                )
                Surface(
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = CircleShape,
                    modifier = Modifier.padding(14.dp),
                ) {
                    Text(
                        stringResource(R.string.label_top_story),
                        style = MaterialTheme.typography.labelLargeEmphasized,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
            Column(Modifier.padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 10.dp)) {
                SourceLine(article)
                Spacer(Modifier.height(8.dp))
                Text(
                    article.title,
                    style = MaterialTheme.typography.headlineSmallEmphasized,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                )
                if (article.summary.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        article.summary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    SaveToggle(saved, onToggleSave)
                }
            }
        }
    }
}

// ── Filters ──────────────────────────────────────────────────────────────

/**
 * A check mark that grows in/out horizontally with the Expressive spatial spring, so the label next
 * to it glides instead of jumping. When one button is selected and another deselected, both
 * animate together with the same spring.
 */
@Composable
fun AnimatedCheck(visible: Boolean, size: Dp = 18.dp, gap: Dp = 6.dp) {
    val motion = MaterialTheme.motionScheme
    AnimatedVisibility(
        visible = visible,
        enter = expandHorizontally(motion.fastSpatialSpec(), expandFrom = Alignment.Start) +
            fadeIn(motion.fastEffectsSpec()) +
            scaleIn(motion.fastSpatialSpec(), initialScale = 0.3f),
        exit = shrinkHorizontally(motion.fastSpatialSpec(), shrinkTowards = Alignment.Start) +
            fadeOut(motion.fastEffectsSpec()) +
            scaleOut(motion.fastSpatialSpec(), targetScale = 0.3f),
    ) {
        Row {
            Icon(Icons.Rounded.Check, null, Modifier.size(size))
            Spacer(Modifier.width(gap))
        }
    }
}

/**
 * Language filter for the languages the user follows. Up to three languages render as a connected
 * Expressive button group (All · Ελληνικά · English · Français); more scroll horizontally.
 */
@Composable
fun LanguageFilter(
    languages: List<NewsLanguage>,
    selected: NewsLanguage?,
    onSelect: (NewsLanguage?) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp),
) {
    if (languages.size <= 1) return
    if (languages.size > 3) {
        LazyRow(
            modifier = modifier.fillMaxWidth(),
            contentPadding = contentPadding,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            item(key = "all") {
                ToggleButton(
                    checked = selected == null,
                    onCheckedChange = { onSelect(null) },
                    modifier = Modifier.semantics { role = Role.RadioButton },
                ) {
                    AnimatedCheck(selected == null, size = 16.dp, gap = 4.dp)
                    Text(stringResource(R.string.filter_all), maxLines = 1)
                }
            }
            items(languages, key = { it.code }) { lang ->
                ToggleButton(
                    checked = selected == lang,
                    onCheckedChange = { onSelect(lang) },
                    modifier = Modifier.semantics { role = Role.RadioButton },
                ) {
                    AnimatedCheck(selected == lang, size = 16.dp, gap = 4.dp)
                    Text(lang.nativeName, maxLines = 1)
                }
            }
        }
        return
    }
    val options: List<NewsLanguage?> = listOf(null) + languages
    Row(
        modifier.fillMaxWidth().padding(contentPadding),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
    ) {
        options.forEachIndexed { index, lang ->
            val checked = selected == lang
            ToggleButton(
                checked = checked,
                onCheckedChange = { onSelect(lang) },
                shapes = when (index) {
                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                    options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                },
                contentPadding = PaddingValues(horizontal = 6.dp),
                modifier = Modifier.weight(if (lang == null) 0.8f else 1f).semantics { role = Role.RadioButton },
            ) {
                AnimatedCheck(checked, size = 16.dp, gap = 3.dp)
                Text(
                    lang?.nativeName ?: stringResource(R.string.filter_all),
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@Composable
fun RegionChips(
    selected: Region?,
    onSelect: (Region?) -> Unit,
    modifier: Modifier = Modifier,
    available: List<Region> = Region.entries,
) {
    LazyRow(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            FilterChip(
                selected = selected == null,
                onClick = { onSelect(null) },
                label = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AnimatedCheck(selected == null, size = FilterChipDefaults.IconSize)
                        Text(stringResource(R.string.filter_all_regions))
                    }
                },
                shape = CircleShape,
            )
        }
        items(available, key = { it.name }) { region ->
            FilterChip(
                selected = selected == region,
                onClick = { onSelect(if (selected == region) null else region) },
                label = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AnimatedCheck(selected == region, size = FilterChipDefaults.IconSize)
                        Text(stringResource(region.label))
                    }
                },
                shape = CircleShape,
            )
        }
    }
}

// ── Empty states ─────────────────────────────────────────────────────────

@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
) {
    val spin = rememberInfiniteTransition(label = "empty-spin")
    val rotation by spin.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(24_000, easing = LinearEasing)),
        label = "empty-rot",
    )
    Column(
        modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Box(
                Modifier.size(132.dp)
                    .graphicsLayer { rotationZ = rotation }
                    .clip(MaterialShapes.Cookie12Sided.toShape())
                    .background(MaterialTheme.colorScheme.primaryContainer),
            )
            Icon(icon, null, Modifier.size(52.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
        }
        Spacer(Modifier.height(24.dp))
        Text(title, style = MaterialTheme.typography.headlineSmallEmphasized, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(
            message,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (action != null) {
            Spacer(Modifier.height(20.dp))
            action()
        }
    }
}

@Composable
fun SectionHeader(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .padding(start = 20.dp, end = 12.dp, top = 14.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text,
            style = MaterialTheme.typography.titleSmallEmphasized,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f),
        )
        trailing?.invoke()
    }
}

@Composable
fun Pill(text: String, container: Color, content: Color, modifier: Modifier = Modifier) {
    Surface(color = container, contentColor = content, shape = CircleShape, modifier = modifier) {
        Text(text, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
    }
}
