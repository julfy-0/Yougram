@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.yougram.feature.settings.general

import android.text.format.DateFormat
import android.text.format.Formatter
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CellTower
import androidx.compose.material.icons.filled.DataUsage
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Timelapse
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.yougram.core.i18n.tr
import app.yougram.core.telegram.getOrThrow
import app.yougram.feature.settings.component.DangerButton
import app.yougram.feature.settings.component.ExpressiveConfirmDialog
import app.yougram.feature.settings.component.ExpressiveSectionHeader
import app.yougram.feature.settings.component.HubSummaryCard
import app.yougram.feature.settings.component.HubToggleCard
import app.yougram.feature.settings.component.LocalExpressiveSettings
import app.yougram.feature.settings.component.SettingGroup
import app.yougram.feature.settings.component.SettingRow
import app.yougram.feature.settings.component.SettingsFootnote
import app.yougram.feature.settings.component.SettingsStatusText
import app.yougram.feature.settings.component.SettingsPageColumn
import dev.g000sha256.tdl.TdlClient
import dev.g000sha256.tdl.dto.NetworkStatisticsEntryCall
import dev.g000sha256.tdl.dto.NetworkStatisticsEntryFile
import dev.g000sha256.tdl.dto.NetworkType
import dev.g000sha256.tdl.dto.NetworkTypeMobile
import dev.g000sha256.tdl.dto.NetworkTypeMobileRoaming
import dev.g000sha256.tdl.dto.NetworkTypeWiFi
import java.util.Date
import kotlinx.coroutines.launch

/** Трафик по типам сети: отправлено / получено, отдельно звонки. Данные — из TDLib (getNetworkStatistics). */
private data class Traffic(var sent: Long = 0L, var received: Long = 0L) {
    val total get() = sent + received
}

private data class NetworkUsage(
    val sinceDateSec: Int,
    val mobile: Traffic,
    val roaming: Traffic,
    val wifi: Traffic,
    val other: Traffic,
    val calls: Traffic,
    val callSeconds: Double,
)

private fun bucket(type: NetworkType, mobile: Traffic, roaming: Traffic, wifi: Traffic, other: Traffic): Traffic = when (type) {
    is NetworkTypeMobile -> mobile
    is NetworkTypeMobileRoaming -> roaming
    is NetworkTypeWiFi -> wifi
    else -> other
}

private suspend fun loadUsage(client: TdlClient, onlyCurrent: Boolean): NetworkUsage {
    val stats = client.getNetworkStatistics(onlyCurrent = onlyCurrent).getOrThrow()
    val mobile = Traffic(); val roaming = Traffic(); val wifi = Traffic(); val other = Traffic(); val calls = Traffic()
    var seconds = 0.0
    for (e in stats.entries) {
        when (e) {
            is NetworkStatisticsEntryFile -> bucket(e.networkType, mobile, roaming, wifi, other).also {
                it.sent += e.sentBytes; it.received += e.receivedBytes
            }
            is NetworkStatisticsEntryCall -> {
                bucket(e.networkType, mobile, roaming, wifi, other).also { it.sent += e.sentBytes; it.received += e.receivedBytes }
                calls.sent += e.sentBytes; calls.received += e.receivedBytes
                seconds += e.duration
            }
            else -> Unit
        }
    }
    return NetworkUsage(stats.sinceDate, mobile, roaming, wifi, other, calls, seconds)
}

/** Строка трафика одного типа сети с полоской доли от общего объёма. */
@Composable
private fun UsageRow(title: String, icon: ImageVector, value: String, subtitle: String?, progress: Float) {
    SettingRow(
        title = title,
        icon = icon,
        value = value,
        subtitle = subtitle,
        belowFullWidth = true,
        below = {
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
            )
        },
    )
}

@Composable
fun NetworkUsageScreen(client: TdlClient, contentPadding: PaddingValues) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var onlyCurrent by remember { mutableStateOf(false) }
    var usage by remember { mutableStateOf<NetworkUsage?>(null) }
    var failed by remember { mutableStateOf(false) }
    var confirmReset by remember { mutableStateOf(false) }

    suspend fun refresh() {
        failed = false
        runCatching { loadUsage(client, onlyCurrent) }
            .onSuccess { usage = it }
            .onFailure { failed = true }
    }
    LaunchedEffect(onlyCurrent) { refresh() }

    fun size(b: Long): String = Formatter.formatFileSize(context, b)
    fun line(t: Traffic): String = tr("↑ {0}  ↓ {1}", size(t.sent), size(t.received))
    fun minutes(sec: Double): String = tr("{0} мин", (sec / 60).toInt())

    val u: NetworkUsage? = usage
    // Звонки уже входят в трафик по типам сети, поэтому в сумму идут только четыре корзины.
    val total: Long = if (u != null) u.mobile.total + u.wifi.total + u.roaming.total + u.other.total else 0L
    fun share(t: Traffic?): Float =
        if (t == null || total <= 0L) 0f else (t.total.toFloat() / total.toFloat()).coerceIn(0f, 1f)

    CompositionLocalProvider(LocalExpressiveSettings provides true) {
        SettingsPageColumn(contentPadding) {
            HubSummaryCard(
                title = if (u != null) size(total) else "…",
                subtitle = "Всего трафика за период",
                icon = Icons.Filled.DataUsage,
                polygon = MaterialShapes.Clover4Leaf,
                chips = listOf((if (onlyCurrent) tr("С запуска") else tr("За всё время")) to true),
            )

            HubToggleCard(
                title = "Только с запуска",
                subtitle = "Иначе — за всё время с последнего сброса",
                icon = Icons.Filled.Timelapse,
                polygon = MaterialShapes.Cookie6Sided,
                checked = onlyCurrent,
                onCheckedChange = { onlyCurrent = it },
            )

            ExpressiveSectionHeader("Трафик по типам сети")
            SettingGroup {
                item { UsageRow("Мобильная сеть", Icons.Filled.CellTower, u?.mobile?.let { size(it.total) } ?: "…", u?.mobile?.let { line(it) }, share(u?.mobile)) }
                item { UsageRow("Wi-Fi", Icons.Filled.Wifi, u?.wifi?.let { size(it.total) } ?: "…", u?.wifi?.let { line(it) }, share(u?.wifi)) }
                item { UsageRow("Роуминг", Icons.Filled.SwapVert, u?.roaming?.let { size(it.total) } ?: "…", u?.roaming?.let { line(it) }, share(u?.roaming)) }
                item { UsageRow("Другая сеть", Icons.Filled.Public, u?.other?.let { size(it.total) } ?: "…", u?.other?.let { line(it) }, share(u?.other)) }
            }

            ExpressiveSectionHeader("Звонки")
            SettingGroup {
                item {
                    SettingRow(
                        title = "Трафик звонков",
                        icon = Icons.Filled.Call,
                        value = if (u != null) size(u.calls.total) else "…",
                        subtitle = if (u != null) tr("{0} · {1}", line(u.calls), minutes(u.callSeconds)) else null,
                    )
                }
            }

            if (failed) {
                SettingsStatusText("Не удалось получить статистику. Проверьте соединение.")
            } else if (u != null && !onlyCurrent && u.sinceDateSec > 0) {
                val date = DateFormat.getMediumDateFormat(context).format(Date(u.sinceDateSec * 1000L))
                SettingsStatusText(tr("Статистика ведётся с {0}.", date))
            }

            DangerButton("Сбросить статистику", Icons.Filled.Delete, onClick = { confirmReset = true })
        }

        if (confirmReset) {
            ExpressiveConfirmDialog(
                icon = Icons.Filled.Delete,
                title = "Сбросить статистику?",
                text = "Счётчики трафика обнулятся. Это не удаляет файлы и сообщения.",
                confirmLabel = "Сбросить",
                onConfirm = {
                    confirmReset = false
                    scope.launch {
                        runCatching { client.resetNetworkStatistics().getOrThrow() }
                        refresh()
                    }
                },
                onDismiss = { confirmReset = false },
            )
        }
    }
}