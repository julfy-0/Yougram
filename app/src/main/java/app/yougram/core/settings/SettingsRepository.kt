package app.yougram.core.settings

import android.content.Context
import app.yougram.core.ui.MotionBlurIntensity
import app.yougram.core.ui.OwnContactMask
import app.yougram.feature.badge.data.YougramBanner
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONArray
import org.json.JSONObject

/**
 * Алгоритм размытия фона под панелями. Всё, кроме [Gaussian], считается AGSL-шейдерами
 * и требует Android 13+; на Android 12 любой тип работает как [Gaussian].
 */
enum class BlurType(val key: String, val title: String, val hint: String) {
    Gaussian("gaussian", "Гаусс", "Мягкое естественное размытие, системная реализация"),
    Kawase("kawase", "Kawase", "Несколько быстрых проходов по 5 выборкам с растущим смещением, хорош для мобильных GPU");

    companion object {
        /** Тип по умолчанию. */
        val DEFAULT = Gaussian

        fun fromKey(key: String?): BlurType = entries.firstOrNull { it.key == key } ?: DEFAULT
    }
}

/** Настройки «стеклянных» панелей. */
data class GlassSettings(
    /** Радиус размытия фона под панелями, dp. 0 — без размытия. */
    val blurRadius: Float = DEFAULT_BLUR,
    /** Плотность затемнения/подкраски панели: 0 — полностью прозрачная, 1 — сплошная. */
    val opacity: Float = DEFAULT_OPACITY,
    /** Алгоритм размытия. */
    val blurType: BlurType = BlurType.DEFAULT,
    /** Жидкое стекло вместо размытия (Android 13+). */
    val liquid: Boolean = false,
    /** Размытие фона внутри жидкого стекла, dp. 0 — чистое преломление без размытия. */
    val liquidBlur: Float = DEFAULT_LIQUID_BLUR,
    /** Прогрессивное размытие под нижним системным баром, dp (σ у самого края). 0 — выключено. */
    val bottomBarBlur: Float = DEFAULT_BOTTOM_BAR_BLUR,
) {
    override fun toString(): String = "[redacted]"

    companion object {
        const val DEFAULT_LIQUID_BLUR = 3f
        const val DEFAULT_BOTTOM_BAR_BLUR = 18f
        const val MAX_BOTTOM_BAR_BLUR = 40f
        const val MAX_LIQUID_BLUR = 30f
        const val DEFAULT_BLUR = 24f
        const val DEFAULT_OPACITY = 0.45f
        const val MAX_BLUR = 60f
    }
}

enum class ThemeMode { System, Light, Dark }

/** Настройки темы: режим, системные цвета (Material You) или свой акцентный цвет. */
data class ThemeSettings(
    val mode: ThemeMode = ThemeMode.Dark,
    val dynamic: Boolean = true,
    /** Индекс в списке акцентов; используется, когда [dynamic] выключен. */
    val accent: Int = 0,
    /** Свой акцентный цвет (ARGB); 0 — не задан, используется [accent] из списка. */
    val customAccent: Int = 0,
    /** Путь к своему шрифту (копия в хранилище приложения); null — системный шрифт. */
    val fontPath: String? = null,
    /** Имя файла шрифта для показа в настройках. */
    val fontName: String? = null,
    /** Название шрифта из Google Fonts; null — не выбран. Исключает [fontPath]. */
    val googleFont: String? = null,
    /** Сдвиг жирности шрифта относительно стандартной (−200…+200). */
    val fontWeightShift: Int = 0,
    /** Курсив для всего текста. */
    val fontItalic: Boolean = false,
    /** Множитель скругления углов интерфейса (0…1.5), 1 — как раньше. */
    val cornerScale: Float = 1f,
    /** Скругление шрифта 0…100 (ось ROND у вариативных шрифтов, например Google Sans Flex). */
    val fontRoundness: Int = 0,
    /** Отдельные шрифты элементов экрана; отсутствующий ключ — как у всего приложения. */
    val roleFonts: Map<app.yougram.core.ui.theme.FontRole, app.yougram.core.ui.theme.RoleFont> = emptyMap(),
) {
    override fun toString(): String = "[redacted]"
}

/** Локальные настройки уведомлений (применятся, когда появятся push-уведомления). */
data class NotificationPrefs(
    val privateChats: Boolean = true,
    val groups: Boolean = true,
    val channels: Boolean = true,
    val stories: Boolean = true,
    val reactions: Boolean = true,
    val callVibration: Int = 0,
    val ringtone: Int = 0,
    val showCounter: Boolean = true,
    val countMuted: Boolean = false,
    val countMessages: Boolean = true,
    val preview: Boolean = true,
    val sound: Boolean = true,
    val vibration: Boolean = true,
    val chatSound: Boolean = true,
    val popups: Boolean = true,
    val contactJoined: Boolean = false,
    val pinnedMessages: Boolean = true,
    val restartOnClose: Boolean = true,
    val backgroundConnection: Boolean = true,
    val repeatMinutes: Int = 60,
)

enum class SwipeAction(val label: String) {
    Delete("Удалить"),
    /** Порядок значений хранится в настройках. */
    ChangeFolder("Сменить папку"),
    Pin("Закрепить"),
    Archive("В архив"),
    Mute("Без звука"),
    Off("Отключено"),
}

enum class MicrophoneSource(val label: String) {
    Builtin("Встроенный"),
    External("Внешний"),
}

enum class DistanceUnit(val label: String) {
    Auto("Автоматически"),
    Kilometers("Километры"),
    Miles("Мили"),
}

enum class VideoCameraChoice(val label: String) {
    Main("Основная"),
    Back("Задняя"),
}

/** Настройки камеры для видеосообщений. */
data class CameraPrefs(
    /** Мастер-переключатель расширенных настроек. */
    val advanced: Boolean = true,
    val videoCamera: VideoCameraChoice = VideoCameraChoice.Main,
    val rememberLast: Boolean = true,
    val zoomSlider: Boolean = true,
    /** true — приближение не сбрасывается, когда отпускаешь слайдер. */
    val staticZoom: Boolean = false,
    /** Последняя использованная камера: true — фронтальная. */
    val lastFront: Boolean = true,
)

/** Настройки чатов. */
data class ChatPrefs(
    /** Размер текста сообщений, sp. */
    val textSize: Int = 16,
    /** Внешний радиус углов пузырей, dp. */
    val bubbleRadius: Int = 20,
    /** Индекс цвета имени в палитре экрана настроек чатов. */
    val nameColor: Int = 3,
    /** 0 — обоев нет; иначе метка версии файла обоев. */
    val wallpaper: Long = 0L,
    /** 2 или 3 строки в строке списка чатов. */
    val listLines: Int = 2,
    /** true — полоса историй над списком чатов скрыта. */
    val hideStories: Boolean = false,
    /** true — новое входящее сообщение прокручивает чат вниз, если вы у самого низа. */
    val autoScrollNew: Boolean = false,
    val swipeAction: SwipeAction = SwipeAction.Delete,
    val nightAuto: Boolean = false,
    val inAppBrowser: Boolean = true,
    val mediaTapFlip: Boolean = true,
    val raiseToListen: Boolean = true,
    val raiseToSpeak: Boolean = false,
    val pauseMusicOnRecord: Boolean = true,
    val pauseMusicOnMedia: Boolean = true,
    val microphone: MicrophoneSource = MicrophoneSource.Builtin,
    val directShare: Boolean = true,
    val showSensitive: Boolean = true,
    val enterToSend: Boolean = false,
    /** Тактильный отклик на жесты и действия. */
    val haptics: Boolean = true,
    /** Интенсивность тактильного отклика, %: 100 — системный отклик. */
    val hapticsIntensity: Int = 100,
    val distanceUnit: DistanceUnit = DistanceUnit.Auto,
    /** Непрозрачность блоков с сообщениями, %: 100 — сплошные. */
    val bubbleOpacity: Int = 100,
    /** Блоки с сообщениями размывают фон чата (обои) под собой. */
    val bubbleBlur: Boolean = false,
    /** Свой цвет пузырей своих сообщений, ARGB; 0 — цвет по умолчанию. */
    val ownBubbleColor: Long = 0L,
    /** Свой цвет пузырей чужих сообщений, ARGB; 0 — цвет по умолчанию. */
    val otherBubbleColor: Long = 0L,
    /** Масштаб всего интерфейса, %: 100 — как есть. */
    val uiScale: Int = 100,
    /** Реакция по двойному тапу на сообщение; пусто — выключено. */
    val doubleTapReaction: String = "❤️",
)

enum class MapPreview(val label: String) {
    None("Не использовать"),
    Telegram("Telegram"),
    Google("Google"),
    Yandex("Яндекс"),
}

/** Локальные настройки контактов и секретных чатов (на сервер не отправляются). */
data class PrivacyPrefs(
    val syncContacts: Boolean = false,
    val mapPreview: MapPreview = MapPreview.None,
    val linkPreview: Boolean = false,
    /** Скрывать свои номер и юзернейм в интерфейсе клиента. */
    val hideOwnContacts: Boolean = false,
    /** Скрывать свои номер и юзернейм, пока идёт запись/трансляция экрана. */
    val hideOwnContactsOnRecord: Boolean = true,
)

/** Данные и память: автозагрузка, сохранение в галерею, стриминг, экономия трафика в звонках, прокси. */
data class DataPrefs(
    val autoMobile: Boolean = true,
    val autoWifi: Boolean = true,
    val autoRoaming: Boolean = true,
    /** Порог предупреждения об занятой памяти приложения, байт; 0 — не предупреждать. */
    val storageWarnBytes: Long = 5L shl 30,
    /** Лимит памяти приложения, байт: при превышении ничего не скачивается автоматически; 0 — без лимита. */
    val autoDownloadCapBytes: Long = 10L shl 30,
    /** Размер кэша медиа аккаунта в байтах. Ноль отключает ограничение объёма. */
    val cacheLimitBytes: Long = 2L shl 30,
    /** Через сколько дней удалять неиспользуемые файлы. Ноль отключает срок. */
    val cacheTtlDays: Int = 0,
    /** Не хранить сообщения в базе TDLib (она сильно растёт). Применяется после перезапуска. */
    val lightDatabase: Boolean = false,
    val saveToGalleryPrivate: Boolean = false,
    val saveToGalleryGroups: Boolean = false,
    val saveToGalleryChannels: Boolean = false,
    val streamMedia: Boolean = true,
    val streamMkv: Boolean = false,
    val streamAll: Boolean = true,
    /** 0 — никогда, 1 — только в роуминге, 2 — всегда. */
    val callsDataSaving: Int = 1,
    val proxyServer: String = "",
    val proxyPort: String = "",
    val proxyUser: String = "",
    /** Пароль для SOCKS5/HTTP или секрет для MTProto. */
    val proxyPass: String = "",
    /** "socks5" | "http" | "mtproto". */
    val proxyType: String = "socks5",
) {
    override fun toString(): String = "[redacted]"
}

/** Сохранённый прокси-сервер. [pass] — пароль для SOCKS5/HTTP или секрет для MTProto. */
data class ProxyEntry(
    val id: String,
    /** "socks5" | "http" | "mtproto". */
    val type: String = "socks5",
    val server: String,
    val port: String,
    val user: String = "",
    val pass: String = "",
) {
    override fun toString(): String = "[redacted]"

    val title: String get() = "$server:$port"
    val typeLabel: String
        get() = when (type) {
            "mtproto" -> "MTProto"
            "http" -> "HTTP"
            else -> "SOCKS5"
        }
}

/** Режим призрака: не выдаём факт прочтения. */
data class GhostPrefs(
    val enabled: Boolean = false,
    /** Прочитать чат автоматически, когда пользователь сам отправляет сообщение. */
    val readOnAction: Boolean = true,
)

/** Режим шпиона: что сохранять локально. */
data class SpyPrefs(
    val saveDeleted: Boolean = false,
    val saveEdits: Boolean = false,
    val saveInBots: Boolean = false,
    val saveReadDate: Boolean = false,
    val saveLastOnline: Boolean = false,
    val saveAttachments: Boolean = false,
    /** Сохранять вложения из каналов (по умолчанию выключено — их слишком много). */
    val attachmentsChannels: Boolean = false,
    val folderName: String = DEFAULT_FOLDER,
    /** Индекс в [MAX_FOLDER_LABELS]; последний — без ограничения. */
    val maxFolderIndex: Int = MAX_FOLDER_LABELS.lastIndex,
) {
    /** Лимит размера папки в байтах или null — без ограничения. */
    val maxFolderBytes: Long? get() = MAX_FOLDER_BYTES.getOrNull(maxFolderIndex)?.takeIf { it > 0 }

    companion object {
        const val DEFAULT_FOLDER = "Saved Attachments"
        val MAX_FOLDER_LABELS = listOf("300 МБ", "1 ГБ", "2 ГБ", "5 ГБ", "16 ГБ", "∞")
        val MAX_FOLDER_BYTES = listOf(300L shl 20, 1L shl 30, 2L shl 30, 5L shl 30, 16L shl 30, 0L)
    }
}

/** Пользователь, чьи сообщения скрываются («теневой бан»). */
data class ShadowBanned(val userId: Long, val name: String)

/** Фильтры сообщений. */
data class FilterPrefs(
    val enabled: Boolean = false,
    /** Применять общие фильтры ([patterns]) в чатах. */
    val sharedInChats: Boolean = false,
    /** Скрывать сообщения пользователей из чёрного списка. */
    val hideBlocked: Boolean = false,
    val patterns: List<String> = emptyList(),
    val shadowBanned: List<ShadowBanned> = emptyList(),
)

/** Статус набора («печатает…»): только ЛС и/или выбранные люди в группах. */
data class TypingWatchPrefs(
    val enabled: Boolean = false,
    val inPrivate: Boolean = true,
    /** Выбранные люди в группах: "chatId:userId". */
    val watched: Set<String> = emptySet(),
) {
    fun watches(chatId: Long, userId: Long): Boolean = "$chatId:$userId" in watched
}

class SettingsRepository(private val context: Context) {

    private val prefs = context.getSharedPreferences("yougram_settings", Context.MODE_PRIVATE)

    private val _glass = MutableStateFlow(
        GlassSettings(
            blurRadius = prefs.getFloat(KEY_BLUR, GlassSettings.DEFAULT_BLUR),
            opacity = prefs.getFloat(KEY_OPACITY, GlassSettings.DEFAULT_OPACITY),
            blurType = BlurType.fromKey(prefs.getString(KEY_BLUR_TYPE, null)),
            liquid = prefs.getBoolean(KEY_GLASS_LIQUID, false),
            liquidBlur = prefs.getFloat(KEY_GLASS_LIQUID_BLUR, GlassSettings.DEFAULT_LIQUID_BLUR),
            bottomBarBlur = prefs.getFloat(KEY_GLASS_BOTTOM_BLUR, GlassSettings.DEFAULT_BOTTOM_BAR_BLUR),
        )
    )
    val glass: StateFlow<GlassSettings> = _glass.asStateFlow()

    fun setBlur(value: Float) {
        _glass.update { it.copy(blurRadius = value) }
        prefs.edit().putFloat(KEY_BLUR, value).apply()
    }

    fun setBlurType(type: BlurType) {
        _glass.update { it.copy(blurType = type) }
        prefs.edit().putString(KEY_BLUR_TYPE, type.key).apply()
    }

    fun setLiquid(value: Boolean) {
        _glass.update { it.copy(liquid = value) }
        prefs.edit().putBoolean(KEY_GLASS_LIQUID, value).apply()
    }

    fun setLiquidBlur(value: Float) {
        val v = value.coerceIn(0f, GlassSettings.MAX_LIQUID_BLUR)
        _glass.update { it.copy(liquidBlur = v) }
        prefs.edit().putFloat(KEY_GLASS_LIQUID_BLUR, v).apply()
    }

    fun setBottomBarBlur(value: Float) {
        val v = value.coerceIn(0f, GlassSettings.MAX_BOTTOM_BAR_BLUR)
        _glass.update { it.copy(bottomBarBlur = v) }
        prefs.edit().putFloat(KEY_GLASS_BOTTOM_BLUR, v).apply()
    }

    fun setOpacity(value: Float) {
        _glass.update { it.copy(opacity = value) }
        prefs.edit().putFloat(KEY_OPACITY, value).apply()
    }

    private val _theme = MutableStateFlow(
        ThemeSettings(
            mode = ThemeMode.entries.getOrElse(prefs.getInt(KEY_MODE, ThemeMode.Dark.ordinal)) { ThemeMode.Dark },
            dynamic = prefs.getBoolean(KEY_DYNAMIC, true),
            accent = prefs.getInt(KEY_ACCENT, 0),
            customAccent = prefs.getInt(KEY_CUSTOM_ACCENT, 0),
            fontPath = prefs.getString(KEY_FONT_PATH, null)?.takeIf { java.io.File(it).exists() },
            fontName = prefs.getString(KEY_FONT_NAME, null),
            googleFont = prefs.getString(KEY_GOOGLE_FONT, null)?.takeIf { it.isNotBlank() },
            fontWeightShift = prefs.getInt(KEY_FONT_WEIGHT_SHIFT, 0),
            fontItalic = prefs.getBoolean(KEY_FONT_ITALIC, false),
            cornerScale = prefs.getFloat(KEY_CORNER_SCALE, 1f),
            fontRoundness = prefs.getInt(KEY_FONT_ROUNDNESS, 0),
            roleFonts = parseRoleFonts(prefs.getString(KEY_ROLE_FONTS, null)),
        )
    )
    val theme: StateFlow<ThemeSettings> = _theme.asStateFlow()

    fun setThemeMode(mode: ThemeMode) {
        _theme.update { it.copy(mode = mode) }
        prefs.edit().putInt(KEY_MODE, mode.ordinal).apply()
    }

    fun setDynamicColor(enabled: Boolean) {
        _theme.update { it.copy(dynamic = enabled) }
        prefs.edit().putBoolean(KEY_DYNAMIC, enabled).apply()
    }

    /** Выбор готового акцента сбрасывает свой цвет. */
    fun setAccent(index: Int) {
        _theme.update { it.copy(accent = index, customAccent = 0) }
        prefs.edit().putInt(KEY_ACCENT, index).putInt(KEY_CUSTOM_ACCENT, 0).apply()
    }

    /** Свой акцентный цвет из палитры; [argb] — непрозрачный цвет. */
    fun setCustomAccent(argb: Int) {
        val value = argb or (0xFF shl 24)
        _theme.update { it.copy(customAccent = value) }
        prefs.edit().putInt(KEY_CUSTOM_ACCENT, value).apply()
    }

    /** Свой шрифт для всего приложения; [path] = null возвращает системный. */
    fun setCustomFont(path: String?, name: String?) {
        _theme.update {
            it.copy(
                fontPath = path,
                fontName = if (path == null) null else name,
                googleFont = if (path != null) null else it.googleFont,
            )
        }
        val editor = prefs.edit()
            .putString(KEY_FONT_PATH, path)
            .putString(KEY_FONT_NAME, if (path == null) null else name)
        if (path != null) editor.remove(KEY_GOOGLE_FONT)
        editor.apply()
    }

    /** Шрифт из Google Fonts для всего приложения; [name] = null снимает его. Выбор заменяет шрифт из файла. */
    fun setGoogleFont(name: String?) {
        val value = name?.trim()?.takeIf { it.isNotEmpty() }
        _theme.update {
            if (value == null) it.copy(googleFont = null)
            else it.copy(googleFont = value, fontPath = null, fontName = null)
        }
        val editor = prefs.edit()
        if (value == null) {
            editor.remove(KEY_GOOGLE_FONT)
        } else {
            editor.putString(KEY_GOOGLE_FONT, value).remove(KEY_FONT_PATH).remove(KEY_FONT_NAME)
        }
        editor.apply()
    }

    /** Шрифт отдельного элемента экрана; пустой [RoleFont] возвращает «как у приложения». */
    fun setRoleFont(role: app.yougram.core.ui.theme.FontRole, font: app.yougram.core.ui.theme.RoleFont) {
        _theme.update {
            val next = it.roleFonts.toMutableMap()
            if (font.isDefault) next.remove(role) else next[role] = font
            it.copy(roleFonts = next)
        }
        prefs.edit().putString(KEY_ROLE_FONTS, serializeRoleFonts(_theme.value.roleFonts)).apply()
    }

    private fun serializeRoleFonts(map: Map<app.yougram.core.ui.theme.FontRole, app.yougram.core.ui.theme.RoleFont>): String {
        val root = org.json.JSONObject()
        map.forEach { (role, f) ->
            root.put(role.key, org.json.JSONObject().apply {
                f.googleFont?.let { put("font", it) }
                f.weightShift?.let { put("weight", it) }
                f.italic?.let { put("italic", it) }
                f.roundness?.let { put("round", it) }
            })
        }
        return root.toString()
    }

    private fun parseRoleFonts(raw: String?): Map<app.yougram.core.ui.theme.FontRole, app.yougram.core.ui.theme.RoleFont> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val root = org.json.JSONObject(raw)
            app.yougram.core.ui.theme.FontRole.entries.mapNotNull { role ->
                val o = root.optJSONObject(role.key) ?: return@mapNotNull null
                val f = app.yougram.core.ui.theme.RoleFont(
                    googleFont = o.optString("font").takeIf { it.isNotBlank() },
                    weightShift = if (o.has("weight")) o.optInt("weight") else null,
                    italic = if (o.has("italic")) o.optBoolean("italic") else null,
                    roundness = if (o.has("round")) o.optInt("round") else null,
                )
                if (f.isDefault) null else role to f
            }.toMap()
        }.getOrDefault(emptyMap())
    }

    fun setFontWeightShift(shift: Int) {
        val v = shift.coerceIn(-200, 200)
        _theme.update { it.copy(fontWeightShift = v) }
        prefs.edit().putInt(KEY_FONT_WEIGHT_SHIFT, v).apply()
    }

    fun setFontRoundness(value: Int) {
        val v = value.coerceIn(0, 100)
        _theme.update { it.copy(fontRoundness = v) }
        prefs.edit().putInt(KEY_FONT_ROUNDNESS, v).apply()
    }

    fun setFontItalic(value: Boolean) {
        _theme.update { it.copy(fontItalic = value) }
        prefs.edit().putBoolean(KEY_FONT_ITALIC, value).apply()
    }

    fun setCornerScale(scale: Float) {
        val v = scale.coerceIn(0f, 1.5f)
        _theme.update { it.copy(cornerScale = v) }
        prefs.edit().putFloat(KEY_CORNER_SCALE, v).apply()
    }

    /** Раскладка вкладок главного экрана настроек (JSON, см. HomeLayout); null — по умолчанию. */
    private val _homeLayout = MutableStateFlow(prefs.getString(KEY_HOME_LAYOUT, null))
    val homeLayout: StateFlow<String?> = _homeLayout.asStateFlow()

    fun setHomeLayout(json: String?) {
        _homeLayout.value = json
        prefs.edit().putString(KEY_HOME_LAYOUT, json).apply()
    }

    /** Порядок вкладок нижней панели: имена MainTab через запятую; null — по умолчанию. */
    private val _navOrder = MutableStateFlow(prefs.getString(KEY_NAV_ORDER, null))
    val navOrder: StateFlow<String?> = _navOrder.asStateFlow()

    fun setNavOrder(value: String?) {
        _navOrder.value = value
        prefs.edit().putString(KEY_NAV_ORDER, value).apply()
    }

    /** Вид нижнего навбара: обычный или прилегающий. */
    private val _navBarStyle = MutableStateFlow(app.yougram.navbar.NavBarStyle.fromKey(prefs.getString(KEY_NAV_STYLE, null)))
    val navBarStyle: StateFlow<app.yougram.navbar.NavBarStyle> = _navBarStyle.asStateFlow()

    fun setNavBarStyle(style: app.yougram.navbar.NavBarStyle) {
        _navBarStyle.value = style
        prefs.edit().putString(KEY_NAV_STYLE, style.key).apply()
    }

    /** Кнопка «Создать» рядом с навбаром. */
    private val _showCreateButton = MutableStateFlow(prefs.getBoolean("show_create_button", true))
    val showCreateButton: StateFlow<Boolean> = _showCreateButton.asStateFlow()

    fun setShowCreateButton(value: Boolean) {
        _showCreateButton.value = value
        prefs.edit().putBoolean("show_create_button", value).apply()
    }

    fun resetGlass() {
        setBlur(GlassSettings.DEFAULT_BLUR)
        setOpacity(GlassSettings.DEFAULT_OPACITY)
        setBlurType(BlurType.DEFAULT)
        setLiquid(false)
        setLiquidBlur(GlassSettings.DEFAULT_LIQUID_BLUR)
        setBottomBarBlur(GlassSettings.DEFAULT_BOTTOM_BAR_BLUR)
    }

    // Уведомления.
    private fun loadNotifications() = NotificationPrefs(
        privateChats = prefs.getBoolean("n_private", true),
        groups = prefs.getBoolean("n_groups", true),
        channels = prefs.getBoolean("n_channels", true),
        stories = prefs.getBoolean("n_stories", true),
        reactions = prefs.getBoolean("n_reactions", true),
        callVibration = prefs.getInt("n_call_vibration", 0),
        ringtone = prefs.getInt("n_ringtone", 0),
        showCounter = prefs.getBoolean("n_show_counter", true),
        countMuted = prefs.getBoolean("n_count_muted", false),
        countMessages = prefs.getBoolean("n_count_messages", true),
        preview = prefs.getBoolean("n_preview", true),
        sound = prefs.getBoolean("n_sound", true),
        vibration = prefs.getBoolean("n_vibration", true),
        chatSound = prefs.getBoolean("n_chat_sound", true),
        popups = prefs.getBoolean("n_popups", true),
        contactJoined = prefs.getBoolean("n_contact_joined", false),
        pinnedMessages = prefs.getBoolean("n_pinned", true),
        restartOnClose = prefs.getBoolean("n_restart", true),
        backgroundConnection = prefs.getBoolean("n_background", true),
        repeatMinutes = prefs.getInt("n_repeat", 60),
    )

    private val _notifications = MutableStateFlow(loadNotifications())
    val notifications: StateFlow<NotificationPrefs> = _notifications.asStateFlow()

    fun updateNotifications(transform: (NotificationPrefs) -> NotificationPrefs) {
        val n = transform(_notifications.value)
        _notifications.value = n
        prefs.edit()
            .putBoolean("n_private", n.privateChats)
            .putBoolean("n_groups", n.groups)
            .putBoolean("n_channels", n.channels)
            .putBoolean("n_stories", n.stories)
            .putBoolean("n_reactions", n.reactions)
            .putInt("n_call_vibration", n.callVibration)
            .putInt("n_ringtone", n.ringtone)
            .putBoolean("n_show_counter", n.showCounter)
            .putBoolean("n_count_muted", n.countMuted)
            .putBoolean("n_count_messages", n.countMessages)
            .putBoolean("n_preview", n.preview)
            .putBoolean("n_sound", n.sound)
            .putBoolean("n_vibration", n.vibration)
            .putBoolean("n_chat_sound", n.chatSound)
            .putBoolean("n_popups", n.popups)
            .putBoolean("n_contact_joined", n.contactJoined)
            .putBoolean("n_pinned", n.pinnedMessages)
            .putBoolean("n_restart", n.restartOnClose)
            .putBoolean("n_background", n.backgroundConnection)
            .putInt("n_repeat", n.repeatMinutes)
            .apply()
    }

    fun resetNotifications() = updateNotifications { NotificationPrefs() }

    // Защита от «вылета при входе в чат»: перед открытием чата с размытием под сообщениями ставим метку
    // и снимаем её, когда чат благополучно отрисован. Если при запуске метка осталась — прошлый вход
    // закончился падением, и размытие под сообщениями выключается, чтобы приложение не падало снова.
    init {
        if (prefs.getBoolean(KEY_CHAT_GUARD, false)) {
            prefs.edit().putBoolean("c_bubble_blur", false).putBoolean(KEY_CHAT_GUARD, false).commit()
        }
    }

    /** Ставит метку синхронно: при падении процесса запись apply() могла бы не успеть на диск. */
    fun armChatGuard() {
        prefs.edit().putBoolean(KEY_CHAT_GUARD, true).commit()
    }

    fun disarmChatGuard() {
        if (prefs.getBoolean(KEY_CHAT_GUARD, false)) prefs.edit().putBoolean(KEY_CHAT_GUARD, false).apply()
    }

    // Настройки чатов.
    private val _chatPrefs = MutableStateFlow(
        ChatPrefs(
            textSize = prefs.getInt("c_text_size", 16).coerceIn(10, 40),
            bubbleRadius = prefs.getInt("c_bubble_radius", 20).coerceIn(0, 28),
            nameColor = prefs.getInt("c_name_color", 3),
            wallpaper = prefs.getLong("c_wallpaper", 0L),
            listLines = prefs.getInt("c_list_lines", 2),
            hideStories = prefs.getBoolean("c_hide_stories", false),
            autoScrollNew = prefs.getBoolean("c_auto_scroll_new", false),
            swipeAction = SwipeAction.entries.getOrElse(prefs.getInt("c_swipe", 0)) { SwipeAction.Delete },
            nightAuto = prefs.getBoolean("c_night_auto", false),
            inAppBrowser = prefs.getBoolean("c_in_app_browser", true),
            mediaTapFlip = prefs.getBoolean("c_media_tap_flip", true),
            raiseToListen = prefs.getBoolean("c_raise_listen", true),
            raiseToSpeak = prefs.getBoolean("c_raise_speak", false),
            pauseMusicOnRecord = prefs.getBoolean("c_pause_record", true),
            pauseMusicOnMedia = prefs.getBoolean("c_pause_media", true),
            microphone = MicrophoneSource.entries.getOrElse(prefs.getInt("c_mic", 0)) { MicrophoneSource.Builtin },
            directShare = prefs.getBoolean("c_direct_share", true),
            showSensitive = prefs.getBoolean("c_sensitive", true),
            enterToSend = prefs.getBoolean("c_enter_send", false),
            haptics = prefs.getBoolean("c_haptics", true),
            hapticsIntensity = prefs.getInt("c_haptics_intensity", 100).coerceIn(10, 100),
            distanceUnit = DistanceUnit.entries.getOrElse(prefs.getInt("c_distance", 0)) { DistanceUnit.Auto },
            bubbleOpacity = prefs.getInt("c_bubble_opacity", 100).coerceIn(20, 100),
            bubbleBlur = prefs.getBoolean("c_bubble_blur", false),
            ownBubbleColor = prefs.getLong("c_bubble_own_color", 0L),
            otherBubbleColor = prefs.getLong("c_bubble_other_color", 0L),
            uiScale = prefs.getInt("c_ui_scale", 100).coerceIn(70, 130),
            doubleTapReaction = prefs.getString("c_double_tap_reaction", "❤️") ?: "❤️",
        )
    )
    val chatPrefs: StateFlow<ChatPrefs> = _chatPrefs.asStateFlow()

    init {
        app.yougram.core.ui.Haptics.enabled = _chatPrefs.value.haptics
        app.yougram.core.ui.Haptics.intensity = _chatPrefs.value.hapticsIntensity
    }

    fun updateChatPrefs(transform: (ChatPrefs) -> ChatPrefs) {
        val c = transform(_chatPrefs.value)
        _chatPrefs.value = c
        app.yougram.core.ui.Haptics.enabled = c.haptics
        app.yougram.core.ui.Haptics.intensity = c.hapticsIntensity
        prefs.edit()
            .putInt("c_text_size", c.textSize)
            .putInt("c_bubble_radius", c.bubbleRadius)
            .putInt("c_name_color", c.nameColor)
            .putLong("c_wallpaper", c.wallpaper)
            .putInt("c_list_lines", c.listLines)
            .putBoolean("c_hide_stories", c.hideStories)
            .putBoolean("c_auto_scroll_new", c.autoScrollNew)
            .putInt("c_swipe", c.swipeAction.ordinal)
            .putBoolean("c_night_auto", c.nightAuto)
            .putBoolean("c_in_app_browser", c.inAppBrowser)
            .putBoolean("c_media_tap_flip", c.mediaTapFlip)
            .putBoolean("c_raise_listen", c.raiseToListen)
            .putBoolean("c_raise_speak", c.raiseToSpeak)
            .putBoolean("c_pause_record", c.pauseMusicOnRecord)
            .putBoolean("c_pause_media", c.pauseMusicOnMedia)
            .putInt("c_mic", c.microphone.ordinal)
            .putBoolean("c_direct_share", c.directShare)
            .putBoolean("c_sensitive", c.showSensitive)
            .putBoolean("c_enter_send", c.enterToSend)
            .putBoolean("c_haptics", c.haptics)
            .putInt("c_haptics_intensity", c.hapticsIntensity)
            .putInt("c_distance", c.distanceUnit.ordinal)
            .putInt("c_bubble_opacity", c.bubbleOpacity)
            .putBoolean("c_bubble_blur", c.bubbleBlur)
            .putLong("c_bubble_own_color", c.ownBubbleColor)
            .putLong("c_bubble_other_color", c.otherBubbleColor)
            .putInt("c_ui_scale", c.uiScale)
            .putString("c_double_tap_reaction", c.doubleTapReaction)
            .apply()
    }

    // Контакты и секретные чаты.
    private val _privacyPrefs = MutableStateFlow(
        PrivacyPrefs(
            syncContacts = prefs.getBoolean("p_sync_contacts", false),
            mapPreview = MapPreview.entries.getOrElse(prefs.getInt("p_map_preview", 0)) { MapPreview.None },
            linkPreview = prefs.getBoolean("p_link_preview", false),
            hideOwnContacts = prefs.getBoolean("p_hide_own", false),
            hideOwnContactsOnRecord = prefs.getBoolean("p_hide_own_rec", true),
        )
    )
    val privacyPrefs: StateFlow<PrivacyPrefs> = _privacyPrefs.asStateFlow()

    init {
        OwnContactMask.set(_privacyPrefs.value.hideOwnContacts, _privacyPrefs.value.hideOwnContactsOnRecord)
    }

    fun updatePrivacyPrefs(transform: (PrivacyPrefs) -> PrivacyPrefs) {
        val p = transform(_privacyPrefs.value)
        _privacyPrefs.value = p
        prefs.edit()
            .putBoolean("p_sync_contacts", p.syncContacts)
            .putInt("p_map_preview", p.mapPreview.ordinal)
            .putBoolean("p_link_preview", p.linkPreview)
            .putBoolean("p_hide_own", p.hideOwnContacts)
            .putBoolean("p_hide_own_rec", p.hideOwnContactsOnRecord)
            .apply()
        OwnContactMask.set(p.hideOwnContacts, p.hideOwnContactsOnRecord)
    }

    // Данные и память.
    private val _dataPrefs = MutableStateFlow(
        DataPrefs(
            autoMobile = prefs.getBoolean("d_auto_mobile", true),
            autoWifi = prefs.getBoolean("d_auto_wifi", true),
            autoRoaming = prefs.getBoolean("d_auto_roaming", true),
            storageWarnBytes = prefs.getLong("d_storage_warn", 5L shl 30),
            autoDownloadCapBytes = prefs.getLong("d_storage_cap", 10L shl 30),
            cacheLimitBytes = prefs.getLong("d_cache_limit", 2L shl 30),
            cacheTtlDays = prefs.getInt("d_cache_ttl", 0),
            lightDatabase = prefs.getBoolean("d_light_db", false),
            saveToGalleryPrivate = prefs.getBoolean("d_gallery_private", false),
            saveToGalleryGroups = prefs.getBoolean("d_gallery_groups", false),
            saveToGalleryChannels = prefs.getBoolean("d_gallery_channels", false),
            streamMedia = prefs.getBoolean("d_stream_media", true),
            streamMkv = prefs.getBoolean("d_stream_mkv", false),
            streamAll = prefs.getBoolean("d_stream_all", true),
            callsDataSaving = prefs.getInt("d_calls_saving", 1),
            proxyServer = prefs.getString("d_proxy_server", "").orEmpty(),
            proxyPort = prefs.getString("d_proxy_port", "").orEmpty(),
            proxyUser = prefs.getString("d_proxy_user", "").orEmpty(),
            proxyPass = prefs.getString("d_proxy_pass", "").orEmpty(),
            proxyType = prefs.getString("d_proxy_type", "socks5").orEmpty().ifBlank { "socks5" },
        )
    )
    val dataPrefs: StateFlow<DataPrefs> = _dataPrefs.asStateFlow()

    fun updateDataPrefs(transform: (DataPrefs) -> DataPrefs) {
        val d = transform(_dataPrefs.value)
        _dataPrefs.value = d
        prefs.edit()
            .putBoolean("d_auto_mobile", d.autoMobile)
            .putBoolean("d_auto_wifi", d.autoWifi)
            .putBoolean("d_auto_roaming", d.autoRoaming)
            .putLong("d_storage_warn", d.storageWarnBytes)
            .putLong("d_storage_cap", d.autoDownloadCapBytes)
            .putLong("d_cache_limit", d.cacheLimitBytes)
            .putInt("d_cache_ttl", d.cacheTtlDays)
            .putBoolean("d_light_db", d.lightDatabase)
            .putBoolean("d_gallery_private", d.saveToGalleryPrivate)
            .putBoolean("d_gallery_groups", d.saveToGalleryGroups)
            .putBoolean("d_gallery_channels", d.saveToGalleryChannels)
            .putBoolean("d_stream_media", d.streamMedia)
            .putBoolean("d_stream_mkv", d.streamMkv)
            .putBoolean("d_stream_all", d.streamAll)
            .putInt("d_calls_saving", d.callsDataSaving)
            .putString("d_proxy_server", d.proxyServer)
            .putString("d_proxy_port", d.proxyPort)
            .putString("d_proxy_user", d.proxyUser)
            .putString("d_proxy_pass", d.proxyPass)
            .putString("d_proxy_type", d.proxyType)
            .apply()
    }


    // Список сохранённых прокси. Активный прокси копируется в поля proxy* у DataPrefs: так TDLib применяет его
    // прежним путём (см. AppContainer.start), а список — только удобный выбор между серверами.
    private val _proxies = MutableStateFlow(loadProxies())
    val proxies: StateFlow<List<ProxyEntry>> = _proxies.asStateFlow()

    private val _activeProxyId = MutableStateFlow(loadActiveProxyId(_proxies.value))
    /** Id включённого прокси; null — прокси выключен. */
    val activeProxyId: StateFlow<String?> = _activeProxyId.asStateFlow()

    private fun loadProxies(): List<ProxyEntry> {
        val raw = prefs.getString("proxy_list", null)
        if (raw != null) {
            return runCatching {
                val arr = JSONArray(raw)
                (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    ProxyEntry(
                        id = o.getString("id"),
                        type = o.optString("type", "socks5").ifBlank { "socks5" },
                        server = o.optString("server"),
                        port = o.optString("port"),
                        user = o.optString("user"),
                        pass = o.optString("pass"),
                    )
                }
            }.getOrDefault(emptyList())
        }
        // Миграция: прежде хранился один прокси в d_proxy_*.
        val server = prefs.getString("d_proxy_server", "").orEmpty()
        val port = prefs.getString("d_proxy_port", "").orEmpty()
        if (server.isBlank() || port.isBlank()) return emptyList()
        val migrated = ProxyEntry(
            id = java.util.UUID.randomUUID().toString(),
            type = prefs.getString("d_proxy_type", "socks5").orEmpty().ifBlank { "socks5" },
            server = server,
            port = port,
            user = prefs.getString("d_proxy_user", "").orEmpty(),
            pass = prefs.getString("d_proxy_pass", "").orEmpty(),
        )
        prefs.edit().putString("proxy_list", proxiesToJson(listOf(migrated))).putString("proxy_active", migrated.id).apply()
        return listOf(migrated)
    }

    private fun loadActiveProxyId(list: List<ProxyEntry>): String? =
        prefs.getString("proxy_active", null)?.takeIf { id -> list.any { it.id == id } }

    private fun proxiesToJson(list: List<ProxyEntry>): String = JSONArray().apply {
        list.forEach {
            put(
                JSONObject()
                    .put("id", it.id).put("type", it.type).put("server", it.server)
                    .put("port", it.port).put("user", it.user).put("pass", it.pass),
            )
        }
    }.toString()

    private fun persistProxies() {
        prefs.edit()
            .putString("proxy_list", proxiesToJson(_proxies.value))
            .putString("proxy_active", _activeProxyId.value)
            .apply()
    }

    /** Переносит активный прокси (или его отсутствие) в DataPrefs, откуда его берёт TDLib. */
    private fun pushActiveProxy() {
        val e = _proxies.value.firstOrNull { it.id == _activeProxyId.value }
        updateDataPrefs {
            if (e == null) it.copy(proxyServer = "", proxyPort = "", proxyUser = "", proxyPass = "")
            else it.copy(proxyType = e.type, proxyServer = e.server, proxyPort = e.port, proxyUser = e.user, proxyPass = e.pass)
        }
    }

    /** Добавляет прокси или заменяет существующий с тем же id. Если он активен, изменения сразу применяются. */
    fun saveProxy(entry: ProxyEntry) {
        _proxies.update { list ->
            if (list.any { it.id == entry.id }) list.map { if (it.id == entry.id) entry else it } else list + entry
        }
        persistProxies()
        if (_activeProxyId.value == entry.id) pushActiveProxy()
    }

    fun deleteProxy(id: String) {
        _proxies.update { list -> list.filterNot { it.id == id } }
        val wasActive = _activeProxyId.value == id
        if (wasActive) _activeProxyId.value = null
        persistProxies()
        if (wasActive) pushActiveProxy()
    }

    /** Включает прокси с данным id; null — выключить прокси совсем. */
    fun selectProxy(id: String?) {
        _activeProxyId.value = id?.takeIf { target -> _proxies.value.any { it.id == target } }
        persistProxies()
        pushActiveProxy()
    }

    // «Улучшенный интерфейс»: ручное включение размытия и анимаций на слабом устройстве (по умолчанию выкл.).
    private val _enhancedUi = MutableStateFlow(prefs.getBoolean(KEY_ENHANCED_UI, false))
    val enhancedUi: StateFlow<Boolean> = _enhancedUi.asStateFlow()

    init {
        app.yougram.core.ui.DeviceProfile.enhanced = _enhancedUi.value
    }

    fun setEnhancedUi(enabled: Boolean) {
        _enhancedUi.value = enabled
        app.yougram.core.ui.DeviceProfile.enhanced = enabled
        prefs.edit().putBoolean(KEY_ENHANCED_UI, enabled).apply()
    }

    // Интенсивность моушен-блюра при прокрутке: 0 — выключен, 1 — стандартная.
    private val _motionBlur = MutableStateFlow(
        prefs.getFloat(KEY_MOTION_BLUR, MotionBlurIntensity.DEFAULT).coerceIn(0f, MotionBlurIntensity.MAX),
    )
    val motionBlur: StateFlow<Float> = _motionBlur.asStateFlow()

    init {
        MotionBlurIntensity.value = _motionBlur.value
    }

    fun setMotionBlur(value: Float) {
        val v = value.coerceIn(0f, MotionBlurIntensity.MAX)
        _motionBlur.value = v
        MotionBlurIntensity.value = v
        prefs.edit().putFloat(KEY_MOTION_BLUR, v).apply()
    }

    // Энергосбережение: выключает размытие панелей и запоминает прежнее значение.
    private val _powerSaving = MutableStateFlow(prefs.getBoolean(KEY_POWER, false))
    val powerSaving: StateFlow<Boolean> = _powerSaving.asStateFlow()

    fun setPowerSaving(enabled: Boolean) {
        if (enabled == _powerSaving.value) return
        if (enabled) {
            prefs.edit().putFloat(KEY_POWER_PREV_BLUR, _glass.value.blurRadius).apply()
            setBlur(0f)
        } else {
            setBlur(prefs.getFloat(KEY_POWER_PREV_BLUR, GlassSettings.DEFAULT_BLUR))
        }
        _powerSaving.value = enabled
        prefs.edit().putBoolean(KEY_POWER, enabled).apply()
    }

    private val _camera = MutableStateFlow(
        CameraPrefs(
            advanced = prefs.getBoolean("cam_advanced", true),
            videoCamera = VideoCameraChoice.entries.getOrElse(prefs.getInt("cam_video", 0)) { VideoCameraChoice.Main },
            rememberLast = prefs.getBoolean("cam_remember", true),
            zoomSlider = prefs.getBoolean("cam_zoom_slider", true),
            staticZoom = prefs.getBoolean("cam_static_zoom", false),
            lastFront = prefs.getBoolean("cam_last_front", true),
        ),
    )
    val camera: StateFlow<CameraPrefs> = _camera.asStateFlow()

    fun updateCamera(transform: (CameraPrefs) -> CameraPrefs) {
        val c = transform(_camera.value)
        _camera.value = c
        prefs.edit()
            .putBoolean("cam_advanced", c.advanced)
            .putInt("cam_video", c.videoCamera.ordinal)
            .putBoolean("cam_remember", c.rememberLast)
            .putBoolean("cam_zoom_slider", c.zoomSlider)
            .putBoolean("cam_static_zoom", c.staticZoom)
            .putBoolean("cam_last_front", c.lastFront)
            .apply()
    }

    // Режим призрака.
    private val _ghost = MutableStateFlow(
        GhostPrefs(
            enabled = prefs.getBoolean("g_enabled", false),
            readOnAction = prefs.getBoolean("g_read_on_action", true),
        )
    )
    val ghost: StateFlow<GhostPrefs> = _ghost.asStateFlow()

    fun updateGhost(transform: (GhostPrefs) -> GhostPrefs) {
        val g = transform(_ghost.value)
        _ghost.value = g
        prefs.edit()
            .putBoolean("g_enabled", g.enabled)
            .putBoolean("g_read_on_action", g.readOnAction)
            .apply()
    }

    // Режим шпиона.
    private val _spy = MutableStateFlow(
        SpyPrefs(
            saveDeleted = prefs.getBoolean("s_deleted", false),
            saveEdits = prefs.getBoolean("s_edits", false),
            saveInBots = prefs.getBoolean("s_bots", false),
            saveReadDate = prefs.getBoolean("s_read_date", false),
            saveLastOnline = prefs.getBoolean("s_last_online", false),
            saveAttachments = prefs.getBoolean("s_attachments", false),
            attachmentsChannels = prefs.getBoolean("s_attachments_channels", false),
            folderName = prefs.getString("s_folder", SpyPrefs.DEFAULT_FOLDER).orEmpty().ifBlank { SpyPrefs.DEFAULT_FOLDER },
            maxFolderIndex = prefs.getInt("s_max_folder", SpyPrefs.MAX_FOLDER_LABELS.lastIndex)
                .coerceIn(0, SpyPrefs.MAX_FOLDER_LABELS.lastIndex),
        )
    )
    val spyPrefs: StateFlow<SpyPrefs> = _spy.asStateFlow()

    fun updateSpy(transform: (SpyPrefs) -> SpyPrefs) {
        val s = transform(_spy.value)
        _spy.value = s
        prefs.edit()
            .putBoolean("s_deleted", s.saveDeleted)
            .putBoolean("s_edits", s.saveEdits)
            .putBoolean("s_bots", s.saveInBots)
            .putBoolean("s_read_date", s.saveReadDate)
            .putBoolean("s_last_online", s.saveLastOnline)
            .putBoolean("s_attachments", s.saveAttachments)
            .putBoolean("s_attachments_channels", s.attachmentsChannels)
            .putString("s_folder", s.folderName)
            .putInt("s_max_folder", s.maxFolderIndex)
            .apply()
    }

    // Статус набора.
    private val _typingWatch = MutableStateFlow(
        TypingWatchPrefs(
            enabled = prefs.getBoolean("tw_enabled", true),
            inPrivate = prefs.getBoolean("tw_private", true),
            watched = prefs.getStringSet("tw_watched", emptySet()).orEmpty().toSet(),
        )
    )
    val typingWatch: StateFlow<TypingWatchPrefs> = _typingWatch.asStateFlow()

    fun updateTypingWatch(transform: (TypingWatchPrefs) -> TypingWatchPrefs) {
        val t = transform(_typingWatch.value)
        _typingWatch.value = t
        prefs.edit()
            .putBoolean("tw_enabled", t.enabled)
            .putBoolean("tw_private", t.inPrivate)
            .putStringSet("tw_watched", t.watched)
            .apply()
    }

    /** Добавляет/убирает человека из списка слежки в группе; при добавлении включает функцию. */
    fun toggleTypingWatch(chatId: Long, userId: Long) {
        val key = "$chatId:$userId"
        updateTypingWatch { t ->
            if (key in t.watched) t.copy(watched = t.watched - key)
            else t.copy(enabled = true, watched = t.watched + key)
        }
    }

    // Фильтры сообщений.
    private fun loadFilters(): FilterPrefs {
        val patterns = runCatching {
            val arr = JSONArray(prefs.getString("f_patterns", "[]"))
            List(arr.length()) { arr.getString(it) }
        }.getOrDefault(emptyList())
        val banned = runCatching {
            val arr = JSONArray(prefs.getString("f_banned", "[]"))
            List(arr.length()) {
                val o = arr.getJSONObject(it)
                ShadowBanned(o.getLong("id"), o.optString("name"))
            }
        }.getOrDefault(emptyList())
        return FilterPrefs(
            enabled = prefs.getBoolean("f_enabled", false),
            sharedInChats = prefs.getBoolean("f_shared", false),
            hideBlocked = prefs.getBoolean("f_hide_blocked", false),
            patterns = patterns,
            shadowBanned = banned,
        )
    }

    private val _filters = MutableStateFlow(loadFilters())
    val filterPrefs: StateFlow<FilterPrefs> = _filters.asStateFlow()

    fun updateFilters(transform: (FilterPrefs) -> FilterPrefs) {
        val f = transform(_filters.value)
        _filters.value = f
        val bannedJson = JSONArray()
        f.shadowBanned.forEach { bannedJson.put(JSONObject().put("id", it.userId).put("name", it.name)) }
        prefs.edit()
            .putBoolean("f_enabled", f.enabled)
            .putBoolean("f_shared", f.sharedInChats)
            .putBoolean("f_hide_blocked", f.hideBlocked)
            .putString("f_patterns", JSONArray(f.patterns).toString())
            .putString("f_banned", bannedJson.toString())
            .apply()
    }

    fun addPattern(pattern: String) {
        val p = pattern.trim()
        if (p.isEmpty()) return
        updateFilters { if (p in it.patterns) it else it.copy(patterns = it.patterns + p) }
    }

    fun removePattern(pattern: String) = updateFilters { it.copy(patterns = it.patterns - pattern) }

    /** Добавляет пользователя в теневой бан и включает фильтры, иначе бан ничего бы не делал. */
    fun addShadowBan(userId: Long, name: String) {
        updateFilters { f ->
            val rest = f.shadowBanned.filterNot { it.userId == userId }
            f.copy(enabled = true, shadowBanned = rest + ShadowBanned(userId, name))
        }
    }

    fun removeShadowBan(userId: Long) =
        updateFilters { f -> f.copy(shadowBanned = f.shadowBanned.filterNot { it.userId == userId }) }

    private val _localPremium = MutableStateFlow(prefs.getBoolean(KEY_LOCAL_PREMIUM, false))
    /** Локальный Premium: статус и звезда только в этом клиенте, сервер Telegram не затрагивается. */
    val localPremium: StateFlow<Boolean> = _localPremium.asStateFlow()

    fun setLocalPremium(enabled: Boolean) {
        _localPremium.value = enabled
        prefs.edit().putBoolean(KEY_LOCAL_PREMIUM, enabled).apply()
    }

    private companion object {
        const val KEY_LOCAL_PREMIUM = "local_premium"
        const val KEY_BLUR = "glass_blur"
        const val KEY_OPACITY = "glass_opacity"
        const val KEY_BLUR_TYPE = "glass_blur_type"
        const val KEY_GLASS_LIQUID = "glass_liquid"
        const val KEY_GLASS_LIQUID_BLUR = "glass_liquid_blur"
        const val KEY_GLASS_BOTTOM_BLUR = "glass_bottom_blur"
        const val KEY_HOME_LAYOUT = "home_layout"
        const val KEY_NAV_ORDER = "nav_order"
        const val KEY_NAV_STYLE = "nav_style"
        const val KEY_MODE = "theme_mode"
        const val KEY_DYNAMIC = "theme_dynamic"
        const val KEY_ACCENT = "theme_accent"
        const val KEY_CUSTOM_ACCENT = "theme_custom_accent"
        const val KEY_FONT_PATH = "theme_font_path"
        const val KEY_FONT_NAME = "theme_font_name"
        const val KEY_GOOGLE_FONT = "theme_google_font"
        const val KEY_FONT_WEIGHT_SHIFT = "theme_font_weight_shift"
        const val KEY_FONT_ITALIC = "theme_font_italic"
        const val KEY_CORNER_SCALE = "theme_corner_scale"
        const val KEY_FONT_ROUNDNESS = "theme_font_roundness"
        const val KEY_ROLE_FONTS = "theme_role_fonts"
        const val KEY_POWER = "power_saving"
        const val KEY_MOTION_BLUR = "motion_blur"
        const val KEY_ENHANCED_UI = "enhanced_ui"
        const val KEY_CHAT_GUARD = "chat_guard"
        const val KEY_POWER_PREV_BLUR = "power_prev_blur"
    }
    private val _badgeStyle = MutableStateFlow(prefs.getInt("yougram_badge_style", 0).coerceIn(0, 3))
    /** Вид своего значка Yougram (0 — классический, 1..3 — альтернативные); его видят другие пользователи Yougram. */
    val badgeStyle: StateFlow<Int> = _badgeStyle.asStateFlow()

    fun setBadgeStyle(value: Int) {
        val v = value.coerceIn(0, 3)
        _badgeStyle.value = v
        prefs.edit().putInt("yougram_badge_style", v).apply()
    }

    private val _banner = MutableStateFlow(
        prefs.getInt("yougram_banner", -1).takeIf { it >= 0 }?.let {
            YougramBanner(palette = it and 15, pattern = (it shr 4) and 15, shape = (it shr 8) and 15)
        },
    )
    /** Собственный баннер профиля; null — без баннера. */
    val banner: StateFlow<YougramBanner?> = _banner.asStateFlow()

    fun setBanner(value: YougramBanner?) {
        _banner.value = value
        val packed = value?.let { (it.palette and 15) or ((it.pattern and 15) shl 4) or ((it.shape and 15) shl 8) } ?: -1
        prefs.edit().putInt("yougram_banner", packed).apply()
    }

    private val _customBanner = MutableStateFlow(prefs.getLong("yougram_banner_custom", 0L))
    /** Версия своей картинки-баннера (0 — нет). Картинка видна только на этом устройстве. */
    val customBanner: StateFlow<Long> = _customBanner.asStateFlow()

    fun setCustomBanner(version: Long) {
        _customBanner.value = version
        prefs.edit().putLong("yougram_banner_custom", version).apply()
    }

    private val _inAppBrowser = MutableStateFlow(prefs.getBoolean("in_app_browser", true))
    /** Открывать ссылки из чатов во встроенном браузере. */
    val inAppBrowser: StateFlow<Boolean> = _inAppBrowser.asStateFlow()

    fun setInAppBrowser(value: Boolean) {
        _inAppBrowser.value = value
        prefs.edit().putBoolean("in_app_browser", value).apply()
    }
}