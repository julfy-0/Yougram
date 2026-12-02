package app.yougram.feature.chat.ui

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** Время сообщения поверх стикера без пузыря: полупрозрачная «таблетка». */
@Composable
fun StickerTimePill(
    time: String,
    edited: Boolean,
    showTicks: Boolean,
    read: Boolean,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = Color.Black.copy(alpha = 0.42f),
        contentColor = Color.White,
    ) {
        Row(
            Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (edited) {
                Text("изм.", style = MaterialTheme.typography.labelSmall)
                Spacer(Modifier.width(4.dp))
            }
            Text(time, style = MaterialTheme.typography.labelSmall)
            if (showTicks) {
                Spacer(Modifier.width(4.dp))
                Icon(
                    if (read) Icons.Filled.DoneAll else Icons.Filled.Done,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}
