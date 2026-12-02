package app.yougram.feature.chat.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Gif
import androidx.compose.material.icons.filled.StickyNote2
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.yougram.core.i18n.Text
import app.yougram.core.ui.motionBlurHorizontal
import app.yougram.core.ui.motionBlurVertical

/** Вкладки нижней панели чата. */
enum class PickerTab(val title: String, val icon: ImageVector) {
    Emoji("Эмодзи", Icons.Filled.EmojiEmotions),
    Stickers("Стикеры", Icons.Filled.StickyNote2),
    Gif("GIF", Icons.Filled.Gif),
    Premium("Премиум", Icons.Filled.WorkspacePremium),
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

/** Категории: значок вкладки, название и список эмодзи через пробел. */
private class EmojiCategory(val icon: String, val title: String, val emojis: List<String>)

private val EmojiCategories: List<EmojiCategory> = listOf(
    EmojiCategory("😀", "Смайлы", ("😀 😃 😄 😁 😆 😅 🤣 😂 🙂 🙃 😉 😊 😇 🥰 😍 🤩 😘 😗 😚 😙 😋 😛 😜 🤪 😝 🤑 🤗 🤭 🤫 🤔 🤐 🤨 😐 😑 😶 😏 😒 🙄 😬 🤥 😌 😔 😪 🤤 😴 😷 🤒 🤕 🤢 🤮 🤧 🥵 🥶 🥴 😵 🤯 🤠 🥳 😎 🤓 🧐 😕 😟 🙁 ☹️ 😮 😯 😲 😳 🥺 😦 😧 😨 😰 😥 😢 😭 😱 😖 😣 😞 😓 😩 😫 🥱 😤 😡 😠 🤬 😈 👿 💀 💩 🤡 👻 👽 🤖").split(" ")),
    EmojiCategory("👍", "Жесты и люди", ("👍 👎 👌 ✌️ 🤞 🤟 🤘 🤙 👈 👉 👆 👇 ☝️ ✋ 🤚 🖐 🖖 👋 🤝 🙏 ✍️ 💪 👏 🙌 👐 🤲 🤜 🤛 ✊ 👊 💅 🤳 👀 👁 👂 👃 👄 🦷 👅 🧠").split(" ")),
    EmojiCategory("❤️", "Символы", ("❤️ 🧡 💛 💚 💙 💜 🖤 🤍 🤎 💔 ❣️ 💕 💞 💓 💗 💖 💘 💝 💟 ✨ ⭐ 🌟 💫 🔥 💥 💢 💦 💤 🎉 🎊 🎈 🎁 🏆 🥇 💯 ✅ ❌ ⚡ ☀️ 🌙 🌈 ☁️ ❄️").split(" ")),
    EmojiCategory("🐶", "Животные и природа", ("🐶 🐱 🐭 🐹 🐰 🦊 🐻 🐼 🐨 🐯 🦁 🐮 🐷 🐸 🐵 🙈 🙉 🙊 🐔 🐧 🐦 🐤 🦆 🦅 🦉 🦇 🐺 🐗 🐴 🦄 🐝 🐛 🦋 🐌 🐞 🐜 🐢 🐍 🦎 🐙 🦑 🦀 🐠 🐟 🐬 🐳 🐋 🦈 🐊 🐘 🦒 🐑 🐐 🐕 🐈 🌵 🌲 🌳 🌴 🌸 🌹 🌻 🍀").split(" ")),
    EmojiCategory("🍕", "Еда и напитки", ("🍏 🍎 🍐 🍊 🍋 🍌 🍉 🍇 🍓 🍒 🍑 🥭 🍍 🥥 🥝 🍅 🥑 🥦 🥕 🌽 🌶 🥔 🍞 🧀 🥚 🍳 🥞 🥓 🍔 🍟 🍕 🌭 🥪 🌮 🌯 🍝 🍜 🍲 🍣 🍱 🍤 🍙 🍚 🍦 🍩 🍪 🎂 🍰 🍫 🍬 🍭 🍿 ☕ 🍵 🍺 🍻 🥂 🍷 🥃 🍸 🍹").split(" ")),
    EmojiCategory("⚽", "Активности и объекты", ("⚽ 🏀 🏈 ⚾ 🎾 🏐 🏉 🎱 🏓 🏸 🥊 🥋 🎯 ⛳ 🎣 🎮 🎲 🧩 🎭 🎨 🎬 🎤 🎧 🎸 🎹 🥁 🎺 🎻 📷 📱 💻 ⌚ 💡 🔋 🔑 🔒 💰 💎 🚗 🚕 🚌 🚓 🚑 🚒 ✈️ 🚀 🚁 🚲 🏍 ⛵ 🏠 🏝 🗽 🗼 🌍").split(" ")),
)

/** Сетка эмодзи с категориями; выбранный эмодзи уходит в [onPick] (вставляется в поле ввода). */
@Composable
fun EmojiTab(onPick: (String) -> Unit, modifier: Modifier = Modifier) {
    var category by remember { mutableIntStateOf(0) }
    var previous by remember { mutableIntStateOf(0) }
    val current = EmojiCategories[category]
    // Вся сетка выезжает из-за края экрана одним целым: справа при открытии и при переходе вперёд, слева при переходе назад.
    val slide = remember(category) { Animatable(1f) }
    val dir = if (category >= previous) 1f else -1f
    LaunchedEffect(category) {
        slide.snapTo(1f)
        slide.animateTo(0f, spring(dampingRatio = 0.85f, stiffness = 260f))
    }
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    Column(modifier.fillMaxWidth()) {
        LazyRow(
            Modifier.fillMaxWidth().padding(vertical = 4.dp).motionBlurHorizontal(),
            contentPadding = PaddingValues(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            itemsIndexed(EmojiCategories) { index, cat ->
                val isSelected = index == category
                val corner by animateDpAsState(
                    targetValue = if (isSelected) 20.dp else 12.dp,
                    animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                    label = "catCorner",
                )
                val container by animateColorAsState(
                    targetValue = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceContainerHighest,
                    animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                    label = "catColor",
                )
                val shape = RoundedCornerShape(corner)
                Surface(
                    modifier = Modifier.size(44.dp).pickerPressable(shape) { previous = category; category = index },
                    shape = shape,
                    color = container,
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(cat.icon, fontSize = 22.sp)
                    }
                }
            }
        }
        LazyVerticalGrid(
            columns = GridCells.Adaptive(46.dp),
            modifier = Modifier.fillMaxWidth().weight(1f).graphicsLayer {
                translationX = slide.value * dir * screenWidthDp.dp.toPx()
            }.motionBlurVertical(),
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
        ) {
            item(key = "title$category", span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    current.title,
                    modifier = Modifier.padding(start = 8.dp, top = 4.dp, bottom = 6.dp),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            items(current.emojis, key = { "$category$it" }) { emoji ->
                Box(
                    Modifier.size(46.dp).pickerPressable(RoundedCornerShape(16.dp)) { onPick(emoji) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(emoji, fontSize = 27.sp)
                }
            }
        }
    }
}
