package app.yougram.feature.chat.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.yougram.core.i18n.tr
import app.yougram.feature.chat.data.DeliveryState
import app.yougram.feature.chat.data.MessageItem

internal fun ChatUiState.withOutboxRead(last: Long, timestamp: Int): ChatUiState {
    if (last <= lastReadOutboxId) return this
    if (timestamp <= 0) return copy(lastReadOutboxId = last)
    val fresh = messages.filter {
        it.isOutgoing && it.delivery == DeliveryState.Sent &&
            it.id > lastReadOutboxId && it.id <= last && it.id !in readAt
    }.associate { it.id to timestamp }
    return copy(lastReadOutboxId = last, readAt = readAt + fresh)
}

internal fun ChatUiState.isRead(message: MessageItem): Boolean =
    message.isOutgoing && message.delivery == DeliveryState.Sent &&
        ((readAt[message.id] ?: 0) > 0 || message.id in 1L..lastReadOutboxId)

@Composable
internal fun MessageReceipt(
    delivery: DeliveryState, read: Boolean, ink: Color, onMedia: Boolean = false, solid: Boolean = false,
) {
    val muted = if (solid) ink else ink.copy(alpha = .6f)
    when (delivery) {
        DeliveryState.Sending -> {
            val label = tr("Отправляется")
            Box(Modifier.size(11.dp).border(1.5.dp, muted, CircleShape)
                .semantics { contentDescription = label })
        }
        DeliveryState.Failed -> Icon(Icons.Filled.Error, tr("Ошибка отправки"), Modifier.size(15.dp),
            if (onMedia) ink else MaterialTheme.colorScheme.error)
        DeliveryState.Sent -> Icon(
            if (read) Icons.Rounded.DoneAll else Icons.Rounded.Check,
            if (read) tr("Прочитано") else tr("Отправлено"),
            Modifier.size(15.dp),
            if (solid) ink else if (read) ink.copy(alpha = .95f) else muted,
        )
    }
}
