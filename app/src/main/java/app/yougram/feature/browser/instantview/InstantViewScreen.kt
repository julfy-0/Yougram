package app.yougram.feature.browser.instantview

import app.yougram.core.ui.motionBlurHorizontal
import app.yougram.core.ui.motionBlurVertical
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.unit.em
import app.yougram.feature.chat.ui.AudioPlayback
import app.yougram.feature.chat.ui.LoopingVideo
import app.yougram.feature.chat.ui.VideoViewerDialog
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.runtime.DisposableEffect
import app.yougram.core.di.AppContainer
import app.yougram.core.i18n.Text
import app.yougram.core.i18n.tr
import app.yougram.core.ui.component.rememberFileBitmap
import app.yougram.feature.chat.data.FileState

/** Экран Instant View: статья страницы, разобранная TDLib, в нативной вёрстке. */
@Composable
fun InstantViewScreen(
    container: AppContainer,
    url: String,
    onClose: () -> Unit,
    onOpenInBrowser: (String) -> Unit,
    onOpenLink: (String) -> Unit,
) {
    val repo = container.chatRepository
    var page by remember(url) { mutableStateOf(repo.cachedInstantView(url)) }
    var failed by remember(url) { mutableStateOf(false) }
    LaunchedEffect(url) {
        if (page == null) {
            page = runCatching { repo.loadInstantView(url, onlyLocal = false) }.getOrNull()
            failed = page == null
        }
    }

    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val currentPage by rememberUpdatedState(page)
    // Ссылки-якоря («iv-anchor:имя» и «#имя» этой же страницы) прокручивают статью, остальные открываются как обычно.
    val handle: (String) -> Unit = remember(url) {
        { u ->
            val name = when {
                u.startsWith("iv-anchor:") -> u.removePrefix("iv-anchor:")
                '#' in u && u.substringBefore('#') == url -> u.substringAfter('#')
                else -> null
            }
            if (name == null) {
                onOpenLink(u)
            } else {
                val index = currentPage?.anchors?.get(name.lowercase())
                if (index != null) scope.launch { listState.animateScrollToItem(index) }
                else if (!u.startsWith("iv-anchor:")) onOpenLink(u)
            }
        }
    }

    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val barHeight = topInset + 56.dp

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        val p = page
        when {
            p != null -> LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize().motionBlurVertical(),
                contentPadding = PaddingValues(
                    start = 20.dp, end = 20.dp,
                    top = barHeight + 8.dp, bottom = bottomInset + 32.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(p.blocks) { block -> IvBlockView(block, container, handle, onOpenInBrowser, url) }
            }
            failed -> Column(
                Modifier.fillMaxSize().padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("Не удалось загрузить статью", style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = { onOpenInBrowser(url) }) { Text("Открыть в браузере") }
            }
            else -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                androidx.compose.material3.CircularProgressIndicator()
            }
        }
        Row(
            Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background)
                .padding(top = topInset)
                .height(56.dp)
                .padding(start = 4.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onClose) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("Назад"))
            }
            Text(
                page?.title.orEmpty(),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
            TextButton(onClick = { onOpenInBrowser(url) }) { Text("В браузере") }
        }
    }
}

@Composable
private fun annotated(t: IvText, onOpen: (String) -> Unit): AnnotatedString {
    val linkColor = MaterialTheme.colorScheme.primary
    val markColor = MaterialTheme.colorScheme.tertiaryContainer
    val fixedBg = MaterialTheme.colorScheme.surfaceVariant
    return remember(t, linkColor, markColor, fixedBg, onOpen) {
        buildAnnotatedString {
            append(t.text)
            for (s in t.spans) {
                val start = s.start.coerceIn(0, t.text.length)
                val end = s.end.coerceIn(start, t.text.length)
                if (end <= start) continue
                when (s.style) {
                    IvStyle.Bold -> addStyle(SpanStyle(fontWeight = FontWeight.Bold), start, end)
                    IvStyle.Italic -> addStyle(SpanStyle(fontStyle = FontStyle.Italic), start, end)
                    IvStyle.Underline -> addStyle(SpanStyle(textDecoration = TextDecoration.Underline), start, end)
                    IvStyle.Strike -> addStyle(SpanStyle(textDecoration = TextDecoration.LineThrough), start, end)
                    IvStyle.Fixed -> addStyle(SpanStyle(fontFamily = FontFamily.Monospace, background = fixedBg), start, end)
                    IvStyle.Marked -> addStyle(SpanStyle(background = markColor), start, end)
                    IvStyle.Sub -> addStyle(SpanStyle(baselineShift = BaselineShift.Subscript, fontSize = 0.75.em), start, end)
                    IvStyle.Sup -> addStyle(SpanStyle(baselineShift = BaselineShift.Superscript, fontSize = 0.75.em), start, end)
                    IvStyle.Link -> {
                        val url = s.url
                        if (!url.isNullOrEmpty()) {
                            addLink(
                                LinkAnnotation.Clickable(
                                    tag = "url",
                                    styles = TextLinkStyles(
                                        SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline),
                                    ),
                                    linkInteractionListener = { onOpen(url) },
                                ),
                                start, end,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IvBlockView(
    block: IvBlock,
    container: AppContainer,
    onOpen: (String) -> Unit,
    onOpenInBrowser: (String) -> Unit,
    pageUrl: String,
) {
    val cs = MaterialTheme.colorScheme
    val ty = MaterialTheme.typography
    val body = ty.bodyLarge.copy(fontSize = 18.sp, lineHeight = 28.sp)
    val muted = cs.onSurfaceVariant
    when (block) {
        is IvBlock.Title -> Text(annotated(block.text, onOpen), style = ty.headlineMedium, fontWeight = FontWeight.Bold)
        is IvBlock.Subtitle -> Text(annotated(block.text, onOpen), style = ty.titleMedium, color = muted)
        is IvBlock.Kicker -> Text(annotated(block.text, onOpen), style = ty.labelLarge, color = cs.primary)
        is IvBlock.Header -> Text(
            annotated(block.text, onOpen),
            style = if (block.level == 1) ty.titleLarge else ty.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 8.dp),
        )
        is IvBlock.AuthorDate -> Text(block.line, style = ty.bodyMedium, color = muted)
        is IvBlock.Paragraph -> Text(annotated(block.text, onOpen), style = body)
        is IvBlock.Footer -> Text(annotated(block.text, onOpen), style = ty.bodySmall, color = muted)
        is IvBlock.Preformatted -> Box(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(cs.surfaceVariant)
                .motionBlurHorizontal().horizontalScroll(rememberScrollState()).padding(12.dp),
        ) {
            Text(
                annotated(block.text, onOpen),
                style = ty.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                softWrap = false,
            )
        }
        IvBlock.Divider -> HorizontalDivider(Modifier.padding(vertical = 8.dp))
        is IvBlock.Quote -> Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
            if (!block.pull) {
                Box(Modifier.width(3.dp).fillMaxHeight().background(cs.primary))
                Spacer(Modifier.width(12.dp))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    annotated(block.text, onOpen),
                    style = if (block.pull) ty.titleLarge else body,
                    fontStyle = FontStyle.Italic,
                )
                if (!block.credit.isBlank) Text(annotated(block.credit, onOpen), style = ty.bodySmall, color = muted)
            }
        }
        is IvBlock.BlockQuote -> Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
            Box(Modifier.width(3.dp).fillMaxHeight().background(cs.primary))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                block.blocks.forEach { IvBlockView(it, container, onOpen, onOpenInBrowser, pageUrl) }
                if (!block.credit.isBlank) Text(annotated(block.credit, onOpen), style = ty.bodySmall, color = muted)
            }
        }
        is IvBlock.ListBlock -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (item in block.items) {
                Row {
                    Text(item.label.ifBlank { "•" }, style = body, modifier = Modifier.width(28.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        item.blocks.forEach { IvBlockView(it, container, onOpen, onOpenInBrowser, pageUrl) }
                    }
                }
            }
        }
        is IvBlock.Photo -> IvPhoto(block, container, onOpen)
        is IvBlock.Video -> IvVideo(block, container, onOpen)
        is IvBlock.Gallery -> Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val pager = rememberPagerState { block.items.size }
            HorizontalPager(pager, Modifier.fillMaxWidth().motionBlurHorizontal(), pageSpacing = 12.dp) { i ->
                IvBlockView(block.items[i], container, onOpen, onOpenInBrowser, pageUrl)
            }
            Text(
                "${pager.currentPage + 1} / ${block.items.size}",
                style = ty.labelMedium, color = muted, modifier = Modifier.align(Alignment.CenterHorizontally),
            )
            if (!block.caption.isBlank) Text(annotated(block.caption, onOpen), style = ty.bodySmall, color = muted)
        }
        is IvBlock.Footnote -> Row(Modifier.fillMaxWidth()) {
            Text(block.label.text.ifBlank { "•" }, style = ty.bodyMedium, color = muted, modifier = Modifier.width(28.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                block.blocks.forEach { IvBlockView(it, container, onOpen, onOpenInBrowser, pageUrl) }
            }
        }
        is IvBlock.MapPoint -> {
            val context = LocalContext.current
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(cs.surfaceVariant).clickable {
                    val uri = android.net.Uri.parse("geo:${block.latitude},${block.longitude}?q=${block.latitude},${block.longitude}")
                    runCatching { context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, uri).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
                }.padding(12.dp),
            ) {
                Text("Карта: %.5f, %.5f".format(block.latitude, block.longitude), style = ty.bodyMedium)
                if (!block.caption.isBlank) Text(annotated(block.caption, onOpen), style = ty.bodySmall, color = muted)
                Text("Открыть на карте", style = ty.labelLarge, color = cs.primary)
            }
        }
        is IvBlock.Details -> {
            var open by remember(block) { mutableStateOf(block.open) }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    Modifier.fillMaxWidth().clickable { open = !open }.padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(if (open) "▾" else "▸", style = body, modifier = Modifier.width(24.dp))
                    Text(annotated(block.header, onOpen), style = body, fontWeight = FontWeight.SemiBold)
                }
                if (open) block.blocks.forEach { IvBlockView(it, container, onOpen, onOpenInBrowser, pageUrl) }
            }
        }
        is IvBlock.Related -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (!block.header.isBlank) Text(annotated(block.header, onOpen), style = ty.titleMedium, fontWeight = FontWeight.Bold)
            for (a in block.items) {
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(cs.surfaceVariant)
                        .clickable { onOpen(a.url) }.padding(12.dp),
                ) {
                    if (a.title.isNotBlank()) Text(a.title, style = ty.titleSmall, fontWeight = FontWeight.SemiBold)
                    if (a.description.isNotBlank()) Text(a.description, style = ty.bodySmall, color = muted, maxLines = 3)
                }
            }
        }
        is IvBlock.Table -> Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (!block.caption.isBlank) Text(annotated(block.caption, onOpen), style = ty.titleSmall, fontWeight = FontWeight.SemiBold)
            Column(Modifier.motionBlurHorizontal().horizontalScroll(rememberScrollState())) {
                for (row in block.rows) {
                    Row {
                        for (cell in row) {
                            Text(
                                annotated(cell, onOpen),
                                style = ty.bodyMedium,
                                modifier = Modifier.width(140.dp).padding(horizontal = 6.dp, vertical = 4.dp),
                            )
                        }
                    }
                    HorizontalDivider()
                }
            }
        }
        is IvBlock.Audio -> IvAudio(block, container, onOpen)
        is IvBlock.Embed -> IvEmbed(block, container, onOpen, onOpenInBrowser, pageUrl)
        is IvBlock.EmbeddedPost -> Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(cs.surfaceVariant)
                .then(if (block.url.isNotEmpty()) Modifier.clickable { onOpen(block.url) } else Modifier)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            val head = listOf(block.author, block.date).filter { it.isNotEmpty() }.joinToString(" · ")
            if (head.isNotEmpty()) Text(head, style = ty.titleSmall, fontWeight = FontWeight.SemiBold)
            block.blocks.forEach { IvBlockView(it, container, onOpen, onOpenInBrowser, pageUrl) }
            if (!block.caption.isBlank) Text(annotated(block.caption, onOpen), style = ty.bodySmall, color = muted)
            if (!block.credit.isBlank) Text(annotated(block.credit, onOpen), style = ty.labelSmall, color = muted)
            if (block.url.isNotEmpty()) Text("Открыть оригинал", style = ty.labelLarge, color = cs.primary)
        }
        is IvBlock.Unsupported -> Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(cs.surfaceVariant)
                .clickable { onOpenInBrowser(pageUrl) }.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(block.label, style = ty.bodyMedium, modifier = Modifier.weight(1f))
            Text("Открыть в браузере", style = ty.labelLarge, color = cs.primary)
        }
    }
}

@Composable
private fun IvPhoto(block: IvBlock.Photo, container: AppContainer, onOpen: (String) -> Unit) {
    val repo = container.chatRepository
    val state by repo.fileState(block.fileId).collectAsState(initial = FileState())
    LaunchedEffect(block.fileId) { repo.autoDownload(block.fileId) }
    val bitmap = rememberFileBitmap(state.path, 1600)
    val ratio = if (block.width > 0 && block.height > 0) block.width.toFloat() / block.height else 1.5f
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            Modifier.fillMaxWidth().aspectRatio(ratio).clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            if (bitmap != null) {
                Image(bitmap, contentDescription = null, contentScale = ContentScale.FillWidth, modifier = Modifier.fillMaxSize())
            }
        }
        if (!block.caption.isBlank) {
            Text(annotated(block.caption, onOpen), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (!block.credit.isBlank) {
            Text(annotated(block.credit, onOpen), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Видео или GIF: постер с кнопкой; GIF сразу играет без звука, видео по нажатию открывается в плеере. */
@Composable
private fun IvVideo(block: IvBlock.Video, container: AppContainer, onOpen: (String) -> Unit) {
    val repo = container.chatRepository
    val thumbFlow = remember(block.thumbFileId) { if (block.thumbFileId != 0) repo.fileState(block.thumbFileId) else emptyFlow() }
    val thumb by thumbFlow.collectAsState(initial = FileState())
    val videoState by remember(block.fileId) { repo.fileState(block.fileId) }.collectAsState(initial = FileState())
    var play by remember(block.fileId) { mutableStateOf(false) }
    LaunchedEffect(block.thumbFileId) { if (block.thumbFileId != 0) repo.autoDownload(block.thumbFileId) }
    LaunchedEffect(block.fileId, play) { if (play) repo.download(block.fileId) else if (block.animated) repo.autoDownload(block.fileId) }
    val poster = rememberFileBitmap(thumb.path, 1200)
    val ratio = if (block.width > 0 && block.height > 0) block.width.toFloat() / block.height else 16f / 9f
    val path = videoState.path
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            Modifier.fillMaxWidth().aspectRatio(ratio).clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .clickable(enabled = !block.animated) { play = true },
            contentAlignment = Alignment.Center,
        ) {
            if (poster != null) Image(poster, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            when {
                block.animated && path != null -> LoopingVideo(path, Modifier.fillMaxSize(), muted = true, crop = false)
                play && path == null -> androidx.compose.material3.CircularProgressIndicator()
                !block.animated -> Icon(Icons.Filled.PlayArrow, contentDescription = tr("Воспроизвести"), modifier = Modifier.size(56.dp), tint = Color.White)
            }
        }
        if (!block.caption.isBlank) {
            Text(annotated(block.caption, onOpen), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (!block.credit.isBlank) {
            Text(annotated(block.credit, onOpen), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    if (play && !block.animated && path != null) VideoViewerDialog(path, onDismiss = { play = false })
}

private fun audioTime(sec: Int): String = "%d:%02d".format(sec / 60, sec % 60)

/** Аудио: кнопка воспроизведения, название, исполнитель и полоса прогресса; играет через общий [AudioPlayback]. */
@Composable
private fun IvAudio(block: IvBlock.Audio, container: AppContainer, onOpen: (String) -> Unit) {
    val repo = container.chatRepository
    val fileState by remember(block.fileId) { repo.fileState(block.fileId) }.collectAsState(initial = FileState())
    val current by AudioPlayback.current.collectAsState()
    val playing by AudioPlayback.playing.collectAsState()
    val progress by AudioPlayback.progress.collectAsState()
    val mine = current == block.fileId
    var wantPlay by remember(block.fileId) { mutableStateOf(false) }
    val path = fileState.path
    LaunchedEffect(wantPlay) { if (wantPlay) repo.download(block.fileId) }
    // Файл скачался после нажатия — запускаем воспроизведение.
    LaunchedEffect(wantPlay, path) {
        if (wantPlay && path != null) {
            wantPlay = false
            AudioPlayback.toggle(block.fileId, path)
        }
    }
    LaunchedEffect(mine, playing) {
        while (mine && playing) {
            AudioPlayback.tick()
            kotlinx.coroutines.delay(200)
        }
    }
    val cs = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(cs.surfaceVariant).padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            IconButton(onClick = {
                if (path != null) AudioPlayback.toggle(block.fileId, path) else wantPlay = true
            }) {
                if (wantPlay && path == null) androidx.compose.material3.CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
                else Icon(
                    if (mine && playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = tr(if (mine && playing) "Пауза" else "Воспроизвести"),
                    tint = cs.primary,
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(block.title.ifBlank { "Аудио" }, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1)
                val sub = listOf(block.performer, if (block.duration > 0) audioTime(block.duration) else "").filter { it.isNotEmpty() }.joinToString(" · ")
                if (sub.isNotEmpty()) Text(sub, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, maxLines = 1)
                if (mine) androidx.compose.material3.LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
            }
        }
        if (!block.caption.isBlank) Text(annotated(block.caption, onOpen), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
        if (!block.credit.isBlank) Text(annotated(block.credit, onOpen), style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
    }
}

/** Встраивание: постер (если есть) и ссылка; нажатие открывает адрес встраивания, а без него — страницу в браузере. */
@Composable
private fun IvEmbed(
    block: IvBlock.Embed,
    container: AppContainer,
    onOpen: (String) -> Unit,
    onOpenInBrowser: (String) -> Unit,
    pageUrl: String,
) {
    val repo = container.chatRepository
    val posterFlow = remember(block.posterFileId) { if (block.posterFileId != 0) repo.fileState(block.posterFileId) else emptyFlow() }
    val poster by posterFlow.collectAsState(initial = FileState())
    LaunchedEffect(block.posterFileId) { if (block.posterFileId != 0) repo.autoDownload(block.posterFileId) }
    val bitmap = rememberFileBitmap(poster.path, 1200)
    val cs = MaterialTheme.colorScheme
    val ratio = if (block.width > 0 && block.height > 0) block.width.toFloat() / block.height else 16f / 9f
    var live by remember(block) { mutableStateOf(false) }
    val canEmbed = block.html.isNotEmpty() || block.url.startsWith("https://")
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (live && canEmbed) {
            IvEmbedWeb(block, ratio, pageUrl, onOpen)
        } else Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(cs.surfaceVariant)
                .clickable {
                    if (canEmbed) live = true
                    else if (block.url.isNotEmpty()) onOpen(block.url) else onOpenInBrowser(pageUrl)
                },
        ) {
            if (block.posterFileId != 0) {
                Box(Modifier.fillMaxWidth().aspectRatio(ratio), contentAlignment = Alignment.Center) {
                    if (bitmap != null) Image(bitmap, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(48.dp), tint = Color.White)
                }
            }
            Column(Modifier.padding(12.dp)) {
                Text("Встроенное содержимое", style = MaterialTheme.typography.bodyMedium)
                if (block.url.isNotEmpty()) Text(block.url, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, maxLines = 1)
                Text(if (canEmbed) "Показать" else "Открыть", style = MaterialTheme.typography.labelLarge, color = cs.primary)
            }
        }
        if (live && block.url.isNotEmpty()) {
            TextButton(onClick = { onOpen(block.url) }) { Text("Открыть в браузере") }
        }
        if (!block.caption.isBlank) Text(annotated(block.caption, onOpen), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
        if (!block.credit.isBlank) Text(annotated(block.credit, onOpen), style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
    }
}

/** WebView для встраивания: грузится только по нажатию; уход на другие страницы перехватывается и открывается снаружи. */
@Composable
private fun IvEmbedWeb(block: IvBlock.Embed, ratio: Float, pageUrl: String, onOpen: (String) -> Unit) {
    val openState = rememberUpdatedState(onOpen)
    var webRef by remember { mutableStateOf<android.webkit.WebView?>(null) }
    DisposableEffect(Unit) {
        onDispose {
            webRef?.let { w -> w.stopLoading(); w.loadUrl("about:blank"); w.destroy() }
            webRef = null
        }
    }
    AndroidView(
        modifier = Modifier.fillMaxWidth().aspectRatio(ratio).clip(RoundedCornerShape(12.dp)),
        factory = { ctx ->
            android.webkit.WebView(ctx).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.allowFileAccess = false
                settings.allowContentAccess = false
                settings.mediaPlaybackRequiresUserGesture = true
                settings.mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
                isVerticalScrollBarEnabled = block.allowScrolling
                isHorizontalScrollBarEnabled = block.allowScrolling
                setBackgroundColor(android.graphics.Color.TRANSPARENT)
                webViewClient = object : android.webkit.WebViewClient() {
                    override fun shouldOverrideUrlLoading(view: android.webkit.WebView, request: android.webkit.WebResourceRequest): Boolean {
                        // Переходы по нажатию пользователя уходят наружу; загрузка самого встраивания и его подресурсов — внутри.
                        if (request.hasGesture() && request.isForMainFrame) {
                            openState.value(request.url.toString())
                            return true
                        }
                        return false
                    }
                }
                val base = block.url.ifEmpty { pageUrl }.takeIf { it.startsWith("https://") }
                if (block.html.isNotEmpty()) loadDataWithBaseURL(base, block.html, "text/html", "utf-8", null)
                else loadUrl(block.url)
                webRef = this
            }
        },
    )
}
