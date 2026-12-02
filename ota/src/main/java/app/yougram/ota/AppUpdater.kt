package app.yougram.ota

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Обновление изнутри клиента (OTA). Источник — последний релиз GitHub репозитория [OtaConfig.githubRepo]:
 * в нём лежат `update.json` (версия, номер сборки, список изменений) и `app-release.apk`.
 * Если versionCode из update.json выше установленного — доступно обновление.
 * APK скачивается с докачкой (Range), проверяются размер, sha256 (если указаны), пакет и подпись.
 *
 * Внутри: [OtaClient] — сеть, [ApkVerifier] — проверка файла, [ApkInstaller] — установка; здесь только состояние.
 */
class AppUpdater(
    context: Context,
    private val scope: CoroutineScope,
    private val config: OtaConfig,
) {
    private val appContext = context.applicationContext
    private val dir = File(appContext.cacheDir, "updates")

    private val client = OtaClient(config)
    private val verifier = ApkVerifier(appContext, config)
    private val installer = ApkInstaller(appContext, config)

    private val _state = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val state: StateFlow<UpdateState> = _state.asStateFlow()

    private val _postponed = MutableStateFlow<String?>(null)

    /** Версия, для которой пользователь нажал «Позже» (до перезапуска приложения). */
    val postponedVersion: StateFlow<String?> = _postponed.asStateFlow()

    fun postpone() {
        val info = when (val s = _state.value) {
            is UpdateState.Available -> s.info
            is UpdateState.Ready -> s.info
            else -> return
        }
        _postponed.value = info.versionName
    }

    private var job: Job? = null

    /** Ручная проверка (кнопка «Проверить», вход на страницу обновления): показывает состояние «Проверка…». */
    fun check() {
        if (job?.isActive == true) return
        // Уже скачанное или качающееся обновление не сбрасываем повторной проверкой.
        if (_state.value is UpdateState.Downloading || _state.value is UpdateState.Ready) return
        _state.value = UpdateState.Checking
        job = scope.launch {
            _state.value = runCatching {
                withContext(Dispatchers.IO) { client.fetchLatest() }
            }.fold(
                onSuccess = { if (it.isNewerThan(config)) UpdateState.Available(it) else UpdateState.UpToDate },
                onFailure = {
                    UpdateState.Error(config.tr("Не удалось проверить обновления: {0}", it.message ?: it.javaClass.simpleName))
                },
            )
        }
    }

    /**
     * Тихая проверка для периодического опроса: не показывает «Проверка…» и не трогает ошибки сети.
     * Если вышла новая сборка — переводит состояние в «Доступно обновление» (диалог и страница обновления
     * появятся сами). Возвращает информацию о новой сборке или null, если обновления нет / не удалось проверить.
     */
    suspend fun poll(): UpdateInfo? {
        val info = withContext(Dispatchers.IO) { runCatching { client.fetchLatest() }.getOrNull() }
            ?.takeIf { it.isNewerThan(config) } ?: return null
        when (val s = _state.value) {
            UpdateState.Idle, UpdateState.UpToDate, is UpdateState.Error -> _state.value = UpdateState.Available(info)
            is UpdateState.Available -> if (s.info.versionCode != info.versionCode) {
                _state.value = UpdateState.Available(info)
                _postponed.value = null
            }
            else -> Unit // Checking / Downloading / Ready: не мешаем текущему действию
        }
        return info
    }

    /** Для фонового воркера: не трогает [state]. null — обновления нет или не удалось проверить. */
    suspend fun peek(): UpdateInfo? = withContext(Dispatchers.IO) {
        runCatching { client.fetchLatest() }.getOrNull()?.takeIf { it.isNewerThan(config) }
    }

    fun download() {
        val info = (_state.value as? UpdateState.Available)?.info ?: return
        _state.value = UpdateState.Downloading(info, 0f)
        job = scope.launch {
            _state.value = runCatching { withContext(Dispatchers.IO) { downloadApk(info) } }.fold(
                onSuccess = { UpdateState.Ready(info, it) },
                onFailure = {
                    UpdateState.Error(config.tr("Не удалось скачать: {0}", it.message ?: it.javaClass.simpleName))
                },
            )
        }
    }

    /** Запускает установку. Если нет разрешения «Установка неизвестных приложений» — открывает его настройку. */
    fun install(): Boolean {
        val ready = _state.value as? UpdateState.Ready ?: return false
        return installer.install(ready.file)
    }

    // ---------- баннер ----------

    private var bannerCache: Pair<String, Bitmap>? = null

    /** Скачивает баннер обновления (кэшируется до перезапуска). null — если не удалось загрузить. */
    suspend fun loadBanner(url: String): Bitmap? = withContext(Dispatchers.IO) {
        bannerCache?.takeIf { it.first == url }?.second
            ?: runCatching { client.read(url) { BitmapFactory.decodeStream(it) } }
                .getOrNull()
                ?.also { bannerCache = url to it }
    }

    // ---------- скачивание ----------

    private suspend fun downloadApk(info: UpdateInfo): File {
        dir.mkdirs()
        val id = "${info.versionCode}"
        val target = File(dir, "yougram-$id.apk")
        val tmp = File(dir, "yougram-$id.part")
        // Чужие версии убираем, а свою недокачанную часть оставляем — докачаем с места обрыва.
        dir.listFiles()?.forEach { if (it != target && it != tmp) it.delete() }

        if (target.exists()) {
            if (runCatching { verifier.verify(target, info) }.isSuccess) return target
            target.delete()
        }

        client.download(info, tmp) { _state.value = UpdateState.Downloading(info, it) }

        try {
            verifier.verify(tmp, info)
        } catch (e: Throwable) {
            tmp.delete() // повреждённый файл докачивать бессмысленно
            throw e
        }
        check(tmp.renameTo(target)) { config.tr("не удалось сохранить файл") }
        return target
    }
}
