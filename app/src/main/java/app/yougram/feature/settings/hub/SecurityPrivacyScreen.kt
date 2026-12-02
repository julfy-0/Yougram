@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.yougram.feature.settings.hub

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import app.yougram.core.i18n.tr
import app.yougram.core.settings.SettingsRepository
import app.yougram.feature.security.data.AppLock
import app.yougram.feature.security.data.LockType
import app.yougram.feature.settings.SettingsDetailsViewModel
import app.yougram.feature.settings.SettingsPage
import app.yougram.feature.settings.component.ExpressiveStatusCard
import app.yougram.feature.settings.component.LocalEmbeddedPage
import app.yougram.feature.settings.component.LocalExpressiveSettings
import app.yougram.feature.settings.component.SettingsPageColumn
import app.yougram.feature.settings.component.StatusChip
import app.yougram.feature.settings.privacy.PrivacyScreen
import app.yougram.feature.settings.privacy.SecurityScreen

/**
 * Одна страница «Безопасность» в стиле Material 3 Expressive: сводка защиты, защита приложения
 * (блокировка, отпечаток, автоблокировка), вход и пароли, плитки «Устройства / Чёрный список / Сайты»
 * и приватность аккаунта. Подстраницы (устройства, чёрный список, сайты) открываются через [onNavigate].
 */
@Composable
fun SecurityPrivacyScreen(
    details: SettingsDetailsViewModel,
    appLock: AppLock,
    settings: SettingsRepository,
    contentPadding: PaddingValues,
    onNavigate: (SettingsPage) -> Unit,
) {
    SettingsPageColumn(contentPadding) {
        CompositionLocalProvider(
            LocalEmbeddedPage provides true,
            LocalExpressiveSettings provides true,
        ) {
            SecurityStatus(details, appLock)
            SecurityScreen(appLock, PaddingValues())
            PrivacyScreen(details, appLock, settings, PaddingValues(), onNavigate)
        }
    }
}

/** Сводка: сколько защитных функций включено, и состояние каждой. */
@Composable
private fun SecurityStatus(details: SettingsDetailsViewModel, appLock: AppLock) {
    val state by details.state.collectAsState()
    val lock by appLock.settings.collectAsState()
    val sec = state.security

    val chips = listOf(
        StatusChip(tr("Блокировка приложения"), lock.type != LockType.None),
        StatusChip(tr("Облачный пароль"), sec.hasPassword == true),
        StatusChip(tr("Отпечаток или лицо"), lock.biometric),
        StatusChip(tr("Почта для входа"), !sec.loginEmail.isNullOrEmpty()),
    )
    val done = chips.count { it.on }
    val all = done == chips.size

    ExpressiveStatusCard(
        title = if (all) tr("Аккаунт надёжно защищён") else tr("Усильте защиту аккаунта"),
        subtitle = tr("Включено: {0} из {1}", done, chips.size),
        icon = if (all) Icons.Filled.VerifiedUser else Icons.Filled.Lock,
        polygon = if (all) MaterialShapes.SoftBurst else MaterialShapes.Cookie9Sided,
        chips = chips,
    )
}
