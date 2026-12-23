package app.yougram.feature.chat.ui

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import app.yougram.core.i18n.Text
import app.yougram.core.i18n.tr
import app.yougram.core.ui.DeviceTier
import app.yougram.core.ui.rememberDeviceTier
import app.yougram.feature.chat.data.ChatRepository
import app.yougram.feature.chat.data.CustomEmojiSetItem

internal data class EmojiEntry(val text: String, val id: Long? = null, val variants: List<String> = emptyList()) {
    val key: String get() = id?.let { "c$it" } ?: "u$text"
}

internal fun recentEmojis(raw: String): List<EmojiEntry> = raw.lineSequence().mapNotNull { line ->
    val id = line.substringBefore(':').toLongOrNull() ?: return@mapNotNull null
    val emoji = line.substringAfter(':', "")
    if (emoji.isBlank()) null else EmojiEntry(emoji, id.takeUnless { it == 0L })
}.distinctBy { it.key }.take(40).toList()

internal fun addRecentEmoji(previous: List<EmojiEntry>, pick: EmojiEntry): String =
    (listOf(pick) + previous).distinctBy { it.key }.take(40).joinToString("\n") { "${it.id ?: 0L}:${it.text}" }

private val standardEmoji by lazy {
    EmojiCategories.mapIndexed { index, category ->
        PickerSection(
            "emoji:$index", category.title,
            initial = category.emojis.map { EmojiEntry(it.first(), variants = it.drop(1)) },
        ) {
            Text(category.icon, Modifier.semantics { contentDescription = category.title }, fontSize = 21.sp)
        }
    }
}

@Composable
internal fun EmojiTab(
    repository: ChatRepository,
    onPick: (Long?, String) -> Unit,
    modifier: Modifier,
    onlyCustom: Boolean = false,
    onReaction: ((ReactionPick) -> Unit)? = null,
    leadingReactions: (LazyGridScope.() -> Unit)? = null,
    hasLeadingItems: Boolean = false,
) {
    val context = LocalContext.current
    val history = remember(context) { context.getSharedPreferences("emoji_recents", Context.MODE_PRIVATE) }
    val key = repository.emojiHistoryKey
    val animated = rememberDeviceTier() == DeviceTier.High
    var premium by remember(repository) { mutableStateOf(false) }
    var sets by remember(repository) { mutableStateOf<List<CustomEmojiSetItem>?>(null) }
    var variants by remember { mutableStateOf(emptyList<String>()) }
    var recent by remember(key) { mutableStateOf(recentEmojis(history.getString(key, "").orEmpty())) }
    LaunchedEffect(repository) {
        premium = repository.isPremium()
        sets = repository.loadCustomEmojiSets()
    }
    fun choose(entry: EmojiEntry, pick: ReactionPick? = null) {
        if (entry.id != null && !premium) return
        val updated = addRecentEmoji(recent, entry)
        history.edit().putString(key, updated).apply()
        recent = recentEmojis(updated)
        if (pick != null && onReaction != null) onReaction(pick) else onPick(entry.id, entry.text)
    }
    val groups = remember(sets, recent, onlyCustom, repository, animated) {
        buildList<PickerSection<EmojiEntry>> {
            val historyItems = recent.filter { !onlyCustom || it.id != null }
            if (historyItems.isNotEmpty()) {
                add(PickerSection("recent", "Недавние", historyItems) {
                    Icon(Icons.Filled.History, tr("Недавние"))
                })
            }
            if (!onlyCustom) addAll(standardEmoji)
            sets.orEmpty().forEach { set ->
                add(PickerSection("custom:${set.id}", set.title, load = {
                    repository.loadCustomEmojiSet(set.id).map { EmojiEntry(it.emoji, it.id) }
                }) {
                    val cover = set.cover
                    if (cover != null) Box(Modifier.size(30.dp)) {
                        CustomEmojiView(cover, repository, false, false, 21.sp)
                    } else Text(set.title.take(2))
                })
            }
        }
    }
    if (groups.isEmpty() && !hasLeadingItems) {
        Box(modifier, contentAlignment = Alignment.Center) {
            Text(if (sets == null) "Загрузка…" else "Нет доступных наборов")
        }
    } else PickerSections(groups, 44.dp, modifier, leadingReactions = leadingReactions) { entry ->
        val locked = entry.id != null && !premium
        val picker = if (locked) Modifier
        else if (onReaction != null && entry.id != null) {
            Modifier.reactionChoice("ce:${entry.id}") { choose(entry, it) }
        } else Modifier.pickerPressable(
            RoundedCornerShape(14.dp),
            onLongClick = if (entry.variants.isNotEmpty()) ({ variants = entry.variants }) else null,
        ) { choose(entry) }
        Box(Modifier.size(44.dp).then(picker), contentAlignment = Alignment.Center) {
            if (entry.id == null) {
                Text(entry.text, fontSize = 27.sp)
                if (entry.variants.isNotEmpty()) Box(Modifier.align(Alignment.BottomEnd).padding(3.dp)
                    .size(4.dp).background(MaterialTheme.colorScheme.primary, CircleShape))
            } else {
                Box(Modifier.size(34.dp)) { CustomEmojiView(entry.id, repository, animated, animated, 24.sp) }
                if (locked) Icon(Icons.Filled.Lock, tr("Нужен Telegram Premium"),
                    modifier = Modifier.align(Alignment.BottomEnd).size(17.dp)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest, CircleShape).padding(2.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
    if (variants.isNotEmpty()) Dialog(onDismissRequest = { variants = emptyList() }) {
        Surface(shape = RoundedCornerShape(24.dp)) {
            Column(Modifier.padding(12.dp)) {
                variants.chunked(5).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        row.forEach { variant ->
                            Box(Modifier.size(46.dp).pickerPressable(CircleShape) {
                                variants = emptyList()
                                choose(EmojiEntry(variant))
                            }, contentAlignment = Alignment.Center) { Text(variant, fontSize = 25.sp) }
                        }
                    }
                }
            }
        }
    }
}
