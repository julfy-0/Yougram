package app.yougram.feature.chat.data

sealed interface PreviewAuthor {
    data object Self : PreviewAuthor
    data class Peer(val key: Long) : PreviewAuthor
}

internal fun MessageItem.previewAuthor(group: Boolean, channel: Boolean): PreviewAuthor? = when {
    channel || channelPost || isService || summary.isBlank() -> null
    isOutgoing -> PreviewAuthor.Self
    !group -> null
    else -> senderKey?.takeUnless { it == chatId || it == 0L }?.let { PreviewAuthor.Peer(it) }
}

internal fun shortPreviewName(name: String): String {
    val clean = name.replace('\n', ' ').replace('\r', ' ').trim()
    if (clean.codePointCount(0, clean.length) <= 14) return clean
    return clean.substring(0, clean.offsetByCodePoints(0, 13)).trimEnd() + "…"
}
