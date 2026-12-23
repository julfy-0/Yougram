package app.yougram.core.cloud

import android.content.Context
import app.yougram.core.settings.SettingsBackup
import app.yougram.core.telegram.TelegramClient
import dev.g000sha256.tdl.TdlResult
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Клиент Yougram Cloud (Cloudflare Worker + R2): фото-баннеры и копии настроек.
 * Без авторизации: запросы идут от id текущего аккаунта, поэтому нужна активная сессия Telegram.
 */
class YougramCloud(
    private val telegram: TelegramClient,
    private val context: Context,
) {
    internal val accountKey get() = telegram.accountDirName
    private val client get() = telegram.client
    private val bannerDir = File(context.cacheDir, "cloud_banners").apply { mkdirs() }

    /** Id текущего аккаунта; без входа в Telegram — ошибка. */
    suspend fun myId(): Long =
        when (val me = client.getMe()) {
            is TdlResult.Success -> me.result.id
            is TdlResult.Failure -> throw IOException("Нет активной сессии Telegram")
        }

    // ------------------------------------------------------------ баннеры

    suspend fun putBanner(jpeg: File): File = withContext(Dispatchers.IO) {
        require(jpeg.length() in 1..MAX_BANNER_BYTES.toLong())
        val uid = myId()
        val resp = http("PUT", "/banner", uid, jpeg.readBytes(), "image/jpeg")
        if (resp.code !in 200..299) throw IOException("banner ${resp.code}")
        File(bannerDir, "$uid.etag").delete()
        jpeg.copyTo(File(bannerDir, "$uid.jpg"), overwrite = true)
    }

    suspend fun deleteBanner() {
        val uid = myId()
        val code = http("DELETE", "/banner", uid).code
        if (code !in 200..299 && code != 404) throw IOException("banner $code")
        File(bannerDir, "$uid.jpg").delete()
        File(bannerDir, "$uid.etag").delete()
    }

    /** Баннер пользователя: из кэша, обновляется по ETag. null — баннера нет. */
    suspend fun banner(userId: Long): File? = withContext(Dispatchers.IO) {
        val file = File(bannerDir, "$userId.jpg")
        val etagFile = File(bannerDir, "$userId.etag")
        val conn = open("GET", "/banner/$userId")
        if (file.exists() && etagFile.exists()) conn.setRequestProperty("If-None-Match", etagFile.readText())
        try {
            when (conn.responseCode) {
                200 -> {
                    val bytes = conn.inputStream.use { it.readBounded(MAX_BANNER_BYTES) }
                    val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                    if (bounds.outMimeType != "image/jpeg" || bounds.outWidth !in 1..4096 || bounds.outHeight !in 1..4096) {
                        throw IOException("Некорректное изображение")
                    }
                    val tmp = File.createTempFile("photo", ".tmp", bannerDir)
                    try {
                        tmp.writeBytes(bytes)
                        if (!tmp.renameTo(file)) throw IOException("Не удалось сохранить фото")
                    } finally {
                        tmp.delete()
                    }
                    conn.getHeaderField("ETag")?.let { etagFile.writeText(it) } ?: etagFile.delete()
                    file
                }
                304 -> file
                404 -> { file.delete(); etagFile.delete(); null }
                else -> file.takeIf { it.exists() } // сервер недоступен — показываем старое
            }
        } catch (e: IOException) {
            file.takeIf { it.exists() }
        } finally {
            conn.disconnect()
        }
    }

    // ------------------------------------------------------------ настройки

    suspend fun uploadSettings() {
        val uid = myId()
        val data = java.io.ByteArrayOutputStream()
        SettingsBackup.export(context, data, cloud = true)
        val resp = http("PUT", "/settings", uid, data.toByteArray(), "application/zip")
        if (resp.code !in 200..299) throw IOException("Yougram Cloud (HTTP ${resp.code})")
    }

    /** Скачивает и применяет копию. После успеха — SettingsBackup.restart(context). */
    suspend fun restoreSettings(): Result<Unit> = runCatching {
        val resp = http("GET", "/settings", myId())
        if (resp.code == 404) error("В облаке нет копии")
        if (resp.code != 200) error("Ошибка сервера ${resp.code}")
        resp.bytes.inputStream().use { SettingsBackup.import(context, it, cloud = true).getOrThrow() }
    }

    // ------------------------------------------------------------ http

    private class Resp(val code: Int, val bytes: ByteArray)

    private fun open(method: String, path: String): HttpURLConnection =
        (URL(BASE_URL + path).openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = false
            requestMethod = method
            connectTimeout = 15_000
            readTimeout = 60_000
            setRequestProperty("User-Agent", "Yougram/${app.yougram.BuildConfig.VERSION_NAME}")
        }

    private suspend fun http(
        method: String, path: String, userId: Long,
        body: ByteArray? = null, contentType: String? = null,
    ): Resp = withContext(Dispatchers.IO) {
        val conn = open(method, path)
        try {
            conn.setRequestProperty("X-User-Id", userId.toString())
            if (body != null) {
                conn.doOutput = true
                contentType?.let { conn.setRequestProperty("Content-Type", it) }
                conn.setFixedLengthStreamingMode(body.size)
                conn.outputStream.use { it.write(body) }
            }
            val code = conn.responseCode
            val bytes = if (method == "GET" && code == 200) {
                conn.inputStream.use { it.readBounded(2 * 1024 * 1024) }
            } else ByteArray(0)
            Resp(code, bytes)
        } finally {
            conn.disconnect()
        }
    }

    companion object {
        private const val MAX_BANNER_BYTES = 600 * 1024
        const val BASE_URL = "https://yougram-cloud.sdc9930222.workers.dev"
    }
}
