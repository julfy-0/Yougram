package app.yougram.feature.chat.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Gif
import androidx.compose.material.icons.filled.StickyNote2
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.yougram.core.i18n.Text

/** Вкладки нижней панели чата. */
enum class PickerTab(val title: String, val icon: ImageVector) {
    Emoji("Эмодзи", Icons.Filled.EmojiEmotions),
    Stickers("Стикеры", Icons.Filled.StickyNote2),
    Gif("GIF", Icons.Filled.Gif),
}

/**
 * Переключатель вкладок панели в стиле M3 Expressive: выбранная вкладка — «таблетка» primaryContainer
 * с пружинным морфингом углов, остальные — скруглённые плитки с малым радиусом.
 */
@Composable
fun PickerTabs(selected: PickerTab, onSelect: (PickerTab) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        PickerTab.entries.forEach { tab ->
            val isSelected = tab == selected
            val corner by animateDpAsState(
                targetValue = if (isSelected) 24.dp else 10.dp,
                animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                label = "tabCorner",
            )
            val container by animateColorAsState(
                targetValue = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceContainerHighest,
                animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                label = "tabColor",
            )
            val content by animateColorAsState(
                targetValue = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                else MaterialTheme.colorScheme.onSurfaceVariant,
                animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                label = "tabContent",
            )
            // Четыре вкладки в ряд не помещаются с подписями: подпись только у выбранной, ширина пружинит.
            val weight by animateFloatAsState(
                targetValue = if (isSelected) 2.2f else 1f,
                animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                label = "tabWeight",
            )
            val shape = RoundedCornerShape(corner)
            Surface(
                modifier = Modifier.weight(weight).height(44.dp).pickerPressable(shape) { onSelect(tab) },
                shape = shape,
                color = container,
                contentColor = content,
            ) {
                Row(
                    Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(tab.icon, contentDescription = if (isSelected) null else tab.title, modifier = Modifier.size(20.dp))
                    if (isSelected) {
                        Text(
                            tab.title,
                            modifier = Modifier.padding(start = 6.dp),
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}
