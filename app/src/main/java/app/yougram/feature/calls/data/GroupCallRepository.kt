package app.yougram.feature.calls.data

import dev.g000sha256.tdl.TdlClient
import dev.g000sha256.tdl.dto.MessageSenderChat
import dev.g000sha256.tdl.dto.MessageSenderUser
import app.yougram.core.telegram.getOrThrow
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withTimeoutOrNull

data class VoiceChatParticipant(
    val key: String,
    val name: String,
    val isMe: Boolean,
    val isSpeaking: Boolean,
    val isMuted: Boolean,
    val handRaised: Boolean,
    /** SSRC участника в движке (0 — неизвестен); по нему приходят уровни звука. */
    val ssrc: Int = 0,
    /** Текущий пользователь может заглушить этого участника для всех. */
    val canMute: Boolean = false,
    /** Текущий пользователь может вернуть этому участнику право говорить (он заглушен для всех). */
    val canUnmute: Boolean = false,
    /** У участника включена камера / демонстрация экрана. */
    val hasVideo: Boolean = false,
    val hasScreen: Boolean = false,
)

/** Данные для программы трансляции (OBS и т. п.): адрес сервера и ключ потока. */
data class RtmpInfo(val url: String, val streamKey: String)

/** Ключ участника ([VoiceChatParticipant.key]: «u<id>» или «c<id>») → отправитель TDLib; null — ключ не разобрался. */
internal fun senderFromKey(key: String): dev.g000sha256.tdl.dto.MessageSender? = when {
    key.startsWith("u") -> key.drop(1).toLongOrNull()?.let { MessageSenderUser(userId = it) }
    key.startsWith("c") -> key.drop(1).toLongOrNull()?.let { MessageSenderChat(chatId = it) }
    else -> null
}

/** Кем можно войти в голосовой чат: сам пользователь или каналы/чаты, от имени которых он пишет. */
data class JoinAsOption(val key: String, val name: String, val isDefault: Boolean)

/** Состояние голосового чата (видеочата) группы или канала. */
data class VoiceChatInfo(
    val groupCallId: Int,
    val title: String,
    /** Не 0 — чат запланирован на это время (unix, сек). */
    val scheduledStart: Int,
    val isActive: Boolean,
    val isRtmp: Boolean,
    val participantCount: Int,
    val canManage: Boolean,
    val remindMe: Boolean,
    val participants: List<VoiceChatParticipant>,
)

/**
 * Голосовые чаты: просмотр, создание (в том числе эфир RTMP), расписание, завершение, данные для трансляции.
 * Звук и видео ведёт [GroupCallEngine].
 * Все обращения к DTO групповых звонков TDLib — только здесь.
 */
class GroupCallRepository(private val client: TdlClient) {

    /** null — в чате нет голосового чата. */
    suspend fun info(chatId: Long): VoiceChatInfo? {
        val vc = client.getChat(chatId = chatId).getOrThrow().videoChat
        val id = vc.groupCallId
        if (id == 0) return null
        val call = client.getGroupCall(groupCallId = id).getOrThrow()
        val participants = if (call.isActive || call.scheduledStartDate == 0) loadParticipants(id) else emptyList()
        return VoiceChatInfo(
            groupCallId = id,
            title = call.title,
            scheduledStart = call.scheduledStartDate,
            isActive = call.isActive,
            isRtmp = call.isRtmpStream,
            participantCount = call.participantCount,
            canManage = call.canBeManaged,
            remindMe = call.enabledStartNotification,
            participants = participants,
        )
    }

    /** Участники приходят обновлениями после loadGroupCallParticipants: собираем их в течение короткого окна. */
    private suspend fun loadParticipants(groupCallId: Int): List<VoiceChatParticipant> = coroutineScope {
        val collected = async(start = CoroutineStart.UNDISPATCHED) {
            val list = mutableListOf<dev.g000sha256.tdl.dto.GroupCallParticipant>()
            withTimeoutOrNull(2_000) {
                client.groupCallParticipantUpdates.collect { u ->
                    if (u.groupCallId == groupCallId) list.removeAll { it.participantId == u.participant.participantId }.also { list += u.participant }
                }
            }
            list.toList()
        }
        runCatching { client.loadGroupCallParticipants(groupCallId = groupCallId, limit = 50) }
        collected.await().map { p ->
            VoiceChatParticipant(
                key = senderKey(p.participantId),
                name = senderName(p.participantId),
                isMe = p.isCurrentUser,
                isSpeaking = p.isSpeaking,
                isMuted = p.isMutedForAllUsers,
                handRaised = p.isHandRaised,
                ssrc = p.audioSourceId,
                canMute = p.canBeMutedForAllUsers,
                canUnmute = p.canBeUnmutedForAllUsers,
                hasVideo = p.videoInfo != null,
                hasScreen = p.screenSharingVideoInfo != null,
            )
        }
    }

    private fun senderKey(s: dev.g000sha256.tdl.dto.MessageSender): String = when (s) {
        is MessageSenderUser -> "u${s.userId}"
        is MessageSenderChat -> "c${s.chatId}"
        else -> s.toString()
    }

    private suspend fun senderName(s: dev.g000sha256.tdl.dto.MessageSender): String = when (s) {
        is MessageSenderUser -> runCatching {
            val u = client.getUser(userId = s.userId).getOrThrow()
            "${u.firstName} ${u.lastName}".trim()
        }.getOrDefault("")
        is MessageSenderChat -> runCatching { client.getChat(chatId = s.chatId).getOrThrow().title }.getOrDefault("")
        else -> ""
    }

    /** [startDate] 0 — начать сразу; иначе запланировать (unix, сек). */
    suspend fun create(chatId: Long, title: String, startDate: Int = 0, rtmp: Boolean = false) {
        client.createVideoChat(chatId = chatId, title = title, startDate = startDate, isRtmpStream = rtmp).getOrThrow()
    }

    /** Адрес и ключ для трансляции в канал или группу (нужны права владельца или администратора). */
    suspend fun rtmpInfo(chatId: Long): RtmpInfo {
        val r = client.getVideoChatRtmpUrl(chatId = chatId).getOrThrow()
        return RtmpInfo(r.url, r.streamKey)
    }

    /** Выпустить новый ключ потока; прежний перестаёт работать. */
    suspend fun replaceRtmpKey(chatId: Long): RtmpInfo {
        val r = client.replaceVideoChatRtmpUrl(chatId = chatId).getOrThrow()
        return RtmpInfo(r.url, r.streamKey)
    }

    suspend fun end(groupCallId: Int) {
        client.endGroupCall(groupCallId = groupCallId).getOrThrow()
    }

    suspend fun startScheduled(groupCallId: Int) {
        client.startScheduledVideoChat(groupCallId = groupCallId).getOrThrow()
    }

    suspend fun setReminder(groupCallId: Int, enabled: Boolean) {
        client.toggleVideoChatEnabledStartNotification(groupCallId = groupCallId, enabledStartNotification = enabled).getOrThrow()
    }

    /** Варианты «войти от имени»; пустой список или один пункт — выбирать нечего. */
    suspend fun joinAsOptions(chatId: Long): List<JoinAsOption> {
        val default = client.getChat(chatId = chatId).getOrThrow().videoChat.defaultParticipantId?.let(::senderKey)
        return client.getVideoChatAvailableParticipants(chatId = chatId).getOrThrow().senders.orEmpty().filterNotNull().map { s ->
            val key = senderKey(s)
            JoinAsOption(key, senderName(s).ifBlank { key }, key == default)
        }
    }

    /** Запоминает, от чьего имени входить в голосовой чат; действует при следующем входе. */
    suspend fun setJoinAs(chatId: Long, key: String) {
        val sender = senderFromKey(key) ?: return
        client.setVideoChatDefaultParticipant(chatId = chatId, defaultParticipantId = sender).getOrThrow()
    }

    suspend fun setTitle(groupCallId: Int, title: String) {
        client.setVideoChatTitle(groupCallId = groupCallId, title = title).getOrThrow()
    }
}
