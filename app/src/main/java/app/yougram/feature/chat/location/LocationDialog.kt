package app.yougram.feature.chat.location

import app.yougram.core.ui.theme.selectionChipColors
import android.Manifest
import android.location.Location
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import app.yougram.core.ui.component.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.yougram.core.i18n.Text
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.debounce
import kotlin.math.roundToInt
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip

private val ProximityRadii = listOf(0 to "Без оповещения", 100 to "100 м", 500 to "500 м", 1000 to "1 км", 5000 to "5 км")

private val LivePeriods = listOf(15 * 60 to "15 мин", 60 * 60 to "1 час", 8 * 60 * 60 to "8 часов")

/**
 * Выбор геопозиции на весь экран: карта, которую можно двигать (отправить выбранную точку или своё местоположение),
 * трансляция на 15 минут / 1 час / 8 часов и поиск мест рядом с центром карты ([searchVenues]).
 */
@OptIn(FlowPreview::class)
@Composable
fun LocationDialog(
    onDismiss: () -> Unit,
    onSend: (latitude: Double, longitude: Double, accuracy: Double, livePeriod: Int, proximityRadius: Int) -> Unit,
    onSendVenue: (VenueItem) -> Unit,
    searchVenues: suspend (query: String, latitude: Double, longitude: Double) -> List<VenueItem>,
    /** Оповещение о приближении доступно только в личных чатах. */
    allowProximity: Boolean = false,
) {
    var radius by remember { mutableStateOf(0) }
    val context = LocalContext.current
    var granted by remember { mutableStateOf(hasLocationPermission(context)) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        granted = hasLocationPermission(context)
    }
    LaunchedEffect(Unit) {
        if (!granted) launcher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
    }
    var fix by remember { mutableStateOf<Location?>(null) }
    DisposableEffect(granted) {
        val stop = if (granted) startLocationUpdates(context, 2_000L, 0f) { fix = it } else ({})
        onDispose { stop() }
    }

    val map = remember { PickerMapState(50.0, 30.0, 3) }
    val fixNow by rememberUpdatedState(fix)
    var firstFix by remember { mutableStateOf(true) }
    LaunchedEffect(fix) {
        val f = fix ?: return@LaunchedEffect
        if (firstFix) {
            firstFix = false
            map.zoomBy(15 - map.zoom)
            map.moveTo(f.latitude, f.longitude)
        } else if (!map.userMoved) {
            map.moveTo(f.latitude, f.longitude)
        }
    }

    // Центр, вокруг которого ищем места: обновляется после остановки карты.
    var searchPoint by remember { mutableStateOf<Pair<Double, Double>?>(null) }
    LaunchedEffect(Unit) {
        snapshotFlow { map.latitude to map.longitude }.debounce(700).collect {
            if (map.userMoved || fixNow != null) searchPoint = it
        }
    }
    var query by remember { mutableStateOf("") }
    var venues by remember { mutableStateOf<List<VenueItem>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    LaunchedEffect(query, searchPoint) {
        val p = searchPoint ?: return@LaunchedEffect
        delay(300)
        loading = true
        venues = searchVenues(query, p.first, p.second)
        loading = false
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxWidth().height(300.dp)) {
                    PickerMap(map, fix?.let { it.latitude to it.longitude }, Modifier.fillMaxSize())
                    FilledIconButton(
                        onClick = onDismiss,
                        modifier = Modifier.statusBarsPadding().padding(12.dp).align(Alignment.TopStart),
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                        ),
                    ) { Icon(Icons.Filled.Close, contentDescription = "Закрыть") }
                    Column(
                        Modifier.align(Alignment.BottomEnd).padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val c = IconButtonDefaults.filledIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                        )
                        FilledIconButton(onClick = { map.zoomBy(1) }, colors = c) { Icon(Icons.Filled.Add, contentDescription = "Приблизить") }
                        FilledIconButton(onClick = { map.zoomBy(-1) }, colors = c) { Icon(Icons.Filled.Remove, contentDescription = "Отдалить") }
                        FilledIconButton(
                            onClick = {
                                val f = fix
                                if (f != null) {
                                    map.moveTo(f.latitude, f.longitude, resetMoved = true)
                                } else if (!granted) {
                                    launcher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                                }
                            },
                            colors = c,
                        ) { Icon(Icons.Filled.MyLocation, contentDescription = "Моё местоположение") }
                    }
                }

                LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(bottom = 24.dp)) {
                    item {
                        val f = fix
                        val chosen = map.userMoved || f == null
                        if (chosen) {
                            ActionRow(
                                title = "Отправить выбранную точку",
                                subtitle = "%.5f, %.5f".format(map.latitude, map.longitude),
                            ) { onSend(map.latitude, map.longitude, 0.0, 0, 0) }
                        } else {
                            ActionRow(
                                title = "Отправить моё местоположение",
                                subtitle = "Точность: ±${f!!.accuracy.roundToInt()} м",
                            ) { onSend(f.latitude, f.longitude, f.accuracy.toDouble(), 0, 0) }
                        }
                        if (!granted) {
                            Text(
                                "Разрешите доступ к геолокации, чтобы отправить своё местоположение или начать трансляцию.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                            )
                        } else if (f == null) {
                            Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.width(12.dp))
                                Text("Определяем местоположение…", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    item {
                        val f = fix
                        if (f != null) {
                            HorizontalDivider(Modifier.padding(vertical = 8.dp))
                            Text(
                                "Транслировать геопозицию",
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.padding(horizontal = 16.dp),
                            )
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                for ((seconds, label) in LivePeriods) {
                                    FilledTonalButton(
                                        onClick = { onSend(f.latitude, f.longitude, f.accuracy.toDouble(), seconds, if (allowProximity) radius else 0) },
                                        modifier = Modifier.weight(1f),
                                        contentPadding = PaddingValues(horizontal = 4.dp),
                                    ) { Text(label, maxLines = 1) }
                                }
                            }
                            if (allowProximity) {
                                Text(
                                    "Сообщить, когда собеседник окажется рядом",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(start = 16.dp, top = 4.dp),
                                )
                                Row(
                                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    for ((meters, label) in ProximityRadii) {
                                        FilterChip(
                                            colors = selectionChipColors(),
                                            selected = radius == meters,
                                            onClick = { radius = meters },
                                            label = { Text(label, maxLines = 1) },
                                        )
                                    }
                                }
                                Text(
                                    "Оповещение придёт, когда вы и собеседник окажетесь ближе выбранного расстояния (собеседник тоже должен транслировать геопозицию).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                )
                            }
                            Text(
                                "Трансляция продолжается в фоне, пока показано уведомление; остановить её можно в чате или в уведомлении.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 16.dp),
                            )
                        }
                        HorizontalDivider(Modifier.padding(vertical = 8.dp))
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            singleLine = true,
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            trailingIcon = { if (loading) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp) },
                            placeholder = { Text("Поиск мест") },
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        )
                        Text(
                            "Места рядом с центром карты",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 4.dp),
                        )
                    }
                    if (searchPoint == null) {
                        item {
                            Text(
                                "Передвиньте карту или дождитесь определения местоположения.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 16.dp),
                            )
                        }
                    } else if (venues.isEmpty() && !loading) {
                        item {
                            Text(
                                "Ничего не найдено.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 16.dp),
                            )
                        }
                    }
                    items(venues, key = { it.id.ifEmpty { "${it.latitude},${it.longitude},${it.title}" } }) { v ->
                        Row(
                            Modifier.fillMaxWidth().clickable { onSendVenue(v) }.padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.size(40.dp)) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Filled.Place, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(v.title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (v.address.isNotBlank()) {
                                    Text(
                                        v.address,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionRow(title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary, modifier = Modifier.size(40.dp)) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.MyLocation, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
            }
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
