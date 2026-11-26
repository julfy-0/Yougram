package app.yougram.ota

import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import org.json.JSONArray
import org.json.JSONObject

/** Сетевой слой: проверка версии через GitHub Releases, скачивание APK с докачкой, загрузка баннера. Блокирующий — вызывать из IO. */
internal class OtaClient(private val config: OtaConfig) {

    // Условные запросы: ответ 304 не расходует лимит GitHub API (60/час без токена), поэтому можно опрашивать часто.
    private var listEtag: String? = null
    private var listBody: String? = null
    private var lastChannel: UpdateChannel? = null
    private var lastResult: UpdateInfo? = null
    private var hasResult = false

    private class Cand(val tag: String, val key: List<Int>, val data: JSONObject) {
        val release get() = key[3] == Int.MAX_VALUE
    }

    /**
     * null — обновлений нет. Источник — GitHub Releases репозитория [OtaConfig.githubRepo].
     *
     * Достаточно обычного релиза: тег `v1.4.5-r` (стабильный) или `v1.4.5-b2` (бета) + любой `*.apk` в файлах релиза;
     * заметки — описание релиза. Размер и sha256 берутся из данных GitHub.
     * Если в релизе есть `Update-<тег>.json` (его делает tools/ota-publish.mjs) — он главнее:
     * из него берутся versionCode, rollout и т.д., а APK ищется как `Yougram-<тег>.apk|zip`.
     * Канал Release видит только `-r`, канал Beta — самую свежую сборку из обоих.
     */
    fun fetchLatest(channel: UpdateChannel, installId: String): UpdateInfo? {
        val repo = config.githubRepo.trim()
        check(Regex("""[\w.-]+/[\w.-]+""").matches(repo)) { config.tr("не задан репозиторий обновлений (owner/repo)") }

        val conn = open("https://api.github.com/repos/$repo/releases?per_page=50", etag = listEtag)
        val body: String
        try {
            if (conn.responseCode == HttpURLConnection.HTTP_NOT_MODIFIED && listBody != null) {
                if (hasResult && lastChannel == channel) return lastResult
                body = listBody!!
            } else {
                body = conn.inputStream.bufferedReader().use { it.readText() }
                listEtag = conn.getHeaderField("ETag")
                listBody = body
                hasResult = false
            }
        } finally {
            conn.disconnect()
        }
        val result = pick(JSONArray(body), channel, installId)
        lastChannel = channel
        lastResult = result
        hasResult = true
        return result
    }

    private fun pick(list: JSONArray, channel: UpdateChannel, installId: String): UpdateInfo? {
        val cands = (0 until list.length()).mapNotNull { i ->
            val r = list.getJSONObject(i)
            if (r.optBoolean("draft", false)) return@mapNotNull null
            val tag = r.optString("tag_name")
            val key = versionKey(tag) ?: return@mapNotNull null
            Cand(tag, key, r)
        }.filter { channel == UpdateChannel.Beta || it.release }
            .sortedWith(compareByDescending(versionKeyOrder) { it.key })

        for (c in cands) {
            val assets = c.data.optJSONArray("assets") ?: continue
            // Только полностью загруженные файлы: релиз, в который APK ещё заливается, пропускаем.
            val byName = LinkedHashMap<String, JSONObject>()
            for (i in 0 until assets.length()) {
                val a = assets.getJSONObject(i)
                if (a.optString("state", "uploaded") == "uploaded") byName[a.optString("name")] = a
            }
            fun url(name: String) = byName[name]?.optString("browser_download_url")?.takeIf { it.isNotBlank() }
            val bannerUrl = byName.entries
                .firstOrNull { it.key.startsWith("Banner-", true) || it.key.startsWith("banner.", true) }
                ?.value?.optString("browser_download_url")

            val manifestUrl = url("Update-${c.tag}.json")
            if (manifestUrl == null) {
                val apk = byName.values.firstOrNull { it.optString("name").endsWith(".apk", true) } ?: continue
                return plainInfo(c, apk, bannerUrl)
            }

            val j = read(manifestUrl) { JSONObject(it.bufferedReader().readText()) }
            val rollout = j.optInt("rollout", 100)
            if (rollout < 100 && (installId.hashCode() and Int.MAX_VALUE) % 100 >= rollout) continue

            val wantZip = j.optBoolean("zip", false)
            val fileUrl = url("Yougram-${c.tag}.${if (wantZip) "zip" else "apk"}") ?: continue
            if (!j.has("notes")) j.put("notes", c.data.optString("body"))
            return parseInfo(j, fileUrl, bannerUrl)
        }
        return null
    }

    /** Обычный релиз без Update-*.json: версия из тега, размер и sha256 — из данных GitHub (digest есть не у старых файлов). */
    private fun plainInfo(c: Cand, apk: JSONObject, bannerUrl: String?): UpdateInfo {
        val beta = if (c.release) 0 else c.key[3]
        val base = "${c.key[0]}.${c.key[1]}.${c.key[2]}"
        return UpdateInfo(
            versionName = if (beta > 0) "$base-b$beta" else base,
            apkUrl = checked(apk.getString("browser_download_url")),
            notes = c.data.optString("body"),
            sizeBytes = apk.optLong("size", 0L),
            sha256 = apk.optString("digest").removePrefix("sha256:").takeIf { it.length == 64 },
            bannerUrl = bannerUrl?.takeIf { it.isNotBlank() }?.let(::checked),
            beta = beta,
        )
    }

    private fun parseInfo(j: JSONObject, apkUrl: String, bannerUrl: String?): UpdateInfo {
        val beta = j.optInt("beta", 0)
        val name = j.getString("versionName").let { if (beta > 0 && !it.contains("-b")) "$it-b$beta" else it }
        return UpdateInfo(
            versionName = name,
            versionCode = j.getInt("versionCode"),
            apkUrl = checked(apkUrl),
            notes = j.optString("notes"),
            sizeBytes = j.optLong("size", 0L),
            sha256 = j.optString("sha256").takeIf { it.isNotBlank() && it != "null" },
            bannerUrl = bannerUrl?.takeIf { it.isNotBlank() }?.let(::checked),
            beta = beta,
            packed = j.optBoolean("zip", false),
            packedSizeBytes = j.optLong("zipSize", 0L),
            packedSha256 = j.optString("zipSha256").takeIf { it.isNotBlank() && it != "null" },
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
        // Если сборка упакована в ZIP, качаем и сверяем размер именно архива.
        val expectedSize = if (info.packed) info.packedSizeBytes else info.sizeBytes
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

    private fun open(url: String, rangeFrom: Long = 0L, etag: String? = null): HttpURLConnection {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 15_000
        conn.readTimeout = 30_000
        conn.instanceFollowRedirects = true
        conn.setRequestProperty("User-Agent", "Yougram/${config.versionName}")
        conn.setRequestProperty("Accept", "application/vnd.github+json, application/octet-stream, */*")
        if (rangeFrom > 0) conn.setRequestProperty("Range", "bytes=$rangeFrom-")
        if (etag != null) conn.setRequestProperty("If-None-Match", etag)
        val code = conn.responseCode
        if (code !in 200..299 && !(etag != null && code == HttpURLConnection.HTTP_NOT_MODIFIED)) {
            conn.disconnect()
            error(
                when (code) {
                    403, 429 -> config.tr("GitHub временно ограничил запросы, попробуйте позже")
                    404 -> config.tr("обновление не найдено на GitHub (HTTP 404)")
                    else -> "HTTP $code"
                },
            )
        }
        return conn
    }
}