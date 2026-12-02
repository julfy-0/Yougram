package app.yougram.feature.settings.telegram

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import app.yougram.feature.settings.component.LocalExpressiveSettings
import app.yougram.feature.settings.component.SettingGroup
import app.yougram.feature.settings.component.SettingRow

@Composable
fun TelegramSettingsEntry(onClick: () -> Unit, modifier: Modifier = Modifier) {
    CompositionLocalProvider(LocalExpressiveSettings provides true) {
        SettingGroup(modifier) {
            item {
                SettingRow(
                    title = "Telegram",
                    subtitle = "Premium, Звёзды, Бизнес, Подарки, Помощь",
                    icon = Icons.Filled.Star,
                    onClick = onClick,
                )
            }
        }
    }
}