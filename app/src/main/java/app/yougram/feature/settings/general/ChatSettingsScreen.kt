@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.yougram.feature.settings.general

import app.yougram.core.ui.theme.selectionInk
import app.yougram.core.ui.theme.selectionFill
import app.yougram.core.i18n.tr
import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FormatPaint
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import app.yougram.core.i18n.Text
import app.yougram.core.ui.component.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import app.yougram.core.settings.SavedViewPrefs
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.yougram.core.settings.ChatPrefs
import app.yougram.core.settings.DistanceUnit
import app.yougram.core.settings.MicrophoneSource
import app.yougram.core.settings.SettingsRepository
import app.yougram.core.settings.SwipeAction
import app.yougram.core.settings.ThemeMode
import app.yougram.core.ui.component.ChatWallpaper
import app.yougram.core.ui.component.chatWallpaperFile
import app.yougram.core.ui.component.saveChatWallpaper
import app.yougram.core.ui.theme.Accents
import app.yougram.core.ui.theme.messageColors
import app.yougram.feature.settings.SettingsPage
import app.yougram.feature.settings.component.ChoiceDialog
import app.yougram.feature.settings.component.ConnectedChoiceGroup
import app.yougram.feature.settings.component.DotSlider
import app.yougram.feature.settings.component.SectionLabel
import app.yougram.feature.settings.component.SettingGroup
import app.yougram.feature.settings.component.SettingRow
import app.yougram.feature.settings.component.SettingsFootnote
import app.yougram.feature.settings.component.SettingsPageColumn
import app.yougram.feature.settings.component.SwitchRow
import kotlin.math.roundToInt
import androidx.compose.ui.graphics.luminance
import kotlinx.coroutines.launch

private enum class ChatDialog { NameColor, OwnBubble, OtherBubble, Microphone, Distance }

private val BubblePalette = listOf(
    0xFF2A2C31L, 0xFF3B3F46L, 0xFF1F3A5FL, 0xFF2E5E8CL, 0xFF1F5D50L, 0xFF3B7A3BL,
    0xFF6B4E9BL, 0xFF8E3B6BL, 0xFF9A3B3BL, 0xFFB5651DL, 0xFFE9EAEEL, 0xFFDDE8F7L,
    0xFFDDF2DDL, 0xFFFFE9C7L, 0xFFF7DDE8L, 0xFFE8DDF7L,
)

/** Палитра цветов имени (как в Telegram). */
private val NameColors = listOf(
    "Красный" to Color(0xFFCC5049),
    "Оранжевый" to Color(0xFFD67722),
    "Фиолетовый" to Color(0xFF955CDB),
    "Зелёный" to Color(0xFF40A920),
    "Бирюзовый" to Color(0xFF309EBA),
    "Синий" to Color(0xFF368AD1),
    "Розовый" to Color(0xFFC7508B),
)

private val ThemeEmojis = listOf("🏠", "🐥", "⛄", "💎", "🌋", "🔮")

@Composable
fun ChatSettingsScreen(
    settings: SettingsRepository,
    contentPadding: PaddingValues,
    onNavigate: (SettingsPage) -> Unit,
    /** Какую вкладку «Внешнего вида» показывать: 0 — масштаб, 2 — сообщения, 3 — список чатов, 4 — прочее; -1 — всё. */
    part: Int = -1,
) {
    fun show(n: Int) = part == -1 || part == n
    val prefs by settings.chatPrefs.collectAsState()
    val theme by settings.theme.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var dialog by remember { mutableStateOf<ChatDialog?>(null) }
    val camera by settings.camera.collectAsState()
    var startCameraDialog by remember { mutableStateOf(false) }
    if (startCameraDialog) StartCameraDialog(settings) { startCameraDialog = false }
    fun update(transform: (ChatPrefs) -> ChatPrefs) = settings.updateChatPrefs(transform)

    val dark = theme.mode == ThemeMode.Dark || (theme.mode == ThemeMode.System && isSystemInDarkTheme())

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                if (saveChatWallpaper(context, uri)) {
                    update { it.copy(wallpaper = System.currentTimeMillis()) }
                } else {
                    Toast.makeText(context, tr("Не удалось загрузить картинку"), Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    SettingsPageColumn(contentPadding) {
        if (show(2)) {
        QuickReactionSettings(settings, (context.applicationContext as app.yougram.YougramApp).container.chatRepository)
        SectionLabel("Цвет блоков с сообщениями")
        SettingGroup {
            item {
                SettingRow(
                    "Цвет моих сообщений",
                    icon = Icons.Filled.Palette,
                    onClick = { dialog = ChatDialog.OwnBubble },
                    trailing = { BubbleColorDot(prefs.ownBubbleColor) },
                )
            }
            item {
                SettingRow(
                    "Цвет чужих сообщений",
                    icon = Icons.Filled.Palette,
                    onClick = { dialog = ChatDialog.OtherBubble },
                    trailing = { BubbleColorDot(prefs.otherBubbleColor) },
                )
            }
        }

        }
        if (show(0)) {
        SectionLabel("Масштаб интерфейса, %")
        SettingGroup {
            item {
                // Применяем после паузы: пока тянешь ползунок, интерфейс не «убегает» из-под пальца.
                var pending by androidx.compose.runtime.remember(prefs.uiScale) {
                    androidx.compose.runtime.mutableIntStateOf(prefs.uiScale)
                }
                androidx.compose.runtime.LaunchedEffect(pending) {
                    if (pending != prefs.uiScale) {
                        kotlinx.coroutines.delay(600)
                        update { it.copy(uiScale = pending) }
                    }
                }
                SliderRow(pending, 70..130) { v -> pending = v }
            }
        }

        }
        if (show(2)) {
        SectionLabel("Углы блоков с сообщениями")
        SettingGroup {
            item { SliderRow(prefs.bubbleRadius, 0..28) { v -> update { it.copy(bubbleRadius = v) } } }
        }

        SectionLabel("Прозрачность блоков с сообщениями")
        SettingGroup {
            item { SliderRow(prefs.bubbleOpacity, 20..100) { v -> update { it.copy(bubbleOpacity = v) } } }
            item {
                SwitchRow(
                    "Размывать фон под сообщениями",
                    prefs.bubbleBlur,
                    { v -> update { it.copy(bubbleBlur = v) } },
                    subtitle = "Обои чата просвечивают сквозь сообщения размытыми. Заметно при прозрачности ниже 100",
                )
            }
        }

        }
        if (show(3)) {
        SectionLabel("Список чатов")
        SettingGroup {
            item {
                Row(
                    Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    ListStyleOption("Двустрочный", 2, prefs.listLines == 2, Modifier.weight(1f)) {
                        update { it.copy(listLines = 2) }
                    }
                    ListStyleOption("Трёхстрочный", 3, prefs.listLines == 3, Modifier.weight(1f)) {
                        update { it.copy(listLines = 3) }
                    }
                }
            }
        }

        SectionLabel("Истории")
        SettingGroup {
            item {
                SwitchRow(
                    "Скрыть истории",
                    prefs.hideStories,
                    { v -> update { it.copy(hideStories = v) } },
                )
            }
        }
        SettingsFootnote("Полоса историй над списком чатов не показывается.")

        SectionLabel("Новые сообщения")
        SettingGroup {
            item {
                SwitchRow(
                    "Прокручивать вниз автоматически",
                    prefs.autoScrollNew,
                    { v -> update { it.copy(autoScrollNew = v) } },
                )
            }
        }
        SettingsFootnote("Выключено — чат остаётся на месте, о новых сообщениях сообщает кнопка «вниз». Свои сообщения прокручивают чат всегда.")

        SectionLabel("Зажать и смахнуть влево в списке чатов")
        SettingGroup {
            item { SwipeActionPicker(prefs.swipeAction) { a -> update { it.copy(swipeAction = a) } } }
        }
        SettingsFootnote("Зажмите чат и быстро смахните его влево: выполнится выбранное действие. Удаление всегда спрашивает подтверждение.")

        SettingGroup {
            item {
                SwitchRow(
                    "Смена темы ночью",
                    prefs.nightAuto,
                    { v -> update { it.copy(nightAuto = v) } },
                    subtitle = if (prefs.nightAuto) "Включена" else "Выключена",
                    icon = Icons.Filled.NightsStay,
                )
            }
            item {
                SwitchRow(
                    "Встроенный браузер",
                    prefs.inAppBrowser,
                    { v -> update { it.copy(inAppBrowser = v) } },
                    subtitle = "Открывать ссылки в приложении",
                    icon = Icons.Filled.Public,
                )
            }
            item {
                SettingRow(
                    "Анимации",
                    subtitle = "Настройки для экономии заряда",
                    icon = Icons.Filled.PlayCircleOutline,
                    onClick = { onNavigate(SettingsPage.PowerSaving) },
                )
            }
            item {
                SettingRow(
                    "Стикеры и эмодзи",
                    subtitle = "Настройки стикеров, эмодзи и реакций",
                    onClick = { onNavigate(SettingsPage.Stickers) },
                )
            }
        }

        }
        if (show(4)) {
        SectionLabel("Медиафайлы и звук")
        SettingGroup {
            item {
                SwitchRow(
                    "Листать медиафайлы по нажатию",
                    prefs.mediaTapFlip,
                    { v -> update { it.copy(mediaTapFlip = v) } },
                    subtitle = "Листать нажатием у края экрана в режиме просмотра медиафайлов",
                )
            }
            item {
                SwitchRow(
                    "Поднести и слушать",
                    prefs.raiseToListen,
                    { v -> update { it.copy(raiseToListen = v) } },
                    subtitle = "Переключаться на верхний динамик, когда Вы подносите телефон к уху",
                )
            }
            item {
                SwitchRow(
                    "Поднести и говорить",
                    prefs.raiseToSpeak,
                    { v -> update { it.copy(raiseToSpeak = v) } },
                    subtitle = "Записывать голосовое сообщение, когда Вы подносите телефон к уху",
                )
            }
            item {
                SwitchRow(
                    "Пауза музыки при записи",
                    prefs.pauseMusicOnRecord,
                    { v -> update { it.copy(pauseMusicOnRecord = v) } },
                    subtitle = "Останавливать музыку на время записи видеосообщения",
                )
            }
            item {
                SwitchRow(
                    "Пауза музыки при запуске медиа",
                    prefs.pauseMusicOnMedia,
                    { v -> update { it.copy(pauseMusicOnMedia = v) } },
                )
            }
            item {
                SettingRow(
                    "Стартовая камера",
                    value = camera.startCamera.label,
                    subtitle = "С какой камеры начинать запись кружка",
                    onClick = { startCameraDialog = true },
                )
            }
            item {
                SwitchRow(
                    "Слайдер зума",
                    camera.zoomSlider,
                    { v -> settings.updateCamera { it.copy(zoomSlider = v) } },
                    subtitle = "Показывать регулятор приближения под камерой видеосообщений.",
                )
            }
            item {
                SettingRow(
                    "Микрофон",
                    value = prefs.microphone.label,
                    onClick = { dialog = ChatDialog.Microphone },
                )
            }
        }

        SectionLabel("Прочие настройки")
        SettingGroup {
            item {
                val byTopics by SavedViewPrefs.state(context).collectAsState()
                SwitchRow(
                    "Избранное по темам",
                    byTopics,
                    { v -> SavedViewPrefs.set(context, v) },
                    subtitle = "Список источников пересылки вместо одного чата",
                )
            }
            item {
                SwitchRow(
                    "Direct Share",
                    prefs.directShare,
                    { v -> update { it.copy(directShare = v) } },
                    subtitle = "Показывать недавние чаты в меню",
                )
            }
            item {
                SwitchRow(
                    "Показывать материалы 18+",
                    prefs.showSensitive,
                    { v -> update { it.copy(showSensitive = v) } },
                    subtitle = "Не скрывать медиа, предназначенные только для взрослых",
                )
            }
            item {
                SwitchRow(
                    "Тактильный отклик",
                    prefs.haptics,
                    { v -> update { it.copy(haptics = v) } },
                    subtitle = "Вибро на жесты: назад, долгое нажатие, отправка, удаление",
                    icon = Icons.Filled.Vibration,
                )
            }
            if (prefs.haptics) {
                item {
                    val view = androidx.compose.ui.platform.LocalView.current
                    SliderRow(prefs.hapticsIntensity, 10..100) { v ->
                        if (v != prefs.hapticsIntensity) {
                            update { it.copy(hapticsIntensity = v) }
                            app.yougram.core.ui.Haptics.intensity = v
                            app.yougram.core.ui.Haptics.perform(view, app.yougram.core.ui.Haptics.Kind.Click)
                        }
                    }
                }
            }
            item {
                SwitchRow(
                    "Отправка по Enter",
                    prefs.enterToSend,
                    { v -> update { it.copy(enterToSend = v) } },
                )
            }
            item {
                SettingRow(
                    "Мера расстояния",
                    value = prefs.distanceUnit.label,
                    onClick = { dialog = ChatDialog.Distance },
                )
            }
        }
        SettingsFootnote("Применяются: размер текста, углы, прозрачность и размытие сообщений, обои, отправка по Enter и строки в списке чатов. Остальное пока только сохраняется.")
        }
    }

    when (dialog) {
        ChatDialog.OwnBubble -> BubbleColorDialog(
            title = "Цвет моих сообщений",
            selected = prefs.ownBubbleColor,
            onSelect = { v ->
                update { it.copy(ownBubbleColor = v) }
                dialog = null
            },
            onDismiss = { dialog = null },
        )
        ChatDialog.OtherBubble -> BubbleColorDialog(
            title = "Цвет чужих сообщений",
            selected = prefs.otherBubbleColor,
            onSelect = { v ->
                update { it.copy(otherBubbleColor = v) }
                dialog = null
            },
            onDismiss = { dialog = null },
        )
        ChatDialog.NameColor -> NameColorDialog(
            selected = prefs.nameColor,
            onSelect = { i ->
                update { it.copy(nameColor = i) }
                dialog = null
            },
            onDismiss = { dialog = null },
        )
        ChatDialog.Microphone -> ChoiceDialog(
            title = "Микрофон",
            options = MicrophoneSource.entries,
            selected = prefs.microphone,
            label = { it.label },
            onSelect = { v ->
                update { it.copy(microphone = v) }
                dialog = null
            },
            onDismiss = { dialog = null },
        )
        ChatDialog.Distance -> ChoiceDialog(
            title = "Мера расстояния",
            options = DistanceUnit.entries,
            selected = prefs.distanceUnit,
            label = { it.label },
            onSelect = { v ->
                update { it.copy(distanceUnit = v) }
                dialog = null
            },
            onDismiss = { dialog = null },
        )
        null -> Unit
    }
}

/** Ползунок Expressive: значение справа в «печенье» (cookie) цвета primaryContainer. */
@Composable
private fun SliderRow(value: Int, range: IntRange, onChange: (Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 16.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DotSlider(
            value = value.toFloat(),
            onValueChange = { onChange(it.roundToInt().coerceIn(range)) },
            valueRange = range.first.toFloat()..range.last.toFloat(),
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(12.dp))
        Box(
            Modifier.size(52.dp).clip(MaterialShapes.Cookie9Sided.toShape()).background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                value.toString(),
                style = MaterialTheme.typography.labelLargeEmphasized,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }
}

/** Образец чата: размер текста, углы пузырей, обои и цвет имени меняются на глазах. */
@Composable
private fun ChatPreview(prefs: ChatPrefs) {
    val incoming = MaterialTheme.colorScheme.messageColors(false, prefs)
    val outgoing = MaterialTheme.colorScheme.messageColors(true, prefs)
    val nameColor = NameColors[prefs.nameColor.coerceIn(NameColors.indices)].second
    val shape = RoundedCornerShape(prefs.bubbleRadius.dp)
    val textStyle = MaterialTheme.typography.bodyLarge.copy(
        fontSize = prefs.textSize.sp,
        lineHeight = (prefs.textSize * 1.5f).sp, fontWeight = FontWeight.Bold,
    )
    Box(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background)) {
        if (prefs.wallpaper != 0L) ChatWallpaper(prefs.wallpaper, Modifier.matchParentSize())
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Surface(
                shape = shape,
                color = incoming.background,
                contentColor = incoming.text,
                modifier = Modifier.align(Alignment.Start).widthIn(max = 280.dp),
            ) {
                Column(Modifier.padding(horizontal = 9.dp, vertical = 6.dp)) {
                    Row(Modifier.height(IntrinsicSize.Min)) {
                        Box(Modifier.width(3.dp).fillMaxHeight().background(nameColor))
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text("Julfy | Tech", style = MaterialTheme.typography.labelLarge, color = nameColor, fontWeight = FontWeight.Medium)
                            Text("Доброе утро! 👋", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text("Знаешь, который час?", Modifier.weight(1f, fill = false), style = textStyle)
                        Spacer(Modifier.width(6.dp))
                        Text("14:26", fontSize = 13.sp, color = incoming.text.copy(alpha = .6f))
                    }
                }
            }
            Surface(
                shape = shape,
                color = outgoing.background,
                contentColor = outgoing.text,
                modifier = Modifier.align(Alignment.End),
            ) {
                Row(
                    Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Text("В Токио утро 😎", Modifier.weight(1f, fill = false), style = textStyle)
                    Spacer(Modifier.width(6.dp))
                    Text("14:41", fontSize = 13.sp, color = outgoing.text.copy(alpha = .6f))
                    Spacer(Modifier.width(4.dp))
                    app.yougram.feature.chat.ui.MessageReceipt(
                        app.yougram.feature.chat.data.DeliveryState.Sent, true, outgoing.text,
                    )
                }
            }
        }
    }
}

/**
 * Карточка цветовой темы Expressive: выбранная меняет форму (углы растут) и цвет контейнера пружинной анимацией,
 * при нажатии слегка сжимается, а галочка выбора — в «печенье».
 */
@Composable
private fun ThemeCard(color: Color, emoji: String, selected: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val corner by animateDpAsState(
        targetValue = if (selected) 40.dp else 22.dp,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec<Dp>(),
        label = "themeCorner",
    )
    val container by animateColorAsState(
        targetValue = if (selected) scheme.secondaryContainer else scheme.surfaceContainerHighest,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "themeContainer",
    )
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "themeScale",
    )
    Column(
        Modifier
            .size(width = 92.dp, height = 128.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(corner))
            .background(container)
            .selectable(
                selected = selected,
                interactionSource = interaction,
                indication = LocalIndication.current,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(Modifier.align(Alignment.End).size(width = 50.dp, height = 18.dp).clip(CircleShape).background(color))
        Box(Modifier.align(Alignment.Start).size(width = 40.dp, height = 18.dp).clip(CircleShape).background(scheme.onSurface.copy(alpha = 0.18f)))
        Spacer(Modifier.weight(1f))
        Row(Modifier.fillMaxWidth().height(28.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(emoji, fontSize = 22.sp)
            Spacer(Modifier.weight(1f))
            if (selected) {
                Box(
                    Modifier.size(26.dp).clip(MaterialShapes.Cookie6Sided.toShape()).background(scheme.selectionFill),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.Check, contentDescription = null, tint = scheme.selectionInk, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

/** Вариант списка чатов: макет из двух строк и переключатель. */
@Composable
private fun ListStyleOption(label: String, lines: Int, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val onSurface = MaterialTheme.colorScheme.onSurface
    Column(modifier.clickable(onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = onSurface.copy(alpha = 0.06f),
            border = if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
        ) {
            Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(2) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(24.dp).clip(CircleShape).background(onSurface.copy(alpha = 0.25f)))
                            Spacer(Modifier.width(6.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                repeat(lines) { i ->
                                    Box(
                                        Modifier
                                            .size(width = (44 - i * 8).dp, height = 4.dp)
                                            .clip(CircleShape)
                                            .background(onSurface.copy(alpha = if (i == 0) 0.4f else 0.22f)),
                                    )
                                }
                            }
                        }
                    }
                }
                RadioButton(selected = selected, onClick = null)
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}

private fun SwipeAction.icon() = when (this) {
    SwipeAction.Delete -> Icons.Filled.Delete
    SwipeAction.ChangeFolder -> Icons.Filled.Folder
    SwipeAction.Pin -> Icons.Filled.PushPin
    SwipeAction.Archive -> Icons.Filled.Archive
    SwipeAction.Mute -> Icons.Filled.NotificationsOff
    SwipeAction.Off -> Icons.Filled.Block
}

/** Слева макет строки чата с кнопкой действия, справа список вариантов. */
@Composable
private fun SwipeActionPicker(selected: SwipeAction, onSelect: (SwipeAction) -> Unit) {
    val onSurface = MaterialTheme.colorScheme.onSurface
    Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(
            Modifier
                .weight(1f)
                .height(56.dp)
                .clip(RoundedCornerShape(16.dp)),
        ) {
            Row(
                Modifier.weight(1f).fillMaxHeight().background(onSurface.copy(alpha = 0.06f)).padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(28.dp).clip(CircleShape).background(onSurface.copy(alpha = 0.25f)))
                Spacer(Modifier.width(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(Modifier.size(width = 40.dp, height = 4.dp).clip(CircleShape).background(onSurface.copy(alpha = 0.35f)))
                    Box(Modifier.size(width = 28.dp, height = 4.dp).clip(CircleShape).background(onSurface.copy(alpha = 0.2f)))
                }
            }
            Box(
                Modifier.width(56.dp).fillMaxHeight().background(MaterialTheme.colorScheme.selectionFill),
                contentAlignment = Alignment.Center,
            ) {
                Icon(selected.icon(), contentDescription = null, tint = MaterialTheme.colorScheme.selectionInk)
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            SwipeAction.entries.forEach { action ->
                val isSelected = action == selected
                Text(
                    action.label,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else Color.Transparent)
                        .clickable { onSelect(action) }
                        .padding(vertical = 10.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun NameColorDialog(selected: Int, onSelect: (Int) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Цвет имени") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                NameColors.chunked(4).forEachIndexed { row, chunk ->
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        chunk.forEachIndexed { col, (name, color) ->
                            val index = row * 4 + col
                            Box(
                                Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(color)
                                    .selectable(selected = index == selected, role = Role.RadioButton) { onSelect(index) }
                                    .semantics { contentDescription = name },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (index == selected) {
                                    Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
    )
}

@Composable
private fun BubbleColorDot(value: Long) {
    val color = if (value == 0L) MaterialTheme.colorScheme.surfaceContainerHigh else Color(value)
    Box(
        Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(color)
            .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
    )
}

@Composable
private fun BubbleColorDialog(title: String, selected: Long, onSelect: (Long) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                BubblePalette.chunked(4).forEach { chunk ->
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        chunk.forEach { value ->
                            val color = Color(value)
                            Box(
                                Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(color)
                                    .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                                    .clickable { onSelect(value) },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (value == selected) {
                                    Icon(
                                        Icons.Filled.Check,
                                        contentDescription = null,
                                        tint = if (color.luminance() > 0.5f) Color.Black else Color.White,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSelect(0L) }) { Text("По умолчанию") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
    )
}