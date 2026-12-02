@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package app.yougram.feature.settings.privacy

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.yougram.core.i18n.Text
import app.yougram.core.i18n.tr
import app.yougram.core.ui.component.TextButton
import app.yougram.feature.security.data.AppLock
import app.yougram.feature.security.data.BiometricLevel
import app.yougram.feature.security.data.LockType
import app.yougram.feature.security.data.VerifyResult
import app.yougram.feature.security.ui.PatternPad
import app.yougram.feature.security.ui.PinEntry
import app.yougram.feature.security.ui.showBiometricPrompt
import app.yougram.feature.settings.component.ConnectedChoiceGroup
import app.yougram.feature.settings.component.ExpressiveSectionHeader
import app.yougram.feature.settings.component.HubTile
import app.yougram.feature.settings.component.HubTileGrid
import app.yougram.feature.settings.component.HubToggleCard
import app.yougram.feature.settings.component.LocalEmbeddedPage
import app.yougram.feature.settings.component.LocalExpressiveSettings
import app.yougram.feature.settings.component.SettingGroup
import app.yougram.feature.settings.component.SettingRow
import app.yougram.feature.settings.component.SettingsFootnote
import app.yougram.feature.settings.component.SettingsPageColumn
import app.yougram.feature.settings.component.SwitchRow
import app.yougram.feature.settings.component.ToneBadge
import kotlinx.coroutines.launch

private sealed interface Then {
    data object Disable : Then
    data class Change(val type: LockType) : Then
}

private sealed interface Mode {
    data class Setup(val type: LockType) : Mode
    data class Verify(val then: Then) : Mode
}

private val TimeoutOptions = listOf(0, 60, 300, 3600)
private val LockTypeOptions = listOf(LockType.Pin, LockType.Pattern)

/** Полная подпись: «Через 5 минут». */
private fun timeoutLabel(seconds: Int): String = when (seconds) {
    0 -> tr("Сразу")
    60 -> tr("Через 1 минуту")
    300 -> tr("Через 5 минут")
    3600 -> tr("Через 1 час")
    else -> tr("Через {0} с", seconds)
}

/** Короткая подпись для кнопок выбора: «5 мин». */
private fun timeoutShort(seconds: Int): String = when (seconds) {
    0 -> tr("Сразу")
    60 -> tr("{0} мин", 1)
    300 -> tr("{0} мин", 5)
    3600 -> tr("1 час")
    else -> tr("{0} мин", seconds / 60)
}

private fun lockTypeLabel(type: LockType): String = when (type) {
    LockType.Pattern -> tr("Графический ключ")
    else -> tr("Пин-код")
}

/**
 * Защита приложения: одна крупная карточка-переключатель включает блокировку (способ выбирается в шторке),
 * ниже — смена способа и кода, отпечаток, автоблокировка кнопками и скрытие содержимого.
 */
@Composable
fun SecurityScreen(appLock: AppLock, contentPadding: PaddingValues) {
    CompositionLocalProvider(LocalExpressiveSettings provides true) {
        SecurityContent(appLock, contentPadding)
    }
}

@Composable
private fun SecurityContent(appLock: AppLock, contentPadding: PaddingValues) {
    val settings by appLock.settings.collectAsState()
    val context = LocalContext.current
    var mode by remember { mutableStateOf<Mode?>(null) }
    var showMethods by remember { mutableStateOf(false) }
    val enabled = settings.type != LockType.None

    BackHandler(enabled = mode != null) { mode = null }

    val currentMode = mode
    val embedded = LocalEmbeddedPage.current
    if (currentMode != null && !embedded) {
        SecurityFlow(
            appLock = appLock,
            mode = currentMode,
            contentPadding = contentPadding,
            onDone = { mode = null },
            onNext = { mode = it },
        )
        return
    }

    fun toast(text: String) = Toast.makeText(context, text, Toast.LENGTH_SHORT).show()

    fun onBiometricChange(on: Boolean) {
        if (!on) {
            appLock.setBiometric(false)
            return
        }
        if (!appLock.biometricAvailable()) {
            toast(tr("Отпечаток или лицо не настроены в системе"))
            return
        }
        if (appLock.biometricLevel() == BiometricLevel.Weak) {
            // Лицо без «сильной» биометрии: Keystore-ключ недоступен, проверяем системным запросом.
            val ok = showBiometricPrompt(
                context = context,
                appLock = appLock,
                title = "Подтвердите лицо или отпечаток",
                onSuccess = { appLock.setBiometric(true, weak = true) },
                weak = true,
            )
            if (!ok) toast(tr("Не удалось включить вход по лицу"))
            return
        }
        val shown = appLock.prepareBiometricKey() && showBiometricPrompt(
            context = context,
            appLock = appLock,
            title = "Подтвердите отпечаток или лицо",
            onSuccess = { appLock.setBiometric(true) },
            onCancel = { appLock.deleteBiometricKey() },
            weak = false,
        )
        if (!shown) {
            appLock.deleteBiometricKey()
            toast(tr("Не удалось включить отпечаток"))
        }
    }

    SettingsPageColumn(contentPadding) {
        ExpressiveSectionHeader("Защита приложения")
        HubToggleCard(
            title = "Блокировка приложения",
            subtitle = if (enabled) {
                tr("Включена") + " · " + lockTypeLabel(settings.type)
            } else {
                tr("Пин-код или графический ключ")
            },
            icon = if (enabled) Icons.Filled.Lock else Icons.Filled.LockOpen,
            polygon = MaterialShapes.Cookie9Sided,
            checked = enabled,
            onCheckedChange = { on ->
                if (on) showMethods = true else mode = Mode.Verify(Then.Disable)
            },
        )

        if (enabled) {
            SettingGroup {
                item {
                    SettingRow(
                        "Способ блокировки",
                        icon = if (settings.type == LockType.Pattern) Icons.Filled.Gesture else Icons.Filled.Pin,
                        below = {
                            ConnectedChoiceGroup(
                                options = LockTypeOptions,
                                selected = settings.type,
                                label = ::lockTypeLabel,
                                onSelect = { type ->
                                    if (type != settings.type) mode = Mode.Verify(Then.Change(type))
                                },
                            )
                        },
                        belowFullWidth = true,
                    )
                }
                item {
                    SettingRow(
                        "Сменить код доступа",
                        subtitle = if (settings.type == LockType.Pattern) {
                            "Новый графический ключ вместо текущего"
                        } else {
                            "Новый пин-код вместо текущего"
                        },
                        icon = Icons.Filled.Key,
                        onClick = { mode = Mode.Verify(Then.Change(settings.type)) },
                    )
                }
                item {
                    SwitchRow(
                        "Отпечаток или лицо",
                        settings.biometric,
                        ::onBiometricChange,
                        subtitle = "Разблокировка без ввода кода",
                        icon = Icons.Filled.Fingerprint,
                    )
                }
            }

            ExpressiveSectionHeader("Блокировка при выходе")
            SettingGroup {
                item {
                    SettingRow(
                        "Автоблокировка",
                        subtitle = "Когда приложение уходит в фон",
                        icon = Icons.Filled.Timer,
                        value = timeoutLabel(settings.autoLockSeconds),
                        below = {
                            ConnectedChoiceGroup(
                                options = TimeoutOptions,
                                selected = settings.autoLockSeconds,
                                label = ::timeoutShort,
                                onSelect = { appLock.setAutoLockSeconds(it) },
                            )
                        },
                        belowFullWidth = true,
                    )
                }
                item {
                    SwitchRow(
                        "Скрывать содержимое",
                        settings.secureScreen,
                        { appLock.setSecureScreen(it) },
                        subtitle = "Пустое превью в «Недавних», запрет скриншотов",
                        icon = Icons.Filled.VisibilityOff,
                    )
                }
            }
            SettingsFootnote(
                tr("При значении «Сразу» приложение блокируется, как только вы сворачиваете его или выключаете экран. ") +
                        tr("После 5 неверных попыток вход блокируется на время, которое растёт с каждой серией."),
            )
        } else {
            SettingsFootnote(
                "Приложение будет запрашивать код при каждом входе. После 5 неверных попыток вход блокируется на время, которое растёт с каждой серией.",
            )
        }
    }

    if (showMethods) {
        LockMethodSheet(
            onPick = { type ->
                showMethods = false
                mode = Mode.Setup(type)
            },
            onDismiss = { showMethods = false },
        )
    }

    // На объединённой странице ввод кода открывается поверх неё отдельным полноэкранным окном.
    if (embedded && currentMode != null) {
        Dialog(
            onDismissRequest = { mode = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                SecurityFlow(
                    appLock = appLock,
                    mode = currentMode,
                    contentPadding = PaddingValues(top = 24.dp),
                    onDone = { mode = null },
                    onNext = { mode = it },
                )
            }
        }
    }
}

/** Шторка выбора способа блокировки: две крупные плитки. */
@Composable
private fun LockMethodSheet(onPick: (LockType) -> Unit, onDismiss: () -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    fun pick(type: LockType) {
        scope.launch { sheetState.hide() }.invokeOnCompletion { onPick(type) }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 12.dp, end = 12.dp, bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            ToneBadge(
                polygon = MaterialShapes.Cookie9Sided,
                icon = Icons.Filled.Lock,
                container = MaterialTheme.colorScheme.primaryContainer,
                content = MaterialTheme.colorScheme.onPrimaryContainer,
                size = 80.dp,
                iconSize = 38.dp,
            )
            Text(
                "Способ блокировки",
                style = MaterialTheme.typography.headlineSmallEmphasized,
                textAlign = TextAlign.Center,
            )
            HubTileGrid(
                listOf(
                    HubTile(
                        title = "Пин-код",
                        subtitle = "Цифры, от 4 знаков",
                        icon = Icons.Filled.Pin,
                        polygon = MaterialShapes.Cookie9Sided,
                        onClick = { pick(LockType.Pin) },
                    ),
                    HubTile(
                        title = "Графический ключ",
                        subtitle = "Рисунок из точек, от 4 точек",
                        icon = Icons.Filled.Gesture,
                        polygon = MaterialShapes.Clover4Leaf,
                        onClick = { pick(LockType.Pattern) },
                    ),
                ),
            )
        }
    }
}

/** Точки шагов: текущий шаг — вытянутая капсула. */
@Composable
private fun StepDots(current: Int, total: Int) {
    val scheme = MaterialTheme.colorScheme
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        for (i in 0 until total) {
            val width by animateDpAsState(
                targetValue = if (i == current) 28.dp else 10.dp,
                animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Dp>(),
                label = "stepDot",
            )
            Spacer(
                Modifier
                    .width(width)
                    .height(10.dp)
                    .background(if (i <= current) scheme.primary else scheme.surfaceContainerHighest, CircleShape),
            )
        }
    }
}

/** Ввод нового кода (дважды) или проверка текущего перед изменением и отключением. */
@Composable
private fun SecurityFlow(
    appLock: AppLock,
    mode: Mode,
    contentPadding: PaddingValues,
    onDone: () -> Unit,
    onNext: (Mode) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val scheme = MaterialTheme.colorScheme
    val type = when (mode) {
        is Mode.Setup -> mode.type
        is Mode.Verify -> appLock.settings.value.type
    }
    var input by remember(mode) { mutableStateOf("") }
    var first by remember(mode) { mutableStateOf<String?>(null) }
    var message by remember(mode) { mutableStateOf<String?>(null) }
    var isError by remember(mode) { mutableStateOf(false) }

    fun sizeOf(secret: String) = if (type == LockType.Pattern) secret.split(",").size else secret.length

    fun handle(secret: String) {
        when (mode) {
            is Mode.Setup -> when {
                sizeOf(secret) < 4 -> {
                    message = if (type == LockType.Pattern) "Соедините минимум 4 точки" else "Минимум 4 цифры"
                    isError = true
                    input = ""
                }
                first == null -> {
                    first = secret
                    input = ""
                    message = null
                    isError = false
                }
                first == secret -> scope.launch {
                    appLock.setSecret(type, secret)
                    onDone()
                }
                else -> {
                    first = null
                    input = ""
                    message = "Не совпадает. Начните заново"
                    isError = true
                }
            }
            is Mode.Verify -> scope.launch {
                when (val result = appLock.verify(secret)) {
                    VerifyResult.Success -> when (val then = mode.then) {
                        Then.Disable -> {
                            appLock.disable()
                            onDone()
                        }
                        is Then.Change -> onNext(Mode.Setup(then.type))
                    }
                    VerifyResult.Wrong -> {
                        message = "Неверный код"
                        isError = true
                        input = ""
                    }
                    is VerifyResult.LockedOut -> {
                        message = tr("Слишком много попыток. Повторите через {0} с", result.remainingMs / 1000 + 1)
                        isError = true
                        input = ""
                    }
                }
            }
        }
    }

    val title = when (mode) {
        is Mode.Setup -> when {
            first != null -> "Повторите для подтверждения"
            type == LockType.Pattern -> "Нарисуйте новый графический ключ"
            else -> "Придумайте пин-код"
        }
        is Mode.Verify -> if (type == LockType.Pattern) "Нарисуйте текущий ключ" else "Введите текущий пин-код"
    }
    val defaultHint = when (mode) {
        is Mode.Setup -> if (type == LockType.Pattern) "Соедините минимум 4 точки" else "Минимум 4 цифры"
        is Mode.Verify -> when (mode.then) {
            Then.Disable -> "Подтвердите код, чтобы отключить блокировку"
            is Then.Change -> "Подтвердите код, чтобы продолжить"
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val minHeight = maxHeight
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .heightIn(min = minHeight)
                .padding(contentPadding)
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            if (mode is Mode.Setup) {
                StepDots(current = if (first == null) 0 else 1, total = 2)
                Spacer(Modifier.height(20.dp))
            }
            ToneBadge(
                polygon = if (isError) MaterialShapes.SoftBurst else MaterialShapes.Cookie9Sided,
                icon = if (type == LockType.Pattern) Icons.Filled.Gesture else Icons.Filled.Pin,
                container = if (isError) scheme.errorContainer else scheme.primaryContainer,
                content = if (isError) scheme.onErrorContainer else scheme.onPrimaryContainer,
                size = 80.dp,
                iconSize = 36.dp,
            )
            Spacer(Modifier.height(16.dp))
            Text(title, style = MaterialTheme.typography.headlineSmallEmphasized, textAlign = TextAlign.Center)
            Spacer(Modifier.height(8.dp))
            Surface(
                shape = CircleShape,
                color = if (isError) scheme.errorContainer else scheme.surfaceContainerHigh,
                contentColor = if (isError) scheme.onErrorContainer else scheme.onSurfaceVariant,
            ) {
                Text(
                    message ?: defaultHint,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                )
            }
            Spacer(Modifier.height(24.dp))
            if (type == LockType.Pattern) {
                PatternPad(
                    onComplete = ::handle,
                    modifier = Modifier.size(280.dp),
                    isError = isError,
                    onStart = {
                        isError = false
                        message = null
                    },
                )
            } else {
                PinEntry(
                    value = input,
                    onValueChange = {
                        input = it
                        isError = false
                        message = null
                    },
                    onSubmit = { handle(input) },
                    isError = isError,
                )
            }
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = onDone) { Text("Отмена") }
        }
    }
}
