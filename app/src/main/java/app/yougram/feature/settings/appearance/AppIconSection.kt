@file:OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3ExpressiveApi::class)

package app.yougram.feature.settings.appearance

import app.yougram.core.ui.theme.selectionInk
import app.yougram.core.ui.theme.selectionFill
import app.yougram.core.i18n.tr
import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import app.yougram.core.i18n.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import app.yougram.core.ui.DeviceTier
import app.yougram.core.ui.rememberDeviceTier
import app.yougram.core.util.AppIcon
import app.yougram.core.util.AppIconManager
import app.yougram.feature.settings.component.SectionLabel
import app.yougram.feature.settings.component.SettingGroup

/** Ширина плитки: значок 64dp + по 8dp с боков. В ряд помещается столько плиток, сколько влезает по ширине. */
private val TILE_WIDTH = 80.dp

/**
 * Выбор иконки приложения (Material 3 Expressive): крупный «герой» с выбранной иконкой в форме-печенье
 * и названием, ниже сетка плиток; выбранная плитка принимает выразительную форму и пружинит при нажатии.
 */
@Composable
fun AppIconSection() {
    val context = LocalContext.current
    var selected by remember { mutableStateOf(AppIconManager.current(context)) }

    fun choose(icon: AppIcon) {
        if (selected == icon) return
        runCatching { AppIconManager.set(context, icon) }
            .onSuccess {
                selected = icon
                Toast.makeText(
                    context,
                    "Иконка изменена, лаунчер может обновить её через несколько секунд",
                    Toast.LENGTH_LONG,
                ).show()
            }
            .onFailure {
                Toast.makeText(context, tr("Не удалось сменить иконку"), Toast.LENGTH_SHORT).show()
            }
    }

    SectionLabel("Иконка приложения")
    SettingGroup {
        item { IconHero(selected) }
        item {
            FlowRow(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp).selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                AppIcon.entries.forEach { icon ->
                    AppIconTile(
                        icon = icon,
                        selected = selected == icon,
                        onClick = { choose(icon) },
                        modifier = Modifier.width(TILE_WIDTH),
                    )
                }
            }
        }
    }
}

@Composable
private fun IconHero(icon: AppIcon) {
    val scheme = MaterialTheme.colorScheme
    val low = rememberDeviceTier() == DeviceTier.Low
    val fadeInSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val fadeOutSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    Column(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .size(136.dp)
                .clip((if (low) MaterialShapes.Cookie9Sided else MaterialShapes.Cookie12Sided).toShape())
                .background(scheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            AnimatedContent(
                targetState = icon,
                transitionSpec = { fadeIn(fadeInSpec) togetherWith fadeOut(fadeOutSpec) },
                label = "heroIcon",
            ) { target ->
                IconPreview(target, MaterialShapes.Cookie9Sided.toShape(), 104.dp)
            }
        }
        AnimatedContent(
            targetState = icon,
            transitionSpec = { fadeIn(fadeInSpec) togetherWith fadeOut(fadeOutSpec) },
            label = "heroText",
            modifier = Modifier.padding(top = 14.dp),
        ) { target ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(target.title, style = MaterialTheme.typography.headlineSmallEmphasized, textAlign = TextAlign.Center)
                Text(
                    target.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
    }
}

@Composable
private fun AppIconTile(icon: AppIcon, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val scheme = MaterialTheme.colorScheme
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val container by animateColorAsState(
        targetValue = if (selected) scheme.selectionFill else Color.Transparent,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "iconTile",
    )
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.9f else if (selected) 1.06f else 1f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "iconTileScale",
    )
    val low = rememberDeviceTier() == DeviceTier.Low
    val previewShape: Shape =
        if (selected && !low) MaterialShapes.Cookie9Sided.toShape() else RoundedCornerShape(20.dp)

    Column(
        modifier
            .clip(RoundedCornerShape(28.dp))
            .background(container)
            .selectable(selected = selected, role = Role.RadioButton, interactionSource = source, indication = null, onClick = onClick)
            .semantics { contentDescription = "${icon.title}. ${icon.subtitle}" }
            .padding(horizontal = 4.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(Modifier.graphicsLayer { scaleX = scale; scaleY = scale }) {
            IconPreview(icon, previewShape, 64.dp)
            if (selected) {
                Box(
                    Modifier.align(Alignment.BottomEnd).size(22.dp).clip(CircleShape).background(scheme.surface),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.Check, contentDescription = null, tint = scheme.selectionInk, modifier = Modifier.size(14.dp))
                }
            }
        }
        Text(
            icon.title,
            style = if (selected) MaterialTheme.typography.labelMediumEmphasized else MaterialTheme.typography.labelMedium,
            color = if (selected) scheme.selectionInk else scheme.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun IconPreview(icon: AppIcon, shape: Shape, size: androidx.compose.ui.unit.Dp) {
    val context = LocalContext.current
    val bitmap = remember(icon) {
        ContextCompat.getDrawable(context, icon.iconRes)?.toBitmap(256, 256)?.asImageBitmap()
    }
    if (bitmap != null) {
        Image(bitmap, contentDescription = null, modifier = Modifier.size(size).clip(shape))
    }
}
