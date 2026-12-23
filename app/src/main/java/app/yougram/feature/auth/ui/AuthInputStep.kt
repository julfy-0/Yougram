@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.yougram.feature.auth.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import app.yougram.core.ui.component.Button
import app.yougram.core.ui.component.LoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import app.yougram.core.ui.component.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import app.yougram.core.i18n.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

enum class AuthFieldKind { Phone, Code, TextCode, Email, EmailCode, Password }

/** Один шаг входа: заголовок с иконкой в «печенье», крупное поле ввода и кнопка «Далее». */
@Composable
fun AuthInputStep(
    kind: AuthFieldKind,
    title: String,
    subtitle: String,
    label: String,
    busy: Boolean,
    onEdit: () -> Unit,
    onSubmit: (String) -> Unit,
    hint: String? = null,
    autoFocus: Boolean = true,
    /** Если задано — кнопки «Далее» и этот блок стоят вплотную (connected group из M3). */
    bottomContent: (@Composable () -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    var value by remember(kind) { mutableStateOf("") }
    var visible by remember(kind) { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val canSubmit = value.isNotBlank() && !busy

    LaunchedEffect(kind, autoFocus) {
        if (!autoFocus) return@LaunchedEffect
        delay(350)
        runCatching { focus.requestFocus() }
    }

    fun submit() {
        if (!canSubmit) return
        keyboard?.hide()
        onSubmit(value)
    }

    val icon = when (kind) {
        AuthFieldKind.Phone -> Icons.Filled.Phone
        AuthFieldKind.Code, AuthFieldKind.TextCode -> Icons.Filled.Sms
        AuthFieldKind.Email, AuthFieldKind.EmailCode -> Icons.Filled.Email
        AuthFieldKind.Password -> Icons.Filled.Lock
    }
    val trailing: (@androidx.compose.runtime.Composable () -> Unit)? = if (kind == AuthFieldKind.Password) {
        @androidx.compose.runtime.Composable {
            IconButton(onClick = { visible = !visible }) {
                Icon(
                    if (visible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                    contentDescription = if (visible) "Скрыть пароль" else "Показать пароль",
                )
            }
        }
    } else {
        null
    }

    Column {
        if (kind == AuthFieldKind.Phone) {
            AuthFormTitle(title, subtitle)
            Spacer(Modifier.height(14.dp))
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(56.dp).clip(MaterialShapes.Cookie9Sided.toShape()).background(scheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(icon, contentDescription = null, tint = scheme.onPrimaryContainer)
                }
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(title, style = MaterialTheme.typography.titleLargeEmphasized)
                    Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(20.dp))
        }
        OutlinedTextField(
            value = value,
            onValueChange = { raw ->
                value = sanitize(kind, raw)
                onEdit()
            },
            label = { Text(label) },
            leadingIcon = if (kind == AuthFieldKind.Phone) {
                { Icon(icon, contentDescription = null) }
            } else null,
            supportingText = hint?.let { { Text(it) } },
            singleLine = true,
            enabled = !busy,
            textStyle = if (kind == AuthFieldKind.Code) {
                MaterialTheme.typography.headlineMedium.copy(textAlign = TextAlign.Center, letterSpacing = 8.sp)
            } else if (kind == AuthFieldKind.Phone) {
                MaterialTheme.typography.titleMedium
            } else {
                LocalTextStyle.current
            },
            shape = MaterialTheme.shapes.large,
            keyboardOptions = KeyboardOptions(
                autoCorrectEnabled = false,
                keyboardType = when (kind) {
                    AuthFieldKind.Phone -> KeyboardType.Phone
                    AuthFieldKind.Code, AuthFieldKind.EmailCode -> KeyboardType.Number
                    AuthFieldKind.Email -> KeyboardType.Email
                    AuthFieldKind.TextCode -> KeyboardType.Text
                    AuthFieldKind.Password -> KeyboardType.Password
                },
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(onDone = { submit() }),
            visualTransformation = if (kind == AuthFieldKind.Password && !visible) PasswordVisualTransformation() else VisualTransformation.None,
            trailingIcon = trailing,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = scheme.surfaceContainerHighest.copy(alpha = 0.5f),
                unfocusedContainerColor = scheme.surfaceContainerHighest.copy(alpha = 0.35f),
                disabledContainerColor = scheme.surfaceContainerHighest.copy(alpha = 0.25f),
            ),
            modifier = Modifier.fillMaxWidth().focusRequester(focus),
        )
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = { submit() },
            enabled = canSubmit,
            shape = if (bottomContent != null) RoundedCornerShape(28.dp, 28.dp, 6.dp, 6.dp) else RoundedCornerShape(50),
            modifier = Modifier.fillMaxWidth().height(56.dp),
        ) {
            if (busy) {
                LoadingIndicator(Modifier.size(22.dp), color = LocalContentColor.current)
            } else {
                Text("Далее", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.width(8.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(20.dp))
            }
        }
        if (bottomContent != null) {
            Spacer(Modifier.height(2.dp))
            bottomContent()
        }
    }
}

private fun sanitize(kind: AuthFieldKind, raw: String): String = when (kind) {
    AuthFieldKind.Phone -> raw.filter { it.isDigit() || it in "+ ()-" }.take(20)
    AuthFieldKind.Code, AuthFieldKind.EmailCode -> raw.filter { it.isDigit() }.take(12)
    AuthFieldKind.TextCode -> raw.take(256)
    AuthFieldKind.Email -> raw.trim().take(254)
    AuthFieldKind.Password -> raw
}