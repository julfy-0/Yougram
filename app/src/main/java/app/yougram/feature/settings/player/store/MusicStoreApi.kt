package app.yougram.feature.settings.player.store

import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/** Загрузка каталога music.json и обложек. Работает только по HTTPS, размеры ограничены. */
object MusicStoreApi {
    private const val CONNECT_TIMEOUT = 15_000
    private const val READ_TIMEOUT = 30_000
    private const val MAX_INDEX_BYTES = 2 * 1024 * 1024
    private val ID_RE = Regex("[A-Za-z0-9][A-Za-z0-9._-]{0,119}")

    private fun open(url: String): HttpURLConnection {
        require(url.startsWith("https://")) { "Магазин работает только по HTTPS" }
        return (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = CONNECT_TIMEOUT
            readTimeout = READ_TIMEOUT
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "Yougram-MusicStore")
        }
    }

    private fun readLimited(input: InputStream, limit: Int): ByteArray {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8 * 1024)
        while (out.size() < limit) {
            val n = input.read(buf, 0, minOf(buf.size, limit - out.size()))
            if (n < 0) break
            out.write(buf, 0, n)
        }
        return out.toByteArray()
    }

    private fun parse(o: JSONObject, resolve: (String) -> String): StoreTrack? {
        val id = o.optString("id")
        val title = o.optString("title")
        val url = o.optString("url")
        if (!ID_RE.matches(id) || title.isBlank() || url.isEmpty()) return null
        val audio = resolve(url)
        if (!audio.startsWith("https://")) return null
        val cover = o.optString("cover").takeIf { it.isNotEmpty() }?.let(resolve)?.takeIf { it.startsWith("https://") }
        return StoreTrack(
            id = id,
            title = title.take(200),
            artist = o.optString("artist").take(200),
            album = o.optString("album").take(200),
            durationMs = (o.optDouble("duration", 0.0) * 1000).toInt().coerceAtLeast(0),
            format = o.optString("format").take(8).uppercase(),
            license = o.optString("license").take(80),
            coverUrl = cover,
            url = audio,
            size = o.optLong("size", 0L),
            added = o.optLong("added", 0L),
            verified = o.optBoolean("verified", false),
            uploader = o.optString("uploader").take(60),
        )
    }

    suspend fun fetchCatalog(indexUrl: String = MusicStoreConfig.INDEX_URL): List<StoreTrack> = withContext(Dispatchers.IO) {
        val conn = open(indexUrl)
        try {
            check(conn.responseCode == 200) { "Сервер ответил ${conn.responseCode}" }
            val bytes = conn.inputStream.use { readLimited(it, MAX_INDEX_BYTES + 1) }
            require(bytes.size <= MAX_INDEX_BYTES) { "Каталог слишком большой" }
            val arr = JSONObject(String(bytes, Charsets.UTF_8)).getJSONArray("tracks")
            val base = URI(indexUrl)
            fun resolve(s: String) = base.resolve(s).toString()
            (0 until arr.length()).mapNotNull { i ->
                runCatching { parse(arr.getJSONObject(i), ::resolve) }.getOrNull()
            }
        } finally {
            conn.disconnect()
        }
    }

    /** Скачивает небольшой файл (обложку). null — не удалось или файл больше [limit]. */
    suspend fun fetchBytes(url: String, limit: Int = 2 * 1024 * 1024): ByteArray? = withContext(Dispatchers.IO) {
        runCatching {
            val conn = open(url)
            try {
                if (conn.responseCode != 200) null else conn.inputStream.use { readLimited(it, limit) }
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
    }
}
