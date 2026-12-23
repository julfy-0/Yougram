@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.yougram.feature.settings

import app.yougram.core.i18n.tr
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Laptop
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwitchAccount
import androidx.compose.material.icons.filled.SystemUpdate
import app.yougram.core.ui.component.LinearWavyProgressIndicator
import app.yougram.core.ui.component.LoadingIndicator
import app.yougram.ota.AppUpdater
import app.yougram.ota.UpdateState
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import app.yougram.core.i18n.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.yougram.BuildConfig
import app.yougram.core.settings.SettingsRepository
import app.yougram.core.ui.component.FileAvatar
import app.yougram.feature.account.data.AccountManager
import app.yougram.feature.chat.data.ChatRepository
import app.yougram.feature.chat.data.FileState
import app.yougram.feature.chat.data.ProfileItem
import app.yougram.feature.settings.component.ExpressiveSectionHeader
import app.yougram.feature.settings.component.HubTile
import app.yougram.feature.settings.component.HubTileGrid
import app.yougram.feature.settings.component.LocalExpressiveSettings
import app.yougram.feature.settings.component.SettingGroup
import app.yougram.feature.settings.component.SettingRow
import app.yougram.feature.settings.component.SettingsPageColumn
import app.yougram.feature.settings.component.ToneBadge
import java.util.Locale
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Страницы вкладки «Настройки»; [title] показывается в верхней панели подэкрана. */
enum class SettingsPage(val title: String) {
    Home("Настройки"),
    HomeLayoutEditor("Порядок вкладок"),
    Appearance("Внешний вид и чаты"),
    Account("Аккаунт"),
    Privacy("Безопасность"),
    Notifications("Уведомления"),
    DataStorage("Данные и память"),
    NetworkUsage("Использование сети"),
    Stickers("Стикеры и реакции"),
    NotificationExceptions("Исключения уведомлений"),
    Plugins("Плагины"),
    PluginsNew("Новые плагины"),
    PluginManager("Менеджер плагинов"),
    Archive("Архив"),
    Devices("Устройства"),
    PowerSaving("Энергосбережение"),
    CreateGroup("Создать группу"),
    CreateChannel("Создать канал"),
    PublicChats("Мои публичные каналы"),
    Language("Язык"),
    About("О приложении"),
    Blocked("Чёрный список"),
    Websites("Авторизованные сайты"),
    Extras("Настройки клиента"),
    Ghost("Режим призрака"),
    Spy("Шпион"),
    HiddenChats("Скрытые чаты"),
    MessageNotes("Заметки к сообщениям"),
    AutoReply("Автоответчик"),
    MessageFilters("Фильтры сообщений"),
    SharedFilters("Общие фильтры"),
    ShadowBan("Теневой бан"),
    Premium("Telegram Premium"),
    Stars("Звёзды Telegram"),
    Business("Telegram для бизнеса"),
    EmojiStatus("Эмодзи-статус"),
    AccentColors("Цвета профиля и имени"),
    TelegramHub("Telegram"),
    CreateHub("Создать / Добавить"),
    SystemHub("Система"),
    Update("Обновление"),
    Assistant("ИИ-ассистент"),
    Music("Музыка"),
    MusicPlaylists("Библиотека"),
    MusicLocal("На устройстве"),
    Contacts("Контакты");

    /** Страница, на которую ведёт «Назад». */
    val parent: SettingsPage
        get() = when (this) {
            Blocked, Websites -> Privacy
            NotificationExceptions -> Notifications
            DataStorage, NetworkUsage, Stickers, Language, PowerSaving -> SystemHub
            CreateGroup, CreateChannel, PublicChats -> CreateHub
            Ghost, Spy, MessageFilters, HiddenChats, MessageNotes, AutoReply -> Extras
            SharedFilters, ShadowBan -> MessageFilters
            Premium, Stars, Business, EmojiStatus, AccentColors -> TelegramHub
            Update -> Home
            else -> Home
        }
}

/** Открыть менеджер аккаунтов: сама панель рисуется в MainScreen, чтобы размывать фон под собой. */
val LocalOpenAccountManager = androidx.compose.runtime.staticCompositionLocalOf<() -> Unit> { {} }

@Composable
fun SettingsHomeScreen(
    viewModel: SettingsHomeViewModel,
    accountManager: AccountManager,
    settings: SettingsRepository,
    updater: AppUpdater,
    contentPadding: PaddingValues,
    onNavigate: (SettingsPage) -> Unit,
    onOpenProfile: (Long) -> Unit = {},
) {
    val state by viewModel.state.collectAsState()
    val update by updater.state.collectAsState()
    LaunchedEffect(Unit) { updater.check() }
    val context = LocalContext.current
    val openAccountManager = LocalOpenAccountManager.current

    LaunchedEffect(state.error) {
        state.error?.let { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
    }
    val language = Locale.getDefault().let { it.getDisplayLanguage(it).replaceFirstChar { c -> c.uppercase() } }

    CompositionLocalProvider(LocalExpressiveSettings provides true) {
        SettingsPageColumn(contentPadding) {
            val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
                if (uri != null) {
                    val file = java.io.File(context.cacheDir, "avatar_${System.currentTimeMillis()}.jpg")
                    val ok = runCatching {
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            file.outputStream().use { input.copyTo(it) }
                        } != null
                    }.getOrDefault(false)
                    if (ok) viewModel.setAvatar(file.absolutePath)
                    else Toast.makeText(context, tr("Не удалось прочитать изображение"), Toast.LENGTH_SHORT).show()
                }
            }
            var showAvatars by remember { mutableStateOf(false) }
            val changeAvatar = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
            if (showAvatars && state.avatars.isNotEmpty()) {
                app.yougram.feature.chat.ui.PhotoViewer(
                    items = state.avatars,
                    startIndex = 0,
                    fileState = { viewModel.fileState(it) },
                    download = { id, priority -> viewModel.download(id, priority) },
                    onDismiss = { showAvatars = false },
                    allowSave = true,
                    onDelete = { viewModel.deleteAvatar(it) },
                )
            }
            ProfileHeader(
                state = state,
                viewModel = viewModel,
                accountManager = accountManager,
                settings = settings,
                // Тап по аватару — просмотр (если фото нет, сразу выбор нового), значок камеры — смена.
                onOpenAvatar = { if (state.avatars.isNotEmpty()) showAvatars = true else changeAvatar() },
                onChangeAvatar = changeAvatar,
                onEditProfile = { onNavigate(SettingsPage.Account) },
                onOpenAccountManager = openAccountManager,
                onOpenProfile = { state.profile?.id?.let(onOpenProfile) },
            )

            app.yougram.plugin.PluginSlot(app.yougram.plugin.PluginUi.SETTINGS_HOME, layout = app.yougram.plugin.PluginSlotLayout.Column)

            val pluginHidden = app.yougram.plugin.rememberPluginHiddenSet()
            val openUpdate = { onNavigate(SettingsPage.Update) }

            // Обновление: когда оно есть, это крупная заметная карточка; иначе — спокойная строка статуса.
            if (app.yougram.plugin.PluginUi.SETTINGS_UPDATE !in pluginHidden) {
                when (update) {
                    is UpdateState.Available, is UpdateState.Downloading, is UpdateState.Ready ->
                        UpdateCard(update, openUpdate)
                    else -> SettingGroup {
                        item { UpdateStatusRow(update, openUpdate) }
                    }
                }
            }

            // Быстрые разделы: ассистент, плагины, сведения о приложении.
            HubTileGrid(
                listOf(
                    HubTile(
                        title = "ИИ-ассистент",
                        subtitle = "Помощь по настройкам, работает на устройстве",
                        icon = Icons.Filled.AutoAwesome,
                        polygon = MaterialShapes.SoftBurst,
                        onClick = { onNavigate(SettingsPage.Assistant) },
                    ),
                    HubTile(
                        title = "Плагины",
                        subtitle = "Оформление, безопасность и т.д.",
                        icon = Icons.Filled.Extension,
                        polygon = MaterialShapes.Clover4Leaf,
                        onClick = { onNavigate(SettingsPage.PluginManager) },
                    ),
                    HubTile(
                        title = "О приложении",
                        subtitle = "Версия, баннер, информация",
                        icon = Icons.Filled.Info,
                        polygon = MaterialShapes.Cookie6Sided,
                        onClick = { onNavigate(SettingsPage.About) },
                    ),
                ),
            )

            val all = homeEntries(state.devices?.toString(), language)
            val byId = all.associateBy { it.id }
            val savedLayout by settings.homeLayout.collectAsState()
            val layout = remember(savedLayout) { HomeLayout.normalize(HomeLayout.parse(savedLayout), all.map { it.id }) }

            layout.forEach { section ->
                // Вкладки, скрытые плагинами, не рисуем; секция без видимых вкладок пропадает целиком.
                val visible = section.entries.filter { (app.yougram.plugin.PluginUi.SETTINGS_ENTRY_PREFIX + it) !in pluginHidden }
                if (visible.isNotEmpty()) {
                    ExpressiveSectionHeader(section.title)
                    SettingGroup {
                        visible.forEach { id ->
                            val e = byId[id] ?: return@forEach
                            item { HomeEntryRow(e, onNavigate) }
                        }
                    }
                }
            }

            Text(
                "Yougram ${BuildConfig.VERSION_NAME}",
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button) { onNavigate(SettingsPage.About) }
                    .heightIn(min = 48.dp)
                    .padding(vertical = 12.dp),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Крупная карточка «есть обновление / идёт загрузка / готово к установке»: нажатие открывает страницу обновления. */
@Composable
private fun UpdateCard(update: UpdateState, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val title: String
    val subtitle: String
    var progress: Float? = null
    when (update) {
        is UpdateState.Available -> {
            title = tr("Доступна версия {0}", update.info.versionName)
            subtitle = tr("Нажмите, чтобы посмотреть изменения")
        }
        is UpdateState.Downloading -> {
            title = tr("Загрузка {0}%", (update.progress * 100).toInt())
            subtitle = tr("Версия {0}", update.info.versionName)
            progress = update.progress
        }
        is UpdateState.Ready -> {
            title = tr("Версия {0} скачана", update.info.versionName)
            subtitle = tr("Нажмите, чтобы установить")
        }
        else -> return
    }
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(32.dp),
        color = scheme.tertiaryContainer,
        contentColor = scheme.onTertiaryContainer,
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                ToneBadge(
                    polygon = MaterialShapes.SoftBurst,
                    icon = Icons.Filled.SystemUpdate,
                    container = scheme.tertiary,
                    content = scheme.onTertiary,
                    size = 56.dp,
                    iconSize = 26.dp,
                )
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMediumEmphasized, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = scheme.onTertiaryContainer.copy(alpha = 0.8f))
                }
            }
            val p = progress
            if (p != null) {
                LinearWavyProgressIndicator(progress = { p }, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

/** Строка статуса, когда обновления нет: проверка, последняя версия или ошибка. */
@Composable
private fun UpdateStatusRow(update: UpdateState, onClick: () -> Unit) {
    when (update) {
        UpdateState.Idle, UpdateState.Checking -> SettingRow(
            title = "Проверка обновлений…", icon = Icons.Filled.SystemUpdate,
            onClick = onClick,
        )
        UpdateState.UpToDate -> SettingRow(
            title = "Обновления", icon = Icons.Filled.SystemUpdate,
            value = "Открыть", onClick = onClick,
        )
        is UpdateState.Error -> SettingRow(
            title = update.message, icon = Icons.Filled.SystemUpdate,
            value = "Открыть", onClick = onClick,
        )
        else -> Unit
    }
}

internal class HomeEntry(
    val id: String,
    val title: String,
    val subtitle: String?,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val value: String?,
    val page: SettingsPage,
)

/** Все вкладки главного экрана настроек; [devices] и [language] — значения справа у «Устройства» и «Язык». */
internal fun homeEntries(devices: String?, language: String?): List<HomeEntry> = listOf(
    HomeEntry("appearance", "Внешний вид и чаты", "Тема, панели, настройки чатов, папки", AppearanceChatsIcon, null, SettingsPage.Appearance),
    HomeEntry("client", "Настройки клиента", "Призрак, шпион, фильтры и др.", Icons.Filled.MoreHoriz, null, SettingsPage.Extras),
    HomeEntry("contacts", "Контакты", "Ваши контакты Telegram", Icons.Filled.People, null, SettingsPage.Contacts),
    HomeEntry("account", "Аккаунт", "Номер телефона, имя пользователя", Icons.Filled.Person, null, SettingsPage.Account),
    HomeEntry("security", "Безопасность", "Пин-код, отпечаток, кто видит ваши данные", Icons.Filled.Lock, null, SettingsPage.Privacy),
    HomeEntry("devices", "Устройства", "Активные сеансы", Icons.Filled.Laptop, devices, SettingsPage.Devices),
    HomeEntry("create", "Создать / Добавить", "Группа, канал, аккаунт", Icons.Filled.Add, null, SettingsPage.CreateHub),
    HomeEntry("archive", "Архивы", "Архивные чаты", Icons.Filled.Archive, null, SettingsPage.Archive),
    HomeEntry("notifications", "Уведомления", "Звуки, сигналы, бейджи", Icons.Filled.Notifications, null, SettingsPage.Notifications),
    HomeEntry("storage", "Данные и память", "Очистка кэша, автозагрузка, трафик", androidx.compose.material.icons.Icons.Filled.Storage, null, SettingsPage.DataStorage),
    HomeEntry("system", "Система", "Язык, энергосбережение и сеть", Icons.Filled.Settings, language, SettingsPage.SystemHub),
    HomeEntry("telegram", "Telegram", "Premium, Звёзды, Бизнес, подарки, помощь", Icons.Filled.Star, null, SettingsPage.TelegramHub),
)

@Composable
private fun HomeEntryRow(e: HomeEntry, onNavigate: (SettingsPage) -> Unit) {
    SettingRow(e.title, subtitle = e.subtitle, icon = e.icon, value = e.value, onClick = { onNavigate(e.page) })
}

/** Карточка профиля: аватар в «цветочном» ореоле, имя крупно, кнопка аккаунтов — акцентное пятно. */
@Composable
private fun ProfileHeader(
    state: SettingsHomeState,
    viewModel: SettingsHomeViewModel,
    accountManager: AccountManager,
    settings: SettingsRepository,
    onOpenAvatar: () -> Unit,
    onChangeAvatar: () -> Unit,
    onEditProfile: () -> Unit,
    onOpenAccountManager: () -> Unit,
    onOpenProfile: () -> Unit,
) {
    val profile = state.profile
    val accounts by accountManager.accounts.collectAsState()
    val premium by settings.localPremium.collectAsState()
    val scheme = MaterialTheme.colorScheme

    Surface(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        shape = RoundedCornerShape(40.dp),
        color = scheme.primaryContainer,
        contentColor = scheme.onPrimaryContainer,
    ) {
        Box {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Родитель не обрезаем: иначе бейдж камеры в углу срезается формой аватара.
                Box(Modifier.size(116.dp), contentAlignment = Alignment.Center) {
                    // Аватар целиком заполняет «звезду» (Cookie9Sided), без ореола и круглой вставки.
                    Box(
                        Modifier
                            .matchParentSize()
                            .clip(MaterialShapes.Cookie9Sided.toShape())
                            .clickable(role = Role.Button, onClickLabel = "Открыть аватар", onClick = onOpenAvatar),
                    ) {
                        FileAvatar(
                            title = profile?.name.orEmpty(),
                            fileId = profile?.avatarFileId,
                            fileState = viewModel::fileState,
                            size = 116.dp,
                            shape = MaterialShapes.Cookie9Sided.toShape(),
                        )
                    }
                    Box(
                        Modifier
                            .align(Alignment.BottomEnd)
                            .offset(x = (-4).dp, y = (-2).dp)
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(scheme.primary)
                            .clickable(role = Role.Button, onClickLabel = "Изменить аватар", onClick = onChangeAvatar),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (state.avatarUpdating) {
                            LoadingIndicator(Modifier.size(20.dp), color = scheme.onPrimary)
                        } else {
                            Icon(Icons.Filled.CameraAlt, contentDescription = tr("Изменить аватар"), tint = scheme.onPrimary, modifier = Modifier.size(20.dp))
                        }
                    }
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            profile?.name.orEmpty(),
                            style = MaterialTheme.typography.titleLargeEmphasized,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .clickable(role = Role.Button, onClickLabel = "Открыть профиль", onClick = onOpenProfile),
                        )
                        if (premium) {
                            Spacer(Modifier.width(6.dp))
                            Box(
                                Modifier.size(24.dp).clip(MaterialShapes.Cookie6Sided.toShape()).background(scheme.tertiaryContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.Filled.Star,
                                    contentDescription = "Premium",
                                    tint = scheme.onTertiaryContainer,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                    val hideOwn = app.yougram.core.ui.rememberOwnContactsHidden()
                    val phone = profile?.phone?.takeIf { it.isNotEmpty() }?.let { if (hideOwn) app.yougram.core.ui.OWN_PHONE_MASK else it }
                    val username = profile?.username?.let { if (hideOwn) app.yougram.core.ui.OWN_USERNAME_MASK else "@$it" }
                    val contacts = listOfNotNull(phone, username).joinToString(" • ")
                    if (contacts.isNotEmpty()) {
                        Text(
                            contacts,
                            modifier = Modifier.clickable(role = Role.Button, onClickLabel = "Открыть профиль", onClick = onOpenProfile),
                            style = MaterialTheme.typography.bodyMedium,
                            color = scheme.onPrimaryContainer.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    // Связанная группа Expressive (connected button group): «Аккаунты» + «Изменить профиль».
                    // Внешние углы полностью скруглены, внутренние (стык) маленькие, зазор между кнопками 2dp;
                    // при нажатии кнопка перетекает в «таблетку».
                    val groupOuter = 24.dp
                    val groupInner = 4.dp
                    Row(
                        modifier = Modifier.padding(top = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                    ) {
                        androidx.compose.material3.Button(
                            onClick = onOpenAccountManager,
                            modifier = Modifier.weight(1f, fill = false).height(48.dp),
                            shapes = androidx.compose.material3.ButtonDefaults.shapes(
                                shape = RoundedCornerShape(
                                    topStart = groupOuter, bottomStart = groupOuter,
                                    topEnd = groupInner, bottomEnd = groupInner,
                                ),
                                pressedShape = CircleShape,
                            ),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp),
                        ) {
                            Icon(Icons.Filled.SwitchAccount, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                tr("Аккаунты ({0})", accounts.size),
                                style = MaterialTheme.typography.titleMediumEmphasized,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                        }
                        // Быстрый вход в редактирование: имя, «О себе», username, день рождения, телефон.
                        androidx.compose.material3.Button(
                            onClick = onEditProfile,
                            // Квадрат 1:1, высота равна высоте кнопки «Аккаунты» (48dp).
                            modifier = Modifier.size(48.dp),
                            shapes = androidx.compose.material3.ButtonDefaults.shapes(
                                shape = RoundedCornerShape(
                                    topStart = groupInner, bottomStart = groupInner,
                                    topEnd = groupOuter, bottomEnd = groupOuter,
                                ),
                                pressedShape = CircleShape,
                            ),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = tr("Изменить профиль"), modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }
    }
}

data class SettingsHomeState(
    val profile: ProfileItem? = null,
    val devices: Int? = null,
    val avatarUpdating: Boolean = false,
    /** Мои аватарки (от новых к старым) для просмотра и скачивания. */
    val avatars: List<app.yougram.feature.chat.data.MediaItem> = emptyList(),
    val error: String? = null,
)

class SettingsHomeViewModel(val repository: ChatRepository) : ViewModel() {
    private val _state = MutableStateFlow(SettingsHomeState())
    val state: StateFlow<SettingsHomeState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            try {
                val profile = repository.loadProfile()
                _state.update { it.copy(profile = profile) }
            } catch (e: Exception) {
                _state.update { it.copy(error = e.message) }
            }
        }
        refreshAvatars()
        viewModelScope.launch {
            val count = repository.activeSessionsCount()
            _state.update { it.copy(devices = count) }
        }
    }

    fun setAvatar(path: String) {
        viewModelScope.launch {
            _state.update { it.copy(avatarUpdating = true) }
            try {
                val profile = repository.setProfilePhoto(path)
                _state.update { it.copy(profile = profile, avatarUpdating = false) }
                refreshAvatars()
            } catch (e: Exception) {
                _state.update { it.copy(avatarUpdating = false, error = e.message) }
            } finally {
                java.io.File(path).delete()
            }
        }
    }

    fun deleteAvatar(item: app.yougram.feature.chat.data.MediaItem? = null) {
        viewModelScope.launch {
            _state.update { it.copy(avatarUpdating = true) }
            try {
                if (item != null) repository.deleteProfilePhoto(item) else repository.deleteCurrentProfilePhoto()
                val history = repository.ownAvatarHistory()
                _state.update { st ->
                    st.copy(
                        avatars = history,
                        // Пустая история — аватарки нет; иначе показываем следующую по очереди.
                        profile = st.profile?.copy(avatarFileId = history.firstOrNull()?.fileId),
                        avatarUpdating = false,
                    )
                }
            } catch (e: Exception) {
                _state.update { it.copy(avatarUpdating = false, error = e.message) }
            }
        }
    }

    fun openSupport(onResult: (Long) -> Unit) {
        viewModelScope.launch {
            try {
                onResult(repository.openSupportChat())
            } catch (e: Exception) {
                _state.update { it.copy(error = e.message) }
            }
        }
    }

    fun fileState(fileId: Int): Flow<FileState> = repository.fileState(fileId)

    fun download(fileId: Int, priority: Int = 8) = repository.download(fileId, priority)

    private fun refreshAvatars() {
        viewModelScope.launch {
            val list = runCatching { repository.ownAvatarHistory() }.getOrDefault(emptyList())
            _state.update { it.copy(avatars = list) }
        }
    }

    companion object {
        fun factory(repository: ChatRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer { SettingsHomeViewModel(repository) }
        }
    }
}