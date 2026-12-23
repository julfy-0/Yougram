@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)

package app.yougram.feature.assistant.ui

import app.yougram.core.ui.theme.selectionChipColors
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import app.yougram.core.ui.component.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import app.yougram.core.i18n.Text
import app.yougram.feature.assistant.data.AiChatTemplate
import app.yougram.feature.assistant.data.CustomModelConfig

/** Карточка «Своя модель (.task)» в списке нейросетей: выбрать файл, а если он уже загружен — выбрать/настроить. */
@Composable
internal fun CustomModelCard(
    imported: Boolean,
    selected: Boolean,
    config: CustomModelConfig,
    onPick: () -> Unit,
    onSelect: () -> Unit,
    onSettings: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = if (imported) onSelect else onPick,
        shape = RoundedCornerShape(28.dp),
        color = if (selected) scheme.primaryContainer else scheme.surfaceContainerHigh,
        contentColor = if (selected) scheme.onPrimaryContainer else scheme.onSurface,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(start = 16.dp, top = 14.dp, bottom = 14.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.FolderOpen, null, modifier = Modifier.size(32.dp))
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    if (imported) config.name.ifBlank { "Своя модель" } else "Своя модель (.task)",
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    if (imported) "${templateTitle(config.template)} · контекст ${config.maxTokens}" + if (selected) " · выбрана" else ""
                    else "Выбрать файл .task с устройства",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            if (imported) {
                IconButton(onClick = onSettings) { Icon(Icons.Filled.Tune, "Настроить модель") }
            } else {
                TextButton(onClick = onPick) { Text("Выбрать") }
            }
        }
    }
}

private fun templateTitle(t: AiChatTemplate) = when (t) {
    AiChatTemplate.GEMMA -> "Gemma"
    AiChatTemplate.CHATML -> "ChatML (Qwen)"
    AiChatTemplate.DEEPSEEK -> "DeepSeek"
}

/** Настройки своей модели: имя, формат чата (должен совпадать с моделью), контекст и свой системный промпт. */
@Composable
internal fun CustomModelDialog(
    initial: CustomModelConfig,
    onDismiss: () -> Unit,
    onPickOther: () -> Unit,
    onSave: (CustomModelConfig) -> Unit,
) {
    var name by remember { mutableStateOf(initial.name) }
    var template by remember { mutableStateOf(initial.template) }
    var tokens by remember { mutableStateOf(initial.maxTokens.toString()) }
    var prompt by remember { mutableStateOf(initial.systemPrompt) }
    val tokensInt = tokens.toIntOrNull()
    val tokensOk = tokensInt != null && tokensInt in CustomModelConfig.MIN_TOKENS..CustomModelConfig.MAX_TOKENS

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Своя модель") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name, onValueChange = { name = it.take(60) }, singleLine = true,
                    label = { Text("Название") }, modifier = Modifier.fillMaxWidth(),
                )
                Text("Формат чата", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AiChatTemplate.entries.forEach { t ->
                        FilterChip(
                            colors = selectionChipColors(),
                            selected = template == t, onClick = { template = t },
                            label = { Text(templateTitle(t)) },
                            leadingIcon = if (template == t) { { Icon(Icons.Filled.Check, null, Modifier.size(18.dp)) } } else null,
                        )
                    }
                }
                Text(
                    "Gemma — для Gemma 2/3/3n, ChatML — для Qwen, SmolLM, Phi и большинства остальных, DeepSeek — для R1 Distill. Неверный формат даёт бессмыслицу в ответах.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = tokens, onValueChange = { tokens = it.filter(Char::isDigit).take(5) }, singleLine = true,
                    label = { Text("Контекст, токенов") },
                    isError = !tokensOk,
                    supportingText = { Text("От ${CustomModelConfig.MIN_TOKENS} до ${CustomModelConfig.MAX_TOKENS}. Для файлов *_ekv1280.task — 1280. Больше — медленнее и больше ОЗУ.") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = prompt, onValueChange = { prompt = it.take(4000) },
                    label = { Text("Системный промпт") },
                    placeholder = { Text("Пусто — встроенный промпт Yougram") },
                    minLines = 3, maxLines = 8,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 96.dp),
                )
                TextButton(onClick = onPickOther) { Text("Выбрать другой файл…") }
            }
        },
        confirmButton = {
            TextButton(
                enabled = tokensOk,
                onClick = { onSave(CustomModelConfig(name.trim(), template, tokensInt ?: initial.maxTokens, prompt.trim())) },
            ) { Text("Сохранить") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
    )
}
