@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package app.yougram.feature.settings.player

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.yougram.core.ui.rememberReduceMotion
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** Высота мини-плеера. */
internal val MiniPlayerHeight = 64.dp

/**
 * Пружины раскрытия плеера в духе Material 3 Expressive: раскрытие — заметно «упругое» (с небольшим перелётом,
 * на который [MusicPlayerSheetState.progress] может выйти за 1), сворачивание — собраннее, почти без отскока.
 * Без анимаций — короткая кривая без пружины.
 */
internal fun playerSpatialSpec(expand: Boolean, reduce: Boolean): FiniteAnimationSpec<Float> = when {
    reduce -> tween(160, easing = FastOutSlowInEasing)
    expand -> spring(dampingRatio = 0.72f, stiffness = 300f)
    else -> spring(dampingRatio = 0.9f, stiffness = 420f)
}

/** Насколько прогресс может перелететь за 1 на пружине раскрытия. */
internal const val PlayerMaxOvershoot = 1.06f

/** Просвет между мини-плеером и нижней панелью раздела. */
internal val MiniPlayerGap = 8.dp

/** Боковые поля мини-плеера (как у «таблетки» навбара). */
internal val MiniPlayerMargin = 12.dp

/**
 * Прогресс раскрытия плеера: 0 — мини-плеер, 1 — полный экран.
 *
 * [progress] читают только лямбды фаз layout и draw (offset, graphicsLayer, layout-модификаторы),
 * поэтому кадры перехода и жеста не вызывают рекомпозицию. [target] — намерение («раскрыт»), оно
 * меняется один раз за переход и годится для чтения в композиции (включение «Назад», доступность).
 */
@Stable
internal class MusicPlayerSheetState(initial: Float = 0f) {
    var progress by mutableFloatStateOf(initial)
        private set
    var target by mutableStateOf(initial >= 0.5f)
        private set

    private var job: Job? = null

    /** Ставит прогресс (следование за пальцем); прерывает идущую анимацию. */
    fun snapTo(value: Float) {
        job?.cancel()
        progress = value.coerceIn(0f, 1f)
    }

    /** Мгновенно сворачивает плеер без анимации: трек пропал или раздел закрыт, плеера на экране уже нет. */
    fun collapseNow() {
        job?.cancel()
        progress = 0f
        target = false
    }

    /** Доводит переход до [expand] с начальной скоростью [velocity] (доля прогресса в секунду). */
    fun settle(scope: CoroutineScope, expand: Boolean, spec: FiniteAnimationSpec<Float>, velocity: Float = 0f) {
        target = expand
        job?.cancel()
        job = scope.launch {
            animate(progress, if (expand) 1f else 0f, velocity, spec) { v, _ -> progress = v.coerceIn(0f, PlayerMaxOvershoot) }
        }
    }

    companion object {
        val Saver: Saver<MusicPlayerSheetState, Boolean> = Saver(
            save = { it.target },
            restore = { MusicPlayerSheetState(if (it) 1f else 0f) },
        )
    }
}

/** Есть ли трек в плеере. Не пересоздаёт композицию при смене трека — только когда плеер появляется или пропадает. */
@Composable
internal fun rememberHasTrack(): Boolean {
    val flow = remember { MusicPlayer.current.map { it != null }.distinctUntilChanged() }
    val has by flow.collectAsState(MusicPlayer.current.value != null)
    return has
}

/**
 * Отступ списков снизу под мини-плеер: плавно растёт, когда трек появляется, и уходит, когда
 * плеер исчез или раздел закрыт. [sectionVisible] — открыта ли страница раздела «Музыка».
 */
@Composable
internal fun rememberMusicMiniInset(sectionVisible: Boolean): Dp {
    val has = rememberHasTrack()
    val reduce = rememberReduceMotion()
    val target = if (sectionVisible && has) MiniPlayerHeight + MiniPlayerGap else 0.dp
    val spec: FiniteAnimationSpec<Dp> = if (reduce) tween(160, easing = FastOutSlowInEasing) else MaterialTheme.motionScheme.defaultEffectsSpec()
    val inset by animateDpAsState(target, spec, label = "musicMiniInset")
    return inset
}