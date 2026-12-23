package app.yougram.core.telegram

import android.util.AtomicFile
import app.yougram.core.security.SessionSecrets
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import java.security.SecureRandom

/** Store the wrapped key before touching TDLib. Only pre-upgrade accounts may use the old key. */
internal object DatabaseKey {
    private const val KEY_BYTES = 32
    private const val FILE_NAME = "session.key"
    private const val MARKER = "session.key.created"
    private const val LEGACY = "session.key.migrating"

    fun migration(directory: File) = KeyMigration(File(directory, LEGACY)) { load(directory) }

    @Synchronized
    fun load(directory: File): ByteArray {
        check(directory.isDirectory || directory.mkdirs())
        val db = File(directory, "db.sqlite")
        val binlog = File(directory, "td.binlog")
        // SQLCipher exports the old SQLite file to a temporary copy during the first encrypted open.
        val sqliteCopy = if (hasSqliteHeader(db)) db.length() + File(directory, "db.sqlite-wal").length() else 0L
        val migrating = !File(directory, MARKER).exists() || File(directory, LEGACY).exists()
        val required = sqliteCopy + if (migrating) binlog.length() else 0L
        if (required > 0 && directory.usableSpace < required + required / 4 + 32L * 1024 * 1024) {
            throw IOException("Insufficient space for database encryption")
        }
        val purpose = "tdlib:" + directory.name
        val file = File(directory, FILE_NAME)
        val atomic = AtomicFile(file)
        val marker = File(directory, MARKER)
        val blob = try {
            atomic.readFully()
        } catch (missing: FileNotFoundException) {
            if (marker.exists() || file.exists() || File(directory, "$FILE_NAME.bak").exists()) throw missing
            if (binlog.length() > 0 || File(directory, "td.binlog.new").length() > 0) {
                val pending = File(directory, LEGACY)
                check(pending.exists() || pending.createNewFile())
            }
            val bytes = ByteArray(KEY_BYTES).also { SecureRandom().nextBytes(it) }
            val wrapped = try { SessionSecrets.seal(purpose, bytes) } finally { bytes.fill(0) }
            val stream = atomic.startWrite()
            try {
                stream.write(wrapped)
                atomic.finishWrite(stream)
            } catch (error: Throwable) {
                atomic.failWrite(stream)
                throw error
            }
            atomic.readFully().also { check(it.contentEquals(wrapped)) }
        }
        val key = SessionSecrets.open(purpose, blob)
        check(key.size == KEY_BYTES)
        check(marker.exists() || marker.createNewFile())
        return key
    }

    private fun hasSqliteHeader(file: File): Boolean {
        if (!file.isFile || file.length() < 16) return false
        val header = ByteArray(16)
        file.inputStream().use { java.io.DataInputStream(it).readFully(header) }
        return header.contentEquals("SQLite format 3\u0000".toByteArray())
    }
}

internal class KeyMigration(private val pending: File, private val loadKey: () -> ByteArray) {
    // A restart between successful rotation and marker deletion is safe: always try the new key first.
    suspend fun open(initialize: suspend (ByteArray) -> Unit) {
        val key = loadKey()
        try {
            try {
                initialize(key)
            } catch (error: TelegramException) {
                if (!pending.isFile || error.code != 401 || error.message != "Wrong database encryption key") throw error
                // TDLib in #72 used its built-in default when the parameter was empty.
                initialize(byteArrayOf())
                return
            }
            if (pending.exists()) check(pending.delete())
        } finally {
            key.fill(0)
        }
    }

    // TDLib requires an authorized session for setDatabaseEncryptionKey.
    suspend fun finish(changeKey: suspend (ByteArray) -> Unit) {
        if (!pending.isFile) return
        val key = loadKey()
        try {
            changeKey(key)
            check(pending.delete())
        } finally {
            key.fill(0)
        }
    }
}
