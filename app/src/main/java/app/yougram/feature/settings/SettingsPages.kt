package app.yougram.feature.settings

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Extension
import app.yougram.core.ui.component.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import app.yougram.core.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import app.yougram.core.di.AppContainer
import app.yougram.feature.settings.about.AboutScreen
import app.yougram.feature.settings.about.UpdateScreen
import app.yougram.feature.settings.extras.ExtrasScreen
import app.yougram.feature.settings.extras.GhostModeScreen
import app.yougram.feature.settings.extras.MessageFiltersScreen
import app.yougram.feature.settings.extras.PluginsScreen
import app.yougram.feature.settings.extras.PluginStoreScreen
import app.yougram.feature.settings.extras.ShadowBanScreen
import app.yougram.feature.settings.extras.SharedFiltersScreen
import app.yougram.feature.settings.extras.SpyModeScreen
import app.yougram.feature.settings.general.AccountScreen
import app.yougram.feature.settings.general.ArchiveScreen
import app.yougram.feature.settings.general.CreateChatScreen
import app.yougram.feature.settings.general.DataStorageScreen
import app.yougram.feature.settings.general.LanguageScreen
import app.yougram.feature.settings.general.AccentColorsScreen
import app.yougram.feature.settings.general.EmojiStatusScreen
import app.yougram.feature.settings.general.MyPublicChatsScreen
import app.yougram.feature.settings.general.NetworkUsageScreen
import app.yougram.feature.settings.general.PassportScreen
import app.yougram.feature.settings.general.NotificationExceptionsScreen
import app.yougram.feature.settings.general.NotificationsScreen
import app.yougram.feature.settings.general.PowerSavingScreen
import app.yougram.feature.settings.general.StickersScreen
import app.yougram.feature.settings.hub.AppearanceChatsScreen
import app.yougram.feature.settings.hub.CreateHubScreen
import app.yougram.feature.settings.hub.SecurityPrivacyScreen
import app.yougram.feature.settings.hub.SystemHubScreen
import app.yougram.feature.settings.privacy.BlockedScreen
import app.yougram.feature.settings.privacy.DevicesScreen
import app.yougram.feature.settings.privacy.WebsitesScreen
import app.yougram.feature.settings.telegram.BusinessScreen
import app.yougram.feature.settings.telegram.GiftSheet
import app.yougram.feature.settings.telegram.PremiumScreen
import app.yougram.feature.settings.telegram.StarsScreen
import app.yougram.feature.settings.telegram.TelegramHubScreen
import java.io.File

/** Выбирает, какой экран настроек показать для текущей страницы. */
@Composable
fun SettingsPageContent(
    page: SettingsPage,
    container: AppContainer,
    contentPadding: PaddingValues,
    onNavigate: (SettingsPage) -> Unit,
    onOpenChat: (Long) -> Unit,
    onOpenProfile: (Long) -> Unit = {},
    /** Строка поиска (используется страницей «Контакты»). */
    query: String = "",
) {
    val context = LocalContext.current
    val details: SettingsDetailsViewModel = viewModel(
        factory = SettingsDetailsViewModel.factory(container.accountRepository, container.chatRepository),
    )
    val state by details.state.collectAsState()
    var showGift by remember { mutableStateOf(false) }
    LaunchedEffect(state.notice) {
        state.notice?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            details.dismissNotice()
        }
    }
    LaunchedEffect(state.error) {
        state.error?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            details.dismissError()
        }
    }

    val expressivePage = when (page) {
        SettingsPage.Extras, SettingsPage.Ghost, SettingsPage.Spy, SettingsPage.HiddenChats,
        SettingsPage.MessageNotes, SettingsPage.AutoReply, SettingsPage.MessageFilters,
        SettingsPage.SharedFilters, SettingsPage.ShadowBan, SettingsPage.About -> true
        else -> false
    }
    androidx.compose.runtime.CompositionLocalProvider(
        app.yougram.feature.settings.component.LocalExpressiveSettings provides expressivePage,
    ) {
        when (page) {
            SettingsPage.Home -> SettingsHomeScreen(
                viewModel = viewModel<SettingsHomeViewModel>(factory = SettingsHomeViewModel.factory(container.chatRepository)),
                accountManager = container.accountManager,
                settings = container.settings,
                updater = container.updater,
                contentPadding = contentPadding,
                onNavigate = onNavigate,
                onOpenProfile = onOpenProfile,
            )
            SettingsPage.HomeLayoutEditor -> HomeLayoutEditorScreen(container.settings, contentPadding)
            SettingsPage.TelegramHub -> TelegramHubScreen(
                viewModel = viewModel<SettingsHomeViewModel>(factory = SettingsHomeViewModel.factory(container.chatRepository)),
                contentPadding = contentPadding,
                onNavigate = onNavigate,
                onOpenChat = onOpenChat,
                onGift = { showGift = true },
            )
            SettingsPage.Appearance -> AppearanceChatsScreen(container.settings, container.plates, details, contentPadding, onNavigate)
            SettingsPage.Account -> AccountScreen(details, container.accountManager, contentPadding)
            SettingsPage.Privacy -> SecurityPrivacyScreen(details, container.appLock, container.settings, contentPadding, onNavigate)
            SettingsPage.Blocked -> BlockedScreen(details, contentPadding)
            SettingsPage.Websites -> WebsitesScreen(details, contentPadding)
            SettingsPage.Notifications -> NotificationsScreen(container.settings, contentPadding, onNavigate)
            SettingsPage.NotificationExceptions -> NotificationExceptionsScreen(container.chatRepository, container.telegram.client, contentPadding, onOpenChat)
            SettingsPage.DataStorage -> DataStorageScreen(details, container.settings, contentPadding)
            SettingsPage.Stickers -> StickersScreen(container.telegram.client, contentPadding)
            SettingsPage.NetworkUsage -> NetworkUsageScreen(container.telegram.client, contentPadding)
            SettingsPage.Plugins -> PluginStoreScreen(container.plugins, contentPadding)
            SettingsPage.PluginsNew -> PluginStoreScreen(container.plugins, contentPadding, newOnly = true)
            SettingsPage.PluginManager -> PluginsScreen(container.plugins, contentPadding)
            SettingsPage.Archive -> ArchiveScreen(container.chatRepository, contentPadding, onOpenChat)
            SettingsPage.Devices -> DevicesScreen(details, contentPadding)
            SettingsPage.PowerSaving -> PowerSavingScreen(container.settings, contentPadding)
            SettingsPage.CreateGroup, SettingsPage.CreateChannel -> CreateChatScreen(
                channel = page == SettingsPage.CreateChannel,
                repository = container.chatRepository,
                contentPadding = contentPadding,
                onCreated = { id ->
                    onNavigate(SettingsPage.Home)
                    onOpenChat(id)
                },
            )
            SettingsPage.Language -> LanguageScreen(contentPadding)
            SettingsPage.About -> AboutScreen(contentPadding, container.updater, container.telegram.client, container.accountManager, onNavigate)
            SettingsPage.Update -> UpdateScreen(container.updater, container.telegram.client, contentPadding)
            SettingsPage.Assistant -> app.yougram.feature.assistant.ui.AssistantScreen(container.assistant, container.settings, contentPadding, onNavigate, container.plugins)
            SettingsPage.Extras -> ExtrasScreen(container.settings, contentPadding, onNavigate)
            SettingsPage.Ghost -> GhostModeScreen(container.settings, contentPadding)
            SettingsPage.Spy -> SpyModeScreen(container.settings, container.spy, contentPadding)
            SettingsPage.HiddenChats -> app.yougram.feature.settings.extras.HiddenChatsScreen(container.chatRepository, container.appLock, contentPadding, onOpenChat)
            SettingsPage.MessageNotes -> app.yougram.feature.settings.extras.MessageNotesScreen(container.chatRepository, contentPadding, onOpenChat)
            SettingsPage.AutoReply -> app.yougram.feature.settings.extras.AutoReplyScreen(contentPadding)
            SettingsPage.MessageFilters -> MessageFiltersScreen(container.settings, contentPadding, onNavigate)
            SettingsPage.SharedFilters -> SharedFiltersScreen(container.settings, contentPadding)
            SettingsPage.ShadowBan -> ShadowBanScreen(container.settings, contentPadding)
            SettingsPage.Premium -> {
                val real by produceState<Boolean?>(null) { value = container.chatRepository.isPremium() }
                val local by container.settings.localPremium.collectAsState()
                PremiumScreen(if (local) true else real, contentPadding)
            }
            SettingsPage.Stars -> StarsScreen(contentPadding, onGift = { showGift = true })
            SettingsPage.Business -> BusinessScreen(contentPadding)
            SettingsPage.EmojiStatus -> EmojiStatusScreen(container.chatRepository, container.telegram.client, contentPadding)
            SettingsPage.AccentColors -> AccentColorsScreen(container.telegram.client, container.telegram.accentColors, container.chatRepository, contentPadding)
            SettingsPage.Passport -> PassportScreen(container.telegram.client, contentPadding)
            SettingsPage.PublicChats -> MyPublicChatsScreen(container.groupAdmin, contentPadding, onOpenChat)
            SettingsPage.CreateHub -> CreateHubScreen(container.accountManager, contentPadding, onNavigate)
            SettingsPage.SystemHub -> SystemHubScreen(contentPadding, onNavigate)
            SettingsPage.Music -> app.yougram.feature.settings.player.MusicScreen(container.chatRepository, contentPadding)
            SettingsPage.MusicPlaylists -> app.yougram.feature.settings.player.MusicLibraryScreen(container.chatRepository, contentPadding)
            SettingsPage.MusicLocal -> app.yougram.feature.settings.player.MusicLocalScreen(container.chatRepository, contentPadding)
            SettingsPage.Contacts -> app.yougram.feature.contacts.ui.ContactsScreen(
                viewModel = viewModel<app.yougram.feature.contacts.ui.ContactsViewModel>(
                    factory = app.yougram.feature.contacts.ui.ContactsViewModel.factory(container.chatRepository),
                ),
                contentPadding = contentPadding,
                onOpenChat = onOpenChat,
                query = query,
            )
        }
    }

    if (showGift) {
        GiftSheet(container.chatRepository, onOpenChat = onOpenChat, onDismiss = { showGift = false })
    }
}