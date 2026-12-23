package app.yougram.core.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance

/** Keep selection independent of the solid fill used for primary actions. */
internal val ColorScheme.selectionFill: Color
    get() = primary.copy(alpha = if (surface.luminance() < 0.18f) 0.17f else 0.12f)
        .compositeOver(surface)

internal val ColorScheme.selectionInk: Color
    get() = ensureContrast(primary, selectionFill, MIN_TEXT_CONTRAST)

@androidx.compose.runtime.Composable
internal fun selectionChipColors(): androidx.compose.material3.SelectableChipColors {
    val scheme = androidx.compose.material3.MaterialTheme.colorScheme
    val ink = scheme.selectionInk
    return androidx.compose.material3.FilterChipDefaults.filterChipColors(
        selectedContainerColor = scheme.selectionFill,
        selectedLabelColor = ink,
        selectedLeadingIconColor = ink,
        selectedTrailingIconColor = ink,
    )
}
