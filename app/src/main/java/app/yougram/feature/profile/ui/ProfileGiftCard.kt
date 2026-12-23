package app.yougram.feature.profile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import app.yougram.core.i18n.Text
import app.yougram.core.i18n.tr
import app.yougram.feature.chat.data.ProfileGift
import app.yougram.feature.chat.ui.GiftArtwork
import app.yougram.feature.chat.ui.GiftBackground
import app.yougram.feature.chat.ui.giftColor
import java.text.DateFormat
import java.text.NumberFormat
import java.util.Date

@Composable
internal fun GiftCard(
    gift: ProfileGift,
    viewModel: ProfileViewModel,
    modifier: Modifier = Modifier.size(112.dp, 126.dp),
    onClick: () -> Unit,
) {
    val title = gift.title.ifBlank { tr("Подарок") }
    val dark = (gift.backdrop?.let { giftColor(it.edge) } ?: MaterialTheme.colorScheme.surfaceContainerHigh)
        .luminance() < .40f
    val badge = if (dark) Color.Black.copy(alpha = .31f) else Color.White.copy(alpha = .55f)
    val ink = if (dark) Color.White else Color.Black
    GiftBackground(viewModel.repository, gift.backdrop,
        modifier.clip(RoundedCornerShape(22.dp)).clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = title }) {
        GiftArtwork(viewModel.repository, gift.sticker, Modifier.align(Alignment.Center)
            .padding(bottom = 20.dp).fillMaxWidth(.72f).aspectRatio(1f))
        if (gift.pinned) {
            Icon(Icons.Rounded.PushPin, tr("Закреплено"), tint = ink, modifier = Modifier.align(Alignment.TopStart)
                .padding(6.dp).background(badge, CircleShape).padding(4.dp).size(12.dp))
        }
        if (gift.number > 0 || gift.starCount > 0) {
            Row(Modifier.align(Alignment.BottomCenter).padding(bottom = 7.dp).background(badge, CircleShape)
                .padding(horizontal = 10.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                if (!gift.isUpgraded) {
                    Icon(Icons.Rounded.Star, null, Modifier.size(15.dp), tint = ink)
                    Spacer(Modifier.width(3.dp))
                }
                Text(if (gift.isUpgraded) "#${gift.number}" else gift.starCount.toString(),
                    style = MaterialTheme.typography.labelMedium, color = ink, maxLines = 1)
            }
        }
    }
}

internal fun giftRarity(perMille: Int, locale: java.util.Locale): String? =
    perMille.takeIf { it in 1..1000 }?.let {
        NumberFormat.getPercentInstance(locale).apply { maximumFractionDigits = 1 }.format(it / 1000.0)
    }

@Composable
private fun GiftProperty(label: String, value: String, rarity: Int? = null) {
    val scheme = MaterialTheme.colorScheme
    val locale = androidx.compose.ui.platform.LocalConfiguration.current.locales[0]
    val percent = remember(rarity, locale) { rarity?.let { giftRarity(it, locale) } }
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.fillMaxWidth(.30f), style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
        Text(value, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
        if (percent != null) {
            Text(percent, Modifier.background(scheme.secondaryContainer, CircleShape)
                .padding(horizontal = 9.dp, vertical = 4.dp),
                color = scheme.onSecondaryContainer, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
internal fun GiftDialog(gift: ProfileGift, viewModel: ProfileViewModel, onDismiss: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val title = gift.title.ifBlank { tr("Подарок") }
    val onBackground = gift.backdrop?.let { if (giftColor(it.edge).luminance() < .30f) Color.White else Color.Black }
        ?: scheme.onSurface
    val badgeInk = gift.backdrop?.let { giftColor(it.text) } ?: Color.White
    val badge = if (badgeInk.luminance() > .36f) Color.Black.copy(alpha = .46f) else Color.White.copy(alpha = .85f)
    Dialog(onDismissRequest = onDismiss) {
        Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(32.dp), color = scheme.surfaceContainer) {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                GiftBackground(viewModel.repository, gift.backdrop, Modifier.fillMaxWidth(), animated = true) {
                    Column(Modifier.fillMaxWidth().padding(top = 22.dp, bottom = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        GiftArtwork(viewModel.repository, gift.sticker, Modifier.size(170.dp), preview = true)
                        Text(title, Modifier.padding(horizontal = 16.dp, vertical = 4.dp), textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.headlineSmall, color = onBackground)
                        if (gift.isUpgraded && gift.number > 0) {
                            Text(tr("Коллекционный подарок #{0}", gift.number),
                                Modifier.background(badge, CircleShape)
                                    .padding(horizontal = 14.dp, vertical = 6.dp),
                                color = badgeInk,
                                style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.align(Alignment.TopEnd).padding(6.dp)) {
                        Icon(Icons.Rounded.Close, tr("Закрыть"),
                            Modifier.background(Color.Black.copy(alpha = .24f), CircleShape).padding(7.dp).size(20.dp),
                            tint = Color.White)
                    }
                }
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    gift.traits?.let { traits ->
                        Surface(shape = RoundedCornerShape(20.dp), color = scheme.surfaceContainerHigh) {
                            Column {
                                val attributes = listOf(tr("Модель") to traits.model, tr("Фон") to traits.backdrop,
                                    tr("Символ") to traits.symbol)
                                attributes.forEachIndexed { index, (label, attribute) ->
                                    if (index > 0) HorizontalDivider(Modifier.padding(horizontal = 16.dp),
                                        color = scheme.outlineVariant.copy(alpha = .5f))
                                    GiftProperty(label, attribute.name, attribute.perMille)
                                }
                            }
                        }
                    }
                    if (gift.totalCount > 0 || gift.starCount > 0 || gift.date > 0) {
                        Column {
                            if (gift.totalCount > 0) GiftProperty(tr("Тираж"), NumberFormat.getIntegerInstance().format(gift.totalCount))
                            if (gift.starCount > 0) GiftProperty(tr("Стоимость"), "${gift.starCount} ★")
                            if (gift.date > 0) GiftProperty(tr("Получен"),
                                DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(gift.date * 1000L)))
                        }
                    }
                    if (gift.text.isNotBlank()) Text(gift.text, Modifier.padding(horizontal = 10.dp))
                    FilledTonalButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                        Text("Закрыть")
                    }
                }
            }
        }
    }
}
