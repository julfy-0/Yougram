@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.yougram.feature.settings.general

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import app.yougram.core.settings.SettingsRepository
import app.yougram.feature.settings.component.ExpressiveSectionHeader
import app.yougram.feature.settings.component.HubToggleCard
import app.yougram.feature.settings.component.LocalExpressiveSettings
import app.yougram.feature.settings.component.SettingGroup
import app.yougram.feature.settings.component.SettingRow
import app.yougram.feature.settings.component.SettingsFootnote
import app.yougram.feature.settings.component.SettingsPageColumn

@Composable
fun PowerSavingScreen(settings: SettingsRepository, contentPadding: PaddingValues) {
    val enabled by settings.powerSaving.collectAsState()

    CompositionLocalProvider(LocalExpressiveSettings provides true) {
        SettingsPageColumn(contentPadding) {
            HubToggleCard(
                title = "Режим энергосбережения",
                subtitle = if (enabled) "Включён: размытие отключено" else "Выключен",
                icon = Icons.Filled.BatterySaver,
                polygon = MaterialShapes.SoftBurst,
                checked = enabled,
                onCheckedChange = settings::setPowerSaving,
            )

            ExpressiveSectionHeader("Что отключается")
            SettingGroup {
                item { SettingRow("Размытие панелей", icon = Icons.Filled.BlurOn) }
                item { SettingRow("Размытие меню", icon = Icons.Filled.Menu) }
                item { SettingRow("Размытие фона под сообщениями", icon = Icons.Filled.Chat) }
            }
            SettingsFootnote("При выключении возвращается прежнее значение размытия из раздела «Внешний вид».")
        }
    }
}