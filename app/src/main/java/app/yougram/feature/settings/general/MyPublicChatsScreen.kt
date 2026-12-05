@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.yougram.feature.settings.general

import android.widget.Toast
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Group
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import app.yougram.core.i18n.tr
import app.yougram.feature.groupadmin.data.GroupAdminRepository
import app.yougram.feature.groupadmin.data.PublicChatItem
import app.yougram.feature.settings.component.ExpressiveEmptyState
import app.yougram.feature.settings.component.ExpressiveLoadingBox
import app.yougram.feature.settings.component.ExpressiveSectionHeader
import app.yougram.feature.settings.component.LocalExpressiveSettings
import app.yougram.feature.settings.component.SettingGroup
import app.yougram.feature.settings.component.SettingRow
import app.yougram.feature.settings.component.SettingsFootnote
import app.yougram.feature.settings.component.SettingsPageColumn

/**
 * «Мои публичные каналы» — чаты с публичным адресом, которыми вы владеете (аналог пункта из меню
 * создания чата в Telegram; getCreatedPublicChats). Нажатие открывает чат.
 */
@Composable
fun MyPublicChatsScreen(
    repository: GroupAdminRepository,
    contentPadding: PaddingValues,
    onOpenChat: (Long) -> Unit,
) {
    val context = LocalContext.current
    var items by remember { mutableStateOf<List<PublicChatItem>?>(null) }

    LaunchedEffect(Unit) {
        items = try {
            repository.createdPublicChats()
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            Toast.makeText(context, e.message ?: tr("Ошибка"), Toast.LENGTH_SHORT).show()
            emptyList()
        }
    }

    CompositionLocalProvider(LocalExpressiveSettings provides true) {
        SettingsPageColumn(contentPadding) {
            val list = items
            when {
                list == null -> ExpressiveLoadingBox()
                list.isEmpty() -> ExpressiveEmptyState(
                    polygon = MaterialShapes.Cookie9Sided,
                    icon = Icons.Filled.Campaign,
                    title = "Публичных чатов нет",
                    text = "Здесь появятся ваши каналы и группы с публичным адресом.",
                )
                else -> {
                    ExpressiveSectionHeader("Ваши публичные чаты", count = list.size)
                    SettingGroup {
                        list.forEach { chat ->
                            item {
                                SettingRow(
                                    title = chat.title,
                                    subtitle = chat.username?.let { "@$it" }
                                        ?: tr(if (chat.isChannel) "Канал" else "Группа"),
                                    icon = if (chat.isChannel) Icons.Filled.Campaign else Icons.Filled.Group,
                                    onClick = { onOpenChat(chat.chatId) },
                                )
                            }
                        }
                    }
                    SettingsFootnote("Чтобы привязать группу обсуждения или изменить настройки, откройте чат и выберите «Управление».")
                }
            }
        }
    }
}
