package app.yougram.ota

/**
 * Новее ли обновление установленной сборки: сравниваются только номера сборки (versionCode).
 * Точную проверку версии APK всё равно делает [ApkVerifier] после скачивания.
 */
internal fun UpdateInfo.isNewerThan(config: OtaConfig): Boolean = versionCode > config.versionCode
