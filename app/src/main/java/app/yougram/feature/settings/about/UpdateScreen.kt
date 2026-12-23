@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package app.yougram.feature.settings.about

import app.yougram.core.i18n.tr
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.SystemUpdate
import app.yougram.core.ui.component.Button
import app.yougram.core.ui.component.LinearWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.toShape
import app.yougram.core.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.yougram.BuildConfig
import app.yougram.core.settings.GlassSettings
import app.yougram.core.settings.PlateArea
import app.yougram.core.telegram.getOrThrow
import app.yougram.core.ui.glass.BackdropState
import app.yougram.core.ui.glass.glass
import app.yougram.core.ui.glass.plateColor
import app.yougram.feature.settings.component.ExpressiveSectionHeader
import app.yougram.feature.settings.component.LocalExpressiveSettings
import app.yougram.feature.settings.component.SettingGroup
import app.yougram.feature.settings.component.SettingRow
import app.yougram.feature.settings.component.SettingsPageColumn
import app.yougram.feature.settings.component.ToneBadge
import app.yougram.feature.splash.ui.HalloweenEvent
import app.yougram.ota.AppUpdater
import app.yougram.ota.UpdateInfo
import app.yougram.ota.UpdateState
import dev.g000sha256.tdl.TdlClient
import dev.g000sha256.tdl.dto.OptionValueString

/** Баннер «О приложении»: используется и на экране «О приложении», и на экране обновления. */
@Composable
internal fun YougramAboutBanner(modifier: Modifier = Modifier) {
    // Пока включено оформление под ивенты и ивент идёт — отдельный праздничный баннер.
    if (HalloweenEvent.isActive()) {
        HalloweenAboutBanner(modifier)
        return
    }
    if (app.yougram.feature.splash.ui.WinterEvent.showSnow()) {
        WinterAboutBanner(modifier)
        return
    }
    // Баннер нарисован кодом: см. CodeBanners.kt (картинка about_banner больше не нужна).
    YougramCodeBanner(modifier)
}

/**
 * Баннер обновления 1000×400 — картинка banner.png/jpg/webp, приложенная к релизу (приходит с сервера обновлений).
 * Пока грузится — заглушка того же размера; если баннера в релизе нет или он не загрузился — OTA-баннер, нарисованный кодом (см. [YougramOtaBanner]).
 */

/**
 * Страница «Обновление клиента» в стиле Material 3 Expressive.
 * Сверху баннер и сводная карточка состояния (доступна версия / последняя версия / проверка / ошибка),
 * ниже список изменений и сведения о клиенте. Кнопка действия («Скачать» → прогресс → «Установить»,
 * а если обновления нет — «Проверить») закреплена внизу на стеклянной панели — см. [UpdateGlassBar],
 * её рисует MainScreen над нижней навигацией.
 */
@Composable
fun UpdateScreen(
    updater: AppUpdater,
    client: TdlClient,
    contentPadding: PaddingValues,
) {
    val state by updater.state.collectAsState()
    val tdlibVersion by produceState("…", client) {
        value = runCatching {
            (client.getOption(name = "version").getOrThrow() as? OptionValueString)?.value
        }.getOrNull() ?: "—"
    }

    // Информация о версии нужна и при ошибке скачивания — запоминаем последнюю.
    var lastInfo by remember { mutableStateOf<UpdateInfo?>(null) }
    LaunchedEffect(state) {
        when (val s = state) {
            is UpdateState.Available -> lastInfo = s.info
            is UpdateState.Downloading -> lastInfo = s.info
            is UpdateState.Ready -> lastInfo = s.info
            is UpdateState.UpToDate -> lastInfo = null
            else -> Unit
        }
    }
    val hasUpdate = state is UpdateState.Available || state is UpdateState.Downloading || state is UpdateState.Ready
    val info = lastInfo.takeIf { hasUpdate }

    // Снизу страницу закрывает стеклянная панель с кнопкой: оставляем под неё место.
    val padding = PaddingValues(
        top = contentPadding.calculateTopPadding(),
        bottom = contentPadding.calculateBottomPadding() + UpdateBarExtraPadding,
    )
    CompositionLocalProvider(LocalExpressiveSettings provides true) {
        SettingsPageColumn(padding) {
            UpdateStatus(state, info)
            app.yougram.feature.update.BetaUpdateCard(client)
            if (state is UpdateState.Error) UpdateErrorCard((state as UpdateState.Error).message)
            if (info != null && info.notes.isNotBlank()) {
                val lines = remember(info) { info.notes.changelogLines() }
                ExpressiveSectionHeader("Что нового", count = lines.size.takeIf { it > 0 })
                ChangelogCard(lines)
            }

            ExpressiveSectionHeader("О клиенте")
            SettingGroup {
                item {
                    SettingRow(
                        title = "Версия клиента",
                        icon = Icons.Filled.Info,
                        value = BuildConfig.VERSION_NAME,
                    )
                }
                item {
                    SettingRow(
                        title = "Версия API",
                        subtitle = "Библиотека Telegram (TDLib)",
                        icon = Icons.Filled.Info,
                        value = tdlibVersion,
                    )
                }
                item {
                    SettingRow(
                        title = "Номер сборки",
                        icon = Icons.Filled.Build,
                        value = BuildConfig.VERSION_CODE.toString(),
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun UpdateStatus(state: UpdateState, info: UpdateInfo?) {
    val scheme = MaterialTheme.colorScheme
    val isError = state is UpdateState.Error
    val checking = state == UpdateState.Checking
    val label = when (state) {
        UpdateState.Idle -> "Обновление Yougram"
        UpdateState.Checking -> "Проверяем обновления…"
        UpdateState.UpToDate -> "У вас последняя версия"
        is UpdateState.Available -> "Доступно обновление"
        is UpdateState.Downloading -> "Скачиваем обновление…"
        is UpdateState.Ready -> "Обновление готово"
        is UpdateState.Error -> "Ошибка обновления"
    }
    Column(
        Modifier.fillMaxWidth().padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(200.dp), contentAlignment = Alignment.Center) {
            val ink = if (isError) scheme.onErrorContainer else scheme.onPrimaryContainer
            val fill = if (isError) scheme.errorContainer else scheme.primaryContainer
            if (app.yougram.core.ui.rememberReduceMotion()) {
                Box(Modifier.size(200.dp).background(fill, MaterialShapes.Cookie9Sided.toShape()))
            } else {
                app.yougram.core.ui.component.ShapeLoadingIndicator(color = fill, size = 200.dp)
            }
            if (checking) androidx.compose.material3.CircularProgressIndicator(Modifier.size(72.dp), color = ink, strokeWidth = 6.dp)
            else androidx.compose.material3.Icon(
                when (state) {
                    UpdateState.UpToDate, is UpdateState.Ready -> Icons.Filled.Check
                    is UpdateState.Error -> Icons.Filled.Close
                    else -> Icons.Filled.SystemUpdate
                }, null, Modifier.size(104.dp), tint = ink,
            )
        }
        Text(label, fontSize = 26.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center, color = scheme.onSurface)
        Text("Yougram ${info?.versionName ?: BuildConfig.VERSION_NAME}", fontSize = 15.sp,
            color = scheme.onSurfaceVariant)
    }
}

/** Список изменений: каждый пункт с маркером-«печенькой» цвета primary. */
@Composable
private fun ChangelogCard(lines: List<String>) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = plateColor(PlateArea.Settings),
    ) {
        Column(
            Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (lines.isEmpty()) {
                Text(
                    "Список изменений не указан.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                )
            } else {
                lines.forEach { line ->
                    Row(verticalAlignment = Alignment.Top) {
                        Box(
                            Modifier
                                .padding(top = 6.dp)
                                .size(12.dp)
                                .background(scheme.primary, MaterialShapes.Cookie6Sided.toShape()),
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(line, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
    }
}

/** Ошибка проверки или загрузки: карточка цвета errorContainer. */
@Composable
private fun UpdateErrorCard(message: String) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(40.dp),
        color = scheme.errorContainer,
        contentColor = scheme.onErrorContainer,
    ) {
        Row(
            Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            ToneBadge(
                polygon = MaterialShapes.SoftBurst,
                icon = Icons.Filled.ErrorOutline,
                container = scheme.error,
                content = scheme.onError,
                size = 64.dp,
                iconSize = 30.dp,
            )
            Column(Modifier.weight(1f)) {
                Text(tr("Не удалось обновить"), style = MaterialTheme.typography.titleLargeEmphasized)
                Text(message, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

/** Дополнительный нижний отступ страницы под панель с кнопкой (поверх отступа под обычную нижнюю панель). */
private val UpdateBarExtraPadding = 96.dp

/**
 * Нижняя панель страницы обновления: тот же «стеклянный» стиль с размытием, что у остальных панелей клиента.
 * В MainScreen показывается над нижней навигацией, пока открыта страница «Обновление».
 */
@Composable
fun UpdateGlassBar(
    updater: AppUpdater,
    backdrop: BackdropState,
    glass: GlassSettings,
    bottomInset: Dp,
    modifier: Modifier = Modifier,
) {
    val state by updater.state.collectAsState()
    Column(
        modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, bottom = bottomInset + 8.dp)
            .glass(backdrop, glass, RoundedCornerShape(32.dp))
            .padding(12.dp),
    ) {
        UpdateActions(updater, state)
    }
}

/** Прогресс загрузки (если качаем) и большая кнопка действия. */
@Composable
private fun UpdateActions(updater: AppUpdater, s: UpdateState) {
    val context = LocalContext.current
    Column(
        Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (s is UpdateState.Downloading) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Загрузка…", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("${(s.progress * 100).toInt()}%", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            }
            LinearWavyProgressIndicator(
                progress = { s.progress },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        val label = when (s) {
            is UpdateState.Available -> "Скачать"
            is UpdateState.Downloading -> "Загрузка…"
            is UpdateState.Ready -> "Установить"
            UpdateState.Checking -> "Проверка…"
            UpdateState.Idle, UpdateState.UpToDate, is UpdateState.Error -> "Проверить обновления"
        }
        Button(
            onClick = {
                when (s) {
                    is UpdateState.Available -> updater.download()
                    is UpdateState.Ready -> if (!updater.install()) {
                        Toast.makeText(context, tr("Разрешите установку из этого приложения и нажмите снова"), Toast.LENGTH_LONG).show()
                    }
                    UpdateState.Idle, UpdateState.UpToDate, is UpdateState.Error -> updater.check()
                    else -> Unit
                }
            },
            enabled = s !is UpdateState.Downloading && s !is UpdateState.Checking,
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        ) { Text(label, style = MaterialTheme.typography.titleMedium) }
    }
}

/** Разбивает текст `notes` на пункты: по строкам, убирая маркеры «-», «*», «•». */
private fun String.changelogLines(): List<String> =
    lines()
        .map { it.trim().trimStart('-', '*', '•', '·').trim() }
        .filter { it.isNotEmpty() }