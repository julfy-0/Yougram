@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.yougram.feature.settings.hub

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.AddPhotoAlternate
import app.yougram.feature.stories.ui.LocalCreateStory
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import app.yougram.feature.account.data.AccountManager
import app.yougram.feature.settings.SettingsPage
import app.yougram.feature.settings.component.ExpressiveConfirmDialog
import app.yougram.feature.settings.component.ExpressiveSectionHeader
import app.yougram.feature.settings.component.HubTile
import app.yougram.feature.settings.component.HubTileGrid
import app.yougram.feature.settings.component.LocalExpressiveSettings
import app.yougram.feature.settings.component.SettingsFootnote
import app.yougram.feature.settings.component.SettingsPageColumn

/** Вкладка «Создать / Добавить» (Material 3 Expressive): плитки новой группы, канала и второго аккаунта. */
@Composable
fun CreateHubScreen(
    accountManager: AccountManager,
    contentPadding: PaddingValues,
    onNavigate: (SettingsPage) -> Unit,
) {
    val createStory = LocalCreateStory.current
    var confirmAdd by remember { mutableStateOf(false) }
    CompositionLocalProvider(LocalExpressiveSettings provides true) {
        SettingsPageColumn(contentPadding) {
            ExpressiveSectionHeader("Создать")
            HubTileGrid(
                listOf(
                    HubTile(
                        title = "Создать группу",
                        subtitle = "Новая группа с участниками",
                        icon = Icons.Filled.Group,
                        polygon = MaterialShapes.Cookie9Sided,
                        onClick = { onNavigate(SettingsPage.CreateGroup) },
                    ),
                    HubTile(
                        title = "Создать канал",
                        subtitle = "Публичный или приватный",
                        icon = Icons.Filled.Campaign,
                        polygon = MaterialShapes.Clover4Leaf,
                        onClick = { onNavigate(SettingsPage.CreateChannel) },
                    ),
                    HubTile(
                        title = "Моя история",
                        subtitle = "Фото или видео",
                        icon = Icons.Filled.AddPhotoAlternate,
                        polygon = MaterialShapes.Circle,
                        onClick = createStory,
                    ),
                    HubTile(
                        title = "Мои публичные каналы",
                        subtitle = "Каналы и группы с публичным адресом",
                        icon = Icons.Filled.Public,
                        polygon = MaterialShapes.Flower,
                        onClick = { onNavigate(SettingsPage.PublicChats) },
                    ),
                ),
            )

            ExpressiveSectionHeader("Аккаунты")
            HubTileGrid(
                listOf(
                    HubTile(
                        title = "Добавить аккаунт",
                        subtitle = "Войти во второй аккаунт Telegram",
                        icon = Icons.Filled.PersonAdd,
                        polygon = MaterialShapes.SoftBurst,
                        onClick = { confirmAdd = true },
                    ),
                ),
            )
            SettingsFootnote("Текущий аккаунт останется в списке, переключаться между аккаунтами можно в настройках.")
        }
    }

    if (confirmAdd) {
        ExpressiveConfirmDialog(
            icon = Icons.Filled.PersonAdd,
            title = "Добавить аккаунт",
            text = "Приложение перезапустится и откроет экран входа. Текущий аккаунт останется в списке.",
            confirmLabel = "Добавить",
            destructive = false,
            onConfirm = {
                confirmAdd = false
                accountManager.addAndRestart()
            },
            onDismiss = { confirmAdd = false },
        )
    }
}
