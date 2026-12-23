package app.yougram.feature.chat.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.yougram.core.i18n.Text
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

internal class PickerSection<T>(
    val id: String,
    val title: String,
    val initial: List<T>? = null,
    val load: suspend () -> List<T> = { emptyList() },
    val icon: @Composable (jump: () -> Unit) -> Unit,
)

/** One lazy grid. A set is requested only when its placeholder enters the viewport. */
@Composable
internal fun <T> PickerSections(
    sections: List<PickerSection<T>>,
    cell: Dp,
    modifier: Modifier,
    trailing: (@Composable () -> Unit)? = null,
    // В меню сообщения сетка продолжается под быстрыми реакциями без панели вкладок.
    leadingReactions: (LazyGridScope.() -> Unit)? = null,
    render: @Composable (T) -> Unit,
) {
    val loaded = remember { mutableStateMapOf<String, List<T>>() }
    val failures = remember { mutableStateMapOf<String, Boolean>() }
    val grid = rememberLazyGridState()
    val strip = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val starts = mutableListOf<Int>()
    var offset = 0
    for (section in sections) {
        starts.add(offset)
        offset += 1 + ((section.initial ?: loaded[section.id])?.size ?: 1).coerceAtLeast(1)
    }
    val active by remember(starts) {
        derivedStateOf { starts.indexOfLast { it <= grid.firstVisibleItemIndex }.coerceAtLeast(0) }
    }
    if (leadingReactions == null) LaunchedEffect(active) {
        if (strip.layoutInfo.visibleItemsInfo.none { it.index == active }) strip.animateScrollToItem(active)
    }
    Column(modifier) {
        if (leadingReactions == null) LazyRow(
            Modifier.fillMaxWidth().padding(vertical = 3.dp), state = strip,
            contentPadding = PaddingValues(horizontal = 10.dp), horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            itemsIndexed(sections, key = { _, section -> section.id }) { index, section ->
                val jump: () -> Unit = { scope.launch { grid.scrollToItem(starts[index]) } }
                SetChip(active == index, jump) { section.icon(jump) }
            }
            if (trailing != null) item { trailing() }
        }
        LazyVerticalGrid(
            state = grid, columns = GridCells.Adaptive(cell),
            modifier = Modifier.fillMaxWidth().weight(1f, fill = leadingReactions == null),
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
        ) {
            leadingReactions?.invoke(this)
            sections.forEach { section ->
                val values = section.initial ?: loaded[section.id]
                item(key = section.id, span = { GridItemSpan(maxLineSpan) }) {
                    Text(section.title, Modifier.padding(start = 8.dp, top = 7.dp, bottom = 6.dp),
                        style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (values.isNullOrEmpty()) {
                    item(key = section.id + ":status", span = { GridItemSpan(maxLineSpan) }) {
                        Box(Modifier.fillMaxWidth().height(cell), contentAlignment = Alignment.Center) {
                            when {
                                failures[section.id] == true -> TextButton(onClick = { failures.remove(section.id) }) { Text("Повторить") }
                                values == null -> {
                                    LaunchedEffect(section.id) {
                                        try {
                                            loaded[section.id] = section.load()
                                        } catch (e: CancellationException) {
                                            throw e
                                        } catch (_: Exception) {
                                            failures[section.id] = true
                                        }
                                    }
                                    Text("Загрузка…", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                else -> Text("Пока пусто", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                } else {
                    items(values.size, key = { section.id + ":" + it }) { index ->
                        Box(Modifier.fillMaxWidth().height(cell), contentAlignment = Alignment.Center) { render(values[index]) }
                    }
                }
            }
        }
    }
}
