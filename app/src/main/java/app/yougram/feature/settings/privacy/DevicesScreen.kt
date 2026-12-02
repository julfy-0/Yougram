@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package app.yougram.feature.settings.privacy

import android.text.format.DateUtils
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Laptop
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.TabletMac
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.RoundedPolygon
import app.yougram.core.i18n.Text
import app.yougram.feature.account.data.SessionItem
import app.yougram.feature.settings.SettingsDetailsViewModel
import app.yougram.feature.settings.component.DangerButton
import app.yougram.feature.settings.component.ExpressiveConfirmDialog
import app.yougram.feature.settings.component.ExpressiveEmptyState
import app.yougram.feature.settings.component.ExpressiveLoadingBox
import app.yougram.feature.settings.component.ExpressiveSectionHeader
import app.yougram.feature.settings.component.LocalExpressiveSettings
import app.yougram.feature.settings.component.LocalSegmentSource
import app.yougram.feature.settings.component.PolygonBadge
import app.yougram.feature.settings.component.SettingGroup
import app.yougram.feature.settings.component.SettingRow
import app.yougram.feature.settings.component.SettingsFootnote
import app.yougram.feature.settings.component.SettingsPageColumn
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

/** Экран «Устройства»: активные сеансы, вход на новом устройстве по QR-коду и завершение сеансов. */
@Composable
fun DevicesScreen(viewModel: SettingsDetailsViewModel, contentPadding: PaddingValues) {
    // Весь раздел в режиме Expressive: фигурные плитки и «пружинящие» сегменты групп.
    CompositionLocalProvider(LocalExpressiveSettings provides true) {
        DevicesContent(viewModel, contentPadding)
    }
}

@Composable
private fun DevicesContent(viewModel: SettingsDetailsViewModel, contentPadding: PaddingValues) {
    val state by viewModel.state.collectAsState()
    LaunchedEffect(Unit) { viewModel.loadSessions() }
    var details by remember { mutableStateOf<SessionItem?>(null) }
    var confirmAll by remember { mutableStateOf(false) }
    var scanning by remember { mutableStateOf(false) }

    val sessions = state.sessions
    val current = sessions?.firstOrNull { it.current }
    val others = sessions.orEmpty().filter { !it.current }

    SettingsPageColumn(contentPadding) {
        if (sessions == null) {
            ExpressiveLoadingBox()
        } else {
            LinkDeviceCard(onScan = { scanning = true })

            if (current != null) {
                ExpressiveSectionHeader("Это устройство")
                SettingGroup { item { SessionRow(current, onClick = null) } }
            }

            if (others.isEmpty()) {
                ExpressiveEmptyState(
                    polygon = MaterialShapes.Cookie6Sided,
                    icon = Icons.Filled.Devices,
                    title = "Других сеансов нет",
                    text = "Ваш аккаунт открыт только на этом устройстве.",
                )
            } else {
                ExpressiveSectionHeader("Другие сеансы", count = others.size)
                SettingGroup {
                    others.forEach { session -> item { SessionRow(session) { details = session } } }
                }
                DangerButton(
                    text = "Завершить все другие сеансы",
                    icon = Icons.AutoMirrored.Filled.Logout,
                    onClick = { confirmAll = true },
                )
                SettingsFootnote("Нажмите на сеанс, чтобы посмотреть подробности или завершить его. Не узнаёте устройство? Завершите его сеанс.")
            }
        }
    }

    if (scanning) {
        QrScannerDialog(
            onResult = { link ->
                scanning = false
                viewModel.linkDevice(link)
            },
            onDismiss = { scanning = false },
        )
    }

    details?.let { session ->
        SessionDetailsSheet(
            session = session,
            onTerminate = { viewModel.terminateSession(session.id) },
            onDismiss = { details = null },
        )
    }

    if (confirmAll) {
        ExpressiveConfirmDialog(
            icon = Icons.AutoMirrored.Filled.Logout,
            title = "Завершить все другие сеансы?",
            text = "На всех остальных устройствах нужно будет войти заново.",
            confirmLabel = "Завершить",
            onConfirm = {
                viewModel.terminateOtherSessions()
                confirmAll = false
            },
            onDismiss = { confirmAll = false },
        )
    }
}

/** Тип устройства по названию приложения и платформе: определяет иконку, фигуру и цвет значка. */
private enum class DeviceKind(val icon: ImageVector, val polygon: RoundedPolygon, val tone: Int) {
    Phone(Icons.Filled.Smartphone, MaterialShapes.Cookie9Sided, 0),
    Tablet(Icons.Filled.TabletMac, MaterialShapes.Cookie6Sided, 0),
    Desktop(Icons.Filled.Laptop, MaterialShapes.Clover4Leaf, 1),
    Web(Icons.Filled.Public, MaterialShapes.SoftBurst, 2),
    Other(Icons.Filled.Devices, MaterialShapes.Flower, 2),
}

private fun deviceKind(session: SessionItem): DeviceKind {
    val t = (session.title + " " + session.subtitle).lowercase()
    return when {
        "ipad" in t || "tablet" in t -> DeviceKind.Tablet
        listOf("web", "browser", "chrome", "firefox", "safari", "opera").any { it in t } -> DeviceKind.Web
        listOf("android", "iphone", "ios").any { it in t } -> DeviceKind.Phone
        listOf("windows", "macos", "mac os", "linux", "ubuntu", "desktop").any { it in t } -> DeviceKind.Desktop
        else -> DeviceKind.Other
    }
}

/** Активен ли сеанс «прямо сейчас» (последняя активность не старше 5 минут) и подпись «5 мин. назад». */
@Composable
private fun rememberLastActive(session: SessionItem): Pair<Boolean, String> = remember(session.lastActive, session.current) {
    val then = session.lastActive * 1000L
    val now = System.currentTimeMillis()
    val online = session.current || now - then < 5 * DateUtils.MINUTE_IN_MILLIS
    val label = if (online) "" else DateUtils.getRelativeTimeSpanString(
        then, now, DateUtils.MINUTE_IN_MILLIS, DateUtils.FORMAT_ABBREV_RELATIVE,
    ).toString()
    online to label
}

@Composable
private fun SessionRow(session: SessionItem, onClick: (() -> Unit)?) {
    val scheme = MaterialTheme.colorScheme
    val kind = remember(session) { deviceKind(session) }
    val (online, ago) = rememberLastActive(session)
    Row(
        Modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = LocalSegmentSource.current,
                        indication = LocalIndication.current,
                        role = Role.Button,
                        onClick = onClick,
                    )
                } else Modifier,
            )
            .heightIn(min = 80.dp)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PolygonBadge(kind.polygon, kind.icon, tone = kind.tone, size = 52.dp, iconSize = 26.dp, active = session.current)
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                session.title.ifEmpty { "Сеанс" },
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (session.subtitle.isNotEmpty()) {
                Text(
                    session.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (online) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).background(scheme.primary, CircleShape))
                    Spacer(Modifier.width(6.dp))
                    Text("В сети", style = MaterialTheme.typography.labelLarge, color = scheme.primary)
                }
            } else {
                Text(ago, style = MaterialTheme.typography.labelLarge, color = scheme.onSurfaceVariant)
            }
        }
        if (onClick != null) {
            Spacer(Modifier.width(8.dp))
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = scheme.onSurfaceVariant)
        }
    }
}

/** Нижняя шторка с подробностями сеанса и крупной кнопкой «Завершить сеанс». */
@Composable
private fun SessionDetailsSheet(session: SessionItem, onTerminate: () -> Unit, onDismiss: () -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val kind = remember(session) { deviceKind(session) }
    val full = remember(session.lastActive) {
        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(session.lastActive * 1000L))
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 12.dp, end = 12.dp, bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PolygonBadge(kind.polygon, kind.icon, tone = kind.tone, size = 88.dp, iconSize = 44.dp)
            Text(
                session.title.ifEmpty { "Сеанс" },
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
            SettingGroup {
                item { SettingRow("Приложение", subtitle = session.title.ifEmpty { "Сеанс" }, icon = Icons.Filled.Apps) }
                if (session.subtitle.isNotEmpty()) {
                    item { SettingRow("Устройство", subtitle = session.subtitle, icon = Icons.Filled.Devices) }
                }
                item { SettingRow("Последняя активность", subtitle = full, icon = Icons.Filled.Schedule) }
            }
            DangerButton(
                text = "Завершить сеанс",
                icon = Icons.AutoMirrored.Filled.Logout,
                onClick = {
                    onTerminate()
                    scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() }
                },
            )
        }
    }
}
