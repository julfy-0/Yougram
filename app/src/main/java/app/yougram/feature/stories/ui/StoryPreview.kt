package app.yougram.feature.stories.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.yougram.core.i18n.tr
import app.yougram.feature.stories.data.StoryRef

@Composable
internal fun StoryPreview(
    stories: List<StoryRef>,
    space: Dp,
    fraction: Float,
    onAnchor: (Offset) -> Unit = {},
    onToggle: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val slots = when {
        space >= 186.dp -> 3
        space >= 162.dp -> 2
        else -> 1
    }
    val authors = remember(stories, slots) {
        stories.asSequence().filter { it.hasStories }.take(slots).toList()
    }
    val expanded = fraction >= 0.5f
    val label = if (expanded) tr("Свернуть") else tr("Истории")
    Box(
        Modifier.height(48.dp).widthIn(min = 46.dp)
            // Отсюда вылетают плитки историй и сюда же схлопываются.
            .onGloballyPositioned { c ->
                onAnchor(c.positionInRoot() + Offset(c.size.width / 2f, c.size.height / 2f))
            }
            .clip(CircleShape)
            .semantics { contentDescription = label }
            .clickable(role = Role.Button, onClick = onToggle)
            .padding(horizontal = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (expanded || authors.isEmpty()) {
            Box(Modifier.size(30.dp).background(scheme.secondaryContainer, CircleShape),
                contentAlignment = Alignment.Center) {
                Icon(if (expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.Add, null,
                    Modifier.size(20.dp), tint = scheme.onSecondaryContainer)
            }
        } else {
            Row(
                Modifier.graphicsLayer {
                    // Аватарки гаснут сразу: их место занимают вылетающие плитки.
                    alpha = 1f - (fraction * 3f).coerceAtMost(1f)
                },
                horizontalArrangement = Arrangement.spacedBy((-10).dp),
            ) {
                authors.forEach { ref ->
                    Box(Modifier.size(32.dp).background(scheme.surface, CircleShape),
                        contentAlignment = Alignment.Center) {
                        StoryPortrait(ref.title.ifBlank { "История" }, ref.avatarPath, ref.unread,
                            ref.hasStories, CircleShape, 30.dp, 24.dp, 1.5.dp)
                    }
                }
            }
        }
    }
}
