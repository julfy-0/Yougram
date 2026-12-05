package app.yougram.feature.groupadmin.data

import app.yougram.core.telegram.AccentColorsStore
import app.yougram.core.telegram.TelegramClient
import app.yougram.core.telegram.getOrThrow
import dev.g000sha256.tdl.dto.ChatTypeSupergroup

/**
 * Оформление канала или супергруппы: цвета имени и профиля, эмодзи-фоны и минимальные уровни бустов.
 * Все обращения к TDLib для этой вкладки собраны здесь.
 *
 * Уровни цветов берутся из AccentColorsStore (`minChannelChatBoostLevel`, `minSupergroupChatBoostLevel`);
 * из `getChatBoostFeatures` нужны только `minBackgroundCustomEmojiBoostLevel` и `minProfileBackgroundCustomEmojiBoostLevel`.
 */
data class ChannelAppearance(
    val isChannel: Boolean,
    val level: Int,
    val nameColorId: Int,
    val nameBgId: Long,
    val profileColorId: Int,
    val profileBgId: Long,
    /** Минимальный уровень канала для цвета имени (id → уровень); цветов, которых нет в таблице, считаем доступными с 1-го. */
    val nameColorLevels: Map<Int, Int>,
    val profileColorLevels: Map<Int, Int>,
    val minNameBgLevel: Int,
    val minProfileBgLevel: Int,
)

class ChannelAppearanceRepository(private val telegram: TelegramClient) {
    private val client get() = telegram.client

    val colors: AccentColorsStore get() = telegram.accentColors

    suspend fun load(chatId: Long): ChannelAppearance {
        val chat = client.getChat(chatId = chatId).getOrThrow()
        val type = chat.type as? ChatTypeSupergroup ?: throw IllegalStateException("Оформление доступно только каналам и супергруппам")
        val level = client.getChatBoostStatus(chatId = chatId).getOrThrow().level
        val features = client.getChatBoostFeatures(isChannel = type.isChannel).getOrThrow()
        // Минимальные уровни берём прямо из палитр (AccentColor / ProfileAccentColor), а не из features[].
        val nameLevels = colors.nameColors.value.associate { it.id to it.minChannelLevel }
        val profileLevels = colors.profileColors.value.associate {
            it.id to (if (type.isChannel) it.minChannelLevel else it.minSupergroupLevel)
        }
        return ChannelAppearance(
            isChannel = type.isChannel,
            level = level,
            nameColorId = chat.accentColorId,
            nameBgId = chat.backgroundCustomEmojiId,
            profileColorId = chat.profileAccentColorId,
            profileBgId = chat.profileBackgroundCustomEmojiId,
            nameColorLevels = nameLevels,
            profileColorLevels = profileLevels,
            minNameBgLevel = features.minBackgroundCustomEmojiBoostLevel,
            minProfileBgLevel = features.minProfileBackgroundCustomEmojiBoostLevel,
        )
    }

    suspend fun setNameColor(chatId: Long, colorId: Int, emojiId: Long) {
        client.setChatAccentColor(chatId = chatId, accentColorId = colorId, backgroundCustomEmojiId = emojiId).getOrThrow()
    }

    suspend fun setProfileColor(chatId: Long, colorId: Int, emojiId: Long) {
        client.setChatProfileAccentColor(chatId = chatId, profileAccentColorId = colorId, profileBackgroundCustomEmojiId = emojiId).getOrThrow()
    }
}