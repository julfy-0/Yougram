package app.yougram.core.util

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import app.yougram.R

/**
 * Иконка приложения на рабочем столе. Каждая иконка — отдельный activity-alias в манифесте;
 * включён всегда ровно один, остальные выключены. Выбор хранится в самом PackageManager.
 * [enabledInManifest] — состояние alias-а в манифесте (включён «по умолчанию»).
 */
enum class AppIcon(
    val alias: String,
    val title: String,
    val subtitle: String,
    val iconRes: Int,
    val enabledInManifest: Boolean,
) {
    Default("app.yougram.LauncherDefault", "По умолчанию", "Сине-фиолетовая стрелка", R.mipmap.ic_launcher_default, true),
    Gemini("app.yougram.LauncherGemini", "Gemini", "Разноцветный градиент в стиле Gemini", R.mipmap.ic_launcher_gemini, false),
    Classic("app.yougram.LauncherClassic", "Классическая", "Серая с белой стрелкой, поддерживает тематическую иконку", R.mipmap.ic_launcher, false),
}

object AppIconManager {
    private fun isEnabled(context: Context, icon: AppIcon): Boolean =
        when (context.packageManager.getComponentEnabledSetting(component(context, icon))) {
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
            PackageManager.COMPONENT_ENABLED_STATE_DEFAULT -> icon.enabledInManifest
            else -> false
        }

    /** Какая иконка включена сейчас. Если ни одна не включена, считается иконка по умолчанию. */
    fun current(context: Context): AppIcon =
        AppIcon.entries.firstOrNull { isEnabled(context, it) } ?: AppIcon.Default

    /** Включает выбранную иконку и выключает остальные. Приложение при этом не перезапускается. */
    fun set(context: Context, icon: AppIcon) {
        val pm = context.packageManager
        if (isEnabled(context, icon) && AppIcon.entries.none { it != icon && isEnabled(context, it) }) return
        // Сначала включаем новую, потом выключаем старые, чтобы на экране не оказалось ни одной иконки.
        pm.setComponentEnabledSetting(
            component(context, icon),
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
            PackageManager.DONT_KILL_APP,
        )
        AppIcon.entries.filter { it != icon }.forEach {
            pm.setComponentEnabledSetting(
                component(context, it),
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP,
            )
        }
    }

    /**
     * Миграция при обновлении: раньше «по умолчанию» была классическая иконка, теперь новая. Если после обновления
     * включено не ровно по одной иконке (например, выбранная пользователем классическая и новая из манифеста),
     * оставляем явно выбранную, иначе иконку по умолчанию, — чтобы на рабочем столе не было ни дублей, ни пустоты.
     */
    fun normalize(context: Context) = runCatching {
        val pm = context.packageManager
        val enabled = AppIcon.entries.filter { isEnabled(context, it) }
        if (enabled.size == 1) return@runCatching
        val explicit = enabled.firstOrNull {
            it != AppIcon.Default &&
                pm.getComponentEnabledSetting(component(context, it)) == PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        }
        set(context, explicit ?: AppIcon.Default)
    }

    private fun component(context: Context, icon: AppIcon) = ComponentName(context.packageName, icon.alias)
}
