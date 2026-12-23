@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)

package app.yougram.feature.settings.general

import app.yougram.core.ui.theme.selectionChipColors
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.yougram.core.i18n.Text
import app.yougram.core.i18n.tr
import app.yougram.core.telegram.getOrThrow
import app.yougram.core.ui.component.rememberFileBitmap
import app.yougram.feature.chat.data.ChatRepository
import app.yougram.feature.chat.data.FileState
import app.yougram.feature.chat.data.StickerFmt
import app.yougram.feature.chat.data.StickerItem
import app.yougram.feature.settings.component.DangerButton
import app.yougram.feature.settings.component.ExpressiveLoadingBox
import app.yougram.feature.settings.component.ExpressiveSectionHeader
import app.yougram.feature.settings.component.HubSummaryCard
import app.yougram.feature.settings.component.LocalExpressiveSettings
import app.yougram.feature.settings.component.SettingsFootnote
import app.yougram.feature.settings.component.SettingsPageColumn
import app.yougram.feature.settings.component.SettingsStatusText
import dev.g000sha256.tdl.TdlClient
import dev.g000sha256.tdl.dto.EmojiStatus
import dev.g000sha256.tdl.dto.EmojiStatusTypeCustomEmoji
import dev.g000sha256.tdl.dto.EmojiStatusTypeUpgradedGift
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

/** Выбор эмодзи-статуса (значок рядом с именем, нужен Premium). Порт PremiumPreview/EmojiStatus из Telegram. */
@Composable
fun EmojiStatusScreen(chats: ChatRepository, client: TdlClient, contentPadding: PaddingValues) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var loaded by remember { mutableStateOf(false) }
    var premium by remember { mutableStateOf(false) }
    var current by remember { mutableLongStateOf(0L) }
    var currentGift by remember { mutableLongStateOf(0L) }
    var expires by remember { mutableIntStateOf(0) }
    // Срок нового статуса в секундах; 0 — без срока.
    var duration by remember { mutableIntStateOf(0) }
    var options by remember { mutableStateOf<List<Long>>(emptyList()) }
    var busy by remember { mutableStateOf(false) }

    fun fail(e: Throwable) {
        Toast.makeText(context, e.message ?: tr("Ошибка"), Toast.LENGTH_SHORT).show()
    }

    LaunchedEffect(Unit) {
        try {
            val me = client.getMe().getOrThrow()
            premium = me.isPremium
            current = (me.emojiStatus?.type as? EmojiStatusTypeCustomEmoji)?.customEmojiId ?: 0L
            currentGift = (me.emojiStatus?.type as? EmojiStatusTypeUpgradedGift)?.upgradedGiftId ?: 0L
            expires = me.emojiStatus?.expirationDate ?: 0
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            fail(e)
        }
        loaded = true
    }

    fun apply(id: Long, gift: GiftStatusOption? = null) {
        if (busy) return
        busy = true
        scope.launch {
            try {
                val until = if (duration > 0) (System.currentTimeMillis() / 1000 + duration).toInt() else 0
                val status = when {
                    gift != null -> giftEmojiStatus(gift, until)
                    id == 0L -> null
                    else -> EmojiStatus(type = EmojiStatusTypeCustomEmoji(customEmojiId = id), expirationDate = until)
                }
                client.setEmojiStatus(emojiStatus = status).getOrThrow()
                current = if (gift != null) 0L else id
                currentGift = gift?.giftId ?: 0L
                expires = (status?.expirationDate) ?: 0
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                fail(e)
            }
            busy = false
        }
    }

    CompositionLocalProvider(LocalExpressiveSettings provides true) {
        SettingsPageColumn(contentPadding) {
            if (!loaded) {
                ExpressiveLoadingBox()
                return@SettingsPageColumn
            }
            HubSummaryCard(
                title = if (current != 0L || currentGift != 0L) "Статус установлен" else "Статуса нет",
                subtitle = "Значок рядом с вашим именем в чатах и профиле",
                icon = Icons.Filled.EmojiEmotions,
                polygon = MaterialShapes.Flower,
                chips = listOf((if (premium) tr("Premium") else tr("Нужен Premium")) to premium),
            )
            if (!premium) {
                SettingsStatusText("Эмодзи-статус доступен только с Telegram Premium.")
            } else {
                ExpressiveSectionHeader("Срок статуса")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(StatusDurations) { (seconds, label) ->
                        FilterChip(colors = selectionChipColors(), selected = duration == seconds, onClick = { duration = seconds }, label = { Text(label) })
                    }
                }
                ExpressiveSectionHeader("Выберите статус")
                EmojiIdPicker(
                    chats = chats,
                    defaults = { client.getDefaultEmojiStatuses().getOrThrow().customEmojiIds.toList() },
                    selected = current,
                    enabled = !busy,
                    onPick = { apply(it) },
                )
                ExpressiveSectionHeader("Мои подарки")
                GiftStatusPicker(chats = chats, client = client, selectedGiftId = currentGift, enabled = !busy, onPick = { apply(0L, it) })
                if (current != 0L || currentGift != 0L) DangerButton("Убрать статус", Icons.Filled.Close, onClick = { apply(0L) })
                SettingsFootnote(
                    if ((current != 0L || currentGift != 0L) && expires > 0) tr("Текущий статус действует до {0}", java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.MEDIUM, java.text.DateFormat.SHORT).format(java.util.Date(expires * 1000L)))
                    else tr("Срок выбирается до нажатия на эмодзи. Доступны рекомендуемые статусы, ваши наборы эмодзи и улучшенные подарки."),
                )
            }
        }
    }
}

private val StatusDurations = listOf(
    0 to "Без срока",
    3600 to "1 час",
    7200 to "2 часа",
    28800 to "8 часов",
    172800 to "2 дня",
)
