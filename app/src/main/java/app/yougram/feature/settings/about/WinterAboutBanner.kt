package app.yougram.feature.settings.about

import app.yougram.core.i18n.tr
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import app.yougram.core.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.yougram.feature.splash.ui.WinterBgBottom
import app.yougram.feature.splash.ui.WinterBgTop
import app.yougram.feature.splash.ui.WinterIce
import app.yougram.feature.splash.ui.drawSnowflake
import kotlin.random.Random

/** Зимний баннер «О приложении»: показывается вместо обычного, пока идёт зимний ивент. */
@Composable
internal fun WinterAboutBanner(modifier: Modifier = Modifier) {
    // Своя картинка: app/src/main/res/drawable/about_banner_winter.png (1000×400, 2.5:1).
    // Нет файла — рисуем баннер кодом ниже.
    val context = LocalContext.current
    val customRes = remember {
        context.resources.getIdentifier("about_banner_winter", "drawable", context.packageName)
    }
    if (customRes != 0) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(180.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(WinterBgBottom),
        ) {
            Image(
                painter = painterResource(id = customRes),
                contentDescription = tr("Зимний баннер Yougram"),
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        }
        return
    }
    // Неподвижные «звёзды»-снежинки на фоне: одинаковые при каждом показе.
    val dots = remember {
        val r = Random(9)
        List(36) { Triple(r.nextFloat(), r.nextFloat(), 1f + r.nextFloat() * 2.2f) }
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(180.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.verticalGradient(listOf(WinterBgTop, WinterBgBottom))),
        contentAlignment = Alignment.CenterStart,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val glowCenter = Offset(size.height * 0.75f, size.height / 2f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(WinterIce.copy(alpha = 0.32f), Color.Transparent),
                    center = glowCenter,
                    radius = size.height * 0.95f,
                ),
                radius = size.height * 0.95f,
                center = glowCenter,
            )
            dots.forEach { (x, y, r) ->
                drawCircle(Color.White.copy(alpha = 0.55f), radius = r.dp.toPx(), center = Offset(x * size.width, y * size.height))
            }
            // Крупные полупрозрачные снежинки по углам.
            translate(size.width - 30.dp.toPx(), 34.dp.toPx()) { drawSnowflake(110.dp.toPx(), Color.White.copy(alpha = 0.18f)) }
            translate(size.width - 90.dp.toPx(), size.height - 20.dp.toPx()) { drawSnowflake(70.dp.toPx(), Color.White.copy(alpha = 0.14f)) }
            // Сугроб снизу.
            drawOval(
                Color.White.copy(alpha = 0.10f),
                topLeft = Offset(-size.width * 0.1f, size.height * 0.86f),
                size = androidx.compose.ui.geometry.Size(size.width * 1.2f, size.height * 0.4f),
            )
        }
        Row(
            modifier = Modifier.padding(horizontal = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Canvas(Modifier.size(104.dp)) {
                translate(size.width / 2f, size.height / 2f) { drawSnowflake(size.minDimension * 0.92f, WinterIce) }
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "Yougram",
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    color = WinterIce,
                )
                Text(
                    "❄️ С Новым годом!",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White.copy(alpha = 0.85f),
                )
            }
        }
    }
}
