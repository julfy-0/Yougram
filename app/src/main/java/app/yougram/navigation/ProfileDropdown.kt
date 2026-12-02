package app.yougram.navigation

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import app.yougram.core.ui.DeviceTier
import app.yougram.core.ui.rememberDeviceTier

/**
 * Открыть профиль (пользователя или чата) выезжающей сверху панелью поверх текущего экрана.
 * Предоставляется в [YougramNavHost]; на планшете (две панели) профиль по-прежнему открывается справа.
 */
val LocalOpenProfile = staticCompositionLocalOf<(Long) -> Unit> { {} }

/** Доля высоты экрана, которую занимает панель профиля; под ней остаётся размытый чат. */
private const val PanelHeightFraction = 0.92f
private val PanelCorner = 28.dp
private val BlurRadius = 18.dp
private const val ScrimAlpha = 0.28f
private const val ScrimAlphaNoBlur = 0.5f
private val DismissDrag = 48.dp

/**
 * Профиль, который «спускается» сверху вниз. Пока панель открыта, всё, что под ней, размыто
 * (см. [blurredBehind]) и затемнено; тап по затемнению, системная «Назад» или свайп вверх по ручке закрывают её.
 *
 * @param topId id открытого профиля; null — панель закрыта (содержимое остаётся на время анимации закрытия).
 */
@Composable
fun ProfileDropdown(
    topId: Long?,
    onDismiss: () -> Unit,
    slideSpec: FiniteAnimationSpec<IntOffset>,
    fadeSpec: FiniteAnimationSpec<Float>,
    modifier: Modifier = Modifier,
    content: @Composable (profileId: Long) -> Unit,
) {
    val visible = topId != null
    // Запоминаем последний профиль, чтобы при закрытии панель уезжала вверх с прежним содержимым, а не пустая.
    var lastId by remember { mutableStateOf(topId) }
    if (topId != null && topId != lastId) lastId = topId

    BackHandler(enabled = visible, onBack = onDismiss)

    val blurSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && rememberDeviceTier() != DeviceTier.Low
    val dismissPx = with(LocalDensity.current) { DismissDrag.toPx() }

    Box(modifier.fillMaxSize()) {
        // Затемнение: перехватывает касания, чтобы чат под размытием не реагировал, и закрывает панель по тапу.
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(fadeSpec),
            exit = fadeOut(fadeSpec),
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = if (blurSupported) ScrimAlpha else ScrimAlphaNoBlur))
                    .pointerInput(onDismiss) { detectTapGestures { onDismiss() } },
            )
        }

        // Сама панель: выезжает сверху вниз и уезжает обратно вверх.
        AnimatedVisibility(
            visible = visible,
            modifier = Modifier.align(Alignment.TopCenter),
            enter = slideInVertically(slideSpec) { -it },
            exit = slideOutVertically(slideSpec) { -it },
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(PanelHeightFraction),
                color = MaterialTheme.colorScheme.background,
                shape = RoundedCornerShape(bottomStart = PanelCorner, bottomEnd = PanelCorner),
                shadowElevation = 12.dp,
            ) {
                Box(Modifier.fillMaxSize()) {
                    // Переход между профилями (например, тап по участнику группы) — мягкая смена содержимого.
                    AnimatedContent(
                        targetState = lastId,
                        transitionSpec = { fadeIn(fadeSpec) togetherWith fadeOut(fadeSpec) },
                        label = "profileContent",
                    ) { id ->
                        if (id != null) content(id)
                    }

                    // Ручка внизу панели: потянуть вверх — закрыть.
                    Box(
                        Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(28.dp)
                            .pointerInput(onDismiss) {
                                var total = 0f
                                detectVerticalDragGestures(
                                    onDragStart = { total = 0f },
                                    onVerticalDrag = { change, dy ->
                                        change.consume()
                                        total += dy
                                        if (total < -dismissPx) {
                                            total = 0f
                                            onDismiss()
                                        }
                                    },
                                )
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            Modifier
                                .padding(top = 8.dp)
                                .width(36.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Размывает содержимое, пока [active] (под открытой панелью профиля). Радиус анимируется;
 * на Android 11 и ниже, а также на слабых устройствах размытия нет — остаётся только затемнение.
 * Ставится ПЕРЕД backdropSource, чтобы «стекло» панелей рисовалось по неразмытой копии экрана.
 */
@Composable
fun Modifier.blurredBehind(active: Boolean): Modifier {
    val supported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && rememberDeviceTier() != DeviceTier.Low
    val radius: Dp by animateDpAsState(
        targetValue = if (active && supported) BlurRadius else 0.dp,
        animationSpec = tween(300),
        label = "profileBlur",
    )
    return if (radius > 0.dp) this.blur(radius) else this
}
