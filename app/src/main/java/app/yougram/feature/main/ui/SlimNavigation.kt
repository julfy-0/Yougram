package app.yougram.feature.main.ui

import app.yougram.core.ui.theme.selectionInk
import app.yougram.core.ui.theme.selectionFill
import app.yougram.core.ui.component.CenteredLabel
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import app.yougram.core.i18n.UiText as Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import app.yougram.core.i18n.tr
import app.yougram.core.ui.rememberReduceMotion
import app.yougram.navbar.BackdropState
import app.yougram.navbar.NavBarGlassSettings
import app.yougram.navbar.NavBarItem
import app.yougram.navbar.navGlass
import kotlin.math.abs
import kotlinx.coroutines.launch

// Размеры и пружины плавающей панели SlimChat You Beta 5.
private val BarHeight = 58.dp
private val BarMargin = 10.dp
internal val SlimNavigationHeight = BarHeight + BarMargin
private val ActionGap = 8.dp
// Кнопки чуть плотнее самой панели, но стекло берётся из настроек приложения.
private fun NavBarGlassSettings.forButtons() = copy(opacity = (opacity + 0.28f).coerceAtMost(1f))

/** Размер иконок навбара подстраивается под ширину экрана: ~6,5% ширины, но не меньше 22dp и не больше 30dp. */
@Composable
private fun rememberNavIconSize(): Dp {
    val widthDp = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp
    return remember(widthDp) { (widthDp * 0.065f).dp.coerceIn(22.dp, 30.dp) }
}

internal class NavFold(private val threshold: Float) : NestedScrollConnection {
    var folded by mutableStateOf(false)
        private set
    var shrink by mutableFloatStateOf(0f)
        private set
    private var distance = 0f

    fun expand() {
        folded = false
        distance = 0f
        shrink = 0f
    }

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        val dy = consumed.y
        if (source != NestedScrollSource.UserInput || dy == 0f) return Offset.Zero
        if (distance * dy < 0f) distance = 0f
        distance += dy
        if (abs(distance) >= threshold) {
            folded = distance < 0
            distance = 0f
        }
        shrink = if (folded) 0f else (-distance / threshold).coerceIn(0f, 1f)
        return Offset.Zero
    }

    override suspend fun onPreFling(available: Velocity): Velocity {
        distance = 0f
        shrink = 0f
        return Velocity.Zero
    }
}

@Composable
internal fun SlimNavigation(
    items: List<NavBarItem>,
    selectedId: String,
    onSelect: (String) -> Unit,
    onAccounts: () -> Unit,
    onCreate: (() -> Unit)?,
    fold: NavFold,
    backdrop: BackdropState?,
    glass: NavBarGlassSettings,
    bottomInset: Dp,
    progress: () -> Float,
    labelStyleFor: @Composable (NavBarItem) -> TextStyle,
    modifier: Modifier = Modifier,
) {
    val index = items.indexOfFirst { it.id == selectedId }.coerceAtLeast(0)
    val motion = !rememberReduceMotion()
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.surface.luminance() < 0.5f
    val tint = if (dark) scheme.surfaceContainerHigh else scheme.surfaceContainerLowest
    val active = scheme.selectionFill
    val accent = scheme.selectionFill
    val folded = fold.folded
    val bias by animateFloatAsState(if (folded) -1f else 0f, spring(0.85f, 380f), label = "navFold")
    val shrink by animateFloatAsState(if (motion) fold.shrink else 0f, spring(0.9f, 500f), label = "navShrink")
    val padding = 12.dp
    val iconSize = rememberNavIconSize()
    BoxWithConstraints(
        modifier.fillMaxWidth()
            .offset { IntOffset(0, ((BarHeight + 16.dp + bottomInset).roundToPx() * (1f - progress())).toInt()) }
            .padding(horizontal = padding).padding(bottom = bottomInset + BarMargin),
        contentAlignment = BiasAlignment(bias, 1f),
    ) {
        val reserve = if (onCreate != null) BarHeight + ActionGap else 0.dp
        val width = (maxWidth - reserve).coerceIn(0.dp, 600.dp)
        Row(
            Modifier.graphicsLayer {
                scaleX = 1f - 0.14f * shrink
                scaleY = scaleX
                transformOrigin = TransformOrigin(0.5f, 1f)
            },
            horizontalArrangement = Arrangement.spacedBy(ActionGap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AnimatedContent(
                targetState = folded,
                transitionSpec = {
                    (fadeIn(tween(200, 60)) + scaleIn(tween(260), initialScale = 0.85f)) togetherWith
                            (fadeOut(tween(120)) + scaleOut(tween(200), targetScale = 0.85f)) using
                            SizeTransform(clip = false) { _, _ -> spring(0.85f, 380f) }
                },
                label = "navFoldContent",
            ) { isFolded ->
                if (isFolded) {
                    SquareNavButton(backdrop, active, glass.forButtons(), fold::expand) {
                        Icon(items[index].icon, tr("Навигация"), Modifier.size(iconSize * 0.92f), tint = scheme.selectionInk)
                    }
                } else {
                    SlimTabs(items, index, width, tint, active, backdrop, glass, motion, onSelect, onAccounts, labelStyleFor)
                }
            }
            if (onCreate != null) {
                // Квадрат высотой с панель вкладок.
                SquareNavButton(backdrop, accent, glass.forButtons(), onCreate) {
                    val side by animateDpAsState(if (folded) 18.dp else 0.dp, spring(0.85f, 380f), label = "createPadding")
                    Row(
                        Modifier.padding(horizontal = side.coerceAtLeast(0.dp)),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Filled.Add, tr("Создать"), Modifier.size(iconSize), tint = scheme.selectionInk)
                        // Навбар свёрнут — рядом с плюсом появляется подпись.
                        AnimatedVisibility(
                            visible = folded,
                            enter = expandHorizontally(tween(300)) + fadeIn(tween(300)),
                            exit = shrinkHorizontally(tween(200)) + fadeOut(tween(150)),
                        ) {
                            CenteredLabel(
                                tr("Создать"),
                                MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                                scheme.selectionInk,
                                modifier = Modifier.padding(start = 8.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun HeaderSquare(
    icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit, compact: Boolean = false,
    first: Boolean = true, last: Boolean = true,
) {
    val scheme = MaterialTheme.colorScheme
    val color = scheme.selectionFill
    SquareNavButton(null, color, NavBarGlassSettings(), onClick, header = true, compact = compact, first = first, last = last) {
        Icon(icon, label, Modifier.size(24.dp), tint = scheme.selectionInk)
    }
}

@Composable
private fun SquareNavButton(
    backdrop: BackdropState?, color: Color, glass: NavBarGlassSettings, onClick: () -> Unit,
    header: Boolean = false, compact: Boolean = false, first: Boolean = true, last: Boolean = true,
    size: Dp = BarHeight, content: @Composable () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val corner = if (header) 16.dp else 18.dp
    val radius by animateDpAsState(if (pressed) corner * 0.62f else corner, spring(0.7f, 500f), label = "navRadius")
    val grow by animateFloatAsState(if (pressed && !header) 1.05f else 1f, spring(0.62f, 340f), label = "navGrow")
    // Соединённая группа (M3 Expressive): внешние углы крупные, внутренние маленькие,
    // при нажатии кнопка становится «таблеткой».
    val outerCorner = 20.dp
    val innerCorner = 5.dp
    val startRadius by animateDpAsState(
        if (pressed) 28.dp else if (first) outerCorner else innerCorner, spring(0.7f, 500f), label = "navStart",
    )
    val endRadius by animateDpAsState(
        if (pressed) 28.dp else if (last) outerCorner else innerCorner, spring(0.7f, 500f), label = "navEnd",
    )
    val shape = if (header) RoundedCornerShape(
        topStart = startRadius, bottomStart = startRadius, topEnd = endRadius, bottomEnd = endRadius,
    ) else RoundedCornerShape(radius)
    Box(
        Modifier.graphicsLayer { scaleX = grow; scaleY = grow }
            .then(if (header) Modifier.size(if (compact) 48.dp else 56.dp).background(color, shape)
            else Modifier.height(size).widthIn(min = size)
                .navGlass(backdrop, glass, shape, color))
            .clickable(source, indication = null, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { content() }
}

// Панель не растягивается на широких экранах. Все подписи занимают один и тот же
// участок, а если места мало, остаются иконки с доступными названиями.
internal val TabInset = 5.dp
internal val LabelGap = 4.dp
internal val LabelWidth = 74.dp

internal fun navSlot(width: Dp, count: Int): Dp {
    val available = width - TabInset * 2
    return if (available >= 44.dp * count + LabelGap + LabelWidth) 44.dp
    else (available / count).coerceIn(0.dp, 48.dp)
}

internal fun navLabelRoom(width: Dp, count: Int): Dp =
    if (width >= 44.dp * count + TabInset * 2 + LabelGap + LabelWidth) LabelWidth else 0.dp

@Composable
private fun SlimTabs(
    items: List<NavBarItem>, selectedIndex: Int, width: Dp, tint: Color, active: Color,
    backdrop: BackdropState?, glass: NavBarGlassSettings, motion: Boolean, onSelect: (String) -> Unit, onAccounts: () -> Unit,
    labelStyleFor: @Composable (NavBarItem) -> TextStyle,
) {
    val iconSize = rememberNavIconSize()
    val marks = remember { mutableStateMapOf<Int, Rect>() }
    val last = remember { arrayOfNulls<Rect>(1) }
    var hovered by remember { mutableIntStateOf(-1) }
    val goal = if (hovered >= 0) hovered else selectedIndex
    val haptic = LocalHapticFeedback.current
    val select by rememberUpdatedState(onSelect)
    LaunchedEffect(hovered) {
        if (hovered >= 0) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }
    fun nearest(x: Float) = marks.minByOrNull { abs(it.value.center.x - x) }?.key ?: -1
    val gap = remember(goal, motion) {
        val from = last[0]
        val to = marks[goal]
        if (from == null || to == null || !motion) null else from.left - to.left to (from.right - to.right)
    }
    val lead = remember(goal) { Animatable(if (gap == null) 1f else 0f) }
    val trail = remember(goal) { Animatable(if (gap == null) 1f else 0f) }
    LaunchedEffect(goal) {
        if (gap != null) {
            launch { lead.animateTo(1f, spring(1f, 2600f)) }
            trail.animateTo(1f, spring(0.85f, 520f))
        }
    }
    val slot = navSlot(width, items.size)
    val room = navLabelRoom(width, items.size)
    val showLabel = room > 0.dp && androidx.compose.ui.platform.LocalDensity.current.fontScale <= 1.15f
    val shape = tabShape(goal, items.size)
    Box(
        Modifier.widthIn(max = width)
            .navGlass(backdrop, glass, CircleShape, tint)
            .drawBehind {
                val target = marks[goal] ?: return@drawBehind
                val pill = if (gap == null) target else {
                    val a = 1f - lead.value
                    val b = 1f - trail.value
                    val right = gap.first + gap.second < 0f
                    Rect(
                        target.left + gap.first * (if (right) b else a), target.top,
                        target.right + gap.second * (if (right) a else b), target.bottom,
                    )
                }
                last[0] = pill
                if (pill.width > 0) translate(pill.left, pill.top) {
                    drawOutline(shape.createOutline(pill.size, layoutDirection, this), active)
                }
            }
            .pointerInput(items.map { it.id }) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val drag = awaitHorizontalTouchSlopOrCancellation(down.id) { change, _ -> change.consume() }
                        ?: return@awaitEachGesture
                    try {
                        hovered = nearest(drag.position.x)
                        if (horizontalDrag(drag.id) {
                                it.consume()
                                hovered = nearest(it.position.x)
                            }) items.getOrNull(hovered)?.let { select(it.id) }
                    } finally {
                        hovered = -1
                    }
                }
            },
    ) {
        Row(Modifier.height(BarHeight), verticalAlignment = Alignment.CenterVertically) {
            Spacer(Modifier.width(TabInset))
            items.forEachIndexed { index, item ->
                key(item.id) {
                    val on = index == selectedIndex
                    val ink by animateColorAsState(
                        if (on || hovered == index) MaterialTheme.colorScheme.selectionInk
                        else MaterialTheme.colorScheme.onSurfaceVariant, label = "tabTint",
                    )
                    val style = labelStyleFor(item)
                    val interaction = remember { MutableInteractionSource() }
                    val pressed by interaction.collectIsPressedAsState()
                    Row(
                        Modifier.height(48.dp)
                            .onPlaced { coords ->
                                val bounds = Rect(coords.positionInParent(), coords.size.toSize())
                                if (marks[index] != bounds) marks[index] = bounds
                            }
                            .semantics { selected = on; contentDescription = item.label }
                            // Скругляем только подсветку нажатия. Счётчик выходит за контур вкладки.
                            .then(if (pressed) Modifier.background(ink.copy(alpha = 0.1f), tabShape(index, items.size)) else Modifier)
                            .combinedClickable(
                                interactionSource = interaction, indication = null,
                                role = Role.Tab, onClick = { select(item.id) },
                                onLongClick = if (item.id == MainTab.Settings.name) onAccounts else null,
                            )
                            .padding(horizontal = ((slot - iconSize) / 2).coerceAtLeast(0.dp)),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(slot.coerceAtMost(iconSize))) {
                            CompositionLocalProvider(LocalContentColor provides ink) {
                                AnimatedTabIcon(item, on, motion, Modifier.fillMaxSize())
                            }
                            if (item.badge > 0) NavBadge(item.badge, Modifier.align(Alignment.TopStart).offset(15.dp, (-6).dp))
                        }
                        if (showLabel) {
                            AnimatedVisibility(
                                visible = on,
                                enter = expandHorizontally(tween(300)) + fadeIn(tween(300)),
                                exit = shrinkHorizontally(tween(300)) + fadeOut(tween(300)),
                            ) {
                                CenteredLabel(
                                    item.label, style.copy(fontSize = 13.sp, letterSpacing = (-0.2).sp), ink,
                                    modifier = Modifier.padding(start = LabelGap + 2.dp).widthIn(max = room),
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.width(TabInset))
        }
    }
}

private fun tabShape(index: Int, count: Int): RoundedCornerShape {
    val big = 32.dp
    val small = 24.dp
    return when {
        count <= 1 -> RoundedCornerShape(big)
        index == 0 -> RoundedCornerShape(topStart = big, bottomStart = big, topEnd = small, bottomEnd = small)
        index == count - 1 -> RoundedCornerShape(topStart = small, bottomStart = small, topEnd = big, bottomEnd = big)
        else -> RoundedCornerShape(small)
    }
}

@Composable
private fun NavBadge(count: Int, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val text = if (count > 99) "99+" else count.toString()
    Box(
        modifier
            // Не даём границам иконки обрезать число («99+» раньше превращалось в «9…»).
            .requiredSizeIn(minWidth = 16.dp, minHeight = 16.dp, maxWidth = 56.dp, maxHeight = 24.dp)
            .clip(CircleShape)
            .background(scheme.selectionFill)
            .padding(horizontal = if (text.length > 1) 5.dp else 0.dp),
        contentAlignment = Alignment.Center,
    ) {
        CenteredLabel(text, MaterialTheme.typography.labelSmall, scheme.selectionInk)
    }
}