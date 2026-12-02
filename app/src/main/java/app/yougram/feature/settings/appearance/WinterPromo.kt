package app.yougram.feature.settings.appearance

import app.yougram.core.i18n.tr
import android.content.Context
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import app.yougram.core.ui.component.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import app.yougram.core.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.yougram.core.ui.theme.WinterAccent
import app.yougram.feature.splash.ui.WinterBgBottom
import app.yougram.feature.splash.ui.WinterBgTop
import app.yougram.feature.splash.ui.WinterEvent
import app.yougram.feature.splash.ui.WinterIce
import app.yougram.feature.splash.ui.drawSnowflake
import app.yougram.feature.splash.ui.winterFall
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.LocalDateTime

private val WinterPromoDark = Color(0xFF04203A)

private const val WinterPromoKey = "winter_2026"

/** Показывать ли экран зимнего ивента: пока ивент идёт и пользователь его ещё не закрывал. */
fun shouldShowWinterPromo(context: Context): Boolean {
    if (!WinterEvent.isActive()) return false
    val prefs = context.getSharedPreferences("yougram_promo", Context.MODE_PRIVATE)
    return !prefs.getBoolean(WinterPromoKey, false)
}

/** Запоминает, что экран показан: второй раз он не появится. */
fun markWinterPromoSeen(context: Context) {
    context.getSharedPreferences("yougram_promo", Context.MODE_PRIVATE)
        .edit().putBoolean(WinterPromoKey, true).apply()
}

private class WinterPage(val title: String, val text: String)

private val WinterPages = listOf(
    WinterPage(
        "Зимний ивент",
        "Yougram встречает Новый год. Событие идёт до 23:59 14 января.",
    ),
    WinterPage(
        "Новая заставка",
        "При запуске идёт снег, а по центру светится ледяной индикатор загрузки.",
    ),
    WinterPage(
        "Снег в шапке",
        "В верхней панели приложения тихонько падают снежинки.",
    ),
    WinterPage(
        "Ледяной акцент",
        "На время ивента приложение окрашено в морозный голубой. Выключить оформление можно в «Настройки → Внешний вид и чаты».",
    ),
    WinterPage(
        "Успейте до 14 января",
        "Ивент закончится в 23:59 14 января. Потом снег растает до следующей зимы.",
    ),
)

/**
 * Полноэкранный рассказ про зимний ивент: несколько экранов со свайпом и кнопкой «Далее» / «Начать».
 * Закрытие (кнопка на последнем экране или «назад») вызывает [onClose].
 */
@Composable
fun WinterPromo(onClose: () -> Unit) {
    val pager = rememberPagerState { WinterPages.size }
    val scope = rememberCoroutineScope()
    val last = pager.currentPage == WinterPages.lastIndex
    val pulse by rememberInfiniteTransition(label = "flake").animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(tween(1600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "flakeScale",
    )

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(WinterBgTop, Color(0xFF12305A), WinterBgBottom)))
                .winterFall(speedScale = 1.5f, darkBackground = true, density = 30),
        ) {
            Column(
                Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                HorizontalPager(state = pager, modifier = Modifier.weight(1f).fillMaxWidth()) { index ->
                    WinterPageContent(index, pulse)
                }

                Row(
                    Modifier.padding(vertical = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    repeat(WinterPages.size) { i ->
                        val selected = pager.currentPage == i
                        val w by animateDpAsState(if (selected) 24.dp else 8.dp, label = "dotW")
                        val c by animateColorAsState(
                            if (selected) WinterIce else Color.White.copy(alpha = 0.3f),
                            label = "dotC",
                        )
                        Box(Modifier.width(w).height(8.dp).clip(CircleShape).background(c))
                    }
                }

                Button(
                    onClick = {
                        if (last) onClose()
                        else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) }
                    },
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = WinterIce, contentColor = WinterPromoDark),
                ) {
                    Text(
                        if (last) "Начать" else "Далее",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun WinterPageContent(index: Int, pulse: Float) {
    val page = WinterPages[index]
    Column(
        Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        when (index) {
            0 -> WinterGlowBox {
                Canvas(Modifier.size(170.dp)) {
                    val s = size.minDimension * pulse
                    translate(size.width / 2f, size.height / 2f) { drawSnowflake(s, WinterIce) }
                }
            }
            1 -> WinterGlowBox {
                Canvas(Modifier.size(220.dp)) {
                    translate(size.width * 0.5f, size.height * 0.55f) { drawSnowflake(size.width * 0.55f, Color.White) }
                    translate(size.width * 0.17f, size.height * 0.24f) { drawSnowflake(size.width * 0.24f, WinterIce) }
                    translate(size.width * 0.86f, size.height * 0.2f) { drawSnowflake(size.width * 0.16f, WinterIce) }
                    translate(size.width * 0.8f, size.height * 0.86f) { drawSnowflake(size.width * 0.2f, Color.White.copy(alpha = 0.7f)) }
                }
            }
            2 -> {
                // Макет верхней панели с тем же снегопадом.
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .background(Color.White.copy(alpha = 0.10f))
                        .winterFall(speedScale = 3f, darkBackground = true, density = 22),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Text(
                        "Yougram",
                        modifier = Modifier.padding(start = 24.dp),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                }
            }
            3 -> WinterGlowBox {
                // Образец акцента: кружки оттенков ледяного голубого.
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    listOf(Color(0xFFBDE8FF), WinterIce, WinterAccent, Color(0xFF1565C0)).forEachIndexed { i, c ->
                        val d = if (i == 2) 64.dp else 44.dp
                        Box(Modifier.size(d).clip(CircleShape).background(c))
                    }
                }
            }
            else -> {
                val left = Duration.between(LocalDateTime.now(), WinterEvent.End).let { if (it.isNegative) Duration.ZERO else it }
                WinterGlowBox {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("⛄", fontSize = 64.sp)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Осталось",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White.copy(alpha = 0.7f),
                        )
                        Text(
                            tr("{0} дн. {1} ч.", left.toDays(), left.toHours() % 24),
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Bold,
                            color = WinterIce,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(28.dp))
        Text(
            page.title,
            style = MaterialTheme.typography.headlineMediumEmphasized,
            color = Color.White,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            page.text,
            style = MaterialTheme.typography.bodyLarge,
            color = Color.White.copy(alpha = 0.75f),
            textAlign = TextAlign.Center,
        )
    }
}

/** Ледяное свечение за иллюстрацией экрана. */
@Composable
private fun WinterGlowBox(content: @Composable () -> Unit) {
    Box(contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(300.dp)
                .background(
                    Brush.radialGradient(listOf(WinterIce.copy(alpha = 0.32f), Color.Transparent)),
                    CircleShape,
                ),
        )
        content()
    }
}
