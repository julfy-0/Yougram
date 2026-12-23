package app.yougram.feature.chat.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import app.yougram.core.i18n.UiText as Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.yougram.core.ui.component.FileAvatar
import app.yougram.feature.chat.data.ChatRepository.MentionCandidate
import app.yougram.feature.chat.data.FileState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow

@Composable
internal fun MentionSuggestions(input: ChatDraft, viewModel: ChatViewModel) {
    val token = input.token ?: return
    val hidden by viewModel.hiddenChatIds.collectAsState()
    var people by remember(viewModel) { mutableStateOf(emptyList<MentionCandidate>()) }
    val start = token.start == 0
    LaunchedEffect(viewModel, token.query, start) {
        if (token.query.isNotEmpty()) delay(140)
        people = try {
            viewModel.searchMentions(token.query, start)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            emptyList()
        }
    }
    val visible = remember(people, hidden, token.query) {
        people.filter { user ->
            user.userId !in hidden && (user.name.contains(token.query, ignoreCase = true) ||
                user.username?.contains(token.query, ignoreCase = true) == true)
        }
    }
    if (visible.isNotEmpty()) {
        key(token.query) { MentionList(visible, viewModel::fileState) { input.selectMention(token, it) } }
    }
}

/** Панель рисуется поверх общего стекла поля ввода. */
@Composable
internal fun MentionList(
    people: List<MentionCandidate>,
    fileState: (Int) -> Flow<FileState>,
    onPick: (MentionCandidate) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val ime = with(LocalDensity.current) { WindowInsets.ime.getBottom(this).toDp() }
    val space = LocalConfiguration.current.screenHeightDp.dp - ime
    val limit = (space - 290.dp).coerceIn(58.dp, 296.dp)
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
        shape = RoundedCornerShape(24.dp),
        color = scheme.surfaceContainerHigh.copy(alpha = 0.87f),
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val stacked = maxWidth < 352.dp || LocalDensity.current.fontScale > 1.15f
            MentionRows(people, fileState, onPick, stacked, Modifier.heightIn(max = limit))
        }
    }
}

@Composable
private fun MentionRows(
    people: List<MentionCandidate>,
    fileState: (Int) -> Flow<FileState>,
    onPick: (MentionCandidate) -> Unit,
    stacked: Boolean,
    modifier: Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    LazyColumn(modifier, contentPadding = PaddingValues(vertical = 4.dp)) {
        items(people, key = { it.userId }) { user ->
            Row(
                Modifier.fillMaxWidth().clickable { onPick(user) }
                    .heightIn(min = 48.dp).padding(horizontal = 12.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FileAvatar(
                    title = user.name, fileId = user.avatarFileId, fileState = fileState,
                    size = 36.dp, shape = CircleShape, enablePressScale = false,
                )
                Spacer(Modifier.width(12.dp))
                if (stacked) {
                    Column(Modifier.weight(1f)) {
                        Text(user.name, color = scheme.onSurface, fontSize = 16.sp,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (!user.username.isNullOrBlank()) {
                            Text("@${user.username}", color = scheme.onSurfaceVariant, fontSize = 14.sp,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                } else {
                    Text(
                        user.name, modifier = Modifier.weight(1f, fill = false),
                        color = scheme.onSurface, fontSize = 17.sp,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                    if (!user.username.isNullOrBlank()) {
                        Spacer(Modifier.width(10.dp))
                        Text(
                            "@${user.username}", modifier = Modifier.widthIn(max = 148.dp),
                            color = scheme.onSurfaceVariant.copy(alpha = 0.78f), fontSize = 16.sp,
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
