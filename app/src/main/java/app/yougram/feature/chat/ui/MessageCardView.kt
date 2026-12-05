package app.yougram.feature.chat.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.yougram.core.i18n.Text
import app.yougram.feature.chat.data.MessageCard
import app.yougram.feature.chat.data.MessageCardKind

/** Контакт, кубик, игра, счёт, история, подарок и чек-лист внутри пузыря сообщения. */
@Composable
fun MessageCardView(
    card: MessageCard,
    onOpenProfile: (Long) -> Unit,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val muted = LocalContentColor.current.copy(alpha = 0.7f)

    when (card.kind) {
        MessageCardKind.DICE -> Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
            Text(card.icon, fontSize = 72.sp)
            if (card.subtitle.isNotEmpty()) {
                Text(card.subtitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
        }

        MessageCardKind.CHECKLIST -> Column(
            modifier.widthIn(min = 200.dp, max = 280.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(card.title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
            card.items.forEach { (text, done) ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                    Text(if (done) "☑" else "☐", style = MaterialTheme.typography.bodyLarge)
                    Text(
                        text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (done) muted else androidx.compose.ui.graphics.Color.Unspecified,
                    )
                }
            }
        }

        else -> {
            val clickable = card.kind == MessageCardKind.CONTACT || onClick != null
            Row(
                modifier
                    .widthIn(min = 200.dp, max = 280.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .then(
                        if (clickable) Modifier.clickable {
                            if (onClick != null) onClick()
                            else if (card.userId > 0) onOpenProfile(card.userId)
                            else if (card.phone.isNotBlank()) {
                                try {
                                    context.startActivity(
                                        Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + card.phone))
                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                    )
                                } catch (_: ActivityNotFoundException) {
                                }
                            }
                        } else Modifier,
                    )
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(44.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    val glyph = when (card.kind) {
                        MessageCardKind.CONTACT -> card.title.firstOrNull { it.isLetterOrDigit() }?.uppercase() ?: "👤"
                        else -> card.icon
                    }
                    Text(glyph, fontSize = 20.sp, color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
                Column(Modifier.weight(1f, fill = false)) {
                    Text(card.title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, maxLines = 2)
                    if (card.subtitle.isNotBlank()) {
                        Text(card.subtitle, style = MaterialTheme.typography.bodySmall, color = muted, maxLines = 3)
                    }
                }
            }
        }
    }
}
