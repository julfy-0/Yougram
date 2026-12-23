package app.yougram.feature.auth.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.yougram.core.i18n.Text
import app.yougram.core.i18n.UiText
import app.yougram.core.i18n.tr
import app.yougram.core.ui.component.Button
import app.yougram.core.ui.component.LoadingIndicator
import app.yougram.core.ui.component.OutlinedTextField
import app.yougram.core.ui.component.TextButton
import app.yougram.feature.auth.data.AuthStep

@Composable
internal fun RegistrationStep(
    step: AuthStep.Register,
    busy: Boolean,
    onEdit: () -> Unit,
    onRegister: (String, String) -> Unit,
) {
    var firstName by remember(step) { mutableStateOf("") }
    var lastName by remember(step) { mutableStateOf("") }
    var accepted by remember(step) { mutableStateOf(false) }
    var showTerms by remember(step) { mutableStateOf(false) }
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val names = KeyboardOptions(capitalization = KeyboardCapitalization.Words, autoCorrectEnabled = false)

    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        AuthFormTitle("Регистрация в Telegram")
        OutlinedTextField(
            firstName, { firstName = it.take(64); onEdit() },
            Modifier.fillMaxWidth(), enabled = !busy, singleLine = true, label = { Text("Имя") },
            shape = MaterialTheme.shapes.large,
            keyboardOptions = names.copy(imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { focus.moveFocus(androidx.compose.ui.focus.FocusDirection.Next) }),
        )
        OutlinedTextField(
            lastName, { lastName = it.take(64); onEdit() },
            Modifier.fillMaxWidth(), enabled = !busy, singleLine = true,
            label = { Text("Фамилия (необязательно)") },
            shape = MaterialTheme.shapes.large,
            keyboardOptions = names.copy(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { keyboard?.hide() }),
        )
        if (step.terms.isNotBlank()) {
            TextButton(onClick = { keyboard?.hide(); showTerms = true }) {
                Text("Условия использования Telegram", textAlign = TextAlign.Center)
            }
        }
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp)
                .toggleable(accepted, enabled = !busy, role = Role.Checkbox, onValueChange = { accepted = it })
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(accepted, onCheckedChange = null, enabled = !busy)
            Spacer(Modifier.width(12.dp))
            UiText(
                if (step.minAge > 0) tr("Принимаю условия Telegram. Мне уже исполнилось {0} лет", step.minAge)
                else tr("Принимаю условия Telegram"),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        Button(
            onClick = { keyboard?.hide(); onRegister(firstName, lastName) },
            enabled = accepted && firstName.isNotBlank() && !busy,
            shape = RoundedCornerShape(50),
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        ) {
            if (busy) LoadingIndicator(Modifier.size(22.dp))
            else Text("Создать аккаунт", style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        }
    }
    if (showTerms) {
        AlertDialog(
            onDismissRequest = { showTerms = false },
            title = { Text("Условия использования Telegram") },
            text = { UiText(step.terms, Modifier.verticalScroll(rememberScrollState())) },
            confirmButton = { TextButton(onClick = { showTerms = false }) { Text("Закрыть") } },
        )
    }
}
