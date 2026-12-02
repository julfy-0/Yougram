package app.yougram.ota

import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import org.json.JSONArray
import org.json.JSONObject

/**
 * Сетевой слой: чтение update.json из последнего релиза GitHub, скачивание APK с докачкой, загрузка баннера.
 * Блокирующий — вызывать из IO.
 *
 * Формат update.json (лежит в релизе рядом с app-release.apk):
 * ```
 * {
 *   "versionName": "1.4.5",
 *   "versionCode": 46,
 *   "notes": "- пункт 1\n- пункт 2",          // или массив строк ["пункт 1", "пункт 2"]
 *   "apkUrl": "https://github.com/<repo>/releases/download/v1.4.5/app-release.apk",  // необязательно
 *   "size": 123456789, "sha256": "…", "bannerUrl": "…"                               // необязательно
 * }
 * ```
 * Адрес берётся по постоянной ссылке `releases/latest/download/update.json`: это обычная раздача файла,
 * а не GitHub API, поэтому лимит 60 запросов в час на неё не действует и опрашивать можно часто.
 */
internal class OtaClient(private val config: OtaConfig) {

    /** Читает update.json последнего релиза. Бросает исключение с понятным текстом, если его нет или он битый. */
    fun fetchLatest(): UpdateInfo {
        val repo = config.githubRepo.trim()
        check(Regex("""[\w.-]+/[\w.-]+""").matches(repo)) { config.tr("не задан репозиторий обновлений (owner/repo)") }
        val text = read(config.manifestUrl) { it.bufferedReader().readText() }
        val j = runCatching { JSONObject(text) }.getOrNull() ?: error(config.tr("update.json повреждён"))
        return parseInfo(j)
    }

    private fun parseInfo(j: JSONObject): UpdateInfo {
        val code = j.optInt("versionCode", 0)
        check(code > 0) { config.tr("в update.json не указан versionCode") }
        val notes = when (val n = j.opt("notes")) {
            is JSONArray -> (0 until n.length()).joinToString("\n") { n.optString(it) }
            is String -> n
            else -> ""
        }
        return UpdateInfo(
            versionName = j.optString("versionName").ifBlank { code.toString() },
            versionCode = code,
            apkUrl = checked(j.optString("apkUrl").ifBlank { config.defaultApkUrl }),
            notes = notes,
            sizeBytes = j.optLong("size", 0L),
            sha256 = j.optString("sha256").takeIf { it.isNotBlank() && it != "null" },
            bannerUrl = j.optString("bannerUrl").takeIf { it.isNotBlank() && it != "null" }?.let(::checked),
        )
    }

    /** Файлы релиза лежат на github.com (редирект на objects.githubusercontent.com выполняет сам HttpURLConnection). */
    private fun checked(url: String): String {
        val u = URL(url)
        check(u.protocol == "https" && u.host == "github.com") { config.tr("ссылка на файл ведёт не на GitHub") }
        return url
    }

    /**
     * Качает APK в [part]. Если файл уже частично скачан — докачивает с места обрыва (HTTP Range).
     * Проверка целостности — на вызывающей стороне ([ApkVerifier]).
     */
    suspend fun download(info: UpdateInfo, part: File, onProgress: (Float) -> Unit) {
        val expectedSize = info.sizeBytes
        var offset = part.length()
        if (expectedSize > 0 && offset > expectedSize) {
            part.delete()
            offset = 0
        }
        // Всё уже скачано в прошлый раз.
        if (expectedSize > 0 && offset == expectedSize) return

        val conn = open(info.apkUrl, rangeFrom = offset)
        try {
            // Сервер мог проигнорировать Range и отдать файл целиком — тогда начинаем с нуля.
            val resumed = offset > 0 && conn.responseCode == HttpURLConnection.HTTP_PARTIAL
            if (!resumed) offset = 0
            val remaining = conn.contentLengthLong.takeIf { it > 0 }
            val total = when {
                expectedSize > 0 -> expectedSize
                remaining != null -> offset + remaining
                else -> 0L
            }
            var done = offset
            conn.inputStream.use { input ->
                FileOutputStream(part, resumed).use { out ->
                    val buf = ByteArray(64 * 1024)
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val n = input.read(buf)
                        if (n < 0) break
                        out.write(buf, 0, n)
                        done += n
                        if (total > 0L) onProgress((done.toFloat() / total).coerceIn(0f, 1f))
                    }
                }
            }
        } finally {
            conn.disconnect()
        }
    }

    /** Открывает [url] и отдаёт поток в [block]; соединение закрывается автоматически. */
    fun <T> read(url: String, block: (java.io.InputStream) -> T): T {
        val conn = open(url)
        try {
            return conn.inputStream.use(block)
        } finally {
            conn.disconnect()
        }
    }

    private fun open(url: String, rangeFrom: Long = 0L): HttpURLConnection {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 15_000
        conn.readTimeout = 30_000
        conn.instanceFollowRedirects = true
        conn.useCaches = false
        conn.setRequestProperty("Cache-Control", "no-cache")
        conn.setRequestProperty("User-Agent", "Yougram/${config.versionName}")
        conn.setRequestProperty("Accept", "application/vnd.github+json, application/octet-stream, */*")
        if (rangeFrom > 0) conn.setRequestProperty("Range", "bytes=$rangeFrom-")
        val code = conn.responseCode
        if (code !in 200..299) {
            conn.disconnect()
            error(
                when (code) {
                    403, 429 -> config.tr("GitHub временно ограничил запросы, попробуйте позже")
                    404 -> config.tr("на GitHub не найден файл обновления (HTTP 404): в последнем релизе должны лежать update.json и app-release.apk")
                    else -> "HTTP $code"
                },
            )
        }
        return conn
    }
}