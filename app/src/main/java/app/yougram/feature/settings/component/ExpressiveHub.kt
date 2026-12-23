@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.yougram.feature.settings.component

import app.yougram.core.ui.theme.selectionInk
import app.yougram.core.ui.theme.selectionFill
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.RoundedPolygon
import app.yougram.core.i18n.Text
import app.yougram.core.settings.PlateArea
import app.yougram.core.ui.columnItemAppear
import app.yougram.core.ui.glass.plateColor

/** Плитка раздела для обзорных страниц настроек (Material 3 Expressive). */
class HubTile(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val polygon: RoundedPolygon,
    val onClick: () -> Unit,
    /** Короткая метка состояния в углу плитки («Вкл», «Выкл» и т.п.). */
    val status: String? = null,
    /** true — плитка подсвечена цветом primary (функция включена). */
    val active: Boolean = false,
)

@Composable
private fun tileTone(tone: Int): Pair<Color, Color> {
    val scheme = MaterialTheme.colorScheme
    return when (tone % 3) {
        0 -> scheme.primaryContainer to scheme.onPrimaryContainer
        1 -> scheme.tertiaryContainer to scheme.onTertiaryContainer
        else -> scheme.secondaryContainer to scheme.onSecondaryContainer
    }
}

/** Фигура-значок. [active] — подсвечена цветом темы; [rotation] поворачивает только фигуру, иконка остаётся прямой. */
@Composable
fun PolygonBadge(
    polygon: RoundedPolygon,
    icon: ImageVector,
    tone: Int,
    size: Dp,
    iconSize: Dp,
    active: Boolean = false,
    rotation: () -> Float = { 0f },
) {
    val scheme = MaterialTheme.colorScheme
    val (toneContainer, toneContent) = tileTone(tone)
    val container = if (active) scheme.selectionFill else toneContainer
    val content = if (active) scheme.selectionInk else toneContent
    val shape = polygon.toShape()
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .fillMaxHeight()
                .fillMaxWidth()
                .graphicsLayer { rotationZ = rotation() }
                .background(container, shape),
        )
        Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(iconSize))
    }
}

@Composable
private fun StatusPill(text: String, active: Boolean) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = CircleShape,
        color = if (active) scheme.selectionFill else scheme.surfaceContainerHighest,
        contentColor = if (active) scheme.selectionInk else scheme.onSurfaceVariant,
    ) {
        Text(
            text,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Плитки по две в ряд; последняя при нечётном числе занимает всю ширину. */
@Composable
fun HubTileGrid(tiles: List<HubTile>, connected: Boolean = false) {
    val gap = if (connected) 2.dp else 8.dp
    val lastRow = (tiles.size - 1) / 2
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(gap)) {
        tiles.chunked(2).forEachIndexed { rowIndex, pair ->
            // В соединённой группе крупными остаются только внешние углы всей сетки.
            val top = !connected || rowIndex == 0
            val bottom = !connected || rowIndex == lastRow
            if (pair.size == 1) {
                HubTileCard(
                    pair[0], tone = rowIndex * 2, wide = true, modifier = Modifier.fillMaxWidth(),
                    corners = TileCorners(top, top, bottom, bottom),
                )
            } else {
                Row(
                    Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(gap),
                ) {
                    pair.forEachIndexed { col, tile ->
                        val start = !connected || col == 0
                        val end = !connected || col == 1
                        HubTileCard(
                            tile,
                            tone = rowIndex * 2 + col,
                            wide = false,
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            corners = TileCorners(top && start, top && end, bottom && end, bottom && start),
                        )
                    }
                }
            }
        }
    }
}

/** Какие углы плитки внешние (крупные). */
private class TileCorners(val topStart: Boolean, val topEnd: Boolean, val bottomEnd: Boolean, val bottomStart: Boolean)

@Composable
private fun HubTileCard(tile: HubTile, tone: Int, wide: Boolean, modifier: Modifier, corners: TileCorners) {
    val scheme = MaterialTheme.colorScheme
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val corner by animateDpAsState(
        targetValue = if (pressed) 16.dp else 28.dp,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "hubCorner",
    )
    val rotation by animateFloatAsState(
        targetValue = if (pressed) 24f else 0f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "hubRotation",
    )
    val idle = plateColor(PlateArea.Settings)
    val container by animateColorAsState(
        targetValue = if (tile.active) scheme.primaryContainer.copy(alpha = 0.55f) else idle,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "hubColor",
    )
    Surface(
        onClick = tile.onClick,
        modifier = modifier.columnItemAppear(),
        shape = run {
            // Внешний угол — обычный радиус, внутренний (на стыке плиток) — маленький.
            fun radius(outer: Boolean) = (if (outer) corner else if (pressed) 16.dp else 6.dp).coerceAtLeast(0.dp)
            RoundedCornerShape(
                topStart = radius(corners.topStart),
                topEnd = radius(corners.topEnd),
                bottomEnd = radius(corners.bottomEnd),
                bottomStart = radius(corners.bottomStart),
            )
        },
        color = container,
        interactionSource = source,
    ) {
        if (wide) {
            Row(
                Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                PolygonBadge(tile.polygon, tile.icon, tone, 64.dp, 28.dp, tile.active, { rotation })
                Column(Modifier.weight(1f)) {
                    Text(tile.title, style = MaterialTheme.typography.titleMediumEmphasized, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        tile.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (tile.status != null) StatusPill(tile.status, tile.active)
                Box(
                    Modifier.size(40.dp).clip(CircleShape).background(scheme.surfaceContainerHighest),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = scheme.onSurfaceVariant)
                }
            }
        } else {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                    PolygonBadge(tile.polygon, tile.icon, tone, 56.dp, 26.dp, tile.active, { rotation })
                    Spacer(Modifier.weight(1f))
                    if (tile.status != null) StatusPill(tile.status, tile.active)
                }
                Column {
                    Text(tile.title, style = MaterialTheme.typography.titleMediumEmphasized, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        tile.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * Крупная карточка-переключатель для главной функции страницы: включённая заливается цветом,
 * фигура-значок поворачивается, нажатие переключает карточку целиком.
 */
@Composable
fun HubToggleCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    polygon: RoundedPolygon,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val corner by animateDpAsState(
        targetValue = if (pressed) 20.dp else 36.dp,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "toggleCorner",
    )
    val spin by animateFloatAsState(
        targetValue = if (checked) 45f else 0f,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "toggleSpin",
    )
    val idle = plateColor(PlateArea.Settings)
    val container by animateColorAsState(
        targetValue = if (checked) scheme.selectionFill else idle,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "toggleColor",
    )
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .columnItemAppear()
            .toggleable(
                value = checked,
                interactionSource = source,
                indication = LocalIndication.current,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            ),
        shape = RoundedCornerShape(corner.coerceAtLeast(0.dp)),
        color = container,
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            PolygonBadge(polygon, icon, tone = 0, size = 64.dp, iconSize = 30.dp, active = checked, rotation = { spin })
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleLargeEmphasized,
                    color = if (checked) scheme.selectionInk else scheme.onSurface)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                )
            }
            CheckSwitch(checked, null)
        }
    }
}

/** Сводная карточка вверху обзорной страницы: заголовок, пояснение и метки состояния функций. */
@Composable
fun HubSummaryCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    polygon: RoundedPolygon,
    chips: List<Pair<String, Boolean>>,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth().columnItemAppear(),
        shape = RoundedCornerShape(40.dp),
        color = scheme.primaryContainer,
        contentColor = scheme.onPrimaryContainer,
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                PolygonBadge(polygon, icon, tone = 0, size = 64.dp, iconSize = 30.dp, active = true)
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.headlineSmallEmphasized)
                    Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = scheme.onPrimaryContainer.copy(alpha = 0.8f))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                chips.forEach { (label, on) ->
                    Surface(
                        shape = CircleShape,
                        color = if (on) scheme.selectionFill else scheme.surface.copy(alpha = 0.6f),
                        contentColor = if (on) scheme.selectionInk else scheme.onSurfaceVariant,
                    ) {
                        Text(
                            label,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}