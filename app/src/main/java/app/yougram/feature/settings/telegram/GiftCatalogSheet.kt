package app.yougram.feature.settings.telegram

import app.yougram.feature.settings.component.CheckSwitch
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.yougram.core.i18n.Text
import app.yougram.core.i18n.tr
import app.yougram.feature.chat.data.ChatRepository
import app.yougram.feature.chat.data.GiftOffer
import app.yougram.feature.chat.ui.GiftArtwork
import app.yougram.feature.chat.ui.GiftBackground
import androidx.compose.material.icons.rounded.Star
import androidx.compose.ui.draw.clip
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun GiftCatalogSheet(
    repository: ChatRepository, userId: Long, name: String, onBack: () -> Unit,
    onDismiss: () -> Unit, onOpenChat: (Long) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var offers by remember { mutableStateOf<List<GiftOffer>?>(null) }
    var selected by remember { mutableStateOf<GiftOffer?>(null) }
    var premium by remember { mutableStateOf(false) }
    var maxCaption by remember { mutableIntStateOf(0) }
    var refresh by remember { mutableIntStateOf(0) }
    var error by remember { mutableStateOf<String?>(null) }
    var sending by remember { mutableStateOf(false) }
    var sent by remember { mutableStateOf(false) }
    var caption by remember { mutableStateOf("") }
    var privateSender by remember { mutableStateOf(true) }
    val scheme = MaterialTheme.colorScheme
    val reduced = app.yougram.core.ui.rememberReduceMotion()
    LaunchedEffect(repository, refresh) {
        offers = null
        error = null
        try {
            premium = repository.isPremium()
            maxCaption = repository.giftCaptionLimit()
            offers = repository.availableGifts()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            error = tr("Не удалось загрузить подарки")
            offers = emptyList()
        }
    }
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true,
        confirmValueChange = { !sending || it != SheetValue.Hidden })
    ModalBottomSheet(onDismissRequest = { if (!sending) onDismiss() }, sheetState = sheet) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            val offer = selected
            Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                if (!sent) IconButton(enabled = !sending, onClick = {
                    if (offer == null) onBack() else {
                        selected = null
                        error = null
                        refresh++
                    }
                }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, tr("Назад")) }
                Column(Modifier.weight(1f)) {
                    Text(name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleLarge)
                    Text("ID $userId", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                }
            }
            if (offer == null) {
                when {
                    offers == null -> CircularProgressIndicator(Modifier.padding(28.dp))
                    offers.isNullOrEmpty() -> {
                        Text(error ?: tr("Сейчас нет доступных подарков"))
                        TextButton(onClick = { refresh++ }) { Text("Обновить") }
                    }
                    else -> LazyVerticalGrid(GridCells.Adaptive(98.dp), Modifier.fillMaxWidth().heightIn(max = 480.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp),
                        contentPadding = PaddingValues(bottom = 16.dp)) {
                        items(offers.orEmpty(), key = { it.id }) { item ->
                            Surface(onClick = { selected = item }, shape = RoundedCornerShape(22.dp),
                                color = scheme.surfaceContainerHigh) {
                                GiftBackground(repository, item.backdrop, Modifier.fillMaxWidth()) {
                                    Column(Modifier.align(Alignment.Center).padding(8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally) {
                                        GiftArtwork(repository, item.sticker, Modifier.size(82.dp))
                                        Row(Modifier.background(scheme.surfaceContainerLowest, CircleShape)
                                            .padding(horizontal = 10.dp, vertical = 4.dp),
                                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                                            verticalAlignment = Alignment.CenterVertically) {
                                            if (item.premium && !premium) Icon(Icons.Rounded.Lock,
                                                tr("Нужен Telegram Premium"), Modifier.size(15.dp))
                                            Icon(Icons.Rounded.Star, null, Modifier.size(16.dp),
                                                tint = androidx.compose.ui.graphics.Color(0xFFFFB300))
                                            Text(item.stars.toString(), style = MaterialTheme.typography.labelLarge)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    val scale = remember(offer) { Animatable(if (reduced) 1f else 0.62f) }
                    LaunchedEffect(sent) {
                        if (sent && !reduced) scale.snapTo(0.7f)
                        scale.animateTo(1f, spring(dampingRatio = 0.56f, stiffness = 240f))
                    }
                    Box(Modifier.scale(scale.value), contentAlignment = Alignment.BottomEnd) {
                        GiftBackground(repository, offer.backdrop, Modifier.clip(RoundedCornerShape(28.dp))) {
                            GiftArtwork(repository, offer.sticker, Modifier.padding(12.dp).size(154.dp), preview = true)
                        }
                        if (sent) Icon(Icons.Rounded.Check, null, Modifier.size(44.dp)
                            .background(scheme.primary, CircleShape).padding(8.dp), tint = scheme.onPrimary)
                    }
                    if (sent) {
                        Text("Подарок отправлен", style = MaterialTheme.typography.titleLarge)
                        Button(onClick = {
                            scope.launch {
                                val chat = runCatching { repository.openPrivateChat(userId) }.getOrNull()
                                onDismiss()
                                if (chat != null) onOpenChat(chat)
                            }
                        }) { Text("Открыть чат") }
                    } else {
                        Text(tr("Стоимость · ⭐ {0}", offer.stars), style = MaterialTheme.typography.titleLarge)
                        if (maxCaption > 0) OutlinedTextField(
                            value = caption, onValueChange = { if (it.length <= maxCaption) caption = it },
                            modifier = Modifier.fillMaxWidth(), enabled = !sending, maxLines = 3,
                            shape = RoundedCornerShape(22.dp), label = { Text("Подпись") },
                        )
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text("Скрыть имя и подпись от других", Modifier.weight(1f))
                            CheckSwitch(checked = privateSender, enabled = !sending, onCheckedChange = { privateSender = it })
                        }
                        error?.let { Text(it, color = scheme.error) }
                        Button(enabled = !sending && (!offer.premium || premium), modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
                            onClick = {
                                if (sending || sent) return@Button
                                sending = true
                                error = null
                                scope.launch {
                                    try {
                                        repository.purchaseGift(userId, offer, caption.trim(), privateSender)
                                        sent = true
                                    } catch (e: CancellationException) {
                                        throw e
                                    } catch (e: Exception) {
                                        val reason = e.message.orEmpty()
                                        error = when {
                                            "BALANCE_TOO_LOW" in reason -> tr("Недостаточно звёзд")
                                            "STARGIFT_USAGE_LIMITED" in reason -> tr("Подарок распродан")
                                            "GIFT" in reason -> tr("Подарок недоступен для этого получателя")
                                            else -> reason.ifBlank { tr("Проверьте чат перед повторной отправкой") }
                                        }
                                    } finally {
                                        sending = false
                                    }
                                }
                            }) {
                            Text(when {
                                sending -> tr("Отправляем…")
                                offer.premium && !premium -> tr("Нужен Telegram Premium")
                                else -> tr("Отправить за ⭐ {0}", offer.stars)
                            })
                        }
                    }
                }
            }
        }
    }
}
