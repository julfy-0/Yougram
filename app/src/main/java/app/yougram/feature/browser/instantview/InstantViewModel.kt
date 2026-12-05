package app.yougram.feature.browser.instantview

import android.net.Uri

enum class IvStyle { Bold, Italic, Underline, Strike, Fixed, Marked, Link, Sub, Sup }

data class IvSpan(val start: Int, val end: Int, val style: IvStyle, val url: String? = null)

data class IvText(val text: String, val spans: List<IvSpan> = emptyList()) {
    val isBlank: Boolean get() = text.isBlank()

    companion object {
        val Empty = IvText("")
    }
}

data class IvListItem(val label: String, val blocks: List<IvBlock>)

data class IvRelated(val title: String, val description: String, val url: String)

sealed interface IvBlock {
    data class Title(val text: IvText) : IvBlock
    data class Subtitle(val text: IvText) : IvBlock
    data class Header(val text: IvText, val level: Int) : IvBlock
    data class Kicker(val text: IvText) : IvBlock
    data class AuthorDate(val line: String) : IvBlock
    data class Paragraph(val text: IvText) : IvBlock
    data class Preformatted(val text: IvText) : IvBlock
    data class Footer(val text: IvText) : IvBlock
    data object Divider : IvBlock
    data class Quote(val text: IvText, val credit: IvText, val pull: Boolean) : IvBlock
    data class BlockQuote(val blocks: List<IvBlock>, val credit: IvText) : IvBlock
    data class ListBlock(val items: List<IvListItem>) : IvBlock
    data class Photo(
        val fileId: Int,
        val width: Int,
        val height: Int,
        val caption: IvText,
        val credit: IvText,
    ) : IvBlock
    data class Details(val header: IvText, val blocks: List<IvBlock>, val open: Boolean) : IvBlock
    data class Related(val header: IvText, val items: List<IvRelated>) : IvBlock
    data class Table(val caption: IvText, val rows: List<List<IvText>>) : IvBlock
    /** Видео или анимация (GIF): постер, по нажатию — плеер; [animated] — без звука, зациклено. [thumbFileId] 0 — постера нет. */
    data class Video(
        val fileId: Int,
        val thumbFileId: Int,
        val width: Int,
        val height: Int,
        val caption: IvText,
        val credit: IvText,
        val animated: Boolean,
    ) : IvBlock
    /** Коллаж или слайдшоу: фото и видео, листаются по горизонтали. */
    data class Gallery(val items: List<IvBlock>, val caption: IvText, val slideshow: Boolean) : IvBlock
    /** Сноска: метка и текст. Переход к ней — по якорю из ссылки-сноски в тексте. */
    data class Footnote(val label: IvText, val blocks: List<IvBlock>) : IvBlock
    /** Точка на карте: открывается в приложении карт. */
    data class MapPoint(val latitude: Double, val longitude: Double, val caption: IvText) : IvBlock
    /** Аудиофайл: кнопка воспроизведения и прогресс. */
    data class Audio(
        val fileId: Int,
        val title: String,
        val performer: String,
        val duration: Int,
        val caption: IvText,
        val credit: IvText,
    ) : IvBlock
    /** Встраивание (iframe, соцсети): карточка с постером; [url] пусто — открыть страницу в браузере. */
    data class Embed(
        val url: String,
        val posterFileId: Int,
        val width: Int,
        val height: Int,
        val caption: IvText,
        val credit: IvText,
        /** HTML встраивания (iframe); непусто или [url] непусто — можно показать в WebView по нажатию. */
        val html: String = "",
        val allowScrolling: Boolean = false,
    ) : IvBlock
    /** Встроенная публикация соцсети: автор, дата и текст внутри. */
    data class EmbeddedPost(
        val author: String,
        val date: String,
        val blocks: List<IvBlock>,
        val url: String,
        val caption: IvText,
        val credit: IvText,
    ) : IvBlock
    /** Видео, встраивания, карты и т. п.: заглушка со ссылкой «Открыть в браузере». */
    data class Unsupported(val label: String) : IvBlock
}

/** [anchors]: имя якоря (в нижнем регистре) → индекс блока верхнего уровня, к которому надо прокрутить. */
data class InstantViewPage(
    val url: String,
    val title: String,
    val blocks: List<IvBlock>,
    val anchors: Map<String, Int> = emptyMap(),
)

/** Сайты, где Instant View запрашиваем из сети; для остальных берём только уже закэшированный в TDLib. */
fun isInstantViewHost(url: String): Boolean {
    val host = runCatching { Uri.parse(url).host }.getOrNull()?.lowercase() ?: return false
    return host == "telegra.ph" || host == "graph.org" || host == "te.legra.ph"
}
