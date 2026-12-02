package app.yougram.core.telegram

import android.content.Context
import android.database.DatabaseErrorHandler
import android.database.sqlite.SQLiteDatabase
import android.util.Log
import java.io.File

/**
 * Сжатие базы TDLib (db.sqlite). SQLite не отдаёт системе место, освобождённое удалением строк:
 * файл остаётся большим, а журнал (-wal) может разрастись до сотен мегабайт, если его долго не сбрасывали.
 *
 * Запускается ТОЛЬКО до setTdlibParameters, пока TDLib не открыл базу. Работает только с базой без
 * шифрования (databaseEncryptionKey пустой, как у нас); если файл не открывается — тихо пропускает.
 */
internal object DbCompactor {
    private const val TAG = "YougramDb"
    const val PREFS = "yougram_settings"
    const val KEY_PENDING = "d_compact_db_pending"
    /** Журнал больше этого размера сбрасываем сразу, без запроса пользователя (это быстро и безопасно). */
    private const val WAL_LIMIT = 32L * 1024 * 1024

    /** Просит сжать базу при следующем запуске приложения. */
    fun requestCompact(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_PENDING, true).apply()
    }

    fun isPending(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_PENDING, false)

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private fun dropKey(dir: String) = "d_drop_messages_$dir"
    private fun vacuumKey(dir: String) = "d_vacuum_$dir"

    /**
     * Просит удалить с устройства сохранённые переписки аккаунта [dir] (сообщения и список чатов в базе TDLib).
     * На сервере ничего не удаляется: TDLib заново загрузит историю, когда её откроют.
     * Выполняется при следующем запуске клиента TDLib (см. [TelegramClient]).
     */
    fun requestDropMessages(context: Context, dir: String) {
        prefs(context).edit().putBoolean(dropKey(dir), true).commit()
    }

    fun isDropMessagesPending(context: Context, dir: String): Boolean =
        prefs(context).getBoolean(dropKey(dir), false)

    /** TDLib удалил переписки: снимаем запрос и просим сжать db.sqlite при следующем открытии, чтобы место реально освободилось. */
    fun onMessagesDropped(context: Context, dir: String) {
        prefs(context).edit().putBoolean(dropKey(dir), false).putBoolean(vacuumKey(dir), true).commit()
    }

    /** Вызывать до открытия базы TDLib. Возвращает, сколько байт освободили (0 — ничего не делали). */
    fun run(context: Context, dbDir: File, isMainAccount: Boolean): Long {
        val db = File(dbDir, "db.sqlite")
        val dirVacuum = prefs(context).getBoolean(vacuumKey(dbDir.name), false)
        if (!db.isFile) {
            if (dirVacuum) prefs(context).edit().putBoolean(vacuumKey(dbDir.name), false).apply()
            return 0L
        }
        val wal = File(dbDir, "db.sqlite-wal")
        val fullVacuum = (isMainAccount && isPending(context)) || dirVacuum
        if (!fullVacuum && wal.length() < WAL_LIMIT) return 0L

        val before = db.length() + wal.length()
        // VACUUM пересоздаёт базу целиком: нужно свободное место примерно в её размер.
        if (fullVacuum && dbDir.usableSpace < db.length() + wal.length() + 32L * 1024 * 1024) {
            Log.w(TAG, "not enough free space for VACUUM, skipping")
            return 0L
        }
        // Обработчик по умолчанию УДАЛЯЕТ файл «битой» базы — подменяем его, чтобы не потерять сессию.
        val noDelete = DatabaseErrorHandler { }
        var opened: SQLiteDatabase? = null
        try {
            opened = SQLiteDatabase.openDatabase(db.absolutePath, null, SQLiteDatabase.OPEN_READWRITE, noDelete)
            opened.rawQuery("PRAGMA wal_checkpoint(TRUNCATE)", null).use { it.moveToFirst() }
            if (fullVacuum) opened.execSQL("VACUUM")
        } catch (t: Throwable) {
            Log.w(TAG, "compact skipped: ${t.message}")
        } finally {
            runCatching { opened?.close() }
            if (fullVacuum) {
                val edit = prefs(context).edit().putBoolean(vacuumKey(dbDir.name), false)
                if (isMainAccount) edit.putBoolean(KEY_PENDING, false)
                edit.apply()
            }
        }
        val freed = (before - (db.length() + wal.length())).coerceAtLeast(0L)
        Log.i(TAG, "compact done: full=$fullVacuum freed=$freed")
        return freed
    }
}