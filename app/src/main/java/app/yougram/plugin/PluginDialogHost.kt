package app.yougram.plugin

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import app.yougram.core.ui.component.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import app.yougram.core.i18n.UiText as Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import app.yougram.feature.settings.component.CheckSwitch

/** Рисует собственные окна плагинов (show_dialog). Ставится один раз в корне приложения. */
@Composable
fun PluginDialogHost() {
    val api = LocalPluginApi.current ?: return
    val dialogs by api.dialogs.collectAsState()
    val current = dialogs.firstOrNull() ?: return
    key(current.pluginId, current.id) { PluginDialogView(current, api) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PluginDialogView(d: PluginDialog, api: PluginApi) {
    val values = remember { mutableStateMapOf<String, String>().also { m -> d.fields.forEach { if (it.key.isNotEmpty()) m[it.key] = it.default } } }
    val press = { id: String -> api.finishDialog(d, id, values.toMap()) }
    val dismiss = { api.dismissDialog(d) }
    val body: @Composable () -> Unit = {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (d.message.isNotEmpty()) Text(d.message, style = MaterialTheme.typography.bodyMedium)
            d.fields.forEach { PluginDialogFieldView(it, values) }
        }
    }
    val buttons: @Composable () -> Unit = {
        d.buttons.forEach { b ->
            TextButton(onClick = { press(b.id) }) {
                Text(b.title, color = if (b.danger) MaterialTheme.colorScheme.error else Color.Unspecified)
            }
        }
    }
    if (d.sheet) {
        ModalBottomSheet(onDismissRequest = dismiss) {
            Column(Modifier.padding(horizontal = 20.dp).navigationBarsPadding(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (d.title.isNotEmpty()) Text(d.title, style = MaterialTheme.typography.titleLarge)
                body()
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) { buttons() }
                Spacer(Modifier.height(12.dp))
            }
        }
    } else {
        AlertDialog(
            onDismissRequest = { if (d.cancelable) dismiss() },
            title = if (d.title.isNotEmpty()) ({ Text(d.title) }) else null,
            text = body,
            confirmButton = buttons,
        )
    }
}

@Composable
private fun PluginDialogFieldView(f: PluginDialogField, values: MutableMap<String, String>) {
    val value = values[f.key].orEmpty()
    when (f.type) {
        "label" -> Text(f.title, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        "divider" -> HorizontalDivider()
        "switch" -> Row(
            Modifier.fillMaxWidth().clickable { values[f.key] = (value != "true").toString() },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(f.title, style = MaterialTheme.typography.titleMedium)
                if (f.subtitle.isNotEmpty()) Text(f.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            CheckSwitch(value == "true") { values[f.key] = it.toString() }
        }
        "choice" -> Column {
            Text(f.title, style = MaterialTheme.typography.titleMedium)
            f.options.forEach { opt ->
                Row(Modifier.fillMaxWidth().clickable { values[f.key] = opt.value }, verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = value == opt.value, onClick = { values[f.key] = opt.value })
                    Text(opt.title)
                }
            }
        }
        "slider" -> Column {
            Text("${f.title}: ${value.toDoubleOrNull()?.let { if (it % 1.0 == 0.0) it.toLong().toString() else "%.2f".format(it) } ?: value}")
            Slider(
                value = (value.toDoubleOrNull() ?: f.min).toFloat().coerceIn(f.min.toFloat(), f.max.toFloat()),
                onValueChange = { values[f.key] = it.toString() },
                valueRange = f.min.toFloat()..f.max.toFloat(),
            )
        }
        else -> OutlinedTextField( // text | number
            value = value,
            onValueChange = { values[f.key] = it },
            label = { Text(f.title) },
            supportingText = if (f.subtitle.isNotEmpty()) ({ Text(f.subtitle) }) else null,
            singleLine = !f.multiline,
            keyboardOptions = if (f.type == "number") KeyboardOptions(keyboardType = KeyboardType.Decimal) else KeyboardOptions.Default,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
