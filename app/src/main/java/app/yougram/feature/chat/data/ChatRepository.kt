package app.yougram.feature.chat.data

import app.yougram.core.i18n.tr
import android.content.Context
import app.yougram.core.di.AppContainer
import app.yougram.core.settings.SettingsRepository
import app.yougram.core.ui.component.CustomEmojiSpan
import app.yougram.core.ui.component.LinkSpan
import app.yougram.core.settings.SpyPrefs
import app.yougram.core.telegram.TelegramClient
import app.yougram.core.telegram.TelegramException
import app.yougram.core.telegram.getOrThrow
import app.yougram.core.telegram.okOrNull
import app.yougram.feature.badge.data.YougramBadge
import app.yougram.feature.badge.data.YougramBanner
import app.yougram.plugin.NativePluginManager
import app.yougram.plugin.PluginMessage
import app.yougram.feature.browser.instantview.InstantViewPage
import app.yougram.feature.browser.instantview.mapInstantView
import dev.g000sha256.tdl.TdlResult
import dev.g000sha256.tdl.dto.BlockListMain
import dev.g000sha256.tdl.dto.CallDiscardReasonDeclined
import dev.g000sha256.tdl.dto.CallDiscardReasonMissed
import dev.g000sha256.tdl.dto.ChatListArchive
import dev.g000sha256.tdl.dto.ChatListFolder
import dev.g000sha256.tdl.dto.ChatListMain
import dev.g000sha256.tdl.dto.ChatMemberStatus
import dev.g000sha256.tdl.dto.ChatMemberStatusAdministrator
import dev.g000sha256.tdl.dto.ChatMemberStatusBanned
import dev.g000sha256.tdl.dto.ChatMemberStatusCreator
import dev.g000sha256.tdl.dto.ChatMemberStatusLeft
import dev.g000sha256.tdl.dto.ChatMemberStatusMember
import dev.g000sha256.tdl.dto.ChatMemberStatusRestricted
import dev.g000sha256.tdl.dto.ChatNotificationSettings
import dev.g000sha256.tdl.dto.ChatPermissions
import dev.g000sha256.tdl.dto.ChatTypeBasicGroup
import dev.g000sha256.tdl.dto.ChatTypePrivate
import dev.g000sha256.tdl.dto.ChatTypeSecret
import dev.g000sha256.tdl.dto.ChatTypeSupergroup
import dev.g000sha256.tdl.dto.File as TdFile
import dev.g000sha256.tdl.dto.FormattedText
import dev.g000sha256.tdl.dto.InputMessageLocation
import dev.g000sha256.tdl.dto.InputMessagePoll
import dev.g000sha256.tdl.dto.InputPollOption
import dev.g000sha256.tdl.dto.InputPollTypeRegular
import dev.g000sha256.tdl.dto.InlineKeyboardButtonTypeCallback
import dev.g000sha256.tdl.dto.InlineKeyboardButtonTypeCopyText
import dev.g000sha256.tdl.dto.InlineKeyboardButtonTypeUrl
import dev.g000sha256.tdl.dto.CallbackQueryPayloadData
import dev.g000sha256.tdl.dto.ReplyMarkupInlineKeyboard
import dev.g000sha256.tdl.dto.ReplyMarkupShowKeyboard
import dev.g000sha256.tdl.dto.ReplyMarkupRemoveKeyboard
import dev.g000sha256.tdl.dto.KeyboardButtonTypeText
import dev.g000sha256.tdl.dto.InputAnimation
import dev.g000sha256.tdl.dto.InputChatPhotoStatic
import dev.g000sha256.tdl.dto.InputDocument
import dev.g000sha256.tdl.dto.InputFileId
import dev.g000sha256.tdl.dto.InputFileLocal
import dev.g000sha256.tdl.dto.InputMessageAnimation
import dev.g000sha256.tdl.dto.InputMessageContent
import dev.g000sha256.tdl.dto.Contact
import dev.g000sha256.tdl.dto.InputAudio
import dev.g000sha256.tdl.dto.InputMessageAudio
import dev.g000sha256.tdl.dto.InputMessageContact
import dev.g000sha256.tdl.dto.InputMessageChecklist
import dev.g000sha256.tdl.dto.InputChecklist
import dev.g000sha256.tdl.dto.InputChecklistTask
import dev.g000sha256.tdl.dto.InputMessageDocument
import dev.g000sha256.tdl.dto.InputMessagePhoto
import dev.g000sha256.tdl.dto.InputMessageReplyToMessage
import dev.g000sha256.tdl.dto.InputMessageSticker
import dev.g000sha256.tdl.dto.InputMessageText
import dev.g000sha256.tdl.dto.InputMessageVideoNote
import dev.g000sha256.tdl.dto.InputMessageVoiceNote
import dev.g000sha256.tdl.dto.InputPhoto
import dev.g000sha256.tdl.dto.Message
import dev.g000sha256.tdl.dto.MessageAnimation
import dev.g000sha256.tdl.dto.MessageCall
import dev.g000sha256.tdl.dto.MessageLocation
import dev.g000sha256.tdl.dto.MessageLiveLocation
import dev.g000sha256.tdl.dto.LiveLocation
import dev.g000sha256.tdl.dto.InputMessageLiveLocation
import app.yougram.feature.chat.location.LiveLocationSharer
import app.yougram.feature.chat.location.VenueItem
import dev.g000sha256.tdl.dto.MessageVenue
import app.yougram.feature.chat.location.LocationItem
import dev.g000sha256.tdl.dto.MessageContent
import dev.g000sha256.tdl.dto.MessageDocument
import dev.g000sha256.tdl.dto.MessageInteractionInfo
import dev.g000sha256.tdl.dto.MessagePaidMedia
import dev.g000sha256.tdl.dto.MessagePhoto
import dev.g000sha256.tdl.dto.MessagePoll
import dev.g000sha256.tdl.dto.MessageReplyToMessage
import dev.g000sha256.tdl.dto.ChatAction
import dev.g000sha256.tdl.dto.ChatActionCancel
import dev.g000sha256.tdl.dto.ChatActionChoosingSticker
import dev.g000sha256.tdl.dto.ChatActionRecordingVideoNote
import dev.g000sha256.tdl.dto.ChatActionRecordingVoiceNote
import dev.g000sha256.tdl.dto.ChatActionTyping
import dev.g000sha256.tdl.dto.ChatActionUploadingDocument
import dev.g000sha256.tdl.dto.ChatActionUploadingPhoto
import dev.g000sha256.tdl.dto.ChatActionUploadingVideo
import dev.g000sha256.tdl.dto.MessageSchedulingState
import dev.g000sha256.tdl.dto.MessageSchedulingStateSendAtDate
import dev.g000sha256.tdl.dto.MessageSchedulingStateSendWhenOnline
import dev.g000sha256.tdl.dto.MessageSendOptions
import dev.g000sha256.tdl.dto.MessageSenderChat
import dev.g000sha256.tdl.dto.OptionValueInteger
import dev.g000sha256.tdl.dto.SentGiftRegular
import dev.g000sha256.tdl.dto.SentGiftUpgraded
import dev.g000sha256.tdl.dto.MessageSenderUser
import dev.g000sha256.tdl.dto.MessageSticker
import dev.g000sha256.tdl.dto.MessageText
import dev.g000sha256.tdl.dto.TextEntity
import dev.g000sha256.tdl.dto.TextEntityTypeCustomEmoji
import dev.g000sha256.tdl.dto.TextEntityTypeMentionName
import dev.g000sha256.tdl.dto.TextEntityTypeTextUrl
import dev.g000sha256.tdl.dto.MessageOriginChannel
import dev.g000sha256.tdl.dto.MessageOriginChat
import dev.g000sha256.tdl.dto.MessageOriginHiddenUser
import dev.g000sha256.tdl.dto.MessageOriginUser
import dev.g000sha256.tdl.dto.MessageTopic
import dev.g000sha256.tdl.dto.MessageTopicForum
import dev.g000sha256.tdl.dto.MessageTopicSavedMessages
import dev.g000sha256.tdl.dto.SavedMessagesTopic
import dev.g000sha256.tdl.dto.SavedMessagesTopicTypeAuthorHidden
import dev.g000sha256.tdl.dto.SavedMessagesTopicTypeMyNotes
import dev.g000sha256.tdl.dto.SavedMessagesTopicTypeSavedFromChat
import dev.g000sha256.tdl.dto.MessageTopicThread
import dev.g000sha256.tdl.dto.MessageVideo
import dev.g000sha256.tdl.dto.MessageVideoNote
import dev.g000sha256.tdl.dto.MessageVoiceNote
import dev.g000sha256.tdl.dto.MessageAudio
import dev.g000sha256.tdl.dto.PaidMediaPhoto
import dev.g000sha256.tdl.dto.PaidMediaPreview
import dev.g000sha256.tdl.dto.PaidMediaVideo
import dev.g000sha256.tdl.dto.Poll
import dev.g000sha256.tdl.dto.PollTypeQuiz
import dev.g000sha256.tdl.dto.ReactionTypeCustomEmoji
import dev.g000sha256.tdl.dto.ReactionTypeEmoji
import dev.g000sha256.tdl.dto.ReactionTypePaid
import dev.g000sha256.tdl.dto.PaidReactionTypeRegular
import dev.g000sha256.tdl.dto.SearchMessagesFilterEmpty
import dev.g000sha256.tdl.dto.SearchMessagesFilterPinned
import dev.g000sha256.tdl.dto.Sticker as TdSticker
import dev.g000sha256.tdl.dto.StickerFullTypeCustomEmoji
import dev.g000sha256.tdl.dto.StickerTypeCustomEmoji
import dev.g000sha256.tdl.dto.StickerTypeRegular
import dev.g000sha256.tdl.dto.User
import dev.g000sha256.tdl.dto.UserStatusLastMonth
import dev.g000sha256.tdl.dto.UserStatusLastWeek
import dev.g000sha256.tdl.dto.UserStatusOffline
import dev.g000sha256.tdl.dto.UserStatusOnline
import dev.g000sha256.tdl.dto.UserStatusRecently
import dev.g000sha256.tdl.dto.UserTypeBot
import java.io.File
import java.text.DateFormat
import java.util.Date
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

data class ChatInfo(
    val title: String,
    val canSendMessages: Boolean = true,
    val isChannel: Boolean = false,
    val isGroup: Boolean = false,
    /** Секретный чат: скриншоты и запись экрана запрещены. */
    val isSecret: Boolean = false,
    val avatarFileId: Int? = null,
    /** Вы не состоите в канале/группе и можете подписаться (вступить). */
    val canJoin: Boolean = false,
    /** Сколько звёзд стоит одно ваше сообщение в этом чате; 0 — бесплатно. */
    val paidMessageStars: Long = 0L,
)

/** Вид чата для уведомлений и их фильтров. */
enum class ChatKind { PRIVATE, GROUP, CHANNEL }

/** Модель чата для UI. */
data class ChatItem(
    val id: Long,
    val title: String,
    val lastMessage: String,
    val lastMessageDate: Int,
    val unreadCount: Int,
    /** Порядок в главном списке; больше = выше. */
    val order: Long,
    /** Путь к скачанному файлу аватарки или null, если аватарки нет / она ещё грузится. */
    val avatarPath: String? = null,
    /** Порядок в папках: id папки -> позиция; 0 или отсутствие — чата в папке нет. */
    val folderOrders: Map<Int, Long> = emptyMap(),
    /** Порядок в архиве; 0 — чат не в архиве. */
    val archiveOrder: Long = 0L,
    /** Уведомления чата выключены. */
    val muted: Boolean = false,
    /** Где чат закреплён: 0 — главный список, id папки — папка. */
    val pinnedLists: Set<Int> = emptySet(),
    /** Последнее сообщение отправлено мной. */
    val lastOutgoing: Boolean = false,
    /** Последнее моё сообщение прочитано собеседником. */
    val lastRead: Boolean = false,
)

/** Папка с чатами. */
data class ChatFolderItem(val id: Int, val title: String)

/** Чат, контакт или публичный чат в результатах поиска. */
data class SearchChatHit(
    val chatId: Long,
    val title: String,
    /** @username, «Канал» или «Группа»; может быть пустым. */
    val subtitle: String,
    val avatarFileId: Int?,
)

/** Результаты поиска людей и чатов: свои чаты, контакты и публичные чаты по всему Telegram. */
data class PeopleSearch(
    val chats: List<SearchChatHit>,
    val contacts: List<SearchChatHit>,
    val global: List<SearchChatHit>,
)

/** Найденное сообщение в глобальном поиске. */
data class SearchMessageHit(
    val chatId: Long,
    val messageId: Long,
    val chatTitle: String,
    val avatarFileId: Int?,
    /** «Вы» или имя автора в группе; пусто в личных чатах и каналах. */
    val author: String,
    val text: String,
    val date: Int,
)

/** Страница глобального поиска сообщений; пустой [nextOffset] — результатов больше нет. */
data class MessageSearchPage(val hits: List<SearchMessageHit>, val nextOffset: String, val total: Int)

/** Страница поиска внутри чата: id сообщений от новых к старым; [nextFromMessageId] == 0 — конец. */
data class ChatSearchPage(val ids: List<Long>, val nextFromMessageId: Long, val total: Int)

/** Предупреждение о занятой памяти: [limitReached] — достигнут лимит, автозагрузка отключена. */
data class StorageAlert(val usedBytes: Long, val limitReached: Boolean)

enum class MediaKind(val label: String) {
    PHOTO("Фото"),
    VIDEO("Видео"),
    ANIMATION("GIF"),
    STICKER("Стикер"),
    DOCUMENT("Файл"),
    VOICE("Голосовое сообщение"),
    AUDIO("Аудио"),
    VIDEO_NOTE("Видеосообщение"),
}

/** Описание медиа в сообщении. Пути к файлам берутся отдельно через [ChatRepository.fileState]. */
data class MediaItem(
    val kind: MediaKind,
    /** Основной файл (для фото — самый большой размер). */
    val fileId: Int,
    /** Файл превью (размер фото / thumbnail видео) или null. */
    val previewFileId: Int?,
    val width: Int,
    val height: Int,
    val name: String,
    val mimeType: String,
    val size: Long,
    /** Крошечный JPEG для размытой заглушки, пока превью не скачалось. */
    val miniThumb: ByteArray?,
    /** Длительность в секундах (голосовые и кружки). */
    val duration: Int = 0,
    /** Сжатая форма волны голосового (5 бит на отсчёт) или null. */
    val waveform: ByteArray? = null,
    /** Исполнитель музыкального файла (для [MediaKind.AUDIO]); название — в [name]. */
    val artist: String = "",
    /** Платное медиа, которое ещё не куплено: файла нет, есть только размытая заглушка. */
    val locked: Boolean = false,
    /** Сколько звёзд стоит платное медиа (для заблокированного — цена открытия). */
    val paidStars: Long = 0L,
    /** Набор, которому принадлежит стикер (0 — не стикер или набор неизвестен). */
    val stickerSetId: Long = 0L,
)

/** Стикер для панели выбора: файл TDLib уже можно скачать и отправить обратно по id. */
enum class StickerFmt { STATIC, TGS, WEBM }

data class StickerItem(
    val fileId: Int,
    val width: Int,
    val height: Int,
    val emoji: String,
    val thumbFileId: Int? = null,
    val format: StickerFmt = StickerFmt.STATIC,
)

/** Тип кнопки inline-клавиатуры бота. */
enum class InlineButtonKind { URL, CALLBACK, COPY, WEBAPP, OTHER }

data class InlineButton(
    val text: String,
    val kind: InlineButtonKind,
    val url: String? = null,
    val data: ByteArray? = null,
    val copyText: String? = null,
)

/** Кнопка reply-клавиатуры бота (панель под полем ввода). sendable=false — спец-кнопка (контакт, гео…). */
/** [webAppUrl] != null — кнопка открывает мини-приложение, а не отправляет текст. */
data class ReplyKey(val text: String, val sendable: Boolean, val webAppUrl: String? = null)

data class ReplyKeyboardItem(val rows: List<List<ReplyKey>>, val oneTime: Boolean)

/** Ответ бота на нажатие callback-кнопки. */
data class ButtonAnswer(val text: String, val showAlert: Boolean, val url: String)

/** Запущенное мини-приложение: [launchId] — для closeWebApp (0 — запуск по ссылке без идентификатора). */
data class MiniAppLaunch(val launchId: Long, val url: String)

/** Кнопка меню бота («Открыть»), которая запускает его мини-приложение. */
data class BotMenu(val botUserId: Long, val botName: String, val text: String, val url: String)

data class StickerSetItem(val id: Long, val title: String, val cover: StickerItem?)

/** Набор премиум-эмодзи пользователя; [cover] — id эмодзи для значка набора. */
data class CustomEmojiSetItem(val id: Long, val title: String, val cover: Long?)

/** Премиум-эмодзи в наборе: [id] идёт в TextEntityTypeCustomEmoji, [emoji] — обычный эмодзи-замена в тексте. */
data class CustomEmojiPick(val id: Long, val emoji: String)

data class StickerSetFull(val id: Long, val title: String, val installed: Boolean, val stickers: List<StickerItem>)

data class GifItem(val fileId: Int, val thumbFileId: Int?, val width: Int, val height: Int, val duration: Int)

/** Состояние панели вложений. */
data class StickerPanelState(
    val items: List<StickerItem> = emptyList(),
    val loading: Boolean = false,
    val error: String? = null,
)

/** Состояние скачивания/отправки файла TDLib. */
data class FileState(
    val path: String? = null,
    val downloaded: Long = 0L,
    val total: Long = 0L,
    val active: Boolean = false,
    val uploaded: Long = 0L,
    val uploading: Boolean = false,
)

/** Ссылка на сообщение, на которое отвечают. */
data class ReplyRef(val chatId: Long, val messageId: Long)

/**
 * Откуда переслано сообщение. [key] — id пользователя (>0) или чата/канала (<0), как у [SenderInfo.key];
 * у скрытых отправителей id нет, есть только [hiddenName]. [signature] — подпись автора поста в канале.
 */
data class ForwardRef(val key: Long? = null, val hiddenName: String = "", val signature: String = "")

/** Превью оригинала для цитаты в пузыре. */
data class ReplyPreview(val author: String, val text: String)

/** Реакция под сообщением: сколько поставили и ставил ли я. */
data class ReactionItem(
    val emoji: String,
    val count: Int,
    val chosen: Boolean,
    /** Не 0 — реакция премиум-эмодзи; тогда [emoji] имеет вид «ce:<id>». */
    val customEmojiId: Long = 0L,
)

/** Эффект сообщения для выбора при отправке. */
data class EffectItem(val id: Long, val emoji: String, val premium: Boolean)

/** Эффект для проигрывания: эмодзи для метки и файл анимации (.tgs); [animationFileId] 0 — анимации нет. */
data class EffectData(val id: Long, val emoji: String, val animationFileId: Int)

/** Ключ платной реакции ⭐ в списках реакций ([ReactionItem.emoji]). */
const val PAID_REACTION = "paid"

/** Реакции сообщения изменились (updateMessageInteractionInfo). */
data class ReactionEvent(val chatId: Long, val messageId: Long, val reactions: List<ReactionItem>, val viewCount: Int = 0)

/** Вариант ответа опроса. */
data class PollOptionItem(
    val text: String,
    val voters: Int,
    /** Доля голосов, 0..100. */
    val percent: Int,
    val chosen: Boolean,
    /** Голос за этот вариант отправляется, ответ ещё не пришёл. */
    val beingChosen: Boolean,
    /** Для викторины: этот вариант правильный (известно только после ответа или закрытия). */
    val correct: Boolean = false,
)

/** Опрос в сообщении. */
data class PollItem(
    val id: Long,
    val question: String,
    val options: List<PollOptionItem>,
    val totalVoters: Int,
    val anonymous: Boolean,
    val multiple: Boolean,
    val quiz: Boolean,
    val closed: Boolean,
    val allowsRevoting: Boolean,
    /** Результаты можно показывать (в опросах со скрытыми результатами — только после закрытия/голоса). */
    val canSeeResults: Boolean,
) {
    val voted: Boolean get() = options.any { it.chosen }
}

/** Опрос изменился (updatePoll): TDLib присылает его без привязки к сообщению, только по [PollItem.id]. */
data class PollEvent(val poll: PollItem)

/** Модель сообщения для UI. */
data class MessageItem(
    val id: Long,
    val chatId: Long,
    /** Текст сообщения или подпись к медиа. */
    val text: String,
    val isOutgoing: Boolean,
    val date: Int,
    val media: MediaItem? = null,
    val call: CallItem? = null,
    /** Краткое описание для списка чатов: текст, а для медиа без подписи — тип. */
    val summary: String = text,
    /** Автор-пользователь (для фильтров и теневого бана); null — канал/анонимный админ. */
    val senderUserId: Long? = null,
    /** Автор-чат (канал или анонимный админ группы); null — автор пользователь. */
    val senderChatId: Long? = null,
    /** Тема форума, в которой написано сообщение; 0 — вне тем. */
    val topicId: Int = 0,
    /** Сообщение, на которое это — ответ; null, если не ответ. */
    val reply: ReplyRef? = null,
    /** Реакции под сообщением. */
    val reactions: List<ReactionItem> = emptyList(),
    /** Количество комментариев/ответов в discussion thread. */
    val commentCount: Int = 0,
    /** Для сообщения существует discussion thread, доступный для комментариев. */
    val hasComments: Boolean = false,
    /** Количество просмотров поста канала; 0 — не пост канала или просмотры неизвестны. */
    val viewCount: Int = 0,
    /** Ветка комментариев, в которой написано сообщение; 0 — вне ветки. */
    val threadId: Long = 0L,
    /** Сколько звёзд отправитель заплатил за это сообщение (платные сообщения); 0 — обычное. */
    val paidMessageStars: Long = 0L,
    /** Премиум-эмодзи в тексте (offset/length в символах [text]). */
    val emojis: List<CustomEmojiSpan> = emptyList(),
    /** Inline-клавиатура бота под сообщением: ряды кнопок. */
    val buttons: List<List<InlineButton>> = emptyList(),
    /** Reply-клавиатура, которую это сообщение бота показывает. */
    val replyKeyboard: ReplyKeyboardItem? = null,
    /** Сообщение бота убирает reply-клавиатуру. */
    val removesKeyboard: Boolean = false,
    /** Служебное сообщение («участник вошёл», «чат создан»…): рисуется по центру без автора. */
    val isService: Boolean = false,
    /** Кто вступил в чат (для служебных сообщений о вступлении); пусто — сообщение не о вступлении. */
    val joinedUserIds: List<Long> = emptyList(),
    /** Опрос, если сообщение — опрос. */
    val poll: PollItem? = null,
    /** Источник пересылки; null — сообщение не пересланное. */
    val forward: ForwardRef? = null,
    /** Ссылки, спрятанные за словами текста («нажмите здесь»), с позициями в [text]. */
    val links: List<LinkSpan> = emptyList(),
    /** Id альбома (несколько фото/видео одним сообщением); 0 — не альбом. */
    val albumId: Long = 0L,
    /** Тема «Избранного», к которой относится сообщение; 0 — вне тем. */
    val savedTopicId: Long = 0L,
    /** Геопозиция, место или трансляция геопозиции; null — обычное сообщение. */
    val location: LocationItem? = null,
    /** Карточка нестандартного содержимого (контакт, кубик, игра, счёт, история, подарок, чек-лист); null — обычное. */
    val card: MessageCard? = null,
    /** Эффект сообщения (анимация при получении); 0 — без эффекта. */
    val effectId: Long = 0L,
) {
    /** Ключ автора: id пользователя (>0) или id чата (<0). */
    val senderKey: Long? get() = senderUserId ?: senderChatId
}

/** Подробности розыгрыша для окна: строки статуса и имена победителей. */
data class GiveawayDetails(val lines: List<String>, val winners: List<String>)

enum class MessageCardKind { CONTACT, DICE, GAME, INVOICE, STORY, GIFT, CHECKLIST, GIVEAWAY }

/** Данные карточки сообщения без собственного медиа. */
data class MessageCard(
    val kind: MessageCardKind,
    val title: String,
    val subtitle: String = "",
    /** Эмодзи/значок слева (для кубика — сам кубик). */
    val icon: String = "",
    /** Для контакта: id пользователя Telegram, 0 — контакта нет в Telegram. */
    val userId: Long = 0L,
    val phone: String = "",
    /** Для чек-листа: пункты, true — выполнен. */
    val items: List<Pair<String, Boolean>> = emptyList(),
    /** Для карточек розыгрыша: id сообщения-розыгрыша в том же чате; 0 — это само сообщение. */
    val giveawayMessageId: Long = 0L,
    /** Для сообщения «Победители розыгрыша»: id победителей. */
    val winnerIds: List<Long> = emptyList(),
) {
    val summary: String get() = when (kind) {
        MessageCardKind.CONTACT -> "👤 $title"
        MessageCardKind.DICE -> if (subtitle.isNotEmpty()) "$icon $subtitle" else icon
        MessageCardKind.CHECKLIST -> "☑ $title"
        else -> listOf(icon, title).filter { it.isNotEmpty() }.joinToString(" ")
    }
}

/** Тема форума для списка тем. */
data class ForumTopicItem(
    val id: Int,
    val name: String,
    /** Цвет значка темы (RGB). */
    val color: Int,
    val isGeneral: Boolean,
    val isClosed: Boolean,
    val isPinned: Boolean,
    val unread: Int,
    val lastSender: String,
    val lastText: String,
    val lastDate: Int,
)

/** Тег сохранённого сообщения (реакция-тег) с подписью и числом сообщений. */
data class SavedTagItem(val emoji: String, val label: String, val count: Int)

enum class SavedTopicKind { NOTES, HIDDEN, CHAT }

/** Тема «Избранного»: заметки без источника, скрытый автор или чат-источник пересылки. */
data class SavedTopicItem(
    val id: Long,
    val kind: SavedTopicKind,
    /** Чат-источник (для [SavedTopicKind.CHAT]); иначе 0. */
    val sourceChatId: Long,
    /** Название источника; для NOTES и HIDDEN пусто — подпись выбирает экран. */
    val title: String,
    val isPinned: Boolean,
    val order: Long,
    val lastText: String,
    val lastDate: Int,
)

/** Автор сообщения для шапки в группах. */
data class SenderInfo(val key: Long, val name: String, val username: String?, val avatarFileId: Int?)

enum class ProfileKind { USER, BOT, GROUP, CHANNEL, OTHER }

/** Данные экрана профиля пользователя, группы или канала. */
data class ProfileDetails(
    val kind: ProfileKind,
    val chatId: Long,
    val title: String,
    val subtitle: String,
    val description: String,
    val phone: String?,
    /** Основной username без @. */
    val username: String?,
    val otherUsernames: List<String>,
    /** Ссылка вида t.me/... для групп и каналов. */
    val link: String?,
    val id: Long,
    val avatarFileId: Int?,
    val muted: Boolean = false,
    /** Можно менять название, описание и фото. */
    val canEdit: Boolean = false,
    /** Можно менять публичный адрес (создатель супергруппы или канала). */
    val canSetUsername: Boolean = false,
    val isCreator: Boolean = false,
    /** Это профиль самого пользователя: можно менять имя, «О себе» и фото. */
    val isSelf: Boolean = false,
    /** Личный канал пользователя, показанный в профиле (0 — не задан). */
    val personalChatId: Long = 0L,
    val personalChatTitle: String? = null,
    /** Пользователь в чёрном списке аккаунта. */
    val blocked: Boolean = false,
)

/** Подарок, показанный в профиле. Цвета — RGB без альфы (как в TDLib); 0 у обоих — фона нет. */
data class ProfileGift(
    val id: String,
    /** Название: у улучшенного подарка — имя, у обычного — пусто. */
    val title: String,
    /** Номер улучшенного подарка (0 — обычный). */
    val number: Int,
    /** Тираж улучшенного подарка (0 — неизвестен). */
    val totalCount: Int,
    val sticker: StickerItem,
    val backdropCenter: Int,
    val backdropEdge: Int,
    val starCount: Long,
    val pinned: Boolean,
    val date: Int,
    val text: String,
    val isUpgraded: Boolean,
)

/** Итог записи метки Yougram в «О себе»: [TooLong] — метка не помещается, [Failed] — временная ошибка (сеть, TDLib не готов). */
enum class BadgeSync { Ok, TooLong, Failed }

/** Подарки профиля: [total] — сколько их всего, [items] — загруженная часть. */
data class ProfileGifts(val total: Int, val items: List<ProfileGift>)

/** Права участников группы по умолчанию. */
data class GroupPerms(
    val sendMessages: Boolean,
    val sendPolls: Boolean,
    val sendOther: Boolean,
    val linkPreviews: Boolean,
    val inviteUsers: Boolean,
    val pinMessages: Boolean,
    val changeInfo: Boolean,
)

/** Участник группы для списка участников. */
data class GroupMemberItem(
    val userId: Long,
    val name: String,
    val username: String?,
    val avatarFileId: Int?,
    val role: String,
    val statusText: String,
    val isOnline: Boolean,
    val isCreator: Boolean,
    val isAdmin: Boolean,
)

/** Досье на пользователя: только то, что Telegram и так отдаёт клиенту о собеседнике. */
data class UserDossier(
    val id: Long,
    val name: String,
    val usernames: List<String>,
    val phone: String?,
    val bio: String,
    val isContact: Boolean,
    val isMutualContact: Boolean,
    val isPremium: Boolean,
    val isBot: Boolean,
    val isYougram: Boolean,
    val clientVersion: String?,
    val commonGroupsCount: Int,
    val commonGroups: List<String>,
    val deletedMessages: Int,
    /** Установлен ли премиум-статус (эмодзи рядом с именем). */
    val hasEmojiStatus: Boolean = false,
)

/** Контакт для UI. Аватарка берётся по [avatarFileId] через [ChatRepository.fileState]. */
data class ContactItem(
    val id: Long,
    val name: String,
    val statusText: String,
    val online: Boolean,
    val avatarFileId: Int?,
)

/** Результат проверки адреса (@username) нового канала. */
enum class UsernameCheck { Ok, Invalid, Occupied, TooMany, Unavailable }

/** Созданный чат; [warnings] — что не удалось сделать после создания (фото, описание, адрес, участники). */
data class CreatedChat(val chatId: Long, val warnings: List<String>)

/** Профиль текущего пользователя для шапки настроек. */
data class ProfileItem(
    val id: Long,
    val name: String,
    val phone: String,
    val username: String?,
    val avatarFileId: Int?,
)

enum class CallKind { OUTGOING, INCOMING, MISSED, DECLINED }

data class CallItem(
    val messageId: Long,
    val chatId: Long,
    val title: String,
    val avatarFileId: Int?,
    val isOutgoing: Boolean,
    val isVideo: Boolean,
    val kind: CallKind,
    /** Длительность в секундах; 0 — звонок не состоялся. */
    val duration: Int,
    val date: Int,
)

/** Страница истории звонков; пустой [nextOffset] — больше страниц нет. */
data class CallPage(val items: List<CallItem>, val nextOffset: String)

/** Сообщения удалены: [keptIds] сохранены в архиве шпиона, [removedIds] нужно убрать из списка. */
data class DeleteEvent(val chatId: Long, val keptIds: Set<Long>, val removedIds: Set<Long>)

/** Содержимое сообщения изменилось; [oldText] не null, если прежний текст добавлен в историю правок. */
/** Отправка завершена: временный id сообщения заменён настоящим. */
data class SendSucceededEvent(val chatId: Long, val oldMessageId: Long, val message: MessageItem)

/** Сообщение закреплено или откреплено в чате. */
data class PinEvent(val chatId: Long, val messageId: Long, val isPinned: Boolean)

/** Закреплённое сообщение для панели над чатом: краткий текст (или тип медиа). */
data class PinnedItem(val id: Long, val text: String)

data class ContentEvent(
    val chatId: Long,
    val messageId: Long,
    val text: String,
    val media: MediaItem?,
    val summary: String,
    val oldText: String?,
    val at: Int,
    val poll: PollItem? = null,
    /** Позиции эмодзи и скрытых ссылок нового текста: после правки старые смещения уже не подходят. */
    val emojis: List<CustomEmojiSpan> = emptyList(),
    val links: List<LinkSpan> = emptyList(),
    val location: LocationItem? = null,
)

/** Собеседник прочитал исходящие сообщения до [lastMessageId] включительно. */
data class ReadEvent(val chatId: Long, val lastMessageId: Long, val at: Int)

/** Действие собеседника в чате; [label] == null — действие закончилось. */
data class TypingEvent(val chatId: Long, val userId: Long, val label: String?)

/** Данные архива шпиона для открытого чата. */
data class SpySnapshot(
    val deleted: List<MessageItem>,
    val edits: Map<Long, List<EditRecord>>,
    val readAt: Map<Long, Int>,
)

class ChatRepository(
    private val telegram: TelegramClient,
    private val scope: CoroutineScope,
    private val settings: SettingsRepository,
    private val spy: SpyStore,
    private val context: Context,
    private val plugins: NativePluginManager? = null,
) {
    private val client get() = telegram.client

    /** Голосовые чаты групп и каналов (без звука, см. [app.yougram.feature.calls.data.GroupCallRepository]). */
    val groupCalls: app.yougram.feature.calls.data.GroupCallRepository by lazy { app.yougram.feature.calls.data.GroupCallRepository(client) }

    private data class ChatMeta(val isBot: Boolean, val isChannel: Boolean)
    private data class PendingSave(val chatId: Long, val name: String)

    private val metaCache = ConcurrentHashMap<Long, ChatMeta>()
    private val kindCache = ConcurrentHashMap<Long, ChatKind>()

    /** Сообщения, которые пользователь удаляет сам: шпион не должен оставлять их как «удалённые». */
    private val selfDeleting = ConcurrentHashMap.newKeySet<Long>()
    private val senderCache = ConcurrentHashMap<Long, SenderInfo>()
    private val pendingSaves = ConcurrentHashMap<Int, PendingSave>()

    private val _deletions = MutableSharedFlow<DeleteEvent>(extraBufferCapacity = 64)
    val deletions: SharedFlow<DeleteEvent> = _deletions.asSharedFlow()

    /** Временный id отправляемого сообщения → настоящий id после отправки. */
    private val sentIdMap = java.util.concurrent.ConcurrentHashMap<Long, Long>()

    private fun realId(messageId: Long): Long = sentIdMap[messageId] ?: messageId

    private val _sendSucceeded = MutableSharedFlow<SendSucceededEvent>(extraBufferCapacity = 64)
    val sendSucceeded: SharedFlow<SendSucceededEvent> = _sendSucceeded.asSharedFlow()
    private val _contentUpdates = MutableSharedFlow<ContentEvent>(extraBufferCapacity = 64)
    val contentUpdates: SharedFlow<ContentEvent> = _contentUpdates.asSharedFlow()

    private val _pinEvents = MutableSharedFlow<PinEvent>(extraBufferCapacity = 64)
    val pinEvents: SharedFlow<PinEvent> = _pinEvents.asSharedFlow()

    private val _readEvents = MutableSharedFlow<ReadEvent>(extraBufferCapacity = 64)
    val readEvents: SharedFlow<ReadEvent> = _readEvents.asSharedFlow()

    private val _typingEvents = MutableSharedFlow<TypingEvent>(extraBufferCapacity = 64)
    val typingEvents: SharedFlow<TypingEvent> = _typingEvents.asSharedFlow()

    private val _reactionEvents = MutableSharedFlow<ReactionEvent>(extraBufferCapacity = 64)
    val reactionEvents: SharedFlow<ReactionEvent> = _reactionEvents.asSharedFlow()

    private val _pollEvents = MutableSharedFlow<PollEvent>(extraBufferCapacity = 64)
    val pollEvents: SharedFlow<PollEvent> = _pollEvents.asSharedFlow()

    private val _yougramUsers = MutableStateFlow<Set<Long>>(emptySet())
    /** Пользователи, у которых найдена метка Yougram. */
    val yougramUsers: StateFlow<Set<Long>> = _yougramUsers.asStateFlow()

    private val _goldUsers = MutableStateFlow<Set<Long>>(YougramBadge.GOLD_USER_IDS)
    /** Пользователи с золотым значком помощника проекта. */
    val goldUsers: StateFlow<Set<Long>> = _goldUsers.asStateFlow()

    private val _creatorUsers = MutableStateFlow<Set<Long>>(setOf(YougramBadge.CREATOR_USER_ID))
    /** Пользователи с синим значком создателя Yougram. */
    val creatorUsers: StateFlow<Set<Long>> = _creatorUsers.asStateFlow()

    private val _ownUserId = MutableStateFlow(0L)

    /** Название чата для UI: чат с самим собой («Избранное») называется «Заметки». */
    private fun dev.g000sha256.tdl.dto.Chat.displayTitle(): String {
        val me = _ownUserId.value
        return if (me != 0L && (type as? ChatTypePrivate)?.userId == me) tr("Заметки") else title
    }
    /** Id текущего пользователя (0, пока не известен). */
    val ownUserId: StateFlow<Long> = _ownUserId.asStateFlow()

    private val _banners = MutableStateFlow<Map<Long, YougramBanner>>(emptyMap())
    /** Баннеры профилей пользователей Yougram (userId -> баннер). */
    val banners: StateFlow<Map<Long, YougramBanner>> = _banners.asStateFlow()

    private val _badgeStyles = MutableStateFlow<Map<Long, Int>>(emptyMap())
    /** Выбранный вид значка пользователей Yougram (userId -> 1..3; классический не хранится). */
    val badgeStyles: StateFlow<Map<Long, Int>> = _badgeStyles.asStateFlow()

    /** Обновляет метку и баннер пользователя по его актуальному bio. */
    private fun noteBio(userId: Long, bio: String) {
        val marked = YougramBadge.hasMarker(bio)
        val isGold = YougramBadge.isGoldUser(userId, bio)
        val isCreator = YougramBadge.isCreatorUser(userId, bio)
        _yougramUsers.update { if (marked) it + userId else it - userId }
        _goldUsers.update { if (isGold) it + userId else it - userId }
        _creatorUsers.update { if (isCreator) it + userId else it - userId }
        val banner = if (marked) YougramBadge.bannerOf(bio) else null
        _banners.update { if (banner != null) it + (userId to banner) else it - userId }
        val style = if (marked) YougramBadge.styleOf(bio) else 0
        _badgeStyles.update { if (style != 0) it + (userId to style) else it - userId }
    }

    private val badgeChecked = ConcurrentHashMap.newKeySet<Long>()
    private val badgeLimiter = Semaphore(3)

    /** Лениво проверяет bio пользователя на метку; результат кэшируется. */
    fun checkBadge(userId: Long) {
        if (userId <= 0L || _yougramUsers.value.contains(userId) || !badgeChecked.add(userId)) return
        scope.launch {
            badgeLimiter.withPermit {
                val full = when (val result = client.getUserFullInfo(userId = userId)) {
                    is TdlResult.Success -> result.result
                    is TdlResult.Failure -> null
                }
                if (full == null) {
                    badgeChecked.remove(userId) // не получилось — попробуем позже
                    return@withPermit
                }
                noteBio(userId, full.bio?.text.orEmpty())
            }
        }
    }

    /**
     * Приводит хвост bio текущего пользователя к нужному виду: метка Yougram и, если задан, баннер
     * (или ничего, если [enabled] выключен). Возвращает true, если после записи bio совпало с желаемым.
     */
    suspend fun syncOwnBadge(enabled: Boolean, banner: YougramBanner? = null, badgeStyle: Int = 0): BadgeSync {
        val me = client.getMe().getOrThrow()
        _ownUserId.value = me.id
        val bio = client.getUserFullInfo(userId = me.id).getOrThrow().bio?.text.orEmpty()
        val payload = YougramBadge.payload(banner, badgeStyle)
        // Лимит «О себе» у Premium больше (140), чем у обычного аккаунта (70): берём его у TDLib.
        val limit = maxOf(
            ((client.getOption(name = "bio_length_max") as? TdlResult.Success)?.result as? OptionValueInteger)?.value?.toInt() ?: 0,
            if (me.isPremium) YougramBadge.BIO_LIMIT_PREMIUM else YougramBadge.BIO_LIMIT,
        )
        val base = YougramBadge.strip(bio)
        val full = YougramBadge.MARKER + payload + YougramBadge.versionPayload()
        val short = YougramBadge.MARKER + payload
        // Не помещается с версией клиента — публикуем метку без неё; не помещается и так — сообщаем пользователю.
        val desired = when {
            !enabled -> ""
            base.length + full.length <= limit -> full
            base.length + short.length <= limit -> short
            else -> return BadgeSync.TooLong
        }
        if (YougramBadge.tail(bio) != desired) {
            client.setBio(bio = base + desired).getOrThrow()
        }
        val after = client.getUserFullInfo(userId = me.id).getOrThrow().bio?.text.orEmpty()
        noteBio(me.id, after)
        return if (YougramBadge.tail(after) == desired) BadgeSync.Ok else BadgeSync.Failed
    }

    private suspend fun <T> io(block: () -> T): T = withContext(Dispatchers.IO) { block() }

    private fun now(): Int = (System.currentTimeMillis() / 1000).toInt()

    /**
     * Собственное состояние чата. DTO из TDLib — не data-классы (у них нет copy()),
     * поэтому храним нужные поля сами и обновляем их по апдейтам.
     */
    private data class ChatState(
        val id: Long,
        val title: String,
        val lastMessage: MessageItem?,
        val unreadCount: Int,
        /** Позиция в главном списке; 0 — чата в списке нет. */
        val order: Long,
        val avatarFileId: Int? = null,
        val avatarPath: String? = null,
        /** Позиции в папках: id папки -> order. */
        val folderOrders: Map<Int, Long> = emptyMap(),
        /** Позиция в архиве; 0 — чата в архиве нет. */
        val archiveOrder: Long = 0L,
        val muted: Boolean = false,
        /** Где закреплён: 0 — главный список, id папки — папка. */
        val pinnedLists: Set<Int> = emptySet(),
        val lastReadOutboxId: Long = 0L,
    )

    /** Ключ списка для закрепа: 0 — главный, id папки; архив и прочее не учитываем. */
    private fun pinKey(list: dev.g000sha256.tdl.dto.ChatList): Int? = when (list) {
        is ChatListMain -> 0
        is ChatListFolder -> list.chatFolderId
        else -> null
    }

    /** Аватарки чатов, которые известны, но ещё не скачаны: качаем, только когда UI их запросил (чат показан). */
    private val lazyAvatars = java.util.Collections.newSetFromMap(java.util.concurrent.ConcurrentHashMap<Int, Boolean>())

    private val chatStates = MutableStateFlow<Map<Long, ChatState>>(emptyMap())

    /** Состояния всех файлов, которые встречались в сообщениях: fileId -> состояние. */
    private val fileStates = MutableStateFlow<Map<Int, FileState>>(emptyMap())

    private val _chats = MutableStateFlow<List<ChatItem>>(emptyList())
    val chats: StateFlow<List<ChatItem>> = _chats.asStateFlow()

    private val _archivedChats = MutableStateFlow<List<ChatItem>>(emptyList())
    val archivedChats: StateFlow<List<ChatItem>> = _archivedChats.asStateFlow()

    private val _folders = MutableStateFlow<List<ChatFolderItem>>(emptyList())
    val folders: StateFlow<List<ChatFolderItem>> = _folders.asStateFlow()

    private val _newMessages = MutableSharedFlow<MessageItem>(extraBufferCapacity = 64)
    val newMessages: SharedFlow<MessageItem> = _newMessages.asSharedFlow()

    /** Подписки нужно оформить до первого запроса, поэтому вызывается из AppContainer.start(). */
    fun start() {
        scope.launch {
            client.savedMessagesTopicUpdates.collect { update ->
                savedTopicRaw[update.topic.id] = update.topic
                _savedTopicsVersion.value++
            }
        }
        scope.launch {
            client.chatFoldersUpdates.collect { update ->
                _folders.value = update.chatFolders.orEmpty().filterNotNull().map {
                    ChatFolderItem(id = it.id, title = it.name.text.text)
                }
            }
        }
        scope.launch {
            client.newChatUpdates.collect { update ->
                if (_ownUserId.value == 0L) runCatching { _ownUserId.value = client.getMe().getOrThrow().id }
                val chat = update.chat
                val order = chat.positions.firstOrNull { it.list is ChatListMain }?.order ?: 0L
                val folderOrders = chat.positions
                    .mapNotNull { p -> (p.list as? ChatListFolder)?.let { it.chatFolderId to p.order } }
                    .toMap()
                val archiveOrder = chat.positions.firstOrNull { it.list is ChatListArchive }?.order ?: 0L
                val avatar = chat.photo?.small
                val avatarDone = avatar?.local?.isDownloadingCompleted == true
                val state = ChatState(
                    id = chat.id,
                    title = chat.displayTitle(),
                    lastMessage = chat.lastMessage?.toItem(),
                    unreadCount = chat.unreadCount,
                    order = order,
                    avatarFileId = avatar?.id,
                    avatarPath = if (avatarDone) avatar?.local?.path?.takeIf { it.isNotEmpty() } else null,
                    folderOrders = folderOrders,
                    archiveOrder = archiveOrder,
                    muted = chat.notificationSettings.muteFor > 0,
                    pinnedLists = chat.positions.filter { it.isPinned }.mapNotNull { pinKey(it.list) }.toSet(),
                    lastReadOutboxId = chat.lastReadOutboxMessageId,
                )
                chatStates.update { it + (chat.id to state) }
                // Аватарку и последнее сообщение подтягиваем лениво: только когда чат показан на экране.
                if (avatar != null && !avatarDone) lazyAvatars.add(avatar.id)
                publish()
            }
        }
        scope.launch {
            client.chatPhotoUpdates.collect { update ->
                val avatar = update.photo?.small
                val avatarDone = avatar?.local?.isDownloadingCompleted == true
                chatStates.update { map ->
                    val state = map[update.chatId] ?: return@update map
                    map + (update.chatId to state.copy(
                        avatarFileId = avatar?.id,
                        avatarPath = if (avatarDone) avatar?.local?.path?.takeIf { it.isNotEmpty() } else null,
                    ))
                }
                if (avatar != null && !avatarDone) lazyAvatars.add(avatar.id)
                publish()
            }
        }
        scope.launch {
            // Любое обновление файла: сначала запоминаем состояние (для медиа), затем обрабатываем аватарки.
            client.fileUpdates.collect { update ->
                val file = update.file
                track(file)
                if (!file.local.isDownloadingCompleted) return@collect
                val path = file.local.path.takeIf { it.isNotEmpty() } ?: return@collect
                pendingSaves.remove(file.id)?.let { copyAttachment(path, it) }
                var changed = false
                chatStates.update { map ->
                    map.mapValues { (_, state) ->
                        if (state.avatarFileId == file.id && state.avatarPath != path) {
                            changed = true
                            state.copy(avatarPath = path)
                        } else state
                    }
                }
                if (changed) publish()
            }
        }
        scope.launch {
            client.chatLastMessageUpdates.collect { update ->
                chatStates.update { map ->
                    val state = map[update.chatId] ?: return@update map
                    val order = update.positions.firstOrNull { it.list is ChatListMain }?.order ?: state.order
                    val folderOrders = update.positions
                        .mapNotNull { p -> (p.list as? ChatListFolder)?.let { it.chatFolderId to p.order } }
                        .toMap()
                    map + (update.chatId to state.copy(
                        lastMessage = update.lastMessage?.toItem(),
                        order = order,
                        folderOrders = folderOrders,
                        archiveOrder = update.positions.firstOrNull { it.list is ChatListArchive }?.order ?: 0L,
                        pinnedLists = update.positions.filter { it.isPinned }.mapNotNull { pinKey(it.list) }.toSet(),
                    ))
                }
                publish()
            }
        }
        scope.launch {
            client.chatPositionUpdates.collect { update ->
                val list = update.position.list
                if (list is ChatListMain || list is ChatListFolder || list is ChatListArchive) {
                    chatStates.update { map ->
                        val state = map[update.chatId] ?: return@update map
                        val key = pinKey(list)
                        val pinned = if (key == null) state.pinnedLists
                        else if (update.position.isPinned) state.pinnedLists + key else state.pinnedLists - key
                        val new = when (list) {
                            is ChatListMain -> state.copy(order = update.position.order, pinnedLists = pinned)
                            is ChatListArchive -> state.copy(archiveOrder = update.position.order)
                            is ChatListFolder -> state.copy(
                                folderOrders = state.folderOrders + (list.chatFolderId to update.position.order),
                                pinnedLists = pinned,
                            )
                            else -> state
                        }
                        map + (update.chatId to new)
                    }
                    publish()
                }
            }
        }
        scope.launch {
            client.chatNotificationSettingsUpdates.collect { update ->
                chatStates.update { map ->
                    val state = map[update.chatId] ?: return@update map
                    map + (update.chatId to state.copy(muted = update.notificationSettings.muteFor > 0))
                }
                publish()
            }
        }
        scope.launch {
            client.chatReadInboxUpdates.collect { update ->
                chatStates.update { map ->
                    val state = map[update.chatId] ?: return@update map
                    map + (update.chatId to state.copy(unreadCount = update.unreadCount))
                }
                publish()
            }
        }
        scope.launch {
            client.newMessageUpdates.collect { update ->
                val item = update.message.toItem()
                _newMessages.tryEmit(item)
                plugins?.emitMessageReceived(PluginMessage.from(item, update.message.content))
                onSpyMessage(item)
            }
        }
        scope.launch {
            client.messageInteractionInfoUpdates.collect { update ->
                _reactionEvents.tryEmit(
                    ReactionEvent(
                        update.chatId,
                        update.messageId,
                        update.interactionInfo.toReactions(),
                        update.interactionInfo?.viewCount ?: 0,
                    ),
                )
            }
        }
        scope.launch {
            client.messageIsPinnedUpdates.collect { update ->
                _pinEvents.tryEmit(PinEvent(update.chatId, update.messageId, update.isPinned))
            }
        }
        scope.launch {
            client.messageSendSucceededUpdates.collect { update ->
                // Запоминаем соответствие временного id настоящему: правка/удаление/закрепление
                // по старому id (например, взятому до подтверждения отправки) дают «Message not found».
                sentIdMap[update.oldMessageId] = update.message.id
                plugins?.emitMessageSent(PluginMessage.from(update.message.toItem(), update.message.content), update.oldMessageId)
                _sendSucceeded.tryEmit(
                    SendSucceededEvent(update.message.chatId, update.oldMessageId, update.message.toItem()),
                )
            }
        }
        scope.launch {
            client.pollUpdates.collect { update ->
                _pollEvents.tryEmit(PollEvent(update.poll.toItem()))
            }
        }
        // Режим шпиона: удаление, правки, прочтение, онлайн.
        scope.launch {
            client.deleteMessagesUpdates.collect { update ->
                // fromCache — сообщения лишь выгружены из памяти TDLib, а не удалены.
                if (!update.isPermanent || update.fromCache) return@collect
                val ids = update.messageIds.toList()
                val own = ids.filter { selfDeleting.remove(it) }.toSet()
                val rest = ids.filterNot { it in own }
                val kept = if (settings.spyPrefs.value.saveDeleted && rest.isNotEmpty()) {
                    io { spy.markDeleted(update.chatId, rest, now()) }
                } else emptySet()
                _deletions.tryEmit(DeleteEvent(update.chatId, kept, ids.toSet() - kept))
                plugins?.emitMessageDeleted(update.chatId, ids)
            }
        }
        scope.launch {
            client.messageContentUpdates.collect { update ->
                val content = update.newContent
                val text = bodyOf(content, isOutgoing = false)
                val media = content.toMedia()
                val locationItem = content.toLocationItem()
                val summary = (content as? MessagePoll)?.poll?.let { "📊 ${it.question.text}" }
                    ?: locationItem?.let { locationSummary(it) } ?: summaryOf(text, media)
                val at = now()
                val old = io {
                    spy.recordEdit(update.chatId, update.messageId, text, summary, at, settings.spyPrefs.value.saveEdits)
                }
                _contentUpdates.tryEmit(
                    ContentEvent(
                        update.chatId, update.messageId, text, media, summary, old, at,
                        (content as? MessagePoll)?.poll?.toItem(),
                        emojisOf(content), linksOf(content),
                        location = locationItem,
                    ),
                )
                plugins?.events?.emit("message_edited", linkedMapOf(
                    "chat_id" to update.chatId,
                    "message_id" to update.messageId,
                    "text" to text,
                    "type" to content.javaClass.simpleName.removePrefix("Message"),
                    "content" to app.yougram.plugin.TdObjectMapper.toMap(content),
                    "media" to media?.let { m -> linkedMapOf("kind" to m.kind.name, "file_id" to m.fileId, "preview_file_id" to m.previewFileId, "width" to m.width, "height" to m.height, "name" to m.name, "mime_type" to m.mimeType, "size" to m.size, "duration" to m.duration) },
                ))
            }
        }
        scope.launch {
            client.chatReadOutboxUpdates.collect { update ->
                chatStates.update { map ->
                    val state = map[update.chatId] ?: return@update map
                    map + (update.chatId to state.copy(lastReadOutboxId = update.lastReadOutboxMessageId))
                }
                publish()
                if (!settings.spyPrefs.value.saveReadDate) return@collect
                val at = now()
                io { spy.markRead(update.chatId, update.lastReadOutboxMessageId, at) }
                _readEvents.tryEmit(ReadEvent(update.chatId, update.lastReadOutboxMessageId, at))
            }
        }
        // Статус набора: только ЛС и/или выбранные люди в группах.
        scope.launch {
            client.chatActionUpdates.collect { update ->
                val userId = (update.senderId as? MessageSenderUser)?.userId ?: return@collect
                if (userId == _ownUserId.value) return@collect
                val allowed = when (chatKind(update.chatId)) {
                    ChatKind.PRIVATE -> true
                    ChatKind.GROUP -> true
                    ChatKind.CHANNEL -> false
                }
                if (!allowed) return@collect
                _typingEvents.tryEmit(TypingEvent(update.chatId, userId, actionLabel(update.action)))
            }
        }
        scope.launch {
            client.userStatusUpdates.collect { update ->
                if (!settings.spyPrefs.value.saveLastOnline) return@collect
                when (val status = update.status) {
                    is UserStatusOnline -> io { spy.setLastSeen(update.userId, now()) }
                    is UserStatusOffline -> io { spy.setLastSeen(update.userId, status.wasOnline) }
                    else -> Unit
                }
            }
        }
    }

    /** Реакция шпиона на новое сообщение: архив, «последний онлайн», сохранение вложений. */
    private suspend fun onSpyMessage(item: MessageItem) {
        val p = settings.spyPrefs.value
        val sender = item.senderUserId
        if (p.saveLastOnline && !item.isOutgoing && sender != null) {
            io { spy.setLastSeen(sender, item.date) }
        }
        archive(listOf(item))
        maybeSaveAttachment(item)
    }

    private suspend fun archive(items: List<MessageItem>) {
        val p = settings.spyPrefs.value
        if (items.isEmpty() || !(p.saveDeleted || p.saveEdits || p.saveReadDate)) return
        if (!p.saveInBots && chatMeta(items.first().chatId).isBot) return
        io { spy.upsert(items) }
    }

    /**
     * Команды ботов для подсказки по «/». В личном чате с ботом — его команды как есть;
     * в группах — команды всех ботов группы в виде «команда@бот» (так их понимает Telegram).
     */
    suspend fun botCommands(chatId: Long): List<Pair<String, String>> = runCatching {
        val type = client.getChat(chatId = chatId).getOrThrow().type
        when (type) {
            is ChatTypePrivate -> {
                val user = client.getUser(userId = type.userId).getOrThrow()
                if (user.type !is UserTypeBot) return@runCatching emptyList()
                val full = client.getUserFullInfo(userId = type.userId).getOrThrow()
                full.botInfo?.commands?.map { it.command to it.description }.orEmpty()
            }
            is ChatTypeSupergroup -> {
                if (type.isChannel) return@runCatching emptyList()
                val full = client.getSupergroupFullInfo(supergroupId = type.supergroupId).getOrThrow()
                groupBotCommands(full.botCommands.toList())
            }
            is ChatTypeBasicGroup -> {
                val full = client.getBasicGroupFullInfo(basicGroupId = type.basicGroupId).getOrThrow()
                groupBotCommands(full.botCommands.toList())
            }
            else -> emptyList()
        }
    }.getOrDefault(emptyList())

    private suspend fun groupBotCommands(bots: List<dev.g000sha256.tdl.dto.BotCommands>): List<Pair<String, String>> =
        bots.flatMap { entry ->
            val username = (client.getUser(userId = entry.botUserId) as? TdlResult.Success)?.result
                ?.usernames?.activeUsernames?.firstOrNull() ?: return@flatMap emptyList()
            entry.commands.map { "${it.command}@$username" to it.description }
        }

    /** Участник чата для подсказки упоминания по «@». */
    data class MentionCandidate(val userId: Long, val name: String, val username: String?)

    /** Поиск участников группы по началу имени или username для упоминания. В личных чатах и каналах — пусто. */
    suspend fun searchMentions(chatId: Long, query: String): List<MentionCandidate> = runCatching {
        val type = client.getChat(chatId = chatId).getOrThrow().type
        val isGroup = type is ChatTypeBasicGroup || (type is ChatTypeSupergroup && !type.isChannel)
        if (!isGroup) return@runCatching emptyList()
        val members = client.searchChatMembers(chatId = chatId, query = query, limit = 20, filter = null).getOrThrow()
        members.members.mapNotNull { m ->
            val userId = (m.memberId as? MessageSenderUser)?.userId ?: return@mapNotNull null
            val user = (client.getUser(userId = userId) as? TdlResult.Success)?.result ?: return@mapNotNull null
            if (user.type is dev.g000sha256.tdl.dto.UserTypeDeleted) return@mapNotNull null
            MentionCandidate(
                userId = userId,
                name = "${user.firstName} ${user.lastName}".trim().ifEmpty { user.usernames?.activeUsernames?.firstOrNull().orEmpty() },
                username = user.usernames?.activeUsernames?.firstOrNull(),
            )
        }
    }.getOrDefault(emptyList())

    private fun actionLabel(a: ChatAction): String? = when (a) {
        is ChatActionCancel -> null
        is ChatActionTyping -> tr("печатает")
        is ChatActionRecordingVoiceNote -> tr("записывает голосовое")
        is ChatActionRecordingVideoNote -> tr("записывает кружок")
        is ChatActionUploadingPhoto -> tr("отправляет фото")
        is ChatActionUploadingVideo -> tr("отправляет видео")
        is ChatActionUploadingDocument -> tr("отправляет файл")
        is ChatActionChoosingSticker -> tr("выбирает стикер")
        else -> tr("что-то делает")
    }

    /** Личный чат с ботом (для автоответчика и подобных функций). */
    suspend fun isBotChat(chatId: Long): Boolean = chatMeta(chatId).isBot

    private suspend fun chatMeta(chatId: Long): ChatMeta {
        metaCache[chatId]?.let { return it }
        val meta = runCatching {
            val type = client.getChat(chatId = chatId).getOrThrow().type
            val bot = type is ChatTypePrivate &&
                    client.getUser(userId = type.userId).getOrThrow().type is UserTypeBot
            ChatMeta(isBot = bot, isChannel = type is ChatTypeSupergroup && type.isChannel)
        }.getOrNull() ?: return ChatMeta(isBot = false, isChannel = false)
        metaCache[chatId] = meta
        return meta
    }

    private suspend fun maybeSaveAttachment(item: MessageItem) {
        val p = settings.spyPrefs.value
        val media = item.media ?: return
        if (!p.saveAttachments || item.isOutgoing) return
        if (media.size > MAX_AUTO_ATTACHMENT) return
        val limit = p.maxFolderBytes
        if (limit != null && media.size > limit) return
        val meta = chatMeta(item.chatId)
        if (meta.isBot && !p.saveInBots) return
        if (meta.isChannel && !p.attachmentsChannels) return
        // Сами ничего не качаем (иначе вложения всех чатов копятся в фоне и занимают память):
        // только запоминаем, что файл надо сохранить. Копия сделается, когда файл скачается
        // там, где сообщение реально просмотрено (автозагрузка в открытом чате или нажатие).
        if (pendingSaves.size > MAX_PENDING_SAVES) pendingSaves.clear()
        pendingSaves[media.fileId] = PendingSave(item.chatId, attachmentName(item, media))
    }

    private fun attachmentName(item: MessageItem, media: MediaItem): String {
        val ext = when (media.mimeType) {
            "image/jpeg" -> ".jpg"
            "image/png" -> ".png"
            "video/mp4" -> ".mp4"
            else -> ""
        }
        val base = media.name.ifEmpty { "${media.kind.name.lowercase()}_${item.id}$ext" }
        return "${item.id}_$base".replace(Regex("[\\\\/:*?\"<>|]"), "_")
    }

    private fun attachmentsRoot(): File {
        val folder = settings.spyPrefs.value.folderName.replace(Regex("[\\\\/:*?\"<>|]"), "_").ifBlank { SpyPrefs.DEFAULT_FOLDER }
        return File(context.getExternalFilesDir(null) ?: context.filesDir, folder)
    }

    private suspend fun copyAttachment(path: String, save: PendingSave) {
        io {
            runCatching {
                val src = File(path)
                if (!src.exists()) return@runCatching
                val root = attachmentsRoot()
                val dir = File(root, save.chatId.toString()).apply { mkdirs() }
                val dst = File(dir, save.name)
                if (!dst.exists()) src.copyTo(dst)
                pruneAttachments(root)
            }
        }
    }

    /** Если папка вложений больше лимита — удаляет самые старые файлы. */
    private fun pruneAttachments(root: File) {
        val limit = settings.spyPrefs.value.maxFolderBytes ?: return
        val files = root.walkTopDown().filter { it.isFile }.sortedBy { it.lastModified() }.toMutableList()
        var total = files.sumOf { it.length() }
        for (f in files) {
            if (total <= limit) break
            total -= f.length()
            f.delete()
        }
    }

    /** Сохранённые удалённые сообщения, правки и время прочтения чата. */
    suspend fun spySnapshot(chatId: Long): SpySnapshot = io {
        SpySnapshot(
            deleted = spy.deleted(chatId).map {
                MessageItem(
                    id = it.id,
                    chatId = it.chatId,
                    text = it.text.ifEmpty { it.summary },
                    isOutgoing = it.outgoing,
                    date = it.date,
                    summary = it.summary,
                    senderUserId = it.senderId.takeIf { id -> id != 0L },
                )
            },
            edits = spy.edits(chatId),
            readAt = spy.readTimes(chatId),
        )
    }

    /** Пользователи из чёрного списка (для фильтра «скрывать от пользователей в ЧС»). */
    suspend fun blockedUserIds(): Set<Long> =
        client.getBlockedMessageSenders(blockList = BlockListMain(), offset = 0, limit = 100).getOrThrow()
            .senders.mapNotNull { (it as? MessageSenderUser)?.userId }.toSet()

    private fun formatGiveawayDate(seconds: Int): String =
        java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.MEDIUM, java.text.DateFormat.SHORT)
            .format(java.util.Date(seconds * 1000L))

    /**
     * Подробности розыгрыша для окна по нажатию на карточку: свой статус участия или итог и победители.
     * [messageId] — сообщение-розыгрыш, [winnerIds] — победители из сообщения «Победители розыгрыша».
     */
    suspend fun giveawayDetails(chatId: Long, messageId: Long, winnerIds: List<Long>): GiveawayDetails {
        val winners = winnerIds.map { userName(it) }
        val lines = mutableListOf<String>()
        when (val info = client.getGiveawayInfo(chatId = chatId, messageId = messageId).getOrThrow()) {
            is dev.g000sha256.tdl.dto.GiveawayInfoOngoing -> {
                lines += tr("Создан: {0}", formatGiveawayDate(info.creationDate))
                lines += if (info.isEnded) tr("Время вышло, победители выбираются") else tr("Розыгрыш идёт")
                lines += when (info.status) {
                    is dev.g000sha256.tdl.dto.GiveawayParticipantStatusEligible -> tr("Вы можете участвовать: подпишитесь на канал")
                    is dev.g000sha256.tdl.dto.GiveawayParticipantStatusParticipating -> tr("Вы участвуете в розыгрыше")
                    is dev.g000sha256.tdl.dto.GiveawayParticipantStatusAlreadyWasMember -> tr("Вы вступили в канал до начала розыгрыша и не участвуете")
                    is dev.g000sha256.tdl.dto.GiveawayParticipantStatusAdministrator -> tr("Администраторы не участвуют")
                    else -> tr("Вы не можете участвовать в этом розыгрыше")
                }
            }
            is dev.g000sha256.tdl.dto.GiveawayInfoCompleted -> {
                lines += tr("Создан: {0}", formatGiveawayDate(info.creationDate))
                lines += tr("Итоги подведены: {0}", formatGiveawayDate(info.actualWinnersSelectionDate))
                lines += tr("Победителей: {0}", info.winnerCount)
                if (info.activationCount > 0) lines += tr("Призов получено: {0}", info.activationCount)
                if (info.wasRefunded) lines += tr("Розыгрыш отменён, оплата возвращена")
                else if (info.isWinner) lines += tr("Вы победили!")
            }
            else -> Unit
        }
        return GiveawayDetails(lines, winners)
    }

    suspend fun userName(userId: Long): String = runCatching {
        client.getUser(userId = userId).getOrThrow().let { "${it.firstName} ${it.lastName}".trim() }
    }.getOrNull().orEmpty().ifEmpty { "ID $userId" }

    /** Запускает фоновую загрузку аватарки; по готовности придёт updateFile. */
    private fun downloadAvatar(fileId: Int) {
        scope.launch {
            client.downloadFile(
                fileId = fileId,
                priority = 1,
                offset = 0L,
                limit = 0L,
                synchronous = false,
            )
        }
    }

    /** Поток состояния файла (путь, прогресс) для UI. Первая подписка на ещё не скачанную аватарку чата запускает её загрузку. */
    fun fileState(fileId: Int): Flow<FileState> =
        fileStates.map { it[fileId] ?: FileState() }.distinctUntilChanged()
            .onStart { if (lazyAvatars.remove(fileId)) downloadAvatar(fileId) }

    /**
     * Строка чата попала на экран (просматривается): добираем последнее сообщение, если TDLib отдал чат без него.
     * Чаты, которые не показаны и не открыты, не трогаем.
     */
    fun chatShown(chatId: Long) {
        val state = chatStates.value[chatId]
        if (state?.lastMessage == null) backfillLastMessage(chatId)
        // Аватарка чата в списке читается из ChatItem.avatarPath, а не через fileState(), поэтому «ленивую» загрузку
        // никто не запускал и аватарки не появлялись. Запрашиваем её, когда строка попала на экран (повтор безопасен).
        val avatarId = state?.avatarFileId
        if (avatarId != null && state.avatarPath == null) {
            lazyAvatars.remove(avatarId)
            downloadAvatar(avatarId)
        }
    }

    suspend fun getLastReadOutboxMessageId(chatId: Long): Long = runCatching {
        client.getChat(chatId = chatId).getOrThrow().lastReadOutboxMessageId
    }.getOrDefault(0L)

    // ---- Память приложения: предупреждение и лимит автозагрузки ----

    @Volatile private var storageBytes = 0L
    @Volatile private var storageCheckedAt = 0L
    private val storageMutex = kotlinx.coroutines.sync.Mutex()
    /** Очистка и подсчёт размеров кэша не должны идти одновременно: TDLib обрывает одну из них. */
    private val storageOpMutex = kotlinx.coroutines.sync.Mutex()
    private var warnShown = false
    private var capShown = false

    private val _storageAlert = MutableStateFlow<StorageAlert?>(null)
    val storageAlert: StateFlow<StorageAlert?> = _storageAlert.asStateFlow()

    fun dismissStorageAlert() { _storageAlert.value = null }

    /** Сколько места занимает приложение (файлы + база TDLib). Результат кэшируется на [STORAGE_TTL_MS]. */
    private suspend fun storageUsage(force: Boolean = false): Long = storageMutex.withLock {
        val nowMs = System.currentTimeMillis()
        if (force || nowMs - storageCheckedAt > STORAGE_TTL_MS) {
            val stats = (client.getStorageStatisticsFast() as? TdlResult.Success)?.result
            if (stats != null) {
                storageBytes = stats.filesSize + stats.databaseSize
                storageCheckedAt = nowMs
                evaluateStorage(storageBytes)
            }
        }
        storageBytes
    }

    /** Показывает предупреждение один раз за превышение порога; после очистки снова становится активным. */
    private fun evaluateStorage(used: Long) {
        val prefs = settings.dataPrefs.value
        val warn = prefs.storageWarnBytes
        val cap = prefs.autoDownloadCapBytes
        val overCap = cap > 0 && used >= cap
        val overWarn = warn > 0 && used >= warn
        if (!overWarn) warnShown = false
        if (!overCap) capShown = false
        when {
            overCap && !capShown -> {
                capShown = true
                warnShown = true
                _storageAlert.value = StorageAlert(used, limitReached = true)
            }
            overWarn && !overCap && !warnShown -> {
                warnShown = true
                _storageAlert.value = StorageAlert(used, limitReached = false)
            }
        }
    }

    /** Проверить занятую память (и при необходимости показать предупреждение). */
    fun checkStorage() {
        autoCleanup()
        scope.launch { storageUsage() }
    }

    @Volatile private var autoCleanDone = false

    /**
     * Один раз за запуск приложения: удаляет временные файлы старше суток и, если включена автоочистка,
     * кэшированные файлы Telegram, которые не открывали заданное число дней.
     */
    private fun autoCleanup() {
        if (autoCleanDone) return
        autoCleanDone = true
        scope.launch {
            withContext(Dispatchers.IO) {
                runCatching {
                    val limit = System.currentTimeMillis() - 24L * 60 * 60 * 1000
                    context.cacheDir.listFiles().orEmpty()
                        .filter { !it.name.startsWith("voip") && !it.name.startsWith("spy_import") && it.lastModified() < limit }
                        .forEach { it.deleteRecursively() }
                }
            }
            val days = settings.dataPrefs.value.cacheTtlDays
            if (days > 0) {
                storageOpMutex.withLock {
                    runCatching {
                        client.optimizeStorage(
                            size = -1L,
                            ttl = days * 24 * 60 * 60,
                            count = -1,
                            immunityDelay = -1,
                            fileTypes = emptyArray(),
                            chatIds = longArrayOf(),
                            excludeChatIds = longArrayOf(),
                            returnDeletedFileStatistics = false,
                            chatLimit = 0,
                        ).getOrThrow()
                    }.onFailure { android.util.Log.w("YougramCache", "auto cleanup failed: ${it.message}") }
                }
                storageUsage(force = true)
            }
        }
    }

    /** Можно ли сейчас качать что-то само: false, если занято не меньше лимита автозагрузки. */
    private suspend fun autoDownloadAllowed(): Boolean {
        val cap = settings.dataPrefs.value.autoDownloadCapBytes
        val used = storageUsage()
        return cap <= 0 || used < cap
    }

    /** Автоматическая загрузка (без нажатия пользователя): уважает лимит памяти. Ручная — [download]. */
    fun autoDownload(fileId: Int, priority: Int = 8, size: Long = 0L) {
        // Файлы крупнее 15 МБ сами не качаются — только по нажатию пользователя.
        if (size > AUTO_DOWNLOAD_MAX_BYTES) return
        scope.launch {
            if (autoDownloadAllowed()) download(fileId, priority)
        }
    }

    /**
     * Удаляет кэшированные файлы (медиа можно скачать заново) и пересчитывает занятую память.
     * Возвращает, сколько байт освобождено (по статистике TDLib, не меньше 0).
     */
    suspend fun clearCache(categories: Set<CacheCategory> = CacheCategory.entries.toSet()): Long {
        // Выбраны все категории — полная очистка (в том числе типы вне списка: голосовые, стикеры и т.п.).
        val everything = categories.containsAll(CacheCategory.entries)
        if (categories.isEmpty()) return 0L
        val beforeStats = (client.getStorageStatisticsFast() as? TdlResult.Success)?.result
        val before = beforeStats?.let { it.filesSize + it.databaseSize } ?: 0L
        android.util.Log.i("YougramCache", "clearCache start: categories=$categories everything=$everything files=${beforeStats?.filesSize} db=${beforeStats?.databaseSize}")
        if (everything) {
            // Временные файлы самого приложения (черновики вложений, записи голосовых/кружков, скачанные обновления).
            // Состояние звонков (voip*) не трогаем.
            withContext(Dispatchers.IO) {
                runCatching {
                    context.cacheDir.listFiles().orEmpty()
                        .filter { !it.name.startsWith("voip") && !it.name.startsWith("spy_import") }
                        .forEach { it.deleteRecursively() }
                }
            }
        }
        val types = if (everything) emptyArray() else categories.flatMap { it.fileTypes() }.toTypedArray()
        // TDLib обрывает очистку («Request aborted»), если в это время идёт другая операция с хранилищем
        // (подсчёт размеров, внутренняя оптимизация). Работаем по очереди и повторяем несколько раз.
        storageOpMutex.withLock {
            var attempt = 0
            while (true) {
                try {
                    client.optimizeStorage(
                        size = 0L,
                        ttl = 0,
                        count = 0,
                        immunityDelay = 0,
                        // Пустой массив — все типы; иначе только выбранные категории.
                        fileTypes = types,
                        chatIds = longArrayOf(),
                        excludeChatIds = longArrayOf(),
                        returnDeletedFileStatistics = false,
                        chatLimit = 0,
                    ).getOrThrow()
                    android.util.Log.i("YougramCache", "optimizeStorage ok, attempt=$attempt")
                    break
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (e: Exception) {
                    val aborted = e.message?.contains("aborted", ignoreCase = true) == true
                    android.util.Log.w("YougramCache", "optimizeStorage failed, attempt=$attempt aborted=$aborted: ${e.message}")
                    if (!aborted || ++attempt >= 6) throw e
                    kotlinx.coroutines.delay(800L * attempt)
                }
            }
        }
        // optimizeStorage удаляет только файлы, про которые знает база TDLib. «Осиротевшие» файлы
        // (после сбоев, переустановки, смены версии) и то, что TDLib считает занятым, остаются на диске —
        // из-за этого кэш раньше почти не уменьшался. Дочищаем папки выбранных категорий сами:
        // если файл понадобится снова, TDLib заметит, что его нет, и скачает заново.
        val swept = withContext(Dispatchers.IO) { sweepFilesDir(categories, everything) }
        android.util.Log.i("YougramCache", "sweep removed $swept bytes")
        _storageAlert.value = null
        warnShown = false
        capShown = false
        val after = storageUsage(force = true)
        val afterStats = (client.getStorageStatisticsFast() as? TdlResult.Success)?.result
        android.util.Log.i("YougramCache", "clearCache done: before=$before after=$after files=${afterStats?.filesSize} db=${afterStats?.databaseSize}")
        // Осиротевшие файлы TDLib в своей статистике не видит, поэтому берём большее из двух чисел.
        return maxOf((before - after).coerceAtLeast(0L), swept)
    }

    /**
     * Удаляет файлы из папки TDLib для выбранных категорий; при полной очистке — из всех папок, кроме temp
     * (там лежат загрузки и отправки, которые идут прямо сейчас). Файлы, изменённые за последнюю минуту,
     * не трогаем: их, скорее всего, сейчас пишут. Возвращает, сколько байт удалено.
     */
    private fun sweepFilesDir(categories: Set<CacheCategory>, everything: Boolean): Long {
        val root = telegram.filesDirectory()
        if (!root.isDirectory) return 0L
        val keep = setOf("temp")
        val dirs = if (everything) {
            root.listFiles().orEmpty().filter { it.isDirectory && it.name !in keep }
        } else {
            categories.flatMap { it.folders() }.map { java.io.File(root, it) }.filter { it.isDirectory }
        }
        val freshMs = System.currentTimeMillis() - 60_000L
        var removed = 0L
        fun sweep(f: java.io.File) {
            if (f.isDirectory) {
                f.listFiles().orEmpty().forEach(::sweep)
            } else if (f.lastModified() < freshMs) {
                val len = f.length()
                if (runCatching { f.delete() }.getOrDefault(false)) removed += len
            }
        }
        dirs.forEach { runCatching { sweep(it) } }
        if (everything) {
            // Внешний кэш приложения (миниатюры, временные файлы плееров) тоже можно удалить целиком.
            runCatching { context.externalCacheDir?.listFiles().orEmpty().forEach { it.deleteRecursively() } }
        }
        return removed
    }

    /**
     * Удаляет с устройства сохранённые переписки (через перезапуск TDLib, см. [AccountRepository.clearLocalChats]).
     * Здесь только сбрасываем предупреждение о памяти: после перезапуска место пересчитается.
     */
    fun onLocalChatsCleared() {
        _storageAlert.value = null
        warnShown = false
        capShown = false
    }

    /**
     * Сколько места занимает кэш каждой категории (по статистике TDLib).
     * Считает файлы по всем чатам сразу, поэтому может занять пару секунд.
     */
    suspend fun cacheSizes(): Map<CacheCategory, Long> {
        val stats = storageOpMutex.withLock { client.getStorageStatistics(chatLimit = 0).getOrThrow() }
        val byType = stats.byChat.flatMap { chat -> chat.byFileType.map { it.fileType to it.size } }
        return CacheCategory.sizes(byType)
    }

    /** Запускает загрузку файла; прогресс и путь придут через [fileState]. */
    fun download(fileId: Int, priority: Int = 8) {
        scope.launch {
            val result = client.downloadFile(
                fileId = fileId,
                priority = priority,
                offset = 0L,
                limit = 0L,
                synchronous = false,
            )
            if (result is TdlResult.Success) track(result.result)
        }
    }

    /** Приостанавливает загрузку; скачанная часть сохраняется, [download] продолжит с неё. */
    fun pauseDownload(fileId: Int) {
        scope.launch {
            client.cancelDownloadFile(fileId = fileId, onlyIfPending = false)
        }
    }

    /** Запоминает состояние файла; не затирает уже известный путь устаревшими данными из старого сообщения. */
    private fun track(file: TdFile?) {
        if (file == null) return
        val new = FileState(
            path = if (file.local.isDownloadingCompleted) file.local.path.takeIf { it.isNotEmpty() } else null,
            downloaded = file.local.downloadedSize,
            total = sizeOf(file),
            active = file.local.isDownloadingActive,
            uploaded = file.remote.uploadedSize,
            uploading = file.remote.isUploadingActive,
        )
        fileStates.update { map ->
            val old = map[file.id]
            if (old == new || (new.path == null && old?.path != null)) map else map + (file.id to new)
        }
    }

    private fun sizeOf(file: TdFile): Long = maxOf(file.size, file.expectedSize)

    /**
     * Просит TDLib подгрузить следующую порцию списка чатов (главного или папки [folderId]);
     * результаты придут через updateNewChat / updateChatPosition.
     * Возвращает false, когда все чаты списка загружены (TDLib отвечает ошибкой 404).
     */
    suspend fun loadChats(folderId: Int? = null, limit: Int = 50, archive: Boolean = false): Boolean {
        val list = when {
            archive -> ChatListArchive()
            folderId == null -> ChatListMain()
            else -> ChatListFolder(chatFolderId = folderId)
        }
        val result = client.loadChats(chatList = list, limit = limit)
        if (result is TdlResult.Failure) {
            if (result.code == 404) return false
            throw TelegramException(result.code, result.message)
        }
        return true
    }

    suspend fun getChatTitle(chatId: Long): String =
        chatStates.value[chatId]?.title ?: client.getChat(chatId = chatId).getOrThrow().displayTitle()

    suspend fun getChatInfo(chatId: Long, viaThread: Boolean = false): ChatInfo = runCatching {
        val chat = client.getChat(chatId = chatId).getOrThrow()
        val type = chat.type
        val isChannel = (type as? ChatTypeSupergroup)?.isChannel == true
        val isGroup = type is ChatTypeBasicGroup || (type is ChatTypeSupergroup && !type.isChannel)
        // chat.permissions — это права «по умолчанию» для всех участников, а не ваши собственные.
        // В канале писать могут только создатель и админы с правом публикации, в группе — с учётом
        // вашего статуса (админ, ограничен, вышел, забанен).
        var notMember = false
        var paidStars = 0L
        val canSend = when (type) {
            is ChatTypeSupergroup -> {
                val sg = (client.getSupergroup(supergroupId = type.supergroupId) as? TdlResult.Success)?.result
                val status = sg?.status
                // Админы и создатель пишут бесплатно, остальные платят за каждое сообщение.
                if (status !is ChatMemberStatusCreator && status !is ChatMemberStatusAdministrator) {
                    paidStars = sg?.paidMessageStarCount ?: 0L
                }
                notMember = isNotMember(status)
                canWriteAs(status, type.isChannel, chat.permissions.canSendBasicMessages, viaThread)
            }
            is ChatTypeBasicGroup -> {
                val status = (client.getBasicGroup(basicGroupId = type.basicGroupId) as? TdlResult.Success)?.result?.status
                notMember = isNotMember(status)
                canWriteAs(status, false, chat.permissions.canSendBasicMessages)
            }
            is ChatTypePrivate -> {
                paidStars = (client.getUser(userId = type.userId) as? TdlResult.Success)?.result?.paidMessageStarCount ?: 0L
                chat.permissions.canSendBasicMessages
            }
            else -> chat.permissions.canSendBasicMessages
        }
        val avatar = chat.photo?.small
        avatar?.let { prepareAvatar(it) }
        ChatInfo(
            title = chat.displayTitle(),
            canSendMessages = canSend,
            isChannel = isChannel,
            isGroup = isGroup,
            isSecret = type is ChatTypeSecret,
            avatarFileId = avatar?.id,
            canJoin = notMember && !canSend,
            paidMessageStars = paidStars,
        )
    }.getOrDefault(ChatInfo(title = getChatTitle(chatId)))

    /** Вы не участник: вышли, ещё не вступали или ограничены без членства. Забаненным вступать нельзя. */
    private fun isNotMember(status: ChatMemberStatus?): Boolean = when (status) {
        is ChatMemberStatusLeft -> true
        is ChatMemberStatusRestricted -> !status.isMember
        is ChatMemberStatusCreator -> !status.isMember
        else -> false
    }

    private fun canWriteAs(status: ChatMemberStatus?, isChannel: Boolean, defaultCanSend: Boolean, viaThread: Boolean = false): Boolean = when (status) {
        null -> !isChannel && defaultCanSend
        is ChatMemberStatusCreator -> status.isMember
        is ChatMemberStatusAdministrator -> !isChannel || status.rights.canPostMessages
        is ChatMemberStatusMember -> !isChannel && defaultCanSend
        is ChatMemberStatusRestricted -> status.isMember && !isChannel && status.permissions.canSendBasicMessages
        // В комментариях к посту писать можно и не состоя в группе обсуждения.
        is ChatMemberStatusLeft -> viaThread && defaultCanSend
        is ChatMemberStatusBanned -> false
        else -> false
    }

    // ---------- Поиск ----------

    private suspend fun chatHit(chatId: Long): SearchChatHit? {
        val chat = (client.getChat(chatId = chatId) as? TdlResult.Success)?.result ?: return null
        val avatar = chat.photo?.small
        avatar?.let { prepareAvatar(it) }
        val subtitle = when (val type = chat.type) {
            is ChatTypePrivate -> (client.getUser(userId = type.userId) as? TdlResult.Success)?.result
                ?.usernames?.activeUsernames?.firstOrNull()?.let { "@$it" }.orEmpty()
            is ChatTypeSupergroup -> {
                val group = (client.getSupergroup(supergroupId = type.supergroupId) as? TdlResult.Success)?.result
                group?.usernames?.activeUsernames?.firstOrNull()?.let { "@$it" }
                    ?: if (type.isChannel) tr("Канал") else tr("Группа")
            }
            is ChatTypeBasicGroup -> tr("Группа")
            else -> ""
        }
        return SearchChatHit(chatId = chatId, title = chat.displayTitle(), subtitle = subtitle, avatarFileId = avatar?.id)
    }

    private suspend fun chatHits(ids: List<Long>): List<SearchChatHit> = coroutineScope {
        ids.distinct().map { id -> async { chatHit(id) } }.awaitAll().filterNotNull()
    }

    /** Быстрая часть поиска: уже известные чаты (searchChats) и контакты (searchContacts). */
    suspend fun searchPeopleLocal(query: String): PeopleSearch = coroutineScope {
        val q = query.trim()
        val chatIds = async {
            runCatching { client.searchChats(query = q, typeFilter = null, limit = 20).getOrThrow().chatIds.toList() }
                .getOrDefault(emptyList())
        }
        val contactIds = async {
            runCatching { client.searchContacts(query = q, limit = 20).getOrThrow().userIds.toList() }
                .getOrDefault(emptyList())
        }
        val chats = chatHits(chatIds.await())
        val contacts = chatHits(contactIds.await().mapNotNull { runCatching { openPrivateChat(it) }.getOrNull() })
        PeopleSearch(chats = chats, contacts = contacts, global = emptyList())
    }

    /** Серверная часть поиска: свои чаты через сервер (searchChatsOnServer) и публичные чаты по всему Telegram. */
    suspend fun searchPeopleRemote(query: String): PeopleSearch = coroutineScope {
        val q = query.trim()
        val serverIds = async {
            runCatching { client.searchChatsOnServer(query = q, typeFilter = null, limit = 20).getOrThrow().chatIds.toList() }
                .getOrDefault(emptyList())
        }
        val publicIds = async {
            runCatching { client.searchPublicChats(query = q, typeFilter = null).getOrThrow().chatIds.toList() }
                .getOrDefault(emptyList())
        }
        PeopleSearch(chats = chatHits(serverIds.await()), contacts = emptyList(), global = chatHits(publicIds.await()))
    }

    /** Поиск сообщений по всем чатам; для первой страницы передайте пустой [offset]. */
    suspend fun searchMessages(query: String, offset: String = "", limit: Int = 30): MessageSearchPage {
        val found = client.searchMessages(
            chatList = ChatListMain(),
            query = query.trim(),
            offset = offset,
            limit = limit,
            filter = SearchMessagesFilterEmpty(),
            chatTypeFilter = null,
            minDate = 0,
            maxDate = 0,
        ).getOrThrow()
        val hits = coroutineScope {
            found.messages.orEmpty().filterNotNull().map { message ->
                async {
                    val item = message.toItem()
                    val chat = (client.getChat(chatId = message.chatId) as? TdlResult.Success)?.result
                    val avatar = chat?.photo?.small
                    avatar?.let { prepareAvatar(it) }
                    val author = when {
                        item.isOutgoing -> tr("Вы")
                        message.chatId < 0 && item.senderUserId != null -> sender(item.senderUserId)?.name.orEmpty()
                        else -> ""
                    }
                    SearchMessageHit(
                        chatId = message.chatId,
                        messageId = message.id,
                        chatTitle = chat?.title.orEmpty(),
                        avatarFileId = avatar?.id,
                        author = author,
                        text = item.summary.ifEmpty { tr("Сообщение") },
                        date = message.date,
                    )
                }
            }.awaitAll()
        }
        return MessageSearchPage(hits = hits, nextOffset = found.nextOffset, total = found.totalCount)
    }

    /**
     * Поиск внутри чата (searchChatMessages): id от новых к старым. Для следующей страницы передайте
     * [fromMessageId] из [ChatSearchPage.nextFromMessageId]. TDLib может вернуть пустую порцию,
     * хотя результаты есть, поэтому пустые ответы с продолжением повторяем.
     */
    suspend fun searchInChat(chatId: Long, query: String, fromMessageId: Long = 0L, limit: Int = 50): ChatSearchPage {
        var from = fromMessageId
        var attempts = 0
        while (true) {
            val found = client.searchChatMessages(
                chatId = chatId,
                topicId = null,
                query = query.trim(),
                senderId = null,
                fromMessageId = from,
                offset = 0,
                limit = limit,
                filter = SearchMessagesFilterEmpty(),
            ).getOrThrow()
            val ids = found.messages.orEmpty().filterNotNull().map { it.id }
            attempts++
            if (ids.isNotEmpty() || found.nextFromMessageId == 0L || attempts >= 3) {
                return ChatSearchPage(ids = ids, nextFromMessageId = found.nextFromMessageId, total = found.totalCount)
            }
            from = found.nextFromMessageId
        }
    }

    /** Последние сообщения чата в порядке от старых к новым. */
    suspend fun loadHistory(chatId: Long, limit: Int = 50): List<MessageItem> =
        fetchHistory(chatId, fromMessageId = 0L, limit = limit).sortedBy { it.id }

    /** Сообщения старше [beforeMessageId] в порядке от старых к новым; пустой список — история закончилась. */
    suspend fun loadOlder(chatId: Long, beforeMessageId: Long, limit: Int = 40): List<MessageItem> =
        fetchHistory(chatId, fromMessageId = beforeMessageId, limit = limit)
            .filter { it.id < beforeMessageId }
            .sortedBy { it.id }

    private suspend fun fetchHistory(chatId: Long, fromMessageId: Long, limit: Int): List<MessageItem> {
        // TDLib может сначала вернуть неполный локальный кусок — повторяем, пока не наберётся нужное количество.
        // При offset = 0 сообщение fromMessageId входит в ответ, поэтому дубли отсекаем по id.
        var from = fromMessageId
        val collected = LinkedHashMap<Long, MessageItem>()
        var attempts = 0
        while (collected.size < limit && attempts < 3) {
            val pageLimit = limit - collected.size + (if (from != 0L) 1 else 0)
            val topic = topicOf(chatId)
            val thread = threadOf(chatId)
            val savedTopic = savedTopicOf(chatId)
            val tag = savedTagOf(chatId)
            if (tag.isNotEmpty()) {
                val found = client.searchSavedMessages(
                    savedMessagesTopicId = savedTopic, tag = ReactionTypeEmoji(emoji = tag), query = "",
                    fromMessageId = from, offset = 0, limit = pageLimit,
                ).getOrThrow()
                val msgs = found.messages.orEmpty().filterNotNull()
                val news = msgs.filter { it.id != fromMessageId && !collected.containsKey(it.id) }
                if (news.isEmpty()) break
                news.forEach { collected[it.id] = it.toItem() }
                from = msgs.last().id
                attempts++
                continue
            }
            val page = when {
                thread != 0L -> client.getMessageThreadHistory(chatId = chatId, messageId = thread, fromMessageId = from, offset = 0, limit = pageLimit)
                topic != 0 -> client.getForumTopicHistory(chatId = chatId, forumTopicId = topic, fromMessageId = from, offset = 0, limit = pageLimit)
                savedTopic != 0L -> client.getSavedMessagesTopicHistory(savedMessagesTopicId = savedTopic, fromMessageId = from, offset = 0, limit = pageLimit)
                else -> client.getChatHistory(chatId = chatId, fromMessageId = from, offset = 0, limit = pageLimit, onlyLocal = false)
            }
            val batch = page.getOrThrow().messages.orEmpty().filterNotNull()
            val fresh = batch.filter { it.id != fromMessageId && !collected.containsKey(it.id) }
            if (fresh.isEmpty()) break
            fresh.forEach { collected[it.id] = it.toItem() }
            from = batch.last().id
            attempts++
        }
        archive(collected.values.toList())
        return collected.values.toList()
    }

    fun incomingFor(chatId: Long): Flow<MessageItem> = newMessages.filter {
        val thread = threadOf(chatId)
        it.chatId == chatId && when {
            thread != 0L -> it.threadId == thread || it.reply?.messageId == thread
            savedTagOf(chatId).isNotEmpty() -> false
            savedTopicOf(chatId) != 0L -> it.savedTopicId == savedTopicOf(chatId)
            else -> topicOf(chatId) == 0 || it.topicId == topicOf(chatId)
        }
    }

    // ---- Хэштеги ----

    /** Подсказки хэштегов по началу [prefix] (без «#»); пустой префикс — недавние. Теги возвращаются без «#». */
    suspend fun searchHashtags(prefix: String, limit: Int = 10): List<String> =
        client.searchHashtags(prefix = prefix, limit = limit).getOrThrow().hashtags.orEmpty().filterNotNull()

    /** Убирает хэштег из недавних. */
    suspend fun removeRecentHashtag(hashtag: String) {
        client.removeRecentHashtag(hashtag = hashtag).getOrThrow()
    }

    // ---- Instant View ----

    private val instantViewCache = ConcurrentHashMap<String, InstantViewPage>()

    /** Уже загруженная статья Instant View для [url] (без запроса). */
    fun cachedInstantView(url: String): InstantViewPage? = instantViewCache[url]

    /**
     * Instant View страницы: при [onlyLocal] только из кэша TDLib (быстро, без сети), иначе с загрузкой.
     * Возвращает null, если у страницы нет Instant View.
     */
    suspend fun loadInstantView(url: String, onlyLocal: Boolean): InstantViewPage? {
        instantViewCache[url]?.let { return it }
        val iv = client.getWebPageInstantView(url = url, onlyLocal = onlyLocal).okOrNull() ?: return null
        val page = mapInstantView(url, iv)
        if (page.blocks.isEmpty()) return null
        if (instantViewCache.size > 30) instantViewCache.clear()
        instantViewCache[url] = page
        return page
    }

    // ---- Избранное по темам ----

    private val savedTopicRaw = ConcurrentHashMap<Long, SavedMessagesTopic>()
    private val _savedTopicsVersion = MutableStateFlow(0)

    /** Растёт при каждом обновлении тем «Избранного» от TDLib. */
    val savedTopicsVersion: StateFlow<Int> = _savedTopicsVersion.asStateFlow()

    private val activeSavedTopics = ConcurrentHashMap<Long, Long>()

    /** Тема «Избранного», открытая сейчас в чате [chatId] (0 — все сообщения): из неё грузится история. */
    fun setActiveSavedTopic(chatId: Long, topicId: Long) {
        if (topicId == 0L) activeSavedTopics.remove(chatId) else activeSavedTopics[chatId] = topicId
    }

    private fun savedTopicOf(chatId: Long): Long = activeSavedTopics[chatId] ?: 0L

    private val activeSavedTags = ConcurrentHashMap<Long, String>()

    /** Тег (эмодзи), по которому фильтруется «Избранное» в чате [chatId]; пусто — без фильтра. */
    fun setActiveSavedTag(chatId: Long, emoji: String) {
        if (emoji.isEmpty()) activeSavedTags.remove(chatId) else activeSavedTags[chatId] = emoji
    }

    private fun savedTagOf(chatId: Long): String = activeSavedTags[chatId] ?: ""

    /** Теги «Избранного» (обычные эмодзи-теги; премиум-эмодзи пропускаем). */
    suspend fun savedTags(): List<SavedTagItem> =
        client.getSavedMessagesTags(savedMessagesTopicId = 0L).getOrThrow().tags.orEmpty().filterNotNull()
            .mapNotNull { t ->
                (t.tag as? ReactionTypeEmoji)?.let { SavedTagItem(it.emoji, t.label, t.count) }
            }

    /** Переименовывает тег «Избранного» [emoji]; пустая [label] снимает подпись (в Telegram нужен Premium). */
    suspend fun setSavedTagLabel(emoji: String, label: String) {
        client.setSavedMessagesTagLabel(tag = ReactionTypeEmoji(emoji = emoji), label = label.trim().take(12)).getOrThrow()
    }

    suspend fun setSavedTopicPinned(topicId: Long, pinned: Boolean) {
        client.toggleSavedMessagesTopicIsPinned(savedMessagesTopicId = topicId, isPinned = pinned).getOrThrow()
    }

    /** Чат [chatId] — «Избранное» (личный чат с самим собой, его id равен id пользователя). */
    suspend fun isSavedMessages(chatId: Long): Boolean {
        if (_ownUserId.value == 0L) runCatching { _ownUserId.value = client.getMe().getOrThrow().id }
        return _ownUserId.value != 0L && chatId == _ownUserId.value
    }

    /** Просит TDLib подгрузить темы «Избранного»; сами темы приходят обновлениями, см. [savedTopicsVersion]. */
    suspend fun requestSavedTopics() {
        // Когда темы закончились, TDLib отвечает ошибкой 404 — это нормальный конец цикла.
        repeat(5) {
            if (runCatching { client.loadSavedMessagesTopics(limit = 100).getOrThrow() }.isFailure) return
        }
    }

    suspend fun savedTopics(): List<SavedTopicItem> =
        savedTopicRaw.values.sortedByDescending { it.order }.map { t ->
            val last = t.lastMessage?.toItem()
            val type = t.type
            SavedTopicItem(
                id = t.id,
                kind = when (type) {
                    is SavedMessagesTopicTypeMyNotes -> SavedTopicKind.NOTES
                    is SavedMessagesTopicTypeAuthorHidden -> SavedTopicKind.HIDDEN
                    else -> SavedTopicKind.CHAT
                },
                sourceChatId = (type as? SavedMessagesTopicTypeSavedFromChat)?.chatId ?: 0L,
                title = (type as? SavedMessagesTopicTypeSavedFromChat)
                    ?.let { runCatching { getChatTitle(it.chatId) }.getOrDefault("") }.orEmpty(),
                isPinned = t.isPinned,
                order = t.order,
                lastText = last?.summary.orEmpty(),
                lastDate = last?.date ?: 0,
            )
        }

    // ---- Форумы (группы с темами) ----

    private val forumCache = java.util.concurrent.ConcurrentHashMap<Long, Boolean>()
    private val activeTopics = java.util.concurrent.ConcurrentHashMap<Long, Int>()

    /** Тема, открытая сейчас в чате [chatId] (0 — без темы): в неё идут отправка и загрузка истории. */
    fun setActiveTopic(chatId: Long, topicId: Int) {
        if (topicId == 0) activeTopics.remove(chatId) else activeTopics[chatId] = topicId
    }

    private fun topicOf(chatId: Long): Int = activeTopics[chatId] ?: 0

    private val activeThreads = ConcurrentHashMap<Long, Long>()

    /** Ветка комментариев, открытая сейчас в чате [chatId] (0 — без ветки): в неё идут отправка и загрузка истории. */
    fun setActiveThread(chatId: Long, threadId: Long) {
        if (threadId == 0L) activeThreads.remove(chatId) else activeThreads[chatId] = threadId
    }

    private fun threadOf(chatId: Long): Long = activeThreads[chatId] ?: 0L

    /** Чат обсуждения и id ветки для комментариев к посту; null — комментарии недоступны. */
    suspend fun openCommentThread(channelChatId: Long, postId: Long): Pair<Long, Long>? = runCatching {
        val info = client.getMessageThread(chatId = channelChatId, messageId = postId).getOrThrow()
        info.chatId to info.messageThreadId
    }.getOrNull()

    private fun threadReply(chatId: Long): InputMessageReplyToMessage? =
        threadOf(chatId).takeIf { it != 0L }?.let {
            InputMessageReplyToMessage(messageId = it, quote = null, checklistTaskId = 0, pollOptionId = "")
        }

    private fun topicParam(chatId: Long): MessageTopic? {
        val thread = threadOf(chatId)
        if (thread != 0L) return MessageTopicThread(messageThreadId = thread)
        return topicOf(chatId).takeIf { it != 0 }?.let { MessageTopicForum(forumTopicId = it) }
    }

    suspend fun isForum(chatId: Long): Boolean {
        forumCache[chatId]?.let { return it }
        val forum = runCatching {
            val type = client.getChat(chatId = chatId).getOrThrow().type
            type is ChatTypeSupergroup && client.getSupergroup(supergroupId = type.supergroupId).getOrThrow().isForum
        }.getOrNull() ?: return false
        forumCache[chatId] = forum
        return forum
    }

    suspend fun forumTopicName(chatId: Long, topicId: Int): String =
        runCatching { client.getForumTopic(chatId = chatId, forumTopicId = topicId).getOrThrow().info.name }.getOrDefault("")

    suspend fun loadForumTopics(chatId: Long): List<ForumTopicItem> {
        val result = client.getForumTopics(
            chatId = chatId,
            query = "",
            offsetDate = 0,
            offsetMessageId = 0L,
            offsetForumTopicId = 0,
            limit = 100,
        ).getOrThrow()
        return result.topics.orEmpty().filterNotNull().map { t ->
            val last = t.lastMessage?.toItem()
            ForumTopicItem(
                id = t.info.forumTopicId,
                name = t.info.name,
                color = t.info.icon.color,
                isGeneral = t.info.isGeneral,
                isClosed = t.info.isClosed,
                isPinned = t.isPinned,
                unread = t.unreadCount,
                lastSender = last?.senderKey?.let { runCatching { sender(it)?.name }.getOrNull() }.orEmpty(),
                lastText = last?.summary.orEmpty(),
                lastDate = last?.date ?: 0,
            )
        }
    }

    suspend fun sendText(
        chatId: Long,
        rawText: String,
        replyToId: Long? = null,
        fromPlugin: Boolean = false,
        /** Упоминания людей без username: текст «@Имя» → id пользователя. */
        mentions: Map<String, Long> = emptyMap(),
        /** Отложенная отправка; null — отправить сразу. */
        schedule: SendSchedule? = null,
        /** Готовое форматирование от плагина (API 2.4: parse_mode / entities); только для fromPlugin. */
        formatted: FormattedText? = null,
        /** Премиум-эмодзи, вставленные в текст: смещения считаются в [rawText]. */
        customEmojis: List<CustomEmojiSpan> = emptyList(),
        /** Эффект сообщения (только личные чаты); 0 — без эффекта. */
        effectId: Long = 0L,
    ) {
        // Плагинные отправки идут мимо хука, иначе плагин зациклится на собственных сообщениях.
        val text = if (fromPlugin) rawText else plugins?.beforeSend(chatId, rawText, replyToId) ?: return
        client.sendMessage(
            chatId = chatId,
            topicId = topicParam(chatId),
            replyTo = replyToId?.let { InputMessageReplyToMessage(messageId = it, quote = null, checklistTaskId = 0, pollOptionId = "") }
                ?: threadReply(chatId),
            options = if (schedule != null || effectId != 0L) (schedule?.toSendOptions(effectId) ?: effectOptions(effectId)) else null,
            replyMarkup = null,
            inputMessageContent = InputMessageText(
                text = formatted ?: FormattedText(text = text, entities = if (text == rawText) textEntities(text, mentions, customEmojis) else emptyArray()),
                linkPreviewOptions = null,
                clearDraft = true,
            ),
        ).getOrThrow()
    }

    private fun SendSchedule.toSchedulingState(): MessageSchedulingState = when (this) {
        is SendSchedule.At -> MessageSchedulingStateSendAtDate(sendDate = epochSeconds, repeatPeriod = 0)
        SendSchedule.WhenOnline -> MessageSchedulingStateSendWhenOnline()
    }

    private fun effectOptions(effectId: Long) = MessageSendOptions(
        suggestedPostInfo = null,
        disableNotification = false,
        fromBackground = false,
        protectContent = false,
        allowPaidBroadcast = false,
        paidMessageStarCount = 0L,
        updateOrderOfInstalledStickerSets = false,
        schedulingState = null,
        effectId = effectId,
        sendingId = 0,
        onlyPreview = false,
    )

    private val effectCache = java.util.concurrent.ConcurrentHashMap<Long, EffectItem>()

    /**
     * Эффекты сообщений, доступные для отправки. В новой версии TDLib список приходит обновлением
     * updateAvailableMessageEffects (его хранит TelegramClient.messageEffectIds), а каждый эффект
     * запрашивается через getMessageEffect. Все обращения к DTO — здесь.
     */
    suspend fun messageEffects(): List<EffectItem> =
        telegram.messageEffectIds.value.mapNotNull { id ->
            effectCache[id] ?: runCatching {
                val e = client.getMessageEffect(effectId = id).getOrThrow()
                EffectItem(e.id, e.emoji, e.isPremium)
            }.getOrNull()?.also { effectCache[id] = it }
        }

    private val effectDataCache = java.util.concurrent.ConcurrentHashMap<Long, EffectData>()

    /**
     * Анимация эффекта для проигрывания. Для эффекта-реакции берётся `effectAnimation`, для премиум-стикера —
     * `premiumAnimation` полного типа стикера. Все обращения к DTO — здесь.
     */
    suspend fun effectData(effectId: Long): EffectData? {
        if (effectId == 0L) return null
        effectDataCache[effectId]?.let { return it }
        return runCatching {
            val e = client.getMessageEffect(effectId = effectId).getOrThrow()
            val file = when (val t = e.type) {
                is dev.g000sha256.tdl.dto.MessageEffectTypeEmojiReaction -> t.effectAnimation.sticker
                is dev.g000sha256.tdl.dto.MessageEffectTypePremiumSticker -> (t.sticker.fullType as? dev.g000sha256.tdl.dto.StickerFullTypeRegular)?.premiumAnimation
                else -> null
            }
            file?.let { track(it) }
            EffectData(e.id, e.emoji, file?.id ?: 0)
        }.getOrNull()?.also { effectDataCache[effectId] = it }
    }

    /** Платная реакция ⭐: накапливаем и сразу отправляем. */
    suspend fun sendPaidReaction(chatId: Long, messageId: Long, stars: Long) {
        client.addPendingPaidMessageReaction(
            chatId = chatId, messageId = messageId, starCount = stars, type = PaidReactionTypeRegular(),
        ).getOrThrow()
        client.commitPendingPaidMessageReactions(chatId = chatId, messageId = messageId).getOrThrow()
    }

    private fun SendSchedule.toSendOptions(effectId: Long = 0L) = MessageSendOptions(
        suggestedPostInfo = null,
        disableNotification = false,
        fromBackground = false,
        protectContent = false,
        allowPaidBroadcast = false,
        paidMessageStarCount = 0L,
        updateOrderOfInstalledStickerSets = false,
        schedulingState = toSchedulingState(),
        effectId = effectId,
        sendingId = 0,
        onlyPreview = false,
    )

    /** Запланированные сообщения чата, ближайшие — первыми. */
    suspend fun scheduledMessages(chatId: Long): List<ScheduledItem> =
        client.getChatScheduledMessages(chatId = chatId).getOrThrow().messages.orEmpty().filterNotNull().map { m ->
            val state = m.schedulingState
            ScheduledItem(
                id = m.id,
                chatId = m.chatId,
                text = m.toItem().summary,
                sendDate = (state as? MessageSchedulingStateSendAtDate)?.sendDate ?: 0,
                whenOnline = state is MessageSchedulingStateSendWhenOnline,
            )
        }.sortedWith(compareBy({ it.whenOnline }, { it.sendDate }))

    suspend fun deleteScheduled(chatId: Long, messageId: Long) {
        client.deleteMessages(chatId = chatId, messageIds = longArrayOf(messageId), revoke = true).getOrThrow()
    }

    /** Отправить запланированное сообщение прямо сейчас. */
    suspend fun sendScheduledNow(chatId: Long, messageId: Long) {
        client.editMessageSchedulingState(chatId = chatId, messageId = messageId, schedulingState = null).getOrThrow()
    }

    suspend fun rescheduleMessage(chatId: Long, messageId: Long, schedule: SendSchedule) {
        client.editMessageSchedulingState(
            chatId = chatId,
            messageId = messageId,
            schedulingState = schedule.toSchedulingState(),
        ).getOrThrow()
    }

    /** Сущности «упоминание по id» для каждого вхождения «@Имя» из [mentions] (смещения — в UTF-16, как в TDLib). */
    /** Упоминания и премиум-эмодзи одним списком сущностей, по возрастанию смещения. */
    private fun textEntities(text: String, mentions: Map<String, Long>, emojis: List<CustomEmojiSpan>): Array<TextEntity> {
        val base = mentionEntities(text, mentions)
        if (emojis.isEmpty()) return base
        val custom = emojis
            .filter { it.length > 0 && it.offset >= 0 && it.offset + it.length <= text.length }
            .map { TextEntity(offset = it.offset, length = it.length, type = TextEntityTypeCustomEmoji(customEmojiId = it.id)) }
        return (base.toList() + custom).sortedBy { it.offset }.toTypedArray()
    }

    private fun mentionEntities(text: String, mentions: Map<String, Long>): Array<TextEntity> {
        if (mentions.isEmpty()) return emptyArray()
        val out = mutableListOf<TextEntity>()
        for ((label, userId) in mentions) {
            var from = 0
            while (true) {
                val at = text.indexOf(label, from)
                if (at < 0) break
                val end = at + label.length
                val boundary = end >= text.length || !text[end].isLetterOrDigit()
                if (boundary) out += TextEntity(offset = at, length = label.length, type = TextEntityTypeMentionName(userId = userId))
                from = end
            }
        }
        return out.sortedBy { it.offset }.toTypedArray()
    }

    /**
     * Отметить сообщения прочитанными, когда пользователь открыл чат.
     * В режиме призрака ничего не отправляем, если только [force] (чтение при действии) не задан.
     */
    suspend fun markRead(chatId: Long, messageIds: List<Long>, force: Boolean = false) {
        if (messageIds.isEmpty()) return
        if (settings.ghost.value.enabled && !force) return
        client.viewMessages(
            chatId = chatId,
            messageIds = messageIds.toLongArray(),
            source = null,
            forceRead = true,
        )
    }

    /**
     * Отметить чаты прочитанными целиком (по последнему сообщению каждого чата).
     * Вызывается явным действием пользователя, поэтому режим призрака не мешает.
     */
    suspend fun markChatsRead(chatIds: List<Long>) {
        chatIds.forEach { id ->
            runCatching {
                val chat = client.getChat(chatId = id).getOrThrow()
                val last = chat.lastMessage?.id ?: 0L
                if (chat.unreadCount > 0 && last != 0L) {
                    client.viewMessages(
                        chatId = id,
                        messageIds = longArrayOf(last),
                        source = null,
                        forceRead = true,
                    )
                }
            }
        }
    }

    private fun prepareAvatar(file: TdFile) {
        track(file)
        if (!file.local.isDownloadingCompleted) download(file.id, priority = 1)
    }

    /** Автор сообщения по ключу: id пользователя (>0) или чата (<0). Результат кэшируется. */
    suspend fun sender(key: Long): SenderInfo? {
        senderCache[key]?.let { return it }
        val info = runCatching {
            if (key > 0) {
                val user = client.getUser(userId = key).getOrThrow()
                val avatar = user.profilePhoto?.small
                avatar?.let { prepareAvatar(it) }
                SenderInfo(
                    key = key,
                    name = "${user.firstName} ${user.lastName}".trim().ifEmpty { tr("Без имени") },
                    username = user.usernames?.activeUsernames?.firstOrNull(),
                    avatarFileId = avatar?.id,
                )
            } else {
                val chat = client.getChat(chatId = key).getOrThrow()
                val avatar = chat.photo?.small
                avatar?.let { prepareAvatar(it) }
                SenderInfo(key = key, name = chat.title, username = null, avatarFileId = avatar?.id)
            }
        }.getOrNull() ?: return null
        senderCache[key] = info
        return info
    }

    /** Досье для личного чата [chatId]; данные берутся из TDLib и локального архива, внешних запросов нет. */
    suspend fun loadDossier(chatId: Long): UserDossier {
        val chat = client.getChat(chatId = chatId).getOrThrow()
        val type = chat.type as? ChatTypePrivate ?: error(tr("Досье доступно только для личных чатов"))
        val user = client.getUser(userId = type.userId).getOrThrow()
        val full = (client.getUserFullInfo(userId = type.userId) as? TdlResult.Success)?.result
        val bio = full?.bio?.text.orEmpty()
        val groupIds = runCatching {
            client.getGroupsInCommon(userId = user.id, offsetChatId = 0L, limit = 30).getOrThrow().chatIds.toList()
        }.getOrDefault(emptyList())
        val groups = groupIds.mapNotNull { id ->
            (client.getChat(chatId = id) as? TdlResult.Success)?.result?.title
        }
        return UserDossier(
            id = user.id,
            name = "${user.firstName} ${user.lastName}".trim(),
            usernames = user.usernames?.activeUsernames?.toList().orEmpty(),
            phone = user.phoneNumber.takeIf { it.isNotEmpty() }?.let { "+$it" },
            bio = YougramBadge.strip(bio),
            isContact = user.isContact,
            isMutualContact = user.isMutualContact,
            isPremium = user.isPremium,
            isBot = user.type is UserTypeBot,
            isYougram = YougramBadge.hasMarker(bio),
            clientVersion = YougramBadge.versionOf(bio),
            commonGroupsCount = maxOf(full?.groupInCommonCount ?: 0, groups.size),
            commonGroups = groups,
            deletedMessages = runCatching { deletedMessages(chatId).size }.getOrDefault(0),
            hasEmojiStatus = user.emojiStatus != null,
        )
    }

    /** Данные для экрана профиля чата [chatId] (пользователь, группа или канал). */
    suspend fun loadProfileDetails(chatId: Long): ProfileDetails {
        val chat = client.getChat(chatId = chatId).getOrThrow()
        val big = chat.photo?.big
        big?.let { prepareAvatar(it) }
        val base = when (val type = chat.type) {
            is ChatTypePrivate -> {
                val user = client.getUser(userId = type.userId).getOrThrow()
                val full = (client.getUserFullInfo(userId = type.userId) as? TdlResult.Success)?.result
                val names = user.usernames?.activeUsernames?.toList().orEmpty()
                val bot = user.type is UserTypeBot
                if (!bot && full != null) noteBio(user.id, full.bio?.text.orEmpty())
                val meId = runCatching { client.getMe().getOrThrow().id }.getOrDefault(0L)
                val self = meId != 0L && user.id == meId
                val personalId = if (bot) 0L else full?.personalChatId ?: 0L
                val personalTitle = if (personalId != 0L) {
                    runCatching { client.getChat(chatId = personalId).getOrThrow().title }.getOrNull()
                } else null
                ProfileDetails(
                    kind = if (bot) ProfileKind.BOT else ProfileKind.USER,
                    chatId = chatId,
                    title = if (self) "${user.firstName} ${user.lastName}".trim() else chat.displayTitle(),
                    subtitle = if (bot) tr("бот") else statusText(user),
                    description = YougramBadge.strip(full?.bio?.text.orEmpty()),
                    phone = user.phoneNumber.takeIf { it.isNotEmpty() }?.let { "+$it" },
                    username = names.firstOrNull(),
                    otherUsernames = names.drop(1),
                    link = null,
                    id = user.id,
                    avatarFileId = big?.id,
                    canEdit = self,
                    isSelf = self,
                    personalChatId = if (personalTitle != null) personalId else 0L,
                    personalChatTitle = personalTitle,
                    blocked = full?.blockList != null,
                )
            }
            is ChatTypeSupergroup -> {
                val group = client.getSupergroup(supergroupId = type.supergroupId).getOrThrow()
                val full = (client.getSupergroupFullInfo(supergroupId = type.supergroupId) as? TdlResult.Success)?.result
                val names = group.usernames?.activeUsernames?.toList().orEmpty()
                val count = maxOf(full?.memberCount ?: 0, group.memberCount)
                ProfileDetails(
                    kind = if (type.isChannel) ProfileKind.CHANNEL else ProfileKind.GROUP,
                    chatId = chatId,
                    title = chat.title,
                    subtitle = membersText(count, type.isChannel),
                    description = full?.description.orEmpty(),
                    phone = null,
                    username = names.firstOrNull(),
                    otherUsernames = names.drop(1),
                    link = names.firstOrNull()?.let { "t.me/$it" }
                        ?: full?.inviteLink?.inviteLink?.removePrefix("https://"),
                    id = chatId,
                    avatarFileId = big?.id,
                    canEdit = canEditInfo(group.status),
                    canSetUsername = group.status is ChatMemberStatusCreator,
                    isCreator = group.status is ChatMemberStatusCreator,
                )
            }
            is ChatTypeBasicGroup -> {
                val group = client.getBasicGroup(basicGroupId = type.basicGroupId).getOrThrow()
                val full = (client.getBasicGroupFullInfo(basicGroupId = type.basicGroupId) as? TdlResult.Success)?.result
                ProfileDetails(
                    kind = ProfileKind.GROUP,
                    chatId = chatId,
                    title = chat.title,
                    subtitle = membersText(group.memberCount, false),
                    description = full?.description.orEmpty(),
                    phone = null,
                    username = null,
                    otherUsernames = emptyList(),
                    link = full?.inviteLink?.inviteLink?.removePrefix("https://"),
                    id = chatId,
                    avatarFileId = big?.id,
                    canEdit = canEditInfo(group.status),
                    isCreator = group.status is ChatMemberStatusCreator,
                )
            }
            else -> ProfileDetails(
                kind = ProfileKind.OTHER,
                chatId = chatId,
                title = chat.title,
                subtitle = "",
                description = "",
                phone = null,
                username = null,
                otherUsernames = emptyList(),
                link = null,
                id = chatId,
                avatarFileId = big?.id,
            )
        }
        return base.copy(muted = chat.notificationSettings.muteFor > 0)
    }

    /** Подарки, выставленные в профиле пользователя или канала [chatId]; пусто, если их нет или чат другого типа. */
    suspend fun profileGifts(chatId: Long, limit: Int = 100): ProfileGifts {
        val chat = client.getChat(chatId = chatId).getOrThrow()
        val owner = when (val type = chat.type) {
            is ChatTypePrivate -> MessageSenderUser(userId = type.userId)
            is ChatTypeSupergroup -> if (type.isChannel) MessageSenderChat(chatId = chatId) else return ProfileGifts(0, emptyList())
            else -> return ProfileGifts(0, emptyList())
        }
        val result = (client.getReceivedGifts(
            businessConnectionId = "",
            ownerId = owner,
            collectionId = 0,
            excludeUnsaved = true,
            excludeSaved = false,
            excludeUnlimited = false,
            excludeUpgradable = false,
            excludeNonUpgradable = false,
            excludeUpgraded = false,
            excludeWithoutColors = false,
            excludeHosted = false,
            sortByPrice = false,
            offset = "",
            limit = limit.coerceIn(1, 100),
        ) as? TdlResult.Success)?.result ?: return ProfileGifts(0, emptyList())
        val items = result.gifts.toList().mapNotNull { received ->
            when (val sent = received.gift) {
                is SentGiftUpgraded -> {
                    val g = sent.gift
                    ProfileGift(
                        id = received.receivedGiftId,
                        title = g.title,
                        number = g.number,
                        totalCount = g.maxUpgradedCount,
                        sticker = mapSticker(g.model.sticker),
                        backdropCenter = g.backdrop.colors.centerColor,
                        backdropEdge = g.backdrop.colors.edgeColor,
                        starCount = 0L,
                        pinned = received.isPinned,
                        date = received.date,
                        text = received.text.text,
                        isUpgraded = true,
                    )
                }
                is SentGiftRegular -> {
                    val g = sent.gift
                    ProfileGift(
                        id = received.receivedGiftId,
                        title = "",
                        number = 0,
                        totalCount = 0,
                        sticker = mapSticker(g.sticker),
                        backdropCenter = g.background?.centerColor ?: 0,
                        backdropEdge = g.background?.edgeColor ?: 0,
                        starCount = g.starCount,
                        pinned = received.isPinned,
                        date = received.date,
                        text = received.text.text,
                        isUpgraded = false,
                    )
                }
                else -> null
            }
        }.sortedByDescending { it.pinned }
        return ProfileGifts(total = maxOf(result.totalCount, items.size), items = items)
    }

    private fun canEditInfo(status: ChatMemberStatus?): Boolean = when (status) {
        is ChatMemberStatusCreator -> true
        is ChatMemberStatusAdministrator -> status.rights.canChangeInfo
        else -> false
    }

    /** Загрузка участников группы или канала для просмотра в профиле. */
    suspend fun loadGroupMembers(chatId: Long, query: String = ""): List<GroupMemberItem> {
        val chat = client.getChat(chatId = chatId).getOrThrow()
        val rawMembers = runCatching {
            client.searchChatMembers(chatId = chatId, query = query, limit = 200, filter = null).getOrThrow().members.toList()
        }.getOrNull().orEmpty()

        val fallbackMembers = if (rawMembers.isEmpty() && chat.type is ChatTypeBasicGroup) {
            val basicGroup = chat.type as ChatTypeBasicGroup
            runCatching {
                (client.getBasicGroupFullInfo(basicGroupId = basicGroup.basicGroupId) as? TdlResult.Success)?.result?.members?.toList()
            }.getOrNull().orEmpty()
        } else emptyList()

        val membersList = rawMembers.ifEmpty { fallbackMembers }
        val result = mutableListOf<GroupMemberItem>()

        for (m in membersList) {
            val userId = (m.memberId as? MessageSenderUser)?.userId ?: continue
            val user = (client.getUser(userId = userId) as? TdlResult.Success)?.result ?: continue
            if (user.type is dev.g000sha256.tdl.dto.UserTypeDeleted) continue

            val avatar = user.profilePhoto?.small
            if (avatar != null) {
                track(avatar)
                if (!avatar.local.isDownloadingCompleted) download(avatar.id, priority = 1)
            }

            val isCreator = m.status is ChatMemberStatusCreator
            val isAdmin = m.status is ChatMemberStatusAdministrator || isCreator
            val role = when {
                isCreator -> m.tag.ifEmpty { tr("Владелец") }
                isAdmin -> m.tag.ifEmpty { tr("Администратор") }
                else -> m.tag
            }

            val names = user.usernames?.activeUsernames?.toList().orEmpty()
            val name = "${user.firstName} ${user.lastName}".trim().ifEmpty { names.firstOrNull() ?: tr("Без имени") }
            val isOnline = user.status is UserStatusOnline

            result.add(
                GroupMemberItem(
                    userId = user.id,
                    name = name,
                    username = names.firstOrNull(),
                    avatarFileId = avatar?.id,
                    role = role,
                    statusText = statusText(user),
                    isOnline = isOnline,
                    isCreator = isCreator,
                    isAdmin = isAdmin,
                )
            )
        }

        return result.sortedWith(
            compareByDescending<GroupMemberItem> { it.isCreator }
                .thenByDescending { it.isAdmin }
                .thenByDescending { it.isOnline }
                .thenBy { it.name.lowercase() }
        )
    }

    suspend fun loadGroupPerms(chatId: Long): GroupPerms {
        val p = client.getChat(chatId = chatId).getOrThrow().permissions
        return GroupPerms(
            sendMessages = p.canSendBasicMessages,
            sendPolls = p.canSendPolls,
            sendOther = p.canSendOtherMessages,
            linkPreviews = p.canAddLinkPreviews,
            inviteUsers = p.canInviteUsers,
            pinMessages = p.canPinMessages,
            changeInfo = p.canChangeInfo,
        )
    }

    suspend fun saveGroupPerms(chatId: Long, perms: GroupPerms) {
        val old = client.getChat(chatId = chatId).getOrThrow().permissions
        client.setChatPermissions(
            chatId = chatId,
            // У DTO TDLib нет copy(): собираем заново, остальные права берём из текущих.
            permissions = ChatPermissions(
                canSendBasicMessages = perms.sendMessages,
                canSendAudios = old.canSendAudios,
                canSendDocuments = old.canSendDocuments,
                canSendPhotos = old.canSendPhotos,
                canSendVideos = old.canSendVideos,
                canSendVideoNotes = old.canSendVideoNotes,
                canSendVoiceNotes = old.canSendVoiceNotes,
                canSendPolls = perms.sendPolls,
                canSendOtherMessages = perms.sendOther,
                canAddLinkPreviews = perms.linkPreviews,
                canChangeInfo = perms.changeInfo,
                canInviteUsers = perms.inviteUsers,
                canPinMessages = perms.pinMessages,
                canCreateTopics = old.canCreateTopics,
                canReactToMessages = old.canReactToMessages,
                canEditTag = old.canEditTag,
            ),
        ).getOrThrow()
    }

    /** Сбрасывает основную пригласительную ссылку и возвращает новую (без https://). */
    suspend fun revokeInviteLink(chatId: Long): String =
        client.replacePrimaryChatInviteLink(chatId = chatId).getOrThrow().inviteLink.removePrefix("https://")

    /** Удаляет группу или канал для всех (только создатель). */
    suspend fun deleteChatForAll(chatId: Long) {
        client.deleteChat(chatId = chatId).getOrThrow()
    }

    /** Проверяет адрес для уже существующего чата [chatId]. */
    suspend fun checkChatUsernameFor(chatId: Long, username: String): UsernameCheck =
        when (client.checkChatUsername(chatId = chatId, username = username).getOrThrow()) {
            is dev.g000sha256.tdl.dto.CheckChatUsernameResultOk -> UsernameCheck.Ok
            is dev.g000sha256.tdl.dto.CheckChatUsernameResultUsernameInvalid -> UsernameCheck.Invalid
            is dev.g000sha256.tdl.dto.CheckChatUsernameResultUsernameOccupied -> UsernameCheck.Occupied
            is dev.g000sha256.tdl.dto.CheckChatUsernameResultPublicChatsTooMany -> UsernameCheck.TooMany
            else -> UsernameCheck.Unavailable
        }

    /**
     * Сохраняет изменения группы или канала. Поля, равные null, не трогаются.
     * [username] = "" делает чат приватным. Возвращает список того, что не удалось сохранить.
     */
    suspend fun editChat(
        chatId: Long,
        title: String?,
        description: String?,
        username: String?,
        photoPath: String?,
        removePhoto: Boolean,
    ): List<String> {
        val warnings = ArrayList<String>()
        val selfId = (client.getChat(chatId = chatId).getOrThrow().type as? ChatTypePrivate)?.userId
            ?.takeIf { it == runCatching { client.getMe().getOrThrow().id }.getOrDefault(0L) }
        if (selfId != null) return editSelf(selfId, title, description, photoPath)
        if (title != null) {
            runCatching { client.setChatTitle(chatId = chatId, title = title.trim()).getOrThrow() }
                .onFailure { warnings += tr("Не удалось сохранить название") }
        }
        if (description != null) {
            runCatching { client.setChatDescription(chatId = chatId, description = description.trim()).getOrThrow() }
                .onFailure { warnings += tr("Не удалось сохранить описание") }
        }
        if (username != null) {
            runCatching {
                val chat = client.getChat(chatId = chatId).getOrThrow()
                val supergroupId = (chat.type as ChatTypeSupergroup).supergroupId
                client.setSupergroupUsername(supergroupId = supergroupId, username = username).getOrThrow()
            }.onFailure { warnings += tr("Не удалось сохранить адрес") }
        }
        if (photoPath != null) {
            runCatching { setNewChatPhoto(chatId, photoPath) }.onFailure { warnings += tr("Не удалось поставить фото") }
        } else if (removePhoto) {
            runCatching { client.setChatPhoto(chatId = chatId, photo = null).getOrThrow() }
                .onFailure { warnings += tr("Не удалось убрать фото") }
        }
        return warnings
    }

    /** Правки собственного профиля: имя (первое слово — имя, остальное — фамилия), «О себе» (хвост Yougram сохраняется) и фото. */
    private suspend fun editSelf(userId: Long, title: String?, description: String?, photoPath: String?): List<String> {
        val warnings = ArrayList<String>()
        if (title != null) {
            val t = title.trim()
            runCatching {
                client.setName(firstName = t.substringBefore(' ').trim(), lastName = t.substringAfter(' ', "").trim()).getOrThrow()
            }.onFailure { warnings += tr("Не удалось сохранить имя") }
        }
        if (description != null) {
            runCatching {
                val bio = client.getUserFullInfo(userId = userId).getOrThrow().bio?.text.orEmpty()
                val newBio = description.trim() + YougramBadge.tail(bio)
                client.setBio(bio = newBio).getOrThrow()
                noteBio(userId, newBio)
            }.onFailure { warnings += tr("Не удалось сохранить «О себе»") }
        }
        if (photoPath != null) {
            runCatching { setProfilePhoto(photoPath) }.onFailure { warnings += tr("Не удалось поставить фото") }
        }
        return warnings
    }

    /** Последние сообщения чата для вкладок профиля (медиа, файлы, ссылки); фильтрация — на стороне UI. */
    suspend fun sharedMessages(chatId: Long, limit: Int = 200): List<MessageItem> =
        fetchHistory(chatId, fromMessageId = 0L, limit = limit).sortedByDescending { it.id }

    /** Ставит реакцию или, если [remove], снимает свою. */
    suspend fun react(chatId: Long, messageId: Long, emoji: String, remove: Boolean = false) {
        val customId = if (emoji.startsWith("ce:")) emoji.removePrefix("ce:").toLongOrNull() else null
        val type: dev.g000sha256.tdl.dto.ReactionType =
            if (customId != null) ReactionTypeCustomEmoji(customEmojiId = customId) else ReactionTypeEmoji(emoji = emoji)
        if (remove) {
            client.removeMessageReaction(chatId = chatId, messageId = messageId, reactionType = type).getOrThrow()
        } else {
            client.addMessageReaction(
                chatId = chatId,
                messageId = messageId,
                reactionType = type,
                isBig = false,
                updateRecentReactions = true,
            ).getOrThrow()
        }
    }

    /** Эмодзи-реакции, разрешённые для этого сообщения; пустой список — в чате реакции выключены, null — не удалось получить. */
    suspend fun availableReactions(chatId: Long, messageId: Long): List<String>? = runCatching {
        val r = client.getMessageAvailableReactions(chatId = chatId, messageId = messageId, rowSize = 8).getOrThrow()
        (r.topReactions.orEmpty().filterNotNull() +
                r.recentReactions.orEmpty().filterNotNull() +
                r.popularReactions.orEmpty().filterNotNull())
            .filter { !it.needsPremium }
            .mapNotNull { (it.type as? ReactionTypeEmoji)?.emoji ?: if (it.type is ReactionTypePaid) PAID_REACTION else null }
            .distinct()
    }.getOrNull()

    /** Вид чата (личный, группа, канал); при ошибке считается личным. */
    suspend fun chatKind(chatId: Long): ChatKind {
        kindCache[chatId]?.let { return it }
        val kind = runCatching {
            when (val type = client.getChat(chatId = chatId).getOrThrow().type) {
                is ChatTypeBasicGroup -> ChatKind.GROUP
                is ChatTypeSupergroup -> if (type.isChannel) ChatKind.CHANNEL else ChatKind.GROUP
                else -> ChatKind.PRIVATE
            }
        }.getOrNull() ?: return ChatKind.PRIVATE
        kindCache[chatId] = kind
        return kind
    }

    /** Для уведомлений: имя автора и краткий текст сообщения. */
    suspend fun describeForNotification(message: Message): Pair<String, String> {
        val item = message.toItem()
        val name = item.senderKey?.let { sender(it)?.name }.orEmpty()
        return name to item.summary.ifEmpty { tr("Сообщение") }
    }

    /** Автор и текст оригинала для цитаты в пузыре. */
    suspend fun replyPreview(ref: ReplyRef): ReplyPreview = runCatching {
        val item = client.getMessage(chatId = ref.chatId, messageId = ref.messageId).getOrThrow().toItem()
        val author = if (item.isOutgoing) tr("Вы") else item.senderKey?.let { sender(it)?.name }.orEmpty()
        ReplyPreview(author, item.summary.ifEmpty { tr("Сообщение") })
    }.getOrDefault(ReplyPreview("", "Сообщение недоступно"))

    suspend fun editText(chatId: Long, messageId: Long, text: String, fromPlugin: Boolean = false, formatted: FormattedText? = null) {
        // Правки плагина идут мимо хука before_edit, иначе плагин зациклится на собственных правках.
        val finalText = if (fromPlugin) text else plugins?.beforeEdit(chatId, messageId, text) ?: return
        var messageId = messageId
        // Сразу после отправки TDLib иногда ещё не успевает синхронизировать сообщение
        // с серверной историей. В этот короткий момент editMessageText может вернуть
        // message_not_found. Повторяем только эту временную ошибку.
        var last: Throwable? = null
        repeat(4) { attempt ->
            try {
                messageId = realId(messageId)
                client.editMessageText(
                    chatId = chatId,
                    messageId = messageId,
                    replyMarkup = null,
                    inputMessageContent = InputMessageText(
                        text = formatted ?: FormattedText(text = finalText, entities = emptyArray()),
                        linkPreviewOptions = null,
                        clearDraft = false,
                    ),
                ).getOrThrow()
                return
            } catch (e: Throwable) {
                last = e
                android.util.Log.w("YougramEdit", "editText failed chat=$chatId id=$messageId mapped=${sentIdMap.containsKey(messageId)} attempt=$attempt: ${e.message}")
                val message = e.message.orEmpty().lowercase()
                val temporaryNotFound = message.contains("message_not_found") ||
                        message.contains("message not found") ||
                        message.contains("message-not-found")
                if (!temporaryNotFound || attempt == 3) throw e
                delay(250L * (attempt + 1))
            }
        }
        throw last ?: IllegalStateException(tr("Не удалось изменить сообщение"))
    }

    /** Удаляет сообщение у всех (в личных чатах и там, где позволяют права). */
    suspend fun deleteMessage(chatId: Long, messageId: Long) {
        val messageId = realId(messageId)
        selfDeleting.add(messageId)
        val result = client.deleteMessages(chatId = chatId, messageIds = longArrayOf(messageId), revoke = true)
        if (result is dev.g000sha256.tdl.TdlResult.Failure) selfDeleting.remove(messageId)
        result.getOrThrow()
    }

    suspend fun pinMessage(chatId: Long, messageId: Long) {
        client.pinChatMessage(
            chatId = chatId,
            messageId = realId(messageId),
            disableNotification = false,
            onlyForSelf = false,
        ).getOrThrow()
    }

    suspend fun unpinMessage(chatId: Long, messageId: Long) {
        client.unpinChatMessage(chatId = chatId, messageId = realId(messageId)).getOrThrow()
    }

    /** Одно сообщение как элемент панели закрепа (для точечного добавления по событию закрепления). */
    suspend fun pinnedItem(chatId: Long, messageId: Long): PinnedItem? = runCatching {
        val it = client.getMessage(chatId = chatId, messageId = messageId).getOrThrow().toItem()
        PinnedItem(it.id, it.summary.ifEmpty { tr("Сообщение") })
    }.getOrNull()

    /** Все закреплённые сообщения чата, от новых к старым. */
    suspend fun loadPinned(chatId: Long): List<PinnedItem> {
        val found = client.searchChatMessages(
            chatId = chatId,
            topicId = null,
            query = "",
            senderId = null,
            fromMessageId = 0L,
            offset = 0,
            limit = 100,
            filter = SearchMessagesFilterPinned(),
        ).getOrThrow()
        return found.messages.orEmpty().filterNotNull()
            .map { it.toItem() }
            .map { PinnedItem(it.id, it.summary.ifEmpty { tr("Сообщение") }) }
            .sortedByDescending { it.id }
    }

    suspend fun messageLink(chatId: Long, messageId: Long): String? = runCatching {
        client.getMessageLink(
            chatId = chatId,
            messageId = messageId,
            mediaTimestamp = 0,
            forAlbum = false,
            inMessageThread = false,
            checklistTaskId = 0,
            pollOptionId = "",
        ).getOrThrow().link
    }.getOrNull()

    suspend fun forwardMessage(toChatId: Long, fromChatId: Long, messageId: Long) {
        client.forwardMessages(
            chatId = toChatId,
            topicId = null,
            fromChatId = fromChatId,
            messageIds = longArrayOf(messageId),
            options = null,
            sendCopy = false,
            removeCaption = false,
        ).getOrThrow()
    }

    /** Подпись к медиа: пустая — без подписи. */
    private fun captionOf(text: String): FormattedText? =
        text.trim().takeIf { it.isNotEmpty() }?.let { FormattedText(text = it, entities = emptyArray()) }

    private suspend fun sendContent(chatId: Long, content: InputMessageContent, effectId: Long = 0L) {
        client.sendMessage(
            chatId = chatId,
            topicId = topicParam(chatId),
            replyTo = threadReply(chatId),
            options = if (effectId != 0L) effectOptions(effectId) else null,
            replyMarkup = null,
            inputMessageContent = content,
        ).getOrThrow()
    }

    /** Отправляет GIF/MP4-анимацию как нативное animation-сообщение Telegram. */
    suspend fun sendAnimation(
        chatId: Long, path: String, width: Int = 0, height: Int = 0, duration: Int = 0, caption: String = "",
        effectId: Long = 0L,
    ) = sendContent(
        chatId,
        InputMessageAnimation(
            animation = InputAnimation(
                animation = InputFileLocal(path = path),
                thumbnail = null,
                addedStickerFileIds = IntArray(0),
                duration = duration.coerceAtLeast(0),
                width = width.coerceAtLeast(0),
                height = height.coerceAtLeast(0),
            ),
            caption = captionOf(caption),
            showCaptionAboveMedia = false,
            hasSpoiler = false,
        ),
        effectId,
    )

    /** Отправляет уже известный TDLib-стикер по его file id. */
    suspend fun sendSticker(chatId: Long, fileId: Int, width: Int, height: Int, emoji: String, effectId: Long = 0L) = sendContent(
        chatId,
        InputMessageSticker(
            sticker = InputFileId(id = fileId),
            thumbnail = null,
            width = width.coerceAtLeast(1),
            height = height.coerceAtLeast(1),
            emoji = emoji,
        ),
        effectId,
    )

    /** Отправляет локальный WEBP/PNG как нативный Telegram-стикер. */
    suspend fun sendStickerFile(chatId: Long, path: String, width: Int = 512, height: Int = 512, emoji: String = "🙂", effectId: Long = 0L) = sendContent(
        chatId,
        InputMessageSticker(
            sticker = InputFileLocal(path = path),
            thumbnail = null,
            width = width.coerceIn(1, 512),
            height = height.coerceIn(1, 512),
            emoji = emoji,
        ),
        effectId,
    )

    private fun mapSticker(s: TdSticker): StickerItem {
        track(s.sticker)
        track(s.thumbnail?.file)
        return StickerItem(
            fileId = s.sticker.id,
            width = s.width,
            height = s.height,
            emoji = s.emoji,
            thumbFileId = s.thumbnail?.file?.id,
            format = when (s.format::class.simpleName) {
                "StickerFormatTgs" -> StickerFmt.TGS
                "StickerFormatWebm" -> StickerFmt.WEBM
                else -> StickerFmt.STATIC
            },
        )
    }

    /** Поиск стикеров по эмодзи/запросу. */
    suspend fun loadStickers(query: String = "", limit: Int = 100, chatId: Long = 0L): List<StickerItem> = withContext(Dispatchers.IO) {
        client.getStickers(
            stickerType = StickerTypeRegular(),
            query = query,
            limit = limit.coerceIn(1, 100),
            chatId = chatId,
        ).getOrThrow().stickers.orEmpty().filterNotNull().map(::mapSticker)
    }

    /** Установленные наборы стикеров пользователя. */
    suspend fun loadStickerSets(): List<StickerSetItem> = withContext(Dispatchers.IO) {
        client.getInstalledStickerSets(stickerType = StickerTypeRegular()).getOrThrow()
            .sets.orEmpty().filterNotNull().map { info ->
                StickerSetItem(
                    id = info.id,
                    title = info.title,
                    cover = info.covers.orEmpty().filterNotNull().firstOrNull()?.let(::mapSticker),
                )
            }
    }

    private fun customEmojiIdOf(s: TdSticker): Long? = (s.fullType as? StickerFullTypeCustomEmoji)?.customEmojiId

    /** Установленные наборы премиум-эмодзи пользователя. */
    suspend fun loadCustomEmojiSets(): List<CustomEmojiSetItem> = withContext(Dispatchers.IO) {
        client.getInstalledStickerSets(stickerType = StickerTypeCustomEmoji()).getOrThrow()
            .sets.orEmpty().filterNotNull().map { info ->
                val cover = info.covers.orEmpty().filterNotNull().firstOrNull()
                val coverId = cover?.let(::customEmojiIdOf)
                if (cover != null && coverId != null) customEmojiCache[coverId] = mapSticker(cover)
                CustomEmojiSetItem(id = info.id, title = info.title, cover = coverId)
            }
    }

    /** Эмодзи одного набора; заодно кладёт их в кэш [customEmoji], чтобы сетка не запрашивала каждое отдельно. */
    suspend fun loadCustomEmojiSet(setId: Long): List<CustomEmojiPick> = withContext(Dispatchers.IO) {
        client.getStickerSet(setId = setId).getOrThrow().stickers.orEmpty().filterNotNull().mapNotNull { st ->
            val id = customEmojiIdOf(st) ?: return@mapNotNull null
            customEmojiCache[id] = mapSticker(st)
            CustomEmojiPick(id = id, emoji = st.emoji.ifBlank { "🙂" })
        }.distinctBy { it.id }
    }

    /** Полный набор стикеров для листа «стикерпак». */
    suspend fun loadStickerSetFull(setId: Long): StickerSetFull = withContext(Dispatchers.IO) {
        val set = client.getStickerSet(setId = setId).getOrThrow()
        StickerSetFull(
            id = set.id,
            title = set.title,
            installed = set.isInstalled,
            stickers = set.stickers.orEmpty().filterNotNull().map(::mapSticker),
        )
    }

    suspend fun setStickerSetInstalled(setId: Long, installed: Boolean) = withContext(Dispatchers.IO) {
        client.changeStickerSet(setId = setId, isInstalled = installed, isArchived = false).getOrThrow()
    }

    suspend fun loadStickerSetStickers(setId: Long): List<StickerItem> = withContext(Dispatchers.IO) {
        client.getStickerSet(setId = setId).getOrThrow().stickers.orEmpty().filterNotNull().map(::mapSticker)
    }

    suspend fun loadRecentStickers(): List<StickerItem> = withContext(Dispatchers.IO) {
        val recent = client.getRecentStickers(isAttached = false).getOrThrow().stickers.orEmpty().filterNotNull()
        val favorite = runCatching { client.getFavoriteStickers().getOrThrow().stickers.orEmpty().filterNotNull() }
            .getOrDefault(emptyList())
        (favorite + recent).distinctBy { it.sticker.id }.map(::mapSticker)
    }

    /** Сохранённые GIF пользователя из Telegram. */
    suspend fun loadSavedGifs(): List<GifItem> = withContext(Dispatchers.IO) {
        client.getSavedAnimations().getOrThrow().animations.orEmpty().filterNotNull().map { a ->
            track(a.animation)
            track(a.thumbnail?.file)
            GifItem(
                fileId = a.animation.id,
                thumbFileId = a.thumbnail?.file?.id,
                width = a.width,
                height = a.height,
                duration = a.duration,
            )
        }
    }

    suspend fun sendAnimationById(chatId: Long, gif: GifItem, effectId: Long = 0L) = sendContent(
        chatId,
        InputMessageAnimation(
            animation = InputAnimation(
                animation = InputFileId(id = gif.fileId),
                thumbnail = null,
                addedStickerFileIds = IntArray(0),
                duration = gif.duration.coerceAtLeast(0),
                width = gif.width.coerceAtLeast(0),
                height = gif.height.coerceAtLeast(0),
            ),
            caption = null,
            showCaptionAboveMedia = false,
            hasSpoiler = false,
        ),
        effectId,
    )

    /** Отправляет фото из локального файла. */
    suspend fun sendPhoto(chatId: Long, path: String, caption: String = "", effectId: Long = 0L) = sendContent(
        chatId,
        InputMessagePhoto(
            photo = InputPhoto(
                photo = InputFileLocal(path = path),
                thumbnail = null,
                video = null,
                addedStickerFileIds = IntArray(0),
                width = 0,
                height = 0,
            ),
            caption = captionOf(caption),
            showCaptionAboveMedia = false,
            selfDestructType = null,
            hasSpoiler = false,
        ),
        effectId,
    )

    /** Отправляет 2–10 фото одним альбомом; подпись цепляется к первому фото. */
    suspend fun sendPhotoAlbum(chatId: Long, paths: List<String>, caption: String = "", effectId: Long = 0L) {
        val contents: List<InputMessageContent> = paths.take(10).mapIndexed { index, path ->
            InputMessagePhoto(
                photo = InputPhoto(
                    photo = InputFileLocal(path = path),
                    thumbnail = null,
                    video = null,
                    addedStickerFileIds = IntArray(0),
                    width = 0,
                    height = 0,
                ),
                caption = if (index == 0) captionOf(caption) else null,
                showCaptionAboveMedia = false,
                selfDestructType = null,
                hasSpoiler = false,
            )
        }
        client.sendMessageAlbum(
            chatId = chatId,
            topicId = topicParam(chatId),
            replyTo = threadReply(chatId),
            options = if (effectId != 0L) effectOptions(effectId) else null,
            inputMessageContents = contents.toTypedArray(),
        ).getOrThrow()
    }

    /** Отправляет 2–10 файлов одним альбомом документов; подпись цепляется к первому. */
    suspend fun sendDocumentAlbum(chatId: Long, paths: List<String>, caption: String = "", effectId: Long = 0L) {
        val contents: List<InputMessageContent> = paths.take(10).mapIndexed { index, path ->
            InputMessageDocument(
                document = InputDocument(
                    document = InputFileLocal(path = path),
                    thumbnail = null,
                    disableContentTypeDetection = false,
                ),
                caption = if (index == 0) captionOf(caption) else null,
            )
        }
        client.sendMessageAlbum(
            chatId = chatId,
            topicId = topicParam(chatId),
            replyTo = threadReply(chatId),
            options = if (effectId != 0L) effectOptions(effectId) else null,
            inputMessageContents = contents.toTypedArray(),
        ).getOrThrow()
    }

    /** Отправляет любой файл документом (так же уходят видео из галереи). */
    suspend fun sendDocument(chatId: Long, path: String, caption: String = "", effectId: Long = 0L) = sendContent(
        chatId,
        InputMessageDocument(
            document = InputDocument(
                document = InputFileLocal(path = path),
                thumbnail = null,
                disableContentTypeDetection = false,
            ),
            caption = captionOf(caption),
        ),
        effectId,
    )

    /** Отправляет музыкальный файл как аудио-сообщение (с плеером), а не как обычный документ. */
    suspend fun sendAudio(chatId: Long, path: String, title: String = "", performer: String = "", duration: Int = 0) = sendContent(
        chatId,
        InputMessageAudio(
            audio = InputAudio(
                audio = InputFileLocal(path = path),
                albumCoverThumbnail = null,
                duration = duration,
                title = title,
                performer = performer,
            ),
            caption = null,
        ),
    )

    /** Отправляет контакт из телефонной книги. */
    suspend fun sendContact(chatId: Long, phone: String, firstName: String, lastName: String = "") = sendContent(
        chatId,
        InputMessageContact(
            contact = Contact(
                phoneNumber = phone,
                firstName = firstName,
                lastName = lastName,
                vcard = "",
                userId = 0,
            ),
        ),
    )

    /** Отправляет чек-лист (в Telegram для отправки нужен Premium). */
    suspend fun sendChecklist(
        chatId: Long, title: String, tasks: List<String>, othersCanAdd: Boolean, othersCanMark: Boolean,
    ) = sendContent(
        chatId,
        InputMessageChecklist(
            checklist = InputChecklist(
                title = FormattedText(text = title, entities = emptyArray()),
                tasks = tasks.mapIndexed { i, t ->
                    InputChecklistTask(id = i + 1, text = FormattedText(text = t, entities = emptyArray()))
                }.toTypedArray(),
                othersCanAddTasks = othersCanAdd,
                othersCanMarkTasksAsDone = othersCanMark,
            ),
        ),
    )

    /** Отправляет голосовое сообщение (ogg/opus) длительностью [duration] секунд. */
    suspend fun sendVoice(chatId: Long, path: String, duration: Int) = sendContent(
        chatId,
        InputMessageVoiceNote(
            voiceNote = InputFileLocal(path = path),
            duration = duration,
            waveform = ByteArray(0),
            caption = null,
            selfDestructType = null,
        ),
    )

    /** Отправляет видеосообщение-кружок (квадратный mp4, [length] — диаметр в пикселях). */
    suspend fun sendVideoNote(chatId: Long, path: String, duration: Int, length: Int, effectId: Long = 0L) = sendContent(
        chatId,
        InputMessageVideoNote(
            videoNote = InputFileLocal(path = path),
            thumbnail = null,
            duration = duration,
            length = length,
            selfDestructType = null,
        ),
        effectId,
    )

    /** Отправляет опрос (обычный, без режима викторины). */
    suspend fun sendPoll(chatId: Long, question: String, options: List<String>, anonymous: Boolean, multiple: Boolean) =
        sendContent(
            chatId,
            InputMessagePoll(
                question = FormattedText(text = question, entities = emptyArray()),
                options = options.map {
                    InputPollOption(text = FormattedText(text = it, entities = emptyArray()), media = null)
                }.toTypedArray(),
                description = FormattedText(text = "", entities = emptyArray()),
                media = null,
                isAnonymous = anonymous,
                allowsMultipleAnswers = multiple,
                allowsRevoting = true,
                membersOnly = false,
                countryCodes = emptyArray(),
                shuffleOptions = false,
                hideResultsUntilCloses = false,
                type = InputPollTypeRegular(allowAddingOptions = false),
                openPeriod = 0,
                closeDate = 0,
                isClosed = false,
            ),
        )

    /** Отправляет геопозицию; [livePeriod] > 0 — трансляция на столько секунд. */
    suspend fun sendLocation(
        chatId: Long, latitude: Double, longitude: Double, accuracy: Double, livePeriod: Int = 0, proximityRadius: Int = 0,
    ) {
        val point = dev.g000sha256.tdl.dto.Location(latitude = latitude, longitude = longitude, horizontalAccuracy = accuracy)
        val content: InputMessageContent = if (livePeriod > 0) {
            InputMessageLiveLocation(
                location = LiveLocation(location = point, livePeriod = livePeriod, heading = 0, proximityAlertRadius = proximityRadius),
            )
        } else {
            InputMessageLocation(location = point)
        }
        sendContent(chatId, content)
    }

    /** Останавливает свою трансляцию геопозиции в сообщении. */
    suspend fun stopLiveLocation(chatId: Long, messageId: Long) {
        LiveLocationSharer.untrack(chatId, messageId)
        client.editMessageLiveLocation(
            chatId = chatId,
            messageId = messageId,
            replyMarkup = null,
            location = null,
        ).getOrThrow()
    }

    /** Обновляет координаты одной своей трансляции; [livePeriod] — её исходный период в секундах. */
    suspend fun updateLiveLocation(
        chatId: Long, messageId: Long, latitude: Double, longitude: Double, accuracy: Double, livePeriod: Int, proximityRadius: Int = 0,
    ) {
        client.editMessageLiveLocation(
            chatId = chatId,
            messageId = messageId,
            replyMarkup = null,
            location = LiveLocation(
                location = dev.g000sha256.tdl.dto.Location(latitude = latitude, longitude = longitude, horizontalAccuracy = accuracy),
                livePeriod = livePeriod,
                heading = 0,
                proximityAlertRadius = proximityRadius,
            ),
        ).getOrThrow()
    }

    /** Состояние своей трансляции на сервере: [liveUntil] — unix-время конца, [radius] — радиус оповещения. */
    class LiveState(val liveUntil: Long, val radius: Int)

    /**
     * Проверяет, что сообщение — всё ещё активная своя трансляция. null — трансляции нет (остановлена, закончилась, чужая);
     * исключение — не удалось узнать (нет сети, ещё не вошли), тогда запись нужно оставить как есть.
     */
    suspend fun liveLocationState(chatId: Long, messageId: Long): LiveState? {
        val m = client.getMessage(chatId = chatId, messageId = messageId).getOrThrow()
        val c = m.content as? MessageLiveLocation ?: return null
        if (!m.isOutgoing || c.expiresIn <= 0) return null
        return LiveState(System.currentTimeMillis() / 1000 + c.expiresIn, c.location?.proximityAlertRadius ?: 0)
    }

    private var venueBotId: Long? = null

    /** Id бота поиска мест: опция venue_search_bot_username, иначе foursquare (как в Telegram). */
    private suspend fun venueBot(): Long? {
        venueBotId?.let { return it }
        val name = (client.getOption(name = "venue_search_bot_username").okOrNull() as? dev.g000sha256.tdl.dto.OptionValueString)
            ?.value?.takeIf { it.isNotBlank() } ?: "foursquare"
        return client.searchPublicChat(name).okOrNull()?.id?.also { venueBotId = it }
    }

    /** Места рядом с точкой через inline-бота; пустой [query] — ближайшие. Все обращения к TDLib для мест — здесь. */
    suspend fun searchVenues(chatId: Long, query: String, latitude: Double, longitude: Double): List<VenueItem> {
        val bot = venueBot() ?: return emptyList()
        val res = client.getInlineQueryResults(
            botUserId = bot,
            chatId = chatId,
            userLocation = dev.g000sha256.tdl.dto.Location(latitude = latitude, longitude = longitude, horizontalAccuracy = 0.0),
            query = query.trim(),
            offset = "",
        ).okOrNull() ?: return emptyList()
        return res.results.mapNotNull { r ->
            val v = (r as? dev.g000sha256.tdl.dto.InlineQueryResultVenue)?.venue ?: return@mapNotNull null
            VenueItem(v.id, v.title, v.address, v.location.latitude, v.location.longitude, v.provider, v.type)
        }
    }

    /** Отправляет выбранное место как Venue. */
    suspend fun sendVenue(chatId: Long, v: VenueItem) {
        sendContent(
            chatId,
            dev.g000sha256.tdl.dto.InputMessageVenue(
                venue = dev.g000sha256.tdl.dto.Venue(
                    location = dev.g000sha256.tdl.dto.Location(latitude = v.latitude, longitude = v.longitude, horizontalAccuracy = 0.0),
                    title = v.title, address = v.address, provider = v.provider, id = v.id, type = v.type,
                ),
            ),
        )
    }

    private fun locationSummary(l: LocationItem): String = when {
        l.title.isNotBlank() -> "📍 ${l.title}"
        l.isLive -> "📍 " + tr("Трансляция геопозиции")
        else -> "📍 " + tr("Геопозиция")
    }

    private fun MessageContent.toLocationItem(): LocationItem? {
        val now = System.currentTimeMillis() / 1000
        return when (this) {
            is MessageLocation -> LocationItem(
                latitude = location.latitude,
                longitude = location.longitude,
                accuracy = location.horizontalAccuracy,
            )
            is MessageLiveLocation -> {
                val live = location ?: return null
                val point = live.location ?: return null
                LocationItem(
                    latitude = point.latitude,
                    longitude = point.longitude,
                    accuracy = point.horizontalAccuracy,
                    livePeriod = live.livePeriod,
                    liveUntil = if (expiresIn > 0) now + expiresIn else 0L,
                    heading = live.heading,
                    proximityRadius = live.proximityAlertRadius,
                )
            }
            is MessageVenue -> LocationItem(
                latitude = venue.location.latitude,
                longitude = venue.location.longitude,
                title = venue.title,
                address = venue.address,
            )
            else -> null
        }
    }

    /** Включает или выключает уведомления чата; остальные настройки уведомлений сохраняются. */
    suspend fun setMuted(chatId: Long, muted: Boolean) {
        val cur = client.getChat(chatId = chatId).getOrThrow().notificationSettings
        client.setChatNotificationSettings(
            chatId = chatId,
            notificationSettings = ChatNotificationSettings(
                useDefaultMuteFor = false,
                muteFor = if (muted) MUTE_FOREVER else 0,
                useDefaultSound = cur.useDefaultSound,
                soundId = cur.soundId,
                useDefaultShowPreview = cur.useDefaultShowPreview,
                showPreview = cur.showPreview,
                useDefaultMuteStories = cur.useDefaultMuteStories,
                muteStories = cur.muteStories,
                useDefaultStorySound = cur.useDefaultStorySound,
                storySoundId = cur.storySoundId,
                useDefaultShowStoryPoster = cur.useDefaultShowStoryPoster,
                showStoryPoster = cur.showStoryPoster,
                useDefaultDisablePinnedMessageNotifications = cur.useDefaultDisablePinnedMessageNotifications,
                disablePinnedMessageNotifications = cur.disablePinnedMessageNotifications,
                useDefaultDisableMentionNotifications = cur.useDefaultDisableMentionNotifications,
                disableMentionNotifications = cur.disableMentionNotifications,
            ),
        ).getOrThrow()
    }

    /** Удалённые в Telegram сообщения чата, сохранённые архивом шпиона (от новых к старым). */
    suspend fun deletedMessages(chatId: Long): List<MessageItem> =
        spySnapshot(chatId).deleted.sortedByDescending { it.id }

    /** Ставит новую аватарку текущему пользователю из локального файла и возвращает обновлённый профиль. */
    suspend fun setProfilePhoto(path: String): ProfileItem {
        client.setProfilePhoto(
            photo = InputChatPhotoStatic(photo = InputFileLocal(path = path)),
            isPublic = false,
        ).getOrThrow()
        return loadProfile()
    }

    /** Удаляет конкретную свою аватарку из [ownAvatarHistory] (id фото зашит в имени файла). */
    suspend fun deleteProfilePhoto(media: MediaItem) {
        val id = media.name.substringBeforeLast('.').substringAfterLast('_').toLongOrNull()
            ?: error("Не удалось определить фото")
        client.deleteProfilePhoto(profilePhotoId = id).getOrThrow()
    }

    /** Удаляет текущую (самую новую) аватарку пользователя; предыдущая становится текущей. */
    suspend fun deleteCurrentProfilePhoto() {
        val me = client.getMe().getOrThrow()
        val current = client.getUserProfilePhotos(userId = me.id, offset = 0, limit = 1).getOrThrow()
            .photos.orEmpty().filterNotNull().firstOrNull() ?: return
        client.deleteProfilePhoto(profilePhotoId = current.id).getOrThrow()
    }

    /** Подписаться на канал / вступить в группу. */
    suspend fun joinChat(chatId: Long) {
        client.joinChat(chatId = chatId).getOrThrow()
    }

    /** Выйти из группы или канала. */
    /** Добавляет пользователя в чёрный список или убирает оттуда. */
    suspend fun setUserBlocked(userId: Long, blocked: Boolean) {
        client.setMessageSenderBlockList(
            senderId = MessageSenderUser(userId = userId),
            blockList = if (blocked) BlockListMain() else null,
        ).getOrThrow()
    }

    suspend fun leaveChat(chatId: Long) {
        client.leaveChat(chatId = chatId).getOrThrow()
    }

    private fun membersText(count: Int, channel: Boolean): String {
        val word = if (channel) plural(count, tr("подписчик"), tr("подписчика"), tr("подписчиков"))
        else plural(count, tr("участник"), tr("участника"), tr("участников"))
        return "%,d %s".format(count, word)
    }

    private fun plural(n: Int, one: String, few: String, many: String): String =
        app.yougram.core.i18n.Localization.pluralForm(n, one, few, many)

    /** Все контакты пользователя. */
    suspend fun loadContacts(): List<ContactItem> {
        val ids = client.getContacts().getOrThrow().userIds.toList()
        return coroutineScope {
            ids.map { id ->
                async {
                    (client.getUser(userId = id) as? TdlResult.Success)?.result?.toContact()
                }
            }.awaitAll().filterNotNull()
        }
    }

    /** Текущий пользователь. */
    suspend fun loadProfile(): ProfileItem {
        val me = client.getMe().getOrThrow()
        val avatar = me.profilePhoto?.big ?: me.profilePhoto?.small
        if (avatar != null) {
            track(avatar)
            if (!avatar.local.isDownloadingCompleted) download(avatar.id, priority = 1)
        }
        return ProfileItem(
            id = me.id,
            name = "${me.firstName} ${me.lastName}".trim(),
            phone = if (me.phoneNumber.isEmpty()) "" else "+${me.phoneNumber}",
            username = me.usernames?.activeUsernames?.firstOrNull(),
            avatarFileId = avatar?.id,
        )
    }

    /**
     * Все аватарки чата, от новых к старым. У пользователя — вся история фото профиля,
     * у группы и канала (или если история скрыта настройками приватности) — только текущее фото.
     */
    suspend fun avatarHistory(chatId: Long): List<MediaItem> {
        val chat = client.getChat(chatId = chatId).getOrThrow()
        val type = chat.type
        if (type is ChatTypePrivate) {
            val history = userAvatarHistory(type.userId)
            if (history.isNotEmpty()) return history
        }
        val big = chat.photo?.big ?: return emptyList()
        track(big)
        return listOf(avatarMedia(big, "avatar_${chat.id}.jpg"))
    }

    /** История аватарок текущего пользователя, от новых к старым. */
    suspend fun ownAvatarHistory(): List<MediaItem> =
        userAvatarHistory(client.getMe().getOrThrow().id)

    private suspend fun userAvatarHistory(userId: Long): List<MediaItem> {
        val photos = (client.getUserProfilePhotos(userId = userId, offset = 0, limit = 100) as? TdlResult.Success)
            ?.result?.photos.orEmpty().filterNotNull()
        return photos.mapNotNull { p ->
            val sizes = p.sizes.orEmpty().filterNotNull()
            val full = sizes.maxByOrNull { it.width.toLong() * it.height } ?: return@mapNotNull null
            val preview = sizes.firstOrNull { maxOf(it.width, it.height) >= 600 } ?: full
            track(full.photo)
            track(preview.photo)
            MediaItem(
                kind = MediaKind.PHOTO,
                fileId = full.photo.id,
                previewFileId = preview.photo.id,
                width = full.width,
                height = full.height,
                name = "avatar_${userId}_${p.id}.jpg",
                mimeType = "image/jpeg",
                size = sizeOf(full.photo),
                miniThumb = p.minithumbnail?.data,
            )
        }
    }

    private fun avatarMedia(file: TdFile, name: String) = MediaItem(
        kind = MediaKind.PHOTO,
        fileId = file.id,
        previewFileId = null,
        width = 0,
        height = 0,
        name = name,
        mimeType = "image/jpeg",
        size = sizeOf(file),
        miniThumb = null,
    )

    /** true, если у текущего пользователя подключён Telegram Premium. */
    suspend fun isPremium(): Boolean = runCatching { client.getMe().getOrThrow().isPremium }.getOrDefault(false)

    /** Число активных сеансов («Устройства») или null, если получить не удалось. */
    suspend fun activeSessionsCount(): Int? =
        (client.getActiveSessions() as? TdlResult.Success)?.result?.sessions?.size

    /** Личный чат с поддержкой Telegram; возвращает id чата. */
    suspend fun openSupportChat(): Long =
        openPrivateChat(client.getSupportUser().getOrThrow().id)

    /** Открывает (создаёт при необходимости) личный чат и возвращает его id. */
    suspend fun openPrivateChat(userId: Long): Long =
        client.createPrivateChat(userId = userId, force = false).getOrThrow().id

    /** Создаёт группу с выбранными участниками; описание и фото ставятся следующими шагами. */
    suspend fun createGroup(title: String, description: String, userIds: List<Long>, photoPath: String?): CreatedChat {
        val created = client.createNewBasicGroupChat(
            userIds = userIds.toLongArray(),
            title = title.trim(),
            messageAutoDeleteTime = 0,
        ).getOrThrow()
        val chatId = created.chatId
        val warnings = ArrayList<String>()
        val failed = created.failedToAddMembers.failedToAddMembers.size
        if (failed > 0) warnings += tr("Не удалось добавить участников: {0}", failed)
        if (description.isNotBlank()) {
            runCatching { client.setChatDescription(chatId = chatId, description = description.trim()).getOrThrow() }
                .onFailure { warnings += tr("Не удалось сохранить описание") }
        }
        if (photoPath != null) {
            runCatching { setNewChatPhoto(chatId, photoPath) }.onFailure { warnings += tr("Не удалось поставить фото") }
        }
        return CreatedChat(chatId, warnings)
    }

    /** Создаёт канал; при непустом [username] делает его публичным. */
    suspend fun createChannel(title: String, description: String, username: String?, photoPath: String?): CreatedChat {
        val chat = client.createNewSupergroupChat(
            title = title.trim(),
            isForum = false,
            isChannel = true,
            description = description.trim(),
            location = null,
            messageAutoDeleteTime = 0,
            forImport = false,
        ).getOrThrow()
        val warnings = ArrayList<String>()
        if (!username.isNullOrBlank()) {
            val supergroupId = (chat.type as? ChatTypeSupergroup)?.supergroupId
            val ok = supergroupId != null && runCatching {
                client.setSupergroupUsername(supergroupId = supergroupId, username = username).getOrThrow()
            }.isSuccess
            if (!ok) warnings += tr("Не удалось задать публичный адрес, канал остался приватным")
        }
        if (photoPath != null) {
            runCatching { setNewChatPhoto(chat.id, photoPath) }.onFailure { warnings += tr("Не удалось поставить фото") }
        }
        return CreatedChat(chat.id, warnings)
    }

    private suspend fun setNewChatPhoto(chatId: Long, path: String) {
        client.setChatPhoto(
            chatId = chatId,
            photo = InputChatPhotoStatic(photo = InputFileLocal(path = path)),
        ).getOrThrow()
    }

    /** Проверяет, свободен ли адрес для нового публичного канала. */
    suspend fun checkNewChatUsername(username: String): UsernameCheck =
        when (client.checkChatUsername(chatId = 0L, username = username).getOrThrow()) {
            is dev.g000sha256.tdl.dto.CheckChatUsernameResultOk -> UsernameCheck.Ok
            is dev.g000sha256.tdl.dto.CheckChatUsernameResultUsernameInvalid -> UsernameCheck.Invalid
            is dev.g000sha256.tdl.dto.CheckChatUsernameResultUsernameOccupied -> UsernameCheck.Occupied
            is dev.g000sha256.tdl.dto.CheckChatUsernameResultPublicChatsTooMany -> UsernameCheck.TooMany
            else -> UsernameCheck.Unavailable
        }

    /** Ищет пользователя или публичный чат по @username; null — такого нет. */
    suspend fun resolveUsername(username: String): Long? =
        client.searchPublicChat(username.trim().removePrefix("@")).okOrNull()?.id

    /** Страница истории звонков. Для первой страницы передайте пустой [offset]. */
    suspend fun loadCalls(offset: String, onlyMissed: Boolean, limit: Int = 40): CallPage {
        val found = client.searchCallMessages(
            offset = offset,
            limit = limit,
            onlyMissed = onlyMissed,
        ).getOrThrow()
        val chatCache = HashMap<Long, Pair<String, Int?>?>()
        val items = found.messages.orEmpty().filterNotNull().mapNotNull { message ->
            val call = message.content as? MessageCall ?: return@mapNotNull null
            val info = chatCache.getOrPut(message.chatId) { callChatInfo(message.chatId) }
            val reason = call.discardReason
            val kind = when {
                reason is CallDiscardReasonMissed -> CallKind.MISSED
                reason is CallDiscardReasonDeclined -> CallKind.DECLINED
                message.isOutgoing -> CallKind.OUTGOING
                else -> CallKind.INCOMING
            }
            CallItem(
                messageId = message.id,
                chatId = message.chatId,
                title = info?.first.orEmpty(),
                avatarFileId = info?.second,
                isOutgoing = message.isOutgoing,
                isVideo = call.isVideo,
                kind = kind,
                duration = call.duration,
                date = message.date,
            )
        }
        return CallPage(items, found.nextOffset.orEmpty())
    }

    /** Имя и id аватарки пользователя для карточки звонка. */
    suspend fun userCardInfo(userId: Long): Pair<String, Int?> {
        val user = client.getUser(userId = userId).getOrThrow()
        val avatar = user.profilePhoto?.small
        if (avatar != null) {
            track(avatar)
            if (!avatar.local.isDownloadingCompleted) download(avatar.id, priority = 1)
        }
        return "${user.firstName} ${user.lastName}".trim() to avatar?.id
    }

    private suspend fun callChatInfo(chatId: Long): Pair<String, Int?>? {
        val chat = (client.getChat(chatId = chatId) as? TdlResult.Success)?.result ?: return null
        val avatar = chat.photo?.small
        if (avatar != null) {
            track(avatar)
            if (!avatar.local.isDownloadingCompleted) download(avatar.id, priority = 1)
        }
        return chat.title to avatar?.id
    }

    /** Текст статуса пользователя; для скрытого статуса добавляется последний известный онлайн из архива шпиона. */
    private suspend fun statusText(user: User): String {
        val st = user.status
        val text0 = when (st) {
            is UserStatusOnline -> tr("в сети")
            is UserStatusOffline ->
                tr("был(а) ") + DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
                    .format(Date(st.wasOnline * 1000L))
            is UserStatusRecently -> tr("был(а) недавно")
            is UserStatusLastWeek -> tr("был(а) на этой неделе")
            is UserStatusLastMonth -> tr("был(а) в этом месяце")
            else -> tr("был(а) давно")
        }
        val approx = if (settings.spyPrefs.value.saveLastOnline && st !is UserStatusOnline && st !is UserStatusOffline) {
            io { spy.lastSeen(user.id) }
        } else null
        return if (approx != null) {
            "$text0 (≈ " + DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
                .format(Date(approx * 1000L)) + ")"
        } else text0
    }

    private suspend fun User.toContact(): ContactItem {
        val avatar = profilePhoto?.small
        if (avatar != null) {
            track(avatar)
            if (!avatar.local.isDownloadingCompleted) download(avatar.id, priority = 1)
        }
        val st = status
        val text = statusText(this)
        return ContactItem(
            id = id,
            name = "$firstName $lastName".trim().ifEmpty { tr("Без имени") },
            statusText = text,
            online = st is UserStatusOnline,
            avatarFileId = avatar?.id,
        )
    }

    private val backfilling = java.util.Collections.newSetFromMap(java.util.concurrent.ConcurrentHashMap<Long, Boolean>())
    private val backfillGate = Semaphore(4)

    /**
     * TDLib при старте часто отдаёт чат без последнего сообщения (оно ещё лежит в базе): тогда в списке
     * пропадают текст и время. Спрашиваем у TDLib актуальный чат, а если и там пусто — берём из истории.
     */
    private fun backfillLastMessage(chatId: Long) {
        if (!backfilling.add(chatId)) return
        scope.launch {
            try {
                val last = backfillGate.withPermit {
                    runCatching { client.getChat(chatId = chatId).getOrThrow().lastMessage?.toItem() }.getOrNull()
                        ?: runCatching {
                            client.getChatHistory(chatId = chatId, fromMessageId = 0L, offset = 0, limit = 1, onlyLocal = false)
                                .getOrThrow().messages.orEmpty().filterNotNull().firstOrNull()?.toItem()
                        }.getOrNull()
                }
                if (last != null) {
                    chatStates.update { map ->
                        val s = map[chatId] ?: return@update map
                        if (s.lastMessage != null) map else map + (chatId to s.copy(lastMessage = last))
                    }
                    publish()
                }
            } finally {
                backfilling.remove(chatId)
            }
        }
    }

    private fun publish() {
        val all = chatStates.value.values.map { state ->
            ChatItem(
                id = state.id,
                title = state.title,
                lastMessage = state.lastMessage?.summary.orEmpty(),
                lastMessageDate = state.lastMessage?.date ?: 0,
                unreadCount = state.unreadCount,
                order = state.order,
                avatarPath = state.avatarPath,
                folderOrders = state.folderOrders,
                archiveOrder = state.archiveOrder,
                muted = state.muted,
                pinnedLists = state.pinnedLists,
                lastOutgoing = state.lastMessage?.isOutgoing == true,
                lastRead = state.lastMessage?.let { it.isOutgoing && it.id <= state.lastReadOutboxId } == true,
            )
        }
        _chats.value = all.filter { it.order != 0L }.sortedByDescending { it.order }
        _archivedChats.value = all.filter { it.archiveOrder != 0L }.sortedByDescending { it.archiveOrder }
    }

    /** Закрепляет чат в главном списке ([folderId] = null) или в папке. */
    suspend fun setPinned(chatId: Long, folderId: Int?, pinned: Boolean) {
        val list = if (folderId == null) ChatListMain() else ChatListFolder(chatFolderId = folderId)
        client.toggleChatIsPinned(chatList = list, chatId = chatId, isPinned = pinned).getOrThrow()
    }

    /** Убирает чат из списка: из групп и каналов выходит, переписку у себя очищает. */
    suspend fun removeChat(chatId: Long) {
        val type = client.getChat(chatId = chatId).getOrThrow().type
        if (type is ChatTypeSupergroup || type is ChatTypeBasicGroup) {
            runCatching { client.leaveChat(chatId = chatId).getOrThrow() }
            runCatching {
                client.deleteChatHistory(chatId = chatId, removeFromChatList = true, revoke = false).getOrThrow()
            }
        } else {
            client.deleteChatHistory(chatId = chatId, removeFromChatList = true, revoke = false).getOrThrow()
        }
    }

    /** Переносит чат в архив или возвращает в главный список. */
    suspend fun setChatArchived(chatId: Long, archived: Boolean) {
        val list = if (archived) ChatListArchive() else ChatListMain()
        client.addChatToList(chatId = chatId, chatList = list).getOrThrow()
    }

    private fun bodyOf(c: MessageContent, isOutgoing: Boolean): String = when (c) {
        is MessageText -> c.text.text
        is MessagePhoto -> c.caption.text
        is MessageVideo -> c.caption.text
        is MessageAnimation -> c.caption.text
        is MessageSticker -> ""
        is MessageDocument -> c.caption.text
        is MessageVoiceNote -> c.caption.text
        is MessageAudio -> c.caption.text
        is MessagePaidMedia -> c.caption.text
        is MessageVideoNote -> ""
        is MessageCall -> formatCallMessage(c, isOutgoing)
        is dev.g000sha256.tdl.dto.MessageProximityAlertTriggered -> proximityText(c.distance)
        is MessageLocation, is MessageVenue -> ""
        is dev.g000sha256.tdl.dto.MessageContact, is dev.g000sha256.tdl.dto.MessageDice, is dev.g000sha256.tdl.dto.MessageGame, is dev.g000sha256.tdl.dto.MessageInvoice,
        is dev.g000sha256.tdl.dto.MessageStory, is dev.g000sha256.tdl.dto.MessageGift, is dev.g000sha256.tdl.dto.MessageChecklist,
        is dev.g000sha256.tdl.dto.MessageGiveaway, is dev.g000sha256.tdl.dto.MessageGiveawayWinners -> ""
        is dev.g000sha256.tdl.dto.MessageAnimatedEmoji -> c.emoji
        is dev.g000sha256.tdl.dto.MessageCustomServiceAction -> c.text
        else -> typeLabel(c)
    }

    /** Текст сервисного сообщения о приближении; единственное обращение к MessageProximityAlertTriggered.distance. */
    private fun proximityText(meters: Int): String =
        tr("Участники рядом: {0}", if (meters >= 1000) "%.1f км".format(meters / 1000.0) else "$meters м")

    private fun formatCallMessage(call: MessageCall, isOutgoing: Boolean): String {
        val reason = call.discardReason
        val typeStr = if (call.isVideo) tr("видеозвонок") else tr("звонок")
        val dur = if (call.duration > 0) " (${formatCallDuration(call.duration)})" else ""
        return when {
            reason is CallDiscardReasonMissed -> tr("Пропущенный {0}", typeStr)
            reason is CallDiscardReasonDeclined -> tr("Отклонённый {0}", typeStr)
            isOutgoing -> if (call.duration > 0) tr("Исходящий {0}{1}", typeStr, dur) else tr("Исходящий {0} (без ответа)", typeStr)
            else -> tr("Входящий {0}{1}", typeStr, dur)
        }
    }

    private fun formatCallDuration(seconds: Int): String {
        val h = seconds / 3600
        val m = (seconds % 3600) / 60
        val s = seconds % 60
        return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
    }

    /** Человекочитаемое название типа сообщения без отдельной поддержки в UI. */
    private fun typeLabel(c: MessageContent): String {
        val name = c::class.simpleName?.removePrefix("Message") ?: return tr("[Сообщение]")
        val label = when (name) {
            "Sticker" -> tr("Стикер")
            "Audio" -> tr("Аудио")
            "Voice", "VoiceNote" -> tr("Голосовое сообщение")
            "Location" -> tr("Геопозиция")
            "Venue" -> tr("Место")
            "Contact" -> tr("Контакт")
            "Poll" -> tr("Опрос")
            "Dice" -> tr("Кубик")
            "Game" -> tr("Игра")
            "Invoice" -> tr("Счёт")
            "Story" -> tr("История")
            "Call" -> tr("Звонок")
            "PinMessage" -> tr("Сообщение закреплено")
            "ChatJoinByLink", "ChatJoinByRequest", "ChatAddMembers" -> tr("Новый участник")
            "ChatDeleteMember" -> tr("Участник вышел")
            "ChatChangeTitle" -> tr("Название изменено")
            "ChatChangePhoto" -> tr("Фото изменено")
            "ChatDeletePhoto" -> tr("Фото удалено")
            "BasicGroupChatCreate", "SupergroupChatCreate" -> tr("Чат создан")
            "ContactRegistered" -> tr("Присоединился к Telegram")
            "PaidMessagesRefunded" -> tr("Звёзды за сообщения возвращены")
            "PaidMessagePriceChanged" -> tr("Цена сообщений изменена")
            "Gift" -> tr("Подарок")
            "GiftedStars" -> tr("Подарок: звёзды")
            "GiftedPremium" -> tr("Подарок: Premium")
            "ChatSetMessageAutoDeleteTime" -> tr("Автоудаление сообщений изменено")
            "ChatSetTheme" -> tr("Тема чата изменена")
            "ChatUpgradeTo", "ChatUpgradeFrom" -> tr("Группа стала супергруппой")
            "ScreenshotTaken" -> tr("Сделан скриншот")
            "ForumTopicCreated" -> tr("Тема создана")
            "ForumTopicEdited" -> tr("Тема изменена")
            "ForumTopicIsClosedToggled" -> tr("Тема закрыта или открыта")
            "ForumTopicIsHiddenToggled" -> tr("Тема скрыта или показана")
            "VideoChatScheduled" -> tr("Видеочат запланирован")
            "VideoChatStarted" -> tr("Видеочат начался")
            "VideoChatEnded" -> tr("Видеочат завершён")
            "InviteVideoChatParticipants" -> tr("Приглашение в видеочат")
            "ProximityAlertTriggered" -> tr("Участники рядом")
            "BotWriteAccessAllowed" -> tr("Боту разрешено писать")
            "WebAppDataSent", "WebAppDataReceived" -> tr("Данные веб-приложения")
            "GameScore" -> tr("Новый результат в игре")
            "PaymentSuccessful", "PaymentSuccessfulBot" -> tr("Платёж выполнен")
            "PaymentRefunded" -> tr("Платёж возвращён")
            "ExpiredPhoto" -> tr("Фото удалено")
            "ExpiredVideo" -> tr("Видео удалено")
            "ExpiredVideoNote" -> tr("Кружок удалён")
            "ExpiredVoiceNote" -> tr("Голосовое удалено")
            "ChatBoost" -> tr("Буст чата")
            "ChatShared", "UsersShared" -> tr("Поделились чатом")
            "GiftedTon" -> tr("Подарок: TON")
            "ChecklistTasksDone" -> tr("Пункты чек-листа выполнены")
            "ChecklistTasksAdded" -> tr("В чек-лист добавлены пункты")
            "DirectMessagePriceChanged" -> tr("Цена личных сообщений изменена")
            "ChatHasProtectedContentToggled" -> tr("Защита контента изменена")
            "SuggestProfilePhoto" -> tr("Предложено фото профиля")
            "ChatOwnerLeft", "ChatOwnerChanged" -> tr("Владелец чата изменился")
            "ChatBackground" -> tr("Фон чата изменён")
            "Giveaway", "GiveawayCreated" -> tr("Розыгрыш")
            "GiveawayCompleted", "GiveawayWinners" -> tr("Розыгрыш завершён")
            "GiveawayPrizeStars" -> tr("Приз розыгрыша: звёзды")
            "UpgradedGift" -> tr("Улучшенный подарок")
            "RefundedUpgradedGift" -> tr("Подарок возвращён")
            "SuggestedPostApprovalFailed", "SuggestedPostApproved", "SuggestedPostDeclined",
            "SuggestedPostPaid", "SuggestedPostRefunded" -> tr("Предложенный пост")
            "Unsupported" -> tr("Это сообщение не поддерживается")
            else -> tr("Сообщение")
        }
        return "[$label]"
    }

    private fun summaryOf(body: String, media: MediaItem?): String = when {
        media != null && media.locked && body.isEmpty() -> tr("⭐ {0} · Платное медиа", media.paidStars)
        media == null || body.isNotEmpty() -> body
        media.kind == MediaKind.DOCUMENT -> media.name.ifEmpty { media.kind.label }
        media.kind == MediaKind.AUDIO -> listOf(media.artist, media.name).filter { it.isNotBlank() }.joinToString(" — ").ifEmpty { media.kind.label }
        else -> media.kind.label
    }

    private fun MessageInteractionInfo?.toReactions(): List<ReactionItem> =
        this?.reactions?.reactions.orEmpty().filterNotNull().mapNotNull { r ->
            when (val type = r.type) {
                is ReactionTypeEmoji -> ReactionItem(type.emoji, r.totalCount, r.isChosen)
                is ReactionTypeCustomEmoji ->
                    ReactionItem("ce:${type.customEmojiId}", r.totalCount, r.isChosen, type.customEmojiId)
                is ReactionTypePaid -> ReactionItem(PAID_REACTION, r.totalCount, r.isChosen)
                else -> null
            }
        }

    /**
     * Одно «сломавшееся» сообщение (платное медиа, неизвестный тип контента) не должно ронять загрузку всей истории
     * или появление чата в списке: при ошибке разбора возвращаем простую заглушку.
     */
    private fun Message.toItem(): MessageItem = try {
        toItemUnsafe()
    } catch (e: kotlinx.coroutines.CancellationException) {
        throw e
    } catch (e: Throwable) {
        android.util.Log.w("ChatRepository", "toItem failed for message $id in chat $chatId", e)
        MessageItem(
            id = id,
            chatId = chatId,
            text = if (paidMessageStarCount > 0) tr("⭐ {0} · Платное сообщение", paidMessageStarCount) else typeLabel(content),
            isOutgoing = isOutgoing,
            date = date,
            paidMessageStars = paidMessageStarCount,
        )
    }

    private fun Message.toItemUnsafe(): MessageItem {
        val c = content
        val media = c.toMedia()
        val callItem = (c as? MessageCall)?.let { call ->
            val reason = call.discardReason
            val kind = when {
                reason is CallDiscardReasonMissed -> CallKind.MISSED
                reason is CallDiscardReasonDeclined -> CallKind.DECLINED
                isOutgoing -> CallKind.OUTGOING
                else -> CallKind.INCOMING
            }
            CallItem(
                messageId = id,
                chatId = chatId,
                title = "",
                avatarFileId = null,
                isOutgoing = isOutgoing,
                isVideo = call.isVideo,
                kind = kind,
                duration = call.duration,
                date = date,
            )
        }
        val body = bodyOf(c, isOutgoing)
        val pollItem = (c as? MessagePoll)?.poll?.toItem()
        val locationItem = c.toLocationItem()
        val cardItem = c.toCard()
        if (isOutgoing && locationItem != null && locationItem.isLive && locationItem.liveUntil > System.currentTimeMillis() / 1000) {
            LiveLocationSharer.track(chatId, id, locationItem.livePeriod, locationItem.liveUntil, locationItem.proximityRadius)
        }
        return MessageItem(
            effectId = effectId,
            id = id,
            chatId = chatId,
            text = body,
            isOutgoing = isOutgoing,
            date = date,
            media = media,
            call = callItem,
            summary = if (pollItem != null) "📊 ${pollItem.question}" else if (locationItem != null) locationSummary(locationItem) else if (cardItem != null) cardItem.summary else summaryOf(body, media),
            senderUserId = (senderId as? MessageSenderUser)?.userId,
            senderChatId = (senderId as? MessageSenderChat)?.chatId,
            topicId = (topicId as? MessageTopicForum)?.forumTopicId ?: 0,
            reply = (replyTo as? MessageReplyToMessage)
                ?.takeIf { it.messageId != 0L }
                ?.let { ReplyRef(it.chatId, it.messageId) },
            reactions = interactionInfo.toReactions(),
            commentCount = if (isChannelPost) interactionInfo?.replyInfo?.replyCount ?: 0 else 0,
            hasComments = isChannelPost && interactionInfo?.replyInfo != null,
            viewCount = if (isChannelPost) interactionInfo?.viewCount ?: 0 else 0,
            threadId = (topicId as? MessageTopicThread)?.messageThreadId ?: 0L,
            paidMessageStars = paidMessageStarCount,
            emojis = emojisOf(c),
            buttons = buttonsOf(this),
            replyKeyboard = replyKeyboardOf(this),
            removesKeyboard = replyMarkup is ReplyMarkupRemoveKeyboard,
            isService = c::class.simpleName?.removePrefix("Message") in ServiceContentNames,
            joinedUserIds = when (c) {
                is dev.g000sha256.tdl.dto.MessageChatJoinByLink, is dev.g000sha256.tdl.dto.MessageChatJoinByRequest ->
                    listOfNotNull((senderId as? MessageSenderUser)?.userId)
                is dev.g000sha256.tdl.dto.MessageChatAddMembers -> c.memberUserIds.toList()
                else -> emptyList()
            },
            poll = pollItem,
            forward = forwardInfo?.origin?.let { origin ->
                when (origin) {
                    is MessageOriginUser -> ForwardRef(key = origin.senderUserId)
                    is MessageOriginHiddenUser -> ForwardRef(hiddenName = origin.senderName)
                    is MessageOriginChat -> ForwardRef(key = origin.senderChatId, signature = origin.authorSignature)
                    is MessageOriginChannel -> ForwardRef(key = origin.chatId, signature = origin.authorSignature)
                    else -> null
                }
            },
            links = linksOf(c),
            albumId = mediaAlbumId,
            savedTopicId = (topicId as? MessageTopicSavedMessages)?.savedMessagesTopicId ?: 0L,
            location = locationItem,
            card = cardItem,
        )
    }

    private fun MessageContent.toCard(): MessageCard? = when (this) {
        is dev.g000sha256.tdl.dto.MessageContact -> {
            val name = listOf(contact.firstName, contact.lastName).filter { it.isNotBlank() }.joinToString(" ")
            MessageCard(
                MessageCardKind.CONTACT, title = name.ifBlank { contact.phoneNumber },
                subtitle = contact.phoneNumber, userId = contact.userId, phone = contact.phoneNumber,
            )
        }
        is dev.g000sha256.tdl.dto.MessageDice -> MessageCard(
            MessageCardKind.DICE, title = emoji, icon = emoji, subtitle = if (value > 0) value.toString() else "",
        )
        is dev.g000sha256.tdl.dto.MessageGame -> MessageCard(
            MessageCardKind.GAME, title = game.title, subtitle = game.description, icon = "🎮",
        )
        is dev.g000sha256.tdl.dto.MessageInvoice -> MessageCard(
            MessageCardKind.INVOICE, title = productInfo.title,
            subtitle = "%.2f %s".format(totalAmount / 100.0, currency), icon = "🧾",
        )
        is dev.g000sha256.tdl.dto.MessageStory -> MessageCard(MessageCardKind.STORY, title = tr("История"), icon = "📖")
        is dev.g000sha256.tdl.dto.MessageGift -> MessageCard(MessageCardKind.GIFT, title = tr("Подарок"), icon = "🎁")
        is dev.g000sha256.tdl.dto.MessageGiveaway -> {
            val prizeText = when (val pr = prize) {
                is dev.g000sha256.tdl.dto.GiveawayPrizePremium -> tr("Premium на {0} мес.", pr.monthCount)
                is dev.g000sha256.tdl.dto.GiveawayPrizeStars -> "${pr.starCount} ⭐"
                else -> ""
            }
            val lines = listOf(
                tr("Победителей: {0}", winnerCount),
                prizeText,
                parameters.prizeDescription,
                tr("Итоги: {0}", formatGiveawayDate(parameters.winnersSelectionDate)),
            ).filter { it.isNotBlank() }
            MessageCard(MessageCardKind.GIVEAWAY, title = tr("Розыгрыш"), subtitle = lines.joinToString("\n"), icon = "🎁")
        }
        is dev.g000sha256.tdl.dto.MessageGiveawayWinners -> MessageCard(
            MessageCardKind.GIVEAWAY, title = tr("Розыгрыш завершён"),
            subtitle = tr("Победителей: {0}", winnerCount) +
                if (unclaimedPrizeCount > 0) "\n" + tr("Призов не получено: {0}", unclaimedPrizeCount) else "",
            icon = "🏆", giveawayMessageId = giveawayMessageId, winnerIds = winnerUserIds.toList(),
        )
        is dev.g000sha256.tdl.dto.MessageGiveawayCompleted -> MessageCard(
            MessageCardKind.GIVEAWAY, title = tr("Розыгрыш завершён"),
            subtitle = tr("Победителей: {0}", winnerCount) +
                if (unclaimedPrizeCount > 0) "\n" + tr("Призов не получено: {0}", unclaimedPrizeCount) else "",
            icon = "🏆", giveawayMessageId = giveawayMessageId,
        )
        is dev.g000sha256.tdl.dto.MessageChecklist -> MessageCard(
            MessageCardKind.CHECKLIST, title = list.title.text,
            items = list.tasks.orEmpty().filterNotNull().map { it.text.text to (it.completionDate != 0) },
        )
        else -> null
    }

    private fun Poll.toItem(): PollItem {
        val quizType = type as? PollTypeQuiz
        val correct = quizType?.correctOptionIds?.toList().orEmpty()
        val opts = options.orEmpty().filterNotNull()
        return PollItem(
            id = id,
            question = question.text,
            options = opts.mapIndexed { index, o ->
                PollOptionItem(
                    text = o.text.text,
                    voters = o.voterCount,
                    percent = o.votePercentage,
                    chosen = o.isChosen,
                    beingChosen = o.isBeingChosen,
                    correct = index in correct,
                )
            },
            totalVoters = totalVoterCount,
            anonymous = isAnonymous,
            multiple = allowsMultipleAnswers,
            quiz = quizType != null,
            closed = isClosed,
            allowsRevoting = allowsRevoting,
            canSeeResults = canSeeResults,
        )
    }

    /** Голос в опросе: [optionIds] — позиции выбранных вариантов (с нуля); пустой список снимает голос. */
    suspend fun votePoll(chatId: Long, messageId: Long, optionIds: List<Int>): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching { client.setPollAnswer(chatId = chatId, messageId = messageId, optionIds = optionIds.toIntArray()).getOrThrow() }
                .map { }
        }

    /** Закрывает опрос (может только автор/админ). */
    suspend fun stopPoll(chatId: Long, messageId: Long): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching { client.stopPoll(chatId = chatId, messageId = messageId, replyMarkup = null).getOrThrow() }
                .map { }
        }

    private fun replyKeyboardOf(m: Message): ReplyKeyboardItem? {
        val markup = m.replyMarkup as? ReplyMarkupShowKeyboard ?: return null
        val rows = markup.rows.orEmpty().filterNotNull().map { row ->
            row.orEmpty().filterNotNull().map { b ->
                ReplyKey(b.text, b.type is KeyboardButtonTypeText, (b.type as? dev.g000sha256.tdl.dto.KeyboardButtonTypeWebApp)?.url)
            }
        }.filter { it.isNotEmpty() }
        return if (rows.isEmpty()) null else ReplyKeyboardItem(rows, markup.oneTime)
    }

    private fun buttonsOf(m: Message): List<List<InlineButton>> {
        val markup = m.replyMarkup as? ReplyMarkupInlineKeyboard ?: return emptyList()
        return markup.rows.orEmpty().filterNotNull().map { row ->
            row.orEmpty().filterNotNull().map { b ->
                when (val t = b.type) {
                    is InlineKeyboardButtonTypeUrl -> InlineButton(b.text, InlineButtonKind.URL, url = t.url)
                    is InlineKeyboardButtonTypeCallback -> InlineButton(b.text, InlineButtonKind.CALLBACK, data = t.data)
                    is InlineKeyboardButtonTypeCopyText -> InlineButton(b.text, InlineButtonKind.COPY, copyText = t.text)
                    is dev.g000sha256.tdl.dto.InlineKeyboardButtonTypeWebApp -> InlineButton(b.text, InlineButtonKind.WEBAPP, url = t.url)
                    else -> InlineButton(b.text, InlineButtonKind.OTHER)
                }
            }
        }.filter { it.isNotEmpty() }
    }

    // ------------------------------------------------------------------ Мини-приложения (Telegram Web Apps)

    private fun miniAppParams(theme: dev.g000sha256.tdl.dto.ThemeParameters?) =
        dev.g000sha256.tdl.dto.WebAppOpenParameters(
            theme = theme,
            applicationName = "Yougram",
            mode = dev.g000sha256.tdl.dto.WebAppOpenModeFullSize(),
        )

    /** Открывает мини-приложение по готовому адресу (inline-кнопка, кнопка меню, кнопка клавиатуры). */
    suspend fun openMiniApp(
        chatId: Long,
        botUserId: Long,
        url: String,
        theme: dev.g000sha256.tdl.dto.ThemeParameters?,
    ): Result<MiniAppLaunch> = withContext(Dispatchers.IO) {
        runCatching {
            val info = client.openWebApp(
                chatId = chatId,
                botUserId = botUserId,
                url = url,
                topicId = null,
                replyTo = null,
                parameters = miniAppParams(theme),
            ).getOrThrow()
            MiniAppLaunch(info.launchId, info.url.url)
        }
    }

    /** Мини-приложение по ссылке t.me/бот/приложение ([shortName] != null) или главное приложение бота. */
    suspend fun miniAppFromLink(
        chatId: Long,
        botUserId: Long,
        shortName: String?,
        startParameter: String,
        theme: dev.g000sha256.tdl.dto.ThemeParameters?,
    ): Result<MiniAppLaunch> = withContext(Dispatchers.IO) {
        runCatching {
            val params = miniAppParams(theme)
            if (shortName.isNullOrEmpty()) {
                val main = client.getMainWebApp(
                    chatId = chatId,
                    botUserId = botUserId,
                    startParameter = startParameter,
                    parameters = params,
                ).getOrThrow()
                MiniAppLaunch(0L, main.url.url)
            } else {
                val link = client.getWebAppLinkUrl(
                    chatId = chatId,
                    botUserId = botUserId,
                    webAppShortName = shortName,
                    startParameter = startParameter,
                    allowWriteAccess = false,
                    parameters = params,
                ).getOrThrow()
                MiniAppLaunch(0L, link.url)
            }
        }
    }

    fun closeMiniApp(launchId: Long) {
        if (launchId == 0L) return
        scope.launch { runCatching { client.closeWebApp(webAppLaunchId = launchId) } }
    }

    /** Данные из мини-приложения, открытого кнопкой клавиатуры (Telegram.WebApp.sendData). */
    suspend fun sendMiniAppData(botUserId: Long, buttonText: String, data: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching { client.sendWebAppData(botUserId = botUserId, buttonText = buttonText, data = data).getOrThrow() }
                .map { }
        }

    /** Разрешить боту писать пользователю (запрос requestWriteAccess из мини-приложения). */
    suspend fun allowMiniAppWrite(botUserId: Long): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching { client.allowBotToSendMessages(botUserId = botUserId).getOrThrow() }.map { }
    }

    /** Свой метод бота (web_app_invoke_custom_method): параметры и ответ — JSON-строки. */
    suspend fun miniAppCustomMethod(botUserId: Long, method: String, parameters: String): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                client.sendWebAppCustomRequest(botUserId = botUserId, method = method, parameters = parameters)
                    .getOrThrow().result
            }
        }

    /** Кнопка меню бота в личном чате с ботом; null — чат не с ботом или у бота нет мини-приложения. */
    suspend fun botMenuButton(chatId: Long): BotMenu? = runCatching {
        val type = client.getChat(chatId = chatId).getOrThrow().type as? ChatTypePrivate ?: return@runCatching null
        val user = client.getUser(userId = type.userId).getOrThrow()
        if (user.type !is UserTypeBot) return@runCatching null
        val button = client.getUserFullInfo(userId = type.userId).getOrThrow().botInfo?.menuButton
            ?: return@runCatching null
        if (button.url.isBlank()) null
        else BotMenu(type.userId, user.firstName, button.text.ifBlank { tr("Открыть") }, button.url)
    }.getOrNull()

    /** Нажатие callback-кнопки: возвращает ответ бота (текст, алерт или ссылку). */
    suspend fun pressInlineButton(chatId: Long, messageId: Long, data: ByteArray): Result<ButtonAnswer> =
        withContext(Dispatchers.IO) {
            runCatching {
                val a = client.getCallbackQueryAnswer(
                    chatId = chatId,
                    messageId = messageId,
                    payload = CallbackQueryPayloadData(data = data),
                ).getOrThrow()
                ButtonAnswer(text = a.text, showAlert = a.showAlert, url = a.url)
            }
        }

    /** Форматированный текст сообщения или подпись к медиа; null — у содержимого такого нет. */
    private fun formattedOf(c: MessageContent): FormattedText? = when (c) {
        is MessageText -> c.text
        is MessagePhoto -> c.caption
        is MessageVideo -> c.caption
        is MessageAnimation -> c.caption
        is MessageDocument -> c.caption
        is MessageVoiceNote -> c.caption
        else -> null
    }

    /** Премиум-эмодзи из форматированного текста или подписи; обычный текст без сущностей даёт пустой список. */
    private fun emojisOf(c: MessageContent): List<CustomEmojiSpan> {
        val formatted = formattedOf(c) ?: return emptyList()
        return formatted.entities.orEmpty().filterNotNull().mapNotNull { e ->
            (e.type as? TextEntityTypeCustomEmoji)?.let { CustomEmojiSpan(e.offset, e.length, it.customEmojiId) }
        }
    }

    /** Ссылки, спрятанные за текстом (TextUrl): без них «слово со ссылкой» было бы просто словом. */
    private fun linksOf(c: MessageContent): List<LinkSpan> {
        val formatted = formattedOf(c) ?: return emptyList()
        return formatted.entities.orEmpty().filterNotNull().mapNotNull { e ->
            (e.type as? TextEntityTypeTextUrl)?.let { LinkSpan(e.offset, e.length, it.url) }
        }
    }

    private val customEmojiCache = ConcurrentHashMap<Long, StickerItem>()

    /** Стикер премиум-эмодзи по id (с кэшем); null, если TDLib его не нашёл. */
    suspend fun customEmoji(id: Long): StickerItem? {
        customEmojiCache[id]?.let { return it }
        val sticker = withContext(Dispatchers.IO) {
            runCatching {
                client.getCustomEmojiStickers(customEmojiIds = longArrayOf(id)).getOrThrow()
                    .stickers.orEmpty().filterNotNull().firstOrNull()
            }.getOrNull()
        } ?: return null
        return mapSticker(sticker).also { customEmojiCache[id] = it }
    }

    private companion object {
        /** Автозагрузка и автосохранение вложений пропускают файлы крупнее 15 МБ, чтобы не съедать трафик. */
        const val MAX_AUTO_ATTACHMENT = 15L shl 20
        const val AUTO_DOWNLOAD_MAX_BYTES = 15L shl 20
        const val MAX_PENDING_SAVES = 2000
        private const val STORAGE_TTL_MS = 20_000L

        /** TDLib считает мьют на 366 дней и больше бессрочным. */
        const val MUTE_FOREVER = 400 * 24 * 3600
    }

    /** Разбирает медиа-контент и заодно запоминает состояния его файлов. */
    private fun dev.g000sha256.tdl.dto.Audio.toMediaItem(): MediaItem {
        track(audio)
        track(albumCoverThumbnail?.file)
        return MediaItem(
            kind = MediaKind.AUDIO,
            fileId = audio.id,
            previewFileId = albumCoverThumbnail?.file?.id,
            width = 0,
            height = 0,
            name = title.ifBlank { fileName },
            mimeType = mimeType,
            size = sizeOf(audio),
            miniThumb = albumCoverMinithumbnail?.data,
            duration = duration,
            artist = performer,
        )
    }

    /**
     * Музыка из Telegram для встроенного плеера: треки из профиля самого пользователя
     * и все аудиофайлы из «Избранного» (чат с самим собой), новые сверху.
     */
    suspend fun telegramMusic(): List<MediaItem> = runCatching {
        val meId = _ownUserId.value.takeIf { it != 0L } ?: client.getMe().getOrThrow().id.also { _ownUserId.value = it }
        // У «Избранного» id чата совпадает с id пользователя.
        val profile = profileAudios(meId)
        val saved = sharedMessages(meId, limit = 500).mapNotNull { m -> m.media?.takeIf { it.kind == MediaKind.AUDIO } }
        (profile + saved).distinctBy { it.fileId }
    }.getOrDefault(emptyList())

    /** Треки, добавленные в профиль пользователя (вкладка «Музыка»); для групп, каналов и при ошибке — пусто. */
    suspend fun profileAudios(chatId: Long): List<MediaItem> = runCatching {
        val type = client.getChat(chatId = chatId).getOrThrow().type
        val userId = (type as? ChatTypePrivate)?.userId ?: return@runCatching emptyList()
        client.getUserProfileAudios(userId = userId, offset = 0, limit = 100).getOrThrow()
            .audios.orEmpty().filterNotNull().map { it.toMediaItem() }
    }.getOrDefault(emptyList())

    /**
     * Превью фото до скачивания: самый маленький размер, длинная сторона которого не меньше четверти оригинала
     * (то есть примерно 1/4 качества). Так в чате качается и хранится не 800-1280 px, а маленькая картинка.
     */
    private fun quarterPreview(
        sizes: List<dev.g000sha256.tdl.dto.PhotoSize>,
        full: dev.g000sha256.tdl.dto.PhotoSize,
    ): dev.g000sha256.tdl.dto.PhotoSize {
        val target = maxOf(full.width, full.height) / 4
        return sizes.sortedBy { maxOf(it.width, it.height) }
            .firstOrNull { maxOf(it.width, it.height) >= target } ?: full
    }

    private fun MessageContent.toMedia(): MediaItem? = when (this) {
        is MessagePhoto -> {
            val sizes = photo.sizes.orEmpty().filterNotNull()
            val full = sizes.maxByOrNull { it.width.toLong() * it.height }
            val preview = full?.let { quarterPreview(sizes, it) }
            if (full == null) null else {
                track(full.photo)
                track(preview?.photo)
                MediaItem(
                    kind = MediaKind.PHOTO,
                    fileId = full.photo.id,
                    previewFileId = preview?.photo?.id,
                    width = full.width,
                    height = full.height,
                    name = "",
                    mimeType = "image/jpeg",
                    size = sizeOf(full.photo),
                    miniThumb = photo.minithumbnail?.data,
                )
            }
        }
        is MessageVideo -> {
            track(video.video)
            track(video.thumbnail?.file)
            MediaItem(
                kind = MediaKind.VIDEO,
                fileId = video.video.id,
                previewFileId = video.thumbnail?.file?.id,
                width = video.width,
                height = video.height,
                name = video.fileName,
                mimeType = video.mimeType,
                size = sizeOf(video.video),
                miniThumb = video.minithumbnail?.data,
            )
        }
        is MessageAnimation -> {
            track(animation.animation)
            track(animation.thumbnail?.file)
            MediaItem(
                kind = MediaKind.ANIMATION,
                fileId = animation.animation.id,
                previewFileId = animation.thumbnail?.file?.id,
                width = animation.width,
                height = animation.height,
                name = animation.fileName,
                mimeType = animation.mimeType,
                size = sizeOf(animation.animation),
                miniThumb = animation.minithumbnail?.data,
            )
        }
        is MessageSticker -> {
            track(sticker.sticker)
            track(sticker.thumbnail?.file)
            MediaItem(
                kind = MediaKind.STICKER,
                fileId = sticker.sticker.id,
                previewFileId = sticker.thumbnail?.file?.id ?: sticker.sticker.id,
                width = sticker.width,
                height = sticker.height,
                name = "sticker",
                mimeType = when (sticker.format::class.simpleName) {
                    "StickerFormatTgs" -> "application/x-tgsticker"
                    "StickerFormatWebm" -> "video/webm"
                    else -> "image/webp"
                },
                size = sizeOf(sticker.sticker),
                miniThumb = null,
                stickerSetId = sticker.setId,
            )
        }
        is MessagePaidMedia -> when (val first = media.orEmpty().filterNotNull().firstOrNull()) {
            // Уже открытое платное медиа показываем как обычное фото/видео.
            is PaidMediaPhoto -> {
                val sizes = first.photo.sizes.orEmpty().filterNotNull()
                val full = sizes.maxByOrNull { it.width.toLong() * it.height }
                val preview = full?.let { quarterPreview(sizes, it) }
                if (full == null) null else {
                    track(full.photo)
                    track(preview?.photo)
                    MediaItem(
                        kind = MediaKind.PHOTO,
                        fileId = full.photo.id,
                        previewFileId = preview?.photo?.id,
                        width = full.width,
                        height = full.height,
                        name = "",
                        mimeType = "image/jpeg",
                        size = sizeOf(full.photo),
                        miniThumb = first.photo.minithumbnail?.data,
                        paidStars = starCount,
                    )
                }
            }
            is PaidMediaVideo -> {
                track(first.video.video)
                track(first.video.thumbnail?.file)
                MediaItem(
                    kind = MediaKind.VIDEO,
                    fileId = first.video.video.id,
                    previewFileId = first.video.thumbnail?.file?.id,
                    width = first.video.width,
                    height = first.video.height,
                    name = first.video.fileName,
                    mimeType = first.video.mimeType,
                    size = sizeOf(first.video.video),
                    miniThumb = first.video.minithumbnail?.data,
                    paidStars = starCount,
                )
            }
            // Ещё не куплено: от медиа есть только размеры и крошечная заглушка.
            is PaidMediaPreview -> MediaItem(
                kind = if (first.duration > 0) MediaKind.VIDEO else MediaKind.PHOTO,
                fileId = 0,
                previewFileId = null,
                width = first.width,
                height = first.height,
                name = "",
                mimeType = "",
                size = 0L,
                miniThumb = first.minithumbnail?.data,
                duration = first.duration,
                locked = true,
                paidStars = starCount,
            )
            else -> null
        }
        is MessageDocument -> {
            track(document.document)
            MediaItem(
                kind = MediaKind.DOCUMENT,
                fileId = document.document.id,
                previewFileId = null,
                width = 0,
                height = 0,
                name = document.fileName,
                mimeType = document.mimeType,
                size = sizeOf(document.document),
                miniThumb = null,
            )
        }
        is MessageAudio -> audio.toMediaItem()
        is MessageVoiceNote -> {
            track(voiceNote.voice)
            MediaItem(
                kind = MediaKind.VOICE,
                fileId = voiceNote.voice.id,
                previewFileId = null,
                width = 0,
                height = 0,
                name = "",
                mimeType = voiceNote.mimeType,
                size = sizeOf(voiceNote.voice),
                miniThumb = null,
                duration = voiceNote.duration,
                waveform = voiceNote.waveform,
            )
        }
        is MessageVideoNote -> {
            track(videoNote.video)
            track(videoNote.thumbnail?.file)
            MediaItem(
                kind = MediaKind.VIDEO_NOTE,
                fileId = videoNote.video.id,
                previewFileId = videoNote.thumbnail?.file?.id,
                width = videoNote.length,
                height = videoNote.length,
                name = "",
                mimeType = "video/mp4",
                size = sizeOf(videoNote.video),
                miniThumb = videoNote.minithumbnail?.data,
                duration = videoNote.duration,
            )
        }
        else -> null
    }
}

private val ServiceContentNames = setOf(
    "ChatJoinByLink", "ChatJoinByRequest", "ChatAddMembers", "ChatDeleteMember",
    "ChatChangeTitle", "ChatChangePhoto", "ChatDeletePhoto",
    "BasicGroupChatCreate", "SupergroupChatCreate", "PinMessage", "ContactRegistered",
    "ChatSetMessageAutoDeleteTime", "ChatSetTheme", "ChatUpgradeTo", "ChatUpgradeFrom", "ScreenshotTaken",
    "ForumTopicCreated", "ForumTopicEdited", "ForumTopicIsClosedToggled", "ForumTopicIsHiddenToggled",
    "VideoChatScheduled", "VideoChatStarted", "VideoChatEnded", "InviteVideoChatParticipants",
    "ProximityAlertTriggered", "BotWriteAccessAllowed", "WebAppDataSent", "WebAppDataReceived",
    "GameScore", "PaymentSuccessful", "PaymentSuccessfulBot", "PaymentRefunded", "CustomServiceAction",
    "ExpiredPhoto", "ExpiredVideo", "ExpiredVideoNote", "ExpiredVoiceNote", "ChatBoost", "ChatShared", "UsersShared",
    "PaidMessagesRefunded", "PaidMessagePriceChanged", "GiftedStars", "GiftedPremium", "GiftedTon",
    "ChecklistTasksDone", "ChecklistTasksAdded", "DirectMessagePriceChanged", "ChatHasProtectedContentToggled",
    "SuggestProfilePhoto", "ChatOwnerLeft", "ChatOwnerChanged", "ChatBackground", "GiveawayCreated",
    "GiveawayPrizeStars", "UpgradedGift", "RefundedUpgradedGift",
    "SuggestedPostApprovalFailed", "SuggestedPostApproved", "SuggestedPostDeclined", "SuggestedPostPaid", "SuggestedPostRefunded",
)