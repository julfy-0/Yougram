@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.yougram.feature.settings

import app.yougram.core.ui.motionBlurVertical
import app.yougram.core.ui.LocalScrollAppear
import androidx.compose.runtime.CompositionLocalProvider
import app.yougram.core.i18n.Localization
import app.yougram.core.i18n.tr
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Laptop
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import app.yougram.core.i18n.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.yougram.feature.settings.component.SectionLabel
import app.yougram.feature.settings.component.SettingGroup
import app.yougram.feature.settings.component.SettingRow

private class SearchEntry(
    val title: String,
    val subtitle: String?,
    val icon: ImageVector,
    val page: SettingsPage,
    /** Дополнительные слова для поиска (через пробел). */
    val keywords: String = "",
)

/** Все страницы настроек, по которым ищет кнопка поиска, когда открыта вкладка «Настройки». */
private val searchEntries = listOf(
    SearchEntry("Внешний вид и чаты", "Тема, панели, чаты, обои, баннер и значок, папки", AppearanceChatsIcon, SettingsPage.Appearance,
        "внешний вид шрифт шрифты жирность курсив навбар заголовки тема цвет акцент размытие блюр плотность панели стекло плашки иконка значок лаунчер неон классическая голубая зелёная чаты размер текста анимации пузыри обои баннер профиля значок бейдж бейджик метка хеллоуин тыква поиск сверху папки"),
    SearchEntry("Моушен-блюр", "Внешний вид и чаты", Icons.Filled.Tune, SettingsPage.Appearance),
    SearchEntry("Настройки клиента", "Призрак, шпион, фильтры и др.", Icons.Filled.MoreHoriz, SettingsPage.Extras,
        "режим призрака шпион удалённые сообщения архив клиент фильтры"),
    SearchEntry(SettingsPage.Ghost.title, null, Icons.Filled.VisibilityOff, SettingsPage.Ghost, "призрак скрытность"),
    SearchEntry(SettingsPage.Spy.title, null, Icons.Filled.VisibilityOff, SettingsPage.Spy, "шпион архив удалённые"),
    SearchEntry(SettingsPage.HiddenChats.title, null, Icons.Filled.VisibilityOff, SettingsPage.HiddenChats, "скрытые чаты спрятать секретные код пароль"),
    SearchEntry(SettingsPage.MessageNotes.title, null, Icons.Filled.VisibilityOff, SettingsPage.MessageNotes, "заметки закладки сообщения пометки"),
    SearchEntry(SettingsPage.AutoReply.title, null, Icons.Filled.VisibilityOff, SettingsPage.AutoReply, "автоответчик автоответ ответ отсутствую"),
    SearchEntry(SettingsPage.MessageFilters.title, null, Icons.Filled.VisibilityOff, SettingsPage.MessageFilters, "фильтр сообщений"),
    SearchEntry(SettingsPage.SharedFilters.title, null, Icons.Filled.VisibilityOff, SettingsPage.SharedFilters, "фильтр общие"),
    SearchEntry(SettingsPage.ShadowBan.title, null, Icons.Filled.VisibilityOff, SettingsPage.ShadowBan, "бан теневой"),
    SearchEntry("Контакты", "Ваши контакты Telegram", Icons.Filled.People, SettingsPage.Contacts, "контакты люди друзья телефонная книга"),
    SearchEntry("Плагины", "Оформление, безопасность и т.д.", Icons.Filled.Extension, SettingsPage.PluginManager, "плагин модуль расширение ygplugin"),
    SearchEntry("Энергосбережение", "Экономия заряда", Icons.Filled.BatterySaver, SettingsPage.PowerSaving, "батарея заряд"),
    SearchEntry("Аккаунт", "Номер телефона, имя пользователя", Icons.Filled.Person, SettingsPage.Account, "телефон имя username профиль аватар"),
    SearchEntry("Безопасность", "Пин-код, отпечаток, кто видит ваши данные", Icons.Filled.Lock, SettingsPage.Privacy, "приватность видимость номер пароль пин код биометрия отпечаток двухфакторная безопасность конфиденциальность"),
    SearchEntry(SettingsPage.Blocked.title, null, Icons.Filled.Block, SettingsPage.Blocked, "заблокированные блок"),
    SearchEntry(SettingsPage.Websites.title, null, Icons.Filled.Language, SettingsPage.Websites, "сайты вход авторизация"),
    SearchEntry("Устройства", "Активные сеансы", Icons.Filled.Laptop, SettingsPage.Devices, "сеансы сессии"),
    SearchEntry(SettingsPage.CreateHub.title, "Группа, канал, аккаунт", Icons.Filled.Add, SettingsPage.CreateHub, "создать добавить аккаунт группа канал"),
    SearchEntry(SettingsPage.SystemHub.title, "Данные и память, язык, энергосбережение", Icons.Filled.Settings, SettingsPage.SystemHub, "система данные язык энергосбережение"),
    SearchEntry("Создать группу", "Новая группа с участниками", Icons.Filled.Group, SettingsPage.CreateGroup, "создать группа чат участники новая"),
    SearchEntry("Создать канал", "Публичный или приватный", Icons.Filled.Campaign, SettingsPage.CreateChannel, "создать канал новый паблик подписчики"),
    SearchEntry("Мои публичные каналы", "Каналы и группы с адресом", Icons.Filled.Campaign, SettingsPage.PublicChats, "публичные каналы мои адрес username обсуждение"),
    SearchEntry("Быстрая реакция", "Стикеры и реакции", Icons.Filled.EmojiEmotions, SettingsPage.Stickers, "двойной тап нажатие эмодзи стикеры"),
    SearchEntry("Эмодзи-статус", "Значок рядом с именем", Icons.Filled.EmojiEmotions, SettingsPage.EmojiStatus, "эмодзи статус premium премиум значок"),
    SearchEntry("Цвета профиля и имени", "Цвет имени и фон профиля", Icons.Filled.Palette, SettingsPage.AccentColors, "цвет имени профиль фон акцент оформление premium премиум"),
    SearchEntry("Архивы", "Архивные чаты", Icons.Filled.Archive, SettingsPage.Archive, "архив архивные чаты"),
    SearchEntry("Уведомления", "Звуки, сигналы, бейджи", Icons.Filled.Notifications, SettingsPage.Notifications, "звук сигнал бейдж вибрация"),
    SearchEntry("Yougram Cloud", "Данные и память", Icons.Filled.Cloud, SettingsPage.DataStorage, "облако юграм клауд резервная копия восстановить фотобаннеры"),
    SearchEntry("Данные и память", "Кэш, автозагрузка медиа", Icons.Filled.PieChart, SettingsPage.DataStorage, "очистить память очистка кэша кеш кэш автозагрузка медиа трафик"),
    SearchEntry("Язык", null, Icons.Filled.Language, SettingsPage.Language, "язык локализация"),
    SearchEntry(SettingsPage.Premium.title, null, Icons.Filled.Star, SettingsPage.Premium, "премиум premium"),
    SearchEntry(SettingsPage.Stars.title, null, Icons.Filled.Star, SettingsPage.Stars, "звёзды stars"),
    SearchEntry(SettingsPage.Business.title, null, Icons.Filled.Storefront, SettingsPage.Business, "бизнес"),
    SearchEntry("Telegram", "Premium, Звёзды, Бизнес, подарки, помощь", Icons.Filled.Star, SettingsPage.TelegramHub, "помощь поддержка подарок"),
    SearchEntry("О приложении", "Версия, баннер, информация", Icons.Filled.Info, SettingsPage.About, "версия обновление update ота github"),
)

/** Результаты поиска по настройкам: показываются поверх вкладки, пока в панели введён запрос. */
@Composable
fun SettingsSearchResults(
    query: String,
    contentPadding: PaddingValues,
    onOpen: (SettingsPage) -> Unit,
    modifier: Modifier = Modifier,
) {
    val q = query.trim().lowercase()
    val lang = Localization.current
    val found = remember(q, lang) {
        searchEntries.filter {
            it.title.lowercase().contains(q) || tr(it.title).lowercase().contains(q) ||
                    it.subtitle?.lowercase()?.contains(q) == true ||
                    it.subtitle?.let { s -> tr(s).lowercase().contains(q) } == true ||
                    it.keywords.contains(q) || tr(it.keywords).lowercase().contains(q)
        }
    }
    CompositionLocalProvider(LocalScrollAppear provides true) {
        Column(
            modifier
                .fillMaxSize()
                .motionBlurVertical().verticalScroll(rememberScrollState())
                .padding(contentPadding)
                .padding(horizontal = 12.dp),
        ) {
            if (found.isEmpty()) {
                Column(
                    Modifier.fillMaxWidth().padding(top = 48.dp, start = 16.dp, end = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        Modifier
                            .size(96.dp)
                            .clip(MaterialShapes.Cookie9Sided.toShape())
                            .background(MaterialTheme.colorScheme.secondaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Filled.SearchOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(44.dp),
                        )
                    }
                    Text("Ничего не найдено", style = MaterialTheme.typography.titleLargeEmphasized, textAlign = TextAlign.Center)
                    Text(
                        "Попробуйте другое слово, например «тема», «размытие» или «пин-код»",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                SectionLabel(tr("Найдено: {0}", found.size))
                SettingGroup {
                    found.forEach { e ->
                        item { SettingRow(e.title, subtitle = e.subtitle, icon = e.icon, onClick = { onOpen(e.page) }) }
                    }
                }
            }
        }
    }
}