package app.yougram.feature.chat.data

// Only for the preference picker before the first activeEmojiReactions update.
// The reaction menu always uses the specific message's permissions.
internal val DefaultReactions = (
    "👍 ❤️ 🔥 🥰 👏 😁 🤔 🤯 😱 🤬 😢 🎉 🤩 🤮 💩 🙏 👌 🕊️ 🤡 🥱 🥴 😍 🐳 ❤️‍🔥 🌚 🌭 💯 🤣 ⚡ 🍌 🏆 💔 🤨 " +
    "😐 🍓 🍾 💋 🖕 😈 😴 😭 🤓 👻 👨‍💻 👀 🎃 🙈 😇 😨 🤝 ✍️ 🤗 🫡 🎅 🎄 ☃️ 💅 🤪 🗿 🆒 💘 🙉 🦄 😘 💊 " +
    "🙊 😎 👾 🤷‍♂️ 🤷 🤷‍♀️ 😡 👎"
).split(' ')

internal fun reactionKey(emoji: String): String = emoji.replace("\uFE0F", "")

internal fun pickQuickReaction(preferred: String, allowed: ReactionChoices?): String? {
    if (preferred.isBlank() || preferred == PAID_REACTION) return null
    if (allowed == null) return null
    if (preferred.startsWith("ce:") && allowed.customSets &&
        (preferred.removePrefix("ce:").toLongOrNull() ?: 0L) > 0L
    ) return preferred
    val key = reactionKey(preferred)
    return allowed.items.firstOrNull { reactionKey(it) == key }
}

internal fun reactionStrip(allowed: List<String>, preferred: String): List<String> {
    val key = reactionKey(preferred)
    val standard = allowed.filterNot { it.startsWith("ce:") }.distinctBy(::reactionKey)
    return standard.sortedByDescending { reactionKey(it) == key }
}

internal fun chosenReaction(current: List<ReactionItem>, requested: String): String? =
    current.firstOrNull { it.chosen && reactionKey(it.emoji) == reactionKey(requested) }?.emoji

internal data class ReactorPage(val ids: List<Long>, val nextOffset: String) {
    fun append(page: ReactorPage): ReactorPage = ReactorPage(
        (ids + page.ids).distinct(),
        page.nextOffset.takeUnless { it == nextOffset }.orEmpty(),
    )
}

internal fun ReactionItem.mayLoadSenders(channel: Boolean): Boolean =
    !channel && emoji != PAID_REACTION && canListSenders

internal fun shouldReplayReaction(big: Boolean, selected: String?): Boolean = big && selected != null
