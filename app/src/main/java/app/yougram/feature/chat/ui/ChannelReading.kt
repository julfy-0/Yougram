package app.yougram.feature.chat.ui

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest

/** Visible area excludes both overlay bars. Reverse layout measures offsets up from the bottom. */
internal fun postVisible(offset: Int, size: Int, available: Int): Boolean {
    if (available <= 0 || size <= 0) return false
    val visible = minOf(offset + size, available) - maxOf(offset, 0)
    return visible * 2 >= minOf(size, available)
}

internal fun visiblePostIds(
    entries: List<ChatEntry>, keys: List<Pair<Int, Any>>, deleted: Set<Long>,
): List<Long> = buildList {
    for ((index, key) in keys) {
        val entry = entries.getOrNull(index) ?: continue
        if (entry.key != key || entry.message.isOutgoing) continue
        entry.ids.filterTo(this) { it !in deleted }
    }
}

@Composable
internal fun channelPositionReady(
    viewModel: ChatViewModel,
    state: ChatUiState,
    entries: List<ChatEntry>,
    list: LazyListState,
    unreadKey: Long?,
    barsMeasured: Boolean,
    jumping: Boolean,
): Boolean {
    var positioned by rememberSaveable(viewModel.chatId) { mutableStateOf(false) }
    if (!state.isChannel || state.loading) return !state.loading

    // Keep this in sync with rememberLazyListState across rotation and back navigation.
    val ready = positioned && !state.openingLink
    LaunchedEffect(viewModel, ready, barsMeasured, state.openingLink, unreadKey, jumping) {
        if (ready || !barsMeasured || state.openingLink || jumping) return@LaunchedEffect
        val index = if (viewModel.initialMessageId == 0L && unreadKey != null)
            entries.indexOfFirst { it.key == unreadKey } else -1
        if (index >= 0) {
            // Measure the actual row first. Posts can be shorter or taller than the viewport.
            list.scrollToItem(index)
            val layout = list.layoutInfo
            val row = layout.visibleItemsInfo.firstOrNull { it.key == unreadKey }
            val height = layout.viewportEndOffset - layout.afterContentPadding
            if (row != null && height > 0) list.scrollToItem(index, row.size - height)
        }
        positioned = true
    }

    val owner = LocalLifecycleOwner.current
    val rows by rememberUpdatedState(entries)
    val deleted by rememberUpdatedState(state.deletedIds)
    LaunchedEffect(owner, viewModel, ready, jumping) {
        if (!ready || jumping) return@LaunchedEffect
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            snapshotFlow {
                if (list.isScrollInProgress) return@snapshotFlow emptyList<Long>()
                val layout = list.layoutInfo
                val height = layout.viewportEndOffset - layout.afterContentPadding
                val keys = layout.visibleItemsInfo.mapNotNull {
                    if (postVisible(it.offset, it.size, height)) it.index to it.key else null
                }
                visiblePostIds(rows, keys, deleted)
            }.collectLatest { ids ->
                // Don't acknowledge rows that flashed by during a fling or a jump.
                delay(180)
                viewModel.channelPostsVisible(ids)
            }
        }
    }
    return ready
}
