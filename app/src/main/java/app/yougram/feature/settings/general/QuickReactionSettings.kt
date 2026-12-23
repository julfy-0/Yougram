package app.yougram.feature.settings.general

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.*
import app.yougram.core.i18n.UiText as Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.unit.sp
import app.yougram.core.i18n.tr
import app.yougram.core.settings.ChatPrefs
import app.yougram.core.settings.SettingsRepository
import app.yougram.core.ui.component.ChatWallpaper
import app.yougram.core.ui.rememberReduceMotion
import app.yougram.core.ui.theme.ChatPalette
import app.yougram.core.ui.theme.messageColors
import app.yougram.feature.chat.data.ChatRepository
import app.yougram.feature.chat.data.DeliveryState
import app.yougram.feature.chat.data.PAID_REACTION
import app.yougram.feature.chat.data.reactionKey
import app.yougram.feature.chat.ui.MessageReceipt
import app.yougram.feature.chat.ui.ReactionBurst
import app.yougram.feature.chat.ui.ReactionIcon
import app.yougram.feature.chat.ui.ReactionPopup
import app.yougram.feature.settings.component.SectionLabel

@Composable
internal fun QuickReactionSettings(settings: SettingsRepository, repository: ChatRepository) {
    val prefs by settings.chatPrefs.collectAsState()
    val current = prefs.doubleTapReaction
    val reduced = rememberReduceMotion()
    var open by remember { mutableStateOf(false) }
    var target by remember { mutableStateOf<Boolean?>(null) }
    var burst by remember { mutableStateOf<String?>(null) }
    fun preview(mine: Boolean) {
        if (current.isBlank()) return
        target = if (target == mine) null else mine
        burst = current.takeIf { target != null && !reduced }
    }
    SectionLabel("Быстрая реакция")
    Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
        Column {
            ChatPalette(prefs = prefs) {
                Box(Modifier.fillMaxWidth()) {
                    ChatWallpaper(prefs.wallpaper, Modifier.matchParentSize())
                    Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 22.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (mine in listOf(true, false)) {
                            val selected = target == mine
                            val text = if (mine) "Как тебе идея?" else "Мне нравится!"
                            Box(Modifier.align(if (mine) Alignment.End else Alignment.Start)
                                .combinedClickable(onClick = {}, onDoubleClick = { preview(mine) })) {
                                SampleMessage(tr(text), mine, prefs, repository, if (selected) current else "")
                                if (selected) burst?.let { ReactionBurst(it, repository) { burst = null } }
                            }
                        }
                    }
                }
            }
            Row(
                Modifier.fillMaxWidth().clickable { open = true }.heightIn(min = 60.dp)
                    .padding(start = 18.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(tr("Двойное нажатие"), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                if (current.isBlank()) {
                    Text(tr("Выключено"), color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    ReactionIcon(current, repository, 26.dp)
                }
                Icon(Icons.Default.ExpandMore, null, Modifier.padding(start = 6.dp).size(20.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant)
                if (open) {
                    val emojis by repository.activeReactions.collectAsState()
                    val premium by produceState(false, repository) { value = repository.isPremium() }
                    val items = remember(emojis) {
                        emojis.filterNot { it.isBlank() || it == PAID_REACTION || it.startsWith("ce:") }.distinctBy(::reactionKey)
                    }
                    ReactionPopup(repository, items, setOf(current), premium,
                        onDismiss = { open = false },
                        onPick = { emoji ->
                            settings.updateChatPrefs { it.copy(doubleTapReaction = emoji) }
                            open = false
                            target = if (emoji.isNotBlank()) false else null
                            burst = emoji.takeIf { target != null && !reduced }
                        },
                        canDisable = current.isNotBlank(),
                    )
                }
            }
        }
    }
    Text(
        tr(if (current.isBlank()) "Выберите эмодзи, чтобы включить реакцию по двойному нажатию."
            else "Дважды нажмите на сообщение выше, чтобы поставить или снять реакцию."),
        Modifier.padding(horizontal = 12.dp, vertical = 2.dp),
        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun SampleMessage(
    text: String, mine: Boolean, prefs: ChatPrefs, repository: ChatRepository, reaction: String,
) {
    val colors = messageColors(mine)
    val ink = if (colors.metadata.isSpecified) colors.metadata else colors.text.copy(alpha = .6f)
    val stamp: @Composable () -> Unit = {
        Text(if (mine) "12:04" else "12:05", color = ink, style = MaterialTheme.typography.labelSmall,
            fontSize = 13.sp, letterSpacing = .5.sp, fontWeight = FontWeight.Medium)
        if (mine) {
            Spacer(Modifier.width(4.dp))
            MessageReceipt(DeliveryState.Sent, true, if (colors.metadata.isSpecified) ink else colors.text,
                solid = colors.metadata.isSpecified)
        }
    }
    Column(
        Modifier.width(IntrinsicSize.Max)
            .background(colors.background, RoundedCornerShape(prefs.bubbleRadius.dp))
            .animateContentSize().padding(horizontal = 9.dp, vertical = 6.dp),
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(text, color = colors.text, fontSize = prefs.textSize.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f, fill = false))
            if (reaction.isBlank()) {
                Spacer(Modifier.width(6.dp))
                stamp()
            }
        }
        if (reaction.isNotBlank()) {
            Row(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 6.dp), verticalAlignment = Alignment.Bottom) {
                Row(Modifier.clip(CircleShape)
                    .background(if (mine) colors.text else MaterialTheme.colorScheme.primary)
                    .padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    ReactionIcon(reaction, repository, 18.dp)
                    Text("1", Modifier.padding(start = 5.dp), color = if (mine) colors.background else MaterialTheme.colorScheme.onPrimary,
                        fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.widthIn(min = 8.dp).weight(1f))
                stamp()
            }
        }
    }
}
