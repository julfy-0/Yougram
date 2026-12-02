@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.yougram.feature.settings.privacy

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Public
import androidx.compose.foundation.layout.PaddingValues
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
import app.yougram.feature.account.data.BlockedItem
import app.yougram.feature.account.data.WebsiteItem
import app.yougram.feature.settings.SettingsDetailsViewModel
import app.yougram.feature.settings.component.DangerButton
import app.yougram.feature.settings.component.ExpressiveConfirmDialog
import app.yougram.feature.settings.component.ExpressiveEmptyState
import app.yougram.feature.settings.component.ExpressiveLoadingBox
import app.yougram.feature.settings.component.ExpressiveSectionHeader
import app.yougram.feature.settings.component.LocalExpressiveSettings
import app.yougram.feature.settings.component.SettingGroup
import app.yougram.feature.settings.component.SettingRow
import app.yougram.feature.settings.component.SettingsFootnote
import app.yougram.feature.settings.component.SettingsPageColumn

/** Чёрный список: нажатие на строку предлагает разблокировать. */
@Composable
fun BlockedScreen(viewModel: SettingsDetailsViewModel, contentPadding: PaddingValues) {
    CompositionLocalProvider(LocalExpressiveSettings provides true) {
        val state by viewModel.state.collectAsState()
        LaunchedEffect(Unit) { viewModel.loadBlocked() }
        var toUnblock by remember { mutableStateOf<BlockedItem?>(null) }
        val list = state.blocked

        SettingsPageColumn(contentPadding) {
            when {
                list == null -> ExpressiveLoadingBox()
                list.isEmpty() -> ExpressiveEmptyState(
                    polygon = MaterialShapes.Cookie9Sided,
                    icon = Icons.Filled.Block,
                    title = "Чёрный список пуст.",
                    text = "Заблокированные пользователи появятся здесь.",
                )
                else -> {
                    ExpressiveSectionHeader("Чёрный список", count = list.size)
                    SettingGroup {
                        list.forEach { blocked ->
                            item {
                                SettingRow(
                                    blocked.title.ifEmpty { "—" },
                                    icon = Icons.Filled.Block,
                                    onClick = { toUnblock = blocked },
                                    trailing = {
                                        Icon(
                                            Icons.Filled.LockOpen,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    },
                                )
                            }
                        }
                    }
                    SettingsFootnote("Нажмите на пользователя, чтобы разблокировать.")
                }
            }
        }

        toUnblock?.let { item ->
            ExpressiveConfirmDialog(
                icon = Icons.Filled.LockOpen,
                title = "Разблокировать?",
                text = item.title,
                confirmLabel = "Разблокировать",
                destructive = false,
                onConfirm = {
                    viewModel.unblock(item)
                    toUnblock = null
                },
                onDismiss = { toUnblock = null },
            )
        }
    }
}

/** Сайты, где вход выполнен через Telegram: можно отключить один или все. */
@Composable
fun WebsitesScreen(viewModel: SettingsDetailsViewModel, contentPadding: PaddingValues) {
    CompositionLocalProvider(LocalExpressiveSettings provides true) {
        val state by viewModel.state.collectAsState()
        LaunchedEffect(Unit) { viewModel.loadWebsites() }
        var toDisconnect by remember { mutableStateOf<WebsiteItem?>(null) }
        var confirmAll by remember { mutableStateOf(false) }
        val list = state.websites

        SettingsPageColumn(contentPadding) {
            when {
                list == null -> ExpressiveLoadingBox()
                list.isEmpty() -> ExpressiveEmptyState(
                    polygon = MaterialShapes.Clover4Leaf,
                    icon = Icons.Filled.Public,
                    title = "Нет подключённых сайтов",
                    text = "Вы не авторизовались ни на одном сайте через Telegram.",
                )
                else -> {
                    ExpressiveSectionHeader("Сайты", count = list.size)
                    SettingGroup {
                        list.forEach { site ->
                            item {
                                SettingRow(
                                    site.domain,
                                    subtitle = site.subtitle.ifEmpty { null },
                                    icon = Icons.Filled.Public,
                                    onClick = { toDisconnect = site },
                                    trailing = {
                                        Icon(
                                            Icons.Filled.Close,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    },
                                )
                            }
                        }
                    }
                    DangerButton(
                        text = "Отключить все сайты",
                        icon = Icons.Filled.LinkOff,
                        onClick = { confirmAll = true },
                    )
                    SettingsFootnote("Нажмите на сайт, чтобы отключить его.")
                }
            }
        }

        toDisconnect?.let { site ->
            ExpressiveConfirmDialog(
                icon = Icons.Filled.LinkOff,
                title = "Отключить сайт?",
                text = site.domain,
                confirmLabel = "Отключить",
                onConfirm = {
                    viewModel.disconnectWebsite(site.id)
                    toDisconnect = null
                },
                onDismiss = { toDisconnect = null },
            )
        }
        if (confirmAll) {
            ExpressiveConfirmDialog(
                icon = Icons.Filled.LinkOff,
                title = "Отключить все сайты?",
                text = "Вход через Telegram на этих сайтах будет отключён.",
                confirmLabel = "Отключить",
                onConfirm = {
                    viewModel.disconnectAllWebsites()
                    confirmAll = false
                },
                onDismiss = { confirmAll = false },
            )
        }
    }
}
