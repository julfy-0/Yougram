package app.yougram.feature.auth.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.yougram.core.i18n.Text
import app.yougram.core.ui.component.ExpressiveArtwork
import app.yougram.feature.splash.ui.YougramLogo

@Composable
internal fun AuthHeader(compact: Boolean, hasBackButton: Boolean) {
    val type = MaterialTheme.typography
    val colors = MaterialTheme.colorScheme
    if (compact) {
        Row(
            Modifier.padding(horizontal = if (hasBackButton) 44.dp else 0.dp).heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            YougramLogo(Modifier.size(44.dp))
            Text("Yougram", style = type.headlineSmallEmphasized, color = colors.onSurface)
        }
    } else {
        ExpressiveArtwork { YougramLogo(Modifier.size(100.dp)) }
        Spacer(Modifier.height(12.dp))
        Text("Yougram", style = type.displaySmallEmphasized, color = colors.onSurface)
        Spacer(Modifier.height(4.dp))
        Text(
            "Неофициальный клиент Telegram",
            style = type.bodyMedium,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
internal fun AuthFormTitle(title: String, subtitle: String? = null) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, style = MaterialTheme.typography.titleLargeEmphasized, textAlign = TextAlign.Center)
        if (subtitle != null) {
            Spacer(Modifier.height(4.dp))
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}
