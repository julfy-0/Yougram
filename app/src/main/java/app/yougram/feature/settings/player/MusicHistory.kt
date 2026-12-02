package app.yougram.feature.settings.player

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

/** Что открывали в разделе «Музыка». */
enum class ViewedKind { PLAYLIST, ALBUM }

/** Запись «Просмотренных»: [id] — id плейлиста ([FAVORITES_ID] для «Понравившихся») или ключ альбома. */
data class ViewedItem(val kind: ViewedKind, val id: String, val name: String)

/**
 * История раздела «Музыка»: «Прослушанные» (треки, которые запускали) и «Просмотренные»
 * (плейлисты и альбомы, которые открывали). Свежие записи — в начале списка. Хранится на устройстве.
 */
object MusicHistory {
    private const val PREFS = "yougram_music_history"
    private const val KEY_LISTENED = "listened"
    private const val KEY_VIEWED = "viewed"
    private const val MAX_LISTENED = 200
    private const val MAX_VIEWED = 60

    private var appContext: Context? = null

    private val _listened = MutableStateFlow<List<PlaylistEntry>>(emptyList())
    val listened: StateFlow<List<PlaylistEntry>> = _listened.asStateFlow()

    private val _viewed = MutableStateFlow<List<ViewedItem>>(emptyList())
    val viewed: StateFlow<List<ViewedItem>> = _viewed.asStateFlow()

    fun init(context: Context) {
        if (appContext != null) return
        val app = context.applicationContext
        appContext = app
        val p = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        _listened.value = runCatching {
            val arr = JSONArray(p.getString(KEY_LISTENED, "[]"))
            (0 until arr.length()).map {
                val o = arr.getJSONObject(it)
                PlaylistEntry(o.getString("key"), o.optString("title"), o.optString("artist"))
            }
        }.getOrDefault(emptyList())
        _viewed.value = runCatching {
            val arr = JSONArray(p.getString(KEY_VIEWED, "[]"))
            (0 until arr.length()).map {
                val o = arr.getJSONObject(it)
                ViewedItem(ViewedKind.valueOf(o.getString("kind")), o.getString("id"), o.optString("name"))
            }
        }.getOrDefault(emptyList())
    }

    /** Трек запущен: поднимаем его наверх списка, дубликаты схлопываются. */
    fun trackPlayed(t: MusicTrack) {
        val entry = PlaylistEntry(t.key, t.title, t.artist)
        if (_listened.value.firstOrNull()?.key == entry.key) return
        _listened.value = (listOf(entry) + _listened.value.filterNot { it.key == entry.key }).take(MAX_LISTENED)
        saveListened()
    }

    /** Плейлист или альбом открыт. */
    fun opened(kind: ViewedKind, id: String, name: String) {
        val item = ViewedItem(kind, id, name)
        if (_viewed.value.firstOrNull()?.let { it.kind == kind && it.id == id && it.name == name } == true) return
        _viewed.value = (listOf(item) + _viewed.value.filterNot { it.kind == kind && it.id == id }).take(MAX_VIEWED)
        saveViewed()
    }

    fun clearListened() {
        _listened.value = emptyList()
        saveListened()
    }

    fun clearViewed() {
        _viewed.value = emptyList()
        saveViewed()
    }

    private fun saveListened() {
        val arr = JSONArray()
        _listened.value.forEach { arr.put(JSONObject().put("key", it.key).put("title", it.title).put("artist", it.artist)) }
        appContext?.getSharedPreferences(PREFS, Context.MODE_PRIVATE)?.edit()?.putString(KEY_LISTENED, arr.toString())?.apply()
    }

    private fun saveViewed() {
        val arr = JSONArray()
        _viewed.value.forEach { arr.put(JSONObject().put("kind", it.kind.name).put("id", it.id).put("name", it.name)) }
        appContext?.getSharedPreferences(PREFS, Context.MODE_PRIVATE)?.edit()?.putString(KEY_VIEWED, arr.toString())?.apply()
    }
}
