@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package app.yougram.feature.settings.component

import app.yougram.core.ui.theme.selectionInk
import app.yougram.core.ui.theme.selectionFill
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.RoundedPolygon
import app.yougram.core.i18n.Text
import app.yougram.core.i18n.tr
import app.yougram.core.settings.PlateArea
import app.yougram.core.ui.columnItemAppear
import app.yougram.core.ui.component.Button
import app.yougram.core.ui.component.FilledTonalButton
import app.yougram.core.ui.component.LoadingIndicator
import app.yougram.core.ui.component.TextButton
import app.yougram.core.ui.glass.plateColor
import app.yougram.core.ui.rememberReduceMotion
import app.yougram.core.ui.theme.roundedFamilyFor
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import app.yougram.core.ui.component.OutlinedTextField
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import kotlinx.coroutines.launch

/*
 * Общие «выразительные» (Material 3 Expressive) блоки для страниц раздела «Устройства»,
 * «Сайты» и «Чёрный список»: фигурные значки, пустые состояния, заголовки со счётчиком,
 * диалог подтверждения и крупная кнопка опасного действия.
 */

/** Значок-фигура с произвольными цветами (PolygonBadge умеет только primary/tertiary/secondary). */
@Composable
internal fun ToneBadge(
    polygon: RoundedPolygon,
    icon: ImageVector,
    container: Color,
    content: Color,
    size: Dp,
    iconSize: Dp,
    rotation: () -> Float = { 0f },
) {
    val shape = polygon.toShape()
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { rotationZ = rotation() }
                .background(container, shape),
        )
        Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(iconSize))
    }
}

/** Медленно вращающаяся фигура; при отключённых анимациях стоит на месте. */
@Composable
internal fun rememberSlowSpin(durationMillis: Int = 30_000): () -> Float {
    val reduce = rememberReduceMotion()
    val transition = rememberInfiniteTransition(label = "spin")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(durationMillis, easing = LinearEasing), RepeatMode.Restart),
        label = "spinAngle",
    )
    return { if (reduce) 0f else angle }
}

/** Индикатор загрузки по центру страницы. */
@Composable
internal fun ExpressiveLoadingBox() {
    Box(Modifier.fillMaxWidth().padding(top = 72.dp), contentAlignment = Alignment.Center) {
        LoadingIndicator(contained = true)
    }
}

/** Заголовок раздела со счётчиком в «таблетке». */
@Composable
internal fun ExpressiveSectionHeader(text: String, count: Int? = null) {
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier
            .fillMaxWidth()
            .columnItemAppear()
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelLargeEmphasized.copy(fontFamily = roundedFamilyFor(tr(text))),
            color = scheme.primary,
        )
        if (count != null) {
            Spacer(Modifier.width(8.dp))
            Surface(shape = CircleShape, color = scheme.secondaryContainer, contentColor = scheme.onSecondaryContainer) {
                Text(
                    count.toString(),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
}

/** Пустое состояние: большая медленно вращающаяся фигура с иконкой, заголовок и пояснение. */
@Composable
internal fun ExpressiveEmptyState(
    polygon: RoundedPolygon,
    icon: ImageVector,
    title: String,
    text: String,
) {
    val scheme = MaterialTheme.colorScheme
    val spin = rememberSlowSpin()
    Surface(
        modifier = Modifier.fillMaxWidth().columnItemAppear(),
        shape = RoundedCornerShape(28.dp),
        color = plateColor(PlateArea.Settings),
    ) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PolygonBadge(polygon = polygon, icon = icon, tone = 0, size = 112.dp, iconSize = 48.dp, rotation = spin)
            Spacer(Modifier.size(4.dp))
            Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
            Text(
                text,
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** Крупная тональная кнопка опасного действия (цвета errorContainer), форма «перетекает» при нажатии. */
@Composable
internal fun DangerButton(text: String, icon: ImageVector, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    FilledTonalButton(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().heightIn(min = 64.dp),
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = scheme.errorContainer,
            contentColor = scheme.onErrorContainer,
        ),
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp),
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(12.dp))
        Text(text, style = MaterialTheme.typography.titleMedium)
    }
}

/**
 * Диалог подтверждения в стиле Expressive: фигурный значок сверху, крупные углы, кнопка-«таблетка».
 * [destructive] = true — кнопка и значок цвета error, иначе primary.
 */
@Composable
internal fun ExpressiveConfirmDialog(
    icon: ImageVector,
    title: String,
    text: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    destructive: Boolean = true,
) {
    val scheme = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(32.dp),
        icon = {
            ToneBadge(
                polygon = if (destructive) MaterialShapes.SoftBurst else MaterialShapes.Cookie6Sided,
                icon = icon,
                container = if (destructive) scheme.errorContainer else scheme.primaryContainer,
                content = if (destructive) scheme.onErrorContainer else scheme.onPrimaryContainer,
                size = 64.dp,
                iconSize = 30.dp,
            )
        },
        title = { Text(title, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center) },
        text = {
            Text(
                text,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
                color = scheme.onSurfaceVariant,
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = if (destructive) {
                    ButtonDefaults.buttonColors(containerColor = scheme.error, contentColor = scheme.onError)
                } else {
                    ButtonDefaults.buttonColors()
                },
            ) { Text(confirmLabel) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
    )
}

/** Одна метка состояния в [ExpressiveStatusCard]: включена функция или нет. */
internal class StatusChip(val label: String, val on: Boolean)

/** Полоса из [total] капсул, первые [done] залиты цветом [on]. */
@Composable
private fun SegmentedMeter(done: Int, total: Int, on: Color, off: Color, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(total) { i ->
            val color by animateColorAsState(
                targetValue = if (i < done) on else off,
                animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
                label = "meter$i",
            )
            Box(Modifier.weight(1f).height(8.dp).background(color, CircleShape))
        }
    }
}

/**
 * Сводка защиты вверху страницы «Безопасность»: медленно вращающаяся фигура, заголовок,
 * полоса прогресса по числу включённых функций и метки состояния каждой из них.
 */
@Composable
internal fun ExpressiveStatusCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    polygon: RoundedPolygon,
    chips: List<StatusChip>,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val spin = rememberSlowSpin(40_000)
    val done = chips.count { it.on }
    Surface(
        modifier = modifier.fillMaxWidth().columnItemAppear(),
        shape = RoundedCornerShape(40.dp),
        color = scheme.primaryContainer,
        contentColor = scheme.onPrimaryContainer,
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                PolygonBadge(polygon, icon, tone = 0, size = 72.dp, iconSize = 34.dp, active = true, rotation = spin)
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.headlineSmallEmphasized)
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onPrimaryContainer.copy(alpha = 0.8f),
                    )
                }
            }
            SegmentedMeter(done, chips.size, on = scheme.primary, off = scheme.onPrimaryContainer.copy(alpha = 0.18f))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                chips.forEach { chip ->
                    Surface(
                        shape = CircleShape,
                        color = if (chip.on) scheme.selectionFill else scheme.surface.copy(alpha = 0.6f),
                        contentColor = if (chip.on) scheme.selectionInk else scheme.onSurfaceVariant,
                    ) {
                        Row(
                            Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                if (chip.on) Icons.Filled.Check else Icons.Filled.Close,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(chip.label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Диалог ввода в стиле Expressive: фигурный значок сверху, крупные углы, поля со скруглением,
 * у скрытых полей (пароли) справа кнопка «показать / скрыть».
 */
@Composable
internal fun ExpressiveEditDialog(
    icon: ImageVector,
    title: String,
    labels: List<String>,
    initial: List<String>,
    onConfirm: (List<String>) -> Unit,
    onDismiss: () -> Unit,
    secretIndices: Set<Int> = emptySet(),
    description: String? = null,
    confirmLabel: String = "Сохранить",
    /** Тип клавиатуры для всех полей (цифровая для кода и номера). */
    keyboardType: KeyboardType = KeyboardType.Text,
) {
    val scheme = MaterialTheme.colorScheme
    val values = remember { mutableStateListOf(*initial.toTypedArray()) }
    val revealed = remember { mutableStateListOf<Boolean>().apply { repeat(labels.size) { add(false) } } }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(32.dp),
        icon = {
            ToneBadge(
                polygon = MaterialShapes.Cookie6Sided,
                icon = icon,
                container = scheme.primaryContainer,
                content = scheme.onPrimaryContainer,
                size = 64.dp,
                iconSize = 30.dp,
            )
        },
        title = { Text(title, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (description != null) {
                    Text(
                        description,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                        color = scheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                labels.forEachIndexed { i, label ->
                    val secret = i in secretIndices
                    OutlinedTextField(
                        value = values[i],
                        onValueChange = { values[i] = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(label) },
                        singleLine = true,
                        shape = RoundedCornerShape(20.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                        visualTransformation = if (secret && !revealed[i]) PasswordVisualTransformation() else VisualTransformation.None,
                        trailingIcon = if (secret) {
                            {
                                IconButton(onClick = { revealed[i] = !revealed[i] }) {
                                    Icon(
                                        if (revealed[i]) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                        contentDescription = tr(if (revealed[i]) "Скрыть пароль" else "Показать пароль"),
                                    )
                                }
                            }
                        } else null,
                    )
                }
            }
        },
        confirmButton = { Button(onClick = { onConfirm(values.toList()) }) { Text(confirmLabel) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
    )
}

/**
 * Выбор одного варианта в нижней шторке: крупные строки-сегменты, выбранная залита контейнером
 * с галочкой. Шторка сначала плавно закрывается, потом вызывается [onSelect].
 */
@Composable
internal fun <T> ExpressiveChoiceSheet(
    icon: ImageVector,
    title: String,
    options: List<T>,
    selected: T?,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
    subtitle: String? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = scheme.surfaceContainerLow,
    ) {
        Column(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 12.dp, end = 12.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                ToneBadge(
                    polygon = MaterialShapes.Cookie9Sided,
                    icon = icon,
                    container = scheme.primaryContainer,
                    content = scheme.onPrimaryContainer,
                    size = 56.dp,
                    iconSize = 26.dp,
                )
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleLargeEmphasized)
                    if (subtitle != null) {
                        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
                    }
                }
            }
            Column(
                Modifier.verticalScroll(rememberScrollState()).selectableGroup(),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                options.forEachIndexed { index, option ->
                    val isSelected = option == selected
                    val container by animateColorAsState(
                        targetValue = if (isSelected) scheme.selectionFill else scheme.surfaceContainerHigh,
                        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
                        label = "choiceSheetRow",
                    )
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 60.dp)
                            .clip(segmentShape(index, options.size))
                            .background(container)
                            .selectable(
                                selected = isSelected,
                                role = Role.RadioButton,
                                onClick = {
                                    scope.launch { sheetState.hide() }.invokeOnCompletion { onSelect(option) }
                                },
                            )
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            label(option),
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.titleMedium,
                            color = if (isSelected) scheme.selectionInk else scheme.onSurface,
                        )
                        if (isSelected) {
                            Box(
                                Modifier.size(28.dp).background(scheme.surface, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.Filled.Check,
                                    contentDescription = null,
                                    tint = scheme.selectionInk,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
