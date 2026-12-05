@file:OptIn(ExperimentalLayoutApi::class)

package app.yougram.feature.settings.general

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.yougram.core.i18n.Text
import app.yougram.core.telegram.getOrThrow
import app.yougram.feature.chat.data.ChatRepository
import dev.g000sha256.tdl.TdlClient
import dev.g000sha256.tdl.dto.EmojiStatus
import dev.g000sha256.tdl.dto.EmojiStatusTypeUpgradedGift
import dev.g000sha256.tdl.dto.MessageSenderUser
import dev.g000sha256.tdl.dto.SentGiftUpgraded
import dev.g000sha256.tdl.dto.StickerFullTypeCustomEmoji
import dev.g000sha256.tdl.dto.UpgradedGiftBackdropColors

/**
 * Улучшенный подарок пользователя, который можно поставить статусом.
 * Все обращения к TDLib для статусов-подарков собраны в этом файле (при несовпадении имён правка — здесь).
 */
data class GiftStatusOption(
    val giftId: Long,
    val title: String,
    val name: String,
    val number: Int,
    val modelEmojiId: Long,
    val symbolEmojiId: Long,
    val colors: UpgradedGiftBackdropColors,
)

/** Улучшенные подарки на аккаунте (в том числе скрытые из профиля); не больше трёх страниц по 100. */
suspend fun loadGiftStatusOptions(client: TdlClient): List<GiftStatusOption> {
    val me = client.getMe().getOrThrow()
    val out = ArrayList<GiftStatusOption>()
    var offset = ""
    repeat(3) {
        val page = client.getReceivedGifts(
            businessConnectionId = "",
            ownerId = MessageSenderUser(userId = me.id),
            collectionId = 0,
            excludeUnsaved = false,
            excludeSaved = false,
            excludeUnlimited = false,
            excludeUpgradable = false,
            excludeNonUpgradable = false,
            excludeUpgraded = false,
            excludeWithoutColors = false,
            excludeHosted = false,
            sortByPrice = false,
            offset = offset,
            limit = 100,
        ).getOrThrow()
        for (received in page.gifts.toList()) {
            val g = (received.gift as? SentGiftUpgraded)?.gift ?: continue
            val model = (g.model.sticker.fullType as? StickerFullTypeCustomEmoji)?.customEmojiId ?: continue
            val symbol = (g.symbol.sticker.fullType as? StickerFullTypeCustomEmoji)?.customEmojiId ?: 0L
            out += GiftStatusOption(g.id, g.title, g.name, g.number, model, symbol, g.backdrop.colors)
        }
        offset = page.nextOffset
        if (offset.isEmpty()) return out.distinctBy { it.giftId }
    }
    return out.distinctBy { it.giftId }
}

/** Статус из подарка: тип `EmojiStatusTypeUpgradedGift` (значок, название и цвета подарка). */
fun giftEmojiStatus(option: GiftStatusOption, expirationDate: Int): EmojiStatus = EmojiStatus(
    type = EmojiStatusTypeUpgradedGift(
        upgradedGiftId = option.giftId,
        giftTitle = option.title,
        giftName = option.name,
        modelCustomEmojiId = option.modelEmojiId,
        symbolCustomEmojiId = option.symbolEmojiId,
        backdropColors = option.colors,
    ),
    expirationDate = expirationDate,
)

private fun rgb(v: Int): Color = Color(0xFF000000.toInt() or v)

/** Плитки улучшенных подарков; пусто — ничего не рисует. [selectedGiftId] — подарок, стоящий статусом сейчас. */
@Composable
fun GiftStatusPicker(
    chats: ChatRepository,
    client: TdlClient,
    selectedGiftId: Long,
    enabled: Boolean,
    onPick: (GiftStatusOption) -> Unit,
    modifier: Modifier = Modifier,
) {
    val gifts by produceState<List<GiftStatusOption>?>(null) {
        value = runCatching { loadGiftStatusOptions(client) }.getOrDefault(emptyList())
    }
    val list = gifts ?: return Text("Загрузка подарков…", style = MaterialTheme.typography.bodyMedium)
    if (list.isEmpty()) {
        Text("Улучшенных подарков у вас пока нет", style = MaterialTheme.typography.bodyMedium)
        return
    }
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        list.forEach { gift ->
            val selected = gift.giftId == selectedGiftId
            Surface(
                onClick = { onPick(gift) },
                enabled = enabled,
                shape = RoundedCornerShape(if (selected) 24.dp else 16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = if (selected) 6.dp else 0.dp,
            ) {
                Column(Modifier.width(96.dp).padding(bottom = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier.size(96.dp, 80.dp).clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                            .background(Brush.radialGradient(listOf(rgb(gift.colors.centerColor), rgb(gift.colors.edgeColor)))),
                        contentAlignment = Alignment.Center,
                    ) { StatusEmoji(chats, gift.modelEmojiId, 56.dp) }
                    Text(gift.title, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp))
                    Text("№${gift.number}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
