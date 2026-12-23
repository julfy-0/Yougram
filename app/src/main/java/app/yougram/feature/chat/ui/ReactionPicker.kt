package app.yougram.feature.chat.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import app.yougram.core.i18n.UiText as Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import app.yougram.core.i18n.tr
import app.yougram.core.ui.rememberReduceMotion
import app.yougram.feature.chat.data.ChatRepository
import app.yougram.feature.chat.data.PAID_REACTION
import app.yougram.feature.chat.data.reactionKey
import kotlin.math.*

@Composable
internal fun ReactionIcon(emoji: String, repository: ChatRepository, size: Dp, animate: Boolean = false) {
    val id = if (emoji.startsWith("ce:")) emoji.drop(3).toLongOrNull() else null
    val font = with(LocalDensity.current) { size.toSp() }
    if (id != null) {
        Box(Modifier.size(size)) { CustomEmojiView(id, repository, animate, false, font) }
    } else {
        Text(if (emoji == PAID_REACTION) "⭐" else emoji, fontSize = font, lineHeight = font * 1.15f,
            softWrap = false, maxLines = 1, style = androidx.compose.ui.text.TextStyle.Default)
    }
}

private class ReactionPosition(private val gap: Int) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize,
    ): IntOffset {
        val x = if (layoutDirection == LayoutDirection.Ltr) anchorBounds.right - popupContentSize.width else anchorBounds.left
        val below = anchorBounds.bottom + gap
        val above = anchorBounds.top - gap - popupContentSize.height
        val y = if (below + popupContentSize.height <= windowSize.height - gap ||
            windowSize.height - anchorBounds.bottom >= anchorBounds.top) below else above
        return IntOffset(
            x.coerceIn(gap, max(gap, windowSize.width - popupContentSize.width - gap)),
            y.coerceIn(gap, max(gap, windowSize.height - popupContentSize.height - gap)),
        )
    }
}

@Composable
internal fun ReactionPopup(
    repository: ChatRepository,
    emojis: List<String>,
    chosen: Set<String>,
    customSets: Boolean,
    onDismiss: () -> Unit,
    onPick: (String) -> Unit,
    canDisable: Boolean = false,
) {
    val gap = with(LocalDensity.current) { 6.dp.roundToPx() }
    Popup(
        popupPositionProvider = remember(gap) { ReactionPosition(gap) },
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true),
    ) {
        ReactionPanel(repository, emojis, chosen, customSets, canDisable) { onPick(it.emoji) }
    }
}

@Composable
internal fun ReactionPanel(
    repository: ChatRepository,
    emojis: List<String>,
    chosen: Set<String>,
    customSets: Boolean,
    canDisable: Boolean = false,
    onReaction: (ReactionPick) -> Unit,
) {
    val config = LocalConfiguration.current
    val width = minOf(340.dp, (config.screenWidthDp - 24).coerceAtLeast(1).dp)
    val maxGrid = minOf(264.dp, (config.screenHeightDp - 210).coerceAtLeast(88).dp)
    val reduced = rememberReduceMotion()
    val scheme = MaterialTheme.colorScheme
    val keys = remember(chosen) { chosen.mapTo(mutableSetOf(), ::reactionKey) }
    var custom by remember { mutableStateOf(emojis.isEmpty() && customSets) }
    val appear = remember { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(Unit) { if (!reduced) appear.animateTo(1f, tween(175)) }
    Surface(
        Modifier.width(width).graphicsLayer {
            transformOrigin = TransformOrigin(.9f, .14f)
            scaleX = .88f + .12f * appear.value
            scaleY = scaleX
            alpha = appear.value
        },
        shape = RoundedCornerShape(24.dp), color = scheme.surfaceContainerHigh, shadowElevation = 10.dp,
    ) {
        Column(Modifier.padding(vertical = 8.dp)) {
            if (customSets && emojis.isNotEmpty()) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    TextButton(onClick = { custom = false }) {
                        Text(tr("Реакции"), color = if (!custom) scheme.primary else scheme.onSurfaceVariant)
                    }
                    TextButton(onClick = { custom = true }) {
                        Text(tr("Мои наборы"), color = if (custom) scheme.primary else scheme.onSurfaceVariant)
                    }
                }
            }
            if (custom) {
                EmojiTab(repository, { _, _ -> }, Modifier.height(maxGrid), onlyCustom = true, onReaction = onReaction)
            } else {
                LazyVerticalGrid(
                    GridCells.Adaptive(44.dp),
                    Modifier.fillMaxWidth().padding(horizontal = 10.dp).heightIn(max = maxGrid),
                ) {
                    items(emojis, key = { it }) { emoji ->
                        val current = reactionKey(emoji) in keys
                        Box(
                            Modifier.height(44.dp).clip(CircleShape)
                                .semantics { selected = current }
                                .reactionChoice(emoji, onReaction),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (current) Box(Modifier.size(40.dp).background(scheme.primary.copy(alpha = .23f), CircleShape))
                            ReactionIcon(emoji, repository, 27.dp)
                        }
                    }
                }
            }
            if (canDisable) {
                HorizontalDivider(Modifier.padding(horizontal = 14.dp, vertical = 4.dp), color = scheme.outlineVariant.copy(alpha = .45f))
                TextButton(onClick = { onReaction(ReactionPick("", Offset.Zero, false)) }, Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
                    Text(tr("Выключить быструю реакцию"))
                }
            }
        }
    }
}

/** Draw above the bubble without changing the measured size or intercepting touches. */
@Composable
internal fun BoxScope.ReactionBurst(emoji: String, repository: ChatRepository, onFinished: () -> Unit) {
    val time = remember(emoji) { Animatable(0f) }
    val finish by rememberUpdatedState(onFinished)
    LaunchedEffect(emoji) {
        time.animateTo(1f, tween(780, easing = androidx.compose.animation.core.LinearEasing))
        finish()
    }
    val accent = MaterialTheme.colorScheme.primary
    Box(Modifier.matchParentSize(), contentAlignment = Alignment.Center) {
        Canvas(Modifier.requiredSize(126.dp)) {
            val t = ((time.value - .06f) / .72f).coerceIn(0f, 1f)
            if (t <= 0f || t >= 1f) return@Canvas
            repeat(10) { i ->
                val angle = i * Math.PI / 5 + .18
                val radius = (20 + (if (i % 2 == 0) 38 else 27) * (1 - (1 - t).pow(3))).dp.toPx()
                val p = center + Offset(cos(angle).toFloat(), sin(angle).toFloat()) * radius
                val ink = if (i % 2 == 0) accent else Color.White
                drawCircle(ink, (3.4f * sin(t * PI).toFloat()).dp.toPx(), p, alpha = 1 - t)
            }
        }
        Box(Modifier.requiredSize(78.dp).graphicsLayer {
            val t = time.value
            val start = FastOutSlowInEasing.transform((t / .27f).coerceIn(0f, 1f))
            val end = FastOutSlowInEasing.transform(((t - .56f) / .44f).coerceIn(0f, 1f))
            scaleX = (.25f + start * .85f - .15f * t) * (1f - .75f * end)
            scaleY = scaleX
            translationY = (12 - 25 * start - 14 * end).dp.toPx()
            rotationZ = 10f * sin(t * 2f * PI).toFloat()
            alpha = (start * 2).coerceAtMost(1f) * (1f - end)
        }, contentAlignment = Alignment.Center) {
            ReactionIcon(emoji, repository, 58.dp, animate = true)
        }
    }
}
