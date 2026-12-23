package app.yougram.feature.chat.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.yougram.core.i18n.Text
import app.yougram.core.i18n.tr
import kotlinx.coroutines.delay

/** Плашка голосового или кружка, который продолжает играть после выхода из чата. */
@Composable
fun PlaybackMiniPlayer(modifier: Modifier = Modifier) {
    val current by AudioPlayback.current.collectAsState()
    val playing by AudioPlayback.playing.collectAsState()
    val video by AudioPlayback.video.collectAsState()
    val open by AudioPlayback.openChats.collectAsState()
    val source = if (current != null) AudioPlayback.sourceChat else null
    val visible = source != null && source !in open

    LaunchedEffect(visible, playing) {
        while (visible && playing) {
            AudioPlayback.tick()
            delay(100)
        }
    }

    AnimatedVisibility(
        visible = visible,
        modifier = modifier.statusBarsPadding().padding(top = 64.dp, start = 12.dp, end = 12.dp),
        enter = slideInVertically { -it / 2 } + fadeIn(),
        exit = slideOutVertically { -it / 2 } + fadeOut(),
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shadowElevation = 6.dp,
            modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth(),
        ) {
            Column {
                Row(Modifier.padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { AudioPlayback.pauseResume() }) {
                        if (playing) Icon(Icons.Rounded.Pause, tr("Пауза"))
                        else Icon(Icons.Rounded.PlayArrow, tr("Воспроизвести"))
                    }
                    Text(
                        if (video) "Видеосообщение" else "Голосовое сообщение",
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.weight(1f).padding(horizontal = 4.dp),
                        maxLines = 1,
                    )
                    IconButton(onClick = { AudioPlayback.stop() }) { Icon(Icons.Filled.Close, tr("Закрыть")) }
                }
                val progress by AudioPlayback.progress.collectAsState()
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(3.dp),
                )
                androidx.compose.foundation.layout.Spacer(Modifier.height(6.dp))
            }
        }
    }
}
