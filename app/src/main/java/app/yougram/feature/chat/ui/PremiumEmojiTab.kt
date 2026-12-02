package app.yougram.feature.chat.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.yougram.core.i18n.Text
import app.yougram.core.ui.DeviceTier
import app.yougram.core.ui.component.LoadingIndicator
import app.yougram.core.ui.motionBlurHorizontal
import app.yougram.core.ui.motionBlurVertical
import app.yougram.core.ui.rememberDeviceTier
import app.yougram.feature.chat.data.CustomEmojiPick
import app.yougram.feature.chat.data.CustomEmojiSetItem

/**
 * Вкладка премиум-эмодзи: сверху наборы пользователя, ниже сетка выбранного набора.
 * Выбранное эмодзи уходит в [onPick] вместе с id — отправляется как TextEntityTypeCustomEmoji.
 * Без Telegram Premium эмодзи можно смотреть, но не вставлять: сервер всё равно убрал бы их из сообщения.
 */
@Composable
fun PremiumEmojiTab(
    viewModel: ChatViewModel,
    onPick: (id: Long, emoji: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val fancy = rememberDeviceTier() == DeviceTier.High
    var premium by remember { mutableStateOf(true) }
    var sets by remember { mutableStateOf<List<CustomEmojiSetItem>?>(null) }
    var selected by remember { mutableIntStateOf(0) }
    var items by remember { mutableStateOf<List<CustomEmojiPick>>(emptyList()) }

    LaunchedEffect(Unit) {
        premium = viewModel.isPremium()
        sets = runCatching { viewModel.customEmojiSets() }.getOrDefault(emptyList())
    }
    val list = sets
    LaunchedEffect(list, selected) {
        val set = list?.getOrNull(selected) ?: return@LaunchedEffect
        items = emptyList()
        items = runCatching { viewModel.customEmojiSet(set.id) }.getOrDefault(emptyList())
    }

    Column(modifier.fillMaxWidth()) {
        when {
            list == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                LoadingIndicator(Modifier.size(40.dp))
            }
            list.isEmpty() -> Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(
                    "Нет наборов премиум-эмодзи. Добавьте наборы эмодзи в Telegram — они появятся здесь.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
            else -> {
                LazyRow(
                    Modifier.fillMaxWidth().padding(vertical = 4.dp).motionBlurHorizontal(),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    itemsIndexed(list, key = { _, set -> set.id }) { index, set ->
                        val isSelected = index == selected
                        val corner by animateDpAsState(
                            targetValue = if (isSelected) 20.dp else 12.dp,
                            animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                            label = "setCorner",
                        )
                        val container by animateColorAsState(
                            targetValue = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceContainerHighest,
                            animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                            label = "setColor",
                        )
                        val shape = RoundedCornerShape(corner)
                        Surface(
                            modifier = Modifier.size(44.dp).pickerPressable(shape) { selected = index },
                            shape = shape,
                            color = container,
                        ) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                val cover = set.cover
                                if (cover != null) {
                                    Box(Modifier.size(28.dp)) { CustomEmojiView(cover, viewModel, false, false, 20.sp) }
                                } else {
                                    Text("🙂", fontSize = 22.sp)
                                }
                            }
                        }
                    }
                }
                if (!premium) {
                    Text(
                        "Премиум-эмодзи доступны с Telegram Premium",
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                Text(
                    list.getOrNull(selected)?.title.orEmpty(),
                    modifier = Modifier.padding(start = 16.dp, top = 4.dp, bottom = 2.dp),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(46.dp),
                    modifier = Modifier.fillMaxWidth().weight(1f).motionBlurVertical(),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    items(items, key = { it.id }) { pick ->
                        Box(
                            Modifier.size(46.dp).pickerPressable(RoundedCornerShape(16.dp)) {
                                if (premium) onPick(pick.id, pick.emoji)
                            },
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(Modifier.size(34.dp)) { CustomEmojiView(pick.id, viewModel, fancy, fancy, 24.sp) }
                        }
                    }
                }
            }
        }
    }
}
