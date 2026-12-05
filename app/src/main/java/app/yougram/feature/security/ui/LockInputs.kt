package app.yougram.feature.security.ui

import app.yougram.core.i18n.tr
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import app.yougram.core.ui.component.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import app.yougram.core.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import app.yougram.core.ui.DeviceTier
import app.yougram.core.ui.rememberDeviceTier
import kotlin.math.roundToInt

private const val MaxPinLength = 16
private val DefaultKeySize = 76.dp
private val DefaultKeyGap = 16.dp

/** Насколько клавиша осветляется (к белому) в момент нажатия. */
private const val PressedLighten = 0.35f

/** Цифровая клавиатура: клавиши «перетекают» из круга в скруглённый квадрат при нажатии, точки появляются пружиной, при ошибке встряхивание. */
@Composable
fun PinEntry(
    value: String,
    onValueChange: (String) -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isError: Boolean = false,
    minLength: Int = 4,
    extraKey: (@Composable () -> Unit)? = null,
    submitLabel: String = "Подтвердить",
    submitIcon: ImageVector? = null,
    /** Размер клавиши и зазор: на низких экранах экран блокировки уменьшает их, чтобы обойтись без прокрутки. */
    keySize: Dp = DefaultKeySize,
    keyGap: Dp = DefaultKeyGap,
    submitHeight: Dp = 64.dp,
    /** false — кнопки подтверждения нет: экран сам решает, когда код введён (например, автоматическая разблокировка). */
    showSubmit: Boolean = true,
) {
    val shakeOffset = remember { Animatable(0f) }
    LaunchedEffect(isError) {
        if (isError) {
            shakeOffset.animateTo(
                targetValue = 0f,
                animationSpec = keyframes {
                    durationMillis = 400
                    0f at 0
                    (-24f) at 50
                    24f at 100
                    (-18f) at 150
                    18f at 200
                    (-12f) at 250
                    12f at 300
                    (-6f) at 350
                    0f at 400
                },
            )
        }
    }

    val dotColor = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    Column(
        modifier = modifier.offset { IntOffset(shakeOffset.value.roundToInt(), 0) },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(keyGap),
    ) {
        Row(Modifier.height(24.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            for (i in 0 until MaxPinLength) {
                val dot: @Composable () -> Unit = {
                    AnimatedVisibility(
                        visible = i < value.length,
                        enter = scaleIn(spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium)) + fadeIn(),
                        exit = scaleOut() + fadeOut(),
                    ) {
                        PinDot(index = i, color = dotColor)
                    }
                }
                if (i < minLength) {
                    // Первые минимум-символов всегда видны пустыми «лунками»: сразу понятно, сколько нужно ввести.
                    Box(Modifier.size(18.dp), contentAlignment = Alignment.Center) {
                        Box(
                            Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.outlineVariant),
                        )
                        dot()
                    }
                } else {
                    dot()
                }
            }
        }
        listOf("123", "456", "789").forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(keyGap)) {
                row.forEach { digit ->
                    PinKey(size = keySize, enabled = enabled, onClick = {
                        if (value.length < MaxPinLength) onValueChange(value + digit)
                    }) { Text(digit.toString(), style = MaterialTheme.typography.headlineSmallEmphasized) }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(keyGap)) {
            Box(Modifier.size(keySize), contentAlignment = Alignment.Center) { extraKey?.invoke() }
            PinKey(size = keySize, enabled = enabled, onClick = {
                if (value.length < MaxPinLength) onValueChange(value + "0")
            }) { Text("0", style = MaterialTheme.typography.headlineSmallEmphasized) }
            PinKey(size = keySize, enabled = enabled && value.isNotEmpty(), tonal = true, onClick = { onValueChange(value.dropLast(1)) }) {
                Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = tr("Стереть"))
            }
        }
        if (showSubmit) {
            Button(
                onClick = onSubmit,
                enabled = enabled && value.length >= minLength,
                shape = CircleShape,
                modifier = Modifier.width(keySize * 3 + keyGap * 2).height(submitHeight),
            ) {
                if (submitIcon != null) {
                    Icon(submitIcon, contentDescription = null, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(12.dp))
                }
                Text(submitLabel, style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

/** Клавиша отпечатка / лица в нижнем левом углу цифровой клавиатуры: фигура-«печенька» цвета primaryContainer. */
@Composable
fun BiometricKey(onClick: () -> Unit, size: Dp = DefaultKeySize) {
    val scheme = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    // При нажатии клавиша становится светлее.
    val color by animateColorAsState(
        targetValue = if (isPressed) lerp(scheme.primaryContainer, Color.White, PressedLighten) else scheme.primaryContainer,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "bioKeyColor",
    )
    Surface(
        onClick = onClick,
        shape = MaterialShapes.Cookie9Sided.toShape(),
        color = color,
        contentColor = scheme.onPrimaryContainer,
        interactionSource = interactionSource,
        modifier = Modifier.size(size),
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.Fingerprint, contentDescription = tr("Отпечаток или лицо"), modifier = Modifier.size(size * 0.42f))
        }
    }
}

/** Фигуры для введённых символов: каждая следующая цифра появляется новой формой, как на Pixel. */
private val PinDotPolygons by lazy {
    listOf(
        MaterialShapes.Cookie9Sided,
        MaterialShapes.Clover4Leaf,
        MaterialShapes.Flower,
        MaterialShapes.Sunny,
        MaterialShapes.SoftBurst,
        MaterialShapes.Pentagon,
        MaterialShapes.Gem,
        MaterialShapes.Puffy,
        MaterialShapes.Cookie6Sided,
        MaterialShapes.Clover8Leaf,
    )
}

/** Точка ввода: своя фигура по номеру символа, появляется пружиной с поворотом. */
@Composable
private fun PinDot(index: Int, color: Color) {
    val shape = PinDotPolygons[index % PinDotPolygons.size].toShape()
    val rotation = remember { Animatable(-120f) }
    LaunchedEffect(Unit) {
        rotation.animateTo(0f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow))
    }
    Box(
        Modifier
            .size(18.dp)
            .graphicsLayer { rotationZ = rotation.value }
            .clip(shape)
            .background(color),
    )
}

@Composable
private fun PinKey(size: Dp, enabled: Boolean, onClick: () -> Unit, tonal: Boolean = false, content: @Composable () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val low = rememberDeviceTier() == DeviceTier.Low
    // Форма перетекает: круг → скруглённый квадрат при нажатии (на слабых устройствах без морфинга).
    val corner by animateDpAsState(
        targetValue = if (isPressed && !low) size / 4 else size / 2,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "keyCorner",
    )
    val scale by animateFloatAsState(
        targetValue = if (isPressed && !low) 0.94f else 1f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "keyScale",
    )
    val haptic = LocalHapticFeedback.current
    val scheme = MaterialTheme.colorScheme
    val baseColor = if (tonal) scheme.secondaryContainer else scheme.surfaceContainerHigh
    // При нажатии клавиша становится светлее.
    val keyColor by animateColorAsState(
        targetValue = if (isPressed) lerp(baseColor, Color.White, PressedLighten) else baseColor,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "keyColor",
    )

    Surface(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        enabled = enabled,
        shape = RoundedCornerShape(corner.coerceAtLeast(0.dp)),
        color = keyColor,
        contentColor = if (tonal) scheme.onSecondaryContainer else scheme.onSurface,
        interactionSource = interactionSource,
        modifier = Modifier.size(size).graphicsLayer { scaleX = scale; scaleY = scale },
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { content() }
    }
}

/**
 * Поле 3×3 для графического ключа с анимацией дрожания при ошибке.
 */
@Composable
fun PatternPad(
    onComplete: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isError: Boolean = false,
    onStart: () -> Unit = {},
) {
    val shakeOffset = remember { Animatable(0f) }
    LaunchedEffect(isError) {
        if (isError) {
            shakeOffset.animateTo(
                targetValue = 0f,
                animationSpec = keyframes {
                    durationMillis = 400
                    0f at 0
                    (-24f) at 50
                    24f at 100
                    (-18f) at 150
                    18f at 200
                    (-12f) at 250
                    12f at 300
                    (-6f) at 350
                    0f at 400
                },
            )
        }
    }

    val selected = remember { mutableStateListOf<Int>() }
    var finger by remember { mutableStateOf<Offset?>(null) }
    var widthPx by remember { mutableFloatStateOf(1f) }
    val accent = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    val idle = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)
    val currentOnComplete by rememberUpdatedState(onComplete)
    val currentOnStart by rememberUpdatedState(onStart)

    fun centerOf(index: Int, width: Float): Offset {
        val cell = width / 3f
        return Offset((index % 3 + 0.5f) * cell, (index / 3 + 0.5f) * cell)
    }

    fun hit(position: Offset) {
        val radius = widthPx / 3f * 0.4f
        for (i in 0..8) {
            if (i !in selected && (centerOf(i, widthPx) - position).getDistance() <= radius) {
                selected.add(i)
                break
            }
        }
    }

    Canvas(
        modifier
            .offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
            .onSizeChanged { widthPx = it.width.toFloat() }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    selected.clear()
                    currentOnStart()
                    finger = down.position
                    hit(down.position)
                    drag(down.id) { change ->
                        change.consume()
                        finger = change.position
                        hit(change.position)
                    }
                    finger = null
                    val result = selected.joinToString(",")
                    selected.clear()
                    if (result.isNotEmpty()) currentOnComplete(result)
                }
            },
    ) {
        val w = size.width
        val stroke = 6.dp.toPx()
        for (k in 0 until selected.size - 1) {
            drawLine(accent, centerOf(selected[k], w), centerOf(selected[k + 1], w), stroke, StrokeCap.Round)
        }
        val tip = finger
        if (tip != null && selected.isNotEmpty()) {
            drawLine(accent, centerOf(selected.last(), w), tip, stroke, StrokeCap.Round)
        }
        for (i in 0..8) {
            val c = centerOf(i, w)
            if (i in selected) {
                drawCircle(accent.copy(alpha = 0.22f), 30.dp.toPx(), c)
                drawCircle(accent, 12.dp.toPx(), c)
            } else {
                drawCircle(idle, 9.dp.toPx(), c)
            }
        }
    }
}