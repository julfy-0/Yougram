package app.yougram.feature.chat.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.yougram.core.i18n.Text
import app.yougram.core.i18n.tr
import app.yougram.core.ui.component.EmptyPanel

@Composable
internal fun EmptyConversation(modifier: Modifier, input: ChatDraft, canGreet: Boolean) {
    BoxWithConstraints(modifier.padding(horizontal = 28.dp), contentAlignment = Alignment.Center) {
        val greet = canGreet && input.text.isEmpty()
        if (maxHeight < 300.dp || androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.4f) {
            Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                Text("Здесь пока нет сообщений", modifier = Modifier.padding(16.dp))
            }
        } else {
            EmptyPanel(Icons.Filled.ChatBubble, "Здесь пока нет сообщений", Modifier.widthIn(max = 320.dp),
                actionLabel = if (greet) "Вставить «Привет!»" else null,
                onAction = { if (canGreet && input.text.isEmpty()) input.replace(tr("Привет!")) })
        }
    }
}
