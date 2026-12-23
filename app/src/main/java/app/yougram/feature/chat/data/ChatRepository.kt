package app.yougram.feature.chat.data

import app.yougram.core.i18n.tr
import android.content.Context
import app.yougram.core.di.AppContainer
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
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
import dev.g000sha256.tdl.dto.ChatList
import dev.g000sha256.tdl.dto.ConnectionStateReady
import dev.g000sha256.tdl.dto.UpdateChatDraftMessage
import dev.g000sha256.tdl.dto.UpdateChatFolders
import dev.g000sha256.tdl.dto.UpdateChatLastMessage
import dev.g000sha256.tdl.dto.UpdateChatPosition
import dev.g000sha256.tdl.dto.UpdateNewChat
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.withTimeoutOrNull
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
import dev.g000sha256.tdl.dto.InputMessageVideo
import dev.g000sha256.tdl.dto.InputVideo
import dev.g000sha256.tdl.dto.InputMessageContact
import dev.g000sha256.tdl.dto.InputMessageChecklist
import dev.g000sha256.tdl.dto.InputChecklist
import dev.g000sha256.tdl.dto.InputChecklistTask
import dev.g000sha256.tdl.dto.InputMessageDocument
import dev.g000sha256.tdl.dto.InputMessagePhoto
import dev.g000sha256.tdl.dto.InputMessageReplyTo
import dev.g000sha256.tdl.dto.InputMessageReplyToMessage
import dev.g000sha256.tdl.dto.SearchMessagesFilterUnreadReaction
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
import dev.g000sha256.tdl.dto.SearchMessagesFilterDocument
import dev.g000sha256.tdl.dto.SearchMessagesFilterEmpty
import dev.g000sha256.tdl.dto.SearchMessagesFilterPinned
import dev.g000sha256.tdl.dto.SearchMessagesFilterUrl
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
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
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
    val unreadAfter: Long? = null,
    val unreadCount: Int = 0,
    val muted: Boolean = false,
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
    val previewAuthor: PreviewAuthor? = null,
    val avatarFileId: Int? = null,
)

/** Папка с чатами. */
data class ChatFolderItem(val id: Int, val title: String, val icon: String? = null)

enum class SearchKind { Person, Group, Channel, Bot }

/** Чат, контакт или публичный чат в результатах поиска. */
data class SearchChatHit(
    val chatId: Long,
    val title: String,
    /** @username, «Канал» или «Группа»; может быть пустым. */
    val subtitle: String,
    val avatarFileId: Int?,
    val kind: SearchKind = SearchKind.Person,
    val hasApp: Boolean = false,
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
    val previewId: Int? = null,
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
    val spoiler: Boolean = false,
    val ephemeral: Boolean = false,
    val allowSave: Boolean = false,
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
data class MiniAppLaunch(val launchId: Long, val url: String) {
    override fun toString(): String = "[redacted]"
}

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
data class ReplyRef(val chatId: Long, val messageId: Long, val quote: MessageQuote? = null)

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
    val recentSenders: List<Long> = emptyList(),
    val canListSenders: Boolean = false,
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
enum class DeliveryState { Sending, Failed, Sent }

data class MessageArrival(val key: Long, val atNanos: Long) {
    fun isRecent(now: Long): Boolean = now - atNanos in 0L..900_000_000L
}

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
    val mentions: List<MentionSpan> = emptyList(),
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
    val delivery: DeliveryState = DeliveryState.Sent,
    val canRetrySend: Boolean = false,
    // Ключ строки переживает смену временного id на серверный. В историю не сохраняется.
    val arrival: MessageArrival? = null,
    val formats: List<MessageFormat> = emptyList(),
    val channelPost: Boolean = false,
) {
    override fun toString(): String = "[redacted]"

    /** Ключ автора: id пользователя (>0) или id чата (<0). */
    val senderKey: Long? get() = senderUserId ?: senderChatId
}

/** Подробности розыгрыша для окна: строки статуса и имена победителей. */
data class GiveawayChannel(val id: Long, val title: String, val canJoin: Boolean)
data class GiveawayDetails(
    val lines: List<String>,
    val winners: List<String>,
    val channels: List<GiveawayChannel> = emptyList(),
)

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
    val giftSticker: StickerItem? = null,
    val giftBackdrop: GiftBackdrop? = null,
) {
    override fun toString(): String = "[redacted]"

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
) {
    override fun toString(): String = "[redacted]"
}

/** Цвета TDLib в RGB. Отдельный файл символа есть только у коллекционных подарков. */
data class GiftBackdrop(
    val center: Int,
    val edge: Int,
    val text: Int,
    val symbolColor: Int? = null,
    val symbol: StickerItem? = null,
)

data class GiftAttribute(val name: String, val perMille: Int?)
data class GiftTraits(val model: GiftAttribute, val backdrop: GiftAttribute, val symbol: GiftAttribute)

data class ProfileGift(
    val id: String,
    /** Название: у улучшенного подарка — имя, у обычного — пусто. */
    val title: String,
    /** Номер улучшенного подарка (0 — обычный). */
    val number: Int,
    /** Тираж улучшенного подарка (0 — неизвестен). */
    val totalCount: Int,
    val sticker: StickerItem,
    val backdrop: GiftBackdrop?,
    val starCount: Long,
    val pinned: Boolean,
    val date: Int,
    val text: String,
    val isUpgraded: Boolean,
    val traits: GiftTraits? = null,
)

/** Итог записи метки Yougram в «О себе»: [TooLong] — метка не помещается, [Failed] — временная ошибка (сеть, TDLib не готов). */
enum class BadgeSync { Ok, TooLong, Failed }

/** Подарки профиля: [total] — сколько их всего, [items] — загруженная часть. */
data class ProfileGifts(val total: Int, val items: List<ProfileGift>, val next: String = "")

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
) {
    override fun toString(): String = "[redacted]"
}

/** Контакт для UI. Аватарка берётся по [avatarFileId] через [ChatRepository.fileState]. */
data class ContactItem(
    val id: Long,
    val name: String,
    val statusText: String,
    val online: Boolean,
    val avatarFileId: Int?,
) {
    override fun toString(): String = "[redacted]"
}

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
) {
    override fun toString(): String = "[redacted]"
}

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
    val userId: Long? = null,
)

/** Страница истории звонков; пустой [nextOffset] — больше страниц нет. */
data class CallPage(val items: List<CallItem>, val nextOffset: String)

/** Сообщения удалены: [keptIds] сохранены в архиве шпиона, [removedIds] нужно убрать из списка. */
data class DeleteEvent(val chatId: Long, val keptIds: Set<Long>, val removedIds: Set<Long>)

/** Содержимое сообщения изменилось; [oldText] не null, если прежний текст добавлен в историю правок. */
/** TDLib заменила локальное сообщение после отправки или ошибки. */
data class SendResultEvent(
    val chatId: Long, val oldMessageId: Long, val message: MessageItem, val error: String? = null,
)

/** Сообщение закреплено или откреплено в чате. */
data class PinEvent(val chatId: Long, val messageId: Long, val isPinned: Boolean)

/** Закреплённое сообщение для панели над чатом: краткий текст (или тип медиа). */
data class PinnedItem(val id: Long, val text: String)

/** Упоминание пользователя без публичного имени. Смещения в UTF-16. */
data class MentionSpan(val offset: Int, val length: Int, val userId: Long)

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
    val mentions: List<MentionSpan> = emptyList(),
    val location: LocationItem? = null,
    val formats: List<MessageFormat> = emptyList(),
)

/** Собеседник прочитал исходящие сообщения до [lastMessageId] включительно. */
data class ReadEvent(val chatId: Long, val lastMessageId: Long, val at: Int)

/** Действие собеседника в чате; [label] == null — действие закончилось. */
data class TypingEvent(val chatId: Long, val userId: Long, val label: String?)

/** Данные архива шпиона для открытого чата. */
data class SpySnapshot(
    val deleted: List<MessageItem> = emptyList(),
    val edits: Map<Long, List<EditRecord>> = emptyMap(),
    val readAt: Map<Long, Int> = emptyMap(),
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
    internal val actions by lazy { TelegramActions(client) }

    internal suspend fun sendInline(chatId: Long, hit: InlineHit, reply: ReplyRef?) {
        client.sendInlineQueryResultMessage(chatId, topicParam(chatId), resolveReply(chatId, reply),
            null, hit.queryId, hit.id, false).getOrThrow()
    }
    internal val folderManager by lazy { ChatFolders(client) }

    /** Локальное прочтение для режима призрака (на сервер не отправляется). */
    private val ghostRead = GhostReadStore(context)

    /** Голосовые чаты групп и каналов (без звука, см. [app.yougram.feature.calls.data.GroupCallRepository]). */
    val groupCalls: app.yougram.feature.calls.data.GroupCallRepository by lazy { app.yougram.feature.calls.data.GroupCallRepository(client) }

    private data class ChatMeta(val isBot: Boolean, val isChannel: Boolean)
    private data class PendingSave(val chatId: Long, val name: String)

    private val metaCache = ConcurrentHashMap<Long, ChatMeta>()
    private val kindCache = ConcurrentHashMap<Long, ChatKind>()

    /** Сообщения, которые пользователь удаляет сам: шпион не должен оставлять их как «удалённые». */
    private val pendingMessages = MessageIds()
    private val senderCache = ConcurrentHashMap<Long, SenderInfo>()
    private val pendingSaves = ConcurrentHashMap<Int, PendingSave>()

    private val _deletions = MutableSharedFlow<DeleteEvent>(extraBufferCapacity = 64)
    val deletions: SharedFlow<DeleteEvent> = _deletions.asSharedFlow()

    private val _sendResults = MutableSharedFlow<SendResultEvent>(extraBufferCapacity = 64)
    val sendResults: SharedFlow<SendResultEvent> = _sendResults.asSharedFlow()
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
    suspend fun syncOwnBadge(userId: Long, enabled: Boolean): BadgeSync {
        val banner = settings.banner.value
        val badgeStyle = settings.badgeStyle.value
        val me = client.getMe().getOrThrow()
        if (me.id != userId) return BadgeSync.Failed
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
        val positions: ChatPositions,
        val group: Boolean,
        val channel: Boolean,
        val secret: Boolean,
        val avatarFileId: Int? = null,
        val avatarPath: String? = null,
        val muted: Boolean = false,
        val lastReadOutboxId: Long = 0L,
    ) {
        val item = ChatItem(
            id = id,
            title = title,
            lastMessage = if (secret) tr("Секретный чат") else lastMessage?.summary.orEmpty(),
            previewAuthor = lastMessage?.previewAuthor(group, channel),
            lastMessageDate = lastMessage?.date ?: 0,
            unreadCount = unreadCount,
            order = positions.main,
            avatarPath = avatarPath,
            avatarFileId = avatarFileId,
            folderOrders = positions.folders,
            archiveOrder = positions.archive,
            muted = muted,
            pinnedLists = positions.pinned,
            lastOutgoing = lastMessage?.isOutgoing == true,
            lastRead = lastMessage?.let { it.isOutgoing && it.id <= lastReadOutboxId } == true,
        )
    }

    /** Аватарки чатов, которые известны, но ещё не скачаны: качаем, только когда UI их запросил (чат показан). */
    private val avatarFiles = ConcurrentHashMap.newKeySet<Int>()
    private val lazyAvatars = java.util.Collections.newSetFromMap(java.util.concurrent.ConcurrentHashMap<Int, Boolean>())

    private val chatStates = MutableStateFlow<Map<Long, ChatState>>(emptyMap())

    /** Состояния всех файлов, которые встречались в сообщениях: fileId -> состояние. */
    private val fileStates = FileStates()

    private val _chats = MutableStateFlow<List<ChatItem>>(emptyList())
    val chats: StateFlow<List<ChatItem>> = _chats.asStateFlow()

    internal val hiddenChats = app.yougram.feature.extras.HiddenChatsStore(context, telegram.accountDirName)
    val hiddenIds = hiddenChats.ids
    private val _listChats = MutableStateFlow<List<ChatItem>>(emptyList())
    val listChats = _listChats.asStateFlow()

    private val _archivedChats = MutableStateFlow<List<ChatItem>>(emptyList())
    val archivedChats: StateFlow<List<ChatItem>> = _archivedChats.asStateFlow()

    private val _folders = MutableStateFlow<List<ChatFolderItem>>(emptyList())
    val folders: StateFlow<List<ChatFolderItem>> = _folders.asStateFlow()

    private val _newMessages = MutableSharedFlow<MessageItem>(extraBufferCapacity = 64)
    val newMessages: SharedFlow<MessageItem> = _newMessages.asSharedFlow()

    val connectionReady = client.connectionStateUpdates.filter { it.state is ConnectionStateReady }

    // Keep this path non-suspending: waiting for getMe here used to lose position updates.
    private fun dev.g000sha256.tdl.dto.Chat.snapshot(): ChatState {
        val chat = this
        val kind = chat.type
        val avatar = chat.photo?.small
        val avatarDone = avatar?.local?.isDownloadingCompleted == true
        if (avatar != null && !avatarDone) { lazyAvatars.add(avatar.id); avatarFiles.add(avatar.id) }
        return ChatState(
            id = chat.id,
            title = chat.displayTitle(),
            lastMessage = chat.lastMessage?.toItem(),
            unreadCount = chat.unreadCount,
            positions = ChatPositions.from(chat.positions),
            group = kind is ChatTypeBasicGroup || (kind is ChatTypeSupergroup && !kind.isChannel),
            channel = kind is ChatTypeSupergroup && kind.isChannel,
            secret = kind is ChatTypeSecret,
            avatarFileId = avatar?.id,
            avatarPath = if (avatarDone) avatar?.local?.path?.takeIf { it.isNotEmpty() } else null,
            muted = chat.notificationSettings.muteFor > 0,
            lastReadOutboxId = chat.lastReadOutboxMessageId,
        )
    }

    // Unknown chats are excluded from optional archives and plugin callbacks as well.
    internal fun ordinary(id: Long) = chatStates.value[id]?.secret == false

    private fun changeChat(id: Long, transform: (ChatState) -> ChatState) {
        chatStates.update { states ->
            val current = states[id] ?: return@update states
            val next = transform(current)
            if (next == current) states else states + (id to next)
        }
    }

    /** Reconcile missed updates, including chats already cached by search with no order. */
    private suspend fun syncKnownChats(list: ChatList, limit: Int) = withContext(Dispatchers.Default) {
        val ids = withTimeoutOrNull(6_000) { client.getChats(chatList = list, limit = limit).getOrThrow().chatIds }
            ?: throw IllegalStateException(tr("Не удалось загрузить список чатов"))
        // A preloaded list can span several pages when we subscribe after an account switch.
        // Fetch missing snapshots in small batches and publish once per batch.
        var unresolved = false
        val missing = ids.withIndex().filter { (chatStates.value[it.value]?.positions?.orderIn(list) ?: 0L) <= 0L }
        for (batch in missing.chunked(8)) {
            val rows = batch.map { (index, id) ->
                async {
                    val before = chatStates.value[id]
                    val chat = (client.getChat(chatId = id) as? TdlResult.Success)?.result
                        ?: return@async null
                    val snapshot = chat.snapshot()
                    val archived = chat.chatLists.any { it is ChatListArchive }
                    val merge: (ChatState?) -> ChatState? = { now ->
                        if (now == null && before != null) null else {
                            val positions = (now?.positions ?: ChatPositions()).recovered(
                                before?.positions, snapshot.positions, list, index, archived,
                            )
                            (now ?: snapshot).copy(positions = positions)
                        }
                    }
                    id to merge
                }
            }.awaitAll()
            if (rows.any { it == null }) unresolved = true
            chatStates.update { current ->
                val changes = rows.filterNotNull().mapNotNull { (id, merge) ->
                    merge(current[id])?.let { id to it }
                }
                current + changes
            }
        }
        // A partial success is not end-of-list. Keep visible chats and let the loader retry.
        if (unresolved) throw IllegalStateException(tr("Не удалось загрузить список чатов"))
        ids.size
    }

    private val _activeReactions = MutableStateFlow(DefaultReactions)
    val activeReactions = _activeReactions.asStateFlow()

    fun start() {
        // Single ordered subscription: newChat must precede its position, last message and draft.
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            client.allUpdates.collect { update ->
                when (update) {
                    is UpdateNewChat -> {
                        val chat = update.chat.snapshot()
                        chatStates.update { map ->
                            val old = map[chat.id]
                            when {
                                old == null -> map + (chat.id to chat)
                                old.positions == ChatPositions() && chat.positions != ChatPositions() ->
                                    map + (chat.id to chat)
                                else -> map
                            }
                        }
                    }
                    is UpdateChatPosition -> changeChat(update.chatId) {
                        it.copy(positions = it.positions.changed(update.position))
                    }
                    is UpdateChatLastMessage -> {
                        val last = update.lastMessage?.toItem()
                        val positions = ChatPositions.from(update.positions)
                        changeChat(update.chatId) { it.copy(lastMessage = last, positions = positions) }
                    }
                    is UpdateChatDraftMessage -> {
                        val positions = ChatPositions.from(update.positions)
                        changeChat(update.chatId) { it.copy(positions = positions) }
                    }
                    is UpdateChatFolders -> {
                        actions.mainPosition = update.mainChatListPosition
                        _folders.value = update.chatFolders.orEmpty().filterNotNull().map {
                            ChatFolderItem(id = it.id, title = it.name.text.text, icon = it.icon?.name)
                        }
                    }
                    is dev.g000sha256.tdl.dto.UpdateEmojiChatThemes -> actions.themes.value = update.chatThemes.toList()
                    is dev.g000sha256.tdl.dto.UpdateSecretChat -> actions.secretChanged(update.secretChat)
                    else -> Unit
                }
            }
        }
        scope.launch(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) {
            client.activeEmojiReactionsUpdates.collect { update ->
                _activeReactions.value = update.emojis.filter { it.isNotBlank() }.distinctBy { reactionKey(it) }
            }
        }
        // Один потребитель сохраняет порядок. Пока сортируем, StateFlow оставляет только свежий снимок.
        scope.launch(Dispatchers.Default) {
            kotlinx.coroutines.flow.combine(chatStates, ghostRead.marks) { states, marks ->
                states to marks
            }.collect { (states, marks) ->
                val main = ArrayList<ChatItem>()
                val archive = ArrayList<ChatItem>()
                val folderOnly = ArrayList<ChatItem>()
                for (chat in states.values) {
                    val unread = shownUnread(chat, marks[chat.id])
                    val item = if (unread == chat.unreadCount) chat.item else chat.item.copy(unreadCount = unread)
                    if (item.order != 0L) main.add(item)
                    else if (item.folderOrders.values.any { it != 0L }) folderOnly.add(item)
                    if (item.archiveOrder != 0L) archive.add(item)
                }
                main.sortWith(compareByDescending<ChatItem> { it.order }.thenByDescending { it.id })
                archive.sortByDescending { it.archiveOrder }
                _chats.value = main
                _listChats.value = if (folderOnly.isEmpty()) main else main + folderOnly
                _archivedChats.value = archive
                delay(16)
            }
        }
        scope.launch {
            client.savedMessagesTopicUpdates.collect { update ->
                savedTopicRaw[update.topic.id] = update.topic
                _savedTopicsVersion.value++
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
                if (avatar != null && !avatarDone) { lazyAvatars.add(avatar.id); avatarFiles.add(avatar.id) }
            }
        }
        scope.launch {
            // Любое обновление файла: сначала запоминаем состояние (для медиа), затем обрабатываем аватарки.
            client.fileUpdates.collect { update ->
                val file = update.file
                track(file, authoritative = true)
                plugins?.onFileUpdate(
                    file.local.path, file.remote.uploadedSize.toLong(),
                    maxOf(file.size.toLong(), file.expectedSize.toLong()),
                    file.remote.isUploadingActive, file.remote.isUploadingCompleted,
                )
                if (!file.local.isDownloadingCompleted) return@collect
                storageChanges.trySend(Unit)
                val path = file.local.path.takeIf { it.isNotEmpty() } ?: return@collect
                if (file.remote.isUploadingCompleted && !file.remote.isUploadingActive &&
                    path.startsWith(context.cacheDir.path + "/")
                ) {
                    scope.launch(Dispatchers.IO) { runCatching { outgoingCache.markUploaded(path) } }
                }
                pendingSaves.remove(file.id)?.let { copyAttachment(path, it) }
                if (!avatarFiles.remove(file.id)) return@collect
                lazyAvatars.remove(file.id)
                chatStates.update { map ->
                    if (map.values.none { it.avatarFileId == file.id && it.avatarPath != path }) return@update map
                    map.mapValues { (_, state) ->
                        if (state.avatarFileId == file.id) state.copy(avatarPath = path) else state
                    }
                }
            }
        }
        scope.launch {
            client.chatNotificationSettingsUpdates.collect { update ->
                chatStates.update { map ->
                    val state = map[update.chatId] ?: return@update map
                    map + (update.chatId to state.copy(muted = update.notificationSettings.muteFor > 0))
                }
            }
        }
        scope.launch {
            client.chatReadInboxUpdates.collect { update ->
                ghostRead.onServerUnread(update.chatId, update.unreadCount)
                chatStates.update { map ->
                    val state = map[update.chatId] ?: return@update map
                    map + (update.chatId to state.copy(unreadCount = update.unreadCount))
                }
            }
        }
        scope.launch {
            client.newMessageUpdates.collect { update ->
                val item = update.message.toItem()
                _newMessages.emit(item)
                if (!ordinary(item.chatId)) return@collect
                plugins?.emitMessageReceived(PluginMessage.from(item, update.message.content))
                onSpyMessage(item)
            }
        }
        scope.launch {
            client.messageInteractionInfoUpdates.collect { update ->
                _reactionEvents.emit(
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
                pendingMessages.sent(update.message.chatId, update.oldMessageId, update.message.id)
                val message = update.message.toItem()
                _sendResults.emit(SendResultEvent(message.chatId, update.oldMessageId, message))
                if (ordinary(message.chatId)) plugins?.emitMessageSent(PluginMessage.from(message, update.message.content), update.oldMessageId)
            }
        }
        scope.launch {
            client.messageSendFailedUpdates.collect { update ->
                val failed = update.message.sendingState as? dev.g000sha256.tdl.dto.MessageSendingStateFailed
                val message = update.message.toItem().copy(delivery = DeliveryState.Failed)
                _sendResults.emit(
                    SendResultEvent(message.chatId, update.oldMessageId, message, failed?.failureHint() ?: tr("Не удалось отправить сообщение")),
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
                val own = ids.filter { pendingMessages.finishDelete(update.chatId, it) }.toSet()
                val rest = ids.filterNot { it in own }
                val kept = if (ordinary(update.chatId) && settings.spyPrefs.value.saveDeleted && rest.isNotEmpty()) {
                    archiveIo(emptySet()) { spy.markDeleted(update.chatId, rest, now()) }
                } else emptySet()
                _deletions.tryEmit(DeleteEvent(update.chatId, kept, ids.toSet() - kept))
                if (ordinary(update.chatId)) plugins?.emitMessageDeleted(update.chatId, ids)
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
                val prefs = settings.spyPrefs.value
                val old = if (ordinary(update.chatId) && (prefs.saveEdits || prefs.saveDeleted)) archiveIo(null) {
                    spy.recordEdit(update.chatId, update.messageId, text, summary, at, prefs.saveEdits)
                } else null
                _contentUpdates.tryEmit(
                    ContentEvent(
                        update.chatId, update.messageId, text, media, summary, old, at,
                        (content as? MessagePoll)?.poll?.toItem(),
                        emojisOf(content), linksOf(content), mentionsOf(content),
                        location = locationItem,
                        formats = formattedOf(content).messageFormats(),
                    ),
                )
                if (ordinary(update.chatId)) plugins?.events?.emit("message_edited", linkedMapOf(
                    "chat_id" to update.chatId,
                    "message_id" to update.messageId,
                    "text" to text,
                    "type" to content.javaClass.simpleName.removePrefix("Message"),
                    "content" to app.yougram.plugin.TdObjectMapper.toMap(content),
                    "media" to media?.let { m -> linkedMapOf("kind" to m.kind.name, "file_id" to m.fileId, "preview_file_id" to m.previewFileId, "width" to m.width, "height" to m.height, "name" to m.name, "mime_type" to m.mimeType, "size" to m.size, "duration" to m.duration) },
                ))
            }
        }
        // Archive I/O must not delay the next receipt. Preserve write order independently.
        val archiveReads = kotlinx.coroutines.channels.Channel<ReadEvent>(128)
        scope.launch(Dispatchers.IO) {
            for (event in archiveReads) archiveIo(Unit) { spy.markRead(event.chatId, event.lastMessageId, event.at) }
        }
        scope.launch {
            connectionReady.collect {
                val visible = openMutex.withLock { visibleChats.keys.toList() }
                for (id in visible) {
                    val last = getLastReadOutboxMessageId(id)
                    if (last > 0) _readEvents.emit(ReadEvent(id, last, 0))
                }
            }
        }
        scope.launch {
            client.chatReadOutboxUpdates.collect { update ->
                chatStates.update { map ->
                    val state = map[update.chatId] ?: return@update map
                    if (state.lastReadOutboxId >= update.lastReadOutboxMessageId) return@update map
                    map + (update.chatId to state.copy(lastReadOutboxId = update.lastReadOutboxMessageId))
                }
                val at = if (settings.spyPrefs.value.saveReadDate) now() else 0
                val event = ReadEvent(update.chatId, update.lastReadOutboxMessageId, at)
                _readEvents.emit(event)
                if (at > 0 && ordinary(update.chatId)) archiveReads.send(event)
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
                    is UserStatusOnline -> archiveIo(Unit) { spy.setLastSeen(update.userId, now()) }
                    is UserStatusOffline -> archiveIo(Unit) { spy.setLastSeen(update.userId, status.wasOnline) }
                    else -> Unit
                }
            }
        }
    }

    suspend fun bindArchive(): Long {
        val userId = _ownUserId.value.takeIf { it > 0L } ?: client.getMe().getOrThrow().id
        spy.bind(userId)
        if (_ownUserId.value != userId) {
            _ownUserId.value = userId
            changeChat(userId) { it.copy(title = tr("Заметки")) }
        }
        return userId
    }

    /** Сбой необязательного локального архива не должен останавливать получение сообщений. */
    private suspend fun <T> archiveIo(fallback: T, block: () -> T): T = try {
        bindArchive()
        io(block)
    } catch (e: kotlinx.coroutines.CancellationException) {
        throw e
    } catch (_: Exception) {
        fallback
    }

    /** Реакция шпиона на новое сообщение: архив, «последний онлайн», сохранение вложений. */
    private suspend fun onSpyMessage(item: MessageItem) {
        val p = settings.spyPrefs.value
        val sender = item.senderUserId
        if (p.saveLastOnline && !item.isOutgoing && sender != null) {
            archiveIo(Unit) { spy.setLastSeen(sender, item.date) }
        }
        archive(listOf(item))
        maybeSaveAttachment(item)
    }

    private suspend fun archive(items: List<MessageItem>) {
        val p = settings.spyPrefs.value
        if (items.isEmpty() || !(p.saveDeleted || p.saveEdits || p.saveReadDate)) return
        if (!p.saveInBots && chatMeta(items.first().chatId).isBot) return
        archiveIo(Unit) { spy.upsert(items) }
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

    data class MentionCandidate(val userId: Long, val name: String, val username: String?, val avatarFileId: Int?)

    /** Для @ в начале сообщения сначала предлагаем часто используемых инлайн-ботов.
     * Черновик ботам не передаётся, личные чаты для найденных контактов не создаются. */
    suspend fun searchMentions(chatId: Long, query: String, atStart: Boolean): List<MentionCandidate> = coroutineScope {
        val type = (client.getChat(chatId = chatId) as? TdlResult.Success)?.result?.type
        val group = type is ChatTypeBasicGroup || (type is ChatTypeSupergroup && !type.isChannel)
        val members = async {
            if (!group) return@async emptyList<Long>()
            val response = client.searchChatMembers(
                chatId = chatId, query = query, limit = 20,
                filter = dev.g000sha256.tdl.dto.ChatMembersFilterMention(topicParam(chatId)),
            )
            (response as? TdlResult.Success)?.result?.members.orEmpty().mapNotNull {
                (it.memberId as? MessageSenderUser)?.userId
            }
        }
        val bots = async {
            if (!atStart) return@async emptyList<Long>()
            val top = client.getTopChats(dev.g000sha256.tdl.dto.TopChatCategoryInlineBots(), 8)
            (top as? TdlResult.Success)?.result?.chatIds?.toList().orEmpty()
        }
        val contacts = async {
            if (query.isBlank()) return@async emptyList<Long>()
            val results = client.searchContacts(query = query, limit = 16)
            (results as? TdlResult.Success)?.result?.userIds?.toList().orEmpty()
        }
        val recent = async {
            if (query.isEmpty()) {
                chats.value.asSequence().filter { it.id > 0 && it.id !in hiddenIds.value }
                    .map { it.id }.take(12).toList()
            } else {
                val results = client.searchChats(query = query, typeFilter = null, limit = 16)
                (results as? TdlResult.Success)?.result?.chatIds?.toList().orEmpty()
            }
        }
        val memberIds = members.await()
        val contactIds = contacts.await()
        val botIds = bots.await()
        val localIds = recent.await().filter { it > 0 && it !in hiddenIds.value }
        // В личном чате TDLib chat_id совпадает с user_id.
        val ids = (botIds + memberIds + contactIds + localIds).distinct()
            .filter { it > 0 && it != ownUserId.value && it !in hiddenIds.value }.take(36)
        ids.map { id ->
            async {
                val user = (client.getUser(userId = id) as? TdlResult.Success)?.result ?: return@async null
                if (user.type is dev.g000sha256.tdl.dto.UserTypeDeleted) return@async null
                val names = user.usernames?.activeUsernames.orEmpty()
                val username = names.firstOrNull { it.startsWith(query, ignoreCase = true) } ?: names.firstOrNull()
                val name = "${user.firstName} ${user.lastName}".trim().ifBlank { username.orEmpty() }
                if (name.isBlank() || (username.isNullOrBlank() && id !in memberIds)) return@async null
                if (query.isNotEmpty() && id !in memberIds && id !in contactIds && id !in localIds &&
                    !name.contains(query, ignoreCase = true) && username?.contains(query, ignoreCase = true) != true
                ) return@async null
                val photo = user.profilePhoto?.small
                photo?.let { prepareAvatar(it) }
                MentionCandidate(id, name, username, photo?.id)
            }
        }.awaitAll().filterNotNull().take(24)
    }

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
        val safeName = folder.takeUnless { it == "." || it == ".." } ?: SpyPrefs.DEFAULT_FOLDER
        return File(context.getExternalFilesDir(null) ?: context.filesDir, "attachments/${_ownUserId.value}/$safeName")
    }

    private suspend fun copyAttachment(path: String, save: PendingSave) {
        if (!settings.spyPrefs.value.saveAttachments || _ownUserId.value <= 0L) return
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
    suspend fun spySnapshot(chatId: Long, includeDeleted: Boolean = true): SpySnapshot {
        val prefs = settings.spyPrefs.value
        if (!ordinary(chatId)) return SpySnapshot()
        val showDeleted = includeDeleted && prefs.saveDeleted
        if (!showDeleted && !prefs.saveEdits && !prefs.saveReadDate) return SpySnapshot()
        return archiveIo(SpySnapshot()) {
            val deleted = if (showDeleted) spy.deleted(chatId) else emptyList()
            SpySnapshot(
                deleted = deleted.map {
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
                edits = if (prefs.saveEdits) spy.edits(chatId) else emptyMap(),
                readAt = if (prefs.saveReadDate) spy.readTimes(chatId) else emptyMap(),
            )
        }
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
        val channels = mutableListOf<GiveawayChannel>()
        when (val info = client.getGiveawayInfo(chatId = chatId, messageId = messageId).getOrThrow()) {
            is dev.g000sha256.tdl.dto.GiveawayInfoOngoing -> {
                lines += tr("Создан: {0}", formatGiveawayDate(info.creationDate))
                lines += if (info.isEnded) tr("Время вышло, победители выбираются") else tr("Розыгрыш идёт")
                lines += when (info.status) {
                    is dev.g000sha256.tdl.dto.GiveawayParticipantStatusEligible -> if (!info.isEnded) {
                        val giveaway = client.getMessage(chatId, messageId).getOrThrow().content as? dev.g000sha256.tdl.dto.MessageGiveaway
                        val params = giveaway?.parameters
                        if (params != null) {
                            val ids = (listOf(params.boostedChatId) + params.additionalChatIds.toList()).distinct()
                            for (id in ids) {
                                val chat = client.getChat(id).okOrNull() ?: continue
                                val status = when (val type = chat.type) {
                                    is ChatTypeSupergroup -> client.getSupergroup(type.supergroupId).okOrNull()?.status
                                    is ChatTypeBasicGroup -> client.getBasicGroup(type.basicGroupId).okOrNull()?.status
                                    else -> continue
                                }
                                channels.add(GiveawayChannel(id, chat.title, isNotMember(status)))
                            }
                            if (params.onlyNewMembers) lines += tr("Только для новых подписчиков")
                            if (params.countryCodes.isNotEmpty()) lines += tr("Страны: {0}", params.countryCodes.joinToString())
                        }
                        if (channels.isEmpty()) tr("Не удалось получить условия подписки")
                        else tr("Для участия нужна подписка на все указанные каналы")
                    } else tr("Приём участников завершён")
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
        return GiveawayDetails(lines, winners, channels)
    }

    suspend fun userName(userId: Long): String = runCatching {
        client.getUser(userId = userId).getOrThrow().let { "${it.firstName} ${it.lastName}".trim() }
    }.getOrNull().orEmpty().ifEmpty { "ID $userId" }

    /** Запускает фоновую загрузку аватарки; по готовности придёт updateFile. */
    private fun downloadAvatar(fileId: Int) = autoDownload(fileId, priority = 1)

    /** Поток состояния файла (путь, прогресс) для UI. Первая подписка на ещё не скачанную аватарку чата запускает её загрузку. */
    fun fileState(fileId: Int): Flow<FileState> =
        fileStates.observe(fileId)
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
            avatarFiles.add(avatarId)
            downloadAvatar(avatarId)
        }
    }

    // Несколько экранов (например, тема и сам чат) могут смотреть один чат.
    private val openMutex = kotlinx.coroutines.sync.Mutex()
    private val visibleChats = mutableMapOf<Long, Int>()

    fun setChatVisible(chatId: Long, visible: Boolean) {
        scope.launch(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) {
            openMutex.withLock {
                val count = visibleChats[chatId] ?: 0
                if (visible) {
                    if (count == 0) client.openChat(chatId)
                    visibleChats[chatId] = count + 1
                } else if (count > 1) {
                    visibleChats[chatId] = count - 1
                } else if (visibleChats.remove(chatId) != null) {
                    client.closeChat(chatId)
                }
            }
            if (visible) {
                val last = getLastReadOutboxMessageId(chatId)
                if (last > 0) _readEvents.emit(ReadEvent(chatId, last, 0))
            }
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

    private val outgoingCache by lazy { OutgoingCache(context.cacheDir) }
    private val budget = DownloadBudget()
    private var fileBytes = 0L
    private val storageChanges = kotlinx.coroutines.channels.Channel<Unit>(kotlinx.coroutines.channels.Channel.CONFLATED)

    // Вызывать под storageMutex, чтобы сверка и резервирование места были атомарными.
    private suspend fun refreshUsage(force: Boolean): Boolean {
        val nowMs = android.os.SystemClock.elapsedRealtime()
        if (!force && storageCheckedAt != 0L && nowMs - storageCheckedAt < STORAGE_TTL_MS) return true
        val stats = (client.getStorageStatisticsFast() as? TdlResult.Success)?.result ?: return false
        fileBytes = stats.filesSize
        storageBytes = fileBytes + stats.databaseSize + stats.languagePackDatabaseSize + stats.logSize
        storageCheckedAt = nowMs
        budget.refreshed()
        evaluateStorage(storageBytes)
        return true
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

    fun checkStorage() {
        scope.launch { storageMutex.withLock { refreshUsage(force = false) } }
    }

    /** Запускается один раз при готовности аккаунта. Скачивания объединяются в одну проверку. */
    fun startStorageMaintenance() {
        scope.launch {
            settings.dataPrefs.map { it.cacheLimitBytes to it.cacheTtlDays }
                .distinctUntilChanged().collect { storageChanges.trySend(Unit) }
        }
        scope.launch(Dispatchers.IO) {
            var nextCopies = 0L
            var nextTrim = 0L
            var nextExpiry = 0L
            var previous: Pair<Long, Int>? = null
            while (true) {
                withTimeoutOrNull(15 * 60_000L) { storageChanges.receive() }
                val prefs = settings.dataPrefs.value
                val policy = prefs.cacheLimitBytes to prefs.cacheTtlDays
                val changed = previous != policy
                val nowMs = android.os.SystemClock.elapsedRealtime()
                try {
                    if (changed || nowMs >= nextCopies) {
                        runCatching { outgoingCache.expire(System.currentTimeMillis(),
                            policy.first.takeIf { it > 0 }?.div(8)?.coerceAtMost(256L shl 20) ?: (256L shl 20)) }
                        nextCopies = nowMs + 10 * 60_000L
                    }
                    val files = storageMutex.withLock {
                        if (refreshUsage(force = true)) fileBytes else null
                    }
                    val target = files?.let { trimTarget(it, policy.first) }
                    val expired = policy.second > 0 && (changed || nowMs >= nextExpiry)
                    if (expired || (target != null && (changed || nowMs >= nextTrim))) {
                        // TDLib size имеет тип int53. Без ограничения размера оставляем только срок.
                        storageOpMutex.withLock {
                            client.optimizeStorage(
                                size = target ?: ((1L shl 52) - 1),
                                ttl = if (policy.second > 0) policy.second * 86400 else Int.MAX_VALUE,
                                count = Int.MAX_VALUE,
                                immunityDelay = 600,
                                fileTypes = CacheCategory.entries.flatMap { it.fileTypes() }.toTypedArray(),
                                chatIds = longArrayOf(), excludeChatIds = longArrayOf(),
                                returnDeletedFileStatistics = false, chatLimit = 0,
                            ).getOrThrow()
                        }
                        nextTrim = nowMs + 5 * 60_000L
                        nextExpiry = nowMs + 6 * 60 * 60_000L
                        afterCleanup()
                    }
                    previous = policy
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (_: Exception) {
                    android.util.Log.w("YougramCache", "Storage check deferred")
                }
                delay(STORAGE_TTL_MS)
            }
        }
    }

    private suspend fun afterCleanup() {
        withContext(Dispatchers.IO) {
            fileStates.forgetMissing()
            val missing = chatStates.value.values.mapNotNull { it.avatarPath }
                .filterNot { java.io.File(it).isFile }.toHashSet()
            if (missing.isNotEmpty()) chatStates.update { chats ->
                chats.mapValues { (_, chat) ->
                    if (chat.avatarPath in missing) chat.copy(avatarPath = null) else chat
                }
            }
        }
        storageMutex.withLock {
            _storageAlert.value = null
            warnShown = false
            capShown = false
            storageCheckedAt = 0L
            refreshUsage(force = true)
        }
    }

    private fun networkAllowsDownloads(): Boolean {
        val prefs = settings.dataPrefs.value
        if (prefs.autoWifi && prefs.autoMobile && prefs.autoRoaming) return true
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return false
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
        return prefs.allowsDownloads(
            wifi = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET),
            roaming = !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_ROAMING),
        )
    }

    /** Автозагрузка резервирует место до начала передачи. Ручная загрузка идёт через download. */
    fun autoDownload(fileId: Int, priority: Int = 8, size: Long = 0L) {
        if (fileId <= 0 || size > MAX_AUTO_BYTES) return
        scope.launch(Dispatchers.IO) { loadAutomaticFile(fileId, priority) }
    }

    private val downloadSlots = Semaphore(8)

    internal suspend fun loadAutomaticFile(fileId: Int, priority: Int): String? =
        downloadSlots.withPermit {
            val state = fileStates.observe(fileId).value
            state.path?.let { return@withPermit it }
            if (state.active || !networkAllowsDownloads()) return@withPermit null
            val file = (client.getFile(fileId) as? TdlResult.Success)?.result ?: return@withPermit null
            track(file)
            if (file.local.isDownloadingCompleted) return@withPermit file.local.path.takeIf { it.isNotBlank() }
            if (file.local.isDownloadingActive) return@withPermit null
            val bytes = file.size.takeIf { it > 0 } ?: MAX_AUTO_BYTES
            if (bytes > MAX_AUTO_BYTES || file.expectedSize > MAX_AUTO_BYTES) return@withPermit null
            val accepted = storageMutex.withLock {
                val prefs = settings.dataPrefs.value
                refreshUsage(force = false) && budget.reserve(
                    fileId, bytes, fileBytes, storageBytes, prefs.cacheLimitBytes, prefs.autoDownloadCapBytes,
                )
            }
            if (!accepted) return@withPermit null
            var received = 0L
            try {
                val result = client.downloadFile(
                    fileId = fileId, priority = priority, offset = 0L, limit = bytes, synchronous = true,
                )
                if (result is TdlResult.Success) {
                    received = result.result.local.downloadedSize
                    track(result.result)
                    result.result.local.path.takeIf { result.result.local.isDownloadingCompleted && it.isNotBlank() }
                } else null
            } finally {
                withContext(kotlinx.coroutines.NonCancellable) {
                    storageMutex.withLock { budget.finish(fileId, received) }
                    storageChanges.trySend(Unit)
                }
            }
        }

    /**
     * Удаляет кэшированные файлы (медиа можно скачать заново) и пересчитывает занятую память.
     * Возвращает, сколько байт освобождено (по статистике TDLib, не меньше 0).
     */
    suspend fun clearCache(categories: Set<CacheCategory> = CacheCategory.entries.toSet()): Long {
        if (categories.isEmpty()) return 0L
        // Файлы отправки, записи, сеанс и база чатов не относятся к кэшу Telegram.
        val before = client.getStorageStatisticsFast().getOrThrow().filesSize
        val types = categories.flatMap { it.fileTypes() }.toTypedArray()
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
        afterCleanup()
        val after = client.getStorageStatisticsFast().getOrThrow().filesSize
        return (before - after).coerceAtLeast(0L)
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
    private fun track(file: TdFile?, authoritative: Boolean = false) {
        if (file == null) return
        val new = FileState(
            path = if (file.local.isDownloadingCompleted) file.local.path.takeIf { it.isNotEmpty() } else null,
            downloaded = file.local.downloadedSize,
            total = sizeOf(file),
            active = file.local.isDownloadingActive,
            uploaded = file.remote.uploadedSize,
            uploading = file.remote.isUploadingActive,
        )
        fileStates.record(file.id, new, authoritative)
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
        val known = chatStates.value.values.count { it.positions.orderIn(list) != 0L }
        // Show cached conversations first, even if the network is stalled.
        if (known == 0) withTimeoutOrNull(2_000) {
            try {
                syncKnownChats(list, limit)
            } catch (e: kotlinx.coroutines.CancellationException) { throw e }
            catch (_: Exception) { /* Network page below can still succeed. */ }
        }
        val result = withTimeoutOrNull(6_000) { client.loadChats(chatList = list, limit = limit) }
        // A slow next page must not prevent us from showing chats already in the TDLib database.
        val requested = maxOf(known, chatStates.value.values.count { it.positions.orderIn(list) != 0L }) + limit
        val received = syncKnownChats(list, requested)
        if (result == null) throw IllegalStateException(tr("Не удалось загрузить список чатов"))
        if (result is TdlResult.Failure && result.code != 404) throw TelegramException(result.code, result.message)
        // After a missed initial batch, even 404 can leave more cached rows beyond this snapshot.
        return result !is TdlResult.Failure || (received == requested && received > known &&
            chatStates.value.values.count { it.positions.orderIn(list) != 0L } > known)
    }

    internal suspend fun windowAt(chatId: Long, id: Long): List<MessageItem> = withContext(Dispatchers.Default) {
        val window = client.getChatHistory(chatId, id, -24, 60, false).getOrThrow().messages
            .filterNotNull().map { it.toItem() }
        if (window.any { it.id == id }) window else listOf(client.getMessage(chatId, id).getOrThrow().toItem())
    }

    internal suspend fun calendarDays(chatId: Long, before: Long): List<Pair<Long, Int>> =
        client.getChatMessageCalendar(chatId, null, SearchMessagesFilterEmpty(), before).getOrThrow()
            .days.map { it.message.id to it.message.date }

    internal suspend fun deleteDays(chatId: Long, days: IntRange) {
        require(chatId > 0 && !days.isEmpty() && client.getChat(chatId).getOrThrow().type is ChatTypePrivate)
        client.deleteChatMessagesByDate(chatId, days.first, days.last, false).getOrThrow()
    }

    internal suspend fun calendarAnchor(chatId: Long, day: IntRange): Pair<Long, Int>? {
        val result = client.getChatMessageByDate(chatId, day.last)
        if (result is TdlResult.Failure && result.code == 404) return null
        return result.getOrThrow().takeIf { it.date in day }?.let { it.id to it.date }
    }

    suspend fun messageOnDay(chatId: Long, day: IntRange) = calendarAnchor(chatId, day)?.first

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
            unreadAfter = if (chat.unreadCount <= 0) null else if (isChannel) {
                maxOf(chat.lastReadInboxMessageId, ghostRead.marks.value[chatId]?.upTo ?: 0L)
            } else chat.lastReadInboxMessageId,
            unreadCount = chat.unreadCount,
            muted = chat.notificationSettings.muteFor > 0,
        )
    }.getOrElse {
        val known = chatStates.value[chatId]
        ChatInfo(title = known?.title ?: getChatTitle(chatId), isSecret = known?.secret != false,
            canSendMessages = known?.secret == false, isGroup = known?.group == true, isChannel = known?.channel == true)
    }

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
        val user = (chat.type as? ChatTypePrivate)?.let { client.getUser(it.userId).okOrNull() }
        val kind = when (val type = chat.type) {
            is ChatTypeSupergroup -> if (type.isChannel) SearchKind.Channel else SearchKind.Group
            is ChatTypeBasicGroup -> SearchKind.Group
            else -> if (user?.type is UserTypeBot) SearchKind.Bot else SearchKind.Person
        }
        val subtitle = when (val type = chat.type) {
            is ChatTypePrivate -> user?.usernames?.activeUsernames?.firstOrNull()?.let { "@$it" }.orEmpty()
            is ChatTypeSupergroup -> {
                val group = (client.getSupergroup(supergroupId = type.supergroupId) as? TdlResult.Success)?.result
                group?.usernames?.activeUsernames?.firstOrNull()?.let { "@$it" }
                    ?: if (type.isChannel) tr("Канал") else tr("Группа")
            }
            is ChatTypeBasicGroup -> tr("Группа")
            else -> ""
        }
        return SearchChatHit(chatId = chatId, title = chat.displayTitle(), subtitle = subtitle, avatarFileId = avatar?.id, kind = kind,
            hasApp = (user?.type as? UserTypeBot)?.hasMainWebApp == true)
    }

    internal suspend fun frequentChannelsAndBots(): List<SearchChatHit> = coroutineScope {
        val categories = listOf(dev.g000sha256.tdl.dto.TopChatCategoryChannels(), dev.g000sha256.tdl.dto.TopChatCategoryWebAppBots(), dev.g000sha256.tdl.dto.TopChatCategoryBots())
        val ids = categories.map { category ->
            async { client.getTopChats(category, 10).okOrNull()?.chatIds?.toList().orEmpty() }
        }.awaitAll().flatten().filterNot { it in hiddenIds.value }
        chatHits(ids)
    }

    private suspend fun chatHits(ids: List<Long>): List<SearchChatHit> = coroutineScope {
        ids.distinct().map { id ->
            async {
                try {
                    chatHit(id)
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (e: Exception) {
                    null
                }
            }
        }.awaitAll().filterNotNull()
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

    /**
     * Поиск сообщений по всем чатам; для первой страницы передайте пустой [offset].
     * TDLib может вернуть пустую порцию, хотя результаты есть (непустой nextOffset), поэтому
     * такие ответы повторяем с новым смещением (до 3 раз), иначе поиск показывает «Ничего не найдено».
     */
    suspend fun searchMessages(query: String, offset: String = "", limit: Int = 30, mediaOnly: Boolean = false): MessageSearchPage {
        var currentOffset = offset
        var attempts = 0
        while (true) {
            val found = client.searchMessages(
                chatList = ChatListMain(),
                query = query.trim(),
                offset = currentOffset,
                limit = limit,
                filter = if (mediaOnly) dev.g000sha256.tdl.dto.SearchMessagesFilterPhotoAndVideo() else SearchMessagesFilterEmpty(),
                chatTypeFilter = null,
                minDate = 0,
                maxDate = 0,
            ).getOrThrow()
            attempts++
            val messages = found.messages.orEmpty().filterNotNull()
                .filterNot { it.chatId in hiddenIds.value }.distinctBy { it.chatId to it.id }
            if (messages.isEmpty() && found.nextOffset.isNotEmpty() && attempts < 3) {
                currentOffset = found.nextOffset
                continue
            }
            val hits = coroutineScope {
                val chats = messages.map { it.chatId }.distinct().associateWith { id ->
                    async {
                        client.getChat(id).okOrNull()?.also { chat -> chat.photo?.small?.let { prepareAvatar(it) } }
                    }
                }
                messages.map { message ->
                    async {
                        try {
                            val item = message.toItem()
                            val chat = chats[message.chatId]?.await()
                            val avatar = chat?.photo?.small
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
                                previewId = item.media?.takeIf { mediaOnly && !it.ephemeral && !it.locked && !it.spoiler }?.previewFileId,
                            )
                        } catch (e: kotlinx.coroutines.CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            null
                        }
                    }
                }.awaitAll().filterNotNull()
            }
            return MessageSearchPage(hits = hits, nextOffset = found.nextOffset, total = found.totalCount)
        }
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
            val tag = savedTagOf(chatId)
            val savedTopic = savedTopicOf(chatId)
            val found = if (tag.isNotEmpty() || savedTopic != 0L) {
                client.searchSavedMessages(
                    savedMessagesTopicId = savedTopic, tag = tag.takeIf { it.isNotEmpty() }?.let { ReactionTypeEmoji(it) },
                    query = query.trim(), fromMessageId = from, offset = 0, limit = limit,
                ).getOrThrow()
            } else client.searchChatMessages(
                chatId = chatId,
                topicId = topicParam(chatId),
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
        withContext(Dispatchers.Default) {
            fetchHistory(chatId, fromMessageId = 0L, limit = limit).sortedBy { it.id }
        }

    /** Сообщения старше [beforeMessageId] в порядке от старых к новым; пустой список — история закончилась. */
    suspend fun loadOlder(chatId: Long, beforeMessageId: Long, limit: Int = 40): List<MessageItem> =
        withContext(Dispatchers.Default) {
            fetchHistory(chatId, fromMessageId = beforeMessageId, limit = limit)
                .filter { it.id < beforeMessageId }
                .sortedBy { it.id }
        }

    private suspend fun fetchHistory(chatId: Long, fromMessageId: Long, limit: Int): List<MessageItem> {
        // TDLib может сначала вернуть неполный локальный кусок — повторяем, пока не наберётся нужное количество.
        // При offset = 0 сообщение fromMessageId входит в ответ, поэтому дубли отсекаем по id.
        var from = fromMessageId
        val collected = LinkedHashMap<Long, MessageItem>()
        var attempts = 0
        while (collected.size < limit && attempts < 3) {
            val pageLimit = (limit - collected.size + (if (from != 0L) 1 else 0)).coerceAtMost(100)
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
        val items = collected.values.toList()
        if (ordinary(chatId)) archive(items)
        return items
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

    suspend fun retryFailedMessage(chatId: Long, messageId: Long) {
        val message = client.getMessage(chatId = chatId, messageId = messageId).getOrThrow()
        val failure = message.sendingState as? dev.g000sha256.tdl.dto.MessageSendingStateFailed
            ?: return
        check(failure.canResendUnchanged() && failure.retryAfter <= 0.0) { failure.failureHint() }
        val result = client.resendMessages(
            chatId = chatId, messageIds = longArrayOf(messageId), quote = null, paidMessageStarCount = 0L,
        ).getOrThrow()
        check(result.messages.firstOrNull() != null) { tr("Не удалось повторить отправку") }
    }

    suspend fun sendText(
        chatId: Long,
        rawText: String,
        replyToId: Long? = null,
        fromPlugin: Boolean = false,
        /** Точные позиции выбранных упоминаний людей без username. */
        mentions: List<MentionSpan> = emptyList(),
        /** Отложенная отправка; null — отправить сразу. */
        schedule: SendSchedule? = null,
        /** Готовое форматирование от плагина (API 2.4: parse_mode / entities); только для fromPlugin. */
        formatted: FormattedText? = null,
        /** Премиум-эмодзи, вставленные в текст: смещения считаются в [rawText]. */
        customEmojis: List<CustomEmojiSpan> = emptyList(),
        /** Эффект сообщения (только личные чаты); 0 — без эффекта. */
        effectId: Long = 0L,
        silent: Boolean = false,
        preview: PreviewSettings? = null,
        quote: MessageQuote? = null,
        replyChatId: Long = chatId,
    ) {
        // Плагинные отправки идут мимо хука, иначе плагин зациклится на собственных сообщениях.
        val text = if (fromPlugin || plugins == null || !ordinary(chatId)) rawText else plugins.beforeSend(chatId, rawText, replyToId) ?: return
        val reply = resolveReply(chatId, replyToId?.let { ReplyRef(replyChatId, it, quote) })
        client.sendMessage(
            chatId = chatId,
            topicId = topicParam(chatId),
            replyTo = reply,
            options = if (schedule != null || effectId != 0L || silent) sendOptions(effectId, schedule, silent) else null,
            replyMarkup = null,
            inputMessageContent = InputMessageText(
                text = formatted ?: FormattedText(text = text, entities = if (text == rawText) textEntities(text, mentions, customEmojis) else emptyArray()),
                linkPreviewOptions = preview?.takeIf { text == rawText }?.toOptions(),
                clearDraft = true,
            ),
        ).getOrThrow()
    }

    private fun SendSchedule.toSchedulingState(): MessageSchedulingState = when (this) {
        is SendSchedule.At -> MessageSchedulingStateSendAtDate(sendDate = epochSeconds, repeatPeriod = repeatPeriod)
        SendSchedule.WhenOnline -> MessageSchedulingStateSendWhenOnline()
    }

    private fun sendOptions(effectId: Long, schedule: SendSchedule? = null, silent: Boolean = false) = MessageSendOptions(
        suggestedPostInfo = null,
        disableNotification = silent,
        fromBackground = false,
        protectContent = false,
        allowPaidBroadcast = false,
        paidMessageStarCount = 0L,
        updateOrderOfInstalledStickerSets = false,
        schedulingState = schedule?.toSchedulingState(),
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
                repeatPeriod = (state as? MessageSchedulingStateSendAtDate)?.repeatPeriod ?: 0,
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

    /** Используем позиции выбранных имён, чтобы тёзки не получили чужое упоминание. */
    private fun textEntities(text: String, mentions: List<MentionSpan>, emojis: List<CustomEmojiSpan>): Array<TextEntity> {
        val people = mentions.filter { it.offset >= 0 && it.length > 0 && it.offset + it.length <= text.length }
            .map { TextEntity(it.offset, it.length, TextEntityTypeMentionName(userId = it.userId)) }
        val custom = emojis.filter { it.offset >= 0 && it.length > 0 && it.offset + it.length <= text.length }
            .map { TextEntity(it.offset, it.length, TextEntityTypeCustomEmoji(customEmojiId = it.id)) }
        return (people + custom).sortedBy { it.offset }.toTypedArray()
    }

    /**
     * Отметить сообщения прочитанными, когда пользователь открыл чат.
     * В режиме призрака ничего не отправляем, если только [force] (чтение при действии) не задан.
     */
    suspend fun markRead(
        chatId: Long, messageIds: List<Long>, force: Boolean = false, unseenNewer: Int = 0,
    ): Boolean {
        if (messageIds.isEmpty()) return true
        if (settings.ghost.value.enabled && !force) {
            // Призрак: серверу не сообщаем, но у себя в клиенте помечаем прочитанным.
            val unread = chatStates.value[chatId]?.unreadCount ?: 0
            if (unread > unseenNewer) ghostRead.mark(chatId, messageIds.max(), unread - unseenNewer)
            return true
        }
        return client.viewMessages(
            chatId = chatId,
            messageIds = messageIds.toLongArray(),
            source = null,
            forceRead = true,
        ) is TdlResult.Success
    }

    /**
     * Отметить чаты прочитанными целиком (по последнему сообщению каждого чата).
     * Вызывается явным действием пользователя, поэтому режим призрака не мешает.
     */
    suspend fun markChatsRead(chatIds: List<Long>) {
        var failed = false
        for (id in chatIds) {
            try {
                if (id in hiddenIds.value) continue
                val chat = client.getChat(chatId = id).getOrThrow()
                val last = chat.lastMessage?.id ?: continue
                if (chat.unreadCount > 0 && last != 0L && id !in hiddenIds.value) {
                    client.viewMessages(
                        chatId = id, messageIds = longArrayOf(last), source = null, forceRead = true,
                    ).getOrThrow()
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                failed = true
            }
        }
        check(!failed) { tr("Не удалось отметить все чаты прочитанными") }
    }

    private fun prepareAvatar(file: TdFile) {
        track(file)
        if (!file.local.isDownloadingCompleted) autoDownload(file.id, priority = 1)
    }

    /** Для превью достаточно имени. Фотографию отправителя не запрашиваем. */
    suspend fun previewName(key: Long): String {
        if (key < 0L) return chatStates.value[key]?.title ?: client.getChat(key).okOrNull()?.title.orEmpty()
        val user = client.getUser(userId = key).okOrNull() ?: return senderCache[key]?.name.orEmpty()
        return user.firstName.ifBlank { user.lastName }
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
    suspend fun profileGifts(chatId: Long, limit: Int = 24, offset: String = ""): ProfileGifts {
        val chat = client.getChat(chatId = chatId).getOrThrow()
        val owner = when (val type = chat.type) {
            is ChatTypePrivate -> MessageSenderUser(userId = type.userId)
            is ChatTypeSupergroup -> if (type.isChannel) MessageSenderChat(chatId = chatId) else return ProfileGifts(0, emptyList())
            else -> return ProfileGifts(0, emptyList())
        }
        val result = client.getReceivedGifts(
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
            offset = offset,
            limit = limit.coerceIn(1, 100),
        ).getOrThrow()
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
                        backdrop = g.design(),
                        traits = GiftTraits(
                            GiftAttribute(g.model.name, g.model.rarity.perMilleOrNull()),
                            GiftAttribute(g.backdrop.name, g.backdrop.rarity.perMilleOrNull()),
                            GiftAttribute(g.symbol.name, g.symbol.rarity.perMilleOrNull()),
                        ),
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
                        backdrop = g.background.design(),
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
        return ProfileGifts(maxOf(result.totalCount, items.size), items, result.nextOffset.takeUnless { it == offset }.orEmpty())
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
                if (!avatar.local.isDownloadingCompleted) autoDownload(avatar.id, priority = 1)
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

    data class DocumentPage(val items: List<MessageItem>, val next: Long)

    suspend fun documents(chatId: Long, query: String, from: Long): DocumentPage {
        val page = client.searchChatMessages(
            chatId = chatId, topicId = null, query = query, senderId = null,
            fromMessageId = from, offset = 0, limit = 50, filter = SearchMessagesFilterDocument(),
        ).getOrThrow()
        val items = page.messages.orEmpty().filterNotNull().map { it.toItem() }
            .filter { it.media?.kind == MediaKind.DOCUMENT }
        return DocumentPage(items, page.nextFromMessageId.takeIf { it != from } ?: 0L)
    }

    /** Проверяем путь заново, так как кэш могли очистить после открытия профиля. */
    suspend fun fileForOpening(fileId: Int): String {
        val file = client.downloadFile(
            fileId = fileId, priority = 16, offset = 0L, limit = 0L, synchronous = true,
        ).getOrThrow()
        track(file)
        val path = file.local.path
        check(file.local.isDownloadingCompleted && withContext(Dispatchers.IO) { File(path).isFile })
        return path
    }

    /** Все сообщения со ссылками (в т.ч. спрятанными за текстом) для вкладки «Ссылки». */
    suspend fun sharedLinks(chatId: Long, limit: Int = 300): List<MessageItem> =
        searchShared(chatId, SearchMessagesFilterUrl(), limit)

    private suspend fun searchShared(
        chatId: Long,
        filter: dev.g000sha256.tdl.dto.SearchMessagesFilter,
        limit: Int,
    ): List<MessageItem> {
        val result = LinkedHashMap<Long, MessageItem>()
        var from = 0L
        var attempts = 0
        while (result.size < limit && attempts < 12) {
            attempts++
            val found = client.searchChatMessages(
                chatId = chatId,
                topicId = null,
                query = "",
                senderId = null,
                fromMessageId = from,
                offset = 0,
                limit = 100,
                filter = filter,
            ).getOrThrow()
            found.messages.orEmpty().filterNotNull().forEach { m -> result.putIfAbsent(m.id, m.toItem()) }
            if (found.nextFromMessageId == 0L) break
            from = found.nextFromMessageId
        }
        return result.values.sortedByDescending { it.id }
    }

    private fun reactionType(emoji: String): dev.g000sha256.tdl.dto.ReactionType {
        require(emoji != PAID_REACTION && emoji.isNotBlank())
        return if (emoji.startsWith("ce:")) ReactionTypeCustomEmoji(emoji.drop(3).toLong())
        else ReactionTypeEmoji(emoji)
    }

    suspend fun readAllReactions(chatId: Long) {
        client.readAllChatReactions(chatId).getOrThrow()
    }

    internal suspend fun reactionSenders(chatId: Long, messageId: Long, emoji: String, offset: String): ReactorPage {
        val page = client.getMessageAddedReactions(chatId, messageId, reactionType(emoji), offset, 40).getOrThrow()
        val ids = page.reactions.mapNotNull {
            when (val who = it.senderId) {
                is MessageSenderUser -> who.userId
                is MessageSenderChat -> who.chatId
                else -> null
            }
        }
        return ReactorPage(ids, page.nextOffset)
    }

    suspend fun react(chatId: Long, messageId: Long, emoji: String, remove: Boolean = false, big: Boolean = false) {
        val type = reactionType(emoji)
        if (remove) {
            client.removeMessageReaction(chatId = chatId, messageId = messageId, reactionType = type).getOrThrow()
        } else {
            client.addMessageReaction(
                chatId = chatId,
                messageId = messageId,
                reactionType = type,
                isBig = big,
                updateRecentReactions = true,
            ).getOrThrow()
        }
    }

    suspend fun availableReactions(chatId: Long, messageId: Long): ReactionChoices? = runCatching {
        val choices = client.getMessageAvailableReactions(chatId, messageId, rowSize = 8).getOrThrow()
        if (choices.unavailabilityReason != null) return@runCatching ReactionChoices(emptyList(), false)
        val premium = isPremium()
        val items = (choices.topReactions + choices.recentReactions + choices.popularReactions)
            .filterNot { it.needsPremium && !premium }
            .mapNotNull {
                when (val type = it.type) {
                    is ReactionTypeEmoji -> type.emoji
                    is ReactionTypeCustomEmoji -> "ce:${type.customEmojiId}"
                    is ReactionTypePaid -> PAID_REACTION
                    else -> null
                }
            }.distinct()
        ReactionChoices(items, choices.allowCustomEmoji && premium)
    }.getOrNull()

    fun unreadReactionCounts(chatId: Long): Flow<Int> =
        client.chatUnreadReactionCountUpdates.filter { it.chatId == chatId }
            .map { it.unreadReactionCount }
            .onStart { emit(client.getChat(chatId).getOrThrow().unreadReactionCount) }

    suspend fun unreadReactions(chatId: Long): List<Long> =
        client.searchChatMessages(
            chatId = chatId, topicId = topicParam(chatId), query = "", fromMessageId = 0L,
            offset = 0, limit = 100, filter = SearchMessagesFilterUnreadReaction(),
        ).getOrThrow().messages.filterNotNull().map { it.id }

    suspend fun translateMessage(chatId: Long, messageId: Long, language: String): String {
        require(client.getChat(chatId).getOrThrow().type !is ChatTypeSecret)
        return client.translateMessageText(chatId, messageId, language, tone = "").getOrThrow().text
    }

    suspend fun quoteLimit(): Int? =
        (client.getOption("message_reply_quote_length_max").okOrNull() as? OptionValueInteger)
            ?.value?.toInt()?.takeIf { it > 0 }

    suspend fun canReplyElsewhere(chatId: Long, messageId: Long): Boolean =
        client.getMessageProperties(chatId, messageId).getOrThrow().canBeRepliedInAnotherChat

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

    suspend fun editText(
        chatId: Long, messageId: Long, text: String, fromPlugin: Boolean = false, formatted: FormattedText? = null,
        mentions: List<MentionSpan> = emptyList(), emojis: List<CustomEmojiSpan> = emptyList(),
    ) {
        // Правки плагина идут мимо хука before_edit, иначе плагин зациклится на собственных правках.
        val finalText = if (fromPlugin || plugins == null || !ordinary(chatId)) text else plugins.beforeEdit(chatId, messageId, text) ?: return
        var messageId = messageId
        // Сразу после отправки TDLib иногда ещё не успевает синхронизировать сообщение
        // с серверной историей. В этот короткий момент editMessageText может вернуть
        // message_not_found. Повторяем только эту временную ошибку.
        var last: Throwable? = null
        repeat(4) { attempt ->
            try {
                messageId = pendingMessages.resolve(chatId, messageId)
                client.editMessageText(
                    chatId = chatId,
                    messageId = messageId,
                    replyMarkup = null,
                    inputMessageContent = InputMessageText(
                        text = formatted ?: FormattedText(
                            text = finalText,
                            entities = if (text == finalText) textEntities(text, mentions, emojis) else emptyArray(),
                        ),
                        linkPreviewOptions = null,
                        clearDraft = false,
                    ),
                ).getOrThrow()
                return
            } catch (e: Throwable) {
                last = e
                android.util.Log.w("YougramEdit", "editText failed chat=$chatId id=$messageId mapped=${pendingMessages.resolve(chatId, messageId) != messageId} attempt=$attempt: ${e.message}")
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
    suspend fun deleteMessage(chatId: Long, messageId: Long) = deleteMessages(chatId, listOf(messageId))

    suspend fun deleteMessages(chatId: Long, messageIds: List<Long>) {
        val ids = messageIds.map { pendingMessages.resolve(chatId, it) }.distinct()
        pendingMessages.beginDelete(chatId, ids)
        try {
            client.deleteMessages(chatId = chatId, messageIds = ids.toLongArray(), revoke = true).getOrThrow()
        } catch (e: Exception) {
            ids.forEach { pendingMessages.finishDelete(chatId, it) }
            throw e
        }
    }

    suspend fun pinMessage(chatId: Long, messageId: Long) {
        client.pinChatMessage(
            chatId = chatId,
            messageId = pendingMessages.resolve(chatId, messageId),
            disableNotification = false,
            onlyForSelf = false,
        ).getOrThrow()
    }

    suspend fun unpinMessage(chatId: Long, messageId: Long) {
        client.unpinChatMessage(chatId = chatId, messageId = pendingMessages.resolve(chatId, messageId)).getOrThrow()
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

    suspend fun forwardMessage(toChatId: Long, fromChatId: Long, messageId: Long) =
        forwardMessages(toChatId, fromChatId, listOf(messageId))

    suspend fun forwardMessages(toChatId: Long, fromChatId: Long, messageIds: List<Long>) {
        val ids = messageIds.map { pendingMessages.resolve(fromChatId, it) }.distinct().sorted()
        require(ids.size in 1..100)
        val forwarded = client.forwardMessages(
            chatId = toChatId,
            topicId = null,
            fromChatId = fromChatId,
            messageIds = ids.toLongArray(),
            options = null,
            sendCopy = false,
            removeCaption = false,
        ).getOrThrow()
        val sent = forwarded.messages.count { it != null }
        check(sent == ids.size) { tr("Переслано {0} из {1}", sent, ids.size) }
    }

    /** Подпись к медиа: пустая — без подписи. */
    private fun captionOf(text: String): FormattedText? =
        text.trim().takeIf { it.isNotEmpty() }?.let { FormattedText(text = it, entities = emptyArray()) }

    private suspend fun resolveReply(chatId: Long, target: ReplyRef?): InputMessageReplyTo? {
        if (target == null) return threadReply(chatId)
        val messageId = pendingMessages.resolve(target.chatId, target.messageId)
        val inputQuote = target.quote?.let {
            val source = client.getMessage(chatId = target.chatId, messageId = messageId).getOrThrow()
            it.toInput(requireNotNull(formattedOf(source.content)) { tr("Цитата недоступна") })
        }
        return target.toInputReply(chatId, messageId, inputQuote)
    }

    private suspend fun sendContent(
        chatId: Long, content: InputMessageContent, effectId: Long = 0L, reply: ReplyRef? = null,
    ) {
        client.sendMessage(
            chatId = chatId,
            topicId = topicParam(chatId),
            replyTo = resolveReply(chatId, reply),
            options = if (effectId != 0L) sendOptions(effectId) else null,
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
    suspend fun sendSticker(chatId: Long, fileId: Int, width: Int, height: Int, emoji: String, effectId: Long = 0L, reply: ReplyRef? = null) = sendContent(
        chatId,
        InputMessageSticker(
            sticker = InputFileId(id = fileId),
            thumbnail = null,
            width = width.coerceAtLeast(1),
            height = height.coerceAtLeast(1),
            emoji = emoji,
        ),
        effectId, reply,
    )

    /** Отправляет локальный WEBP/PNG как нативный Telegram-стикер. */
    suspend fun sendStickerFile(chatId: Long, path: String, width: Int = 512, height: Int = 512, emoji: String = "🙂", effectId: Long = 0L, reply: ReplyRef? = null) = sendContent(
        chatId,
        InputMessageSticker(
            sticker = InputFileLocal(path = path),
            thumbnail = null,
            width = width.coerceIn(1, 512),
            height = height.coerceIn(1, 512),
            emoji = emoji,
        ),
        effectId, reply,
    )

    private val giftPurchase = kotlinx.coroutines.sync.Mutex()

    internal suspend fun availableGifts(): List<GiftOffer> = withContext(Dispatchers.IO) {
        client.getAvailableGifts().getOrThrow().gifts.orEmpty().filterNotNull().mapNotNull { available ->
            val gift = available.gift
            if (gift.auctionInfo != null || !canPurchaseGift(
                gift.starCount, gift.userLimits?.remainingCount, gift.overallLimits?.remainingCount,
            )) return@mapNotNull null
            GiftOffer(gift.id, gift.starCount, mapSticker(gift.sticker), gift.isPremium, gift.nextSendDate, gift.background.design())
        }.distinctBy { it.id }.sortedBy { it.stars }
    }

    internal suspend fun giftCaptionLimit(): Int =
        (client.getOption("gift_text_length_max").okOrNull() as? OptionValueInteger)
            ?.value?.toInt()?.coerceAtLeast(0) ?: 0

    /** Called only by the price confirmation button. No automated retry on a payment error. */
    internal suspend fun purchaseGift(userId: Long, offer: GiftOffer, caption: String, privateSender: Boolean) {
        require(userId > 0L)
        check(giftPurchase.tryLock()) { tr("Подарок уже отправляется") }
        try {
            val current = availableGifts().firstOrNull { it.id == offer.id }
            check(current != null && current.stars == offer.stars) { tr("Цена или наличие изменились. Обновите список подарков") }
            check(!current.premium || isPremium()) { tr("Нужен Telegram Premium") }
            if (current.availableAt > System.currentTimeMillis() / 1000) {
                val status = client.canSendGift(current.id).getOrThrow()
                if (status is dev.g000sha256.tdl.dto.CanSendGiftResultFail) error(status.reason.text)
            }
            client.sendGift(
                giftId = current.id, ownerId = MessageSenderUser(userId),
                text = FormattedText(text = caption, entities = emptyArray()),
                isPrivate = privateSender, payForUpgrade = false,
            ).getOrThrow()
        } finally {
            giftPurchase.unlock()
        }
    }

    private fun dev.g000sha256.tdl.dto.UpgradedGiftAttributeRarity.perMilleOrNull() =
        (this as? dev.g000sha256.tdl.dto.UpgradedGiftAttributeRarityPerMille)?.perMille

    private fun dev.g000sha256.tdl.dto.UpgradedGift.design() = backdrop.colors.let {
        GiftBackdrop(it.centerColor, it.edgeColor, it.textColor, it.symbolColor, mapSticker(symbol.sticker))
    }

    private fun dev.g000sha256.tdl.dto.GiftBackground.design(): GiftBackdrop? =
        if (centerColor == 0 && edgeColor == 0) null else GiftBackdrop(centerColor, edgeColor, textColor)

    private fun mapSticker(s: TdSticker): StickerItem {
        track(s.sticker)
        track(s.thumbnail?.file)
        return StickerItem(
            fileId = s.sticker.id,
            width = s.width,
            height = s.height,
            emoji = s.emoji,
            thumbFileId = s.thumbnail?.file?.id,
            format = when (s.format) {
                is dev.g000sha256.tdl.dto.StickerFormatTgs -> StickerFmt.TGS
                is dev.g000sha256.tdl.dto.StickerFormatWebm -> StickerFmt.WEBM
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
    internal val emojiHistoryKey get() = telegram.accountDirName

    suspend fun loadCustomEmojiSets(): List<CustomEmojiSetItem> = withContext(Dispatchers.IO) {
        val installed = client.getInstalledStickerSets(stickerType = StickerTypeCustomEmoji()).okOrNull()
            ?.sets.orEmpty().filterNotNull()
        val featured = if (installed.isEmpty()) {
            client.getTrendingStickerSets(stickerType = StickerTypeCustomEmoji(), offset = 0, limit = 12)
                .okOrNull()?.sets.orEmpty().filterNotNull()
        } else emptyList()
        (installed + featured).distinctBy { it.id }.map { info ->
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
        (recent + favorite).distinctBy { it.sticker.id }.map(::mapSticker)
    }

    /** Только недавние стикеры (без закреплённых). */
    suspend fun loadRecentOnlyStickers(): List<StickerItem> = withContext(Dispatchers.IO) {
        client.getRecentStickers(isAttached = false).getOrThrow().stickers.orEmpty().filterNotNull().map(::mapSticker)
    }

    /** Закреплённые стикеры — это «избранные» Telegram, они синхронизируются между устройствами. */
    suspend fun loadFavoriteStickers(): List<StickerItem> = withContext(Dispatchers.IO) {
        client.getFavoriteStickers().getOrThrow().stickers.orEmpty().filterNotNull().map(::mapSticker)
    }

    suspend fun removeRecentSticker(fileId: Int) {
        client.removeRecentSticker(isAttached = false, sticker = InputFileId(id = fileId)).getOrThrow()
    }

    suspend fun setStickerFavorite(fileId: Int, favorite: Boolean) {
        if (favorite) client.addFavoriteSticker(sticker = InputFileId(id = fileId)).getOrThrow()
        else client.removeFavoriteSticker(sticker = InputFileId(id = fileId)).getOrThrow()
    }

    /** Поиск GIF через служебного inline-бота Telegram (обычно @gif), как в официальном клиенте. */
    suspend fun searchGifs(query: String, chatId: Long, offset: String): Pair<List<GifItem>, String> = withContext(Dispatchers.IO) {
        val name = (client.getOption(name = "animation_search_bot_username").okOrNull() as? dev.g000sha256.tdl.dto.OptionValueString)
            ?.value?.takeIf { it.isNotBlank() } ?: "gif"
        val chat = client.searchPublicChat(name).getOrThrow()
        val bot = (chat.type as? dev.g000sha256.tdl.dto.ChatTypePrivate)?.userId ?: error("GIF bot not found")
        val page = client.getInlineQueryResults(bot, chatId, null, query, offset).getOrThrow()
        val items = page.results.mapNotNull { result ->
            (result as? dev.g000sha256.tdl.dto.InlineQueryResultAnimation)?.animation?.let(::mapGif)
        }
        items to page.nextOffset.takeUnless { it == offset }.orEmpty()
    }

    private fun mapGif(a: dev.g000sha256.tdl.dto.Animation): GifItem {
        track(a.animation)
        track(a.thumbnail?.file)
        return GifItem(
            fileId = a.animation.id,
            thumbFileId = a.thumbnail?.file?.id,
            width = a.width,
            height = a.height,
            duration = a.duration,
        )
    }

    /** Сохранённые GIF пользователя из Telegram. */
    suspend fun loadSavedGifs(): List<GifItem> = withContext(Dispatchers.IO) {
        client.getSavedAnimations().getOrThrow().animations.orEmpty().filterNotNull().map(::mapGif)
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
            options = if (effectId != 0L) sendOptions(effectId) else null,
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
            options = if (effectId != 0L) sendOptions(effectId) else null,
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

    /** API 2.5: видео как настоящее video-сообщение (с превью и стримингом), подпись с форматированием. */
    suspend fun sendVideoFile(
        chatId: Long, path: String, width: Int = 0, height: Int = 0, duration: Int = 0,
        caption: FormattedText? = null, supportsStreaming: Boolean = true,
    ) = sendContent(
        chatId,
        InputMessageVideo(
            video = InputVideo(
                video = InputFileLocal(path = path),
                thumbnail = null,
                cover = null,
                startTimestamp = 0,
                addedStickerFileIds = IntArray(0),
                duration = duration.coerceAtLeast(0),
                width = width.coerceAtLeast(0),
                height = height.coerceAtLeast(0),
                supportsStreaming = supportsStreaming,
            ),
            caption = caption?.takeIf { it.text.isNotBlank() },
            showCaptionAboveMedia = false,
            selfDestructType = null,
            hasSpoiler = false,
        ),
    )

    /** API 2.5: аудио с подписью с форматированием. */
    suspend fun sendAudioFile(
        chatId: Long, path: String, title: String = "", performer: String = "", duration: Int = 0,
        caption: FormattedText? = null,
    ) = sendContent(
        chatId,
        InputMessageAudio(
            audio = InputAudio(
                audio = InputFileLocal(path = path),
                albumCoverThumbnail = null,
                duration = duration.coerceAtLeast(0),
                title = title,
                performer = performer,
            ),
            caption = caption?.takeIf { it.text.isNotBlank() },
        ),
    )

    /** API 2.5: голосовое с подписью. */
    suspend fun sendVoiceFile(chatId: Long, path: String, duration: Int, caption: FormattedText? = null) = sendContent(
        chatId,
        InputMessageVoiceNote(
            voiceNote = InputFileLocal(path = path),
            duration = duration.coerceAtLeast(0),
            waveform = ByteArray(0),
            caption = caption?.takeIf { it.text.isNotBlank() },
            selfDestructType = null,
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

    fun muteUpdates(chatId: Long): Flow<Boolean> =
        chatStates.map { it[chatId]?.muted }.filterNotNull().distinctUntilChanged()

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
            if (!avatar.local.isDownloadingCompleted) autoDownload(avatar.id, priority = 1)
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
        val chatCache = HashMap<Long, CallPeer?>()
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
                title = info?.name.orEmpty(),
                avatarFileId = info?.avatarFileId,
                userId = info?.userId,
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
            if (!avatar.local.isDownloadingCompleted) autoDownload(avatar.id, priority = 1)
        }
        return "${user.firstName} ${user.lastName}".trim() to avatar?.id
    }

    private data class CallPeer(val name: String, val avatarFileId: Int?, val userId: Long?)

    private suspend fun callChatInfo(chatId: Long): CallPeer? {
        val chat = (client.getChat(chatId = chatId) as? TdlResult.Success)?.result ?: return null
        val avatar = chat.photo?.small
        if (avatar != null) {
            track(avatar)
            if (!avatar.local.isDownloadingCompleted) autoDownload(avatar.id, priority = 1)
        }
        return CallPeer(chat.title, avatar?.id, (chat.type as? ChatTypePrivate)?.userId)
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
            archiveIo(null) { spy.lastSeen(user.id) }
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
            if (!avatar.local.isDownloadingCompleted) autoDownload(avatar.id, priority = 1)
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
                }
            } finally {
                backfilling.remove(chatId)
            }
        }
    }

    /** Счётчик для UI: серверный минус то, что уже прочитано локально (режим призрака). */
    private fun shownUnread(state: ChatState, mark: GhostReadStore.Mark?): Int {
        if (mark == null || state.unreadCount <= 0) return state.unreadCount
        val lastId = state.lastMessage?.id ?: 0L
        if (lastId != 0L && lastId <= mark.upTo) return 0
        return (state.unreadCount - mark.baseline).coerceAtLeast(0)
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
        is dev.g000sha256.tdl.dto.MessageStory, is dev.g000sha256.tdl.dto.MessageGift,
        is dev.g000sha256.tdl.dto.MessageUpgradedGift, is dev.g000sha256.tdl.dto.MessageChecklist,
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

    private fun MessageInteractionInfo?.toReactions(): List<ReactionItem> {
        val info = this?.reactions ?: return emptyList()
        return info.reactions.orEmpty().filterNotNull().mapNotNull { r ->
            val recent = r.recentSenderIds.orEmpty().mapNotNull { sender ->
                when (sender) {
                    is MessageSenderUser -> sender.userId
                    is MessageSenderChat -> sender.chatId
                    else -> null
                }
            }.distinct().take(3)
            when (val type = r.type) {
                is ReactionTypeEmoji -> ReactionItem(type.emoji, r.totalCount, r.isChosen, recentSenders = recent, canListSenders = info.canGetAddedReactions)
                is ReactionTypeCustomEmoji ->
                    ReactionItem("ce:${type.customEmojiId}", r.totalCount, r.isChosen, type.customEmojiId, recent, info.canGetAddedReactions)
                is ReactionTypePaid -> ReactionItem(PAID_REACTION, r.totalCount, r.isChosen)
                else -> null
            }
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
        val media = c.toMedia()?.let { item ->
            if (c !is MessagePhoto && c !is MessageVideo) item else item.copy(
                spoiler = if (c is MessagePhoto) c.hasSpoiler else (c as MessageVideo).hasSpoiler,
                ephemeral = selfDestructType != null || selfDestructIn > 0,
                allowSave = canBeSaved && selfDestructType == null && selfDestructIn <= 0,
            )
        }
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
            canRetrySend = (sendingState as? dev.g000sha256.tdl.dto.MessageSendingStateFailed)?.canResendUnchanged() == true,
            delivery = when (sendingState) {
                is dev.g000sha256.tdl.dto.MessageSendingStatePending -> DeliveryState.Sending
                is dev.g000sha256.tdl.dto.MessageSendingStateFailed -> DeliveryState.Failed
                else -> DeliveryState.Sent
            },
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
                ?.let { reply ->
                    ReplyRef(reply.chatId.takeIf { it != 0L } ?: chatId, reply.messageId,
                        reply.quote?.let { MessageQuote(it.text.text, it.position) })
                },
            reactions = interactionInfo.toReactions(),
            commentCount = if (isChannelPost) interactionInfo?.replyInfo?.replyCount ?: 0 else 0,
            hasComments = isChannelPost && interactionInfo?.replyInfo != null,
            viewCount = if (isChannelPost) interactionInfo?.viewCount ?: 0 else 0,
            threadId = (topicId as? MessageTopicThread)?.messageThreadId ?: 0L,
            paidMessageStars = paidMessageStarCount,
            emojis = emojisOf(c),
            formats = formattedOf(c).messageFormats(),
            channelPost = isChannelPost,
            mentions = mentionsOf(c),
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
        is dev.g000sha256.tdl.dto.MessageGift -> MessageCard(
            MessageCardKind.GIFT, title = tr("Подарок"), subtitle = text.text,
            giftSticker = mapSticker(gift.sticker), giftBackdrop = gift.background.design(),
        )
        is dev.g000sha256.tdl.dto.MessageUpgradedGift -> MessageCard(
            MessageCardKind.GIFT, title = "${gift.title} #${gift.number}",
            giftSticker = mapSticker(gift.model.sticker), giftBackdrop = gift.design(),
        )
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
        is MessageAudio -> c.caption
        else -> null
    }

    private fun mentionsOf(content: MessageContent): List<MentionSpan> =
        formattedOf(content)?.entities.orEmpty().filterNotNull().mapNotNull { entity ->
            (entity.type as? TextEntityTypeMentionName)?.let { MentionSpan(entity.offset, entity.length, it.userId) }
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
        const val MAX_AUTO_ATTACHMENT = MAX_AUTO_BYTES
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
                duration = video.duration,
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
                    duration = first.video.duration,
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
    "GiveawayPrizeStars", "RefundedUpgradedGift",
    "SuggestedPostApprovalFailed", "SuggestedPostApproved", "SuggestedPostDeclined", "SuggestedPostPaid", "SuggestedPostRefunded",
)