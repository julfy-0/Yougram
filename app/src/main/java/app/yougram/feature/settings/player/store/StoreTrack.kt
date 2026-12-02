package app.yougram.feature.settings.player.store

import app.yougram.feature.settings.player.MusicSource
import app.yougram.feature.settings.player.MusicTrack

/**
 * Запись каталога музыки. Формат music.json:
 * { "tracks": [ { "id", "title", "artist", "album", "duration" (секунды), "format", "license",
 *                 "cover", "url", "size", "added" (unix-секунды), "verified", "uploader" } ] }
 * Обязательны "id", "title" и "url". Относительные "cover" и "url" считаются от адреса music.json.
 * "license" — лицензия трека (например «CC BY 4.0» или «Авторский трек»).
 * Публикуйте только то, на что у вас есть права или открытая лицензия.
 */
data class StoreTrack(
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Int,
    val format: String,
    val license: String,
    val coverUrl: String?,
    val url: String,
    val size: Long,
    val added: Long,
    val verified: Boolean,
    val uploader: String,
)

/** Трек для плеера: id вида `store:<id>`, воспроизведение идёт прямо по ссылке. */
fun StoreTrack.toMusicTrack(): MusicTrack = MusicTrack(
    id = "store:$id",
    source = MusicSource.STORE,
    title = title,
    artist = artist,
    durationMs = durationMs,
    format = format,
    uri = url,
    coverUrl = coverUrl,
    license = license,
    album = album,
)
