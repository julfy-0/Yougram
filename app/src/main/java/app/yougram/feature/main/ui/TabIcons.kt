package app.yougram.feature.main.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import app.yougram.navbar.NavBarItem
import androidx.compose.ui.graphics.vector.PathParser
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlinx.coroutines.launch

@Composable
internal fun AnimatedTabIcon(item: NavBarItem, active: Boolean, motion: Boolean, modifier: Modifier = Modifier) {
    val draw: (DrawScope.(Float, Color) -> Unit)? = when (item.id) {
        MainTab.Chats.name -> DrawScope::chats
        MainTab.Settings.name -> DrawScope::settings
        else -> null
    }
    val color = LocalContentColor.current
    val t = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    var was by remember { mutableStateOf(active) }
    LaunchedEffect(active) {
        if (active && !was && motion) scope.launch {
            t.snapTo(0f)
            t.animateTo(1f, tween(900, easing = LinearEasing))
        }
        was = active
    }
    if (draw == null) {
        Icon(item.icon, null, modifier.graphicsLayer {
            val x = t.value
            val bounce = osc(seg(x, 0.12f, 1f), 1f)
            if (item.id == MainTab.Calls.name) {
                rotationZ = 18f * sin(7f * PI.toFloat() * x) * (1f - x)
            } else {
                translationY = -size.height * 0.22f * hop(seg(x, 0f, 0.42f))
                rotationZ = if (x < 0.12f) -12f * ease(x / 0.12f) else -12f * bounce
            }
            val scale = if (x < 0.12f) 1f - 0.12f * ease(x / 0.12f) else 1f - 0.12f * bounce
            scaleX = scale
            scaleY = scale
        })
        return
    }
    Canvas(modifier.graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)) {
        scale(size.minDimension / 24f, pivot = Offset.Zero) { draw(t.value, color) }
    }
}

private fun path(d: String): Path = PathParser().parsePathString(d).toPath()

private val ChatBack by lazy { path("M20 6h-1v8c0 .55-.45 1-1 1H6v1c0 1.1.9 2 2 2h10l4 4V8c0-1.1-.9-2-2-2z") }
private val ChatFront by lazy { path("M17 11V4c0-1.1-.9-2-2-2H4c-1.1 0-2 .9-2 2v13l4-4h9c1.1 0 2-.9 2-2z") }
private val Gear by lazy {
    path(
        "M19.5 12c0-.23-.01-.45-.03-.68l1.86-1.41c.4-.3.51-.86.26-1.3l-1.87-3.23c-.25-.44-.79-.62-1.25-.42l-2.15.91" +
            "c-.37-.26-.76-.49-1.17-.68l-.29-2.31C14.8 2.38 14.37 2 13.87 2h-3.73C9.63 2 9.2 2.38 9.14 2.88L8.85 5.19" +
            "c-.41.19-.8.42-1.17.68L5.53 4.96c-.46-.2-1-.02-1.25.42L2.41 8.62c-.25.44-.14.99.26 1.3l1.86 1.41" +
            "C4.51 11.55 4.5 11.77 4.5 12s.01.45.03.68l-1.86 1.41c-.4.3-.51.86-.26 1.3l1.87 3.23c.25.44.79.62 1.25.42" +
            "l2.15-.91c.37.26.76.49 1.17.68l.29 2.31C9.2 21.62 9.63 22 10.13 22h3.73c.5 0 .93-.38.99-.88l.29-2.31" +
            "c.41-.19.8-.42 1.17-.68l2.15.91c.46.2 1 .02 1.25-.42l1.87-3.23c.25-.44.14-.99-.26-1.3l-1.86-1.41" +
            "C19.49 12.45 19.5 12.23 19.5 12z"
    )
}

private fun seg(t: Float, a: Float, b: Float) = ((t - a) / (b - a)).coerceIn(0f, 1f)

private fun hop(x: Float) = sin(PI.toFloat() * x)

private fun osc(x: Float, a: Float, v: Float = 0f) =
    if (x >= 1f) 0f else exp(-4.5f * x) * (a * cos(8.5f * x) + v * sin(8.5f * x))

private fun ease(x: Float) = FastOutSlowInEasing.transform(x)

private fun DrawScope.hole(x: Float, y: Float, r: Float) {
    if (r > 0.01f) drawCircle(Color.Black, r, Offset(x, y), blendMode = BlendMode.Clear)
}

private fun DrawScope.chats(t: Float, c: Color) {
    val back = if (t < 0.14f) 1f - 0.12f * ease(seg(t, 0f, 0.14f)) else 1f + osc(seg(t, 0.14f, 1f), -0.12f)
    scale(back, pivot = Offset(22f, 22f)) { drawPath(ChatBack, c) }
    val front = if (t < 0.12f) 1f - 0.14f * ease(seg(t, 0f, 0.12f)) else 1f + osc(seg(t, 0.12f, 1f), -0.14f)
    scale(front, pivot = Offset(2f, 17f)) {
        drawPath(ChatFront, c)
        val gone = 1f - ease(seg(t, 0.7f, 0.92f))
        for (i in 0..2) {
            val a = 0.2f + 0.08f * i
            hole(6f + 3.5f * i, 7.5f, 1.25f * (1f - osc(seg(t, a, a + 0.4f), 1f)) * gone)
        }
    }
}

private fun DrawScope.settings(t: Float, c: Color) {
    val turn = if (t < 0.12f) -60f - 10f * ease(seg(t, 0f, 0.12f)) else -70f + 70f * (1f - osc(seg(t, 0.12f, 1f), 1f))
    val s = 1f - 0.06f * hop(seg(t, 0f, 0.3f))
    scale(s, pivot = Offset(12f, 12f)) {
        rotate(turn, pivot = Offset(12f, 12f)) { drawPath(Gear, c) }
        hole(12.04f, 12f, 3.5f * (1f - 0.3f * osc(seg(t, 0f, 1f), 0f, 1f)))
    }
}
