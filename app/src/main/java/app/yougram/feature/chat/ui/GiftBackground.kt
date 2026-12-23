package app.yougram.feature.chat.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.util.LruCache
import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import app.yougram.core.ui.component.rememberFileBitmap
import app.yougram.core.ui.rememberReduceMotion
import app.yougram.feature.chat.data.ChatRepository
import app.yougram.feature.chat.data.FileState
import app.yougram.feature.chat.data.GiftBackdrop
import app.yougram.feature.chat.data.StickerFmt
import app.yougram.feature.chat.data.StickerItem
import com.airbnb.lottie.LottieCompositionFactory
import com.airbnb.lottie.LottieDrawable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.util.zip.GZIPInputStream
import kotlin.math.roundToInt
import kotlin.math.sin

internal fun giftColor(rgb: Int) = Color(0xff000000.toInt() or (rgb and 0xffffff))

// One mask for all copies. A grid of gifts never needs a running player per symbol.
private val symbolCache = LruCache<String, ImageBitmap>(32)

private fun tgsMask(path: String): ImageBitmap? {
    symbolCache.get(path)?.let { return it }
    return runCatching {
        val composition = GZIPInputStream(File(path).inputStream().buffered()).use {
            LottieCompositionFactory.fromJsonInputStreamSync(it, null).value
        } ?: return null
        val bitmap = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888)
        LottieDrawable().apply {
            setComposition(composition)
            setBounds(0, 0, bitmap.width, bitmap.height)
            progress = 0f
            draw(Canvas(bitmap))
        }
        bitmap.asImageBitmap().also { symbolCache.put(path, it) }
    }.getOrNull()
}

@Composable
private fun giftSymbol(repository: ChatRepository, sticker: StickerItem): ImageBitmap? =
    key(repository, sticker.fileId, sticker.thumbFileId) {
        val id = sticker.fileId
        val preview = sticker.thumbFileId?.takeIf { it > 0 && it != id }
        val model by remember { repository.fileState(id) }.collectAsState(FileState())
        val thumb = preview?.let { remember { repository.fileState(it) }.collectAsState(FileState()).value.path }
        val bitmap = key(thumb) { rememberFileBitmap(thumb, 128) }
        val path = model.path
        LaunchedEffect(preview) {
            if (preview != null && path == null) repository.autoDownload(preview, 6)
        }
        LaunchedEffect(path, bitmap) {
            if (bitmap == null && path == null) {
                if (preview != null) delay(800)
                repository.autoDownload(id, 6)
            }
        }
        if (bitmap != null || path == null) bitmap else key(path) {
            when (sticker.format) {
                StickerFmt.STATIC -> rememberFileBitmap(path, 128)
                StickerFmt.WEBM -> videoPoster(path)
                StickerFmt.TGS -> produceState(symbolCache.get(path), path) {
                    if (value == null) value = withContext(Dispatchers.IO) { tgsMask(path) }
                }.value
            }
        }
    }

private data class Mark(val x: Float, val y: Float, val size: Float, val opacity: Float)

// Normalized coordinates leave the middle clear for the model. Outer marks fade at the edges.
private val marks = listOf(
    Mark(.06f,.06f,.094f,.25f), Mark(.24f,.13f,.143f,.43f), Mark(.44f,.039f,.095f,.28f),
    Mark(.63f,.10f,.12f,.36f), Mark(.83f,.07f,.085f,.23f), Mark(.95f,.20f,.13f,.34f),
    Mark(.09f,.285f,.137f,.38f), Mark(.34f,.285f,.082f,.27f), Mark(.78f,.275f,.142f,.40f),
    Mark(.204f,.43f,.105f,.33f), Mark(.012f,.51f,.125f,.26f), Mark(.915f,.415f,.119f,.38f),
    Mark(.78f,.54f,.103f,.31f), Mark(.122f,.618f,.144f,.42f), Mark(.97f,.61f,.102f,.27f),
    Mark(.29f,.711f,.096f,.28f), Mark(.86f,.723f,.15f,.41f), Mark(.62f,.70f,.084f,.29f),
    Mark(.025f,.804f,.096f,.26f), Mark(.178f,.874f,.13f,.35f), Mark(.37f,.932f,.109f,.25f),
    Mark(.69f,.866f,.12f,.36f), Mark(.945f,.929f,.105f,.26f), Mark(.515f,.81f,.104f,.26f),
)

@Composable
internal fun GiftBackground(
    repository: ChatRepository,
    design: GiftBackdrop?,
    modifier: Modifier = Modifier,
    animated: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val center = design?.let { giftColor(it.center) } ?: scheme.surfaceContainerHighest
    val edge = design?.let { giftColor(it.edge) } ?: scheme.surfaceContainerHigh
    val mask = design?.symbol?.let { giftSymbol(repository, it) }
    val ink = design?.symbolColor?.let { giftColor(it) }
    val phase = if (animated && mask != null && !rememberReduceMotion()) {
        rememberInfiniteTransition(label = "gift").animateFloat(
            initialValue = 0f, targetValue = 6.2831855f,
            animationSpec = infiniteRepeatable(tween(7400, easing = LinearEasing)), label = "symbols",
        )
    } else null
    Box(modifier.drawWithCache {
        val gradient = Brush.radialGradient(listOf(center, edge),
            center = Offset(size.width * .5f, size.height * .42f), radius = size.maxDimension * .65f)
        val filter = ink?.let { ColorFilter.tint(it) }
        onDrawBehind {
            drawRect(gradient)
            if (mask != null && filter != null) {
                val time = phase?.value
                marks.forEachIndexed { index, mark ->
                    val wave = if (time == null) 0f else sin(time + index * 1.7f)
                    // Keep the title and serial legible even when a symbol moves behind them.
                    val fade = when {
                        animated && mark.y > .66f && mark.x in 0.12f..0.88f -> .18f
                        animated && mark.y > .66f -> .55f
                        else -> .82f
                    }
                    val side = (size.minDimension * mark.size).roundToInt().coerceAtLeast(1)
                    drawImage(mask,
                        dstOffset = IntOffset((mark.x * size.width - side / 2f).roundToInt(),
                            ((mark.y + wave * .012f) * size.height - side / 2f).roundToInt()),
                        dstSize = IntSize(side, side), alpha = (mark.opacity + wave * .05f) * fade, colorFilter = filter)
                }
            }
        }
    }, content = content)
}
