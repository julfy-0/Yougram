package app.yougram.ota

/**
 * Всё, что модулю нужно знать о приложении. Модуль не видит BuildConfig и локализацию приложения,
 * поэтому приложение передаёт эти данные при создании [AppUpdater].
 */
data class OtaConfig(
    /**
     * Репозиторий GitHub «owner/repo». Обновления берутся из его последнего релиза («Latest release»):
     * файлы [MANIFEST_NAME] и [APK_NAME], приложенные к релизу.
     */
    val githubRepo: String,
    /** versionCode установленной сборки: обновлением считается только более высокий. */
    val versionCode: Int,
    /** versionName установленной сборки — для User-Agent и сообщений об ошибках. */
    val versionName: String,
    /** Authority FileProvider для установки APK; по умолчанию «<applicationId>.files». */
    val fileProviderAuthority: String? = null,
    /** Перевод строки интерфейса (ключ — русский оригинал). По умолчанию строки не переводятся. */
    val translate: (String) -> String = { it },
    val slimChatDistribution: Boolean = false,
) {
    private val base get() = if (slimChatDistribution) {
        SLIMCHAT_BASE
    } else {
        "https://github.com/${githubRepo.trim()}/releases/latest/download"
    }

    internal fun acceptsFile(url: String): Boolean {
        val uri = java.net.URI(url)
        if (uri.scheme != "https" || uri.rawUserInfo != null || uri.port != -1) return false
        if (!slimChatDistribution) return uri.host == "github.com"
        val file = url.removePrefix("$SLIMCHAT_BASE/")
        return file != url && file.matches(Regex("[A-Za-z0-9_-][A-Za-z0-9._-]*"))
    }

    /** Постоянная ссылка на update.json последнего релиза: не расходует лимит GitHub API. */
    val manifestUrl: String get() = "$base/$MANIFEST_NAME"

    /** Ссылка на APK по умолчанию — если в update.json нет поля apkUrl. */
    val defaultApkUrl: String get() = "$base/$APK_NAME"

    companion object {
        private const val SLIMCHAT_BASE = "https://slimchat.me/you/app/yougram"
        const val MANIFEST_NAME = "update.json"
        const val APK_NAME = "app-release.apk"
    }
}

/** Перевод шаблона: {0}, {1}… заменяются аргументами уже после перевода. */
internal fun OtaConfig.tr(text: String, vararg args: Any?): String {
    var r = translate(text)
    args.forEachIndexed { i, a -> r = r.replace("{$i}", a.toString()) }
    return r
}
