package app.yougram.feature.auth.data

import android.content.Context
import app.yougram.core.security.SessionSecrets
import java.util.Base64
import org.json.JSONArray

/** Optional logout tokens for TDLib. A storage failure must not block a normal sign-in. */
class AuthTokenStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("yougram_auth_tokens", Context.MODE_PRIVATE)

    fun migrate() = synchronized(lock) {
        if (prefs.contains(LEGACY)) runCatching { read() }
        Unit
    }

    fun all(): List<String> = synchronized(lock) { runCatching { read() }.getOrDefault(emptyList()) }

    fun add(token: String) {
        if (token.isBlank()) return
        synchronized(lock) {
            // Do not replace an unreadable encrypted record with a new one.
            runCatching {
                val list = read().toMutableList()
                list.remove(token)
                list.add(0, token)
                write(list.take(MAX_TOKENS))
            }
        }
    }

    fun clear() = synchronized(lock) {
        prefs.edit().remove(LEGACY).remove(SEALED).commit()
        Unit
    }

    private fun read(): List<String> {
        val encrypted = prefs.getString(SEALED, null)
        val json = if (encrypted != null) {
            val plain = SessionSecrets.open(PURPOSE, Base64.getDecoder().decode(encrypted))
            try { String(plain, Charsets.UTF_8) } finally { plain.fill(0) }
        } else prefs.getString(LEGACY, null) ?: return emptyList()
        val array = JSONArray(json)
        val list = List(minOf(array.length(), MAX_TOKENS)) { array.getString(it) }
        if (prefs.contains(LEGACY)) write(list)
        return list
    }

    private fun write(tokens: List<String>) {
        val plain = JSONArray(tokens).toString().toByteArray()
        val encrypted = try { SessionSecrets.seal(PURPOSE, plain) } finally { plain.fill(0) }
        // Both changes go into a single atomic preferences update.
        check(prefs.edit().putString(SEALED, Base64.getEncoder().encodeToString(encrypted))
            .remove(LEGACY).commit())
    }

    private companion object {
        val lock = Any()
        const val LEGACY = "tokens"
        const val SEALED = "tokens_gcm_v1"
        const val PURPOSE = "telegram-logout-tokens"
        const val MAX_TOKENS = 20
    }
}
