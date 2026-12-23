package app.yougram.feature.chat.data

import dev.g000sha256.tdl.dto.*

/**
 * Категории кэша, которые пользователь может очистить по отдельности.
 * [title] — русский ключ строки интерфейса (переводится через tr).
 */
enum class CacheCategory(val title: String) {
    Photos("Фото"),
    Videos("Видео"),
    Documents("Документы"),
    Music("Музыка"),
    Voice("Голосовые сообщения"),
    Previews("Миниатюры и аватарки"),
    Stickers("Стикеры"),
    Stories("Истории");

    /** Типы файлов TDLib, которые входят в категорию. */
    fun fileTypes(): List<FileType> = when (this) {
        Photos -> listOf(FileTypePhoto())
        Videos -> listOf(FileTypeVideo(), FileTypeVideoNote(), FileTypeAnimation(), FileTypeLivePhotoVideo())
        Documents -> listOf(FileTypeDocument())
        Music -> listOf(FileTypeAudio())
        Voice -> listOf(FileTypeVoiceNote())
        Previews -> listOf(FileTypeThumbnail(), FileTypeProfilePhoto())
        Stickers -> listOf(FileTypeSticker())
        Stories -> listOf(FileTypePhotoStory(), FileTypeVideoStory())
    }

    fun contains(type: FileType): Boolean = fileTypes().any { it.javaClass == type.javaClass }

    companion object {
        fun sizes(byType: List<Pair<FileType, Long>>): Map<CacheCategory, Long> =
            entries.associateWith { c -> byType.filter { (t, _) -> c.contains(t) }.sumOf { it.second } }
    }
}
