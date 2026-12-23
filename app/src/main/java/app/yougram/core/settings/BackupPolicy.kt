package app.yougram.core.settings

// В облако попадают только общие настройки интерфейса. Никаких файлов, URI или данных чатов.
// home_layout исключён, поскольку названия разделов могут содержать произвольный текст.
private val cloudTypes = mapOf(
    "theme_mode" to "i", "theme_accent" to "i", "theme_custom_accent" to "i",
    "theme_dynamic" to "b", "theme_font_italic" to "b", "theme_font_weight_shift" to "i",
    "theme_font_roundness" to "i", "theme_corner_scale" to "f",
    "glass_blur" to "f", "glass_blur_type" to "s", "glass_opacity" to "f",
    "glass_liquid" to "b", "glass_liquid_blur" to "f", "glass_bottom_blur" to "f",
    "nav_order" to "s", "nav_style" to "s", "motion_blur" to "f",
    "c_bubble_radius" to "i", "c_list_lines" to "i", "c_text_size" to "i", "c_ui_scale" to "i",
    "c_bubble_blur" to "b", "c_bubble_opacity" to "i", "c_bubble_other_color" to "l",
    "c_bubble_own_color" to "l", "c_hide_stories" to "b",
)

internal fun validCloudValue(key: String, type: String, value: Any?): Boolean {
    if (cloudTypes[key] != type) return false
    return when (type) {
        "b" -> value is Boolean
        "l" -> value is Int || value is Long
        "i" -> value is Int && when (key) {
            "theme_mode" -> value in 0..2
            "theme_accent" -> value in 0..255
            "theme_custom_accent" -> true
            "theme_font_weight_shift" -> value in -200..200
            "theme_font_roundness" -> value in 0..100
            "c_bubble_radius" -> value in 0..28
            "c_bubble_opacity" -> value in 20..100
            "c_text_size" -> value in 10..40
            "c_list_lines" -> value in 1..3
            "c_ui_scale" -> value in 70..130
            else -> false
        }
        "f" -> value is Number && value.toDouble() in 0.0..when (key) {
            "theme_corner_scale" -> 1.5
            "glass_blur" -> 60.0
            "glass_opacity" -> 1.0
            "glass_liquid_blur" -> 30.0
            "glass_bottom_blur" -> 40.0
            "motion_blur" -> 2.0
            else -> return false
        }
        "s" -> value is String && when (key) {
            "nav_style" -> value == "floating" || value == "attached"
            "glass_blur_type" -> value == "gaussian" || value == "kawase"
            "nav_order" -> value.length <= 64 && value.split(',').all { it in setOf("Music", "Calls", "Chats", "Settings") }
            else -> false
        }
        else -> false
    }
}

private val privateKeys = setOf("tw_watched", "f_banned", "f_patterns", "s_folder")

internal fun backupAllowed(name: String, key: String, cloud: Boolean): Boolean {
    if (cloud) return name == "yougram_settings" && key in cloudTypes
    if (name != "yougram_settings") return true
    return !key.startsWith("d_proxy_") && !key.startsWith("proxy_") &&
        key !in privateKeys
}
