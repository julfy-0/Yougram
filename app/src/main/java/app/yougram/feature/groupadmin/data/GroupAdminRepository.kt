package app.yougram.feature.groupadmin.data

import app.yougram.core.telegram.TelegramClient
import app.yougram.core.telegram.getOrThrow
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.async
import dev.g000sha256.tdl.dto.ChatEvent
import dev.g000sha256.tdl.dto.GiveawayParameters
import dev.g000sha256.tdl.dto.ChatEventDescriptionChanged
import dev.g000sha256.tdl.dto.ChatEventInviteLinkEdited
import dev.g000sha256.tdl.dto.ChatEventInviteLinkDeleted
import dev.g000sha256.tdl.dto.ChatEventInviteLinkRevoked
import dev.g000sha256.tdl.dto.ChatEventMemberInvited
import dev.g000sha256.tdl.dto.ChatEventMemberJoined
import dev.g000sha256.tdl.dto.ChatEventMemberJoinedByInviteLink
import dev.g000sha256.tdl.dto.ChatEventMemberJoinedByRequest
import dev.g000sha256.tdl.dto.ChatEventMemberLeft
import dev.g000sha256.tdl.dto.ChatEventMemberPromoted
import dev.g000sha256.tdl.dto.ChatEventMemberRestricted
import dev.g000sha256.tdl.dto.ChatEventMessageDeleted
import dev.g000sha256.tdl.dto.ChatEventMessageEdited
import dev.g000sha256.tdl.dto.ChatEventMessagePinned
import dev.g000sha256.tdl.dto.ChatEventMessageUnpinned
import dev.g000sha256.tdl.dto.ChatEventSlowModeDelayChanged
import dev.g000sha256.tdl.dto.ChatEventTitleChanged
import dev.g000sha256.tdl.dto.ChatEventUsernameChanged
import dev.g000sha256.tdl.dto.ChatBoostSourceGiftCode
import dev.g000sha256.tdl.dto.ChatBoostSourceGiveaway
import dev.g000sha256.tdl.dto.ChatBoostSourcePremium
import dev.g000sha256.tdl.dto.ChatStatisticsChannel
import dev.g000sha256.tdl.dto.ChatStatisticsSupergroup
import dev.g000sha256.tdl.dto.ChatTypeSupergroup
import dev.g000sha256.tdl.dto.PublicChatTypeHasUsername
import dev.g000sha256.tdl.dto.MessageSenderChat
import dev.g000sha256.tdl.dto.MessageSenderUser

/** Что произошло в журнале действий — укрупнённые категории для значков и фильтра. */
enum class AdminEventKind { MEMBERS, MESSAGES, SETTINGS, LINKS, OTHER }

data class AdminLogEntry(
    val id: Long,
    val date: Int,
    val actor: String,
    val text: String,
    val kind: AdminEventKind,
)

data class JoinRequestItem(
    val userId: Long,
    val name: String,
    val username: String?,
    val bio: String,
    val date: Int,
)

data class InviteLinkItem(
    val link: String,
    val name: String,
    val date: Int,
    val expirationDate: Int,
    /** 0 — без ограничения. */
    val memberLimit: Int,
    val memberCount: Int,
    val pendingRequests: Int,
    val createsJoinRequest: Boolean,
    val isPrimary: Boolean,
    val isRevoked: Boolean,
)

data class StatItem(val title: String, val value: Double, val previous: Double, val growthPercent: Double)

data class BoostInfo(
    val level: Int,
    val boosts: Int,
    val currentLevelBoosts: Int,
    /** 0 — достигнут максимальный уровень. */
    val nextLevelBoosts: Int,
    val url: String,
)

/** Статистика и бусты; каждая часть может быть недоступна (нужны права админа, мало подписчиков). */
data class ChatStatsResult(val items: List<StatItem>, val boost: BoostInfo?)

/** Ряд графика статистики: [color] — ARGB, [values] идут по [StatGraph.xs]. */
data class GraphSeries(val name: String, val color: Int, val values: List<Double>)

/** График статистики: [xs] — метки времени в мс (или номера точек), [isBar] — столбцы вместо линий. */
data class StatGraph(
    val title: String,
    val xs: List<Long>,
    val series: List<GraphSeries>,
    val isBar: Boolean,
    /** Столбцы друг на друге (сумма по ряду точек). */
    val stacked: Boolean = false,
    /** Круговой: доли рядов от суммы значений (языки, дни недели). */
    val pie: Boolean = false,
    /** Две шкалы: каждый ряд масштабируется по своему максимуму. */
    val yScaled: Boolean = false,
    /** Не пусто — по точке можно открыть подробный график (getStatisticalGraph с этим токеном). */
    val zoomToken: String = "",
    /** Это подробный график (по часам), а не исходный. */
    val zoomed: Boolean = false,
)

/** Откуда взялся буст. */
enum class BoosterKind { PREMIUM, GIFT, GIVEAWAY, UNCLAIMED }

data class BoosterItem(
    val id: String,
    val name: String,
    val kind: BoosterKind,
    /** Сколько бустов даёт этот источник. */
    val count: Int,
    val startDate: Int,
    val expirationDate: Int,
)

/** Предоплаченный розыгрыш, который ещё не запущен. */
/** Предоплаченный розыгрыш. [stars] > 0 — приз в звёздах (на всех победителей), иначе [premiumMonths] месяцев Premium. */
data class PrepaidGiveawayItem(
    val id: Long, val winners: Int, val boosts: Int, val paymentDate: Int,
    val premiumMonths: Int = 0, val stars: Long = 0L,
)

/** Подробности бустов канала или группы (вкладка «Бусты»). */
data class BoostDetails(
    val info: BoostInfo,
    val premiumMembers: Int,
    val premiumPercent: Double,
    val giftBoosts: Int,
    val prepaid: List<PrepaidGiveawayItem>,
    val boosters: List<BoosterItem>,
    val totalBoosters: Int,
    /** Мой буст уже стоит на этом чате. */
    val boostedByMe: Boolean,
)

/** Чат, связанный как обсуждение (для канала — группа, для группы — канал). */
data class DiscussionChatItem(val chatId: Long, val title: String)

/**
 * Связь канала с группой обсуждения. [isChannel] — открытый чат канал; [linked] — связанный чат или null.
 * Для обычных групп и личных чатов связи нет, поэтому [GroupAdminRepository.discussionInfo] вернёт null.
 */
data class DiscussionInfo(val isChannel: Boolean, val linked: DiscussionChatItem?)

/** Публичный чат, созданный пользователем (экран «Мои публичные каналы»). */
data class PublicChatItem(
    val chatId: Long,
    val title: String,
    val username: String?,
    val isChannel: Boolean,
)

/** Срок действия новой ссылки. */
enum class LinkLifetime(val label: String, val seconds: Int) {
    FOREVER("Бессрочно", 0),
    HOUR("1 час", 3600),
    DAY("1 день", 86_400),
    WEEK("1 неделя", 604_800),
}

/**
 * Управление группой или каналом: журнал действий админов, заявки на вступление, пригласительные ссылки
 * и медленный режим. Порт ChannelAdminLogActivity, MemberRequestsActivity, ManageLinksActivity и
 * части ChatEditActivity из Telegram для Android.
 */
class GroupAdminRepository(private val telegram: TelegramClient) {
    private val client get() = telegram.client

    /** Цвета и эмодзи-фоны канала с уровнями бустов (вкладка «Вид»). */
    val appearance = ChannelAppearanceRepository(telegram)

    /** Допустимые задержки медленного режима, сек (как в Telegram). */
    val slowModeSteps: List<Int> = listOf(0, 10, 30, 60, 300, 900, 3600)

    private val nameCache = java.util.concurrent.ConcurrentHashMap<Long, String>()

    /** Имя пользователя; неудачный запрос в кэш не попадает, чтобы заглушка не прилипла навсегда. */
    private suspend fun userName(userId: Long): String {
        nameCache[userId]?.let { return it }
        val user = try {
            client.getUser(userId = userId).getOrThrow()
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            return "Пользователь"
        }
        val name = "${user.firstName} ${user.lastName}".trim().ifEmpty { "Пользователь" }
        nameCache[userId] = name
        return name
    }

    private suspend fun senderName(sender: Any?): String = when (sender) {
        is MessageSenderUser -> userName(sender.userId)
        is MessageSenderChat -> runCatching { client.getChat(chatId = sender.chatId).getOrThrow().title }
            .getOrDefault("Чат")
        else -> "Кто-то"
    }

    // ── Журнал действий ──────────────────────────────────────────────────────────────────────────

    /** Страница журнала: события новее [fromEventId] не включаются, 0 — с самых свежих. */
    suspend fun adminLog(chatId: Long, fromEventId: Long = 0L, query: String = ""): List<AdminLogEntry> {
        val events = client.getChatEventLog(
            chatId = chatId,
            query = query,
            fromEventId = fromEventId,
            limit = 50,
            filters = null,
            userIds = longArrayOf(),
        ).getOrThrow().events.toList()
        return events.map { toEntry(it) }
    }

    private suspend fun toEntry(event: ChatEvent): AdminLogEntry {
        val actor = senderName(event.memberId)
        val (text, kind) = when (val a = event.action) {
            is ChatEventMessageDeleted -> "удалил(а) сообщение" to AdminEventKind.MESSAGES
            is ChatEventMessageEdited -> "изменил(а) сообщение" to AdminEventKind.MESSAGES
            is ChatEventMessagePinned -> "закрепил(а) сообщение" to AdminEventKind.MESSAGES
            is ChatEventMessageUnpinned -> "открепил(а) сообщение" to AdminEventKind.MESSAGES
            is ChatEventMemberJoined -> "вступил(а) в чат" to AdminEventKind.MEMBERS
            is ChatEventMemberJoinedByInviteLink -> "вступил(а) по ссылке" to AdminEventKind.MEMBERS
            is ChatEventMemberJoinedByRequest -> "принят(а) по заявке" to AdminEventKind.MEMBERS
            is ChatEventMemberLeft -> "покинул(а) чат" to AdminEventKind.MEMBERS
            is ChatEventMemberInvited -> "пригласил(а) ${userName(a.userId)}" to AdminEventKind.MEMBERS
            is ChatEventMemberPromoted -> "изменил(а) права ${userName(a.userId)}" to AdminEventKind.MEMBERS
            is ChatEventMemberRestricted -> "изменил(а) ограничения для ${senderName(a.memberId)}" to AdminEventKind.MEMBERS
            is ChatEventTitleChanged -> "переименовал(а) чат: «${a.newTitle}»" to AdminEventKind.SETTINGS
            is ChatEventDescriptionChanged -> "изменил(а) описание" to AdminEventKind.SETTINGS
            is ChatEventUsernameChanged -> "изменил(а) адрес чата" to AdminEventKind.SETTINGS
            is ChatEventSlowModeDelayChanged ->
                (if (a.newSlowModeDelay == 0) "выключил(а) медленный режим"
                else "включил(а) медленный режим: ${formatDelay(a.newSlowModeDelay)}") to AdminEventKind.SETTINGS
            is ChatEventInviteLinkEdited -> "изменил(а) пригласительную ссылку" to AdminEventKind.LINKS
            is ChatEventInviteLinkRevoked -> "отозвал(а) пригласительную ссылку" to AdminEventKind.LINKS
            is ChatEventInviteLinkDeleted -> "удалил(а) пригласительную ссылку" to AdminEventKind.LINKS
            else -> "выполнил(а) действие (${a.javaClass.simpleName.removePrefix("ChatEvent")})" to AdminEventKind.OTHER
        }
        return AdminLogEntry(event.id, event.date, actor, text, kind)
    }

    // ── Заявки на вступление ─────────────────────────────────────────────────────────────────────

    suspend fun joinRequests(chatId: Long): List<JoinRequestItem> {
        val requests = client.getChatJoinRequests(
            chatId = chatId,
            inviteLink = "",
            query = "",
            limit = 100,
        ).getOrThrow().requests.toList()
        return requests.map { r ->
            val user = runCatching { client.getUser(userId = r.userId).getOrThrow() }.getOrNull()
            JoinRequestItem(
                userId = r.userId,
                name = user?.let { "${it.firstName} ${it.lastName}".trim() } ?: "Пользователь",
                username = user?.usernames?.activeUsernames?.firstOrNull(),
                bio = r.bio,
                date = r.date,
            )
        }
    }

    suspend fun processJoinRequest(chatId: Long, userId: Long, approve: Boolean) {
        client.processChatJoinRequest(chatId = chatId, userId = userId, approve = approve).getOrThrow()
    }

    // ── Пригласительные ссылки ───────────────────────────────────────────────────────────────────

    suspend fun inviteLinks(chatId: Long, revoked: Boolean): List<InviteLinkItem> {
        val me = client.getMe().getOrThrow().id
        return client.getChatInviteLinks(
            chatId = chatId,
            creatorUserId = me,
            isRevoked = revoked,
            offsetDate = 0,
            offsetInviteLink = "",
            limit = 100,
        ).getOrThrow().inviteLinks.toList().map { l ->
            InviteLinkItem(
                link = l.inviteLink,
                name = l.name,
                date = l.date,
                expirationDate = l.expirationDate,
                memberLimit = l.memberLimit,
                memberCount = l.memberCount,
                pendingRequests = l.pendingJoinRequestCount,
                createsJoinRequest = l.createsJoinRequest,
                isPrimary = l.isPrimary,
                isRevoked = l.isRevoked,
            )
        }
    }

    suspend fun createInviteLink(
        chatId: Long,
        name: String,
        lifetime: LinkLifetime,
        memberLimit: Int,
        createsJoinRequest: Boolean,
    ) {
        val expiration = if (lifetime.seconds == 0) 0 else (System.currentTimeMillis() / 1000).toInt() + lifetime.seconds
        client.createChatInviteLink(
            chatId = chatId,
            name = name,
            expirationDate = expiration,
            memberLimit = if (createsJoinRequest) 0 else memberLimit,
            createsJoinRequest = createsJoinRequest,
        ).getOrThrow()
    }

    suspend fun revokeInviteLink(chatId: Long, link: String) {
        client.revokeChatInviteLink(chatId = chatId, inviteLink = link).getOrThrow()
    }

    suspend fun deleteRevokedInviteLink(chatId: Long, link: String) {
        client.deleteRevokedChatInviteLink(chatId = chatId, inviteLink = link).getOrThrow()
    }

    // ── Медленный режим ──────────────────────────────────────────────────────────────────────────

    /** Текущая задержка медленного режима; для не-супергрупп — null (режим недоступен). */
    suspend fun slowModeDelay(chatId: Long): Int? {
        val type = client.getChat(chatId = chatId).getOrThrow().type as? ChatTypeSupergroup ?: return null
        if (type.isChannel) return null
        return client.getSupergroupFullInfo(supergroupId = type.supergroupId).getOrThrow().slowModeDelay
    }

    suspend fun setSlowModeDelay(chatId: Long, seconds: Int) {
        client.setChatSlowModeDelay(chatId = chatId, slowModeDelay = seconds).getOrThrow()
    }

    // ── Группа обсуждения ────────────────────────────────────────────────────────────────────────

    private suspend fun chatTitle(chatId: Long): String =
        runCatching { client.getChat(chatId = chatId).getOrThrow().title }.getOrDefault("Чат")

    /** Связанный чат канала или супергруппы; для остальных типов чатов — null. */
    suspend fun discussionInfo(chatId: Long): DiscussionInfo? {
        val type = client.getChat(chatId = chatId).getOrThrow().type as? ChatTypeSupergroup ?: return null
        val linkedId = client.getSupergroupFullInfo(supergroupId = type.supergroupId).getOrThrow().linkedChatId
        val linked = if (linkedId != 0L) DiscussionChatItem(linkedId, chatTitle(linkedId)) else null
        return DiscussionInfo(isChannel = type.isChannel, linked = linked)
    }

    /** Группы, которые можно привязать к каналу как обсуждение (нужны права администратора в группе). */
    suspend fun suitableDiscussionChats(): List<DiscussionChatItem> =
        client.getSuitableDiscussionChats().getOrThrow().chatIds.toList()
            .map { DiscussionChatItem(it, chatTitle(it)) }

    /** Привязать группу [discussionChatId] к каналу [channelId]; 0 — отвязать текущую. */
    suspend fun setDiscussionGroup(channelId: Long, discussionChatId: Long) {
        client.setChatDiscussionGroup(chatId = channelId, discussionChatId = discussionChatId).getOrThrow()
    }

    // ── Мои публичные чаты ───────────────────────────────────────────────────────────────────────

    /** Каналы и группы с публичным адресом, которыми вы владеете (getCreatedPublicChats). */
    suspend fun createdPublicChats(): List<PublicChatItem> =
        client.getCreatedPublicChats(type = PublicChatTypeHasUsername()).getOrThrow().chatIds.toList().map { id ->
            val chat = client.getChat(chatId = id).getOrThrow()
            val type = chat.type
            val username = (type as? ChatTypeSupergroup)?.let {
                runCatching { client.getSupergroup(supergroupId = it.supergroupId).getOrThrow() }
                    .getOrNull()?.usernames?.activeUsernames?.firstOrNull()
            }
            PublicChatItem(
                chatId = id,
                title = chat.title,
                username = username,
                isChannel = (type as? ChatTypeSupergroup)?.isChannel == true,
            )
        }

    // ── Статистика и бусты ───────────────────────────────────────────────────────────────────────

    /** Числовая статистика и статус бустов. Графики (асинхронные токены TDLib) пока не переносились. */
    suspend fun stats(chatId: Long): ChatStatsResult {
        var firstError: Exception? = null
        val items = try {
            when (val st = client.getChatStatistics(chatId = chatId, isDark = false).getOrThrow()) {
                is ChatStatisticsChannel -> listOf(
                    StatItem("Подписчики", st.memberCount.value, st.memberCount.previousValue, st.memberCount.growthRatePercentage),
                    StatItem("Просмотры сообщения (в среднем)", st.meanMessageViewCount.value, st.meanMessageViewCount.previousValue, st.meanMessageViewCount.growthRatePercentage),
                    StatItem("Репосты сообщения (в среднем)", st.meanMessageShareCount.value, st.meanMessageShareCount.previousValue, st.meanMessageShareCount.growthRatePercentage),
                    StatItem("Реакции на сообщение (в среднем)", st.meanMessageReactionCount.value, st.meanMessageReactionCount.previousValue, st.meanMessageReactionCount.growthRatePercentage),
                    StatItem("Просмотры истории (в среднем)", st.meanStoryViewCount.value, st.meanStoryViewCount.previousValue, st.meanStoryViewCount.growthRatePercentage),
                    StatItem("Включённые уведомления, %", st.enabledNotificationsPercentage, 0.0, 0.0),
                )
                is ChatStatisticsSupergroup -> listOf(
                    StatItem("Участники", st.memberCount.value, st.memberCount.previousValue, st.memberCount.growthRatePercentage),
                    StatItem("Сообщения", st.messageCount.value, st.messageCount.previousValue, st.messageCount.growthRatePercentage),
                    StatItem("Читатели", st.viewerCount.value, st.viewerCount.previousValue, st.viewerCount.growthRatePercentage),
                    StatItem("Авторы", st.senderCount.value, st.senderCount.previousValue, st.senderCount.growthRatePercentage),
                )
                else -> emptyList()
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            firstError = e
            emptyList()
        }
        val boost = try {
            val b = client.getChatBoostStatus(chatId = chatId).getOrThrow()
            BoostInfo(b.level, b.boostCount, b.currentLevelBoostCount, b.nextLevelBoostCount, b.boostUrl)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            if (items.isEmpty()) throw firstError ?: e
            null
        }
        if (items.isEmpty() && boost == null) throw firstError ?: IllegalStateException("Статистика недоступна")
        return ChatStatsResult(items, boost)
    }

    /**
     * Графики статистики. Часть графиков приходит сразу (StatisticalGraphData), часть — токеном (StatisticalGraphAsync):
     * для неё запрашиваем getStatisticalGraph. Недоступные или не разобравшиеся графики пропускаются.
     */
    suspend fun graphs(chatId: Long): List<StatGraph> {
        val st = runCatching { client.getChatStatistics(chatId = chatId, isDark = false).getOrThrow() }.getOrNull()
            ?: return emptyList()
        val wanted: List<Pair<String, dev.g000sha256.tdl.dto.StatisticalGraph>> = when (st) {
            is ChatStatisticsChannel -> listOf(
                "Подписчики" to st.memberCountGraph,
                "Подписки и отписки" to st.joinGraph,
                "Уведомления" to st.muteGraph,
                "Взаимодействия с сообщениями" to st.messageInteractionGraph,
                "Реакции на сообщения" to st.messageReactionGraph,
                "Просмотры по часам" to st.viewCountByHourGraph,
                "Просмотры по источникам" to st.viewCountBySourceGraph,
                "Подписки по источникам" to st.joinBySourceGraph,
                "Языки подписчиков" to st.languageGraph,
                "Взаимодействия с историями" to st.storyInteractionGraph,
                "Реакции на истории" to st.storyReactionGraph,
                "Instant View" to st.instantViewInteractionGraph,
            )
            is ChatStatisticsSupergroup -> listOf(
                "Участники" to st.memberCountGraph,
                "Вступления" to st.joinGraph,
                "Активность по дням" to st.dayGraph,
                "Активность по неделям" to st.weekGraph,
                "Действия" to st.actionGraph,
                "Вступления по источникам" to st.joinBySourceGraph,
                "Языки участников" to st.languageGraph,
                "Сообщения по типам" to st.messageContentGraph,
            )
            else -> emptyList()
        }
        return kotlinx.coroutines.coroutineScope {
            wanted.map { (title, g) -> async { resolveGraph(chatId, title, g) } }.awaitAll().filterNotNull()
        }
    }

    /** Берёт данные графика (сразу или по токену) и разбирает их; null — график недоступен или не разобрался. */
    private suspend fun resolveGraph(chatId: Long, title: String, g: dev.g000sha256.tdl.dto.StatisticalGraph): StatGraph? {
        val data = when (g) {
            is dev.g000sha256.tdl.dto.StatisticalGraphData -> g
            is dev.g000sha256.tdl.dto.StatisticalGraphAsync ->
                runCatching { client.getStatisticalGraph(chatId = chatId, token = g.token, x = 0L).getOrThrow() }.getOrNull()
                    as? dev.g000sha256.tdl.dto.StatisticalGraphData
            else -> null
        } ?: return null
        return runCatching { parseGraph(title, data.jsonData, data.zoomToken) }.getOrNull()
    }

    /** Подробный график для точки [x] (метка времени из [StatGraph.xs]); null — сервер не дал. */
    suspend fun zoomGraph(chatId: Long, graph: StatGraph, x: Long): StatGraph? {
        if (graph.zoomToken.isEmpty()) return null
        val data = runCatching { client.getStatisticalGraph(chatId = chatId, token = graph.zoomToken, x = x).getOrThrow() }
            .getOrNull() as? dev.g000sha256.tdl.dto.StatisticalGraphData ?: return null
        return runCatching { parseGraph(graph.title, data.jsonData, data.zoomToken)?.copy(zoomed = true, zoomToken = "") }.getOrNull()
    }

    /** Графики одного сообщения канала: взаимодействия и реакции. Ошибка — если статистика сообщения недоступна. */
    suspend fun messageGraphs(chatId: Long, messageId: Long): List<StatGraph> {
        val st = client.getMessageStatistics(chatId = chatId, messageId = messageId, isDark = false).getOrThrow()
        return kotlinx.coroutines.coroutineScope {
            listOf("Просмотры и репосты" to st.messageInteractionGraph, "Реакции" to st.messageReactionGraph)
                .map { (t, g) -> async { resolveGraph(chatId, t, g) } }.awaitAll().filterNotNull()
        }
    }

    /** Графики одной истории: взаимодействия и реакции. */
    suspend fun storyGraphs(chatId: Long, storyId: Int): List<StatGraph> {
        val st = client.getStoryStatistics(chatId = chatId, storyId = storyId, isDark = false).getOrThrow()
        return kotlinx.coroutines.coroutineScope {
            listOf("Просмотры и репосты" to st.storyInteractionGraph, "Реакции" to st.storyReactionGraph)
                .map { (t, g) -> async { resolveGraph(chatId, t, g) } }.awaitAll().filterNotNull()
        }
    }

    /** JSON графика Telegram: columns [["x", ...], ["y0", ...]], types, names, colors, stacked, percentage, y_scaled. */
    private fun parseGraph(title: String, json: String, zoomToken: String = ""): StatGraph? {
        val o = org.json.JSONObject(json)
        val cols = o.getJSONArray("columns")
        val types = o.optJSONObject("types")
        val names = o.optJSONObject("names")
        val colors = o.optJSONObject("colors")
        var xs: List<Long> = emptyList()
        val series = mutableListOf<GraphSeries>()
        val palette = intArrayOf(0xFF3497ED.toInt(), 0xFF3DC23F.toInt(), 0xFFF34C44.toInt(), 0xFFE8AF14.toInt(), 0xFF9ED448.toInt())
        for (i in 0 until cols.length()) {
            val arr = cols.getJSONArray(i)
            val id = arr.getString(0)
            if (id == "x" || types?.optString(id) == "x") {
                xs = (1 until arr.length()).map { arr.getLong(it) }
            } else {
                val color = runCatching { android.graphics.Color.parseColor(colors?.optString(id).orEmpty()) }
                    .getOrDefault(palette[series.size % palette.size])
                series += GraphSeries(
                    name = names?.optString(id).orEmpty().ifBlank { id },
                    color = color,
                    values = (1 until arr.length()).map { arr.optDouble(it, 0.0) },
                )
            }
        }
        if (series.isEmpty()) return null
        if (xs.isEmpty()) xs = series[0].values.indices.map { it.toLong() }
        val firstId = (0 until cols.length()).map { cols.getJSONArray(it).getString(0) }.firstOrNull { it != "x" }
        val firstType = types?.optString(firstId.orEmpty())
        return StatGraph(
            title, xs, series,
            isBar = firstType == "bar",
            stacked = o.optBoolean("stacked", false),
            pie = o.optBoolean("percentage", false) && firstType == "area",
            yScaled = o.optBoolean("y_scaled", false),
            zoomToken = zoomToken,
        )
    }

    // ── Бусты ────────────────────────────────────────────────────────────────────────────────────

    /** Статус бустов, список бустеров и предоплаченные розыгрыши. Все обращения к DTO бустов — здесь. */
    suspend fun boostDetails(chatId: Long): BoostDetails {
        val b = client.getChatBoostStatus(chatId = chatId).getOrThrow()
        val found = runCatching { client.getChatBoosts(chatId = chatId, onlyGiftCodes = false, offset = "", limit = 50).getOrThrow() }
            .getOrNull()
        val boosters = found?.boosts.orEmpty().map { x ->
            val (kind, uid) = when (val src = x.source) {
                is ChatBoostSourcePremium -> BoosterKind.PREMIUM to src.userId
                is ChatBoostSourceGiftCode -> BoosterKind.GIFT to src.userId
                is ChatBoostSourceGiveaway -> (if (src.isUnclaimed) BoosterKind.UNCLAIMED else BoosterKind.GIVEAWAY) to src.userId
                else -> BoosterKind.PREMIUM to 0L
            }
            BoosterItem(x.id, if (uid != 0L) userName(uid) else "", kind, x.count, x.startDate, x.expirationDate)
        }
        return BoostDetails(
            info = BoostInfo(b.level, b.boostCount, b.currentLevelBoostCount, b.nextLevelBoostCount, b.boostUrl),
            premiumMembers = b.premiumMemberCount,
            premiumPercent = b.premiumMemberPercentage,
            giftBoosts = b.giftCodeBoostCount,
            prepaid = b.prepaidGiveaways.map {
                val prize = it.prize
                PrepaidGiveawayItem(
                    it.id, it.winnerCount, it.boostCount, it.paymentDate,
                    premiumMonths = (prize as? dev.g000sha256.tdl.dto.GiveawayPrizePremium)?.monthCount ?: 0,
                    stars = (prize as? dev.g000sha256.tdl.dto.GiveawayPrizeStars)?.starCount ?: 0L,
                )
            },
            boosters = boosters,
            totalBoosters = found?.totalCount ?: boosters.size,
            boostedByMe = b.appliedSlotIds.isNotEmpty(),
        )
    }

    /** Ставит свой буст на чат: берёт свободный слот или переносит буст с другого чата, если кулдаун прошёл. */
    suspend fun boost(chatId: Long) {
        val now = (System.currentTimeMillis() / 1000).toInt()
        val slots = client.getAvailableChatBoostSlots().getOrThrow().slots.toList()
        val slot = slots.firstOrNull { it.currentlyBoostedChatId == 0L }
            ?: slots.firstOrNull { it.currentlyBoostedChatId != chatId && it.cooldownUntilDate <= now }
            ?: throw IllegalStateException("Нет свободных бустов. Нужен Telegram Premium или подождите окончания ожидания.")
        client.boostChat(chatId = chatId, slotIds = intArrayOf(slot.slotId)).getOrThrow()
    }

    /**
     * Запускает предоплаченный розыгрыш подписчикам чата [chatId]. [selectionDate] — unix, сек (должна быть в будущем).
     * [starCount] — звёзды на всех победителей (0 — приз Premium); берётся из предоплаченного розыгрыша.
     * Покупка новых розыгрышей не поддержана (нужен Google Play Billing).
     */
    suspend fun launchGiveaway(
        chatId: Long,
        giveawayId: Long,
        winnerCount: Int,
        selectionDate: Int,
        onlyNewMembers: Boolean,
        publicWinners: Boolean,
        prize: String,
        starCount: Long = 0L,
    ) {
        client.launchPrepaidGiveaway(
            giveawayId = giveawayId,
            parameters = GiveawayParameters(
                boostedChatId = chatId,
                additionalChatIds = longArrayOf(),
                winnersSelectionDate = selectionDate,
                onlyNewMembers = onlyNewMembers,
                hasPublicWinners = publicWinners,
                countryCodes = emptyArray(),
                prizeDescription = prize,
            ),
            winnerCount = winnerCount,
            starCount = starCount,
        ).getOrThrow()
    }

    // ── Автоудаление сообщений ───────────────────────────────────────────────────────────────────

    /** Допустимые сроки автоудаления, сек (0 — выкл.; как в Telegram: сутки, неделя, месяц). */
    val autoDeleteSteps: List<Int> = listOf(0, 86_400, 604_800, 2_678_400)

    suspend fun autoDeleteTime(chatId: Long): Int = client.getChat(chatId = chatId).getOrThrow().messageAutoDeleteTime

    suspend fun setAutoDeleteTime(chatId: Long, seconds: Int) {
        client.setChatMessageAutoDeleteTime(chatId = chatId, messageAutoDeleteTime = seconds).getOrThrow()
    }

    companion object {
        fun formatAutoDelete(seconds: Int): String = when {
            seconds <= 0 -> "Выкл."
            seconds < 604_800 -> "1 день"
            seconds < 2_678_400 -> "1 нед."
            else -> "1 мес."
        }

        fun formatDelay(seconds: Int): String = when {
            seconds <= 0 -> "Выкл."
            seconds < 60 -> "$seconds с"
            seconds < 3600 -> "${seconds / 60} мин"
            else -> "${seconds / 3600} ч"
        }
    }
}
