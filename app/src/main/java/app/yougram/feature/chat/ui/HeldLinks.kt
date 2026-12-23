package app.yougram.feature.chat.ui

import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.round
import app.yougram.core.i18n.UiText
import app.yougram.core.ui.component.LINK_TARGET

internal data class HeldLink(val value: String, val label: String, val anchor: IntOffset) {
    override fun toString() = "HeldLink([redacted])"
}

internal val LocalHoldLink = staticCompositionLocalOf<(HeldLink) -> Unit> { {} }
internal val LocalLinkMenuVisible = compositionLocalOf { false }

// A quoted post may have multiple independently measured text blocks.
internal class MessageLinkTargets {
    val blocks = mutableListOf<LinkBlock>()
    fun find(origin: LayoutCoordinates, at: Offset): HeldLink? =
        blocks.firstNotNullOfOrNull { block ->
            val coords = block.coords?.takeIf { it.isAttached } ?: return@firstNotNullOfOrNull null
            block.find(coords.localPositionOf(origin, at))
        }
}

internal class LinkBlock {
    var coords: LayoutCoordinates? = null
    var layout: TextLayoutResult? = null

    fun find(at: Offset): HeldLink? {
        val result = layout ?: return null
        val node = coords?.takeIf { it.isAttached } ?: return null
        if (at.x < 0 || at.y < 0 || at.x >= result.size.width || at.y >= result.size.height) return null
        val line = result.getLineForVerticalPosition(at.y)
        if (at.x < result.getLineLeft(line) || at.x > result.getLineRight(line)) return null
        val text = result.layoutInput.text
        val cursor = result.getOffsetForPosition(at)
        for (index in cursor downTo cursor - 1) {
            if (index !in text.indices || index >= result.getLineEnd(line, visibleEnd = true)) continue
            if (!result.getBoundingBox(index).contains(at)) continue
            val hit = text.getStringAnnotations(LINK_TARGET, index, index + 1).firstOrNull() ?: return null
            return HeldLink(hit.item, text.text.substring(hit.start, hit.end), node.localToWindow(at).round())
        }
        return null
    }
}

@Composable
internal fun LinkedText(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    registry: MessageLinkTargets? = null,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    inlineContent: Map<String, InlineTextContent> = emptyMap(),
    onTextLayout: (TextLayoutResult) -> Unit = {},
) {
    if (!text.hasStringAnnotations(LINK_TARGET, 0, text.length)) {
        UiText(text, modifier, color = color, style = style, maxLines = maxLines, overflow = overflow,
            inlineContent = inlineContent, onTextLayout = onTextLayout)
        return
    }
    val block = remember(text) { LinkBlock() }
    DisposableEffect(registry, block) {
        registry?.blocks?.add(block)
        onDispose { registry?.blocks?.remove(block) }
    }
    val track = modifier.onGloballyPositioned { block.coords = it }
    // Messages already have one scroll-aware hold detector. Other screens need their own.
    val input = if (registry != null) track else {
        val hold = LocalHoldLink.current
        track.longPressFirst(text, { point -> block.find(point)?.let(hold) }, exclude = { block.find(it) == null })
    }
    UiText(text, input, color = color, style = style, maxLines = maxLines, overflow = overflow,
        inlineContent = inlineContent, onTextLayout = { block.layout = it; onTextLayout(it) })
}

@Composable
internal fun Modifier.profileLinkActions(value: String): Modifier {
    val hold = LocalHoldLink.current
    val origin = remember { arrayOfNulls<LayoutCoordinates>(1) }
    return onGloballyPositioned { origin[0] = it }.longPressFirst(value, { at ->
        origin[0]?.takeIf { it.isAttached }?.let {
            hold(HeldLink(value, value, it.localToWindow(at).round()))
        }
    })
}
