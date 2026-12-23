package app.yougram.feature.settings.component

import app.yougram.core.ui.theme.selectionInk
import app.yougram.core.ui.theme.selectionFill
import app.yougram.core.ui.motionBlurVertical
import app.yougram.core.ui.LocalScrollAppear
import app.yougram.core.ui.columnItemAppear
import androidx.compose.runtime.CompositionLocalProvider
import app.yougram.core.i18n.tr
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import app.yougram.core.ui.component.OutlinedTextField
import androidx.compose.material3.RadioButton
import app.yougram.core.i18n.Text
import app.yougram.core.ui.component.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp

/** true, когда экран вложен в объединённую страницу настроек и не должен сам прокручиваться. */
internal val LocalEmbeddedPage = androidx.compose.runtime.staticCompositionLocalOf { false }

/** Общий каркас подэкрана настроек: прокрутка, отступы под панели и боковой отступ 12 dp. */
@Composable
internal fun SettingsPageColumn(contentPadding: PaddingValues, content: @Composable ColumnScope.() -> Unit) {
    // Внутри объединённой страницы экран не прокручивается сам: прокрутку и отступы даёт внешняя колонка.
    if (LocalEmbeddedPage.current) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) { content() }
        return
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .motionBlurVertical().verticalScroll(rememberScrollState())
            .padding(contentPadding)
            .padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Появление и исчезновение блоков, смена высоты — плавно, а не рывком.
        Column(
            Modifier.fillMaxWidth().animateContentSize(MaterialTheme.motionScheme.defaultSpatialSpec<androidx.compose.ui.unit.IntSize>()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CompositionLocalProvider(LocalScrollAppear provides true) { content() }
        }
        Spacer(Modifier.height(16.dp))
    }
}

/** Пояснения под группами настроек больше не показываются. */
@Composable
@Suppress("UNUSED_PARAMETER")
internal fun SettingsFootnote(text: String) {
}

/** Сообщение о состоянии экрана (загрузка, пусто, ошибка) — это не пояснение, оставляем. */
@Composable
internal fun SettingsStatusText(text: String) {
    Text(
        tr(text),
        modifier = Modifier.fillMaxWidth().columnItemAppear().padding(horizontal = 16.dp, vertical = 4.dp),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** Строка с переключателем; нажатие на строку переключает так же, как нажатие на сам переключатель (для TalkBack это один элемент). */
@Composable
internal fun SwitchRow(
    title: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    subtitle: String? = null,
    icon: ImageVector? = null,
) {
    SettingRow(
        title = title,
        subtitle = subtitle,
        icon = icon,
        modifier = Modifier.toggleable(
            value = checked,
            interactionSource = LocalSegmentSource.current,
            indication = LocalIndication.current,
            role = Role.Switch,
            onValueChange = onChange,
        ),
        trailing = { CheckSwitch(checked, null) },
    )
}

/** Диалог с несколькими текстовыми полями. */
@Composable
internal fun EditDialog(
    title: String,
    labels: List<String>,
    initial: List<String>,
    onConfirm: (List<String>) -> Unit,
    onDismiss: () -> Unit,
    /** Индексы полей, содержимое которых скрывается (пароли). */
    secretIndices: Set<Int> = emptySet(),
) {
    val values = remember { mutableStateListOf(*initial.toTypedArray()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr(title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                labels.forEachIndexed { i, label ->
                    OutlinedTextField(
                        value = values[i],
                        onValueChange = { values[i] = it },
                        label = { Text(tr(label)) },
                        singleLine = true,
                        shape = MaterialTheme.shapes.large,
                        visualTransformation = if (i in secretIndices) PasswordVisualTransformation() else VisualTransformation.None,
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(values.toList()) }) { Text(tr("Сохранить")) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("Отмена")) } },
    )
}

/** Диалог выбора одного варианта: выбранная строка подсвечена контейнером, всё прокручивается при большом шрифте. */
@Composable
internal fun <T> ChoiceDialog(
    title: String,
    options: List<T>,
    selected: T?,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr(title)) },
        text = {
            Column(
                Modifier.motionBlurVertical().verticalScroll(rememberScrollState()).selectableGroup(),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                options.forEach { option ->
                    ChoiceRow(label(option), option == selected) { onSelect(option) }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("Отмена")) } },
    )
}

@Composable
private fun ChoiceRow(text: String, selected: Boolean, onClick: () -> Unit) {
    val container by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.selectionFill else Color.Transparent,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "choiceRow",
    )
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(MaterialTheme.shapes.large)
            .background(container)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Spacer(Modifier.width(12.dp))
        Text(text, style = MaterialTheme.typography.bodyLarge,
            color = if (selected) MaterialTheme.colorScheme.selectionInk else MaterialTheme.colorScheme.onSurface)
    }
}

/** Диалог подтверждения опасного действия: кнопка подтверждения цвета error. */
@Composable
internal fun ConfirmDialog(
    title: String,
    text: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr(title)) },
        text = { Text(tr(text)) },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) { Text(tr(confirmLabel)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("Отмена")) } },
    )
}