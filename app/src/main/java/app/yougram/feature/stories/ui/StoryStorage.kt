package app.yougram.feature.stories.ui

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import app.yougram.core.i18n.tr
import java.io.File
import kotlinx.coroutines.*

internal suspend fun saveStory(context: Context, media: PreparedMedia, edit: StoryEdits) = withContext(Dispatchers.IO) {
    val result = exportStory(context, media, edit)
    val resolver = context.contentResolver
    try {
        val collection = if (result.video) MediaStore.Video.Media.EXTERNAL_CONTENT_URI else MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, "Yougram-${System.currentTimeMillis()}.${result.file.extension}")
            put(MediaStore.MediaColumns.MIME_TYPE, if (result.video) "video/mp4" else "image/jpeg")
            put(MediaStore.MediaColumns.RELATIVE_PATH, if (result.video) "Movies/Yougram" else "Pictures/Yougram")
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val uri = requireNotNull(resolver.insert(collection, values))
        try {
            requireNotNull(resolver.openOutputStream(uri)).use { out -> result.file.inputStream().use { it.copyTo(out) } }
            values.clear()
            values.put(MediaStore.MediaColumns.IS_PENDING, 0)
            check(resolver.update(uri, values, null, null) > 0)
        } catch (e: Throwable) {
            resolver.delete(uri, null, null)
            throw e
        }
    } finally { result.file.delete() }
}

@Composable
internal fun storyCamera(vm: StoryComposerViewModel): (Boolean) -> Unit {
    val ctx = LocalContext.current
    var path by rememberSaveable { mutableStateOf<String?>(null) }
    var movie by rememberSaveable { mutableStateOf(false) }
    fun uri(file: File) = FileProvider.getUriForFile(ctx, "${ctx.packageName}.files", file)
    val done: (Boolean) -> Unit = { success ->
        path?.let {
            val file = File(it)
            if (success) vm.select(ctx, uri(file), file) else file.delete()
        }
        path = null
    }
    val photo = rememberLauncherForActivityResult(TakePicture(), done)
    val video = rememberLauncherForActivityResult(CaptureVideo(), done)
    fun launch() {
        try {
            val file = File.createTempFile("capture", if (movie) ".mp4" else ".jpg", ctx.cacheDir)
            path = file.path
            if (movie) video.launch(uri(file)) else photo.launch(uri(file))
        } catch (_: Exception) {
            done(false)
            Toast.makeText(ctx, tr("Не удалось открыть камеру"), Toast.LENGTH_SHORT).show()
        }
    }
    val permission = rememberLauncherForActivityResult(RequestPermission()) {
        if (it) launch() else Toast.makeText(ctx, tr("Нет доступа к камере"), Toast.LENGTH_SHORT).show()
    }
    return {
        movie = it
        if (ctx.checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) launch()
        else permission.launch(Manifest.permission.CAMERA)
    }
}
