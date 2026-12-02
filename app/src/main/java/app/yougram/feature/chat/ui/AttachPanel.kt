package app.yougram.feature.chat.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Article
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Poll
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.yougram.core.i18n.Text
import app.yougram.core.i18n.tr

private class AttachActionTile(val icon: ImageVector, val label: String, val onClick: () -> Unit)

/** Сколько плашек на одной странице: сетка 2 ряда × 3 колонки. */
private const val TILES_PER_PAGE = 6
private const val COLUMNS = 3

/**
 * Панель вложений: сетка 2×3, остальные кнопки — на следующих страницах, листаются вбок.
 * Живёт в нижней стеклянной панели.
 */
@Composable
fun AttachActionsPanel(
    onFile: () -> Unit,
    onMedia: () -> Unit,
    onPoll: () -> Unit,
    onLocation: () -> Unit,
    onVoice: () -> Unit,
    onRound: () -> Unit,
    onMusic: () -> Unit,
    onArticle: () -> Unit,
    onChecklist: () -> Unit,
    onContact: () -> Unit,
) {
    val tiles = listOf(
        AttachActionTile(Icons.Filled.AttachFile, tr("Файл"), onFile),
        AttachActionTile(Icons.Filled.Image, tr("Фото и видео"), onMedia),
        AttachActionTile(Icons.Filled.Poll, tr("Опрос"), onPoll),
        AttachActionTile(Icons.Filled.LocationOn, tr("Геопозиция"), onLocation),
        AttachActionTile(Icons.Filled.Mic, tr("Голосовое"), onVoice),
        AttachActionTile(Icons.Filled.Videocam, tr("Кружок"), onRound),
        // Вторая страница (листается вбок).
        AttachActionTile(Icons.Filled.MusicNote, tr("Музыка"), onMusic),
        AttachActionTile(Icons.AutoMirrored.Filled.Article, tr("Статья"), onArticle),
        AttachActionTile(Icons.Filled.Checklist, tr("Чек-лист"), onChecklist),
        AttachActionTile(Icons.Filled.Person, tr("Контакт"), onContact),
    )
    val pages = tiles.chunked(TILES_PER_PAGE)
    val pagerState = rememberPagerState(pageCount = { pages.size })
    val big = 24.dp
    val small = 6.dp
    val tileHeight = 84.dp
    val gap = 2.dp

    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
        ) { page ->
            // Соединённая группа: крупные скругления только по внешним углам, внутри малые, зазор 2dp.
            val rows = pages[page].chunked(COLUMNS)
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(gap),
            ) {
                // Всегда два ряда по три ячейки, чтобы плашки на неполной странице не растягивались.
                repeat(2) { r ->
                    val row = rows.getOrNull(r).orEmpty()
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                        repeat(COLUMNS) { c ->
                            val tile = row.getOrNull(c)
                            if (tile == null) {
                                Spacer(Modifier.weight(1f).height(tileHeight))
                            } else {
                                val top = r == 0
                                val bottom = r == 1 || rows.size == 1
                                val left = c == 0
                                val right = c == row.lastIndex
                                val shape = RoundedCornerShape(
                                    topStart = if (top && left) big else small,
                                    topEnd = if (top && right) big else small,
                                    bottomStart = if (bottom && left) big else small,
                                    bottomEnd = if (bottom && right) big else small,
                                )
                                Surface(
                                    onClick = tile.onClick,
                                    shape = shape,
                                    color = pickerChipColor(false),
                                    modifier = Modifier.weight(1f).height(tileHeight),
                                ) {
                                    Column(
                                        Modifier.fillMaxWidth().padding(vertical = 12.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center,
                                    ) {
                                        Icon(tile.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(26.dp))
                                        Spacer(Modifier.height(6.dp))
                                        Text(tile.label, style = MaterialTheme.typography.labelMedium, maxLines = 1, textAlign = TextAlign.Center)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        if (pages.size > 1) {
            Row(
                Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.Center,
            ) {
                repeat(pages.size) { i ->
                    val active = pagerState.currentPage == i
                    Box(
                        Modifier
                            .padding(horizontal = 3.dp)
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(
                                if (active) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f),
                            ),
                    )
                }
            }
        }
    }
}
