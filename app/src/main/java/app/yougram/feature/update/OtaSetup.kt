package app.yougram.feature.update

import app.yougram.BuildConfig
import app.yougram.core.i18n.tr
import app.yougram.ota.OtaConfig

/** Настройки модуля :ota из BuildConfig приложения и системы переводов. */
fun yougramOtaConfig(): OtaConfig = OtaConfig(
    githubRepo = "julfy-0/Yougram",
    slimChatDistribution = BuildConfig.APPLICATION_ID == "me.slimchat.yougram",
    versionCode = BuildConfig.VERSION_CODE,
    versionName = BuildConfig.VERSION_NAME,
    fileProviderAuthority = "${BuildConfig.APPLICATION_ID}.files",
    translate = { tr(it) },
)
