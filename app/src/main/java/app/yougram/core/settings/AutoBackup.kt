package app.yougram.core.settings

import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.provider.DocumentsContract
import app.yougram.core.cloud.YougramCloud
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Автокопия настроек клиента. Следит за изменениями prefs из [SettingsBackup], через 20 секунд после
 * последней правки пишет .zip (тот же формат, что у ручной копии) и оставляет [KEEP] последних.
 * Куда: выбранная папка (SAF, переживает переустановку) или папка приложения. Дополнительно — Yougram Cloud.
 */
object AutoBackup {
    data class State(
        val enabled: Boolean = true,
        /** Выбранная папка (tree URI) или null — папка приложения. */
        val folder: String? = null,
        val cloud: Boolean = false,
        val last: Long = 0L,
    )

    data class Entry(val name: String, val time: Long, val size: Long, val uri: Uri)

    private const val PREFS = "yougram_autobackup"
    private const val PREFIX = "yougram-auto-"
    private const val KEEP = 5
    private const val DEBOUNCE_MS = 20_000L
    private const val MIN_GAP_MS = 5 * 60_000L
    private const val DAILY_MS = 24 * 60 * 60_000L

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutex = Mutex()
    private val listeners = mutableListOf<SharedPreferences.OnSharedPreferenceChangeListener>()
    private var job: Job? = null
    private var started = false
    private lateinit var app: Application
    private var cloudProvider: () -> YougramCloud? = { null }

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** Читает сохранённое состояние (для UI до [start], например на экране первой настройки). */
    fun load(context: Context) {
        val p = prefs(context)
        _state.value = State(
            enabled = p.getBoolean("enabled", true),
            folder = p.getString("folder", null),
            cloud = p.getBoolean("cloud", false),
            last = p.getLong("last", 0L),
        )
    }

    fun start(application: Application, cloud: () -> YougramCloud?) {
        if (started) return
        started = true
        app = application
        cloudProvider = cloud
        load(app)
        for (name in SettingsBackup.PREFS) {
            val l = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
                if (key != null && backupAllowed(name, key, false)) schedule(DEBOUNCE_MS)
            }
            listeners += l // SharedPreferences держит слушателей слабой ссылкой
            app.getSharedPreferences(name, Context.MODE_PRIVATE).registerOnSharedPreferenceChangeListener(l)
        }
        // Давно не копировали (или ни разу) — копия при запуске.
        if (System.currentTimeMillis() - _state.value.last > DAILY_MS) schedule(60_000L)
    }

    fun setEnabled(context: Context, value: Boolean) {
        prefs(context).edit().putBoolean("enabled", value).apply()
        _state.update { it.copy(enabled = value) }
        if (value) schedule(DEBOUNCE_MS)
    }

    fun setCloud(context: Context, value: Boolean) {
        prefs(context).edit().putBoolean("cloud", value).apply()
        _state.update { it.copy(cloud = value) }
    }

    /** [tree] = null возвращает папку приложения. */
    fun setFolder(context: Context, tree: Uri?) {
        val old = _state.value.folder?.let(Uri::parse)
        if (tree != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    tree, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                )
            }
        }
        if (old != null && old != tree) {
            runCatching {
                context.contentResolver.releasePersistableUriPermission(
                    old, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                )
            }
        }
        prefs(context).edit().putString("folder", tree?.toString()).apply()
        _state.update { it.copy(folder = tree?.toString()) }
    }

    private fun schedule(delayMs: Long) {
        if (!started || !_state.value.enabled) return
        job?.cancel()
        job = scope.launch {
            val gap = _state.value.last + MIN_GAP_MS - System.currentTimeMillis()
            delay(maxOf(delayMs, gap))
            if (_state.value.enabled) runCatching { backupNow(app) }
        }
    }

    private fun localDir(context: Context): File =
        (context.getExternalFilesDir("backups") ?: File(context.filesDir, "auto_backups")).apply { mkdirs() }

    /** Делает копию сейчас. true — записана (облако не учитывается: его сбой не отменяет локальную копию). */
    suspend fun backupNow(context: Context): Boolean = mutex.withLock {
        withContext(Dispatchers.IO) {
            val name = PREFIX + SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date()) + ".zip"
            val tmp = File(context.cacheDir, "auto_backup.tmp")
            try {
                tmp.outputStream().use { SettingsBackup.export(context, it) }
                var written = false
                val folder = _state.value.folder?.let(Uri::parse)
                if (folder != null) {
                    written = runCatching { writeToTree(context, folder, name, tmp) }.getOrDefault(false)
                }
                if (!written) {
                    val dir = localDir(context)
                    val target = File(dir, name)
                    tmp.copyTo(target, overwrite = true)
                    written = target.length() > 0
                }
                if (!written) return@withContext false
                rotate(context)
                val now = System.currentTimeMillis()
                prefs(context).edit().putLong("last", now).apply()
                _state.update { it.copy(last = now) }
                if (_state.value.cloud) cloudProvider()?.let { runCatching { it.uploadSettings() } }
                true
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                false
            } finally {
                tmp.delete()
            }
        }
    }

    /** Доступные копии, новые первыми (папка + папка приложения). */
    suspend fun list(context: Context): List<Entry> = withContext(Dispatchers.IO) {
        val out = mutableListOf<Entry>()
        _state.value.folder?.let(Uri::parse)?.let { out += runCatching { listTree(context, it) }.getOrDefault(emptyList()) }
        localDir(context).listFiles { f -> f.name.startsWith(PREFIX) && f.name.endsWith(".zip") }?.forEach {
            out += Entry(it.name, it.lastModified(), it.length(), Uri.fromFile(it))
        }
        out.sortedByDescending { it.time }
    }

    /** Восстанавливает копию. После успеха — [SettingsBackup.restart]. */
    suspend fun restore(context: Context, entry: Entry): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val input = requireNotNull(context.contentResolver.openInputStream(entry.uri)) { "Не удалось открыть копию" }
            input.use { SettingsBackup.import(context, it).getOrThrow() }
        }
    }

    private fun rotate(context: Context) {
        val local = localDir(context).listFiles { f -> f.name.startsWith(PREFIX) && f.name.endsWith(".zip") }
            ?.sortedByDescending { it.name }.orEmpty()
        local.drop(KEEP).forEach { it.delete() }
        _state.value.folder?.let(Uri::parse)?.let { tree ->
            runCatching {
                listTree(context, tree).sortedByDescending { it.name }.drop(KEEP).forEach {
                    DocumentsContract.deleteDocument(context.contentResolver, it.uri)
                }
            }
        }
    }

    private fun writeToTree(context: Context, tree: Uri, name: String, source: File): Boolean {
        val resolver = context.contentResolver
        val parent = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
        val doc = DocumentsContract.createDocument(resolver, parent, "application/zip", name) ?: return false
        val ok = resolver.openOutputStream(doc)?.use { out -> source.inputStream().use { it.copyTo(out) }; true } ?: false
        if (!ok) runCatching { DocumentsContract.deleteDocument(resolver, doc) }
        return ok
    }

    private fun listTree(context: Context, tree: Uri): List<Entry> {
        val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
        val out = mutableListOf<Entry>()
        context.contentResolver.query(
            children,
            arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_LAST_MODIFIED,
                DocumentsContract.Document.COLUMN_SIZE,
            ),
            null, null, null,
        )?.use { c ->
            while (c.moveToNext()) {
                val name = c.getString(1) ?: continue
                if (!name.startsWith(PREFIX) || !name.endsWith(".zip")) continue
                out += Entry(name, c.getLong(2), c.getLong(3), DocumentsContract.buildDocumentUriUsingTree(tree, c.getString(0)))
            }
        }
        return out
    }
}
