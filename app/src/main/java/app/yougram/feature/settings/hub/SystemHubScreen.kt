@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.yougram.feature.settings.hub

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.DataUsage
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import app.yougram.feature.settings.SettingsPage
import app.yougram.feature.settings.component.ExpressiveSectionHeader
import app.yougram.feature.settings.component.HubTile
import app.yougram.feature.settings.component.HubTileGrid
import app.yougram.feature.settings.component.LocalExpressiveSettings
import app.yougram.feature.settings.component.SettingsFootnote
import app.yougram.feature.settings.component.SettingsPageColumn
import java.util.Locale

/** Вкладка «Система» в стиле Material 3 Expressive: плитки разделов вместо длинного списка. */
@Composable
fun SystemHubScreen(contentPadding: PaddingValues, onNavigate: (SettingsPage) -> Unit) {
    val language = Locale.getDefault().let { it.getDisplayLanguage(it).replaceFirstChar { c -> c.uppercase() } }
    CompositionLocalProvider(LocalExpressiveSettings provides true) {
        SettingsPageColumn(contentPadding) {
            ExpressiveSectionHeader("Данные и ресурсы")
            HubTileGrid(
                listOf(
                    HubTile(
                        title = "Данные и память",
                        subtitle = "Кэш, автозагрузка медиа, прокси",
                        icon = Icons.Filled.PieChart,
                        polygon = MaterialShapes.Cookie9Sided,
                        onClick = { onNavigate(SettingsPage.DataStorage) },
                    ),
                    HubTile(
                        title = "Использование сети",
                        subtitle = "Wi-Fi, мобильная сеть, звонки",
                        icon = Icons.Filled.DataUsage,
                        polygon = MaterialShapes.Clover4Leaf,
                        onClick = { onNavigate(SettingsPage.NetworkUsage) },
                    ),
                    HubTile(
                        title = "Энергосбережение",
                        subtitle = "Отключает размытие, чтобы экономить заряд",
                        icon = Icons.Filled.BatterySaver,
                        polygon = MaterialShapes.SoftBurst,
                        onClick = { onNavigate(SettingsPage.PowerSaving) },
                    ),
                ),
            )

            ExpressiveSectionHeader("Контент и язык")
            HubTileGrid(
                listOf(
                    HubTile(
                        title = "Стикеры и реакции",
                        subtitle = "Наборы, архив, быстрая реакция",
                        icon = Icons.Filled.EmojiEmotions,
                        polygon = MaterialShapes.Flower,
                        onClick = { onNavigate(SettingsPage.Stickers) },
                    ),
                    HubTile(
                        title = "Язык",
                        subtitle = language,
                        icon = Icons.Filled.Language,
                        polygon = MaterialShapes.Cookie6Sided,
                        onClick = { onNavigate(SettingsPage.Language) },
                    ),
                ),
            )
            SettingsFootnote("Здесь собраны настройки, которые влияют на память, трафик и заряд батареи.")
        }
    }
}