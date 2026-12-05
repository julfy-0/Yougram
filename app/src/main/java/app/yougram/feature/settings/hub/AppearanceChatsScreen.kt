@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.yougram.feature.settings.hub

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.RoundedPolygon
import app.yougram.core.i18n.Localization
import app.yougram.core.i18n.Text
import app.yougram.core.i18n.tr
import app.yougram.core.settings.PlateArea
import app.yougram.core.settings.PlateRepository
import app.yougram.core.settings.SettingsRepository
import app.yougram.core.settings.ThemeMode
import app.yougram.core.ui.LocalScrollAppear
import app.yougram.core.ui.columnItemAppear
import app.yougram.core.ui.glass.plateColor
import app.yougram.core.ui.motionBlurHorizontal
import app.yougram.core.ui.motionBlurVertical
import app.yougram.core.ui.theme.Accents
import app.yougram.core.ui.wallpaper.WallpaperBackground
import app.yougram.core.ui.wallpaper.WallpaperContent
import app.yougram.core.ui.wallpaper.WallpaperKind
import app.yougram.core.ui.wallpaper.WallpaperStore
import app.yougram.feature.settings.SettingsDetailsViewModel
import app.yougram.feature.settings.SettingsPage
import app.yougram.feature.settings.SettingsScreen
import app.yougram.feature.settings.appearance.BannerScreen
import app.yougram.feature.settings.appearance.FontsSection
import app.yougram.feature.settings.appearance.ThemePresetsScreen
import app.yougram.feature.settings.component.ConnectedChoiceGroup
import app.yougram.feature.settings.component.LocalEmbeddedPage
import app.yougram.feature.settings.component.LocalExpressiveSettings
import app.yougram.feature.settings.component.SectionLabel
import app.yougram.feature.settings.component.SettingGroup
import app.yougram.feature.settings.component.SettingRow
import app.yougram.feature.settings.general.ChatSettingsScreen
import app.yougram.feature.settings.general.FoldersScreen

private const val HUB = -1

private class AppearanceSection(
    val id: Int,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val polygon: RoundedPolygon,
    /** Слова, по которым раздел находится в поиске (в нижнем регистре). */
    val keywords: String,
)

private val Looks = listOf(
    AppearanceSection(
        0, "Тема", "Цвета, режим, акцент, масштаб", Icons.Filled.Palette, MaterialShapes.Cookie9Sided,
        "светлая тёмная тема режим акцент цвет динамические цвета системы скругление углов иконка приложения масштаб интерфейса ивенты",
    ),
    AppearanceSection(
        9, "Темы", "Готовые наборы оформления", Icons.Filled.AutoAwesome, MaterialShapes.Clover4Leaf,
        "готовые темы пресеты наборы оформления стиль",
    ),
    AppearanceSection(
        1, "Шрифты", "Гарнитура и начертание", Icons.Filled.TextFields, MaterialShapes.Flower,
        "шрифт шрифты гарнитура жирность курсив google fonts начертание текст",
    ),
    AppearanceSection(
        6, "Обои", "Фон чатов", Icons.Filled.Wallpaper, MaterialShapes.SoftBurst,
        "обои фон чата градиент узор фото затемнение размытие цвета",
    ),
    AppearanceSection(
        7, "Баннер и значок", "Значок Yougram и иконка", Icons.Filled.Badge, MaterialShapes.Sunny,
        "баннер профиля значок бейдж бейджик метка иконка yougram",
    ),
)

private val InterfaceSections = listOf(
    AppearanceSection(
        2, "Панели", "Нижняя панель, блюр, подложки", Icons.Filled.Dashboard, MaterialShapes.Pentagon,
        "панели нижняя панель навбар вкладки порядок размытие блюр плотность подложки плашки стекло прозрачность моушен главная страница настроек",
    ),
    AppearanceSection(
        4, "Список чатов", "Вид строк и поведение списка", Icons.AutoMirrored.Filled.ViewList, MaterialShapes.Gem,
        "список чатов строки аватары превью закреплённые сворачивание поведение",
    ),
    AppearanceSection(
        8, "Папки", "Вкладки папок и порядок", Icons.Filled.Folder, MaterialShapes.Cookie6Sided,
        "папки вкладки папок порядок",
    ),
    AppearanceSection(
        5, "Прочее", "Остальные параметры вида", Icons.Filled.MoreHoriz, MaterialShapes.Puffy,
        "прочее остальные параметры вида анимации",
    ),
)

private val MessageSections = listOf(
    AppearanceSection(
        3, "Сообщения", "Вид сообщений и поведение чата", Icons.Filled.Forum, MaterialShapes.Cookie12Sided,
        "сообщения пузыри хвостики размер текста реакции ответы стикеры эмодзи анимации чат скругление",
    ),
)

private val AllSections = Looks + InterfaceSections + MessageSections

private fun sectionById(id: Int): AppearanceSection = AllSections.firstOrNull { it.id == id } ?: AllSections.first()

private fun ThemeMode.label(): String = when (this) {
    ThemeMode.System -> "Система"
    ThemeMode.Light -> "Светлая"
    ThemeMode.Dark -> "Тёмная"
}

@Composable
private fun toneColors(tone: Int): Pair<Color, Color> {
    val scheme = MaterialTheme.colorScheme
    return when (tone % 3) {
        0 -> scheme.primaryContainer to scheme.onPrimaryContainer
        1 -> scheme.tertiaryContainer to scheme.onTertiaryContainer
        else -> scheme.secondaryContainer to scheme.onSecondaryContainer
    }
}

/**
 * Страница «Внешний вид и чаты» в стиле Material 3 Expressive.
 * Обзор: живой предпросмотр, быстрая смена темы и акцента, поиск и карточки разделов.
 * Раздел: шапка, переключатель разделов, содержимое и переход к следующему разделу.
 */
@Composable
fun AppearanceChatsScreen(
    settings: SettingsRepository,
    plates: PlateRepository,
    details: SettingsDetailsViewModel,
    contentPadding: PaddingValues,
    onNavigate: (SettingsPage) -> Unit,
) {
    var tab by rememberSaveable { mutableIntStateOf(HUB) }
    BackHandler(enabled = tab != HUB) { tab = HUB }

    // Своя прокрутка: при смене раздела страница возвращается наверх.
    val scroll = rememberScrollState()
    var shownTab by rememberSaveable { mutableIntStateOf(tab) }
    LaunchedEffect(tab) {
        if (tab != shownTab) {
            shownTab = tab
            scroll.scrollTo(0)
        }
    }

    val motion = MaterialTheme.motionScheme
    val enterEffects = motion.defaultEffectsSpec<Float>()
    val enterSpatial = motion.defaultSpatialSpec<IntOffset>()
    val exitEffects = motion.fastEffectsSpec<Float>()
    val exitSpatial = motion.fastSpatialSpec<IntOffset>()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .motionBlurVertical()
            .verticalScroll(scroll)
            .padding(contentPadding)
            .padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        CompositionLocalProvider(
            LocalScrollAppear provides true,
            LocalEmbeddedPage provides true,
            LocalExpressiveSettings provides true,
        ) {
            // contentKey: переход между разделами не пересоздаёт страницу, анимируется только обзор ↔ раздел.
            AnimatedContent(
                targetState = tab,
                contentKey = { if (it == HUB) HUB else 0 },
                transitionSpec = {
                    val forward = targetState != HUB
                    (fadeIn(enterEffects) +
                            slideInHorizontally(enterSpatial) { if (forward) it / 5 else -it / 5 }) togetherWith
                            (fadeOut(exitEffects) +
                                    slideOutHorizontally(exitSpatial) { if (forward) -it / 5 else it / 5 })
                },
                label = "appearanceTab",
            ) { current ->
                if (current == HUB) {
                    AppearanceHub(settings = settings, onOpen = { tab = it })
                } else {
                    SectionPage(
                        page = current,
                        onBack = { tab = HUB },
                        onSwitch = { tab = it },
                    ) { page ->
                        AppearanceSectionContent(page, settings, plates, details, onNavigate)
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

// ───────────────────────────── Обзор ─────────────────────────────

@Composable
private fun AppearanceHub(settings: SettingsRepository, onOpen: (Int) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val searching = query.isNotBlank()

    val theme by settings.theme.collectAsState()
    val context = LocalContext.current
    val wallpaper by remember { WallpaperStore.get(context) }.config.collectAsState()

    val statuses: Map<Int, String> = mapOf(
        0 to theme.mode.label(),
        6 to when (wallpaper.kind) {
            WallpaperKind.None -> "Нет"
            WallpaperKind.Preset -> "Цвет"
            WallpaperKind.Pattern -> "Узор"
            WallpaperKind.Photo -> "Фото"
            WallpaperKind.Topo -> "Топо"
        },
    )

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SearchField(query = query, onChange = { query = it })

        AnimatedVisibility(
            visible = !searching,
            enter = fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()) +
                    expandVertically(MaterialTheme.motionScheme.defaultSpatialSpec()),
            exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()) +
                    shrinkVertically(MaterialTheme.motionScheme.fastSpatialSpec()),
        ) {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                StylePreviewCard(
                    modeLabel = theme.mode.label(),
                    wallpaper = wallpaper,
                    onClick = { onOpen(0) },
                )
                QuickStyleControls(settings)
            }
        }

        if (searching) {
            SearchResults(query = query, onOpen = onOpen)
        } else {
            SectionLabel("Оформление")
            SectionGrid(Looks, toneStart = 0, statuses = statuses, onOpen = onOpen)
            SectionLabel("Интерфейс")
            SectionGrid(InterfaceSections, toneStart = 1, statuses = statuses, onOpen = onOpen)
            SectionLabel("Чаты")
            SectionGrid(MessageSections, toneStart = 2, statuses = statuses, onOpen = onOpen)
        }
    }
}

/** Поле поиска в форме «таблетки», в тон подложкам настроек. */
@Composable
private fun SearchField(query: String, onChange: (String) -> Unit) {
    val container = plateColor(PlateArea.Settings)
    TextField(
        value = query,
        onValueChange = onChange,
        modifier = Modifier.fillMaxWidth().columnItemAppear(),
        singleLine = true,
        shape = CircleShape,
        placeholder = { Text("Поиск по разделам") },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onChange("") }) {
                    Icon(Icons.Filled.Close, contentDescription = tr("Очистить"))
                }
            }
        },
        colors = TextFieldDefaults.colors(
            focusedContainerColor = container,
            unfocusedContainerColor = container,
            disabledContainerColor = container,
            errorContainerColor = container,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            disabledIndicatorColor = Color.Transparent,
            errorIndicatorColor = Color.Transparent,
        ),
    )
}

/** Живой предпросмотр: обои, цвета и пузыри чата текущей темы. Нажатие открывает «Тема». */
@Composable
private fun StylePreviewCard(
    modeLabel: String,
    wallpaper: app.yougram.core.ui.wallpaper.WallpaperConfig,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val corner by animateDpAsState(
        targetValue = if (pressed) 24.dp else 40.dp,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "heroCorner",
    )
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().columnItemAppear(),
        shape = RoundedCornerShape(corner.coerceAtLeast(0.dp)),
        color = scheme.surfaceContainerHigh,
        interactionSource = source,
    ) {
        Box(Modifier.fillMaxWidth().height(236.dp)) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Brush.linearGradient(listOf(scheme.primaryContainer, scheme.tertiaryContainer))),
            )
            WallpaperBackground(wallpaper, Modifier.fillMaxSize(), patternScale = 0.8f)
            Column(
                Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(shape = CircleShape, color = scheme.surface.copy(alpha = 0.78f)) {
                        Row(
                            Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = scheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text("Ваш стиль", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    Surface(shape = CircleShape, color = scheme.surface.copy(alpha = 0.78f)) {
                        Text(
                            modeLabel,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelMedium,
                            color = scheme.onSurfaceVariant,
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    PreviewBubble("Привет! Как тебе новый вид?", mine = false)
                    PreviewBubble("Выглядит отлично", mine = true)
                }
            }
        }
    }
}

@Composable
private fun PreviewBubble(text: String, mine: Boolean) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(
        topStart = 22.dp,
        topEnd = 22.dp,
        bottomEnd = if (mine) 6.dp else 22.dp,
        bottomStart = if (mine) 22.dp else 6.dp,
    )
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start,
    ) {
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium,
            color = if (mine) scheme.onPrimary else scheme.onSurface,
            modifier = Modifier
                .clip(shape)
                .background(if (mine) scheme.primary else scheme.surfaceContainerHighest)
                .padding(horizontal = 14.dp, vertical = 9.dp),
        )
    }
}

/** Быстрые настройки прямо в обзоре: режим темы и акцентный цвет. */
@Composable
private fun QuickStyleControls(settings: SettingsRepository) {
    val theme by settings.theme.collectAsState()
    SettingGroup {
        item {
            SettingRow(
                title = "Тема",
                subtitle = when (theme.mode) {
                    ThemeMode.System -> "Как в системе"
                    ThemeMode.Light -> "Светлая"
                    ThemeMode.Dark -> "Тёмная"
                },
                icon = Icons.Filled.Palette,
                belowFullWidth = true,
                below = {
                    ConnectedChoiceGroup(
                        options = ThemeMode.entries,
                        selected = theme.mode,
                        label = { it.label() },
                        onSelect = settings::setThemeMode,
                    )
                },
            )
        }
        if (!theme.dynamic) {
            item {
                SettingRow(
                    title = "Акцентный цвет",
                    icon = Icons.Filled.AutoAwesome,
                    belowFullWidth = true,
                    below = {
                        LazyRow(
                            modifier = Modifier.fillMaxWidth().motionBlurHorizontal(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(Accents.size, key = { it }) { index ->
                                AccentDot(
                                    color = Accents[index].color,
                                    name = Accents[index].name,
                                    selected = theme.customAccent == 0 && index == theme.accent,
                                    onClick = { settings.setAccent(index) },
                                )
                            }
                        }
                    },
                )
            }
        }
    }
}

/** Образец акцента: выбранный превращается в «печенье» с галочкой. */
@Composable
private fun AccentDot(color: Color, name: String, selected: Boolean, onClick: () -> Unit) {
    val shape = if (selected) MaterialShapes.Cookie9Sided.toShape() else CircleShape
    val check = if (color.luminance() > 0.5f) Color.Black else Color.White
    Surface(
        onClick = onClick,
        modifier = Modifier.size(48.dp).semantics {
            contentDescription = name
            this.selected = selected
        },
        shape = shape,
        color = color,
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (selected) {
                Icon(Icons.Filled.Check, contentDescription = null, tint = check, modifier = Modifier.size(22.dp))
            }
        }
    }
}

@Composable
private fun SearchResults(query: String, onOpen: (Int) -> Unit) {
    val q = query.trim().lowercase()
    val lang = Localization.current
    val found = remember(q, lang) {
        AllSections.filter {
            it.title.lowercase().contains(q) || tr(it.title).lowercase().contains(q) ||
                    it.subtitle.lowercase().contains(q) || tr(it.subtitle).lowercase().contains(q) ||
                    it.keywords.contains(q)
        }
    }
    if (found.isEmpty()) {
        Column(
            Modifier.fillMaxWidth().padding(top = 32.dp, start = 16.dp, end = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                Modifier.size(96.dp).clip(MaterialShapes.Cookie9Sided.toShape())
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Filled.SearchOff,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(44.dp),
                )
            }
            Text("Ничего не найдено", style = MaterialTheme.typography.titleLargeEmphasized, textAlign = TextAlign.Center)
            Text(
                "Попробуйте другое слово, например «шрифт», «обои» или «блюр»",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    } else {
        SectionLabel(tr("Найдено: {0}", found.size))
        SettingGroup {
            found.forEach { s ->
                item { SettingRow(s.title, subtitle = s.subtitle, icon = s.icon, onClick = { onOpen(s.id) }) }
            }
        }
    }
}

/** Карточки по две в ряд; если в группе нечётное число, последняя занимает всю ширину. */
@Composable
private fun SectionGrid(
    sections: List<AppearanceSection>,
    toneStart: Int,
    statuses: Map<Int, String>,
    onOpen: (Int) -> Unit,
) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        sections.chunked(2).forEachIndexed { rowIndex, pair ->
            if (pair.size == 1) {
                val s = pair[0]
                WideSectionCard(
                    section = s,
                    tone = toneStart + rowIndex * 2,
                    status = statuses[s.id],
                    onClick = { onOpen(s.id) },
                )
            } else {
                Row(
                    Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    pair.forEachIndexed { col, s ->
                        SectionCard(
                            section = s,
                            tone = toneStart + rowIndex * 2 + col,
                            status = statuses[s.id],
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            onClick = { onOpen(s.id) },
                        )
                    }
                }
            }
        }
    }
}

/** Фигура-значок раздела; при [rotation] != 0 фигура поворачивается, а иконка остаётся прямой. */
@Composable
private fun PolygonBadge(
    section: AppearanceSection,
    tone: Int,
    size: Dp,
    iconSize: Dp,
    rotation: () -> Float = { 0f },
) {
    val (container, content) = toneColors(tone)
    val shape = section.polygon.toShape()
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { rotationZ = rotation() }
                .background(container, shape),
        )
        Icon(section.icon, contentDescription = null, tint = content, modifier = Modifier.size(iconSize))
    }
}

@Composable
private fun StatusPill(text: String) {
    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHighest) {
        Text(
            text,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SectionCard(
    section: AppearanceSection,
    tone: Int,
    status: String?,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val corner by animateDpAsState(
        targetValue = if (pressed) 16.dp else 28.dp,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "cardCorner",
    )
    val rotation by animateFloatAsState(
        targetValue = if (pressed) 24f else 0f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "cardRotation",
    )
    Surface(
        onClick = onClick,
        modifier = modifier.columnItemAppear(),
        shape = RoundedCornerShape(corner.coerceAtLeast(0.dp)),
        color = plateColor(PlateArea.Settings),
        interactionSource = source,
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                PolygonBadge(section, tone, size = 56.dp, iconSize = 26.dp, rotation = { rotation })
                Spacer(Modifier.weight(1f))
                if (status != null) StatusPill(status)
            }
            Column {
                Text(
                    section.title,
                    style = MaterialTheme.typography.titleMediumEmphasized,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    section.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun WideSectionCard(
    section: AppearanceSection,
    tone: Int,
    status: String?,
    onClick: () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val corner by animateDpAsState(
        targetValue = if (pressed) 16.dp else 28.dp,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "wideCorner",
    )
    val rotation by animateFloatAsState(
        targetValue = if (pressed) 24f else 0f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "wideRotation",
    )
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().columnItemAppear(),
        shape = RoundedCornerShape(corner.coerceAtLeast(0.dp)),
        color = plateColor(PlateArea.Settings),
        interactionSource = source,
    ) {
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            PolygonBadge(section, tone, size = 64.dp, iconSize = 28.dp, rotation = { rotation })
            Column(Modifier.weight(1f)) {
                Text(
                    section.title,
                    style = MaterialTheme.typography.titleMediumEmphasized,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    section.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (status != null) StatusPill(status)
            Box(
                Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHighest),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

// ───────────────────────────── Раздел ─────────────────────────────

/**
 * Страница раздела: шапка с кнопкой «назад», лента всех разделов для быстрого перехода,
 * содержимое со слайдом в сторону соседнего раздела и карточка «дальше».
 */
@Composable
private fun SectionPage(
    page: Int,
    onBack: () -> Unit,
    onSwitch: (Int) -> Unit,
    body: @Composable (Int) -> Unit,
) {
    val motion = MaterialTheme.motionScheme
    val enterEffects = motion.defaultEffectsSpec<Float>()
    val enterSpatial = motion.defaultSpatialSpec<IntOffset>()
    val exitEffects = motion.fastEffectsSpec<Float>()
    val exitSpatial = motion.fastSpatialSpec<IntOffset>()

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionHeader(page = page, onBack = onBack)
        SectionSwitcher(page = page, onSwitch = onSwitch)
        AnimatedContent(
            targetState = page,
            transitionSpec = {
                val forward = AllSections.indexOfFirst { it.id == targetState } >=
                        AllSections.indexOfFirst { it.id == initialState }
                (fadeIn(enterEffects) +
                        slideInHorizontally(enterSpatial) { if (forward) it / 5 else -it / 5 }) togetherWith
                        (fadeOut(exitEffects) +
                                slideOutHorizontally(exitSpatial) { if (forward) -it / 5 else it / 5 })
            },
            label = "appearanceBody",
        ) { current ->
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                body(current)
                NextSectionCard(page = current, onSwitch = onSwitch, onBack = onBack)
            }
        }
    }
}

@Composable
private fun SectionHeader(page: Int, onBack: () -> Unit) {
    val motion = MaterialTheme.motionScheme
    val inSpec = motion.defaultEffectsSpec<Float>()
    val outSpec = motion.fastEffectsSpec<Float>()
    Row(
        Modifier.fillMaxWidth().padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FilledTonalIconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("Назад"))
        }
        Spacer(Modifier.width(12.dp))
        AnimatedContent(
            targetState = page,
            modifier = Modifier.weight(1f),
            transitionSpec = { fadeIn(inSpec) togetherWith fadeOut(outSpec) },
            label = "sectionTitle",
        ) { id ->
            val section = sectionById(id)
            val index = AllSections.indexOf(section)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PolygonBadge(section, tone = index, size = 48.dp, iconSize = 24.dp)
                Column {
                    Text(
                        section.title,
                        style = MaterialTheme.typography.headlineSmallEmphasized,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        section.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/** Лента разделов: выбранный — «таблетка» цвета primary, остальные — скруглённые плитки. */
@Composable
private fun SectionSwitcher(page: Int, onSwitch: (Int) -> Unit) {
    val state = rememberLazyListState()
    val index = AllSections.indexOfFirst { it.id == page }
    LaunchedEffect(page) { state.animateScrollToItem((index - 1).coerceAtLeast(0)) }
    LazyRow(
        state = state,
        modifier = Modifier.fillMaxWidth().motionBlurHorizontal(),
        contentPadding = PaddingValues(horizontal = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(AllSections, key = { it.id }) { s ->
            SectionChip(section = s, selected = s.id == page, onClick = { onSwitch(s.id) })
        }
    }
}

@Composable
private fun SectionChip(section: AppearanceSection, selected: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val corner by animateDpAsState(
        targetValue = if (selected) 20.dp else 12.dp,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "chipCorner",
    )
    val idle = plateColor(PlateArea.Settings)
    val container by animateColorAsState(
        targetValue = if (selected) scheme.primary else idle,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "chipColor",
    )
    Surface(
        onClick = onClick,
        modifier = Modifier.semantics { this.selected = selected },
        shape = RoundedCornerShape(corner.coerceAtLeast(0.dp)),
        color = container,
        contentColor = if (selected) scheme.onPrimary else scheme.onSurfaceVariant,
    ) {
        Row(
            Modifier.height(40.dp).padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(section.icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Text(section.title, style = MaterialTheme.typography.labelLarge, maxLines = 1)
        }
    }
}

/** Внизу раздела: переход к следующему, а у последнего — назад к обзору. */
@Composable
private fun NextSectionCard(page: Int, onSwitch: (Int) -> Unit, onBack: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val index = AllSections.indexOfFirst { it.id == page }
    val next = AllSections.getOrNull(index + 1)
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val corner by animateDpAsState(
        targetValue = if (pressed) 16.dp else 28.dp,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "nextCorner",
    )
    Spacer(Modifier.height(4.dp))
    Surface(
        onClick = { if (next != null) onSwitch(next.id) else onBack() },
        modifier = Modifier.fillMaxWidth().columnItemAppear(),
        shape = RoundedCornerShape(corner.coerceAtLeast(0.dp)),
        color = scheme.secondaryContainer,
        contentColor = scheme.onSecondaryContainer,
        interactionSource = source,
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    if (next != null) "Следующий раздел" else "Все разделы",
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.onSecondaryContainer.copy(alpha = 0.72f),
                )
                Text(
                    next?.title ?: "Вернуться к обзору",
                    style = MaterialTheme.typography.titleMediumEmphasized,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box(
                Modifier.size(44.dp).clip(MaterialShapes.Cookie9Sided.toShape()).background(scheme.secondary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (next != null) Icons.AutoMirrored.Filled.ArrowForward else Icons.Filled.Dashboard,
                    contentDescription = null,
                    tint = scheme.onSecondary,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@Composable
private fun AppearanceSectionContent(
    tab: Int,
    settings: SettingsRepository,
    plates: PlateRepository,
    details: SettingsDetailsViewModel,
    onNavigate: (SettingsPage) -> Unit,
) {
    when (tab) {
        0 -> {
            SettingsScreen(settings, plates, PaddingValues(), part = 0)
            ChatSettingsScreen(settings, PaddingValues(), onNavigate, part = 0) // масштаб интерфейса
        }
        1 -> FontsSection(settings)
        2 -> {
            SettingsScreen(settings, plates, PaddingValues(), part = 1)
            SectionLabel("Главная страница настроек")
            SettingGroup {
                item {
                    SettingRow(
                        title = "Порядок настроек",
                        subtitle = "Разделы и пункты на главной странице настроек",
                        icon = Icons.Filled.Tune,
                        onClick = { onNavigate(SettingsPage.HomeLayoutEditor) },
                    )
                }
            }
        }
        3 -> ChatSettingsScreen(settings, PaddingValues(), onNavigate, part = 2)
        4 -> ChatSettingsScreen(settings, PaddingValues(), onNavigate, part = 3)
        5 -> ChatSettingsScreen(settings, PaddingValues(), onNavigate, part = 4)
        6 -> WallpaperContent()
        7 -> BannerScreen(settings, PaddingValues())
        8 -> FoldersScreen(details, PaddingValues())
        else -> ThemePresetsScreen(settings, plates, PaddingValues())
    }
}