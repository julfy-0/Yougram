@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package app.yougram.feature.profile.ui

import app.yougram.core.i18n.tr
import app.yougram.core.ui.component.FileAvatar
import app.yougram.core.ui.component.LoadingIndicator
import app.yougram.core.ui.motionBlurVertical
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import app.yougram.core.i18n.UiText as Text
import app.yougram.core.ui.component.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.toShape
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.yougram.feature.chat.data.GroupMemberItem

/**
 * Нижняя панель «Участники» в стиле Material 3 Expressive: крупные верхние углы, тональная кнопка закрытия,
 * поле поиска-пилюля, сегментированные плитки участников (внешние углы крупные, внутренние маленькие,
 * при нажатии плитка «округляется» пружиной), создатель и админы — в cookie-аватарках.
 */
@Composable
fun GroupMembersSheet(
    viewModel: ProfileViewModel,
    onOpenUser: (userId: Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val state by viewModel.state.collectAsState()
    var query by remember { mutableStateOf("") }
    val scheme = MaterialTheme.colorScheme

    LaunchedEffect(Unit) {
        viewModel.loadMembers(query)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 36.dp, topEnd = 36.dp),
        containerColor = scheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding(),
        ) {
            // Заголовок: иконка в cookie-плитке, название и число участников пилюлей.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(44.dp)
                        .clip(MaterialShapes.Cookie6Sided.toShape())
                        .background(scheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.Group, contentDescription = null, tint = scheme.onPrimaryContainer, modifier = Modifier.size(24.dp))
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    text = tr("Участники"),
                    style = MaterialTheme.typography.titleLargeEmphasized,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (state.members.isNotEmpty()) {
                    Spacer(Modifier.width(8.dp))
                    Surface(shape = CircleShape, color = scheme.secondaryContainer, contentColor = scheme.onSecondaryContainer) {
                        Text(
                            text = state.members.size.toString(),
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                FilledTonalIconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = tr("Закрыть"))
                }
            }

            // Поиск: заливка вместо рамки, форма-пилюля, без индикатора.
            TextField(
                value = query,
                onValueChange = {
                    query = it
                    viewModel.loadMembers(it)
                },
                placeholder = { Text(tr("Поиск участников...")) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = if (query.isNotEmpty()) {
                    {
                        IconButton(onClick = {
                            query = ""
                            viewModel.loadMembers("")
                        }) {
                            Icon(Icons.Filled.Close, contentDescription = tr("Очистить"))
                        }
                    }
                } else null,
                singleLine = true,
                shape = CircleShape,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = scheme.surfaceContainerHighest,
                    unfocusedContainerColor = scheme.surfaceContainerHigh,
                    focusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
                    unfocusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
                    disabledIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            )

            if (state.membersLoading && state.members.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 200.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    LoadingIndicator(Modifier.size(40.dp))
                }
            } else if (state.members.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 200.dp)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
                ) {
                    Box(
                        Modifier
                            .size(72.dp)
                            .clip(MaterialShapes.Cookie9Sided.toShape())
                            .background(scheme.secondaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Filled.Search, contentDescription = null, tint = scheme.onSecondaryContainer, modifier = Modifier.size(32.dp))
                    }
                    Text(
                        text = tr("Никого не найдено"),
                        color = scheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 480.dp)
                        .motionBlurVertical(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    itemsIndexed(state.members, key = { _, m -> m.userId }) { index, member ->
                        GroupMemberRow(
                            member = member,
                            first = index == 0,
                            last = index == state.members.lastIndex,
                            viewModel = viewModel,
                            modifier = Modifier.animateItem(),
                            onClick = {
                                onDismiss()
                                onOpenUser(member.userId)
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GroupMemberRow(
    member: GroupMemberItem,
    first: Boolean,
    last: Boolean,
    viewModel: ProfileViewModel,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val outer = 28.dp
    val inner = 6.dp
    val spec = MaterialTheme.motionScheme.fastSpatialSpec<Dp>()
    // Нажатая плитка «округляется» пружиной и возвращается обратно.
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val top by animateDpAsState(if (pressed) 32.dp else if (first) outer else inner, spec, label = "member-top")
    val bottom by animateDpAsState(if (pressed) 32.dp else if (last) outer else inner, spec, label = "member-bottom")
    val shape = RoundedCornerShape(
        topStart = top.coerceAtLeast(0.dp),
        topEnd = top.coerceAtLeast(0.dp),
        bottomStart = bottom.coerceAtLeast(0.dp),
        bottomEnd = bottom.coerceAtLeast(0.dp),
    )
    val special = member.isCreator || member.role.isNotEmpty()

    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = scheme.surfaceContainerHigh,
        interactionSource = source,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Создатель и админы — cookie-аватарка, остальные — круг; зелёная точка у тех, кто в сети.
            Box(Modifier.size(48.dp)) {
                FileAvatar(
                    title = member.name,
                    fileId = member.avatarFileId,
                    fileState = viewModel::fileState,
                    size = 48.dp,
                    shape = if (special) MaterialShapes.Cookie9Sided.toShape() else CircleShape,
                )
                if (member.isOnline) {
                    Box(
                        Modifier
                            .align(Alignment.BottomEnd)
                            .size(14.dp)
                            .background(scheme.surfaceContainerHigh, CircleShape)
                            .padding(2.dp)
                            .background(scheme.primary, CircleShape),
                    )
                }
            }
            Column(Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = member.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (member.role.isNotEmpty()) {
                        Surface(
                            shape = CircleShape,
                            color = if (member.isCreator) scheme.primaryContainer else scheme.tertiaryContainer,
                            contentColor = if (member.isCreator) scheme.onPrimaryContainer else scheme.onTertiaryContainer,
                        ) {
                            Text(
                                text = member.role,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                }
                val subtitle = member.username?.let { "@$it · " }.orEmpty() + member.statusText
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (member.isOnline) scheme.primary else scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
