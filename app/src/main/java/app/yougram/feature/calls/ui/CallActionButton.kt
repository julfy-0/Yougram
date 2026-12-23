package app.yougram.feature.calls.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.yougram.core.i18n.Text
import app.yougram.core.i18n.tr

internal val CallRed = Color(0xFFE5484D)
internal val CallGreen = Color(0xFF2EBD59)

@Composable
internal fun CallActionButton(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    active: Boolean? = null,
    color: Color? = null,
    side: Dp = 62.dp,
    showLabel: Boolean = true,
    onClick: () -> Unit,
) {
    val corner by animateDpAsState(
        side * (if (active == true) 0.3f else 0.5f),
        spring(dampingRatio = 0.7f, stiffness = 400f), label = "callCorner",
    )
    val bg by animateColorAsState(
        color ?: if (active == true) Color.White else Color.White.copy(alpha = 0.16f),
        label = "callBackground",
    )
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(side).clip(RoundedCornerShape(corner)).background(bg)
                .semantics { if (active != null) toggleableState = ToggleableState(active) }
                .clickable(role = Role.Button, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                icon, tr(label), Modifier.size(side * 0.44f),
                tint = if (active == true) Color(0xFF17181C) else Color.White,
            )
        }
        if (showLabel) {
            Spacer(Modifier.height(6.dp))
            Text(label, color = Color.White, fontSize = if (side >= 72.dp) 14.sp else 12.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
