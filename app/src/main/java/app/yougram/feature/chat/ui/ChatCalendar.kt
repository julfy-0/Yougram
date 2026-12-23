package app.yougram.feature.chat.ui

import androidx.compose.material3.*
import app.yougram.core.i18n.UiText as Text
import androidx.compose.runtime.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.CancellationException
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import app.yougram.core.i18n.Localization
import app.yougram.core.i18n.tr
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

/** DatePicker возвращает дату в UTC. Границы дня в истории зависят от часового пояса устройства. */
internal fun chatDay(millis: Long, zone: ZoneId): IntRange {
    val day = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
    val from = day.atStartOfDay(zone).toEpochSecond()
    val until = day.plusDays(1).atStartOfDay(zone).toEpochSecond()
    return Math.toIntExact(from) until Math.toIntExact(until)
}

/** Edges are the oldest message of the newer slice, in reverse-chronological order. */
internal fun ChatUiState.withHistoryWindow(page: List<app.yougram.feature.chat.data.MessageItem>): ChatUiState {
    if (page.isEmpty()) return this
    val low = page.minOf { it.id }
    val high = page.maxOf { it.id }
    val upper = messages.lastOrNull { it.id > high }?.id
    val lower = messages.firstOrNull { it.id < low }?.id
    val gaps = historyGaps.toMutableSet()
    val detached = messages.none { it.id in low..high }
    val touchesBottom = lower != null &&
        messages.lastOrNull { it.id in low..high }?.id in historyGaps
    gaps.removeAll { it in low..high }
    if (detached && upper != null) gaps += upper
    if (lower != null && (detached || touchesBottom)) gaps += low
    return copy(messages = (messages + page).distinctBy { it.id }.sortedByDescending { it.id }, historyGaps = gaps)
}

internal fun selectedDays(first: LocalDate, second: LocalDate, zone: ZoneId): IntRange {
    val start = minOf(first, second).atStartOfDay(zone).toEpochSecond()
    val until = maxOf(first, second).plusDays(1).atStartOfDay(zone).toEpochSecond()
    return Math.toIntExact(start) until Math.toIntExact(until)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ChatCalendar(vm: ChatViewModel, onDismiss: () -> Unit, onDay: (IntRange) -> Unit) {
    val zone = remember { ZoneId.systemDefault() }
    val today = remember { LocalDate.now(zone) }
    val start = YearMonth.of(2013, 1)
    val end = YearMonth.from(today)
    var month by remember { mutableStateOf(end) }
    var selected by remember { mutableStateOf(today) }
    var from by remember { mutableStateOf<LocalDate?>(null) }
    var confirm by remember { mutableStateOf(false) }
    var pickDate by remember { mutableStateOf(false) }
    val marked = remember { mutableStateMapOf<LocalDate, Boolean>() }
    val language = Localization.current
    val locale = remember(language) {
        val base = Localization.languages.firstOrNull { it.code == language }?.base
        java.util.Locale.forLanguageTag((base ?: language).replace('_', '-'))
    }
    val label = remember(locale) { DateTimeFormatter.ofPattern("LLLL yyyy", locale) }
    val date = remember { DateTimeFormatter.ofPattern("dd.MM.yyyy") }
    var loading by remember { mutableStateOf(false) }
    var unavailable by remember { mutableStateOf(false) }
    val complete = remember(vm) { mutableSetOf<YearMonth>() }
    LaunchedEffect(vm, month) {
        unavailable = false
        if (month in complete) return@LaunchedEffect
        loading = true
        try {
            val first = month.atDay(1)
            val bounds = selectedDays(first, minOf(today, month.atEndOfMonth()), zone)
            var cursor = 0L
            if (month < end) {
                val anchor = vm.emojiRepository.calendarAnchor(vm.chatId, bounds)
                if (anchor == null) {
                    complete += month
                    return@LaunchedEffect
                }
                cursor = anchor.first
                marked[Instant.ofEpochSecond(anchor.second.toLong()).atZone(zone).toLocalDate()] = true
            }
            // Keep the cursor local to this month so a cancelled request cannot skip days.
            repeat(10) {
                val days = vm.calendarDays(cursor)
                for ((_, seconds) in days) {
                    val day = Instant.ofEpochSecond(seconds.toLong()).atZone(zone).toLocalDate()
                    marked[day] = true
                }
                val next = days.minOfOrNull { it.first }
                if (next == null || next == cursor || days.any { it.second < bounds.first }) {
                    complete += month
                    return@LaunchedEffect
                }
                cursor = next
            }
            unavailable = true
        } catch (e: CancellationException) { throw e }
        catch (_: Exception) { unavailable = true }
        finally { loading = false }
    }
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(14.dp)) {
                val scheme = MaterialTheme.colorScheme
                val anchor = from
                Surface(shape = MaterialTheme.shapes.large, color = scheme.primaryContainer) {
                    Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(Icons.Filled.DateRange, null)
                        Column(Modifier.weight(1f)) {
                            Text(tr(if (anchor == null) "Перейти к дате" else "Выбранный период"),
                                style = MaterialTheme.typography.labelMedium)
                            Text(if (anchor == null) selected.format(date)
                                else minOf(anchor, selected).format(date) + " – " + maxOf(anchor, selected).format(date),
                                style = MaterialTheme.typography.titleMedium)
                        }
                        FilledTonalIconButton(onClick = { selected = today; month = end }) {
                            Icon(Icons.Filled.Today, tr("Сегодня"))
                        }
                    }
                }
                fun shiftMonth(next: YearMonth) {
                    month = next
                    selected = minOf(today, next.atDay(minOf(selected.dayOfMonth, next.lengthOfMonth())))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(enabled = month > start, onClick = { shiftMonth(month.minusMonths(1)) }) {
                        Icon(Icons.Filled.ChevronLeft, tr("Предыдущий месяц"))
                    }
                    TextButton(onClick = { pickDate = true }, modifier = Modifier.weight(1f)) {
                        Text(month.format(label).replaceFirstChar { it.titlecase(locale) }, style = MaterialTheme.typography.titleMedium)
                    }
                    IconButton(enabled = month < end, onClick = { shiftMonth(month.plusMonths(1)) }) {
                        Icon(Icons.Filled.ChevronRight, tr("Следующий месяц"))
                    }
                }
                if (loading) LinearProgressIndicator(Modifier.fillMaxWidth().height(2.dp)) else Spacer(Modifier.height(2.dp))
                Row {
                    for (n in 1..7) Box(Modifier.weight(1f).height(32.dp), contentAlignment = Alignment.Center) {
                        Text(java.time.DayOfWeek.of(n).getDisplayName(java.time.format.TextStyle.SHORT, locale),
                            style = MaterialTheme.typography.labelSmall)
                    }
                }
                val offset = month.atDay(1).dayOfWeek.value - 1
                repeat((offset + month.lengthOfMonth() + 6) / 7) { week ->
                    Row {
                        repeat(7) { dow ->
                            val number = 7 * week + dow + 1 - offset
                            val cell = Modifier.weight(1f).aspectRatio(1f)
                            if (number !in 1..month.lengthOfMonth()) Spacer(cell)
                            else {
                                val day = month.atDay(number)
                                val active = day == selected || day == anchor
                                val inside = anchor != null && day in minOf(anchor, selected)..maxOf(anchor, selected)
                                val background = if (active) scheme.primary else if (inside) scheme.primaryContainer else Color.Transparent
                                val ink = if (active) scheme.onPrimary else if (inside) scheme.onPrimaryContainer else scheme.onSurface
                                Box(cell.semantics { contentDescription = day.format(date) }.clip(CircleShape).background(background).clickable(enabled = day <= today) { selected = day },
                                    contentAlignment = Alignment.Center) {
                                    Text(number.toString(), color = if (day > today) ink.copy(alpha = .3f) else ink,
                                        style = MaterialTheme.typography.bodyMedium)
                                    if (marked.containsKey(day)) Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 3.dp)
                                        .size(4.dp).background(if (active) ink else scheme.primary, CircleShape))
                                }
                            }
                        }
                    }
                }
                Text(if (anchor != null) tr("Выберите конец периода") else if (unavailable) tr("Отметки недоступны")
                    else tr("Точками отмечены дни с сообщениями"), style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(vertical = 8.dp))
                if (vm.chatId > 0) TextButton(onClick = {
                    if (anchor == null) from = selected else confirm = true
                }) {
                    Text(tr(if (anchor == null) "Выбрать период для удаления" else "Удалить за период"), color = scheme.error)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = { if (anchor != null) from = null else onDismiss() }) { Text(tr("Отмена")) }
                    if (anchor == null) Button(onClick = { onDay(selectedDays(selected, selected, zone)) }) { Text(tr("Перейти")) }
                }
            }
        }
    }
    if (pickDate) {
        val picker = rememberDatePickerState(initialSelectedDateMillis = selected.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            yearRange = 2013..today.year)
        val choice = picker.selectedDateMillis?.let { Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate() }
        DatePickerDialog(onDismissRequest = { pickDate = false }, confirmButton = {
            TextButton(enabled = choice != null && choice <= today, onClick = {
                if (choice != null) { month = YearMonth.from(choice); selected = choice }
                pickDate = false
            }) { Text(tr("Выбрать")) }
        }, dismissButton = { TextButton(onClick = { pickDate = false }) { Text(tr("Отмена")) } }) { DatePicker(picker) }
    }
    if (confirm) from?.let { anchor ->
        val range = selectedDays(anchor, selected, zone)
        AlertDialog(onDismissRequest = { confirm = false }, title = { Text(tr("Удалить сообщения у себя?")) },
            text = { Text(tr("С {0} по {1} включительно. Отменить удаление нельзя.",
                minOf(anchor, selected).format(date), maxOf(anchor, selected).format(date))) },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text(tr("Отмена")) } },
            confirmButton = { TextButton(onClick = { onDismiss(); vm.deleteDays(range) }) {
                Text(tr("Удалить у меня"), color = MaterialTheme.colorScheme.error)
            } })
    }
}
