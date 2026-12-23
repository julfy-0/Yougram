package app.yougram.plugin

import app.yougram.core.i18n.tr
import androidx.compose.ui.graphics.toArgb
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import app.yougram.core.telegram.TelegramClient
import app.yougram.core.telegram.getOrThrow
import app.yougram.core.settings.SettingsRepository
import app.yougram.core.settings.ThemeMode
import app.yougram.core.settings.ThemeSettings
import app.yougram.core.ui.wallpaper.CustomPresetId
import app.yougram.core.ui.wallpaper.GradientType
import app.yougram.core.ui.wallpaper.WallpaperConfig
import app.yougram.core.ui.wallpaper.WallpaperKind
import app.yougram.core.ui.wallpaper.WallpaperPattern
import app.yougram.core.ui.wallpaper.WallpaperStore
import app.yougram.feature.badge.data.YougramBadge
import app.yougram.feature.chat.data.ChatRepository
import dev.g000sha256.tdl.dto.FormattedText
import dev.g000sha256.tdl.dto.TextParseModeHTML
import dev.g000sha256.tdl.dto.TextParseModeMarkdown
import java.io.File
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

data class PluginCommand(
    val pluginId: String,
    val name: String,
    val description: String,
    val usage: String = "",
    val aliases: List<String> = emptyList(),
)

/** [where]: "message_menu" — меню сообщения, "chat_menu" — меню чата. */
data class PluginAction(
    val pluginId: String,
    val id: String,
    val title: String,
    val where: String,
    val icon: String = "",
)

/**
 * Элемент интерфейса, который плагин встраивает в одну из точек [PluginUi.SLOTS].
 * Рисует его приложение (в своей теме и «стекле»), плагин только описывает и получает события «ui_event».
 */
data class PluginUiItem(
    val pluginId: String,
    val id: String,
    val slot: String,
    /** button | icon_button | switch | text | badge */
    val kind: String,
    val title: String,
    val subtitle: String = "",
    val icon: String = "",
    val checked: Boolean = false,
    val visible: Boolean = true,
    val enabled: Boolean = true,
    /** Порядок внутри точки: меньше — левее/выше. */
    val order: Int = 0,
)

/** Скрытие встроенного элемента интерфейса: [target] из [PluginUi.TARGETS], запросил плагин [pluginId]. */
data class PluginHide(
    val pluginId: String,
    val target: String,
)

private const val MAX_UI_ITEMS = 32
private const val MAX_FRAMES = 120
private const val MAX_ANIMATIONS = 4
private const val MIN_ANIM_INTERVAL_MS = 800L
private const val MAX_DIALOGS = 4
private const val MAX_DIALOG_FIELDS = 24
private val FIELD_KEY = Regex("[A-Za-z0-9_]{1,40}")
private val FIELD_TYPES = setOf("label", "divider", "text", "number", "switch", "choice", "slider")
private const val MAX_HIDES = 64
private const val MAX_STORAGE_VALUE = 64 * 1024
private const val MAX_STORAGE_KEYS = 1000
private const val MAX_TIMERS = 16
private const val MAX_COMMANDS = 32
private const val MAX_ACTIONS = 32
private const val MAX_ASYNC_REQUESTS = 8
private const val MAX_IPC_PAYLOAD = 64 * 1024
private const val THROTTLE_CALLS = 30
private const val THROTTLE_WINDOW_MS = 30_000L
private const val CALL_TIMEOUT_MS = 30_000L
private const val DOWNLOAD_TIMEOUT_MS = 120_000L
private const val SYNC_HTTP_TIMEOUT_MS = 25_000
private const val ASYNC_HTTP_TIMEOUT_MS = 60_000
private const val DOWNLOAD_HTTP_TIMEOUT_MS = 110_000
private val COMMAND_NAME = Regex("[a-z0-9_]{1,32}")
private val ACTION_ID = Regex("[A-Za-z0-9_.-]{1,64}")
private val ACTION_PLACES = setOf("message_menu", "chat_menu")

private fun longsOf(arr: JSONArray): List<Long> {
    val out = ArrayList<Long>(arr.length())
    for (i in 0 until arr.length()) out.add(arr.getLong(i))
    return out
}

private fun stringsOf(arr: JSONArray?): List<String> {
    if (arr == null) return emptyList()
    return List(arr.length()) { arr.getString(it) }
}

/** Всё, что плагин может попросить у приложения через host->call() (API 2.0, см. yougram_plugin.h). */
class PluginApi(
    private val context: Context,
    private val telegram: TelegramClient,
    private val chats: ChatRepository,
    private val manager: NativePluginManager,
    private val settings: SettingsRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val main = Handler(Looper.getMainLooper())
    private val timers = ConcurrentHashMap<String, Job>()
    private val requests = ConcurrentHashMap<String, Job>()
    private val limiter = PluginRateLimiter(THROTTLE_CALLS, THROTTLE_WINDOW_MS)
    private val registryLock = Any()

    private val _commands = MutableStateFlow<List<PluginCommand>>(emptyList())
    val commands: StateFlow<List<PluginCommand>> = _commands.asStateFlow()

    private val _actions = MutableStateFlow<List<PluginAction>>(emptyList())
    val actions: StateFlow<List<PluginAction>> = _actions.asStateFlow()

    private val _uiItems = MutableStateFlow<List<PluginUiItem>>(emptyList())
    val uiItems: StateFlow<List<PluginUiItem>> = _uiItems.asStateFlow()

    private val _hides = MutableStateFlow<List<PluginHide>>(emptyList())
    val hides: StateFlow<List<PluginHide>> = _hides.asStateFlow()

    private val animations = ConcurrentHashMap<String, Job>()

    private val _dialogs = MutableStateFlow<List<PluginDialog>>(emptyList())
    val dialogs: StateFlow<List<PluginDialog>> = _dialogs.asStateFlow()

    private class ThemeBackup(
        val owner: String,
        val theme: ThemeSettings,
        val wallpaper: WallpaperConfig,
        val photo: File?,
        val outgoing: androidx.compose.ui.graphics.Color?,
        val incoming: androidx.compose.ui.graphics.Color?,
    )

    private var themeBackup: ThemeBackup? = null

    /** Точка входа из JNI. Вызывается из потока плагина, поэтому блокирующая. */
    fun call(pluginId: String, method: String, argsJson: String): String {
        return try {
            require(method in PluginMethods.REQUIRED) { tr("Неизвестный метод: {0}", method) }
            val need = PluginMethods.REQUIRED.getValue(method)
            if (need != null && need !in manager.permissionsOf(pluginId)) error(tr("Нет разрешения {0}", need))
            if (method in PluginMethods.THROTTLED) {
                check(limiter.tryAcquire(pluginId)) {
                    tr("Слишком часто: не больше {0} вызовов за {1} с", THROTTLE_CALLS, THROTTLE_WINDOW_MS / 1000)
                }
            }
            val args = if (argsJson.isBlank()) JSONObject() else JSONObject(argsJson)
            val limit = if (method == "http_download") DOWNLOAD_TIMEOUT_MS else CALL_TIMEOUT_MS
            val result = runBlocking(Dispatchers.IO) {
                withTimeout(limit) { dispatch(pluginId, method, args) }
            }
            JSONObject().put("ok", true).put("result", JSONObject.wrap(result) ?: JSONObject.NULL).toString()
        } catch (t: Throwable) {
            val expected = t is IllegalArgumentException || t is IllegalStateException || t is org.json.JSONException ||
                t is kotlinx.coroutines.TimeoutCancellationException
            val trace = if (expected) "" else "\n" + t.stackTraceToString().lines().take(10).joinToString("\n")
            if (method != "log") PluginLog.add(pluginId, PluginLog.ERROR, "$method: ${t.message ?: t}$trace")
            JSONObject().put("ok", false).put("error", t.message ?: t.toString()).toString()
        }
    }

    private suspend fun dispatch(pid: String, method: String, a: JSONObject): Any? {
        // An unknown chat may be secret until TDLib provides its type.
        for (key in listOf("chat_id", "from_chat_id", "to_chat_id")) {
            if (a.has(key)) require(chats.ordinary(a.getLong(key))) { tr("Чат недоступен плагинам") }
        }
        val td = telegram.client
        return when (method) {
            // ---- без разрешений ----
            "get_app_info" -> appInfo(pid)
            "storage_get" -> storage(pid).getString(a.getString("key"), null)
            "storage_set" -> storageSet(pid, a.getString("key"), a.getString("value"))
            "storage_delete" -> {
                storage(pid).edit().remove(a.getString("key")).apply()
                true
            }
            "storage_keys" -> {
                val prefix = a.optString("prefix", "")
                storage(pid).all.keys.filter { it.startsWith(prefix) }.sorted()
            }
            "storage_clear" -> {
                storage(pid).edit().clear().apply()
                true
            }
            "settings_get" -> manager.settings.get(manifestOf(pid), a.getString("key"))
            "settings_all" -> manager.settings.all(manifestOf(pid))
            "settings_set" -> {
                manager.settings.setAll(manifestOf(pid), mapOf(a.getString("key") to a.get("value").toString()))
                true
            }
            "timer_start" -> {
                startTimer(pid, a.getString("id"), a.getLong("interval_ms"), a.optBoolean("repeat", true))
                true
            }
            "timer_stop" -> {
                timers.remove("$pid:" + a.getString("id"))?.cancel()
                true
            }

            // ---- любой метод TDLib ----
            "td_call" -> tdCall(pid, a)
            "td_methods" -> TdBridge.list()
            "td_describe" -> TdBridge.describe(a.getString("method"))

            // ---- API 2.5: журнал и перезагрузка ----
            "log" -> {
                PluginLog.add(pid, a.optInt("level", PluginLog.INFO), a.getString("message"))
                true
            }
            "reload_self" -> {
                // Асинхронно: библиотека не должна выгружаться, пока выполняется её же вызов.
                scope.launch { delay(300); manager.reload(pid) }
                true
            }

            // ---- chat.read ----
            "get_me" -> TdObjectMapper.toMap(td.getMe().getOrThrow())
            "get_chat" -> TdObjectMapper.toMap(td.getChat(chatId = a.getLong("chat_id")).getOrThrow())
            "get_user" -> TdObjectMapper.toMap(td.getUser(userId = a.getLong("user_id")).getOrThrow())
            "get_message" -> TdObjectMapper.toMap(
                td.getMessage(chatId = a.getLong("chat_id"), messageId = a.getLong("message_id")).getOrThrow(),
            )
            "get_chats" -> {
                val limit = a.optInt("limit", 50).coerceIn(1, 200)
                val list = if (a.optBoolean("archived", false)) chats.archivedChats.value else chats.chats.value
                list.filter { chats.ordinary(it.id) }.take(limit).map { c ->
                    linkedMapOf<String, Any?>(
                        "id" to c.id,
                        "title" to c.title,
                        "last_message" to c.lastMessage,
                        "last_message_date" to c.lastMessageDate,
                        "unread_count" to c.unreadCount,
                        "muted" to c.muted,
                        "last_outgoing" to c.lastOutgoing,
                    )
                }
            }
            "get_chat_history" -> {
                val page = td.getChatHistory(
                    chatId = a.getLong("chat_id"),
                    fromMessageId = a.optLong("from_message_id", 0L),
                    offset = a.optInt("offset", 0),
                    limit = a.optInt("limit", 20).coerceIn(1, 100),
                    onlyLocal = a.optBoolean("only_local", false),
                ).getOrThrow()
                page.messages.orEmpty().filterNotNull().map { TdObjectMapper.toMap(it) }
            }
            "search_messages" -> {
                val page = chats.searchMessages(a.getString("query"), "", a.optInt("limit", 30).coerceIn(1, 100))
                val hits = page.hits.filter { chats.ordinary(it.chatId) }
                TdObjectMapper.toMap(page.copy(hits = hits, total = if (hits.size == page.hits.size) page.total else hits.size))
            }
            "mark_read" -> {
                chats.markRead(a.getLong("chat_id"), longsOf(a.getJSONArray("message_ids")))
                true
            }

            // ---- chat.send ----
            "send_message" -> {
                val replyTo = a.optLong("reply_to", 0L)
                // fromPlugin = true: отправка плагина идёт мимо хука before_send, иначе плагин зациклится на себе.
                chats.sendText(
                    a.getLong("chat_id"),
                    a.getString("text"),
                    if (replyTo != 0L) replyTo else null,
                    true,
                    formatted = formattedOf(a),
                )
                true
            }
            "send_photo" -> {
                val file = PluginPaths.inside(PluginPaths.dataDir(context, pid), a.getString("path"))
                sendTracked(pid, a, file) { chats.sendPhoto(a.getLong("chat_id"), file.absolutePath, a.optString("caption", "")) }
            }
            "send_document" -> {
                val file = PluginPaths.inside(PluginPaths.dataDir(context, pid), a.getString("path"))
                sendTracked(pid, a, file) { chats.sendDocument(a.getLong("chat_id"), file.absolutePath, a.optString("caption", "")) }
            }
            "send_video" -> {
                val file = PluginPaths.inside(PluginPaths.dataDir(context, pid), a.getString("path"))
                val caption = captionOf(a)
                sendTracked(pid, a, file) {
                    chats.sendVideoFile(
                        a.getLong("chat_id"), file.absolutePath,
                        a.optInt("width", 0), a.optInt("height", 0), a.optInt("duration", 0),
                        caption, a.optBoolean("streaming", true),
                    )
                }
            }
            "send_audio" -> {
                val file = PluginPaths.inside(PluginPaths.dataDir(context, pid), a.getString("path"))
                val caption = captionOf(a)
                sendTracked(pid, a, file) {
                    chats.sendAudioFile(
                        a.getLong("chat_id"), file.absolutePath,
                        a.optString("title", ""), a.optString("performer", ""), a.optInt("duration", 0), caption,
                    )
                }
            }
            "send_voice" -> {
                val file = PluginPaths.inside(PluginPaths.dataDir(context, pid), a.getString("path"))
                val caption = captionOf(a)
                sendTracked(pid, a, file) {
                    chats.sendVoiceFile(a.getLong("chat_id"), file.absolutePath, a.optInt("duration", 0), caption)
                }
            }
            "send_video_note" -> {
                val file = PluginPaths.inside(PluginPaths.dataDir(context, pid), a.getString("path"))
                sendTracked(pid, a, file) {
                    chats.sendVideoNote(
                        a.getLong("chat_id"), file.absolutePath,
                        a.optInt("duration", 0), a.optInt("length", 384).coerceIn(1, 1280),
                    )
                }
            }
            "send_sticker" -> {
                val file = PluginPaths.inside(PluginPaths.dataDir(context, pid), a.getString("path"))
                chats.sendStickerFile(
                    a.getLong("chat_id"), file.absolutePath,
                    a.optInt("width", 512).coerceIn(1, 512), a.optInt("height", 512).coerceIn(1, 512),
                    a.optString("emoji", "\uD83D\uDE42"),
                )
                true
            }
            "send_animation" -> {
                val file = PluginPaths.inside(PluginPaths.dataDir(context, pid), a.getString("path"))
                chats.sendAnimation(
                    a.getLong("chat_id"), file.absolutePath,
                    a.optInt("width", 0), a.optInt("height", 0), a.optInt("duration", 0), a.optString("caption", ""),
                )
                true
            }
            "send_album" -> {
                val dir = PluginPaths.dataDir(context, pid)
                val arr = a.getJSONArray("paths")
                require(arr.length() in 2..10) { tr("В альбоме от 2 до 10 файлов") }
                val paths = List(arr.length()) { PluginPaths.inside(dir, arr.getString(it)).absolutePath }
                chats.sendPhotoAlbum(a.getLong("chat_id"), paths, a.optString("caption", ""))
                true
            }
            "forward_message" -> {
                chats.forwardMessage(a.getLong("to_chat_id"), a.getLong("from_chat_id"), a.getLong("message_id"))
                true
            }

            // ---- chat.modify ----
            "edit_message" -> {
                chats.editText(a.getLong("chat_id"), a.getLong("message_id"), a.getString("text"), fromPlugin = true, formatted = formattedOf(a))
                true
            }
            "delete_message" -> {
                chats.deleteMessage(a.getLong("chat_id"), a.getLong("message_id"))
                true
            }
            "react" -> {
                chats.react(a.getLong("chat_id"), a.getLong("message_id"), a.getString("emoji"), a.optBoolean("remove", false))
                true
            }
            "pin_message" -> {
                chats.pinMessage(a.getLong("chat_id"), a.getLong("message_id"))
                true
            }

            // ---- network ----
            "http_request" -> PluginHttp.request(a, SYNC_HTTP_TIMEOUT_MS)
            "http_request_async" -> startAsyncRequest(pid, a)
            "http_download" -> PluginHttp.download(a, PluginPaths.dataDir(context, pid), DOWNLOAD_HTTP_TIMEOUT_MS)

            // ---- hooks ----
            "register_command" -> registerCommand(pid, a)
            "unregister_command" -> {
                val name = normalizeCommand(a.getString("name"))
                synchronized(registryLock) {
                    _commands.update { list -> list.filterNot { it.pluginId == pid && it.name == name } }
                }
                true
            }

            // ---- ui ----
            "register_action" -> registerAction(pid, a)
            "unregister_action" -> {
                val id = a.getString("id")
                synchronized(registryLock) {
                    _actions.update { list -> list.filterNot { it.pluginId == pid && it.id == id } }
                }
                true
            }
            "register_ui" -> registerUi(pid, a)
            "update_ui" -> updateUi(pid, a)
            "unregister_ui" -> {
                val id = a.getString("id")
                synchronized(registryLock) {
                    _uiItems.update { list -> list.filterNot { it.pluginId == pid && it.id == id } }
                }
                true
            }
            "toast" -> {
                val text = listOf(a.optString("title"), a.optString("message"))
                    .filter { it.isNotEmpty() }
                    .joinToString(": ")
                main.post { Toast.makeText(context, text, Toast.LENGTH_LONG).show() }
                true
            }
            "copy_to_clipboard" -> {
                val text = a.getString("text")
                main.post {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("plugin", text))
                }
                true
            }

            // ---- API 2.4: анимация сообщения ----
            "animate_message" -> startAnimation(pid, a)
            "animate_stop" -> {
                animations.remove("$pid:${a.getLong("chat_id")}:${a.getLong("message_id")}")?.cancel()
                true
            }

            // ---- API 2.4: тема, шрифт, обои ----
            "theme_get" -> themeInfo()
            "theme_set" -> setTheme(pid, a)
            "theme_reset" -> {
                restoreTheme(pid)
                true
            }
            "font_set" -> setFont(pid, a)
            "wallpaper_set" -> setWallpaper(pid, a)
            "wallpaper_clear" -> {
                takeThemeBackup(pid)
                WallpaperStore.get(context).update { it.copy(kind = WallpaperKind.None) }
                true
            }

            // ---- API 2.4: профиль ----
            "set_profile" -> setProfile(a)
            "set_profile_photo" -> {
                chats.setProfilePhoto(PluginPaths.inside(PluginPaths.dataDir(context, pid), a.getString("path")).absolutePath)
                true
            }

            // ---- API 2.4: окна, скрытие встроенного UI, рендер картинок ----
            "show_dialog" -> showDialog(pid, a)
            "close_dialog" -> {
                val id = a.getString("id")
                _dialogs.update { list -> list.filterNot { it.pluginId == pid && it.id == id } }
                true
            }
            "hide_ui" -> hideUi(pid, a)
            "show_ui" -> showUi(pid, a)
            "render_image" -> PluginRender.render(PluginPaths.dataDir(context, pid), a)

            // ---- ipc ----
            "send_to_plugin" -> {
                val target = a.getString("plugin_id")
                require(target != pid) { tr("Нельзя отправить сообщение самому себе") }
                require(manager.isEnabled(target)) { tr("Плагин {0} не запущен", target) }
                val payload: Any = a.opt("payload") ?: JSONObject.NULL
                require(payload.toString().length <= MAX_IPC_PAYLOAD) { tr("Сообщение слишком большое") }
                manager.emitTo(target, "plugin_message", linkedMapOf<String, Any?>("from" to pid, "payload" to payload))
                true
            }
            else -> error(tr("Неизвестный метод: {0}", method))
        }
    }

    // ===================== API 2.5 =====================

    private class UploadWatch(val pid: String, val chatId: Long, val rel: String, var lastPercent: Int = -1)

    private val uploads = ConcurrentHashMap<String, UploadWatch>()

    /** Подпись медиа: entities или parse_mode (html | markdown), как в send_message. */
    private suspend fun captionOf(a: JSONObject): FormattedText? {
        val text = a.optString("caption", "")
        if (text.isBlank()) return null
        return formattedText(text, a.optString("parse_mode", ""), a.optJSONArray("caption_entities"))
            ?: FormattedText(text = text, entities = emptyArray())
    }

    /** Отправка файла с отслеживанием: события upload_progress / upload_done / upload_failed получает только отправивший плагин. */
    private suspend fun sendTracked(pid: String, a: JSONObject, file: File, send: suspend () -> Unit): Boolean {
        val key = file.absolutePath
        if (uploads.size > 200) uploads.clear()
        uploads[key] = UploadWatch(pid, a.getLong("chat_id"), a.getString("path"))
        try {
            send()
        } catch (t: Throwable) {
            uploads.remove(key)
            manager.emitTo(
                pid, "upload_failed",
                mapOf("path" to a.getString("path"), "chat_id" to a.getLong("chat_id"), "error" to (t.message ?: t.toString())),
            )
            throw t
        }
        return true
    }

    /** Из ChatRepository: любое обновление файла. Нас интересуют только файлы, отправленные плагинами. */
    fun onFileUpdate(path: String, uploaded: Long, total: Long, active: Boolean, completed: Boolean) {
        if (uploads.isEmpty() || path.isEmpty()) return
        val watch = uploads[path] ?: return
        val percent = if (total > 0) ((uploaded * 100) / total).toInt().coerceIn(0, 100) else 0
        if (completed) {
            uploads.remove(path)
            manager.emitTo(
                watch.pid, "upload_done",
                mapOf("path" to watch.rel, "chat_id" to watch.chatId, "size" to total),
            )
        } else if (active && percent != watch.lastPercent) {
            watch.lastPercent = percent
            manager.emitTo(
                watch.pid, "upload_progress",
                mapOf("path" to watch.rel, "chat_id" to watch.chatId, "uploaded" to uploaded, "total" to total, "percent" to percent),
            )
        }
    }

    // ===================== API 2.4 =====================

    /** Форматирование: явные entities, либо parse_mode "html" / "markdown" (разбирает TDLib). null — обычный текст. */
    private suspend fun formattedOf(a: JSONObject): FormattedText? =
        formattedText(a.getString("text"), a.optString("parse_mode", ""), a.optJSONArray("entities"))

    private suspend fun formattedText(text: String, parseMode: String, entities: JSONArray?): FormattedText? {
        if (entities != null) return FormattedText(text = text, entities = PluginText.entities(entities))
        return when (parseMode.lowercase()) {
            "" -> null
            "html" -> telegram.client.parseTextEntities(text = text, parseMode = TextParseModeHTML()).getOrThrow()
            "markdown", "markdown_v2" -> telegram.client.parseTextEntities(text = text, parseMode = TextParseModeMarkdown(version = 2)).getOrThrow()
            else -> throw IllegalArgumentException("parse_mode: html | markdown")
        }
    }

    /**
     * Покадровая анимация через правку сообщения. Хост сам держит безопасный темп (не чаще раза в [MIN_ANIM_INTERVAL_MS] мс),
     * пропускает одинаковые кадры, ждёт при FLOOD_WAIT и не расходует лимит THROTTLED. Итог приходит событием animation_done.
     */
    private fun startAnimation(pid: String, a: JSONObject): Map<String, Any?> {
        val chatId = a.getLong("chat_id")
        val messageId = a.getLong("message_id")
        val arr = a.getJSONArray("frames")
        require(arr.length() in 1..MAX_FRAMES) { tr("Кадров: от 1 до {0}", MAX_FRAMES) }
        val frames = List(arr.length()) { arr.getString(it).also { f -> require(f.isNotEmpty() && f.length <= 4096) { tr("Кадр: 1–4096 символов") } } }
        val interval = a.optLong("interval_ms", 1_000L).coerceAtLeast(MIN_ANIM_INTERVAL_MS)
        val rounds = a.optInt("repeat", 1).coerceIn(1, 20)
        val finalText = a.optString("final_text", "")
        val mode = a.optString("parse_mode", "")
        val prefix = "$pid:"
        val key = "$pid:$chatId:$messageId"
        animations.remove(key)?.cancel()
        check(animations.keys.count { it.startsWith(prefix) } < MAX_ANIMATIONS) { tr("Слишком много анимаций одновременно") }
        val job = scope.launch(Dispatchers.IO, start = CoroutineStart.LAZY) {
            var error: String? = null
            try {
                var last: String? = null
                repeat(rounds) {
                    for (f in frames) {
                        if (f != last) animEdit(chatId, messageId, f, mode)
                        last = f
                        delay(interval)
                    }
                }
                if (finalText.isNotEmpty() && finalText != last) animEdit(chatId, messageId, finalText, mode)
            } catch (c: CancellationException) {
                throw c
            } catch (t: Throwable) {
                error = t.message ?: t.toString()
            }
            animations.remove(key)
            if (isActive) {
                val payload = linkedMapOf<String, Any?>("chat_id" to chatId, "message_id" to messageId, "ok" to (error == null))
                if (error != null) payload["error"] = error
                manager.emitTo(pid, "animation_done", payload)
            }
        }
        animations[key] = job
        job.start()
        return linkedMapOf("frames" to frames.size, "interval_ms" to interval)
    }

    private suspend fun animEdit(chatId: Long, messageId: Long, text: String, mode: String) {
        val formatted = formattedText(text, mode, null)
        repeat(3) { attempt ->
            try {
                chats.editText(chatId, messageId, text, fromPlugin = true, formatted = formatted)
                return
            } catch (c: CancellationException) {
                throw c
            } catch (t: Throwable) {
                val m = t.message.orEmpty().lowercase()
                if ("not modified" in m || "message_not_modified" in m) return
                val wait = Regex("(?:retry after|flood_wait_)\\s*(\\d+)").find(m)?.groupValues?.get(1)?.toLongOrNull()
                if (wait == null || wait > 30 || attempt == 2) throw t
                delay(wait * 1_000L + 250L)
            }
        }
    }

    private fun hex(argb: Int) = String.format(Locale.US, "#%08X", argb)

    private fun themeInfo(): Map<String, Any?> {
        val t = settings.theme.value
        return linkedMapOf(
            "mode" to t.mode.name.lowercase(),
            "dynamic" to t.dynamic,
            "accent_index" to t.accent,
            "custom_accent" to if (t.customAccent != 0) hex(t.customAccent) else null,
            "corner_scale" to t.cornerScale.toDouble(),
            "font_name" to (t.googleFont ?: t.fontName),
            "bubble_out" to PluginTheme.outgoingBubble?.let { hex(it.toArgb()) },
            "bubble_in" to PluginTheme.incomingBubble?.let { hex(it.toArgb()) },
        )
    }

    /** Запоминает тему до первого изменения плагином, чтобы вернуть её при выключении плагина или theme_reset. */
    private fun takeThemeBackup(pid: String) {
        synchronized(registryLock) {
            val cur = themeBackup
            if (cur?.owner == pid) return
            if (cur != null) restoreThemeLocked()
            val wp = WallpaperStore.get(context)
            val photo = wp.photoFile.takeIf { it.isFile }?.let { src ->
                File(context.cacheDir, "plugin_wallpaper_backup.jpg").also { src.copyTo(it, overwrite = true) }
            }
            themeBackup = ThemeBackup(pid, settings.theme.value, wp.config.value, photo, PluginTheme.outgoingBubble, PluginTheme.incomingBubble)
        }
    }

    private fun restoreTheme(pid: String?) {
        synchronized(registryLock) {
            val b = themeBackup ?: return
            if (pid != null && b.owner != pid) return
            restoreThemeLocked()
        }
    }

    private fun restoreThemeLocked() {
        val b = themeBackup ?: return
        themeBackup = null
        val t = b.theme
        settings.setThemeMode(t.mode)
        settings.setDynamicColor(t.dynamic)
        if (t.customAccent != 0) settings.setCustomAccent(t.customAccent) else settings.setAccent(t.accent)
        settings.setCornerScale(t.cornerScale)
        when {
            t.fontPath != null -> settings.setCustomFont(t.fontPath, t.fontName)
            t.googleFont != null -> settings.setGoogleFont(t.googleFont)
            else -> settings.setCustomFont(null, null)
        }
        val wp = WallpaperStore.get(context)
        b.photo?.let { runCatching { it.copyTo(wp.photoFile, overwrite = true) } }
        wp.update { b.wallpaper }
        PluginTheme.outgoingBubble = b.outgoing
        PluginTheme.incomingBubble = b.incoming
    }

    private fun setTheme(pid: String, a: JSONObject): Boolean {
        takeThemeBackup(pid)
        if (a.has("mode")) {
            val mode = when (a.getString("mode").lowercase()) {
                "system" -> ThemeMode.System
                "light" -> ThemeMode.Light
                "dark" -> ThemeMode.Dark
                else -> throw IllegalArgumentException("mode: system | light | dark")
            }
            settings.setThemeMode(mode)
        }
        if (a.has("dynamic")) settings.setDynamicColor(a.getBoolean("dynamic"))
        if (a.has("accent")) {
            settings.setDynamicColor(false)
            settings.setCustomAccent(PluginTheme.parseColor(a.getString("accent")))
        }
        if (a.has("corner_scale")) settings.setCornerScale(a.getDouble("corner_scale").toFloat())
        if (a.has("bubble_out")) PluginTheme.outgoingBubble = a.optString("bubble_out").takeIf { it.isNotEmpty() }
            ?.let { androidx.compose.ui.graphics.Color(PluginTheme.parseColor(it)) }
        if (a.has("bubble_in")) PluginTheme.incomingBubble = a.optString("bubble_in").takeIf { it.isNotEmpty() }
            ?.let { androidx.compose.ui.graphics.Color(PluginTheme.parseColor(it)) }
        return true
    }

    /** {path} — .ttf/.otf внутри data_dir, {google} — имя шрифта Google Fonts, {reset:true} — системный шрифт. */
    private fun setFont(pid: String, a: JSONObject): Boolean {
        takeThemeBackup(pid)
        when {
            a.optBoolean("reset", false) -> settings.setCustomFont(null, null)
            a.has("google") -> settings.setGoogleFont(a.getString("google"))
            else -> {
                val src = PluginPaths.inside(PluginPaths.dataDir(context, pid), a.getString("path"))
                val ext = src.extension.lowercase()
                require(ext == "ttf" || ext == "otf") { tr("Шрифт: .ttf или .otf") }
                require(src.length() <= 16L * 1024 * 1024) { tr("Шрифт слишком большой") }
                val copy = File(context.filesDir, "plugin_font_${PluginPaths.safe(pid)}.$ext")
                src.copyTo(copy, overwrite = true)
                settings.setCustomFont(copy.absolutePath, src.name)
            }
        }
        return true
    }

    /** type: none | color | gradient | pattern | photo. */
    private suspend fun setWallpaper(pid: String, a: JSONObject): Boolean {
        takeThemeBackup(pid)
        val store = WallpaperStore.get(context)
        fun colors(): List<Int> {
            val arr = a.optJSONArray("colors") ?: JSONArray().put(a.getString("color"))
            require(arr.length() in 1..5) { tr("Цветов: от 1 до 5") }
            return List(arr.length()) { PluginTheme.parseColor(arr.getString(it)) }
        }
        when (val type = a.getString("type").lowercase()) {
            "none" -> store.update { it.copy(kind = WallpaperKind.None) }
            "color", "gradient" -> {
                val cols = colors()
                val gt = a.optString("gradient_type", "linear").lowercase()
                val gradientType = GradientType.entries.firstOrNull { it.name.lowercase() == gt } ?: GradientType.Linear
                store.update {
                    it.copy(
                        kind = WallpaperKind.Preset, presetId = CustomPresetId, customColors = cols,
                        gradientType = gradientType, gradientAngle = a.optDouble("angle", it.gradientAngle.toDouble()).toFloat(),
                    )
                }
            }
            "pattern" -> {
                val name = a.optString("pattern", "doodle").lowercase()
                val pattern = WallpaperPattern.entries.firstOrNull { it.name.lowercase() == name } ?: error("pattern: " + WallpaperPattern.entries.joinToString { it.name.lowercase() })
                val cols = if (a.has("colors") || a.has("color")) colors() else null
                store.update {
                    it.copy(
                        kind = WallpaperKind.Pattern, pattern = pattern,
                        patternIntensity = a.optDouble("intensity", it.patternIntensity.toDouble()).toFloat().coerceIn(0f, 1f),
                        presetId = if (cols != null) CustomPresetId else it.presetId,
                        customColors = cols ?: it.customColors,
                    )
                }
            }
            "photo" -> {
                val file = PluginPaths.inside(PluginPaths.dataDir(context, pid), a.getString("path"))
                store.setPhoto(android.net.Uri.fromFile(file))
                store.update {
                    it.copy(
                        kind = WallpaperKind.Photo,
                        photoDim = a.optDouble("dim", it.photoDim.toDouble()).toFloat().coerceIn(0f, 1f),
                        photoBlur = a.optDouble("blur", it.photoBlur.toDouble()).toFloat().coerceIn(0f, 24f),
                    )
                }
            }
            else -> throw IllegalArgumentException("type: none | color | gradient | pattern | photo ($type)")
        }
        return true
    }

    /** Имя/фамилия/«О себе» своего профиля. Хвост Yougram в bio сохраняется, как при правке из приложения. */
    private suspend fun setProfile(a: JSONObject): Boolean {
        require(a.has("first_name") || a.has("last_name") || a.has("bio")) { tr("Нечего менять") }
        val td = telegram.client
        val me = td.getMe().getOrThrow()
        if (a.has("first_name") || a.has("last_name")) {
            val first = a.optString("first_name", me.firstName).trim()
            require(first.isNotEmpty() && first.length <= 64) { tr("Имя: 1–64 символа") }
            td.setName(firstName = first, lastName = a.optString("last_name", me.lastName).trim().take(64)).getOrThrow()
        }
        if (a.has("bio")) {
            val old = td.getUserFullInfo(userId = me.id).getOrThrow().bio?.text.orEmpty()
            td.setBio(bio = a.getString("bio").trim() + YougramBadge.tail(old)).getOrThrow()
        }
        return true
    }

    private fun showDialog(pid: String, a: JSONObject): Boolean {
        val id = a.getString("id")
        require(ACTION_ID.matches(id)) { tr("Недопустимый id окна") }
        val fieldsArr = a.optJSONArray("fields") ?: JSONArray()
        require(fieldsArr.length() <= MAX_DIALOG_FIELDS) { tr("Слишком много полей") }
        val fields = List(fieldsArr.length()) { i ->
            val f = fieldsArr.getJSONObject(i)
            val type = f.getString("type")
            require(type in FIELD_TYPES) { "type: ${FIELD_TYPES.joinToString()}" }
            val key = f.optString("key", "")
            if (type != "label" && type != "divider") require(FIELD_KEY.matches(key)) { tr("Ключ поля: a-z, 0-9, _ (до 40 символов)") }
            val opts = f.optJSONArray("options")
            PluginDialogField(
                key = key, type = type,
                title = f.optString("title", "").take(120),
                subtitle = f.optString("subtitle", "").take(160),
                default = if (f.has("default")) f.get("default").toString().take(2000) else "",
                options = if (opts == null) emptyList() else List(opts.length().coerceAtMost(30)) {
                    opts.getJSONObject(it).let { o -> PluginSettingOption(o.getString("value"), o.getString("title").take(80)) }
                },
                min = f.optDouble("min", 0.0), max = f.optDouble("max", 100.0), multiline = f.optBoolean("multiline", false),
            )
        }
        val btnArr = a.optJSONArray("buttons")
        val buttons = if (btnArr == null) listOf(PluginDialogButton("ok", "OK", primary = true)) else {
            require(btnArr.length() in 1..4) { tr("Кнопок: от 1 до 4") }
            List(btnArr.length()) { i ->
                val b = btnArr.getJSONObject(i)
                val bid = b.getString("id")
                require(ACTION_ID.matches(bid)) { tr("Недопустимый id кнопки") }
                PluginDialogButton(bid, b.getString("title").take(40), b.optBoolean("primary", false), b.optBoolean("danger", false))
            }
        }
        val dialog = PluginDialog(
            pluginId = pid, id = id,
            title = a.optString("title", "").take(120),
            message = a.optString("message", "").take(2000),
            sheet = a.optBoolean("sheet", false),
            cancelable = a.optBoolean("cancelable", true),
            fields = fields, buttons = buttons,
        )
        synchronized(registryLock) {
            val current = _dialogs.value
            check(current.count { it.pluginId == pid && it.id != id } < MAX_DIALOGS) { tr("Слишком много окон") }
            _dialogs.value = current.filterNot { it.pluginId == pid && it.id == id } + dialog
        }
        return true
    }

    /** UI вызывает это, когда пользователь нажал кнопку окна: плагин получает dialog_result {id, button, values}. */
    fun finishDialog(d: PluginDialog, buttonId: String, raw: Map<String, String>) {
        _dialogs.update { list -> list.filterNot { it.pluginId == d.pluginId && it.id == d.id } }
        val values = linkedMapOf<String, Any?>()
        d.fields.forEach { f ->
            if (f.key.isEmpty()) return@forEach
            val v = raw[f.key].orEmpty()
            values[f.key] = when (f.type) {
                "switch" -> v == "true"
                "number", "slider" -> v.toDoubleOrNull()
                else -> v
            }
        }
        manager.emitTo(d.pluginId, "dialog_result", linkedMapOf<String, Any?>("id" to d.id, "button" to buttonId, "values" to values))
    }

    /** Окно закрыто без выбора (свайп, тап снаружи, «Назад»): событие dialog_dismissed {id}. */
    fun dismissDialog(d: PluginDialog) {
        _dialogs.update { list -> list.filterNot { it.pluginId == d.pluginId && it.id == d.id } }
        manager.emitTo(d.pluginId, "dialog_dismissed", linkedMapOf<String, Any?>("id" to d.id))
    }

    private fun manifestOf(pid: String): PluginManifest =
        manager.manifestOf(pid) ?: error(tr("Плагин не найден"))

    private fun appInfo(pid: String): Map<String, Any?> = linkedMapOf(
        "api" to PluginApiVersion.CURRENT,
        "api_major" to PluginApiVersion.MAJOR,
        "api_minor" to PluginApiVersion.MINOR,
        "app_version" to runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty(),
        "sdk" to Build.VERSION.SDK_INT,
        "abi" to Build.SUPPORTED_ABIS.first(),
        "plugin_id" to pid,
        "data_dir" to PluginPaths.dataDir(context, pid).absolutePath,
        "language" to Locale.getDefault().toLanguageTag(),
        "permissions" to manager.permissionsOf(pid),
        "methods" to PluginMethods.REQUIRED.keys.sorted(),
    )

    /** Only reviewed TDLib methods may pass through the raw bridge. */
    private suspend fun tdCall(pid: String, a: JSONObject): Any? {
        val name = a.getString("method")
        val kind = TdBridge.kindOf(name)
        require(kind != TdBridge.Kind.BLOCKED) { tr("Метод {0} недоступен плагинам", name) }
        val need = TdBridge.permission(kind)
        if (need !in manager.permissionsOf(pid)) error(tr("Нет разрешения {0}", need))
        if (kind != TdBridge.Kind.READ) {
            check(limiter.tryAcquire(pid)) {
                tr("Слишком часто: не больше {0} вызовов за {1} с", THROTTLE_CALLS, THROTTLE_WINDOW_MS / 1000)
            }
        }
        val params = a.optJSONObject("params") ?: JSONObject()
        for (key in listOf("chatId", "chat_id")) {
            if (params.has(key)) require(chats.ordinary(params.getLong(key))) { tr("Чат недоступен плагинам") }
        }
        return TdBridge.call(telegram.client, name, params)
    }

    private fun normalizeCommand(raw: String) = raw.lowercase().removePrefix("/")

    private fun registerCommand(pid: String, a: JSONObject): Boolean {
        val name = normalizeCommand(a.getString("name"))
        require(COMMAND_NAME.matches(name)) { tr("Имя команды: a-z, 0-9, _ (до 32 символов)") }
        val aliases = stringsOf(a.optJSONArray("aliases")).map { normalizeCommand(it) }.distinct().filter { it != name }
        require(aliases.size <= 8) { tr("Не больше 8 алиасов") }
        aliases.forEach { require(COMMAND_NAME.matches(it)) { tr("Недопустимый алиас: {0}", it) } }
        val taken = listOf(name) + aliases
        val command = PluginCommand(
            pluginId = pid,
            name = name,
            description = a.optString("description", "").take(200),
            usage = a.optString("usage", "").take(200),
            aliases = aliases,
        )
        synchronized(registryLock) {
            val current = _commands.value
            current.firstOrNull { it.pluginId != pid && (it.name in taken || it.aliases.any { alias -> alias in taken }) }
                ?.let { error(tr("Команда уже занята плагином {0}", it.pluginId)) }
            val own = current.filter { it.pluginId == pid && it.name != name }
            check(own.size < MAX_COMMANDS) { tr("Слишком много команд") }
            _commands.value = current.filterNot { it.pluginId == pid && it.name == name } + command
        }
        return true
    }

    private fun registerAction(pid: String, a: JSONObject): Boolean {
        val id = a.getString("id")
        require(ACTION_ID.matches(id)) { tr("Недопустимый id действия") }
        val title = a.getString("title").trim()
        require(title.isNotEmpty() && title.length <= 60) { tr("Название действия: 1–60 символов") }
        val where = a.optString("where", "message_menu")
        require(where in ACTION_PLACES) { "where: ${ACTION_PLACES.joinToString()}" }
        val action = PluginAction(pid, id, title, where, a.optString("icon", "").take(64))
        synchronized(registryLock) {
            val current = _actions.value
            check(current.count { it.pluginId == pid && it.id != id } < MAX_ACTIONS) { tr("Слишком много действий") }
            _actions.value = current.filterNot { it.pluginId == pid && it.id == id } + action
        }
        return true
    }

    private fun parseUi(pid: String, a: JSONObject, base: PluginUiItem?): PluginUiItem {
        val id = a.getString("id")
        require(ACTION_ID.matches(id)) { tr("Недопустимый id элемента") }
        val slot = a.optString("slot", base?.slot ?: "")
        require(slot in PluginUi.SLOTS) { "slot: ${PluginUi.SLOTS.joinToString()}" }
        val kind = a.optString("kind", base?.kind ?: "button")
        require(kind in PluginUi.KINDS) { "kind: ${PluginUi.KINDS.joinToString()}" }
        val title = a.optString("title", base?.title ?: "").trim()
        require(title.length <= 60) { tr("Название элемента: до 60 символов") }
        require(title.isNotEmpty() || kind == "icon_button") { tr("Название элемента: 1–60 символов") }
        return PluginUiItem(
            pluginId = pid,
            id = id,
            slot = slot,
            kind = kind,
            title = title,
            subtitle = a.optString("subtitle", base?.subtitle ?: "").take(120),
            icon = a.optString("icon", base?.icon ?: "").take(64),
            checked = a.optBoolean("checked", base?.checked ?: false),
            visible = a.optBoolean("visible", base?.visible ?: true),
            enabled = a.optBoolean("enabled", base?.enabled ?: true),
            order = a.optInt("order", base?.order ?: 0),
        )
    }

    private fun registerUi(pid: String, a: JSONObject): Boolean {
        val item = parseUi(pid, a, null)
        synchronized(registryLock) {
            val current = _uiItems.value
            check(current.count { it.pluginId == pid && it.id != item.id } < MAX_UI_ITEMS) { tr("Слишком много элементов интерфейса") }
            _uiItems.value = current.filterNot { it.pluginId == pid && it.id == item.id } + item
        }
        return true
    }

    /** Меняет только переданные поля уже зарегистрированного элемента (текст, значок, галочку, видимость). */
    private fun updateUi(pid: String, a: JSONObject): Boolean {
        val id = a.getString("id")
        synchronized(registryLock) {
            val base = _uiItems.value.firstOrNull { it.pluginId == pid && it.id == id } ?: error(tr("Элемент не найден"))
            val item = parseUi(pid, a, base)
            _uiItems.value = _uiItems.value.map { if (it.pluginId == pid && it.id == id) item else it }
        }
        return true
    }

    /**
     * API 2.4 (hide_ui / show_ui). Скрывает встроенный элемент приложения. [a] = {"target": "..."} или {"targets": ["...", ...]}.
     * Скрытие снимается show_ui, а также при выключении, удалении или перезагрузке плагина.
     */
    private fun hideUi(pid: String, a: JSONObject): Boolean {
        val targets = targetsOf(a)
        synchronized(registryLock) {
            val current = _hides.value
            val mine = current.filter { it.pluginId == pid }.map { it.target }.toSet()
            check((mine + targets).size <= MAX_HIDES) { tr("Слишком много скрытых элементов") }
            _hides.value = current + targets.filter { it !in mine }.map { PluginHide(pid, it) }
        }
        return true
    }

    private fun showUi(pid: String, a: JSONObject): Boolean {
        val all = a.optBoolean("all", false)
        val targets = if (all) emptySet() else targetsOf(a)
        synchronized(registryLock) {
            _hides.update { list -> list.filterNot { it.pluginId == pid && (all || it.target in targets) } }
        }
        return true
    }

    private fun targetsOf(a: JSONObject): Set<String> {
        val raw = LinkedHashSet<String>()
        a.optString("target", "").takeIf { it.isNotEmpty() }?.let { raw.add(it) }
        stringsOf(a.optJSONArray("targets")).forEach { raw.add(it) }
        require(raw.isNotEmpty()) { tr("Не указан target") }
        raw.forEach { t ->
            require(t !in PluginUi.PROTECTED) { tr("Этот элемент нельзя скрыть: {0}", t) }
            require(t in PluginUi.TARGETS) { "target: ${PluginUi.TARGETS.sorted().joinToString()}" }
        }
        return raw
    }

    /** UI вызывает это, когда пользователь нажал элемент плагина или переключил его. */
    fun invokeUi(item: PluginUiItem, value: Boolean? = null, chatId: Long = 0L, messageId: Long = 0L) {
        val payload = linkedMapOf<String, Any?>(
            "id" to item.id,
            "slot" to item.slot,
            "chat_id" to chatId,
            "message_id" to messageId,
        )
        if (value != null) payload["value"] = value
        manager.emitTo(item.pluginId, "ui_event", payload)
    }

    /** Если текст — команда (или алиас) зарегистрированного плагина, возвращает (команда, аргументы). */
    fun matchCommand(text: String): Pair<PluginCommand, String>? {
        if (!text.startsWith("/")) return null
        val name = text.substring(1).substringBefore(' ').substringBefore('@').lowercase()
        val cmd = _commands.value.firstOrNull { it.name == name || name in it.aliases } ?: return null
        return Pair(cmd, text.substringAfter(' ', "").trim())
    }

    /** UI вызывает это, когда пользователь нажал пункт плагина (например, в меню сообщения). */
    fun invokeAction(action: PluginAction, chatId: Long, messageId: Long) {
        manager.emitTo(
            action.pluginId,
            "action",
            linkedMapOf<String, Any?>("id" to action.id, "chat_id" to chatId, "message_id" to messageId),
        )
    }

    /** Плагин выключен/удалён/перезагружается: чистим всё, что он зарегистрировал. */
    fun onPluginStopped(pluginId: String) {
        uploads.entries.removeIf { it.value.pid == pluginId }
        val prefix = "$pluginId:"
        timers.keys.filter { it.startsWith(prefix) }.forEach { timers.remove(it)?.cancel() }
        requests.keys.filter { it.startsWith(prefix) }.forEach { requests.remove(it)?.cancel() }
        limiter.reset(pluginId)
        animations.keys.filter { it.startsWith(prefix) }.forEach { animations.remove(it)?.cancel() }
        _dialogs.update { list -> list.filter { it.pluginId != pluginId } }
        restoreTheme(pluginId)
        synchronized(registryLock) {
            _commands.update { list -> list.filter { it.pluginId != pluginId } }
            _actions.update { list -> list.filter { it.pluginId != pluginId } }
            _uiItems.update { list -> list.filter { it.pluginId != pluginId } }
            _hides.update { list -> list.filter { it.pluginId != pluginId } }
        }
    }

    /** Плагин удалён: стираем его хранилище и файлы. Настройки чистит менеджер. */
    fun wipeData(pluginId: String) {
        context.deleteSharedPreferences(PluginPaths.storageName(pluginId))
        PluginPaths.dataDir(context, pluginId).deleteRecursively()
    }

    fun stopAll() {
        timers.values.forEach { it.cancel() }
        timers.clear()
        requests.values.forEach { it.cancel() }
        requests.clear()
        limiter.clear()
        animations.values.forEach { it.cancel() }
        animations.clear()
        _dialogs.value = emptyList()
        restoreTheme(null)
        synchronized(registryLock) {
            _commands.value = emptyList()
            _actions.value = emptyList()
            _uiItems.value = emptyList()
            _hides.value = emptyList()
        }
    }

    private fun startTimer(pid: String, id: String, intervalMs: Long, repeat: Boolean) {
        val prefix = "$pid:"
        val key = prefix + id
        timers.remove(key)?.cancel()
        check(timers.keys.count { it.startsWith(prefix) } < MAX_TIMERS) { tr("Слишком много таймеров") }
        val every = if (intervalMs < 1_000L) 1_000L else intervalMs
        timers[key] = scope.launch {
            do {
                delay(every)
                manager.emitTo(pid, "timer", linkedMapOf<String, Any?>("id" to id))
            } while (repeat)
            timers.remove(key)
        }
    }

    /** Запрос в фоне: сразу возвращает request_id, итог приходит плагину событием http_response. */
    private fun startAsyncRequest(pid: String, a: JSONObject): Map<String, Any?> {
        val prefix = "$pid:"
        check(requests.keys.count { it.startsWith(prefix) } < MAX_ASYNC_REQUESTS) { tr("Слишком много запросов одновременно") }
        val id = a.optString("request_id", "").ifEmpty { UUID.randomUUID().toString() }
        val key = prefix + id
        check(!requests.containsKey(key)) { tr("request_id уже используется") }
        val job = scope.launch(Dispatchers.IO, start = CoroutineStart.LAZY) {
            val payload = linkedMapOf<String, Any?>("request_id" to id)
            try {
                payload["ok"] = true
                payload.putAll(PluginHttp.request(a, ASYNC_HTTP_TIMEOUT_MS))
            } catch (c: CancellationException) {
                throw c
            } catch (t: Throwable) {
                payload.clear()
                payload["request_id"] = id
                payload["ok"] = false
                payload["error"] = t.message ?: t.toString()
            }
            requests.remove(key)
            if (isActive) manager.emitTo(pid, "http_response", payload)
        }
        requests[key] = job
        job.start()
        return linkedMapOf("request_id" to id)
    }

    private fun storage(pid: String) =
        context.getSharedPreferences(PluginPaths.storageName(pid), Context.MODE_PRIVATE)

    private fun storageSet(pid: String, key: String, value: String): Boolean {
        require(key.isNotEmpty() && key.length <= 128) { tr("Ключ: 1–128 символов") }
        require(value.length <= MAX_STORAGE_VALUE) { tr("Значение слишком большое") }
        val prefs = storage(pid)
        if (!prefs.contains(key)) check(prefs.all.size < MAX_STORAGE_KEYS) { tr("Слишком много ключей") }
        prefs.edit().putString(key, value).apply()
        return true
    }
}
