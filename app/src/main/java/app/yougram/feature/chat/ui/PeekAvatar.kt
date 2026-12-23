package app.yougram.feature.chat.ui

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.yougram.core.i18n.Text
import app.yougram.core.i18n.tr
import app.yougram.core.ui.component.FileAvatar
import app.yougram.feature.chat.data.FileState
import kotlinx.coroutines.flow.Flow

@Composable
internal fun PeekAvatar(
    title: String, fileId: Int?, fileState: (Int) -> Flow<FileState>, size: Dp,
    onProfile: () -> Unit, onWrite: (() -> Unit)? = null,
) {
    var open by remember(fileId, title) { mutableStateOf(false) }
    FileAvatar(title, fileId, fileState, size = size, enablePressScale = false,
        modifier = Modifier.clip(CircleShape).combinedClickable(
            onClick = onProfile, onLongClick = { open = true }, onLongClickLabel = tr("Показать аватар"),
        ))
    if (!open) return
    var full by remember { mutableStateOf(false) }
    fun close() { if (full) full = false else open = false }
    Dialog(onDismissRequest = ::close, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black.copy(alpha = if (full) .94f else .38f))
            .clickable(interactionSource = null, indication = null, onClick = ::close),
            contentAlignment = Alignment.Center) {
            val small = minOf(250.dp, maxWidth - 64.dp, maxHeight - 130.dp).coerceAtLeast(48.dp)
            val side by animateDpAsState(if (full) minOf(maxWidth, maxHeight) else small,
                spring(dampingRatio = .92f, stiffness = 220f), label = "peek")
            val corner by animateDpAsState(if (full) 0.dp else 38.dp, label = "peekCorners")
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                val shape = RoundedCornerShape(corner.coerceAtLeast(0.dp))
                FileAvatar(title, fileId, fileState, size = side, shape = shape, enablePressScale = false,
                    modifier = Modifier.clip(shape).clickable { full = !full })
                if (!full) {
                    Text(title, Modifier.padding(12.dp), style = MaterialTheme.typography.titleMedium,
                        maxLines = 1, color = Color.White)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (onWrite != null) FilledTonalButton(onClick = { open = false; onWrite() }) {
                            Text(tr("Написать"))
                        }
                        FilledTonalButton(onClick = { open = false; onProfile() }) { Text(tr("Профиль")) }
                    }
                }
            }
        }
    }
}
