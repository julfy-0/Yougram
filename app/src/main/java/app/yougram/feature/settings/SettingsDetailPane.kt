package app.yougram.feature.settings

import app.yougram.core.i18n.tr
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import app.yougram.core.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.yougram.feature.settings.player.MusicPlayerHost
import app.yougram.feature.settings.player.MusicPlayerSheetState
import app.yougram.core.di.AppContainer
import app.yougram.core.ui.glass.backdropSource
import app.yougram.core.ui.glass.rememberBackdropState
import app.yougram.core.ui.shape.LocalShapeBag
import app.yougram.core.ui.shape.ShapeBag
import app.yougram.feature.settings.about.UpdateGlassBar

/**
 * Страница настроек в правой панели планшета: заголовок со стрелкой «назад» (если есть куда вернуться)
 * и само содержимое. Колонка по центру не шире 640dp, чтобы настройки не растягивались на всю панель.
 */
@Composable
fun SettingsDetailPane(
    page: SettingsPage,
    canGoBack: Boolean,
    container: AppContainer,
    onBack: () -> Unit,
    onNavigate: (SettingsPage) -> Unit,
    onOpenChat: (Long) -> Unit,
) {
    val backdrop = rememberBackdropState()
    val glass by container.settings.glass.collectAsState()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(Modifier.widthIn(max = 640.dp).fillMaxSize()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(app.yougram.core.ui.glass.TopBarShape)
                    .background(app.yougram.core.ui.glass.barTint())
                    .statusBarsPadding()
                    .height(56.dp)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (canGoBack) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("Назад"))
                    }
                } else {
                    Box(Modifier.padding(start = 12.dp))
                }
                Text(
                    page.title,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (page == SettingsPage.Plugins) {
                    IconButton(onClick = { onNavigate(SettingsPage.PluginManager) }) {
                        Icon(Icons.Filled.Extension, contentDescription = tr("Менеджер плагинов"))
                    }
                }
            }
            val musicPage = page == SettingsPage.Music || page == SettingsPage.MusicPlaylists || page == SettingsPage.MusicLocal
            // Место под мини-плеер: плавно растёт, когда в разделе появляется трек.
            val musicMiniInset = app.yougram.feature.settings.player.rememberMusicMiniInset(musicPage)
            if (musicPage && !(page == SettingsPage.Music && app.yougram.feature.settings.player.MusicUi.showStore)) {
                app.yougram.feature.settings.player.MusicTopBar(playlists = page == SettingsPage.MusicPlaylists)
            }
            Box(Modifier.weight(1f).fillMaxWidth().backdropSource(backdrop)) {
                val shapeBag = remember(page) { ShapeBag() }
                CompositionLocalProvider(LocalShapeBag provides shapeBag) {
                    SettingsPageContent(
                        page = page,
                        container = container,
                        contentPadding = PaddingValues(bottom = navBottom + (if (musicPage) 96.dp else 8.dp) + musicMiniInset),
                        onNavigate = onNavigate,
                        onOpenChat = onOpenChat,
                    )
                }
            }
        }
        if (page == SettingsPage.Music || page == SettingsPage.MusicPlaylists || page == SettingsPage.MusicLocal) {
            app.yougram.feature.main.ui.MusicGlassBar(
                selected = page,
                onSelect = {
                    app.yougram.feature.settings.player.MusicUi.query = ""
                    if (it != page) onNavigate(it)
                    else app.yougram.feature.settings.player.MusicUi.resetNav()
                },
                backdrop = backdrop,
                glass = glass,
                bottomInset = navBottom,
                progress = { 1f },
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
        // Плеер на планшете: колонка не шире 640dp, без боковых полей, поверх MusicGlassBar.
        MusicPlayerHost(
            state = rememberSaveable(saver = MusicPlayerSheetState.Saver) { MusicPlayerSheetState() },
            sectionVisible = page == SettingsPage.Music || page == SettingsPage.MusicPlaylists || page == SettingsPage.MusicLocal,
            backdrop = backdrop,
            glass = glass,
            bottomOffset = navBottom,
            modifier = Modifier.align(Alignment.BottomCenter),
            collapsedMaxWidth = 640.dp,
            horizontalMargin = 0.dp,
        )
        if (page == SettingsPage.Update) {
            UpdateGlassBar(
                updater = container.updater,
                backdrop = backdrop,
                glass = glass,
                bottomInset = navBottom,
                modifier = Modifier.align(Alignment.BottomCenter).widthIn(max = 640.dp),
            )
        }
    }
}