package app.yougram.ota

import java.io.File

/** Содержимое update.json: что за версия, номер сборки, список изменений и где лежит APK. */
data class UpdateInfo(
    val versionName: String,
    val apkUrl: String,
    val notes: String,
    val sizeBytes: Long = 0L,
    val sha256: String? = null,
    /** Картинка 1000×400 (поле bannerUrl в update.json), если нужна. */
    val bannerUrl: String? = null,
    val versionCode: Int = 0,
)

sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data object UpToDate : UpdateState
    data class Available(val info: UpdateInfo) : UpdateState
    data class Downloading(val info: UpdateInfo, val progress: Float) : UpdateState
    data class Ready(val info: UpdateInfo, val file: File) : UpdateState
    data class Error(val message: String) : UpdateState
}
