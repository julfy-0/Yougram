@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.yougram.feature.settings.privacy

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import app.yougram.core.i18n.Text
import app.yougram.core.i18n.tr
import app.yougram.core.ui.component.Button
import app.yougram.core.ui.component.TextButton
import app.yougram.core.ui.rememberReduceMotion
import app.yougram.feature.settings.component.PolygonBadge

private const val LoginLinkPrefix = "tg://login?token="

/** Полноэкранный сканер QR-кода для входа на другом устройстве; [onResult] получает ссылку tg://login?token=... */
@Composable
fun QrScannerDialog(onResult: (String) -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    fun hasCamera() = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

    var granted by remember { mutableStateOf(hasCamera()) }
    var denied by remember { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        granted = it
        denied = !it
    }
    LaunchedEffect(Unit) { if (!granted) launcher.launch(Manifest.permission.CAMERA) }
    // Вернулись из системных настроек с выданным разрешением — сразу включаем камеру.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        if (hasCamera()) {
            granted = true
            denied = false
        }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            if (granted) {
                QrCameraPreview(
                    onQr = { text -> if (text.startsWith(LoginLinkPrefix)) onResult(text) },
                    modifier = Modifier.fillMaxSize(),
                )
                ScanOverlay(Modifier.fillMaxSize())
                ScanHintCard(Modifier.align(Alignment.BottomCenter))
            } else if (denied) {
                PermissionCard(
                    onOpenSettings = {
                        context.startActivity(
                            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                        )
                    },
                    onRetry = { launcher.launch(Manifest.permission.CAMERA) },
                    modifier = Modifier.align(Alignment.Center),
                )
            }
            FilledTonalIconButton(
                onClick = onDismiss,
                modifier = Modifier.statusBarsPadding().padding(12.dp).size(48.dp).align(Alignment.TopStart),
            ) {
                Icon(Icons.Filled.Close, contentDescription = tr("Закрыть"))
            }
        }
    }
}

/** Затемнение с «окошком»-видоискателем: скруглённая рамка мягко «дышит». */
@Composable
private fun ScanOverlay(modifier: Modifier = Modifier) {
    val reduce = rememberReduceMotion()
    val transition = rememberInfiniteTransition(label = "scanFrame")
    val pulse by transition.animateFloat(
        initialValue = 1f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "scanPulse",
    )
    Canvas(modifier.graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }) {
        val base = minOf(size.width, size.height) * 0.68f
        val side = base * (if (reduce) 1f else pulse)
        val topLeft = Offset((size.width - side) / 2f, (size.height - side) / 2f - size.height * 0.05f)
        val radius = CornerRadius(44.dp.toPx())
        drawRect(Color.Black.copy(alpha = 0.55f))
        drawRoundRect(Color.Black, topLeft, Size(side, side), radius, blendMode = BlendMode.Clear)
        drawRoundRect(Color.White, topLeft, Size(side, side), radius, style = Stroke(width = 4.dp.toPx()))
    }
}

/** Подсказка внизу экрана. */
@Composable
private fun ScanHintCard(modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth().navigationBarsPadding().padding(12.dp),
        shape = RoundedCornerShape(32.dp),
        color = scheme.surfaceContainerHigh,
    ) {
        Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            PolygonBadge(MaterialShapes.Cookie6Sided, Icons.Filled.QrCodeScanner, tone = 0, size = 56.dp, iconSize = 28.dp)
            Spacer(Modifier.width(16.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Сканируйте QR-код", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Наведите камеру на QR-код в Telegram Desktop или Telegram Web",
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** Карточка, когда нет доступа к камере: объясняет причину и даёт два действия. */
@Composable
private fun PermissionCard(onOpenSettings: () -> Unit, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth().padding(24.dp),
        shape = RoundedCornerShape(32.dp),
        color = scheme.surfaceContainerHigh,
    ) {
        Column(
            Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PolygonBadge(MaterialShapes.SoftBurst, Icons.Filled.CameraAlt, tone = 1, size = 88.dp, iconSize = 40.dp)
            Text("Доступ к камере", style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
            Text(
                "Нужен доступ к камере, чтобы отсканировать QR-код.",
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.size(4.dp))
            Button(onClick = onOpenSettings, modifier = Modifier.fillMaxWidth()) { Text("Открыть настройки") }
            TextButton(onClick = onRetry) { Text("Повторить") }
        }
    }
}
