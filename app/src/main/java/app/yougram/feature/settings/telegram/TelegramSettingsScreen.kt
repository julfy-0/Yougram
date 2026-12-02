@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package app.yougram.feature.settings.telegram

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.QuestionMark
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import app.yougram.core.i18n.Text
import app.yougram.core.i18n.tr
import app.yougram.feature.settings.component.ExpressiveSectionHeader
import app.yougram.feature.settings.component.HubTile
import app.yougram.feature.settings.component.HubTileGrid
import app.yougram.feature.settings.component.LocalExpressiveSettings
import app.yougram.feature.settings.component.SettingGroup
import app.yougram.feature.settings.component.SettingRow
import app.yougram.feature.settings.component.SettingsPageColumn

/** Отдельная страница «Telegram» (со своей верхней панелью) в стиле Material 3 Expressive. */
@Composable
fun TelegramSettingsScreen(
    onBack: () -> Unit,
    onOpenPremium: () -> Unit,
    onOpenStars: () -> Unit,
    onOpenBusiness: () -> Unit,
    onSendGift: () -> Unit,
    onAskQuestion: () -> Unit,
) {
    val uri = LocalUriHandler.current
    Scaffold(
        topBar = {
            TopAppBar(
                modifier = Modifier.clip(app.yougram.core.ui.glass.TopBarShape),
                colors = TopAppBarDefaults.topAppBarColors(containerColor = app.yougram.core.ui.glass.barTint()),
                title = { Text("Telegram") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("Назад"))
                    }
                },
            )
        },
    ) { padding ->
        CompositionLocalProvider(LocalExpressiveSettings provides true) {
            SettingsPageColumn(padding) {
                ExpressiveSectionHeader("Возможности Telegram")
                HubTileGrid(
                    listOf(
                        HubTile(
                            title = "Telegram Premium",
                            subtitle = "Больше лимитов и эксклюзивных функций",
                            icon = Icons.Filled.Star,
                            polygon = MaterialShapes.Cookie9Sided,
                            onClick = onOpenPremium,
                        ),
                        HubTile(
                            title = "Звёзды Telegram",
                            subtitle = "Оплата в мини-приложениях",
                            icon = Icons.Filled.Star,
                            polygon = MaterialShapes.Sunny,
                            onClick = onOpenStars,
                        ),
                        HubTile(
                            title = "Telegram для бизнеса",
                            subtitle = "Адрес, часы работы, автоответы",
                            icon = Icons.Filled.Storefront,
                            polygon = MaterialShapes.Clover4Leaf,
                            onClick = onOpenBusiness,
                        ),
                        HubTile(
                            title = "Отправить подарок",
                            subtitle = "Выберите друга из контактов",
                            icon = Icons.Filled.CardGiftcard,
                            polygon = MaterialShapes.Flower,
                            onClick = onSendGift,
                        ),
                    ),
                )

                ExpressiveSectionHeader("Помощь")
                SettingGroup {
                    item { SettingRow("Задать вопрос", icon = Icons.Filled.ChatBubble, onClick = onAskQuestion) }
                    item { SettingRow("Вопросы о Telegram", icon = Icons.Filled.QuestionMark, onClick = { uri.openUri("https://telegram.org/faq") }) }
                    item { SettingRow("Возможности Telegram", icon = Icons.Filled.Lightbulb, onClick = { uri.openUri("https://telegram.org/tour") }) }
                    item { SettingRow("Политика конфиденциальности", icon = Icons.Filled.VerifiedUser, onClick = { uri.openUri("https://telegram.org/privacy") }) }
                }
            }
        }
    }
}