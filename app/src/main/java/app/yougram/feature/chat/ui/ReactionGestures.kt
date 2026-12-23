package app.yougram.feature.chat.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import app.yougram.feature.chat.data.ChatRepository
import app.yougram.feature.chat.data.PAID_REACTION
import app.yougram.feature.chat.data.reactionKey
import kotlin.math.*

internal data class ReactionPick(val emoji: String, val from: Offset, val big: Boolean)
internal class ReactionFlight(val id: Long, val pick: ReactionPick)
internal class ReactionPeek(val id: Long, val emoji: String, val chip: Rect)

// Menu and chat have separate windows. Keep their anchors in screen coordinates.
private fun LayoutCoordinates.screenRect() = Rect(positionOnScreen(), size.toSize())

@Composable
internal fun Modifier.reactionChoice(emoji: String, choose: (ReactionPick) -> Unit): Modifier {
    val anchor = remember { arrayOfNulls<LayoutCoordinates>(1) }
    fun pick(big: Boolean) {
        val center = anchor[0]?.takeIf { it.isAttached }?.screenRect()?.center ?: return
        choose(ReactionPick(emoji, center, big))
    }
    return onGloballyPositioned { anchor[0] = it }.pickerPressable(
        CircleShape,
        onLongClick = if (emoji == PAID_REACTION) null else ({ pick(true) }),
    ) { pick(false) }
}

internal class ChatReactions {
    var peek by mutableStateOf<ReactionPeek?>(null)
    var flight by mutableStateOf<ReactionFlight?>(null)
    // Layout changes during a flight (e.g. when TDLib adds the first chip).
    // We only read the coordinates during gestures or drawing, never recompose on scroll.
    val anchors = mutableMapOf<Long, MutableMap<String, LayoutCoordinates>>()

    fun show(id: Long, emoji: String) {
        val coords = anchors[id]?.get(reactionKey(emoji))?.takeIf { it.isAttached } ?: return
        peek = ReactionPeek(id, emoji, coords.screenRect())
    }

    fun target(id: Long, emoji: String): Offset? {
        val chips = anchors[id] ?: return null
        val rect = chips[reactionKey(emoji)]?.takeIf { it.isAttached }?.screenRect()
        if (rect != null) return Offset(rect.left + rect.height * .6f, rect.center.y)
        val bubble = chips[""]?.takeIf { it.isAttached }?.screenRect() ?: return null
        return Offset(bubble.center.x, bubble.bottom - min(bubble.height / 2f, 48f))
    }

    fun hit(id: Long, point: Offset) = anchors[id]?.any { (emoji, coords) ->
        emoji.isNotEmpty() && coords.isAttached && coords.screenRect().contains(point)
    } == true
}

internal val LocalChatReactions = staticCompositionLocalOf<ChatReactions> { error("Missing chat reactions") }

@Composable
internal fun Modifier.reactionAnchor(id: Long, emoji: String = ""): Modifier {
    val reactions = LocalChatReactions.current
    val key = reactionKey(emoji)
    val anchor = remember(id, key) { arrayOfNulls<LayoutCoordinates>(1) }
    DisposableEffect(reactions, id, key) {
        onDispose {
            reactions.anchors[id]?.let { map ->
                if (map[key] === anchor[0]) map.remove(key)
                if (map.isEmpty()) reactions.anchors.remove(id)
            }
        }
    }
    return onGloballyPositioned {
        anchor[0] = it
        reactions.anchors.getOrPut(id) { mutableMapOf() }[key] = it
    }
}

@Composable
internal fun ReactionFlightLayer(reactions: ChatReactions, repository: ChatRepository) {
    val flight = reactions.flight ?: return
    val pick = flight.pick
    val progress = remember(flight) { Animatable(0f) }
    LaunchedEffect(flight) {
        progress.animateTo(1f, tween(if (pick.big) 1060 else 540, easing = LinearEasing))
        if (reactions.flight === flight) reactions.flight = null
    }
    val origin = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val accent = MaterialTheme.colorScheme.primary
    Box(Modifier.fillMaxSize().onGloballyPositioned { origin[0] = it }) {
        Box(Modifier.size(144.dp).graphicsLayer {
            // Subscribe before the first layout pass, even when the root isn't attached yet.
            val t = progress.value
            val end = reactions.target(flight.id, pick.emoji)
            val root = origin[0]?.takeIf { it.isAttached }
            if (root == null || end == null) {
                alpha = 0f
                return@graphicsLayer
            }
            val travel = (t / (if (pick.big) .84f else .78f)).coerceIn(0f, 1f)
            val q = travel * travel * (3 - 2 * travel)
            val wave = sin(PI * q).toFloat().coerceAtLeast(0f)
            val point = pick.from + (end - pick.from) * q - root.positionOnScreen()
            val peak = if (pick.big) 132.dp.toPx() else 32.dp.toPx()
            val lift = if (pick.big) 94.dp.toPx() else 32.dp.toPx()
            val x = point.x.coerceIn(peak / 2, max(peak / 2, root.size.width - peak / 2))
            val y = (point.y - wave * lift).coerceIn(peak / 2, max(peak / 2, root.size.height - peak / 2))
            translationX = point.x + (x - point.x) * wave - size.width / 2
            translationY = point.y + (y - point.y) * wave - size.height / 2
            scaleX = (26.dp.toPx() - 8.dp.toPx() * q + peak * wave) / 118.dp.toPx()
            scaleY = scaleX
            rotationZ = sin(q * 2 * PI).toFloat() * 12f
            alpha = ((1f - t) * 6f).coerceIn(0f, 1f)
        }, contentAlignment = Alignment.Center) {
            if (pick.big) Canvas(Modifier.fillMaxSize()) {
                val t = progress.value
                repeat(12) {
                    val angle = it * PI / 6 + t * .6
                    val radius = size.width * (.3f + .3f * t)
                    drawCircle(accent, (2 + it % 4).dp.toPx(),
                        center + Offset(cos(angle).toFloat(), sin(angle).toFloat()) * radius,
                        alpha = sin(PI * t).toFloat().coerceIn(0f, 1f))
                }
            }
            ReactionIcon(pick.emoji, repository, 118.dp, animate = true)
        }
    }
}
