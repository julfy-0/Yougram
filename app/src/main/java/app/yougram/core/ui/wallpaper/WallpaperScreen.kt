@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.yougram.core.ui.wallpaper

import app.yougram.core.ui.theme.ChatPalette
import app.yougram.core.ui.theme.messageColors
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.yougram.core.i18n.Text
import app.yougram.core.i18n.tr
import app.yougram.core.ui.motionBlurHorizontal
import app.yougram.core.ui.motionBlurVertical
import app.yougram.feature.settings.component.ConnectedChoiceGroup
import app.yougram.feature.settings.component.DotSlider
import app.yougram.feature.settings.component.LocalExpressiveSettings
import app.yougram.feature.settings.component.SectionLabel
import app.yougram.feature.settings.component.SettingGroup
import app.yougram.feature.settings.component.SettingRow
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/** Полноэкранный выбор обоев поверх текущего экрана (диалог), навигация не нужна. */
@Composable
fun WallpaperDialog(onDismiss: () -> Unit) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            CompositionLocalProvider(LocalExpressiveSettings provides true) {
                WallpaperScreen(onBack = onDismiss)
            }
        }
    }
}

@Composable
fun WallpaperScreen(extra: (@Composable () -> Unit)? = null, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilledTonalIconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("Назад"))
            }
            Spacer(Modifier.size(12.dp))
            Text(
                "Обои чата",
                style = MaterialTheme.typography.headlineSmallEmphasized,
                modifier = Modifier.weight(1f),
            )
        }
        Column(
            Modifier.weight(1f).motionBlurVertical().verticalScroll(rememberScrollState()).padding(horizontal = 12.dp),
        ) {
            extra?.invoke()
            WallpaperContent()
            Spacer(Modifier.height(24.dp))
        }
    }
}

private val WallpaperTabs = listOf("Цвета", "Узоры", "Фото", "Свой")

/** Содержимое выбора обоев без собственной прокрутки и шапки: встраивается в «Настройки → Внешний вид». */
@Composable
fun WallpaperContent() {
    val context = LocalContext.current
    val store = app.yougram.core.ui.wallpaper.LocalWallpaperStore.current ?: remember { WallpaperStore.get(context) }
    val config by store.config.collectAsState()
    val scope = rememberCoroutineScope()
    var tab by remember {
        mutableIntStateOf(
            when {
                config.kind == WallpaperKind.Pattern -> 1
                config.kind == WallpaperKind.Photo -> 2
                config.kind == WallpaperKind.Preset && config.presetId == CustomPresetId -> 3
                else -> 0
            },
        )
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            runCatching { store.setPhoto(uri) }
                .onFailure { Toast.makeText(context, tr("Не удалось загрузить фото"), Toast.LENGTH_SHORT).show() }
        }
    }

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ChatPalette(config) { Preview(config) }
        ConnectedChoiceGroup(
            options = listOf(0, 1, 2, 3),
            selected = tab,
            label = { WallpaperTabs[it] },
            onSelect = { tab = it },
        )
        when (tab) {
            0 -> PresetsTab(config, store)
            1 -> PatternsTab(config, store)
            3 -> CustomTab(config, store)
            else -> PhotoTab(config, store, onPick = {
                picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            })
        }
        SettingGroup {
            if (config.kind != WallpaperKind.Topo) item {
                SettingRow(
                    title = "Обои по умолчанию",
                    subtitle = "Топографические линии в цветах акцента",
                    icon = Icons.Filled.Image,
                    onClick = { store.update { it.copy(kind = WallpaperKind.Topo) } },
                )
            }
            if (config.kind != WallpaperKind.None) item {
                SettingRow(
                    title = "Убрать обои",
                    subtitle = "Вернуть обычный фон чата",
                    icon = Icons.Filled.DeleteOutline,
                    onClick = { store.update { it.copy(kind = WallpaperKind.None) } },
                )
            }
        }
    }
}

@Composable
private fun Preview(config: WallpaperConfig) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(248.dp)
            .clip(RoundedCornerShape(40.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant),
    ) {
        WallpaperBackground(config, Modifier.fillMaxSize(), patternScale = 0.8f)
        Surface(
            modifier = Modifier.align(Alignment.TopStart).padding(16.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
        ) {
            Text(
                "Предпросмотр",
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                style = MaterialTheme.typography.labelMedium,
            )
        }
        Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.Bottom) {
            Bubble("Привет! Как тебе такие обои?", mine = false)
            Spacer(Modifier.height(6.dp))
            Bubble("Выглядит отлично", mine = true)
        }
    }
}

@Composable
private fun Bubble(text: String, mine: Boolean) {
    val colors = messageColors(mine)
    val shape = RoundedCornerShape(
        topStart = 20.dp,
        topEnd = 20.dp,
        bottomEnd = if (mine) 6.dp else 20.dp,
        bottomStart = if (mine) 20.dp else 6.dp,
    )
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start) {
        Text(
            text,
            color = colors.text,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier
                .clip(shape)
                .background(colors.background)
                .padding(horizontal = 14.dp, vertical = 9.dp),
        )
    }
}

@Composable
private fun PresetsTab(config: WallpaperConfig, store: WallpaperStore) {
    SectionLabel("Рисунки Yougram")
    SettingGroup {
        item {
            Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DoodleDesign.entries.forEach { palette ->
                    Tile(
                        selected = config.kind == WallpaperKind.Doodles && config.doodleDesign == palette,
                        title = palette.title,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            store.update { it.copy(kind = WallpaperKind.Doodles, doodleDesign = palette) }
                        },
                    ) {
                        DoodleWallpaper(palette, config.patternIntensity, Modifier.fillMaxSize(), config.doodleScale)
                    }
                }
            }
        }
        if (config.kind == WallpaperKind.Doodles) item {
            SliderRow("Масштаб рисунка", config.doodleScale, 1f..2f, percent = true) { v ->
                store.update { it.copy(doodleScale = v) }
            }
        }
        if (config.kind == WallpaperKind.Doodles) item {
            SliderRow("Яркость узора", config.patternIntensity, 0.04f..0.4f, percent = true) { v ->
                store.update { it.copy(patternIntensity = v) }
            }
        }
    }
    SectionLabel("Градиенты")
    SettingGroup {
        item {
            Column(Modifier.padding(16.dp)) {
                WallpaperPresets.chunked(4).forEach { row ->
                    Row(
                        Modifier.fillMaxWidth().padding(bottom = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        row.forEach { p ->
                            val selected = config.kind == WallpaperKind.Preset && config.presetId == p.id
                            Tile(
                                selected = selected,
                                title = p.title,
                                modifier = Modifier.weight(1f),
                                onClick = { store.update { it.copy(kind = WallpaperKind.Preset, presetId = p.id) } },
                            ) {
                                WallpaperBackground(
                                    WallpaperConfig(kind = WallpaperKind.Preset, presetId = p.id),
                                    Modifier.fillMaxSize(),
                                )
                            }
                        }
                        repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun PatternsTab(config: WallpaperConfig, store: WallpaperStore) {
    SectionLabel("Подложка")
    SettingGroup {
        item {
            Row(
                Modifier
                    .fillMaxWidth()
                    .motionBlurHorizontal()
                    .horizontalScroll(rememberScrollState())
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                (listOf(config.resolveCustomPreset()) + WallpaperPresets).forEach { p ->
                    Swatch(
                        brush = Brush.linearGradient(if (p.colors.size == 1) listOf(p.colors[0], p.colors[0]) else p.colors),
                        selected = config.presetId == p.id,
                        size = 44.dp,
                        onClick = { store.update { it.copy(kind = WallpaperKind.Pattern, presetId = p.id) } },
                    )
                }
            }
        }
    }
    SectionLabel("Узор")
    SettingGroup {
        item {
            Column(Modifier.padding(16.dp)) {
                WallpaperPattern.entries.chunked(3).forEach { row ->
                    Row(
                        Modifier.fillMaxWidth().padding(bottom = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        row.forEach { pattern ->
                            val selected = config.kind == WallpaperKind.Pattern && config.pattern == pattern
                            Tile(
                                selected = selected,
                                title = pattern.title,
                                modifier = Modifier.weight(1f),
                                onClick = { store.update { it.copy(kind = WallpaperKind.Pattern, pattern = pattern) } },
                            ) {
                                WallpaperBackground(
                                    WallpaperConfig(
                                        kind = WallpaperKind.Pattern,
                                        presetId = config.presetId,
                                        pattern = pattern,
                                        patternIntensity = config.patternIntensity.coerceAtLeast(0.14f),
                                        customColors = config.customColors,
                                        gradientType = config.gradientType,
                                        gradientAngle = config.gradientAngle,
                                    ),
                                    Modifier.fillMaxSize(),
                                    patternScale = 0.6f,
                                )
                            }
                        }
                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
        item {
            SliderRow("Яркость узора", config.patternIntensity, 0.04f..0.4f, percent = true) { v ->
                store.update { it.copy(patternIntensity = v) }
            }
        }
    }
}

@Composable
private fun PhotoTab(config: WallpaperConfig, store: WallpaperStore, onPick: () -> Unit) {
    val hasPhoto = config.photoStamp != 0L
    SettingGroup {
        item {
            SettingRow(
                title = if (hasPhoto) "Выбрать другое фото" else "Выбрать фото из галереи",
                subtitle = if (hasPhoto) null else "Фото сохраняется внутри приложения и подгоняется под экран",
                icon = Icons.Filled.PhotoLibrary,
                onClick = onPick,
            )
        }
        if (hasPhoto && config.kind != WallpaperKind.Photo) {
            item {
                SettingRow(
                    title = "Включить сохранённое фото",
                    icon = Icons.Filled.Image,
                    onClick = { store.update { it.copy(kind = WallpaperKind.Photo) } },
                )
            }
        }
    }
    if (hasPhoto) {
        SettingGroup {
            item {
                SliderRow("Затемнение", config.photoDim, 0f..0.8f, percent = true) { v ->
                    store.update { it.copy(photoDim = v) }
                }
            }
            item {
                SliderRow("Размытие", config.photoBlur, 0f..24f, percent = false) { v ->
                    store.update { it.copy(photoBlur = v) }
                }
            }
        }
        SettingGroup {
            item {
                SettingRow(
                    title = "Удалить фото",
                    icon = Icons.Filled.DeleteOutline,
                    onClick = { store.removePhoto() },
                )
            }
        }
    }
}

/** Строка настроек с ползунком Expressive и значением справа. */
@Composable
private fun SliderRow(
    title: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    percent: Boolean,
    onChange: (Float) -> Unit,
) {
    val v = value.coerceIn(range.start, range.endInclusive)
    val shown = if (percent) "${(v * 100).roundToInt()} %" else v.roundToInt().toString()
    SettingRow(
        title = title,
        value = shown,
        belowFullWidth = true,
        below = { DotSlider(v, onChange, range) },
    )
}

/** Круглый образец цвета: выбранный превращается в «печенье» с галочкой. */
@Composable
private fun Swatch(brush: Brush, selected: Boolean, size: Dp, onClick: () -> Unit) {
    val shape = if (selected) MaterialShapes.Cookie9Sided.toShape() else CircleShape
    Box(
        Modifier
            .size(size)
            .clip(shape)
            .background(brush)
            .border(
                BorderStroke(
                    if (selected) 3.dp else 1.dp,
                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                ),
                shape,
            )
            .clickable(role = Role.RadioButton, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            Icon(
                Icons.Filled.Check,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun Tile(
    selected: Boolean,
    title: String,
    modifier: Modifier,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    val corner by animateDpAsState(
        targetValue = if (selected) 28.dp else 16.dp,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Dp>(),
        label = "tileCorner",
    )
    val shape = RoundedCornerShape(corner.coerceAtLeast(0.dp))
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(0.75f)
                .clip(shape)
                .border(
                    BorderStroke(
                        if (selected) 3.dp else 1.dp,
                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                    ),
                    shape,
                )
                .clickable(role = Role.RadioButton, onClick = onClick),
        ) {
            content()
            if (selected) {
                Box(
                    Modifier
                        .align(Alignment.Center)
                        .size(32.dp)
                        .background(MaterialTheme.colorScheme.primary, MaterialShapes.Cookie9Sided.toShape()),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Filled.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            title,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
            maxLines = 1,
        )
    }
}

/** Готовая строка для экрана настроек: тап открывает выбор обоев. Вставить одной строкой `WallpaperSettingsRow()`. */
@Composable
fun WallpaperSettingsRow(modifier: Modifier = Modifier) {
    var open by remember { androidx.compose.runtime.mutableStateOf(false) }
    SettingGroup(modifier) {
        item {
            SettingRow(
                title = "Обои чата",
                subtitle = "Цвета, узоры и своё фото",
                icon = Icons.Filled.Image,
                onClick = { open = true },
            )
        }
    }
    if (open) WallpaperDialog(onDismiss = { open = false })
}

private fun WallpaperConfig.resolveCustomPreset(): WallpaperPreset =
    WallpaperPreset(CustomPresetId, "Свой", customColors.map { Color(it) }.ifEmpty { listOf(Color.Black) })

/** Редактор своего фона: до 5 цветовых точек (HSV-ползунки), тип градиента и угол. */
@Composable
private fun CustomTab(config: WallpaperConfig, store: WallpaperStore) {
    var selected by remember { mutableIntStateOf(0) }
    val colors = config.customColors
    val index = selected.coerceIn(0, colors.lastIndex)
    // Любая правка включает «свой» фон; узор, если он выбран, остаётся.
    fun apply(transform: (WallpaperConfig) -> WallpaperConfig) = store.update {
        transform(it).copy(
            kind = if (it.kind == WallpaperKind.Pattern) WallpaperKind.Pattern else WallpaperKind.Preset,
            presetId = CustomPresetId,
        )
    }

    SectionLabel("Цвета (до 5)")
    SettingGroup {
        item {
            Row(
                Modifier
                    .fillMaxWidth()
                    .motionBlurHorizontal()
                    .horizontalScroll(rememberScrollState())
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                colors.forEachIndexed { i, c ->
                    Swatch(
                        brush = Brush.linearGradient(listOf(Color(c), Color(c))),
                        selected = i == index,
                        size = 48.dp,
                        onClick = { selected = i },
                    )
                }
                if (colors.size < 5) {
                    FilledTonalIconButton(
                        onClick = {
                            apply { it.copy(customColors = it.customColors + it.customColors.last()) }
                            selected = colors.size
                        },
                        modifier = Modifier.size(48.dp),
                    ) { Icon(Icons.Filled.Add, contentDescription = tr("Добавить цвет")) }
                }
                if (colors.size > 1) {
                    FilledTonalIconButton(
                        onClick = {
                            apply { it.copy(customColors = it.customColors.filterIndexed { i, _ -> i != index }) }
                            selected = 0
                        },
                        modifier = Modifier.size(48.dp),
                    ) { Icon(Icons.Filled.Close, contentDescription = tr("Удалить цвет")) }
                }
            }
        }
    }

    val hsv = remember(colors[index]) {
        FloatArray(3).also { android.graphics.Color.colorToHSV(colors[index], it) }
    }
    fun setHsv(h: Float = hsv[0], sat: Float = hsv[1], v: Float = hsv[2]) {
        val argb = android.graphics.Color.HSVToColor(
            floatArrayOf(h.coerceIn(0f, 360f), sat.coerceIn(0f, 1f), v.coerceIn(0f, 1f)),
        )
        apply { it.copy(customColors = it.customColors.toMutableList().also { l -> l[index] = argb }) }
    }
    SectionLabel("Оттенок цвета")
    SettingGroup {
        item { SliderRow("Оттенок", hsv[0], 0f..360f, percent = false) { setHsv(h = it) } }
        item { SliderRow("Насыщенность", hsv[1], 0f..1f, percent = true) { setHsv(sat = it) } }
        item { SliderRow("Яркость", hsv[2], 0f..1f, percent = true) { setHsv(v = it) } }
    }

    if (colors.size > 1) {
        SectionLabel("Градиент")
        SettingGroup {
            item {
                SettingRow(
                    title = "Тип градиента",
                    belowFullWidth = true,
                    below = {
                        ConnectedChoiceGroup(
                            options = GradientType.entries.toList(),
                            selected = config.gradientType,
                            label = { it.title },
                            onSelect = { t -> apply { it.copy(gradientType = t) } },
                        )
                    },
                )
            }
            if (config.gradientType != GradientType.Radial) {
                item {
                    SliderRow("Угол", config.gradientAngle, 0f..360f, percent = false) { v ->
                        apply { it.copy(gradientAngle = v) }
                    }
                }
            }
        }
    }
}