@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.yougram.feature.settings.telegram

import app.yougram.core.i18n.tr
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.QuestionMark
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import app.yougram.core.i18n.Text
import app.yougram.core.ui.component.Button
import app.yougram.core.ui.component.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withLink
import app.yougram.feature.settings.SettingsHomeViewModel
import app.yougram.feature.settings.SettingsPage
import app.yougram.feature.settings.component.ExpressiveSectionHeader
import app.yougram.feature.settings.component.HubTile
import app.yougram.feature.settings.component.HubTileGrid
import app.yougram.feature.settings.component.LocalExpressiveSettings
import app.yougram.feature.settings.component.SettingGroup
import app.yougram.feature.settings.component.SettingRow
import app.yougram.feature.settings.component.SettingsPageColumn
import app.yougram.feature.settings.component.ToneBadge

/** Вкладка «Telegram» в стиле Material 3 Expressive: плитки Premium, Звёзды, Бизнес, подарок и справка. */
@Composable
fun TelegramHubScreen(
    viewModel: SettingsHomeViewModel,
    contentPadding: PaddingValues,
    onNavigate: (SettingsPage) -> Unit,
    onOpenChat: (Long) -> Unit,
    onGift: () -> Unit,
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    var askDialog by remember { mutableStateOf(false) }

    val openUrl = { url: String ->
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Exception) {
            Toast.makeText(context, tr("Не удалось открыть ссылку"), Toast.LENGTH_SHORT).show()
        }
    }
    LaunchedEffect(state.error) {
        state.error?.let { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
    }

    CompositionLocalProvider(LocalExpressiveSettings provides true) {
        SettingsPageColumn(contentPadding) {
            ExpressiveSectionHeader("Возможности Telegram")
            HubTileGrid(
                listOf(
                    HubTile(
                        title = "Telegram Premium",
                        subtitle = "Больше лимитов и эксклюзивных функций",
                        icon = Icons.Filled.Star,
                        polygon = MaterialShapes.Cookie9Sided,
                        onClick = { onNavigate(SettingsPage.Premium) },
                    ),
                    HubTile(
                        title = "Звёзды Telegram",
                        subtitle = "Оплата в мини-приложениях",
                        icon = Icons.Filled.Star,
                        polygon = MaterialShapes.Sunny,
                        onClick = { onNavigate(SettingsPage.Stars) },
                    ),
                    HubTile(
                        title = "Telegram для бизнеса",
                        subtitle = "Адрес, часы работы, автоответы",
                        icon = Icons.Filled.Storefront,
                        polygon = MaterialShapes.Clover4Leaf,
                        onClick = { onNavigate(SettingsPage.Business) },
                    ),
                    HubTile(
                        title = "Эмодзи-статус",
                        subtitle = "Значок рядом с именем (Premium)",
                        icon = Icons.Filled.EmojiEmotions,
                        polygon = MaterialShapes.Cookie6Sided,
                        onClick = { onNavigate(SettingsPage.EmojiStatus) },
                    ),
                    HubTile(
                        title = "Цвета профиля и имени",
                        subtitle = "Цвет имени и фон профиля (Premium)",
                        icon = Icons.Filled.Palette,
                        polygon = MaterialShapes.Sunny,
                        onClick = { onNavigate(SettingsPage.AccentColors) },
                    ),
                    HubTile(
                        title = "Паспорт",
                        subtitle = "Личные данные и документы",
                        icon = Icons.Filled.Badge,
                        polygon = MaterialShapes.Clover4Leaf,
                        onClick = { onNavigate(SettingsPage.Passport) },
                    ),
                    HubTile(
                        title = "Отправить подарок",
                        subtitle = "Выберите друга из контактов",
                        icon = Icons.Filled.CardGiftcard,
                        polygon = MaterialShapes.Flower,
                        onClick = onGift,
                    ),
                ),
            )

            ExpressiveSectionHeader("Помощь")
            SettingGroup {
                item { SettingRow("Задать вопрос", icon = Icons.Filled.ChatBubble, onClick = { askDialog = true }) }
                item { SettingRow("Вопросы о Telegram", icon = Icons.Filled.QuestionMark, onClick = { openUrl("https://telegram.org/faq") }) }
                item { SettingRow("Возможности Telegram", icon = Icons.Filled.Lightbulb, onClick = { openUrl("https://telegram.org/tour") }) }
                item { SettingRow("Политика конфиденциальности", icon = Icons.Filled.VerifiedUser, onClick = { openUrl("https://telegram.org/privacy") }) }
            }
        }

        if (askDialog) {
            val scheme = MaterialTheme.colorScheme
            val linkColor = scheme.primary
            AlertDialog(
                onDismissRequest = { askDialog = false },
                shape = RoundedCornerShape(32.dp),
                icon = {
                    ToneBadge(
                        polygon = MaterialShapes.Cookie6Sided,
                        icon = Icons.Filled.ChatBubble,
                        container = scheme.primaryContainer,
                        content = scheme.onPrimaryContainer,
                        size = 64.dp,
                        iconSize = 30.dp,
                    )
                },
                title = { Text("Задать вопрос") },
                text = {
                    Text(
                        buildAnnotatedString {
                            append(tr("Поддержкой Telegram занимаются волонтёры. Мы стараемся отвечать как можно быстрее, однако иногда приходится немного подождать.\n\nОзнакомьтесь с "))
                            withLink(LinkAnnotation.Url("https://telegram.org/faq", TextLinkStyles(SpanStyle(color = linkColor)))) {
                                append(tr("частыми вопросами о Telegram"))
                            }
                            append(tr(": там есть важные советы по устранению неисправностей и ответы на подробные вопросы."))
                        },
                        color = scheme.onSurfaceVariant,
                    )
                },
                confirmButton = {
                    Button(onClick = {
                        askDialog = false
                        viewModel.openSupport(onOpenChat)
                    }) { Text("Спросить") }
                },
                dismissButton = { TextButton(onClick = { askDialog = false }) { Text("Отмена") } },
            )
        }
    }
}