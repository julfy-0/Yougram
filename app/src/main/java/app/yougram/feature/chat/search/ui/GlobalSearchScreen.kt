package app.yougram.feature.chat.search.ui

import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import app.yougram.core.ui.theme.selectionInk
import app.yougram.core.ui.theme.selectionFill
import app.yougram.core.ui.motionBlurVertical
import android.text.format.DateUtils
import androidx.compose.foundation.clickable
import app.yougram.core.i18n.tr
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.foundation.layout.heightIn
import app.yougram.feature.chat.data.SearchKind
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import app.yougram.core.ui.component.EmptyPanel
import app.yougram.core.ui.component.SectionHeading
import app.yougram.feature.chat.data.ChatItem
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import app.yougram.core.ui.component.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import app.yougram.core.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.yougram.core.ui.component.FileAvatar
import app.yougram.core.ui.component.highlightMatches
import app.yougram.feature.chat.data.FileState
import app.yougram.feature.chat.data.SearchChatHit
import app.yougram.feature.chat.data.SearchMessageHit
import app.yougram.feature.settings.component.segmentShape
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.flow.Flow

/**
 * Результаты поиска поверх списка чатов: свои чаты, контакты, глобальный поиск по публичным чатам и сообщения.
 * Отступы [contentPadding] учитывают панели, под которыми прокручивается список.
 */
@Composable
fun GlobalSearchScreen(
    viewModel: GlobalSearchViewModel,
    query: String,
    contentPadding: PaddingValues,
    fileState: (Int) -> Flow<FileState>,
    onOpenChat: (Long) -> Unit,
    onOpenProfile: (Long) -> Unit,
    onOpenMessage: (chatId: Long, messageId: Long) -> Unit,
    modifier: Modifier = Modifier,
    onCreate: (Boolean) -> Unit = {},
) {
    val openLink = app.yougram.core.ui.component.LocalOpenLink.current
    val openApp = app.yougram.feature.miniapp.ui.LocalOpenMiniApp.current
    var section by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(SearchSection.Chats) }
    val discover = section == SearchSection.Channels || section == SearchSection.Apps
    val frequent by androidx.compose.runtime.produceState<List<SearchChatHit>?>(null, viewModel, discover, query.isBlank()) {
        if (discover && query.isBlank() && value == null) {
            value = try { viewModel.frequentChannelsAndBots() }
            catch (e: kotlinx.coroutines.CancellationException) { throw e }
            catch (_: Exception) { emptyList() }
        }
    }
    LaunchedEffect(query, section) {
        if (query.isBlank() && section.ordinal > SearchSection.Media.ordinal) section = SearchSection.Chats
        else viewModel.search(query, section)
    }
    val raw by viewModel.state.collectAsState()
    val hidden by viewModel.hiddenIds.collectAsState()
    val chats = if (query.isBlank() && section == SearchSection.Chats)
        viewModel.visibleChats.collectAsState().value else emptyList()
    val recent = remember(chats, hidden) {
        val pinned = pinnedSearchChats(chats, hidden)
        val rest = chats.filter { it.id !in hidden && it.order != 0L && it.archiveOrder == 0L }
            .sortedByDescending { it.lastMessageDate }.take(18)
        (pinned + rest).distinctBy { it.id }.map { SearchChatHit(it.id, it.title, it.lastMessage, it.avatarFileId) }
    }
    val state = remember(raw, hidden, query, section, recent, frequent) {
        when {
            discover && query.isBlank() -> GlobalSearchState(chats = frequent.orEmpty(), loadingPeople = frequent == null)
                .withoutHidden(hidden).forSection(section)
            query.isBlank() && section == SearchSection.Chats -> GlobalSearchState(chats = recent)
            raw.query != query.trim() || raw.section != section -> GlobalSearchState(loadingPeople = true)
            else -> raw.withoutHidden(hidden).forSection(section)
        }
    }
    val quick = if (section == SearchSection.Chats || discover) state.chats.ifEmpty { state.global } else emptyList()
    val openResult: (Long) -> Unit = { id ->
        val result = if (section == SearchSection.Apps) state.chats.firstOrNull { it.chatId == id && it.hasApp } else null
        if (result == null) onOpenChat(id)
        else openApp(app.yougram.feature.miniapp.ui.MiniAppRequest(id, id, botName = result.title, fromLink = true))
    }
    val listState = rememberLazyListState()
    val highlight = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)

    LaunchedEffect(query, section) { listState.scrollToItem(0) }
    val loading = state.loadingPeople || state.loadingMessages
    LazyColumn(
        modifier = modifier.fillMaxSize().motionBlurVertical(),
        state = listState,
        contentPadding = PaddingValues(
            start = 12.dp,
            end = 12.dp,
            top = contentPadding.calculateTopPadding(),
            bottom = contentPadding.calculateBottomPadding(),
        ),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        item(key = "sections") {
            SearchTabs(section, query.isNotBlank()) { section = it }
        }
        if (quick.isNotEmpty()) item(key = "quick-$section") {
            QuickChats(quick, fileState, openResult)
        }
        if (discover && query.isBlank()) item(key = "create") {
            androidx.compose.material3.TextButton(onClick = {
                if (section == SearchSection.Apps) openLink("https://t.me/BotFather") else onCreate(true)
            }) { Text(if (section == SearchSection.Apps) "Создать бота" else "Создать канал") }
        }
        if (state.isEmpty && !state.canLoadMore) {
            item(key = "status") {
                Box(Modifier.fillMaxWidth().padding(top = 16.dp), contentAlignment = Alignment.Center) {
                    when {
                        loading -> LoadingIndicator(contained = true)
                        state.error != null -> EmptyPanel(Icons.Filled.Search, "Не удалось выполнить поиск",
                            error = true, actionLabel = "Повторить", onAction = { viewModel.search(query, section) })
                        discover -> EmptyPanel(Icons.Filled.Campaign, if (query.isBlank()) section.label else "Ничего не найдено",
                            description = "Введите название или @username в поиске.")
                        section == SearchSection.Media -> EmptyPanel(Icons.Filled.Search, "Фото и видео не найдены")
                        query.isBlank() -> EmptyPanel(Icons.Filled.Search, "Поиск",
                            description = "Введите имя, @username или текст сообщения.")
                        else -> EmptyPanel(Icons.Filled.Search, "Ничего не найдено",
                            description = "Проверьте написание или сократите запрос.",
                            actionLabel = if (section != SearchSection.Chats) "Искать везде" else null,
                            onAction = { section = SearchSection.Chats })
                    }
                }
            }
        }
        chatSection("chats", if (discover) section.label else if (query.isBlank()) "Недавние чаты" else "Ваши чаты", state.chats, fileState, openResult, onOpenProfile)
        chatSection("contacts", "Контакты", state.contacts, fileState, onOpenChat, onOpenProfile)
        chatSection("global", if (discover) "Боты" else "Глобальный поиск", state.global, fileState, onOpenChat, onOpenProfile)
        if (state.messages.isNotEmpty()) {
            item(key = "messages-title") { SectionHeading(if (section == SearchSection.Media) "Фото и видео" else "Сообщения") }
            itemsIndexed(
                state.messages,
                key = { _, hit -> "m-${hit.chatId}-${hit.messageId}" },
            ) { index, hit ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = segmentShape(index, state.messages.size),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    if (hit.previewId != null) LaunchedEffect(hit.previewId) {
                        try { viewModel.thumbnail(hit.previewId) }
                        catch (e: kotlinx.coroutines.CancellationException) { throw e }
                        catch (_: Exception) { /* The message can still be opened without its thumbnail. */ }
                    }
                    MessageHitRow(hit, state.query, highlight, fileState, onOpenProfile) { onOpenMessage(hit.chatId, hit.messageId) }
                }
            }
        }
        if (state.canLoadMore && !state.loadingMessages) {
            item(key = "more-messages") {
                LaunchedEffect(Unit) { viewModel.loadMoreMessages() }
            }
        }
        if (state.loadingMessages && state.messages.isNotEmpty()) {
            item(key = "more-loader") {
                Box(Modifier.fillMaxWidth().padding(12.dp), contentAlignment = Alignment.Center) {
                    LoadingIndicator(Modifier.size(24.dp))
                }
            }
        }
    }
}

private fun LazyListScope.chatSection(
    key: String,
    title: String,
    hits: List<SearchChatHit>,
    fileState: (Int) -> Flow<FileState>,
    onOpenChat: (Long) -> Unit,
    onOpenProfile: (Long) -> Unit,
) {
    if (hits.isEmpty()) return
    item(key = "$key-title") { SectionHeading(title, hits.size) }
    itemsIndexed(hits, key = { _, hit -> "$key-${hit.chatId}" }) { index, hit ->
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = segmentShape(index, hits.size),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            ChatHitRow(hit, fileState, onOpenProfile) { onOpenChat(hit.chatId) }
        }
    }
}

internal fun pinnedSearchChats(chats: List<ChatItem>, hidden: Set<Long>) = chats.filter {
    it.id !in hidden && it.order != 0L && it.archiveOrder == 0L && 0 in it.pinnedLists
}

@Composable
private fun ChatHitRow(hit: SearchChatHit, fileState: (Int) -> Flow<FileState>, onOpenProfile: (Long) -> Unit, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FileAvatar(title = hit.title, fileId = hit.avatarFileId, fileState = fileState, size = 44.dp,
            modifier = Modifier.clickable(onClickLabel = tr("Открыть профиль")) { onOpenProfile(hit.chatId) })
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(hit.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (hit.subtitle.isNotEmpty()) {
                Text(
                    hit.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun MessageHitRow(
    hit: SearchMessageHit,
    query: String,
    highlight: Color,
    fileState: (Int) -> Flow<FileState>,
    onOpenProfile: (Long) -> Unit,
    onClick: () -> Unit,
) {
    val body = remember(hit, query, highlight) {
        buildAnnotatedString {
            if (hit.author.isNotEmpty()) {
                pushStyle(SpanStyle(fontWeight = FontWeight.Medium))
                append(hit.author + ": ")
                pop()
            }
            append(snippet(hit.text, query))
        }.highlightMatches(query, highlight)
    }
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (hit.previewId != null) {
            FileAvatar(title = hit.chatTitle, fileId = hit.previewId, fileState = fileState, size = 52.dp,
                shape = RoundedCornerShape(12.dp))
        } else FileAvatar(title = hit.chatTitle.ifEmpty { "?" }, fileId = hit.avatarFileId, fileState = fileState, size = 44.dp,
            modifier = Modifier.clickable(onClickLabel = tr("Открыть профиль")) { onOpenProfile(hit.chatId) })
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    hit.chatTitle,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    formatHitDate(hit.date),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Обрезает длинный текст так, чтобы найденное слово оказалось в начале видимой части. */
private fun snippet(text: String, query: String): String {
    val flat = text.replace('\n', ' ')
    val i = flat.indexOf(query.trim(), ignoreCase = true)
    return if (i > 40) "…" + flat.substring(i - 24) else flat
}

private fun formatHitDate(date: Int): String {
    val millis = date * 1000L
    return if (DateUtils.isToday(millis)) {
        DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(millis))
    } else {
        DateFormat.getDateInstance(DateFormat.SHORT).format(Date(millis))
    }
}

internal fun GlobalSearchState.filtered(filter: Int): GlobalSearchState {
    if (filter !in 1..4) return this
    return copy(
        chats = if (filter == 1) chats else emptyList(),
        contacts = if (filter == 2) contacts else emptyList(),
        global = if (filter == 3) global else emptyList(),
        messages = if (filter == 4) messages else emptyList(),
        loadingPeople = filter != 4 && loadingPeople,
        loadingMessages = filter == 4 && loadingMessages,
        canLoadMore = filter == 4 && canLoadMore,
    )
}

internal fun GlobalSearchState.discovery(): GlobalSearchState {
    val hits = (chats + contacts + global).distinctBy { it.chatId }
    return copy(
        chats = hits.filter { it.kind == SearchKind.Channel },
        contacts = emptyList(),
        global = hits.filter { it.kind == SearchKind.Bot },
        messages = emptyList(), loadingMessages = false, canLoadMore = false,
    )
}

internal fun GlobalSearchState.forSection(section: SearchSection): GlobalSearchState = when (section) {
    SearchSection.Chats -> this
    SearchSection.Media, SearchSection.Messages -> filtered(4)
    SearchSection.Contacts -> filtered(2)
    SearchSection.Public -> filtered(3)
    SearchSection.Channels -> discovery().copy(global = emptyList())
    SearchSection.Apps -> {
        val bots = discovery().global
        copy(chats = bots.filter { it.hasApp }, contacts = emptyList(), global = bots.filterNot { it.hasApp },
            messages = emptyList(), loadingMessages = false, canLoadMore = false)
    }
}

@Composable
internal fun SearchTabs(section: SearchSection, extra: Boolean, select: (SearchSection) -> Unit) {
    val tabs = if (extra) SearchSection.entries else SearchSection.entries.take(4)
    val scroll = rememberScrollState()
    var viewport by androidx.compose.runtime.remember { androidx.compose.runtime.mutableIntStateOf(0) }
    val centers = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateMapOf<SearchSection, Int>() }
    val center = centers[section]
    androidx.compose.runtime.LaunchedEffect(section, center, viewport) {
        if (center == null || viewport == 0) return@LaunchedEffect
        scroll.animateScrollTo((center - viewport / 2).coerceAtLeast(0))
    }
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .onSizeChanged { viewport = it.width }
            .horizontalScroll(scroll),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        tabs.forEach { tab ->
            app.yougram.feature.main.ui.FolderChip(
                text = tab.label,
                selected = tab == section,
                unread = 0,
                first = tab == tabs.first(),
                last = tab == tabs.last(),
                modifier = Modifier.onGloballyPositioned {
                    centers[tab] = it.positionInParent().x.toInt() + it.size.width / 2
                },
            ) { select(tab) }
        }
    }
}

@Composable
internal fun QuickChats(hits: List<SearchChatHit>, files: (Int) -> Flow<FileState>, open: (Long) -> Unit) {
    LazyRow(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        items(hits, key = { it.chatId }) { hit ->
            Surface(onClick = { open(hit.chatId) }, shape = RoundedCornerShape(16.dp), color = Color.Transparent) {
                Column(Modifier.width(78.dp).padding(vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    FileAvatar(hit.title, hit.avatarFileId, files, size = 56.dp, shape = CircleShape)
                    Text(hit.title, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}