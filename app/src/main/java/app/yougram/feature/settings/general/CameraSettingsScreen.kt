package app.yougram.feature.settings.general

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import app.yougram.core.settings.CameraPrefs
import app.yougram.core.settings.SettingsRepository
import app.yougram.core.settings.VideoCameraChoice
import app.yougram.feature.settings.component.ChoiceDialog

/** С какой камеры начинается запись кружка. */
internal enum class StartCamera(val label: String) {
    Front("Фронтальная"),
    Back("Задняя"),
    Last("Последняя использованная"),
}

internal val CameraPrefs.startCamera: StartCamera
    get() = when {
        rememberLast -> StartCamera.Last
        // VideoCameraChoice.Main — это фронтальная камера.
        videoCamera == VideoCameraChoice.Main -> StartCamera.Front
        else -> StartCamera.Back
    }

@Composable
internal fun StartCameraDialog(settings: SettingsRepository, onDismiss: () -> Unit) {
    val prefs by settings.camera.collectAsState()
    ChoiceDialog(
        title = "Стартовая камера",
        options = StartCamera.entries,
        selected = prefs.startCamera,
        label = { it.label },
        onSelect = { v ->
            settings.updateCamera {
                when (v) {
                    StartCamera.Front -> it.copy(rememberLast = false, videoCamera = VideoCameraChoice.Main)
                    StartCamera.Back -> it.copy(rememberLast = false, videoCamera = VideoCameraChoice.Back)
                    StartCamera.Last -> it.copy(rememberLast = true)
                }
            }
            onDismiss()
        },
        onDismiss = onDismiss,
    )
}
