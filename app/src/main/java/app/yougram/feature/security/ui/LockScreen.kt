@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.yougram.feature.security.ui

import app.yougram.core.i18n.tr
import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import app.yougram.core.i18n.Text
import app.yougram.core.ui.component.FilledTonalButton
import app.yougram.feature.security.data.AppLock
import app.yougram.feature.security.data.LockType
import app.yougram.feature.security.data.VerifyResult
import app.yougram.feature.settings.component.ToneBadge
import app.yougram.feature.settings.component.rememberSlowSpin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Оборачивает всё приложение: пока оно заблокировано, поверх рисуется экран блокировки.
 * Содержимое остаётся в композиции (чтобы сохранился стек навигации), но скрыто от касаний и экранных читалок.
 */
@Composable
fun LockGate(appLock: AppLock, promptEnabled: Boolean = true, content: @Composable () -> Unit) {
    val locked by appLock.locked.collectAsState()
    val focusManager = LocalFocusManager.current
    val effects = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val spatial = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()

    // Экран блокировки остаётся на виду ещё UnlockAnimMillis после снятия блокировки — пока играет анимация разблокировки.
    var shown by remember { mutableStateOf(locked) }
    var unlocking by remember { mutableStateOf(false) }
    LaunchedEffect(locked) {
        if (locked) {
            focusManager.clearFocus(force = true)
            unlocking = false
            shown = true
        } else if (shown) {
            unlocking = true
            delay(UnlockAnimMillis)
            shown = false
            unlocking = false
        }
    }

    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .then(if (shown) Modifier.clearAndSetSemantics {} else Modifier),
        ) { content() }
        AnimatedVisibility(
            visible = shown,
            enter = fadeIn(effects),
            // Всю анимацию ухода рисует сам LockScreen (печеньки разлетаются, элементы летят на пользователя).
            exit = ExitTransition.None,
        ) {
            LockScreen(appLock, promptEnabled, unlocking)
        }
    }
}

private const val UnlockAnimMillis = 700L
private const val AppearAnimMillis = 800
private const val MinPinLength = 4
private const val MaxPinLength = 16

/** Размеры элементов экрана блокировки под доступную высоту: всё помещается без прокрутки. */
private class LockMetrics(
    val badge: Dp,
    val key: Dp,
    val gap: Dp,
    val submit: Dp,
    val pattern: Dp,
    val spacing: Dp,
)

private fun lockMetrics(height: Dp, landscape: Boolean): LockMetrics = when {
    landscape -> LockMetrics(64.dp, 48.dp, 6.dp, 44.dp, 160.dp, 8.dp)
    height < 520.dp -> LockMetrics(0.dp, 48.dp, 6.dp, 44.dp, 160.dp, 8.dp)
    height < 620.dp -> LockMetrics(0.dp, 56.dp, 8.dp, 52.dp, 200.dp, 8.dp)
    height < 740.dp -> LockMetrics(64.dp, 64.dp, 12.dp, 56.dp, 240.dp, 12.dp)
    else -> LockMetrics(96.dp, 76.dp, 16.dp, 64.dp, 280.dp, 20.dp)
}

@Composable
private fun LockScreen(appLock: AppLock, promptEnabled: Boolean, unlocking: Boolean) {
    val settings by appLock.settings.collectAsState()
    val lockedUntil by appLock.lockoutUntil.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var pin by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }
    var autoTried by remember { mutableStateOf(false) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(lockedUntil) {
        while (System.currentTimeMillis() < lockedUntil) {
            now = System.currentTimeMillis()
            delay(500)
        }
        now = System.currentTimeMillis()
    }
    val remainingSec = ((lockedUntil - now + 999) / 1000).toInt().coerceAtLeast(0)
    val lockedOut = remainingSec > 0

    fun tryBiometric() {
        if (settings.biometric) {
            showBiometricPrompt(context, appLock, "Разблокировка Yougram", onSuccess = { appLock.unlockByBiometric() })
        }
    }

    // Отпечаток предлагается один раз — когда экран активен и сплеш уже закончился; дальше — кнопкой.
    var resumed by remember { mutableStateOf(false) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { resumed = true }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { resumed = false }
    LaunchedEffect(promptEnabled, resumed) {
        if (promptEnabled && resumed && !autoTried) {
            autoTried = true
            tryBiometric()
        }
    }

    // «Назад» на экране блокировки сворачивает приложение, а не двигает навигацию под ним.
    BackHandler { (context as? Activity)?.moveTaskToBack(true) }

    fun submit(secret: String) {
        scope.launch {
            when (appLock.verify(secret)) {
                VerifyResult.Success -> Unit
                VerifyResult.Wrong -> {
                    message = "Неверный код"
                    isError = true
                    pin = ""
                }
                is VerifyResult.LockedOut -> {
                    message = null
                    isError = true
                    pin = ""
                }
            }
        }
    }

    // Кнопки «Разблокировать» нет: как только набран верный пин, приложение открывается само.
    // Если длина пина известна — проверяем ровно на ней (одна попытка). Иначе (пин из старой версии)
    // на каждой цифре тихо сверяем без штрафа, а неверный код засчитываем только на максимальной длине.
    fun autoSubmit(value: String) {
        if (value.length < MinPinLength) return
        val known = appLock.pinLength
        when {
            known > 0 -> if (value.length == known) submit(value)
            value.length >= MaxPinLength -> submit(value)
            else -> scope.launch { if (appLock.matches(value)) submit(value) }
        }
    }

    val scheme = MaterialTheme.colorScheme
    val spin = rememberSlowSpin(60_000)
    val heroSpin = rememberSlowSpin(24_000)

    // Анимация замка: при появлении он «защёлкивается» (открытый → закрытый), при разблокировке открывается и подпрыгивает.
    var latched by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(220)
        latched = true
    }
    val lockIcon = if (unlocking || !latched) Icons.Filled.LockOpen else Icons.Filled.Lock
    val badgeScale by animateFloatAsState(
        targetValue = if (unlocking) 1.22f else 1f,
        animationSpec = spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow),
        label = "unlockBadgeScale",
    )
    // Появление экрана: печеньки стартуют за углами и заезжают на место, элементы растут от маленьких до обычных.
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }
    val appear by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(AppearAnimMillis, easing = FastOutSlowInEasing),
        label = "lockAppear",
    )
    // 0 → 1 за время разблокировки: печеньки разъезжаются по углам, содержимое летит на пользователя.
    val flyOut by animateFloatAsState(
        targetValue = if (unlocking) 1f else 0f,
        animationSpec = tween(UnlockAnimMillis.toInt(), easing = FastOutSlowInEasing),
        label = "unlockFlyOut",
    )
    val badgeContainer by animateColorAsState(
        targetValue = when {
            isError -> scheme.errorContainer
            unlocking -> scheme.primary
            else -> scheme.primaryContainer
        },
        animationSpec = tween(250),
        label = "unlockBadgeColor",
    )
    val badgeContent by animateColorAsState(
        targetValue = when {
            isError -> scheme.onErrorContainer
            unlocking -> scheme.onPrimary
            else -> scheme.onPrimaryContainer
        },
        animationSpec = tween(250),
        label = "unlockBadgeContent",
    )
    // Фон тает ближе к концу, чтобы приложение проявлялось, пока печеньки улетают.
    Surface(Modifier.fillMaxSize(), color = scheme.background.copy(alpha = (1f - flyOut * 1.15f).coerceIn(0f, 1f))) {
        Box(Modifier.fillMaxSize()) {
            // Фон: две огромные медленно вращающиеся фигуры, видны только как мягкие пятна цвета темы.
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 150.dp, y = (-130).dp)
                    .size(420.dp)
                    .graphicsLayer {
                        rotationZ = spin()
                        // Верхняя печенька уезжает в правый верхний угол за экран.
                        val d = 700.dp.toPx() * (flyOut + (1f - appear))
                        translationX = d
                        translationY = -d
                    }
                    .background(
                        (if (isError) scheme.errorContainer else scheme.primaryContainer).copy(alpha = 0.35f),
                        MaterialShapes.Cookie12Sided.toShape(),
                    ),
            )
            Box(
                Modifier
                    .align(Alignment.BottomStart)
                    .offset(x = (-130).dp, y = 150.dp)
                    .size(340.dp)
                    .graphicsLayer {
                        rotationZ = -spin()
                        // Нижний клевер уезжает в левый нижний угол за экран.
                        val d = 700.dp.toPx() * (flyOut + (1f - appear))
                        translationX = -d
                        translationY = d
                    }
                    .background(scheme.tertiaryContainer.copy(alpha = 0.30f), MaterialShapes.Clover4Leaf.toShape()),
            )

            // Без прокрутки: размеры подбираются под высоту экрана, в альбомной ориентации — две колонки.
            BoxWithConstraints(
                Modifier
                    .fillMaxSize()
                    .systemBarsPadding()
                    // Текст, иконки и кнопки «летят» на пользователя: растут и растворяются.
                    .graphicsLayer {
                        // При появлении элементы маленькие (35%) и расширяются до нормального размера.
                        val k = (0.35f + 0.65f * appear) * (1f + 1.8f * flyOut)
                        scaleX = k
                        scaleY = k
                        alpha = (appear * 1.5f).coerceIn(0f, 1f) * (1f - flyOut * 1.3f).coerceIn(0f, 1f)
                    },
            ) {
                val landscape = maxWidth > maxHeight
                val m = lockMetrics(maxHeight, landscape)

                val header: @Composable () -> Unit = {
                    if (m.badge > 0.dp) {
                        Box(Modifier.graphicsLayer { scaleX = badgeScale; scaleY = badgeScale }) {
                            ToneBadge(
                                polygon = when {
                                    isError -> MaterialShapes.SoftBurst
                                    unlocking -> MaterialShapes.Sunny
                                    else -> MaterialShapes.Cookie9Sided
                                },
                                icon = lockIcon,
                                container = badgeContainer,
                                content = badgeContent,
                                size = m.badge,
                                iconSize = m.badge * 0.44f,
                                rotation = heroSpin,
                            )
                        }
                        Spacer(Modifier.height(m.spacing))
                    }
                    Text(
                        if (unlocking) "Yougram разблокирован" else "Yougram заблокирован",
                        style = if (m.badge >= 96.dp) MaterialTheme.typography.headlineMediumEmphasized else MaterialTheme.typography.titleLargeEmphasized,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(m.spacing))
                    val hint = when {
                        unlocking -> "Разблокировано"
                        lockedOut -> tr("Слишком много попыток. Повторите через {0} с", remainingSec)
                        message != null -> message.orEmpty()
                        settings.type == LockType.Pattern -> "Нарисуйте графический ключ"
                        else -> "Введите пин-код"
                    }
                    Surface(
                        shape = CircleShape,
                        color = when {
                            isError -> scheme.errorContainer
                            unlocking -> scheme.primaryContainer
                            else -> scheme.surfaceContainerHigh
                        },
                        contentColor = when {
                            isError -> scheme.onErrorContainer
                            unlocking -> scheme.onPrimaryContainer
                            else -> scheme.onSurfaceVariant
                        },
                    ) {
                        Text(
                            hint,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                            style = MaterialTheme.typography.titleSmall,
                            textAlign = TextAlign.Center,
                        )
                    }
                }

                val input: @Composable () -> Unit = {
                    if (settings.type == LockType.Pattern) {
                        Surface(shape = RoundedCornerShape(40.dp), color = scheme.surfaceContainerLow.copy(alpha = 0.9f)) {
                            PatternPad(
                                onComplete = { secret ->
                                    if (secret.split(",").size < 4) {
                                        message = "Слишком короткий ключ"
                                        isError = true
                                    } else {
                                        submit(secret)
                                    }
                                },
                                modifier = Modifier.padding(16.dp).size(m.pattern),
                                enabled = !lockedOut && !unlocking,
                                isError = isError,
                                onStart = {
                                    isError = false
                                    message = null
                                },
                            )
                        }
                        if (settings.biometric) {
                            Spacer(Modifier.height(m.spacing))
                            FilledTonalButton(
                                onClick = { tryBiometric() },
                                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
                            ) {
                                Icon(Icons.Filled.Fingerprint, contentDescription = null, modifier = Modifier.size(22.dp))
                                Spacer(Modifier.width(10.dp))
                                Text("Отпечаток или лицо", style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    } else {
                        PinEntry(
                            value = pin,
                            onValueChange = { newPin ->
                                pin = newPin
                                isError = false
                                message = null
                                autoSubmit(newPin)
                            },
                            onSubmit = { submit(pin) },
                            enabled = !lockedOut && !unlocking,
                            isError = isError,
                            showSubmit = false,
                            keySize = m.key,
                            keyGap = m.gap,
                            submitHeight = m.submit,
                            extraKey = if (settings.biometric) {
                                { BiometricKey(onClick = { tryBiometric() }, size = m.key) }
                            } else null,
                        )
                    }
                }

                if (landscape) {
                    Row(
                        Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                    ) {
                        Column(
                            Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) { header() }
                        Column(
                            Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) { input() }
                    }
                } else {
                    Column(
                        Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        header()
                        Spacer(Modifier.height(m.spacing + 8.dp))
                        input()
                    }
                }
            }
        }
    }
}