@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.yougram.feature.settings.privacy

import android.widget.Toast
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Laptop
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.size
import app.yougram.core.i18n.Localization
import app.yougram.core.i18n.tr
import app.yougram.core.settings.MapPreview
import app.yougram.core.settings.SettingsRepository
import app.yougram.feature.account.data.PrivacyDetail
import app.yougram.feature.account.data.PrivacyKey
import app.yougram.feature.account.data.PrivacyLevel
import app.yougram.feature.security.data.AppLock
import app.yougram.feature.settings.SettingsDetailsViewModel
import app.yougram.feature.settings.SettingsPage
import app.yougram.feature.settings.component.ExpressiveChoiceSheet
import app.yougram.feature.settings.component.ExpressiveConfirmDialog
import app.yougram.feature.settings.component.ExpressiveEditDialog
import app.yougram.feature.settings.component.ExpressiveSectionHeader
import app.yougram.feature.settings.component.HubTile
import app.yougram.feature.settings.component.HubTileGrid
import app.yougram.feature.settings.component.LocalExpressiveSettings
import app.yougram.feature.settings.component.SettingGroup
import app.yougram.feature.settings.component.SettingRow
import app.yougram.feature.settings.component.SettingsFootnote
import app.yougram.feature.settings.component.SettingsPageColumn
import app.yougram.feature.settings.component.SwitchRow
import kotlin.math.roundToInt

private enum class PrivacyDialog { Password, AutoDelete, Email, Ttl, PaymentData, ImportedContacts, MapPreview }

private val AutoDeleteOptions = listOf(0, 86_400, 604_800, 2_678_400)
private val TtlOptionsDays = listOf(30, 90, 180, 365, 548, 730)

/**
 * Аккаунт и приватность в стиле Material 3 Expressive: вход и пароли, быстрые плитки
 * («Устройства», «Чёрный список», «Сайты»), кто видит данные, контакты, секретные чаты, автоудаление.
 */
@Composable
fun PrivacyScreen(
    viewModel: SettingsDetailsViewModel,
    appLock: AppLock,
    settings: SettingsRepository,
    contentPadding: PaddingValues,
    onNavigate: (SettingsPage) -> Unit,
) {
    CompositionLocalProvider(LocalExpressiveSettings provides true) {
        PrivacyContent(viewModel, settings, contentPadding, onNavigate)
    }
}

@Composable
private fun PrivacyContent(
    viewModel: SettingsDetailsViewModel,
    settings: SettingsRepository,
    contentPadding: PaddingValues,
    onNavigate: (SettingsPage) -> Unit,
) {
    val state by viewModel.state.collectAsState()
    val prefs by settings.privacyPrefs.collectAsState()
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        viewModel.loadPrivacy()
        viewModel.loadSecurity()
        viewModel.loadSessions()
    }
    var dialog by remember { mutableStateOf<PrivacyDialog?>(null) }
    var editing by remember { mutableStateOf<PrivacyKey?>(null) }
    val sec = state.security
    fun toast(text: String) = Toast.makeText(context, text, Toast.LENGTH_SHORT).show()

    SettingsPageColumn(contentPadding) {
        // --- Вход и пароли ---
        ExpressiveSectionHeader("Вход и пароли")
        SettingGroup {
            item {
                SettingRow(
                    "Облачный пароль",
                    subtitle = when (sec.hasPassword) {
                        true -> "Включена двухэтапная проверка"
                        false -> "Рекомендуем включить: защитит вход с нового устройства"
                        null -> null
                    },
                    icon = Icons.Filled.VerifiedUser,
                    value = onOff(sec.hasPassword),
                    onClick = { dialog = PrivacyDialog.Password },
                )
            }
            item {
                SettingRow(
                    "Почта для входа",
                    subtitle = sec.loginEmail?.ifEmpty { "Не задана" } ?: "…",
                    icon = Icons.Filled.Email,
                    onClick = { dialog = PrivacyDialog.Email },
                )
            }
            item {
                SettingRow(
                    "Ключи доступа",
                    icon = Icons.Filled.Key,
                    value = sec.passkeys?.let { if (it == 0) "Выкл." else it.toString() } ?: "…",
                    onClick = { toast(tr("Добавление ключей доступа пока не поддерживается")) },
                )
            }
        }

        // --- Доступ и устройства: быстрые плитки ---
        ExpressiveSectionHeader("Доступ и устройства")
        HubTileGrid(
            listOf(
                HubTile(
                    title = "Устройства",
                    subtitle = "Активные сеансы",
                    icon = Icons.Filled.Laptop,
                    polygon = MaterialShapes.Cookie9Sided,
                    onClick = { onNavigate(SettingsPage.Devices) },
                    status = state.sessions?.size?.toString(),
                ),
                HubTile(
                    title = "Чёрный список",
                    subtitle = "Заблокированные пользователи",
                    icon = Icons.Filled.Block,
                    polygon = MaterialShapes.Clover4Leaf,
                    onClick = { onNavigate(SettingsPage.Blocked) },
                    status = sec.blocked?.toString(),
                ),
                HubTile(
                    title = "Авторизованные сайты",
                    subtitle = "Сайты, где Вы вошли через Telegram",
                    icon = Icons.Filled.Public,
                    polygon = MaterialShapes.SoftBurst,
                    onClick = { onNavigate(SettingsPage.Websites) },
                ),
            ),
        )

        // --- Кто видит мои данные ---
        ExpressiveSectionHeader("Конфиденциальность")
        SettingGroup {
            PrivacyKey.entries.forEach { key ->
                item {
                    val trailing: (@Composable () -> Unit)? = if (key.premium) {
                        { PremiumStar() }
                    } else {
                        null
                    }
                    SettingRow(
                        key.title,
                        subtitle = state.privacyDetail[key]?.valueLabel() ?: "…",
                        icon = key.icon(),
                        trailing = trailing,
                        onClick = { editing = key },
                    )
                }
            }
        }
        SettingsFootnote("Нажмите на пункт, чтобы выбрать, кто это видит, и настроить исключения.")

        // --- Мои номер и юзернейм ---
        ExpressiveSectionHeader("Мои номер и юзернейм")
        SettingGroup {
            item {
                SwitchRow(
                    "Скрывать номер и юзернейм",
                    prefs.hideOwnContacts,
                    { v -> settings.updatePrivacyPrefs { it.copy(hideOwnContacts = v) } },
                    subtitle = "В настройках, списке аккаунтов и своём профиле",
                    icon = Icons.Filled.VisibilityOff,
                )
            }
            item {
                SwitchRow(
                    "Скрывать при записи экрана",
                    prefs.hideOwnContactsOnRecord,
                    { v -> settings.updatePrivacyPrefs { it.copy(hideOwnContactsOnRecord = v) } },
                    subtitle = "Пока идёт запись или трансляция экрана",
                    icon = Icons.Filled.Visibility,
                )
            }
        }
        SettingsFootnote("Скрывается только в этом клиенте, на сервере ничего не меняется.")

        // --- Контакты ---
        ExpressiveSectionHeader("Контакты")
        SettingGroup {
            item {
                SwitchRow(
                    "Синхронизировать контакты",
                    prefs.syncContacts,
                    { v -> settings.updatePrivacyPrefs { it.copy(syncContacts = v) } },
                    icon = Icons.Filled.Sync,
                )
            }
            item {
                SwitchRow(
                    "Подсказка людей при поиске",
                    sec.topChats ?: true,
                    viewModel::setTopChats,
                    subtitle = "Показывать пользователей, которым Вы часто пишете, вверху в разделе поиска.",
                    icon = Icons.Filled.Search,
                )
            }
            item {
                SettingRow(
                    "Удалить импортированные контакты",
                    icon = Icons.Filled.Contacts,
                    onClick = { dialog = PrivacyDialog.ImportedContacts },
                )
            }
        }

        // --- Секретные чаты ---
        ExpressiveSectionHeader("Секретные чаты")
        SettingGroup {
            item {
                SettingRow(
                    "Предпросмотр карты",
                    icon = Icons.Filled.Map,
                    value = prefs.mapPreview.label,
                    onClick = { dialog = PrivacyDialog.MapPreview },
                )
            }
            item {
                SwitchRow(
                    "Предпросмотр ссылок",
                    prefs.linkPreview,
                    { v -> settings.updatePrivacyPrefs { it.copy(linkPreview = v) } },
                    icon = Icons.Filled.Link,
                )
            }
        }

        // --- Автоудаление ---
        ExpressiveSectionHeader("Автоудаление")
        SettingGroup {
            item {
                SettingRow(
                    "Автоудаление сообщений",
                    icon = Icons.Filled.Timer,
                    value = sec.autoDeleteSeconds?.let(::autoDeleteLabel) ?: "…",
                    onClick = { dialog = PrivacyDialog.AutoDelete },
                )
            }
            item {
                SettingRow(
                    "Если я не захожу",
                    subtitle = "Удалить мой аккаунт",
                    icon = Icons.AutoMirrored.Filled.Logout,
                    value = sec.ttlDays?.let { monthsLabel(it) } ?: "…",
                    onClick = { dialog = PrivacyDialog.Ttl },
                )
            }
        }
        SettingsFootnote("Если Вы ни разу не заглянете в Telegram за это время, аккаунт будет удалён вместе со всеми сообщениями и контактами.")

        // --- Боты и сайты ---
        ExpressiveSectionHeader("Боты и сайты")
        SettingGroup {
            item {
                SettingRow(
                    "Удалить данные о платежах и доставке",
                    icon = Icons.Filled.Delete,
                    onClick = { dialog = PrivacyDialog.PaymentData },
                )
            }
        }
    }

    when (dialog) {
        PrivacyDialog.Password -> if (sec.hasPassword == true) {
            ExpressiveEditDialog(
                icon = Icons.Filled.VerifiedUser,
                title = "Облачный пароль",
                labels = listOf("Текущий пароль", "Новый пароль (пусто — отключить)", "Подсказка"),
                initial = listOf("", "", ""),
                secretIndices = setOf(0, 1),
                onConfirm = { v ->
                    viewModel.setCloudPassword(v[0], v[1], v[2])
                    dialog = null
                },
                onDismiss = { dialog = null },
            )
        } else {
            ExpressiveEditDialog(
                icon = Icons.Filled.VerifiedUser,
                title = "Установить пароль",
                labels = listOf("Пароль", "Подсказка"),
                initial = listOf("", ""),
                secretIndices = setOf(0),
                onConfirm = { v ->
                    if (v[0].isNotEmpty()) viewModel.setCloudPassword("", v[0], v[1])
                    dialog = null
                },
                onDismiss = { dialog = null },
            )
        }
        PrivacyDialog.AutoDelete -> ExpressiveChoiceSheet(
            icon = Icons.Filled.Timer,
            title = "Автоудаление сообщений",
            options = AutoDeleteOptions,
            selected = sec.autoDeleteSeconds,
            label = ::autoDeleteLabel,
            onSelect = { v ->
                viewModel.setAutoDelete(v)
                dialog = null
            },
            onDismiss = { dialog = null },
        )
        PrivacyDialog.Email -> ExpressiveEditDialog(
            icon = Icons.Filled.Email,
            title = "Почта для входа",
            labels = listOf("Новый адрес"),
            initial = listOf(""),
            onConfirm = { v ->
                viewModel.requestLoginEmail(v[0])
                dialog = null
            },
            onDismiss = { dialog = null },
        )
        PrivacyDialog.Ttl -> ExpressiveChoiceSheet(
            icon = Icons.AutoMirrored.Filled.Logout,
            title = "Если я не захожу",
            subtitle = "Удалить мой аккаунт",
            options = TtlOptionsDays,
            selected = sec.ttlDays,
            label = ::monthsLabel,
            onSelect = { v ->
                viewModel.setAccountTtl(v)
                dialog = null
            },
            onDismiss = { dialog = null },
        )
        PrivacyDialog.PaymentData -> ExpressiveConfirmDialog(
            icon = Icons.Filled.Delete,
            title = "Данные о платежах",
            text = "Сохранённые данные доставки и платёжная информация будут удалены.",
            confirmLabel = "Удалить",
            onConfirm = {
                dialog = null
                viewModel.clearPaymentData { toast(tr("Данные удалены")) }
            },
            onDismiss = { dialog = null },
        )
        PrivacyDialog.ImportedContacts -> ExpressiveConfirmDialog(
            icon = Icons.Filled.Contacts,
            title = "Импортированные контакты",
            text = "Контакты, загруженные в Telegram с устройства, будут удалены с серверов.",
            confirmLabel = "Удалить",
            onConfirm = {
                dialog = null
                viewModel.clearImportedContacts { toast(tr("Контакты удалены")) }
            },
            onDismiss = { dialog = null },
        )
        PrivacyDialog.MapPreview -> ExpressiveChoiceSheet(
            icon = Icons.Filled.Map,
            title = "Предпросмотр карты",
            options = MapPreview.entries,
            selected = prefs.mapPreview,
            label = { it.label },
            onSelect = { v ->
                settings.updatePrivacyPrefs { it.copy(mapPreview = v) }
                dialog = null
            },
            onDismiss = { dialog = null },
        )
        null -> Unit
    }

    if (state.emailCodeSent) {
        ExpressiveEditDialog(
            icon = Icons.Filled.Email,
            title = "Код подтверждения",
            labels = listOf("Код из письма"),
            initial = listOf(""),
            onConfirm = { v -> viewModel.confirmLoginEmail(v[0]) },
            onDismiss = viewModel::cancelLoginEmail,
        )
    }

    editing?.let { key ->
        ExpressiveChoiceSheet(
            icon = key.icon(),
            title = key.title,
            subtitle = "Кто может это видеть",
            options = PrivacyLevel.entries,
            selected = state.privacy[key],
            label = { it.label },
            onSelect = { level ->
                viewModel.setPrivacy(key, level)
                editing = null
            },
            onDismiss = { editing = null },
        )
    }
}

@Composable
private fun PremiumStar() {
    Icon(
        Icons.Filled.Star,
        contentDescription = "Premium",
        tint = MaterialTheme.colorScheme.tertiary,
        modifier = Modifier.size(20.dp),
    )
}

/** Иконка пункта приватности. */
private fun PrivacyKey.icon(): ImageVector = when (this) {
    PrivacyKey.PhoneNumber -> Icons.Filled.Phone
    PrivacyKey.LastSeen -> Icons.Filled.Schedule
    PrivacyKey.ProfilePhoto -> Icons.Filled.AccountCircle
    PrivacyKey.Forwards -> Icons.Filled.Share
    PrivacyKey.Calls -> Icons.Filled.Call
    PrivacyKey.VoiceMessages -> Icons.Filled.Mic
    PrivacyKey.Messages -> Icons.Filled.Forum
    PrivacyKey.Birthdate -> Icons.Filled.Cake
    PrivacyKey.Gifts -> Icons.Filled.CardGiftcard
    PrivacyKey.Bio -> Icons.Filled.Info
    PrivacyKey.SavedMusic -> Icons.Filled.MusicNote
    PrivacyKey.Invites -> Icons.Filled.GroupAdd
}

/** «Никто (+25)»: общее правило и число исключений (разрешить «+», запретить «−»). */
private fun PrivacyDetail.valueLabel(): String {
    val parts = buildList {
        if (allowCount > 0) add("+$allowCount")
        if (restrictCount > 0) add("-$restrictCount")
    }
    val base = tr(level.label)
    return if (parts.isEmpty()) base else "$base (${parts.joinToString(" ")})"
}

private fun onOff(value: Boolean?): String = when (value) {
    null -> "…"
    true -> "Вкл."
    false -> "Выкл."
}

private fun autoDeleteLabel(seconds: Int): String = when (seconds) {
    0 -> "Выкл."
    86_400 -> "1 день"
    604_800 -> "1 неделя"
    2_678_400 -> "1 месяц"
    else -> tr("{0} дн.", seconds / 86_400)
}

private fun monthsLabel(days: Int): String {
    val m = (days / 30.4).roundToInt().coerceAtLeast(1)
    val word = Localization.pluralForm(m, tr("месяц"), tr("месяца"), tr("месяцев"))
    return "$m $word"
}
