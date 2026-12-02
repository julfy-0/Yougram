package app.yougram.feature.settings.player

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/** Запись плейлиста. Название и исполнитель сохраняются, чтобы трек был подписан, даже пока он недоступен. */
data class PlaylistEntry(val key: String, val title: String, val artist: String)

data class Playlist(val id: String, val name: String, val entries: List<PlaylistEntry>)

/** Плейлисты пользователя; хранятся на устройстве. */
object PlaylistStore {
    private const val PREFS = "yougram_music_playlists"
    private const val KEY = "playlists"

    private var appContext: Context? = null
    private val _playlists = MutableStateFlow<List<Playlist>>(emptyList())
    val playlists: StateFlow<List<Playlist>> = _playlists.asStateFlow()

    fun init(context: Context) {
        if (appContext != null) return
        val app = context.applicationContext
        appContext = app
        _playlists.value = runCatching {
            val arr = JSONArray(app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "[]"))
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                val tracks = o.getJSONArray("tracks")
                Playlist(
                    id = o.getString("id"),
                    name = o.getString("name"),
                    entries = (0 until tracks.length()).map { j ->
                        val t = tracks.getJSONObject(j)
                        PlaylistEntry(t.getString("key"), t.optString("title"), t.optString("artist"))
                    },
                )
            }
        }.getOrDefault(emptyList())
    }

    fun create(name: String, first: MusicTrack? = null): String {
        val id = UUID.randomUUID().toString()
        save(_playlists.value + Playlist(id, name.trim(), listOfNotNull(first?.toEntry())))
        return id
    }

    fun rename(id: String, name: String) = update(id) { it.copy(name = name.trim()) }

    fun delete(id: String) = save(_playlists.value.filterNot { it.id == id })

    /** Добавляет трек в плейлист или убирает его, если он там уже есть. */
    fun toggle(id: String, track: MusicTrack) = update(id) { p ->
        if (p.entries.any { it.key == track.key }) p.copy(entries = p.entries.filterNot { it.key == track.key })
        else p.copy(entries = p.entries + track.toEntry())
    }

    fun remove(id: String, key: String) = update(id) { p -> p.copy(entries = p.entries.filterNot { it.key == key }) }

    private fun MusicTrack.toEntry() = PlaylistEntry(key, title, artist)

    private fun update(id: String, change: (Playlist) -> Playlist) =
        save(_playlists.value.map { if (it.id == id) change(it) else it })

    private fun save(list: List<Playlist>) {
        _playlists.value = list
        val arr = JSONArray()
        list.forEach { p ->
            val tracks = JSONArray()
            p.entries.forEach { tracks.put(JSONObject().put("key", it.key).put("title", it.title).put("artist", it.artist)) }
            arr.put(JSONObject().put("id", p.id).put("name", p.name).put("tracks", tracks))
        }
        appContext?.getSharedPreferences(PREFS, Context.MODE_PRIVATE)?.edit()?.putString(KEY, arr.toString())?.apply()
    }
}
