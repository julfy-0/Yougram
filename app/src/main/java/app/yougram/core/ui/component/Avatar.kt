package app.yougram.core.ui.component

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** «Цветочная» форма Expressive для аватарок с непросмотренными историями. */
@Composable
fun rememberCookieAvatarShape(): Shape = MaterialShapes.Cookie9Sided.toShape()

/** Круглая аватарка: картинка из файла TDLib, а пока её нет — первая буква названия. */
@Composable
fun Avatar(
    title: String,
    path: String?,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    shape: Shape = CircleShape,
    borderWidth: Dp = 0.dp,
    borderColor: Color = Color.Unspecified,
    enablePressScale: Boolean = true,
    avatarKey: String = title,
) {
    var isPressed by remember { mutableStateOf(value = false) }
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enablePressScale) 1.15f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "avatarScale",
    )

    val pressModifier = if (enablePressScale) {
        Modifier.pointerInput(Unit) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                isPressed = true
                try {
                    waitForUpOrCancellation()
                } finally {
                    isPressed = false
                }
            }
        }
    } else Modifier

    val image = rememberFileBitmap(path = path, maxSide = 192)

    val scaledModifier = modifier
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .then(pressModifier)

    val border = if (borderColor != Color.Unspecified && borderWidth > 0.dp) borderWidth else 0.dp
    val frame = if (border > 0.dp) Modifier.background(borderColor, shape).padding(border) else Modifier
    Box(scaledModifier.size(size).then(frame).clip(shape), contentAlignment = Alignment.Center) {
        if (image != null) {
            Image(image, contentDescription = title, contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize())
        } else {
            val color = avatarBaseColor(avatarKey)
            val fontSize = ((size - border * 2).value.coerceAtLeast(1f) * 0.44f).sp
            Box(Modifier.matchParentSize().background(color))
            CenteredLabel(
                remember(title) { avatarInitial(title) },
                MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.ExtraBold, fontSize = fontSize, lineHeight = fontSize,
                ),
                Color.White,
            )
        }
    }
}

internal fun avatarInitial(title: String): String {
    val name = title.trimStart()
    if (name.isEmpty()) return "?"
    return name.substring(0, Character.charCount(name.codePointAt(0))).uppercase()
}

@Composable
internal fun avatarBaseColor(key: String): Color {
    val accent = MaterialTheme.colorScheme.primary
    return remember(key, accent) {
        val random = kotlin.random.Random(key.fold(17) { h, c -> h * 31 + c.code })
        val hsv = FloatArray(3)
        android.graphics.Color.RGBToHSV(
            (accent.red * 255).toInt(), (accent.green * 255).toInt(), (accent.blue * 255).toInt(), hsv,
        )
        val neutral = hsv[1] < 0.15f
        if (!neutral) {
            hsv[0] = (hsv[0] + (random.nextFloat() - 0.5f) * 32f + 360f) % 360f
            hsv[1] = (hsv[1] * (0.85f + random.nextFloat() * 0.30f)).coerceIn(0.25f, 1f)
        }
        val cap = if (neutral) 0.55f else 0.85f
        hsv[2] = (hsv[2].coerceAtMost(cap) * (0.87f + random.nextFloat() * 0.26f)).coerceIn(0.18f, cap)
        Color(android.graphics.Color.HSVToColor(hsv))
    }
}
