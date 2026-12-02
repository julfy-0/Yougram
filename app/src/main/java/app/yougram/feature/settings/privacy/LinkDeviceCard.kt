@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.yougram.feature.settings.privacy

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import app.yougram.core.i18n.Text
import app.yougram.core.i18n.tr
import app.yougram.core.settings.PlateArea
import app.yougram.core.ui.columnItemAppear
import app.yougram.core.ui.component.Button
import app.yougram.core.ui.glass.plateColor
import app.yougram.feature.settings.component.rememberSlowSpin

/**
 * Карточка «Войдите в Telegram Desktop или Web, отсканировав QR-код» (Material 3 Expressive):
 * ноутбук на медленно вращающейся фигуре-«печеньке» и крупная кнопка-таблетка, которая меняет форму при нажатии.
 */
@Composable
fun LinkDeviceCard(onScan: () -> Unit, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val accent = scheme.primary
    val spin = rememberSlowSpin()
    val backdrop = MaterialShapes.Cookie9Sided.toShape()
    Surface(
        modifier = modifier.fillMaxWidth().columnItemAppear(),
        shape = RoundedCornerShape(32.dp),
        color = plateColor(PlateArea.Settings),
    ) {
        Column(
            Modifier.padding(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Box(Modifier.size(width = 200.dp, height = 176.dp), contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .size(176.dp)
                        .graphicsLayer { rotationZ = spin() }
                        .background(scheme.primaryContainer, backdrop),
                )
                LaptopIllustration()
            }
            Text(
                text = buildAnnotatedString {
                    append(tr("Войдите в "))
                    withStyle(SpanStyle(color = accent)) { append("Telegram Desktop") }
                    append(tr(" или "))
                    withStyle(SpanStyle(color = accent)) { append("Telegram Web") }
                    append(tr(", отсканировав QR-код."))
                },
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
            )
            Button(
                onClick = onScan,
                modifier = Modifier.fillMaxWidth().height(64.dp),
            ) {
                Icon(Icons.Filled.QrCodeScanner, contentDescription = null, modifier = Modifier.size(24.dp))
                Spacer(Modifier.size(12.dp))
                Text("Добавить устройство", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}
