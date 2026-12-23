package app.yougram.feature.splash.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import app.yougram.core.ui.rememberReduceMotion
import app.yougram.core.util.AppIconManager

/** Падающая частичка: тыква или паутинка. */
internal class Faller(
    val x: Float,          // 0..1 по ширине
    val size: Float,       // в dp
    val speed: Float,      // доля высоты экрана в секунду
    val offset: Float,     // начальный сдвиг 0..1
    val swayAmp: Float,    // амплитуда покачивания в dp
    val swayFreq: Float,
    val phase: Float,
    val spin: Float,       // градусов в секунду
    val isWeb: Boolean,
)

/** Render the selected launcher drawable with the same mask on the splash and sign-in screens. */
@Composable
internal fun YougramLogo(modifier: Modifier = Modifier, description: String? = null) {
    val context = LocalContext.current
    val logo = remember(context) {
        val icon = AppIconManager.current(context)
        val drawable = ContextCompat.getDrawable(context, icon.iconRes)
            ?: ContextCompat.getDrawable(context, app.yougram.R.mipmap.ic_launcher_default)
        drawable?.toBitmap(320, 320)?.asImageBitmap()
    }
    if (logo != null) Image(logo, description, modifier)
}

@Composable
fun LaunchSplash(onFinished: () -> Unit) {
    val reduced = rememberReduceMotion()
    val reveal = remember { Animatable(if (reduced) 1f else 0f) }
    val fade = remember { Animatable(1f) }
    LaunchedEffect(Unit) {
        if (!reduced) reveal.animateTo(1f, tween(480))
        fade.animateTo(0f, tween(if (reduced) 100 else 230))
        onFinished()
    }
    Box(
        Modifier.fillMaxSize().graphicsLayer { alpha = fade.value }
            .background(MaterialTheme.colorScheme.surface)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
        contentAlignment = Alignment.Center,
    ) {
        YougramLogo(Modifier.size(104.dp).graphicsLayer {
            alpha = reveal.value
            scaleX = 0.84f + 0.16f * reveal.value
            scaleY = scaleX
        }, description = "Yougram")
    }
}

internal fun DrawScope.drawPumpkin(s: Float) {
    val h = s * 0.84f
    val dark = Color(0xFFE0610A)
    val mid = Color(0xFFFF8A1F)
    val light = Color(0xFFFFA64D)
    // Дольки тыквы.
    drawOval(dark, Offset(-s * 0.5f, -h / 2), Size(s * 0.6f, h))
    drawOval(dark, Offset(-s * 0.1f, -h / 2), Size(s * 0.6f, h))
    drawOval(mid, Offset(-s * 0.32f, -h / 2), Size(s * 0.64f, h))
    drawOval(light, Offset(-s * 0.14f, -h / 2), Size(s * 0.28f, h))
    // Хвостик.
    drawRect(Color(0xFF3C7A2A), Offset(-s * 0.06f, -h / 2 - s * 0.16f), Size(s * 0.12f, s * 0.2f))

    val face = Color(0xFF2A1200)
    val eye = Path().apply {
        moveTo(-s * 0.26f, -s * 0.02f); lineTo(-s * 0.10f, -s * 0.02f); lineTo(-s * 0.18f, -s * 0.16f); close()
        moveTo(s * 0.10f, -s * 0.02f); lineTo(s * 0.26f, -s * 0.02f); lineTo(s * 0.18f, -s * 0.16f); close()
    }
    drawPath(eye, face)
    val mouth = Path().apply {
        moveTo(-s * 0.26f, s * 0.10f)
        lineTo(-s * 0.13f, s * 0.20f)
        lineTo(-s * 0.04f, s * 0.12f)
        lineTo(s * 0.04f, s * 0.20f)
        lineTo(s * 0.13f, s * 0.12f)
        lineTo(s * 0.26f, s * 0.10f)
        lineTo(s * 0.18f, s * 0.28f)
        lineTo(-s * 0.18f, s * 0.28f)
        close()
    }
    drawPath(mouth, face)
}

/** Маленькая паутинка: лучи, провисающие кольца и ниточка вверх; радиус [s]/2. */
internal fun DrawScope.drawCobweb(s: Float, color: Color = Color.White.copy(alpha = 0.6f)) {
    val r = s / 2f
    val spokes = 8
    val rings = 3
    val stroke = Stroke(width = 1.dp.toPx())
    fun pt(i: Int, rad: Float): Offset {
        val a = (2.0 * PI * i / spokes).toFloat()
        return Offset(cos(a) * rad, sin(a) * rad)
    }
    // Ниточка, на которой падает паутинка.
    drawLine(color.copy(alpha = color.alpha * 0.6f), Offset(0f, -r), Offset(0f, -r * 3f), strokeWidth = 1.dp.toPx())
    // Лучи.
    for (i in 0 until spokes) drawLine(color, Offset.Zero, pt(i, r), strokeWidth = 1.dp.toPx())
    // Кольца с провисанием между лучами.
    for (k in 1..rings) {
        val rad = r * k / rings
        val path = Path()
        for (i in 0 until spokes) {
            val a = pt(i, rad)
            val b = pt(i + 1, rad)
            val mid = Offset((a.x + b.x) / 2f * 0.80f, (a.y + b.y) / 2f * 0.80f)
            if (i == 0) path.moveTo(a.x, a.y)
            path.quadraticTo(mid.x, mid.y, b.x, b.y)
        }
        drawPath(path, color, style = stroke)
    }
}