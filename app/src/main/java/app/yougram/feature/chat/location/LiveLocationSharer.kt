package app.yougram.feature.chat.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import androidx.core.content.ContextCompat
import app.yougram.feature.chat.data.ChatRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

internal fun hasLocationPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

/**
 * Подписка на обновления положения; возвращает функцию отписки.
 * Сразу отдаёт последнее известное положение, затем свежие.
 */
@SuppressLint("MissingPermission")
internal fun startLocationUpdates(
    context: Context,
    minTimeMs: Long,
    minDistanceM: Float,
    onFix: (Location) -> Unit,
): () -> Unit {
    if (!hasLocationPermission(context)) return {}
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return {}
    val listener = object : LocationListener {
        override fun onLocationChanged(location: Location) = onFix(location)
        override fun onProviderEnabled(provider: String) {}
        override fun onProviderDisabled(provider: String) {}
        @Suppress("DEPRECATION", "OVERRIDE_DEPRECATION")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
    }
    val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
    try {
        providers.mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }
            .maxByOrNull { it.time }?.let(onFix)
        for (p in providers) {
            if (runCatching { lm.isProviderEnabled(p) }.getOrDefault(false)) {
                lm.requestLocationUpdates(p, minTimeMs, minDistanceM, listener, Looper.getMainLooper())
            }
        }
    } catch (_: SecurityException) {
        return {}
    }
    return { runCatching { lm.removeUpdates(listener) } }
}

/**
 * Обновляет координаты своих активных трансляций геопозиции (их регистрирует [track] при разборе сообщений).
 * Служба [LiveLocationService] (тип location) держит трансляцию в фоне; всё отключается, когда активных трансляций не осталось.
 * Список трансляций хранится на диске (по аккаунту): [restore] при запуске процесса сверяет его с сервером и продолжает.
 */
object LiveLocationSharer {
    private class Tracked(val livePeriod: Int, val liveUntil: Long, val radius: Int)

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val tracked = ConcurrentHashMap<Pair<Long, Long>, Tracked>()
    private var stopUpdates: (() -> Unit)? = null
    private var appContext: Context? = null
    private var repo: ChatRepository? = null
    private var accountKey: String? = null

    private fun prefs(context: Context, key: String) =
        context.getSharedPreferences("live_location_$key", Context.MODE_PRIVATE)

    private fun persist() {
        val c = appContext ?: return
        val k = accountKey ?: return
        val items = tracked.entries.map { (key, t) ->
            "${key.first}|${key.second}|${t.livePeriod}|${t.liveUntil}|${t.radius}"
        }.toSet()
        prefs(c, k).edit().putStringSet("items", items).apply()
    }

    private fun load(context: Context, key: String): Map<Pair<Long, Long>, Tracked> {
        val now = System.currentTimeMillis() / 1000
        val out = HashMap<Pair<Long, Long>, Tracked>()
        for (line in prefs(context, key).getStringSet("items", emptySet()).orEmpty()) {
            val p = line.split('|')
            if (p.size != 5) continue
            val chat = p[0].toLongOrNull() ?: continue
            val msg = p[1].toLongOrNull() ?: continue
            val period = p[2].toIntOrNull() ?: continue
            val until = p[3].toLongOrNull() ?: continue
            val radius = p[4].toIntOrNull() ?: 0
            if (until > now) out[chat to msg] = Tracked(period, until, radius)
        }
        return out
    }

    /** Запоминает свою активную трансляцию; обновления запускаются, если уже известны контекст и репозиторий. */
    fun track(chatId: Long, messageId: Long, livePeriod: Int, liveUntil: Long, radius: Int = 0) {
        val old = tracked.put(chatId to messageId, Tracked(livePeriod, liveUntil, radius))
        if (old == null || old.liveUntil != liveUntil || old.radius != radius) persist()
        val c = appContext
        val r = repo
        if (c != null && r != null) ensureRunning(c, r)
    }

    fun untrack(chatId: Long, messageId: Long) {
        if (tracked.remove(chatId to messageId) != null) persist()
    }

    /**
     * Вызывается при запуске контейнера аккаунта: читает сохранённые трансляции, сверяет каждую с сервером
     * (остановленные и закончившиеся убирает) и запускает обновления. При смене аккаунта список переключается.
     */
    fun restore(context: Context, repository: ChatRepository, key: String) {
        val app = context.applicationContext
        synchronized(this) {
            if (accountKey != key) {
                stopUpdates?.invoke()
                stopUpdates = null
                tracked.clear()
            }
            accountKey = key
            appContext = app
            repo = repository
        }
        val saved = load(app, key)
        if (saved.isEmpty()) {
            persist()
            return
        }
        tracked.putAll(saved)
        ensureRunning(app, repository)
        scope.launch {
            // Сразу после запуска TDLib ещё может не отвечать: неудачные проверки повторяем.
            var pending = saved.keys.toList()
            var attempt = 0
            while (pending.isNotEmpty() && attempt < 6) {
                if (attempt > 0) delay(5_000L)
                val failed = ArrayList<Pair<Long, Long>>()
                for (id in pending) {
                    val state = runCatching { repository.liveLocationState(id.first, id.second) }
                    if (state.isFailure) {
                        failed += id
                        continue
                    }
                    val live = state.getOrNull()
                    if (live == null) {
                        tracked.remove(id)
                    } else {
                        val old = tracked[id]
                        tracked[id] = Tracked(old?.livePeriod ?: 0, live.liveUntil, live.radius)
                    }
                }
                pending = failed
                attempt++
            }
            persist()
            if (tracked.isEmpty()) stop()
        }
    }

    @Synchronized
    fun ensureRunning(context: Context, repository: ChatRepository) {
        appContext = context.applicationContext
        repo = repository
        if (tracked.isEmpty() || !hasLocationPermission(context)) return
        LiveLocationService.start(context.applicationContext)
        if (stopUpdates != null) return
        stopUpdates = startLocationUpdates(context.applicationContext, 10_000L, 10f) { loc ->
            scope.launch {
                val now = System.currentTimeMillis() / 1000
                if (tracked.entries.removeAll { it.value.liveUntil <= now }) persist()
                if (tracked.isEmpty()) {
                    stop()
                    return@launch
                }
                for ((key, t) in tracked) {
                    runCatching {
                        repository.updateLiveLocation(
                            key.first, key.second, loc.latitude, loc.longitude, loc.accuracy.toDouble(), t.livePeriod, t.radius,
                        )
                    }
                }
            }
        }
    }

    @Synchronized
    fun stop() {
        stopUpdates?.invoke()
        stopUpdates = null
        appContext?.let { LiveLocationService.stop(it) }
    }

    /** Останавливает все свои трансляции (кнопка «Остановить» в уведомлении). */
    suspend fun stopAll() {
        val r = repo
        val keys = tracked.keys.toList()
        if (r != null) {
            for ((chatId, messageId) in keys) runCatching { r.stopLiveLocation(chatId, messageId) }
        }
        tracked.clear()
        persist()
        stop()
    }
}
