@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package app.yougram.feature.settings.telegram

import app.yougram.core.ui.motionBlurVertical
import app.yougram.core.i18n.tr
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material.icons.filled.Close
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.LooksTwo
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.RoundedPolygon
import app.yougram.core.i18n.Text
import app.yougram.core.ui.component.Button
import app.yougram.core.ui.component.FileAvatar
import app.yougram.core.ui.component.FilledTonalButton
import app.yougram.feature.chat.data.ChatRepository
import app.yougram.feature.chat.data.ContactItem
import app.yougram.feature.chat.data.ProfileItem
import app.yougram.feature.settings.component.ExpressiveSectionHeader
import app.yougram.feature.settings.component.HubSummaryCard
import app.yougram.feature.settings.component.LocalExpressiveSettings
import app.yougram.feature.settings.component.SettingGroup
import app.yougram.feature.settings.component.SettingRow
import app.yougram.feature.settings.component.SettingsFootnote
import app.yougram.feature.settings.component.SettingsPageColumn
import app.yougram.feature.settings.component.ToneBadge
import app.yougram.feature.settings.component.rememberSlowSpin
import kotlinx.coroutines.launch

/** Официальный бот Telegram: оформление Premium и покупка звёзд проходят там, а не в приложении. */
private const val PREMIUM_BOT = "https://t.me/PremiumBot"
private const val STARS_DOCS = "https://core.telegram.org/bots/payments-stars"

internal fun openUrl(context: android.content.Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: Exception) {
        Toast.makeText(context, tr("Не удалось открыть ссылку"), Toast.LENGTH_SHORT).show()
    }
}

/** Крупная фигура-значок с медленным вращением, заголовок и пояснение. */
@Composable
private fun Hero(icon: ImageVector, polygon: RoundedPolygon, title: String, subtitle: String) {
    val scheme = MaterialTheme.colorScheme
    val spin = rememberSlowSpin(36_000)
    Column(
        Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ToneBadge(
            polygon = polygon,
            icon = icon,
            container = scheme.primaryContainer,
            content = scheme.onPrimaryContainer,
            size = 120.dp,
            iconSize = 52.dp,
            rotation = spin,
        )
        Text(title, style = MaterialTheme.typography.headlineMediumEmphasized, textAlign = TextAlign.Center)
        Text(
            subtitle,
            modifier = Modifier.padding(horizontal = 16.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = scheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun PremiumScreen(isPremium: Boolean?, contentPadding: PaddingValues) {
    val context = LocalContext.current
    CompositionLocalProvider(LocalExpressiveSettings provides true) {
        SettingsPageColumn(contentPadding) {
            Hero(
                Icons.Filled.Star,
                MaterialShapes.Cookie9Sided,
                "Telegram Premium",
                "Выходите за лимиты и получайте эксклюзивные возможности с подпиской Telegram Premium.",
            )
            if (isPremium == true) {
                HubSummaryCard(
                    title = "Premium подключён",
                    subtitle = "Спасибо за поддержку!",
                    icon = Icons.Filled.Star,
                    polygon = MaterialShapes.SoftBurst,
                    chips = emptyList(),
                )
            }
            Button(
                onClick = { openUrl(context, PREMIUM_BOT) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp),
            ) { Text(if (isPremium == true) "Управление подпиской" else "Подписаться") }

            ExpressiveSectionHeader("Что входит в подписку")
            SettingGroup {
                item { SettingRow("Истории", subtitle = "Неограниченное число публикаций, приоритетный показ, анонимный режим, сохранение истории просмотров и не только.", icon = Icons.Filled.AutoStories) }
                item { SettingRow("Неограниченное облачное хранилище", subtitle = "4 ГБ на один файл, неограниченное хранилище для ваших чатов и медиа.", icon = Icons.Filled.Cloud) }
                item { SettingRow("Удвоение лимитов", subtitle = "1000 каналов, 30 папок, 10 закреплённых чатов, 20 публичных ссылок, 4 аккаунта и многое другое.", icon = Icons.Filled.LooksTwo) }
                item { SettingRow("Скорость загрузки", subtitle = "Файлы скачиваются с максимальной скоростью.", icon = Icons.Filled.Speed) }
                item { SettingRow("Голос в текст", subtitle = "Расшифровка голосовых и видеосообщений.", icon = Icons.Filled.Mic) }
                item { SettingRow("Без рекламы", subtitle = "В публичных каналах не показывается реклама Telegram.", icon = Icons.Filled.Block) }
                item { SettingRow("Эмодзи и реакции", subtitle = "Тысячи эксклюзивных эмодзи и реакций, уникальные стикеры.", icon = Icons.Filled.EmojiEmotions) }
            }
            SettingsFootnote("Стоимость зависит от региона. Подписка оформляется через официальный бот Telegram.")
        }
    }
}

@Composable
fun StarsScreen(contentPadding: PaddingValues, onGift: () -> Unit) {
    val context = LocalContext.current
    CompositionLocalProvider(LocalExpressiveSettings provides true) {
        SettingsPageColumn(contentPadding) {
            Hero(
                Icons.Filled.Star,
                MaterialShapes.Sunny,
                "Звёзды Telegram",
                "Покупайте звёзды и получайте контент и услуги в мини-приложениях Telegram.",
            )
            Button(
                onClick = { openUrl(context, PREMIUM_BOT) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp),
            ) { Text("Купить звёзды") }
            FilledTonalButton(
                onClick = onGift,
                modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp),
            ) { Text("Подарить звёзды друзьям") }

            ExpressiveSectionHeader("Заработок")
            SettingGroup {
                item {
                    SettingRow(
                        "Заработать звёзды",
                        subtitle = "Делитесь ссылками на мини-приложения и получайте часть их дохода в звёздах.",
                        icon = Icons.Filled.Share,
                        value = "NEW",
                        onClick = { openUrl(context, STARS_DOCS) },
                    )
                }
            }
            SettingsFootnote("Баланс звёзд и история операций доступны в официальном приложении Telegram.")
        }
    }
}

@Composable
fun BusinessScreen(contentPadding: PaddingValues) {
    val context = LocalContext.current
    CompositionLocalProvider(LocalExpressiveSettings provides true) {
        SettingsPageColumn(contentPadding) {
            Hero(
                Icons.Filled.Storefront,
                MaterialShapes.Clover4Leaf,
                "Telegram для бизнеса",
                "Превратите аккаунт в бизнес-страницу с дополнительными возможностями. Telegram Premium временно включает в себя преимущества Telegram для бизнеса.",
            )
            Button(
                onClick = { openUrl(context, PREMIUM_BOT) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp),
            ) { Text("Подписаться") }

            ExpressiveSectionHeader("Возможности")
            SettingGroup {
                item { SettingRow("Адрес", subtitle = "Местоположение и адрес вашего бизнеса в профиле.", icon = Icons.Filled.LocationOn) }
                item { SettingRow("Часы работы", subtitle = "График работы для удобства клиентов.", icon = Icons.Filled.Schedule) }
                item { SettingRow("Быстрые ответы", subtitle = "Заготовленные ответы с форматированным текстом и медиафайлами.", icon = Icons.Filled.Bolt) }
                item { SettingRow("Приветствие и автоответ", subtitle = "Автоматические сообщения для новых клиентов и в нерабочее время.", icon = Icons.Filled.Forum) }
                item { SettingRow("Чат-боты", subtitle = "Подключайте ботов, которые отвечают клиентам от вашего имени.", icon = Icons.Filled.SmartToy) }
            }
            SettingsFootnote("Функции бизнес-аккаунта настраиваются в официальном приложении Telegram; здесь они пока недоступны.")
        }
    }
}

/** Нижняя панель «Отправить подарок»: выбор человека; нажатие открывает чат с ним. */
@Composable
fun GiftSheet(repository: ChatRepository, onOpenChat: (Long) -> Unit, onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    var query by remember { mutableStateOf("") }
    val me by produceState<ProfileItem?>(null) { value = runCatching { repository.loadProfile() }.getOrNull() }
    val contacts by produceState<List<ContactItem>>(emptyList()) { value = runCatching { repository.loadContacts() }.getOrDefault(emptyList()) }
    val shown = contacts.filter { query.isBlank() || it.name.contains(query, ignoreCase = true) }

    fun open(userId: Long) {
        scope.launch {
            try {
                onOpenChat(repository.openPrivateChat(userId))
                onDismiss()
            } catch (e: Exception) {
                Toast.makeText(context, e.message ?: tr("Ошибка"), Toast.LENGTH_SHORT).show()
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = scheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(Modifier.navigationBarsPadding()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                ToneBadge(
                    polygon = MaterialShapes.Flower,
                    icon = Icons.Filled.CardGiftcard,
                    container = scheme.primaryContainer,
                    content = scheme.onPrimaryContainer,
                    size = 56.dp,
                    iconSize = 26.dp,
                )
                Column(Modifier.weight(1f)) {
                    Text("Отправить подарок", style = MaterialTheme.typography.titleLargeEmphasized)
                    Text("Выберите, кому", style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
                }
            }
            // Поиск: заливка вместо контура, полностью скруглённая «таблетка», кнопка очистки.
            androidx.compose.material3.TextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp),
                placeholder = { Text("Поиск людей") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        androidx.compose.material3.IconButton(onClick = { query = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = tr("Очистить"))
                        }
                    }
                },
                singleLine = true,
                shape = androidx.compose.foundation.shape.CircleShape,
                colors = androidx.compose.material3.TextFieldDefaults.colors(
                    focusedContainerColor = scheme.surfaceContainerHigh,
                    unfocusedContainerColor = scheme.surfaceContainerHigh,
                    focusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
                    unfocusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
                ),
            )
            LazyColumn(
                Modifier.heightIn(max = 480.dp).motionBlurVertical(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                val profile = me
                if (profile != null && query.isBlank()) {
                    item { GiftSection("Это вы") }
                    item {
                        GiftPerson(profile.name, "приобретите себе подарок", profile.avatarFileId, repository, 0, 1, highlighted = true) { open(profile.id) }
                    }
                }
                if (shown.isNotEmpty()) item { GiftSection("Контакты") }
                itemsIndexed(shown, key = { _, c -> c.id }) { index, c ->
                    GiftPerson(c.name, c.statusText, c.avatarFileId, repository, index, shown.size) { open(c.id) }
                }
                if (shown.isEmpty() && query.isNotBlank()) {
                    item {
                        Text(
                            "Никого не найдено",
                            modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            style = MaterialTheme.typography.bodyLarge,
                            color = scheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GiftSection(text: String) {
    Text(
        text,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 8.dp),
        style = MaterialTheme.typography.labelLargeEmphasized,
        color = MaterialTheme.colorScheme.primary,
    )
}

/** Плитка человека в сегментированном списке M3E: крупные внешние углы, узкие внутренние, при нажатии плитка «морфится» в крупные углы. */
@Composable
private fun GiftPerson(
    name: String,
    subtitle: String,
    avatarFileId: Int?,
    repository: ChatRepository,
    index: Int,
    count: Int,
    highlighted: Boolean = false,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val source = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val outer = 28.dp
    val inner = 8.dp
    val baseTop = if (index == 0) outer else inner
    val baseBottom = if (index == count - 1) outer else inner
    val spec = MaterialTheme.motionScheme.fastSpatialSpec<androidx.compose.ui.unit.Dp>()
    val big = 28.dp
    val topStart by androidx.compose.animation.core.animateDpAsState(if (pressed) big else baseTop, spec, label = "ts")
    val topEnd by androidx.compose.animation.core.animateDpAsState(if (pressed) big else baseTop, spec, label = "te")
    val bottomStart by androidx.compose.animation.core.animateDpAsState(if (pressed) big else baseBottom, spec, label = "bs")
    val bottomEnd by androidx.compose.animation.core.animateDpAsState(if (pressed) big else baseBottom, spec, label = "be")
    val shape = RoundedCornerShape(topStart, topEnd, bottomEnd, bottomStart)
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .clip(shape)
            .background(if (highlighted) scheme.primaryContainer else scheme.surfaceContainerHigh)
            .clickable(interactionSource = source, indication = androidx.compose.foundation.LocalIndication.current, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FileAvatar(title = name, fileId = avatarFileId, fileState = repository::fileState)
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.titleMedium, maxLines = 1,
                color = if (highlighted) scheme.onPrimaryContainer else scheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, maxLines = 1,
                color = if (highlighted) scheme.onPrimaryContainer.copy(alpha = 0.8f) else scheme.onSurfaceVariant)
        }
    }
}
