package app.yougram.feature.splash.ui

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.time.LocalDateTime

/**
 * Зимний (новогодний) ивент: идёт с 1 декабря 2026 до 23:59:59 14 января 2027,
 * то есть захватывает и Новый год, и Рождество 7 января.
 * Переключатель «Оформление под ивенты» общий с хэллоуинским ([HalloweenEvent.themingEnabled]):
 * выключен — [isActive] всегда false.
 */
object WinterEvent {
    private const val SnowKey = "winter_snowfall"
    private const val DefaultSnowfall = true
    var snowfallEnabled by mutableStateOf(DefaultSnowfall)
        private set

    fun init(context: Context) {
        snowfallEnabled = context.getSharedPreferences("yougram_promo", Context.MODE_PRIVATE)
            .getBoolean(SnowKey, DefaultSnowfall)
    }

    fun setSnowfall(context: Context, enabled: Boolean) {
        snowfallEnabled = enabled
        context.getSharedPreferences("yougram_promo", Context.MODE_PRIVATE)
            .edit().putBoolean(SnowKey, enabled).apply()
    }

    fun showSnow(now: LocalDateTime = LocalDateTime.now()) = snowfallEnabled && isActive(now)

    val Start: LocalDateTime = LocalDateTime.of(2026, 12, 1, 0, 0, 0)
    val End: LocalDateTime = LocalDateTime.of(2027, 1, 14, 23, 59, 59)

    /** Идёт ли ивент по датам (без учёта настройки). */
    fun isInPeriod(now: LocalDateTime = LocalDateTime.now()): Boolean =
        !now.isBefore(Start) && !now.isAfter(End)

    /** Нужно ли сейчас рисовать зимнее оформление: ивент идёт и оформление под ивенты не выключено. */
    fun isActive(now: LocalDateTime = LocalDateTime.now()): Boolean =
        HalloweenEvent.themingEnabled && isInPeriod(now)
}
