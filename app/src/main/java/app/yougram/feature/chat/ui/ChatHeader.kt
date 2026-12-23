package app.yougram.feature.chat.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.animation.core.spring
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import app.yougram.core.i18n.UiText as Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.yougram.core.i18n.tr
import app.yougram.core.ui.component.FileAvatar
import app.yougram.core.ui.glass.BackdropState
import app.yougram.core.ui.glass.LocalGlass
import app.yougram.core.ui.glass.glass
import app.yougram.feature.chat.data.FileState
import kotlinx.coroutines.flow.Flow

@Composable
internal fun ChatHeader(
    backdrop: BackdropState,
    title: String,
    subtitle: String,
    active: Boolean,
    avatarFileId: Int?,
    fileState: (Int) -> Flow<FileState>,
    showBack: Boolean,
    onBack: () -> Unit,
    onTitleClick: () -> Unit,
    muted: Boolean,
    muteEnabled: Boolean,
    onToggleMute: () -> Unit,
    canCall: Boolean,
    onCall: (Boolean) -> Unit,
    menuOpen: Boolean,
    onMore: () -> Unit,
    menu: @Composable () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val glass = LocalGlass.current
    BoxWithConstraints(
        Modifier.fillMaxWidth().glass(
            backdrop, glass.copy(opacity = glass.opacity.coerceAtLeast(0.62f)),
            RoundedCornerShape(bottomStart = 26.dp, bottomEnd = 26.dp), scheme.surfaceContainer,
        ),
    ) {
        val menuOpacity by animateFloatAsState(if (menuOpen) 0.45f else 1f, tween(220), label = "more")
        val compact = maxWidth < 370.dp && canCall
        val button = if (compact) 36.dp else 44.dp
        val avatar = if (compact) 32.dp else 38.dp
        val height = with(LocalDensity.current) { (32.sp.toDp() + 10.dp).coerceIn(52.dp, 80.dp) }
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().padding(start = 6.dp, end = 6.dp, top = 4.dp, bottom = 12.dp).height(height),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                Modifier.fillMaxHeight(),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (showBack) {
                    HeaderButton(backdrop, Icons.AutoMirrored.Rounded.ArrowBack, tr("Назад"), button, HeaderPart.Start, onClick = onBack)
                }
                HeaderButton(
                    backdrop,
                    if (muted) Icons.Rounded.NotificationsOff else Icons.Rounded.Notifications,
                    if (muted) tr("Включить уведомления") else tr("Выключить уведомления"),
                    button, if (showBack) HeaderPart.End else HeaderPart.Single,
                    enabled = muteEnabled, onClick = onToggleMute,
                )
            }
            Row(
                Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(10.dp))
                    .clickable(role = Role.Button, onClick = onTitleClick),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PeekAvatar(title, avatarFileId, fileState, avatar, onProfile = onTitleClick)
                Spacer(Modifier.width(if (compact) 5.dp else 9.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        title, style = MaterialTheme.typography.titleMedium, color = scheme.onSurface,
                        fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        fontSize = if (compact) 14.sp else 16.sp, lineHeight = 19.sp,
                    )
                    if (subtitle.isNotBlank()) Text(
                        subtitle, style = MaterialTheme.typography.bodySmall, lineHeight = 14.sp,
                        color = if (active) scheme.primary else scheme.onSurfaceVariant,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Row(
                Modifier.fillMaxHeight(),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (canCall) {
                    HeaderButton(backdrop, Icons.Rounded.Phone, tr("Позвонить"), button, HeaderPart.Start) { onCall(false) }
                    HeaderButton(backdrop, Icons.Rounded.Videocam, tr("Видеозвонок"), button, HeaderPart.Middle) { onCall(true) }
                }
                Box {
                    HeaderButton(
                        backdrop, Icons.Rounded.MoreVert, tr("Ещё"), button,
                        if (canCall) HeaderPart.End else HeaderPart.Single,
                        alpha = menuOpacity, onClick = onMore,
                    )
                    menu()
                }
            }
        }
    }
}

private enum class HeaderPart { Start, Middle, End, Single }

@Composable
private fun HeaderButton(
    backdrop: BackdropState,
    icon: ImageVector,
    label: String,
    size: Dp,
    part: HeaderPart,
    enabled: Boolean = true,
    alpha: Float = 1f,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val glass = LocalGlass.current
    val tint = if (scheme.surface.luminance() > 0.5f) scheme.surfaceContainerLowest
        else lerp(scheme.secondaryContainer, scheme.surfaceContainer, 0.32f)
    val shape = remember(part, size) {
        val outer = size / 2
        val inner = 8.dp
        when (part) {
            HeaderPart.Start -> RoundedCornerShape(outer, inner, inner, outer)
            HeaderPart.Middle -> RoundedCornerShape(inner)
            HeaderPart.End -> RoundedCornerShape(inner, outer, outer, inner)
            HeaderPart.Single -> CircleShape
        }
    }
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed && enabled) 1.06f else 1f, spring(dampingRatio = 0.62f, stiffness = 340f), label = "headerScale",
    )
    val fade by animateFloatAsState(
        if (pressed && enabled) 0.82f else 1f, spring(dampingRatio = 0.8f, stiffness = 300f), label = "headerFade",
    )
    Box(
        Modifier.size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                this.alpha = if (enabled) fade else 0.35f
            }
            .glass(backdrop, glass.copy(opacity = glass.opacity.coerceAtLeast(0.62f)), shape, tint)
            .clip(shape)
            .clickable(
                interactionSource = interaction, indication = null,
                enabled = enabled, role = Role.Button, onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, label, Modifier.size(21.dp), tint = scheme.onSecondaryContainer.copy(alpha = alpha))
    }
}
