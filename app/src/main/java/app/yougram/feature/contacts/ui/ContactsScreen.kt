package app.yougram.feature.contacts.ui

import app.yougram.core.ui.motionBlurVertical
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.People
import app.yougram.core.ui.component.EmptyPanel
import app.yougram.feature.settings.component.ConnectedChoiceGroup
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import app.yougram.core.ui.lazyItemAppear
import androidx.compose.foundation.shape.CircleShape
import app.yougram.core.ui.component.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import java.util.Locale
import androidx.compose.material3.Surface
import app.yougram.core.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.yougram.core.ui.DeviceTier
import app.yougram.core.ui.rememberDeviceTier
import app.yougram.core.settings.PlateArea
import app.yougram.core.ui.component.FileAvatar
import app.yougram.core.ui.glass.plateColor
import app.yougram.feature.chat.data.ContactItem
import app.yougram.feature.settings.component.segmentShape

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ContactsScreen(
    viewModel: ContactsViewModel,
    contentPadding: PaddingValues,
    onOpenChat: (Long) -> Unit,
    /** Строка поиска из нижней/верхней панели; пусто — показываем всех. */
    query: String = "",
) {
    val state by viewModel.state.collectAsState()
    val matches = remember(state.contacts, query) {
        val q = query.trim()
        if (q.isEmpty()) state.contacts else state.contacts.filter { it.name.contains(q, ignoreCase = true) }
    }
    var onlineOnly by rememberSaveable { mutableStateOf(false) }
    val contacts = remember(matches, onlineOnly) { if (onlineOnly) matches.filter { it.online } else matches }
    // Группы по первой букве (A–Я по алфавиту), всё остальное — в «#» в конце.
    val groups = remember(contacts) {
        contacts.sortedBy { it.name.lowercase(Locale.getDefault()) }
            .groupBy { c ->
                val ch = c.name.trim().firstOrNull()
                if (ch != null && ch.isLetter()) ch.uppercaseChar().toString() else "#"
            }
            .toList()
            .sortedWith(compareBy({ it.first == "#" }, { it.first }))
    }
    val motion = MaterialTheme.motionScheme
    val lowTier = rememberDeviceTier() == DeviceTier.Low
    val listState = rememberLazyListState()
    LaunchedEffect(query, onlineOnly) { listState.scrollToItem(0) }
    Box(Modifier.fillMaxSize()) {
        when {
            state.loading -> LoadingIndicator(Modifier.align(Alignment.Center), contained = true)
            else -> LazyColumn(
                Modifier.fillMaxSize().motionBlurVertical(),
                state = listState,
                contentPadding = PaddingValues(
                    start = 12.dp,
                    end = 12.dp,
                    top = contentPadding.calculateTopPadding(),
                    bottom = contentPadding.calculateBottomPadding(),
                ),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                if (matches.isNotEmpty()) item(key = "presence") {
                    ConnectedChoiceGroup(
                        options = listOf(false, true), selected = onlineOnly,
                        label = { if (it) "В сети" else "Все" },
                        onSelect = { onlineOnly = it },
                        modifier = Modifier.padding(vertical = 6.dp),
                    )
                }
                if (contacts.isEmpty()) item(key = "status") {
                    EmptyPanel(Icons.Filled.People, when {
                        state.error != null -> "Не удалось загрузить контакты"
                        query.isNotBlank() && matches.isEmpty() -> "Ничего не найдено"
                        matches.isNotEmpty() -> "Сейчас никого нет в сети"
                        else -> "Контактов пока нет"
                    }, Modifier.padding(top = 16.dp), error = state.error != null,
                        actionLabel = if (matches.isNotEmpty()) "Все контакты" else "Обновить",
                        onAction = { if (matches.isNotEmpty()) onlineOnly = false else viewModel.refresh() })
                }
                groups.forEach { (letter, group) ->
                    // Липкий заголовок-«таблетка» с буквой.
                    stickyHeader(key = "header-$letter") {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 4.dp),
                        ) {
                            Text(
                                letter,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelLargeEmphasized.copy(
                                    fontFamily = app.yougram.core.ui.theme.roundedFamilyFor(letter),
                                ),
                            )
                        }
                    }
                    itemsIndexed(group, key = { _, c -> c.id }) { index, contact ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .lazyItemAppear(listState, contact.id)
                                .then(
                                    if (lowTier) Modifier else Modifier.animateItem(
                                        fadeInSpec = motion.defaultEffectsSpec(),
                                        placementSpec = motion.defaultSpatialSpec(),
                                        fadeOutSpec = motion.fastEffectsSpec(),
                                    ),
                                ),
                            shape = segmentShape(index, group.size),
                            color = plateColor(PlateArea.Contacts),
                        ) {
                            ContactRow(contact, viewModel) { viewModel.openChat(contact.id, onOpenChat) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ContactRow(contact: ContactItem, viewModel: ContactsViewModel, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box {
            FileAvatar(title = contact.name, fileId = contact.avatarFileId, fileState = viewModel::fileState)
            if (contact.online) Box(Modifier.align(Alignment.BottomEnd).size(15.dp)
                .background(MaterialTheme.colorScheme.surface, CircleShape)
                .padding(2.dp).background(MaterialTheme.colorScheme.primary, CircleShape))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(contact.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                contact.statusText,
                style = MaterialTheme.typography.bodyMedium,
                color = if (contact.online) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}