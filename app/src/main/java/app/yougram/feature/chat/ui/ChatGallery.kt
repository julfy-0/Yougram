package app.yougram.feature.chat.ui

import app.yougram.feature.chat.data.MediaItem
import app.yougram.feature.chat.data.MediaKind
import app.yougram.feature.chat.data.MessageItem

internal data class GalleryPage(
    val media: MediaItem,
    val message: MessageItem,
    val number: Int,
    val count: Int,
)

internal data class ChatGallery(val pages: List<GalleryPage>, val start: Int)

internal val MediaItem.visual: Boolean
    get() = !locked && (kind == MediaKind.PHOTO || kind == MediaKind.VIDEO)

internal fun mediaRatio(width: Int, height: Int, video: Boolean): Float {
    val ratio = if (width > 0 && height > 0) width.toFloat() / height else if (video) 16f / 9f else 1f
    return if (video) ratio.coerceIn(.75f, 1.8f) else ratio.coerceIn(.62f, 1.9f)
}

// The chat is newest first, but each album is already in display order. A file can
// occur more than once, even in one album, so the file id alone is not a page key.
internal fun chatGallery(entries: List<ChatEntry>, tapped: ChatEntry, index: Int, deleted: Set<Long>): ChatGallery? {
    fun ChatEntry.items() = albumMedia.ifEmpty { listOfNotNull(message.media) }
    val chosen = tapped.items().getOrNull(index)?.takeIf { it.visual } ?: return null
    val pages = ArrayList<GalleryPage>()
    var start = -1
    for (entry in entries.asReversed()) {
        if (chosen.ephemeral && entry.key != tapped.key) continue
        if (entry.albumMedia.isEmpty() && entry.message.media?.visual != true) continue
        if (deleted.isNotEmpty() && entry.ids.any { it in deleted }) continue
        val items = entry.items()
        val visible = items.indices.filter { i ->
            val selected = entry.key == tapped.key && i == index
            val media = items[i]
            media.visual && (selected || (!chosen.ephemeral && !media.ephemeral && !media.spoiler))
        }
        visible.forEachIndexed { order, i ->
            if (entry.key == tapped.key && i == index) start = pages.size
            pages += GalleryPage(items[i], entry.message, order + 1, visible.size)
        }
    }
    return if (start < 0) null else ChatGallery(pages, start)
}
