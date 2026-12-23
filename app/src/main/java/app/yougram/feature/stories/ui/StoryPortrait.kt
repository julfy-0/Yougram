package app.yougram.feature.stories.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import app.yougram.core.ui.component.Avatar
import app.yougram.core.ui.component.avatarBaseColor
import app.yougram.core.ui.component.rememberFileBitmap
import app.yougram.core.ui.theme.sampleImageTint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs

private fun samplePortrait(image: ImageBitmap): Color? {
    val bitmap = image.asAndroidBitmap()
    val side = minOf(bitmap.width, bitmap.height)
    val left = (bitmap.width - side) / 2
    val top = (bitmap.height - side) / 2
    return sampleImageTint(IntArray(64) { i ->
        bitmap.getPixel(left + (2 * (i % 8) + 1) * side / 16, top + (2 * (i / 8) + 1) * side / 16)
    })
}

@Composable
internal fun StoryPortrait(
    title: String, path: String?, unread: Boolean, hasStories: Boolean, shape: Shape,
    frameSize: Dp, photoSize: Dp, stroke: Dp,
) = key(path) {
    val image = rememberFileBitmap(path, 192)
    val base = avatarBaseColor(title)
    val scheme = MaterialTheme.colorScheme
    val sampled by produceState<Color?>(null, image) {
        value = image?.let { withContext(Dispatchers.Default) { samplePortrait(it) } }
    }
    val tint = sampled ?: base
    val ring = remember(tint, scheme, unread) {
        val edge = if (abs(tint.luminance() - scheme.surface.luminance()) < 0.18f)
            lerp(tint, scheme.onSurface, 0.32f) else tint
        val opacity = if (unread) 1f else 0.42f
        Brush.linearGradient(listOf(
            lerp(edge, Color.White, 0.17f).copy(alpha = opacity),
            edge.copy(alpha = opacity),
            lerp(edge, scheme.primary, 0.22f).copy(alpha = opacity),
        ))
    }
    Box(
        Modifier.size(frameSize).then(if (hasStories) Modifier.border(stroke, ring, shape) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        if (image == null) Avatar(title, null, size = photoSize, shape = shape, enablePressScale = false)
        else Image(image, null, Modifier.size(photoSize).clip(shape), contentScale = ContentScale.Crop)
    }
}
