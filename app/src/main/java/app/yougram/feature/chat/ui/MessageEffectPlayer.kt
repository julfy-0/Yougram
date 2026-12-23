package app.yougram.feature.chat.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.yougram.feature.chat.data.EffectData
import app.yougram.feature.chat.data.EffectItem
import app.yougram.feature.chat.data.FileState
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieComposition
import java.io.File
import java.util.zip.GZIPInputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * Доступ ленты к эффектам сообщений без протягивания параметров через список:
 * [play] запускает эффект по id (нажатие на метку), [resolve] отдаёт эмодзи и файл анимации.
 */
class MessageEffectUi(
    val play: (Long) -> Unit,
    val resolve: suspend (Long) -> EffectData?,
)

val LocalMessageEffects = staticCompositionLocalOf { MessageEffectUi(play = {}, resolve = { null }) }

/** Всё, что нужно экрану перед отправкой, чтобы показать выбор эффекта по долгому нажатию на «Отправить». */
class EffectPicker(
    val load: suspend () -> List<EffectItem>,
    val premium: suspend () -> Boolean,
)

/** Метка эффекта в ленте: эмодзи эффекта, по нажатию анимация проигрывается повторно. */
@Composable
fun EffectBadge(effectId: Long, modifier: Modifier = Modifier, onDark: Boolean = false) {
    val ui = LocalMessageEffects.current
    val data by produceState<EffectData?>(null, effectId) { value = ui.resolve(effectId) }
    val emoji = data?.emoji?.takeIf { it.isNotEmpty() } ?: "✨"
    val shape = CircleShape
    if (onDark) {
        Surface(
            modifier = modifier.clickable { ui.play(effectId) },
            shape = shape,
            color = androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.42f),
        ) { Text(emoji, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)) }
    } else {
        Text(emoji, fontSize = 12.sp, modifier = modifier.clickable { ui.play(effectId) })
    }
}

/**
 * Эффект на весь экран чата. Кладётся последним слоем корневого Box экрана чата, поэтому рисуется поверх
 * списка, шапки, поля ввода и выдвижных панелей (эмодзи, вложения); касания не перехватывает.
 * Анимация TGS проигрывается один раз, затем вызывается [onDone]; при ошибке или долгой загрузке файла — тоже.
 */
@Composable
fun MessageEffectOverlay(
    effect: EffectData,
    viewModel: ChatViewModel,
    onDone: () -> Unit,
    alignEnd: Boolean,
    modifier: Modifier = Modifier,
) {
    val fileId = effect.animationFileId
    if (fileId == 0) {
        LaunchedEffect(effect) { onDone() }
        return
    }
    val state by viewModel.fileState(fileId).collectAsState(FileState())
    LaunchedEffect(fileId) { viewModel.autoDownload(fileId, 16) }
    // Файл не скачался за разумное время — не держим слой.
    LaunchedEffect(effect) {
        delay(10_000)
        if (state.path == null) onDone()
    }
    val path = state.path ?: return
    // null — ещё читаем; пустая строка — файл не разобрался.
    val json by produceState<String?>(null, path) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                GZIPInputStream(File(path).inputStream()).bufferedReader().use { it.readText() }
            }.getOrDefault("")
        }
    }
    val source = json ?: return
    if (source.isEmpty()) {
        LaunchedEffect(path) { onDone() }
        return
    }
    val composition by rememberLottieComposition(LottieCompositionSpec.JsonString(source))
    val progress by animateLottieCompositionAsState(composition, iterations = 1)
    var finished by remember(effect) { mutableStateOf(false) }
    LaunchedEffect(progress, composition) {
        if (composition != null && progress >= 1f && !finished) {
            finished = true
            onDone()
        }
    }
    Box(modifier.fillMaxSize()) {
        LottieAnimation(
            composition = composition,
            progress = { progress },
            modifier = Modifier
                .align(if (alignEnd) Alignment.BottomEnd else Alignment.BottomStart)
                .fillMaxWidth()
                .aspectRatio(1f),
        )
    }
}
