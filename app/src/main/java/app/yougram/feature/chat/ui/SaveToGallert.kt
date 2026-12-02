package app.yougram.feature.chat.ui

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import app.yougram.feature.chat.data.FileState
import app.yougram.feature.chat.data.MediaItem
import app.yougram.feature.chat.data.MediaKind
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/** Mime по умолчанию, если TDLib его не отдал. */
internal fun resolveMime(media: MediaItem, source: File?): String {
    if (media.mimeType.isNotBlank()) return media.mimeType
    val byExt = source?.extension?.lowercase()?.takeIf { it.isNotEmpty() }
        ?.let { MimeTypeMap.getSingleton().getMimeTypeFromExtension(it) }
    if (byExt != null) return byExt
    return when (media.kind) {
        MediaKind.PHOTO -> "image/jpeg"
        MediaKind.VIDEO, MediaKind.VIDEO_NOTE, MediaKind.ANIMATION -> "video/mp4"
        MediaKind.VOICE -> "audio/ogg"
        MediaKind.AUDIO -> "audio/mpeg"
        MediaKind.STICKER -> "image/webp"
        else -> "application/octet-stream"
    }
}

/** Имя файла с расширением (у аудио/голосовых/фото имя часто пустое или без расширения). */
internal fun resolveFileName(name: String, source: File, mime: String): String {
    val base = name.ifBlank { source.name }.replace(Regex("[\\\\/:*?\"<>|]"), "_")
    if (base.substringAfterLast('.', "").isNotEmpty()) return base
    val ext = source.extension.takeIf { it.isNotEmpty() }
        ?: MimeTypeMap.getSingleton().getExtensionFromMimeType(mime)
        ?: when {
            mime == "audio/ogg" -> "ogg"
            mime.startsWith("video/") -> "mp4"
            mime.startsWith("image/") -> "jpg"
            else -> null
        }
    return if (ext != null) "$base.$ext" else base
}

/**
 * Ждёт, пока файл скачается, и возвращает путь (null — не дождались за [timeoutMs]).
 * Если файла ещё нет — запускает загрузку с высоким приоритетом.
 */
suspend fun awaitFilePath(
    fileId: Int,
    fileState: (Int) -> Flow<FileState>,
    download: (Int, Int) -> Unit,
    timeoutMs: Long = 120_000L,
): String? {
    fileState(fileId).first().path?.let { return it }
    download(fileId, 32)
    return withTimeoutOrNull(timeoutMs) { fileState(fileId).first { it.path != null }.path }
}

/** Копирует скачанный файл в галерею (фото/видео), «Музыку» (аудио) или «Загрузки» (остальное). minSdk 31 — разрешения не нужны. */
suspend fun saveToGallery(context: Context, path: String, name: String, mime: String, kind: MediaKind): Boolean =
    saveMedia(
        context, path,
        MediaItem(kind, 0, null, 0, 0, name, mime, 0L, null),
    )

suspend fun saveMedia(context: Context, path: String, media: MediaItem): Boolean =
    withContext(Dispatchers.IO) {
        var uri: Uri? = null
        val resolver = context.contentResolver
        runCatching {
            val source = File(path)
            require(source.exists() && source.length() > 0) { "source missing" }
            val type = resolveMime(media, source)
            val fileName = resolveFileName(media.name, source, type)
            val (collection, folder) = when {
                type.startsWith("image/") -> MediaStore.Images.Media.EXTERNAL_CONTENT_URI to Environment.DIRECTORY_PICTURES
                type.startsWith("video/") -> MediaStore.Video.Media.EXTERNAL_CONTENT_URI to Environment.DIRECTORY_MOVIES
                type.startsWith("audio/") -> MediaStore.Audio.Media.EXTERNAL_CONTENT_URI to Environment.DIRECTORY_MUSIC
                else -> MediaStore.Downloads.EXTERNAL_CONTENT_URI to Environment.DIRECTORY_DOWNLOADS
            }
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, type)
                put(MediaStore.MediaColumns.RELATIVE_PATH, "$folder/Yougram")
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val target = resolver.insert(collection, values) ?: error("insert failed")
            uri = target
            resolver.openOutputStream(target)?.use { out -> source.inputStream().use { it.copyTo(out) } }
                ?: error("open failed")
            resolver.update(
                target,
                ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) },
                null, null,
            )
        }.onFailure { e ->
            android.util.Log.e("SaveMedia", "save failed", e)
            uri?.let { runCatching { resolver.delete(it, null, null) } }
        }.isSuccess
    }

/** Копирует скачанный файл туда, куда пользователь указал в системном проводнике (SAF, [uri] из CreateDocument). */
suspend fun exportToUri(context: Context, path: String, uri: Uri): Boolean =
    withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openOutputStream(uri)?.use { out -> File(path).inputStream().use { it.copyTo(out) } }
                ?: error("open failed")
        }.onFailure { android.util.Log.e("SaveMedia", "export failed", it) }.isSuccess
    }
