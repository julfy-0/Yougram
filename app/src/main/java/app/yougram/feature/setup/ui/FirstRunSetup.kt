package app.yougram.feature.setup.ui

import android.content.Context
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import android.Manifest
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.DataUsage
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.sp
import app.yougram.core.ui.MotionBlurIntensity
import app.yougram.core.ui.theme.Accents
import app.yougram.navbar.NavBarStyle
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.RoundedCorner
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toShape
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.graphics.shapes.RoundedPolygon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.yougram.core.cloud.LocalPhotoBannerRepository
import app.yougram.core.cloud.LocalPhotoBanners
import app.yougram.core.di.AppContainer
import app.yougram.core.i18n.Text
import app.yougram.core.i18n.tr
import app.yougram.core.settings.AutoBackup
import app.yougram.core.settings.BlurType
import app.yougram.core.settings.GlassSettings
import app.yougram.core.settings.SettingsBackup
import app.yougram.core.settings.ThemeMode
import app.yougram.core.ui.component.BannerPalettes
import app.yougram.core.ui.component.BannerPatternNames
import app.yougram.core.ui.component.Button
import app.yougram.core.ui.component.OutlinedButton
import app.yougram.core.ui.component.PhotoBannerImage
import app.yougram.core.ui.component.ProfileBanner
import app.yougram.core.ui.component.LinearWavyProgressIndicator
import app.yougram.core.settings.PlateArea
import app.yougram.core.ui.glass.plateColor
import app.yougram.feature.settings.component.HubSummaryCard
import app.yougram.feature.settings.component.HubToggleCard
import app.yougram.feature.settings.component.PolygonBadge
import app.yougram.feature.settings.component.SectionLabel
import app.yougram.feature.settings.component.SettingGroup
import app.yougram.feature.settings.component.SettingRow
import app.yougram.feature.settings.component.SwitchRow
import app.yougram.feature.settings.component.rememberSlowSpin
import app.yougram.core.ui.theme.selectionChipColors
import app.yougram.feature.badge.data.YougramBanner
import app.yougram.feature.chat.data.BadgeSync
import app.yougram.feature.settings.appearance.GoogleFontPickerDialog
import app.yougram.feature.settings.appearance.importFont
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

private const val MISC = "yougram_misc"
private const val DONE_KEY = "first_setup_done"

/** Шаги: 0 рассказ, 1 восстановление, 2 тема, 3 размытие, 4 шрифт, 5 чаты, 6 интерфейс, 7 уведомления, 8 данные, 9 баннер, 10 копии. */
private const val LAST_STEP = 10

/** Начальная настройка показывается один раз (после входа в аккаунт). */
fun shouldShowFirstSetup(context: Context): Boolean =
    !context.getSharedPreferences(MISC, Context.MODE_PRIVATE).getBoolean(DONE_KEY, false)

fun markFirstSetupDone(context: Context) {
    context.getSharedPreferences(MISC, Context.MODE_PRIVATE).edit().putBoolean(DONE_KEY, true).apply()
}

/**
 * Мастер первой настройки. Первая страница — короткий рассказ про Yougram с кнопками «Пропустить» и «Далее».
 * «Пропустить» спрашивает: пропустить как есть или пропустить и сразу восстановить настройки из Yougram Cloud.
 * Всё применяется сразу (приложение под оверлеем меняется на глазах), кроме публикации баннера в «О себе» —
 * она только по явному согласию и на последнем шаге.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FirstRunSetup(container: AppContainer, onFinished: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings = container.settings
    val cloud = container.cloud
    val photoRepo = LocalPhotoBannerRepository.current

    var step by rememberSaveable { mutableStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    var skipDialog by rememberSaveable { mutableStateOf(false) }

    // Черновик баннера: хранится по полям, чтобы переживать поворот экрана.
    var bPalette by rememberSaveable { mutableStateOf(settings.banner.value?.palette ?: 0) }
    var bPattern by rememberSaveable { mutableStateOf(settings.banner.value?.pattern ?: 0) }
    var bShape by rememberSaveable { mutableStateOf(settings.banner.value?.shape ?: 0) }
    var bTouched by rememberSaveable { mutableStateOf(false) }
    var publish by rememberSaveable { mutableStateOf(false) }
    val draft = YougramBanner(bPalette, bPattern, bShape)

    fun toast(text: String) = Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
    fun task(block: suspend () -> Unit) {
        if (busy) return
        busy = true
        scope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                toast(tr("Ошибка: ") + (e.message ?: ""))
            } finally {
                busy = false
            }
        }
    }

    fun finish(applyBanner: Boolean) = task {
        if (applyBanner) {
            if (bTouched) settings.setBanner(draft)
            val me = photoRepo?.ownUserId?.value?.takeIf { it != 0L } ?: container.chatRepository.ownUserId.value
            if (publish && me != 0L) {
                // Публикуем в «О себе» только после явного согласия; сбой не блокирует выход.
                val result = withTimeoutOrNull(20_000L) {
                    runCatching { container.chatRepository.syncOwnBadge(me, true) }.getOrNull()
                }
                if (result != BadgeSync.Ok) toast(tr("Не удалось опубликовать баннер: включите значок в настройках баннера"))
            }
        }
        markFirstSetupDone(context)
        onFinished()
    }

    /** Пропуск с восстановлением: если копии в облаке нет, остаёмся в мастере и сообщаем об этом. */
    fun skipAndRestoreFromCloud() = task {
        val result = cloud.restoreSettings()
        if (result.isSuccess) {
            markFirstSetupDone(context)
            SettingsBackup.restart(context)
        } else {
            toast(tr("Копия в Yougram Cloud не найдена или недоступна"))
        }
    }

    BackHandler(enabled = step > 0) { step-- }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 20.dp)) {
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                val animated by animateFloatAsState(
                    (step + 1f) / (LAST_STEP + 1),
                    animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                    label = "setupProgress",
                )
                LinearWavyProgressIndicator(progress = { animated }, modifier = Modifier.weight(1f).padding(end = 12.dp))
                Text(
                    "${step + 1} / ${LAST_STEP + 1}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                // На первой странице «Пропустить» стоит внизу рядом с «Далее», на последней уже есть «Готово».
                if (step in 1 until LAST_STEP) {
                    TextButton(onClick = { skipDialog = true }, enabled = !busy) { Text("Пропустить") }
                }
            }

            // Новый шаг выезжает справа налево, возврат — слева направо.
            val offsetSpec = MaterialTheme.motionScheme.defaultSpatialSpec<IntOffset>()
            val fadeSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
            AnimatedContent(
                targetState = step,
                modifier = Modifier.weight(1f),
                transitionSpec = {
                    val forward = targetState > initialState
                    val dir = if (forward) 1 else -1
                    (slideInHorizontally(offsetSpec) { it * dir / 3 } + fadeIn(fadeSpec)) togetherWith
                        (slideOutHorizontally(offsetSpec) { -it * dir / 3 } + fadeOut(fadeSpec))
                },
                label = "setupStep",
            ) { s ->
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    when (s) {
                        0 -> AboutStep()
                        1 -> RestoreStep(
                            busy = busy,
                            onRestoreFile = { uri ->
                                task {
                                    withContext(Dispatchers.IO) {
                                        context.contentResolver.openInputStream(uri)!!.use { SettingsBackup.import(context, it) }.getOrThrow()
                                    }
                                    markFirstSetupDone(context)
                                    SettingsBackup.restart(context)
                                }
                            },
                            onRestoreCloud = { skipAndRestoreFromCloud() },
                        )
                        2 -> ThemeStep(container)
                        3 -> BlurStep(container)
                        4 -> FontStep(container)
                        5 -> ChatsStep(container)
                        6 -> InterfaceStep(container)
                        7 -> NotificationsStep(container)
                        8 -> DataStep(container)
                        9 -> BannerStep(
                            draft = draft,
                            publish = publish,
                            onPublish = { publish = it },
                            onDraft = { b -> bPalette = b.palette; bPattern = b.pattern; bShape = b.shape; bTouched = true },
                        )
                        else -> BackupStep(container)
                    }
                }
            }

            Row(
                Modifier.fillMaxWidth().padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                when {
                    step == 0 -> OutlinedButton(
                        onClick = { skipDialog = true },
                        enabled = !busy,
                        modifier = Modifier.weight(1f).heightIn(min = 56.dp),
                    ) { Text("Пропустить") }
                    else -> OutlinedButton(
                        onClick = { step-- },
                        enabled = !busy,
                        modifier = Modifier.weight(1f).heightIn(min = 56.dp),
                    ) { Text("Назад") }
                }
                Button(
                    onClick = { if (step < LAST_STEP) step++ else finish(applyBanner = true) },
                    enabled = !busy,
                    modifier = Modifier.weight(1f).heightIn(min = 56.dp),
                ) { Text(if (step < LAST_STEP) "Далее" else "Готово") }
            }
        }
    }

    if (skipDialog) {
        AlertDialog(
            onDismissRequest = { skipDialog = false },
            shape = RoundedCornerShape(32.dp),
            title = { Text("Пропустить настройку?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Если вы уже пользовались Yougram, можно сразу вернуть оформление и навигацию из Yougram Cloud. " +
                            "Сервер получит ваш Telegram ID, а Yougram перезапустится.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Button(
                        onClick = { skipDialog = false; skipAndRestoreFromCloud() },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    ) { Text("Пропустить и восстановить из облака") }
                    OutlinedButton(
                        onClick = { skipDialog = false; finish(applyBanner = false) },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    ) { Text("Пропустить без восстановления") }
                }
            },
            confirmButton = { TextButton(onClick = { skipDialog = false }) { Text("Продолжить настройку") } },
        )
    }
}

// ---------------------------------------------------------------- общие кусочки (Material 3 Expressive)

/** Шапка шага: вращающаяся фигура-значок, заголовок и пояснение. */
@Composable
private fun StepHeader(polygon: RoundedPolygon, icon: ImageVector, tone: Int, title: String, subtitle: String) {
    Row(
        Modifier.fillMaxWidth().padding(bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        PolygonBadge(polygon, icon, tone = tone, size = 64.dp, iconSize = 30.dp, rotation = rememberSlowSpin())
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.headlineMediumEmphasized)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Подложка секции: та же плашка, что у групп настроек, с крупным скруглением. */
@Composable
private fun Plate(content: @Composable ColumnScope.() -> Unit) {
    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(28.dp), color = plateColor(PlateArea.Settings)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp), content = content)
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int = 0,
    onFinished: (() -> Unit)? = null,
    onChange: (Float) -> Unit,
) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.titleSmallEmphasized)
        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer) {
            Text(valueText, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp))
        }
    }
    Slider(value = value, onValueChange = onChange, valueRange = range, steps = steps, onValueChangeFinished = onFinished)
}

/** Крупные плитки выбора: выбранная скругляется сильнее и заливается цветом (как выбор вида значка). */
@Composable
private fun ChoiceTiles(options: List<Triple<String, ImageVector?, Boolean>>, onSelect: (Int) -> Unit) {
    val spatial = MaterialTheme.motionScheme.fastSpatialSpec<androidx.compose.ui.unit.Dp>()
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEachIndexed { index, (name, icon, selected) ->
            val corner by animateDpAsState(if (selected) 32.dp else 16.dp, spatial, label = "tileCorner")
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(corner))
                    .background(
                        if (selected) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceContainerHighest,
                    )
                    .clickable { onSelect(index) }
                    .padding(vertical = 16.dp),
            ) {
                if (icon != null) {
                    Icon(
                        icon, null,
                        tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(28.dp),
                    )
                }
                Text(
                    name,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }
    }
}

// ---------------------------------------------------------------- шаги

/** Страница 1: короткий рассказ про Yougram. */
@Composable
private fun AboutStep() {
    val scheme = MaterialTheme.colorScheme
    Surface(
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(48.dp),
        color = scheme.primaryContainer,
        contentColor = scheme.onPrimaryContainer,
    ) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            PolygonBadge(MaterialShapes.Cookie12Sided, Icons.Filled.AutoAwesome, tone = 0, size = 112.dp, iconSize = 52.dp, rotation = rememberSlowSpin())
            Text("Добро пожаловать в Yougram", style = MaterialTheme.typography.headlineMediumEmphasized, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            Text(
                "Telegram, который подстраивается под вас",
                style = MaterialTheme.typography.titleMedium,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    }
    Plate {
        Text(
            "Yougram — неофициальный клиент Telegram на базе TDLib. Его делают ради двух вещей: чтобы мессенджер " +
                "выглядел современно, в духе Material 3 Expressive, и чтобы в нём можно было настроить почти всё — " +
                "тему, размытие, шрифты, чаты и уведомления.",
            style = MaterialTheme.typography.bodyLarge,
        )
        Text(
            "Клиент растёт вместе с пользователями: плагины, музыка, ивенты, баннеры профиля и Yougram Cloud, " +
                "который переносит ваши настройки на новое устройство.",
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
    SettingGroup {
        item { SettingRow("Настраивается под вас", icon = Icons.Filled.Palette, subtitle = "Тема, акценты, размытие, шрифт, скругления") }
        item { SettingRow("Плагины и музыка", icon = Icons.Filled.Extension, subtitle = "Расширяйте клиент и слушайте свою музыку") }
        item { SettingRow("Копии настроек", icon = Icons.Filled.Cloud, subtitle = "Файл или Yougram Cloud — настройки не пропадут") }
    }
    Text(
        "Дальше — несколько коротких шагов. Всё можно изменить позже в настройках.",
        style = MaterialTheme.typography.bodyMedium,
        color = scheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
    )
}

@Composable
private fun RestoreStep(busy: Boolean, onRestoreFile: (Uri) -> Unit, onRestoreCloud: () -> Unit) {
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) onRestoreFile(uri) }
    var confirmCloud by remember { mutableStateOf(false) }
    StepHeader(MaterialShapes.Cookie9Sided, Icons.Filled.Restore, 0, tr("Уже настраивали Yougram?"), tr("Верните настройки из копии — шаги ниже пропустятся"))
    SettingGroup {
        item {
            SettingRow(
                "Загрузить из резервной копии", icon = Icons.Filled.FileUpload,
                subtitle = "Файл .zip; приложение перезапустится, настройка закончится сразу",
                onClick = { if (!busy) pick.launch(arrayOf("application/zip", "application/octet-stream")) },
            )
        }
        item {
            SettingRow(
                "Восстановить из Yougram Cloud", icon = Icons.Filled.CloudDownload,
                subtitle = "Оформление и навигация с вашего прошлого устройства",
                onClick = { if (!busy) confirmCloud = true },
            )
        }
    }
    Text(
        tr("Если это ваш первый запуск — просто нажмите «Далее»."),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
    )
    if (confirmCloud) {
        AlertDialog(
            onDismissRequest = { confirmCloud = false },
            shape = RoundedCornerShape(32.dp),
            title = { Text("Восстановить из Yougram Cloud?") },
            text = { Text("Сервер получит ваш Telegram ID. Копия доступна по ID без пароля. Она заменит настройки оформления и навигации, затем Yougram перезапустится.") },
            confirmButton = { TextButton(onClick = { confirmCloud = false; onRestoreCloud() }) { Text("Восстановить") } },
            dismissButton = { TextButton(onClick = { confirmCloud = false }) { Text("Отмена") } },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ThemeStep(container: AppContainer) {
    val settings = container.settings
    val theme by settings.theme.collectAsState()
    val navStyle by settings.navBarStyle.collectAsState()
    val spatial = MaterialTheme.motionScheme.fastSpatialSpec<androidx.compose.ui.unit.Dp>()
    StepHeader(MaterialShapes.Sunny, Icons.Filled.Palette, 0, tr("Тема"), tr("Режим, цвета и скругление интерфейса"))
    val modes = listOf(
        Triple("Системная", Icons.Filled.PhoneAndroid, ThemeMode.System),
        Triple("Светлая", Icons.Filled.LightMode, ThemeMode.Light),
        Triple("Тёмная", Icons.Filled.DarkMode, ThemeMode.Dark),
    )
    ChoiceTiles(modes.map { (n, i, m) -> Triple(tr(n), i as ImageVector?, theme.mode == m) }) { settings.setThemeMode(modes[it].third) }
    HubToggleCard(
        title = tr("Цвета из обоев"),
        subtitle = tr("Material You: акцент берётся из системы"),
        icon = Icons.Filled.Palette,
        polygon = MaterialShapes.Flower,
        checked = theme.dynamic,
        onCheckedChange = settings::setDynamicColor,
    )
    if (!theme.dynamic) {
        SectionLabel("Акцентный цвет")
        Plate {
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Accents.forEachIndexed { index, accent ->
                    val selected = theme.customAccent == 0 && theme.accent == index
                    val corner by animateDpAsState(if (selected) 14.dp else 22.dp, spatial, label = "accentCorner")
                    val swatch = RoundedCornerShape(corner)
                    Box(
                        Modifier
                            .size(44.dp)
                            .clip(swatch)
                            .background(accent.color)
                            .then(if (selected) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, swatch) else Modifier)
                            .clickable { settings.setAccent(index) },
                        contentAlignment = Alignment.Center,
                    ) { if (selected) Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size(22.dp)) }
                }
            }
        }
    }
    Plate {
        LabeledSlider(
            tr("Скругление углов"), "${(theme.cornerScale * 100).toInt()}%",
            theme.cornerScale, 0f..1.5f,
        ) { settings.setCornerScale(it) }
    }
    SectionLabel("Нижняя панель")
    ChoiceTiles(NavBarStyle.entries.map { Triple(tr(it.title), null as ImageVector?, navStyle == it) }) {
        settings.setNavBarStyle(NavBarStyle.entries[it])
    }
    Text(
        tr(navStyle.hint),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 8.dp),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BlurStep(container: AppContainer) {
    val settings = container.settings
    val glass by settings.glass.collectAsState()
    StepHeader(MaterialShapes.SoftBurst, Icons.Filled.BlurOn, 1, tr("Размытие"), tr("Стеклянные панели: шапка, нижняя панель, плашки"))

    val scheme = MaterialTheme.colorScheme
    Box(Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(36.dp)).background(scheme.surfaceContainer)) {
        Box(Modifier.fillMaxSize().then(if (glass.blurRadius > 0f) Modifier.blur(glass.blurRadius.dp) else Modifier)) {
            Box(Modifier.offset(16.dp, 28.dp).size(76.dp).background(scheme.primary, MaterialShapes.Cookie9Sided.toShape()))
            Box(Modifier.offset(130.dp, 64.dp).size(84.dp).background(scheme.tertiary, MaterialShapes.Flower.toShape()))
            Box(Modifier.offset(230.dp, 12.dp).size(64.dp).background(scheme.secondary, MaterialShapes.SoftBurst.toShape()))
        }
        Surface(
            Modifier.align(Alignment.Center).fillMaxWidth(0.7f).height(54.dp),
            shape = RoundedCornerShape(28.dp),
            color = scheme.surface.copy(alpha = glass.opacity),
        ) { Box(contentAlignment = Alignment.Center) { Text("Стеклянная панель", style = MaterialTheme.typography.titleSmallEmphasized) } }
    }

    Plate {
        LabeledSlider(
            tr("Сила размытия"), "${glass.blurRadius.toInt()} dp",
            glass.blurRadius, 0f..GlassSettings.MAX_BLUR,
        ) { settings.setBlur(it) }
        LabeledSlider(
            tr("Плотность панелей"), "${(glass.opacity * 100).toInt()}%",
            glass.opacity, 0f..1f,
        ) { settings.setOpacity(it) }
        LabeledSlider(
            tr("Размытие под нижней панелью"), "${glass.bottomBarBlur.toInt()} dp",
            glass.bottomBarBlur, 0f..GlassSettings.MAX_BOTTOM_BAR_BLUR,
        ) { settings.setBottomBarBlur(it) }
    }
    SectionLabel("Алгоритм")
    ChoiceTiles(BlurType.entries.map { Triple(it.title, null as ImageVector?, glass.blurType == it) }) {
        settings.setBlurType(BlurType.entries[it])
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        HubToggleCard(
            title = tr("Жидкое стекло"),
            subtitle = tr("Преломление вместо обычного размытия (Android 13+)"),
            icon = Icons.Filled.BlurOn,
            polygon = MaterialShapes.Cookie6Sided,
            checked = glass.liquid,
            onCheckedChange = settings::setLiquid,
        )
    }
}

@Composable
private fun FontStep(container: AppContainer) {
    val settings = container.settings
    val theme by settings.theme.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var googleDialog by remember { mutableStateOf(false) }

    if (googleDialog) {
        GoogleFontPickerDialog(
            selected = theme.googleFont,
            onSelect = { name ->
                theme.fontPath?.let { runCatching { File(it).delete() } }
                settings.setGoogleFont(name)
                googleDialog = false
            },
            onDismiss = { googleDialog = false },
        )
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            val result = withContext(Dispatchers.IO) { importFont(context, uri) }
            if (result == null) {
                Toast.makeText(context, tr("Не удалось открыть шрифт: нужен файл .ttf или .otf"), Toast.LENGTH_LONG).show()
            } else {
                val old = theme.fontPath
                settings.setCustomFont(result.first, result.second)
                if (old != null && old != result.first) runCatching { File(old).delete() }
            }
        }
    }

    StepHeader(MaterialShapes.Clover4Leaf, Icons.Filled.TextFields, 2, tr("Шрифт"), tr("Меняется во всём приложении"))
    Surface(
        shape = RoundedCornerShape(36.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(20.dp)) {
            Text("Съешь ещё этих мягких французских булок", style = MaterialTheme.typography.titleLargeEmphasized)
            Text("The quick brown fox jumps over the lazy dog 0123456789", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 6.dp))
        }
    }
    SettingGroup {
        item {
            SettingRow(
                "Шрифт из Google Fonts", icon = Icons.Filled.TextFields,
                subtitle = theme.googleFont ?: "Не выбран", value = "Выбрать",
                onClick = { googleDialog = true },
            )
        }
        item {
            SettingRow(
                "Шрифт из файла", icon = Icons.Filled.FileUpload,
                subtitle = theme.fontName ?: "Файл .ttf или .otf", value = "Выбрать",
                onClick = { picker.launch(arrayOf("*/*")) },
            )
        }
        if (theme.fontPath != null || theme.googleFont != null) {
            item {
                SettingRow("Вернуть системный шрифт", icon = Icons.Filled.Restore, onClick = {
                    theme.fontPath?.let { runCatching { File(it).delete() } }
                    settings.setCustomFont(null, null)
                    settings.setGoogleFont(null)
                })
            }
        }
    }
    Plate {
        LabeledSlider(
            tr("Жирность"), (if (theme.fontWeightShift > 0) "+" else "") + theme.fontWeightShift,
            theme.fontWeightShift.toFloat(), -200f..200f, steps = 7,
        ) { settings.setFontWeightShift(it.toInt()) }
        LabeledSlider(
            tr("Скругление букв"), "${theme.fontRoundness}",
            theme.fontRoundness.toFloat(), 0f..100f,
        ) { settings.setFontRoundness(it.toInt()) }
    }
    SettingGroup {
        item { SwitchRow("Курсив", theme.fontItalic, settings::setFontItalic, icon = Icons.Filled.FormatBold) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BannerStep(
    draft: YougramBanner,
    publish: Boolean,
    onPublish: (Boolean) -> Unit,
    onDraft: (YougramBanner) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val photoRepo = LocalPhotoBannerRepository.current
    val ownId = photoRepo?.ownUserId?.collectAsState()?.value ?: 0L
    val ownPhoto = LocalPhotoBanners.current[ownId]
    var confirmPhoto by remember { mutableStateOf(false) }
    var uploading by remember { mutableStateOf(false) }
    val spatial = MaterialTheme.motionScheme.fastSpatialSpec<androidx.compose.ui.unit.Dp>()
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null || photoRepo == null) return@rememberLauncherForActivityResult
        uploading = true
        scope.launch {
            if (photoRepo.upload(uri)) {
                onDraft(draft.copy(pattern = YougramBanner.PATTERN_PHOTO))
                Toast.makeText(context, tr("Фото-баннер сохранён"), Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, tr("Не удалось загрузить фото"), Toast.LENGTH_SHORT).show()
            }
            uploading = false
        }
    }

    StepHeader(MaterialShapes.Cookie9Sided, Icons.Filled.Image, 3, tr("Баннер профиля"), tr("Виден пользователям Yougram"))
    val shape = RoundedCornerShape(36.dp)
    if (draft.isPhoto && ownPhoto != null) {
        Box(Modifier.fillMaxWidth().height(220.dp).clip(shape)) { PhotoBannerImage(ownPhoto, Modifier.fillMaxSize()) }
    } else {
        ProfileBanner(draft.takeUnless { it.isPhoto } ?: draft.copy(pattern = 0), Modifier.fillMaxWidth().height(140.dp).clip(shape))
    }
    if (photoRepo != null) {
        Button(onClick = { confirmPhoto = true }, enabled = !uploading, modifier = Modifier.fillMaxWidth()) {
            Text(if (uploading) "Загрузка…" else if (draft.isPhoto) "Заменить фото" else "Своё фото")
        }
    }

    SectionLabel("Цвет")
    Plate {
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            BannerPalettes.withIndex().forEach { (index, colors) ->
                val selected = draft.palette == index
                // Выбранный цвет из круга превращается в скруглённый квадрат с галочкой.
                val corner by animateDpAsState(if (selected) 14.dp else 20.dp, spatial, label = "swatchCorner")
                val swatch = RoundedCornerShape(corner)
                Box(
                    Modifier
                        .size(40.dp)
                        .clip(swatch)
                        .background(Brush.linearGradient(listOf(colors.first, colors.second)))
                        .then(if (selected) Modifier.border(3.dp, MaterialTheme.colorScheme.primary, swatch) else Modifier)
                        .clickable { onDraft(draft.copy(palette = index)) },
                    contentAlignment = Alignment.Center,
                ) { if (selected) Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size(20.dp)) }
            }
        }
    }
    SectionLabel("Узор")
    Plate {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BannerPatternNames.forEachIndexed { index, name ->
                FilterChip(
                    colors = selectionChipColors(),
                    selected = draft.pattern == index,
                    onClick = { onDraft(draft.copy(pattern = index)) },
                    label = { Text(name) },
                    shape = RoundedCornerShape(14.dp),
                )
            }
        }
    }
    HubToggleCard(
        title = tr("Опубликовать баннер и значок"),
        subtitle = tr("Метка запишется в «О себе» при завершении. Можно изменить позже."),
        icon = Icons.Filled.VerifiedUser,
        polygon = MaterialShapes.Cookie12Sided,
        checked = publish,
        onCheckedChange = onPublish,
    )

    if (confirmPhoto) {
        AlertDialog(
            onDismissRequest = { confirmPhoto = false },
            shape = RoundedCornerShape(32.dp),
            title = { Text("Фотобаннер в Yougram Cloud") },
            text = { Text("Выбранное фото и ваш Telegram ID будут отправлены на сервер Yougram Cloud. Баннер будет доступен другим пользователям по ID.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmPhoto = false
                    pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }) { Text("Выбрать фото") }
            },
            dismissButton = { TextButton(onClick = { confirmPhoto = false }) { Text("Отмена") } },
        )
    }
}

@Composable
private fun BubblePreview(textSize: Int, radius: Int, opacity: Int) {
    val scheme = MaterialTheme.colorScheme
    val r = radius.dp
    val tail = (radius / 4).dp
    val alpha = opacity / 100f
    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(36.dp), color = scheme.surfaceContainer) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Surface(
                Modifier.fillMaxWidth(0.82f),
                shape = RoundedCornerShape(r, r, r, tail),
                color = scheme.surfaceContainerHighest.copy(alpha = alpha),
            ) {
                Text(
                    "Привет! Как тебе новый вид Yougram?",
                    fontSize = textSize.sp,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Surface(
                    shape = RoundedCornerShape(r, r, tail, r),
                    color = scheme.primaryContainer.copy(alpha = alpha),
                    contentColor = scheme.onPrimaryContainer,
                ) {
                    Text(
                        "Выглядит отлично",
                        fontSize = textSize.sp,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatsStep(container: AppContainer) {
    val settings = container.settings
    val chat by settings.chatPrefs.collectAsState()
    StepHeader(MaterialShapes.Pentagon, Icons.Filled.Chat, 1, tr("Чаты"), tr("Как выглядят сообщения и список чатов"))
    BubblePreview(chat.textSize, chat.bubbleRadius, chat.bubbleOpacity)
    Plate {
        LabeledSlider(
            tr("Размер текста сообщений"), "${chat.textSize} sp",
            chat.textSize.toFloat(), 12f..24f, steps = 11,
        ) { v -> settings.updateChatPrefs { it.copy(textSize = v.toInt()) } }
        LabeledSlider(
            tr("Скругление пузырей"), "${chat.bubbleRadius} dp",
            chat.bubbleRadius.toFloat(), 0f..28f,
        ) { v -> settings.updateChatPrefs { it.copy(bubbleRadius = v.toInt()) } }
        LabeledSlider(
            tr("Прозрачность пузырей"), "${chat.bubbleOpacity}%",
            chat.bubbleOpacity.toFloat(), 20f..100f,
        ) { v -> settings.updateChatPrefs { it.copy(bubbleOpacity = v.toInt()) } }
    }
    SectionLabel("Строк в списке чатов")
    ChoiceTiles(listOf(2, 3).map { Triple(tr("$it строки"), null as ImageVector?, chat.listLines == it) }) { i ->
        settings.updateChatPrefs { it.copy(listLines = listOf(2, 3)[i]) }
    }
    SettingGroup {
        item {
            SwitchRow(
                "Enter отправляет сообщение", chat.enterToSend,
                { v -> settings.updateChatPrefs { it.copy(enterToSend = v) } },
                subtitle = "Иначе Enter — новая строка", icon = Icons.AutoMirrored.Filled.Send,
            )
        }
        item {
            SwitchRow(
                "Прокручивать к новым сообщениям", chat.autoScrollNew,
                { v -> settings.updateChatPrefs { it.copy(autoScrollNew = v) } },
                subtitle = "Если вы у самого низа чата", icon = Icons.Filled.Chat,
            )
        }
        item {
            SwitchRow(
                "Скрыть истории", chat.hideStories,
                { v -> settings.updateChatPrefs { it.copy(hideStories = v) } },
                subtitle = "Полоса историй над списком чатов", icon = Icons.Filled.RoundedCorner,
            )
        }
    }
}

@Composable
private fun InterfaceStep(container: AppContainer) {
    val settings = container.settings
    val chat by settings.chatPrefs.collectAsState()
    val motionBlur by settings.motionBlur.collectAsState()
    val powerSaving by settings.powerSaving.collectAsState()
    var scale by remember { mutableStateOf(chat.uiScale.toFloat()) }
    StepHeader(MaterialShapes.Clover4Leaf, Icons.Filled.Tune, 2, tr("Интерфейс"), tr("Масштаб, анимации и отклик"))
    Plate {
        // Масштаб меняет плотность всего дерева, поэтому применяем, когда палец отпущен.
        LabeledSlider(
            tr("Масштаб интерфейса"), "${scale.toInt()}%",
            scale, 70f..130f,
            onFinished = { settings.updateChatPrefs { it.copy(uiScale = scale.toInt().coerceIn(70, 130)) } },
        ) { scale = it }
        LabeledSlider(
            tr("Размытие при прокрутке"), if (motionBlur <= 0f) tr("Выкл.") else "${(motionBlur * 100).toInt()}%",
            motionBlur, 0f..MotionBlurIntensity.MAX,
        ) { settings.setMotionBlur(it) }
    }
    SettingGroup {
        item {
            SwitchRow(
                "Вибрация", chat.haptics,
                { v -> settings.updateChatPrefs { it.copy(haptics = v) } },
                subtitle = "Тактильный отклик в интерфейсе", icon = Icons.Filled.Vibration,
            )
        }
        item {
            SwitchRow(
                "Энергосбережение", powerSaving, settings::setPowerSaving,
                subtitle = "Отключает размытие панелей, чтобы экономить заряд", icon = Icons.Filled.BatterySaver,
            )
        }
    }
}

@Composable
private fun NotificationsStep(container: AppContainer) {
    val settings = container.settings
    val n by settings.notifications.collectAsState()
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    StepHeader(MaterialShapes.SoftBurst, Icons.Filled.Notifications, 3, tr("Уведомления"), tr("О чём и как вас предупреждать"))
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        SettingGroup {
            item {
                SettingRow(
                    "Разрешить уведомления", icon = Icons.Filled.Notifications,
                    subtitle = "Системное разрешение Android", value = "Разрешить",
                    onClick = { permission.launch(Manifest.permission.POST_NOTIFICATIONS) },
                )
            }
        }
    }
    SectionLabel("Показывать для")
    SettingGroup {
        item { SwitchRow("Личные чаты", n.privateChats, { v -> settings.updateNotifications { it.copy(privateChats = v) } }, icon = Icons.Filled.Chat) }
        item { SwitchRow("Группы", n.groups, { v -> settings.updateNotifications { it.copy(groups = v) } }, icon = Icons.Filled.Contacts) }
        item { SwitchRow("Каналы", n.channels, { v -> settings.updateNotifications { it.copy(channels = v) } }, icon = Icons.Filled.Public) }
        item { SwitchRow("Реакции", n.reactions, { v -> settings.updateNotifications { it.copy(reactions = v) } }, icon = Icons.Filled.AutoAwesome) }
    }
    SectionLabel("Как")
    SettingGroup {
        item { SwitchRow("Звук", n.sound, { v -> settings.updateNotifications { it.copy(sound = v) } }, icon = Icons.Filled.Notifications) }
        item { SwitchRow("Вибрация", n.vibration, { v -> settings.updateNotifications { it.copy(vibration = v) } }, icon = Icons.Filled.Vibration) }
        item { SwitchRow("Текст сообщения", n.preview, { v -> settings.updateNotifications { it.copy(preview = v) } }, subtitle = "Показывать содержимое в уведомлении", icon = Icons.Filled.Visibility) }
        item { SwitchRow("Работа в фоне", n.backgroundConnection, { v -> settings.updateNotifications { it.copy(backgroundConnection = v) } }, subtitle = "Уведомления приходят, когда приложение закрыто", icon = Icons.Filled.Speed) }
    }
}

@Composable
private fun DataStep(container: AppContainer) {
    val settings = container.settings
    val data by settings.dataPrefs.collectAsState()
    val privacy by settings.privacyPrefs.collectAsState()
    StepHeader(MaterialShapes.Cookie6Sided, Icons.Filled.Lock, 4, tr("Данные и приватность"), tr("Трафик, автозагрузка и личные данные"))
    SectionLabel("Автозагрузка медиа")
    SettingGroup {
        item { SwitchRow("По Wi-Fi", data.autoWifi, { v -> settings.updateDataPrefs { it.copy(autoWifi = v) } }, icon = Icons.Filled.Wifi) }
        item { SwitchRow("По мобильной сети", data.autoMobile, { v -> settings.updateDataPrefs { it.copy(autoMobile = v) } }, icon = Icons.Filled.DataUsage) }
        item { SwitchRow("В роуминге", data.autoRoaming, { v -> settings.updateDataPrefs { it.copy(autoRoaming = v) } }, icon = Icons.Filled.Public) }
        item { SwitchRow("Потоковое видео", data.streamMedia, { v -> settings.updateDataPrefs { it.copy(streamMedia = v) } }, subtitle = "Смотреть, не дожидаясь полной загрузки", icon = Icons.Filled.Speed) }
    }
    SectionLabel("Приватность")
    SettingGroup {
        item {
            SwitchRow(
                "Предпросмотр ссылок", privacy.linkPreview, { v -> settings.updatePrivacyPrefs { it.copy(linkPreview = v) } },
                subtitle = "Запросы идут через серверы Telegram", icon = Icons.Filled.Link,
            )
        }
        item {
            SwitchRow(
                "Скрыть мой номер и юзернейм", privacy.hideOwnContacts, { v -> settings.updatePrivacyPrefs { it.copy(hideOwnContacts = v) } },
                subtitle = "В интерфейсе клиента, например на скриншотах", icon = Icons.Filled.Lock,
            )
        }
    }
}

@Composable
private fun BackupStep(container: AppContainer) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state by AutoBackup.state.collectAsState()
    var saving by remember { mutableStateOf(false) }
    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) AutoBackup.setFolder(context, uri)
    }
    androidx.compose.runtime.LaunchedEffect(Unit) { AutoBackup.load(context) }

    StepHeader(MaterialShapes.Cookie6Sided, Icons.Filled.Backup, 5, tr("Резервные копии"), tr("Хранятся 5 последних копий настроек"))
    HubToggleCard(
        title = tr("Автокопия настроек"),
        subtitle = tr("Оформление, шрифты, обои, плагины. Аккаунты и пароли не входят."),
        icon = Icons.Filled.History,
        polygon = MaterialShapes.Sunny,
        checked = state.enabled,
        onCheckedChange = { AutoBackup.setEnabled(context, it) },
    )
    val folderName = state.folder?.let { Uri.parse(it).lastPathSegment?.substringAfterLast(':')?.ifBlank { null } }
    SettingGroup {
        item {
            SettingRow(
                "Куда сохранять", icon = Icons.Filled.Folder,
                subtitle = folderName?.let { tr("Папка: ") + it } ?: "Папка приложения (удалится вместе с приложением)",
                value = "Выбрать",
                onClick = { folderPicker.launch(null) },
            )
        }
        if (state.folder != null) {
            item { SettingRow("Вернуть папку приложения", icon = Icons.Filled.Restore, onClick = { AutoBackup.setFolder(context, null) }) }
        }
        item {
            SwitchRow(
                "Дублировать в Yougram Cloud", state.cloud, { AutoBackup.setCloud(context, it) },
                subtitle = "Сервер получит ваш Telegram ID и настройки оформления",
                icon = Icons.Filled.CloudUpload,
            )
        }
        item {
            SettingRow(
                "Сохранить копию сейчас", icon = Icons.Filled.Save,
                subtitle = if (saving) "Сохраняю…" else null,
                onClick = {
                    if (saving) return@SettingRow
                    saving = true
                    scope.launch {
                        val ok = AutoBackup.backupNow(context)
                        Toast.makeText(context, tr(if (ok) "Копия сохранена" else "Не удалось сохранить копию"), Toast.LENGTH_SHORT).show()
                        saving = false
                    }
                },
            )
        }
    }
}
