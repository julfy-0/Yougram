package app.yougram.feature.splash.ui

import java.time.LocalDateTime

/**
 * Зимний (новогодний) ивент: идёт с 1 декабря 2026 до 23:59:59 14 января 2027,
 * то есть захватывает и Новый год, и Рождество 7 января.
 * Переключатель «Оформление под ивенты» общий с хэллоуинским ([HalloweenEvent.themingEnabled]):
 * выключен — [isActive] всегда false.
 */
object WinterEvent {
    val Start: LocalDateTime = LocalDateTime.of(2026, 12, 1, 0, 0, 0)
    val End: LocalDateTime = LocalDateTime.of(2027, 1, 14, 23, 59, 59)

    /** Идёт ли ивент по датам (без учёта настройки). */
    fun isInPeriod(now: LocalDateTime = LocalDateTime.now()): Boolean =
        !now.isBefore(Start) && !now.isAfter(End)

    /** Нужно ли сейчас рисовать зимнее оформление: ивент идёт и оформление под ивенты не выключено. */
    fun isActive(now: LocalDateTime = LocalDateTime.now()): Boolean =
        HalloweenEvent.themingEnabled && isInPeriod(now)
}
