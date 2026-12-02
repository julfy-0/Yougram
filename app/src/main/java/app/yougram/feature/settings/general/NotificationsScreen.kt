@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.yougram.feature.settings.general

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RingVolume
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import app.yougram.core.i18n.tr
import app.yougram.core.settings.SettingsRepository
import app.yougram.feature.settings.SettingsPage
import app.yougram.feature.settings.component.DangerButton
import app.yougram.feature.settings.component.ExpressiveChoiceSheet
import app.yougram.feature.settings.component.ExpressiveConfirmDialog
import app.yougram.feature.settings.component.ExpressiveSectionHeader
import app.yougram.feature.settings.component.ExpressiveStatusCard
import app.yougram.feature.settings.component.HubTile
import app.yougram.feature.settings.component.HubTileGrid
import app.yougram.feature.settings.component.LocalExpressiveSettings
import app.yougram.feature.settings.component.SettingGroup
import app.yougram.feature.settings.component.SettingRow
import app.yougram.feature.settings.component.SettingsFootnote
import app.yougram.feature.settings.component.SettingsPageColumn
import app.yougram.feature.settings.component.StatusChip
import app.yougram.feature.settings.component.SwitchRow

private val CallVibrationOptions = listOf("По умолчанию", "Выключено", "Короткий", "Длинный")
private val RingtoneOptions = listOf("По умолчанию", "Без звука")
private val RepeatOptions = listOf(0, 5, 10, 30, 60, 120, 240)

private fun repeatLabel(minutes: Int): String = when {
    minutes == 0 -> "Никогда"
    minutes < 60 -> tr("{0} мин", minutes)
    minutes == 60 -> "1 час"
    else -> tr("{0} ч", minutes / 60)
}

private fun enabledLabel(enabled: Boolean) = if (enabled) "Включены" else "Отключены"

private enum class NotificationDialog { CallVibration, Ringtone, Repeat, Reset }

@Composable
fun NotificationsScreen(
    settings: SettingsRepository,
    contentPadding: PaddingValues,
    onNavigate: (SettingsPage) -> Unit = {},
) {
    val n by settings.notifications.collectAsState()
    var dialog by remember { mutableStateOf<NotificationDialog?>(null) }

    CompositionLocalProvider(LocalExpressiveSettings provides true) {
        SettingsPageColumn(contentPadding) {
            // Сводка: сколько типов чатов сейчас присылают уведомления.
            val chips = listOf(
                StatusChip(tr("Личные"), n.privateChats),
                StatusChip(tr("Группы"), n.groups),
                StatusChip(tr("Каналы"), n.channels),
                StatusChip(tr("Истории"), n.stories),
                StatusChip(tr("Реакции"), n.reactions),
            )
            val done = chips.count { it.on }
            ExpressiveStatusCard(
                title = if (done == 0) tr("Уведомления отключены") else tr("Уведомления включены"),
                subtitle = tr("Включено: {0} из {1}", done, chips.size),
                icon = if (done == 0) Icons.Filled.NotificationsOff else Icons.Filled.NotificationsActive,
                polygon = if (done == 0) MaterialShapes.Cookie6Sided else MaterialShapes.SoftBurst,
                chips = chips,
            )

            ExpressiveSectionHeader("Уведомления из чатов")
            SettingGroup {
                item { SwitchRow("Личные чаты", n.privateChats, { v -> settings.updateNotifications { it.copy(privateChats = v) } }, subtitle = enabledLabel(n.privateChats), icon = Icons.Filled.Person) }
                item { SwitchRow("Группы", n.groups, { v -> settings.updateNotifications { it.copy(groups = v) } }, subtitle = enabledLabel(n.groups), icon = Icons.Filled.Group) }
                item { SwitchRow("Каналы", n.channels, { v -> settings.updateNotifications { it.copy(channels = v) } }, subtitle = enabledLabel(n.channels), icon = Icons.Filled.Campaign) }
                item { SwitchRow("Истории", n.stories, { v -> settings.updateNotifications { it.copy(stories = v) } }, subtitle = enabledLabel(n.stories), icon = Icons.Filled.AutoStories) }
                item { SwitchRow("Реакции", n.reactions, { v -> settings.updateNotifications { it.copy(reactions = v) } }, subtitle = enabledLabel(n.reactions), icon = Icons.Filled.Favorite) }
            }

            HubTileGrid(
                listOf(
                    HubTile(
                        title = "Исключения уведомлений",
                        subtitle = "Чаты с особыми настройками: личные, группы, каналы",
                        icon = Icons.Filled.NotificationsOff,
                        polygon = MaterialShapes.Clover4Leaf,
                        onClick = { onNavigate(SettingsPage.NotificationExceptions) },
                    ),
                ),
            )

            ExpressiveSectionHeader("Звонки")
            SettingGroup {
                item { SettingRow("Вибросигнал", icon = Icons.Filled.Vibration, value = CallVibrationOptions.getOrElse(n.callVibration) { CallVibrationOptions[0] }, onClick = { dialog = NotificationDialog.CallVibration }) }
                item { SettingRow("Рингтон", icon = Icons.Filled.RingVolume, value = RingtoneOptions.getOrElse(n.ringtone) { RingtoneOptions[0] }, onClick = { dialog = NotificationDialog.Ringtone }) }
            }

            ExpressiveSectionHeader("Счётчик сообщений")
            SettingGroup {
                item { SwitchRow("Показывать счётчик", n.showCounter, { v -> settings.updateNotifications { it.copy(showCounter = v) } }, icon = Icons.Filled.Tag) }
                item { SwitchRow("Чаты без уведомлений", n.countMuted, { v -> settings.updateNotifications { it.copy(countMuted = v) } }) }
                item { SwitchRow("Число сообщений", n.countMessages, { v -> settings.updateNotifications { it.copy(countMessages = v) } }) }
            }

            ExpressiveSectionHeader("В приложении")
            SettingGroup {
                item { SwitchRow("Звук", n.sound, { v -> settings.updateNotifications { it.copy(sound = v) } }, icon = Icons.Filled.VolumeUp) }
                item { SwitchRow("Вибросигнал", n.vibration, { v -> settings.updateNotifications { it.copy(vibration = v) } }, icon = Icons.Filled.Vibration) }
                item { SwitchRow("Показывать текст", n.preview, { v -> settings.updateNotifications { it.copy(preview = v) } }, icon = Icons.Filled.Visibility) }
                item { SwitchRow("Звук в чате", n.chatSound, { v -> settings.updateNotifications { it.copy(chatSound = v) } }) }
                item { SwitchRow("Всплывающие окна", n.popups, { v -> settings.updateNotifications { it.copy(popups = v) } }, subtitle = "Показывать всплывающие окна, когда приложение открыто.") }
            }

            ExpressiveSectionHeader("События")
            SettingGroup {
                item { SwitchRow("Контакт присоединился к Telegram", n.contactJoined, { v -> settings.updateNotifications { it.copy(contactJoined = v) } }, icon = Icons.Filled.PersonAdd) }
                item { SwitchRow("Закреплённые сообщения", n.pinnedMessages, { v -> settings.updateNotifications { it.copy(pinnedMessages = v) } }, icon = Icons.Filled.PushPin) }
            }

            ExpressiveSectionHeader("Надёжность доставки")
            SettingGroup {
                item { SwitchRow("Перезапуск при закрытии", n.restartOnClose, { v -> settings.updateNotifications { it.copy(restartOnClose = v) } }, subtitle = "Перезапускать приложение, если оно закрыто. Обеспечивает надёжность уведомлений.", icon = Icons.Filled.Replay) }
                item { SwitchRow("Фоновое соединение", n.backgroundConnection, { v -> settings.updateNotifications { it.copy(backgroundConnection = v) } }, subtitle = "Поддерживать минимальное фоновое соединение с Telegram, чтобы получать уведомления. Обеспечивает надёжность уведомлений.", icon = Icons.Filled.CloudSync) }
                item { SettingRow("Повтор уведомлений", icon = Icons.Filled.Repeat, value = repeatLabel(n.repeatMinutes), onClick = { dialog = NotificationDialog.Repeat }) }
            }

            DangerButton("Сбросить настройки уведомлений", Icons.Filled.Restore, onClick = { dialog = NotificationDialog.Reset })
            SettingsFootnote("Сбросятся все особые настройки уведомлений для отдельных контактов, групп и каналов.")
        }

        when (dialog) {
            NotificationDialog.CallVibration -> ExpressiveChoiceSheet(
                icon = Icons.Filled.Vibration,
                title = "Вибросигнал",
                options = CallVibrationOptions.indices.toList(),
                selected = n.callVibration,
                label = { CallVibrationOptions[it] },
                onSelect = { v -> settings.updateNotifications { it.copy(callVibration = v) }; dialog = null },
                onDismiss = { dialog = null },
            )
            NotificationDialog.Ringtone -> ExpressiveChoiceSheet(
                icon = Icons.Filled.RingVolume,
                title = "Рингтон",
                options = RingtoneOptions.indices.toList(),
                selected = n.ringtone,
                label = { RingtoneOptions[it] },
                onSelect = { v -> settings.updateNotifications { it.copy(ringtone = v) }; dialog = null },
                onDismiss = { dialog = null },
            )
            NotificationDialog.Repeat -> ExpressiveChoiceSheet(
                icon = Icons.Filled.Repeat,
                title = "Повтор уведомлений",
                options = RepeatOptions,
                selected = n.repeatMinutes,
                label = ::repeatLabel,
                onSelect = { v -> settings.updateNotifications { it.copy(repeatMinutes = v) }; dialog = null },
                onDismiss = { dialog = null },
            )
            NotificationDialog.Reset -> ExpressiveConfirmDialog(
                icon = Icons.Filled.Restore,
                title = "Сбросить настройки?",
                text = "Все настройки уведомлений вернутся к значениям по умолчанию.",
                confirmLabel = "Сбросить",
                onConfirm = { settings.resetNotifications(); dialog = null },
                onDismiss = { dialog = null },
            )
            null -> Unit
        }
    }
}