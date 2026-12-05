package app.yougram.feature.browser.instantview

import dev.g000sha256.tdl.dto.*
import java.text.DateFormat
import java.util.Date

// Все обращения к DTO TDLib для Instant View собраны в этом файле: при расхождении имён править только его.

private fun <T> Array<out T?>?.items(): List<T> = this?.filterNotNull().orEmpty()
private fun <T> Iterable<T?>?.items(): List<T> = this?.filterNotNull().orEmpty()

/** Якоря, найденные при разборе текущего блока верхнего уровня (имена в нижнем регистре). */
private val anchorSink = ThreadLocal<MutableList<String>?>()

private class RichBuilder {
    val sb = StringBuilder()
    val spans = mutableListOf<IvSpan>()
}

private inline fun RichBuilder.span(style: IvStyle, url: String?, body: () -> Unit) {
    val start = sb.length
    body()
    if (sb.length > start) spans += IvSpan(start, sb.length, style, url)
}

private fun RichBuilder.append(t: RichText?) {
    when (t) {
        null -> Unit
        is RichTextPlain -> sb.append(t.text)
        is RichTexts -> t.texts.items().forEach { append(it) }
        is RichTextBold -> span(IvStyle.Bold, null) { append(t.text) }
        is RichTextItalic -> span(IvStyle.Italic, null) { append(t.text) }
        is RichTextUnderline -> span(IvStyle.Underline, null) { append(t.text) }
        is RichTextStrikethrough -> span(IvStyle.Strike, null) { append(t.text) }
        is RichTextFixed -> span(IvStyle.Fixed, null) { append(t.text) }
        is RichTextMarked -> span(IvStyle.Marked, null) { append(t.text) }
        is RichTextUrl -> span(IvStyle.Link, t.url) { append(t.text) }
        is RichTextEmailAddress -> span(IvStyle.Link, "mailto:" + t.emailAddress) { append(t.text) }
        is RichTextPhoneNumber -> span(IvStyle.Link, "tel:" + t.phoneNumber) { append(t.text) }
        is RichTextSubscript -> span(IvStyle.Sub, null) { append(t.text) }
        is RichTextSuperscript -> span(IvStyle.Sup, null) { append(t.text) }
        is RichTextAnchor -> {
            if (t.name.isNotEmpty()) anchorSink.get()?.add(t.name.lowercase())
        }
        // Ссылка на якорь страницы: «iv-anchor:имя»; без имени остаётся обычная ссылка.
        is RichTextAnchorLink -> {
            val target = if (t.anchorName.isNotEmpty()) "iv-anchor:" + t.anchorName.lowercase() else t.url
            if (target.isNotEmpty()) span(IvStyle.Link, target) { append(t.text) } else append(t.text)
        }
        // У RichTextReference в этой версии TDLib нет ни url, ни anchorName: показываем только текст.
        is RichTextReference -> append(t.text)
        else -> Unit
    }
}

private fun rich(t: RichText?): IvText {
    val b = RichBuilder()
    b.append(t)
    return IvText(b.sb.toString(), b.spans)
}

private fun mapBlocks(blocks: Array<out PageBlock?>?): List<IvBlock> = blocks.items().flatMap { mapBlock(it) }

private fun mapBlocks(blocks: Iterable<PageBlock?>?): List<IvBlock> = blocks.items().flatMap { mapBlock(it) }

private fun photoBlock(photo: Photo?, caption: PageBlockCaption?): List<IvBlock> {
    val best = photo?.sizes.items().maxByOrNull { it.width * it.height } ?: return emptyList()
    val file = best.photo ?: return emptyList()
    return listOf(
        IvBlock.Photo(
            fileId = file.id,
            width = best.width,
            height = best.height,
            caption = rich(caption?.text),
            credit = rich(caption?.credit),
        ),
    )
}

private fun videoBlock(fileId: Int, thumbFileId: Int, width: Int, height: Int, caption: PageBlockCaption?, animated: Boolean): List<IvBlock> =
    if (fileId == 0) emptyList()
    else listOf(IvBlock.Video(fileId, thumbFileId, width, height, rich(caption?.text), rich(caption?.credit), animated))

private fun gallery(blocks: Array<out PageBlock?>?, caption: PageBlockCaption?, slideshow: Boolean): List<IvBlock> {
    val items = mapBlocks(blocks).filter { it is IvBlock.Photo || it is IvBlock.Video }
    return when {
        items.isEmpty() -> emptyList()
        items.size == 1 -> items
        else -> listOf(IvBlock.Gallery(items, rich(caption?.text), slideshow))
    }
}

private fun one(block: IvBlock, text: IvText): List<IvBlock> = if (text.isBlank) emptyList() else listOf(block)

private fun mapBlock(b: PageBlock?): List<IvBlock> = when (b) {
    is PageBlockTitle -> rich(b.title).let { one(IvBlock.Title(it), it) }
    is PageBlockSubtitle -> rich(b.subtitle).let { one(IvBlock.Subtitle(it), it) }
    is PageBlockKicker -> rich(b.kicker).let { one(IvBlock.Kicker(it), it) }
    is PageBlockHeader -> rich(b.header).let { one(IvBlock.Header(it, 1), it) }
    is PageBlockSubheader -> rich(b.subheader).let { one(IvBlock.Header(it, 2), it) }
    is PageBlockParagraph -> rich(b.text).let { one(IvBlock.Paragraph(it), it) }
    is PageBlockPreformatted -> rich(b.text).let { one(IvBlock.Preformatted(it), it) }
    is PageBlockFooter -> rich(b.footer).let { one(IvBlock.Footer(it), it) }
    is PageBlockDivider -> listOf(IvBlock.Divider)
    is PageBlockAuthorDate -> {
        val author = rich(b.author).text.trim()
        val date = if (b.publishDate > 0) {
            DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(b.publishDate * 1000L))
        } else ""
        val line = listOf(author, date).filter { it.isNotEmpty() }.joinToString(" · ")
        if (line.isEmpty()) emptyList() else listOf(IvBlock.AuthorDate(line))
    }
    is PageBlockBlockQuote -> mapBlocks(b.blocks).let { inner ->
        if (inner.isEmpty()) emptyList() else listOf(IvBlock.BlockQuote(inner, rich(b.credit)))
    }
    is PageBlockPullQuote -> rich(b.text).let { one(IvBlock.Quote(it, rich(b.credit), pull = true), it) }
    is PageBlockList -> {
        val items = b.items.items().map { IvListItem(it.label.orEmpty(), mapBlocks(it.blocks)) }
        if (items.isEmpty()) emptyList() else listOf(IvBlock.ListBlock(items))
    }
    is PageBlockPhoto -> photoBlock(b.photo, b.caption)
    is PageBlockCover -> mapBlock(b.cover)
    is PageBlockCollage -> gallery(b.blocks, b.caption, slideshow = false)
    is PageBlockSlideshow -> gallery(b.blocks, b.caption, slideshow = true)
    is PageBlockAnchor -> {
        if (b.name.isNotEmpty()) anchorSink.get()?.add(b.name.lowercase())
        emptyList()
    }
    is PageBlockDetails -> listOf(IvBlock.Details(rich(b.header), mapBlocks(b.blocks), b.isOpen))
    is PageBlockRelatedArticles -> {
        val items = b.articles.items().map {
            IvRelated(it.title.orEmpty(), it.description.orEmpty(), it.url.orEmpty())
        }.filter { it.url.isNotEmpty() }
        if (items.isEmpty()) emptyList() else listOf(IvBlock.Related(rich(b.header), items))
    }
    is PageBlockTable -> {
        val rows = b.cells.items().map { row -> row.items().map { rich(it.text) } }
        if (rows.isEmpty()) emptyList() else listOf(IvBlock.Table(rich(b.caption), rows))
    }
    is PageBlockVideo -> b.video?.let {
        videoBlock(it.video.id, it.thumbnail?.file?.id ?: 0, it.width, it.height, b.caption, animated = false)
    } ?: listOf(IvBlock.Unsupported("Видео"))
    is PageBlockAnimation -> b.animation?.let {
        videoBlock(it.animation.id, it.thumbnail?.file?.id ?: 0, it.width, it.height, b.caption, animated = true)
    } ?: listOf(IvBlock.Unsupported("Анимация"))
    is PageBlockAudio -> b.audio?.let {
        listOf(
            IvBlock.Audio(
                fileId = it.audio.id,
                title = it.title.orEmpty().ifBlank { it.fileName.orEmpty() },
                performer = it.performer.orEmpty(),
                duration = it.duration,
                caption = rich(b.caption?.text),
                credit = rich(b.caption?.credit),
            ),
        )
    } ?: listOf(IvBlock.Unsupported("Аудио"))
    // Встраивание (iframe, твит, видео сайта): карточка с постером; WebView поднимается только после нажатия «Показать».
    is PageBlockEmbedded -> {
        val poster = b.posterPhoto?.sizes.items().maxByOrNull { it.width * it.height }
        if (b.url.isNullOrEmpty() && b.html.isNullOrEmpty() && poster == null) listOf(IvBlock.Unsupported("Встроенное содержимое"))
        else listOf(
            IvBlock.Embed(
                url = b.url.orEmpty(),
                posterFileId = poster?.photo?.id ?: 0,
                width = if (b.width > 0) b.width else poster?.width ?: 0,
                height = if (b.height > 0) b.height else poster?.height ?: 0,
                caption = rich(b.caption?.text),
                credit = rich(b.caption?.credit),
                html = b.html.orEmpty(),
                allowScrolling = b.allowScrolling,
            ),
        )
    }
    is PageBlockEmbeddedPost -> {
        val inner = mapBlocks(b.blocks)
        val date = if (b.date > 0) DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(b.date * 1000L)) else ""
        if (inner.isEmpty() && b.author.isNullOrEmpty()) listOf(IvBlock.Unsupported("Встроенная публикация"))
        else listOf(IvBlock.EmbeddedPost(b.author.orEmpty(), date, inner, b.url.orEmpty(), rich(b.caption?.text), rich(b.caption?.credit)))
    }
    is PageBlockMap -> listOf(IvBlock.MapPoint(b.location.latitude, b.location.longitude, rich(b.caption?.text)))
    else -> emptyList()
}

internal fun mapInstantView(url: String, iv: WebPageInstantView): InstantViewPage {
    val blocks = mutableListOf<IvBlock>()
    val anchors = mutableMapOf<String, Int>()
    val found = mutableListOf<String>()
    anchorSink.set(found)
    try {
        for (pb in iv.blocks.items()) {
            found.clear()
            val before = blocks.size
            blocks += mapBlock(pb)
            // Якорь указывает на блок, в котором он найден; пустой блок (PageBlockAnchor) — на следующий.
            val target = if (blocks.size > before) before else blocks.size
            for (name in found) anchors.putIfAbsent(name, target)
        }
    } finally {
        anchorSink.remove()
    }
    val title = (blocks.firstOrNull { it is IvBlock.Title } as? IvBlock.Title)?.text?.text.orEmpty()
    return InstantViewPage(url = url, title = title, blocks = blocks, anchors = anchors)
}
