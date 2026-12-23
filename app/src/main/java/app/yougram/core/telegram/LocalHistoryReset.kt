package app.yougram.core.telegram

import android.content.Context

/** Only TDLib may open the encrypted SQLite file. History removal remains an explicit per-account request. */
internal object LocalHistoryReset {
    private fun prefs(context: Context) = context.getSharedPreferences("yougram_settings", Context.MODE_PRIVATE)
    private fun dropKey(dir: String) = "d_drop_messages_$dir"

    fun requestDropMessages(context: Context, dir: String) {
        prefs(context).edit().putBoolean(dropKey(dir), true).commit()
    }

    fun isDropMessagesPending(context: Context, dir: String): Boolean =
        prefs(context).getBoolean(dropKey(dir), false)

    fun onMessagesDropped(context: Context, dir: String) {
        prefs(context).edit().remove(dropKey(dir)).commit()
    }
}
