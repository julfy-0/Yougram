package app.yougram.feature.settings.appearance

import androidx.compose.runtime.Composable
import app.yougram.feature.settings.component.ConnectedChoiceGroup
import app.yougram.feature.settings.component.SettingRow
import app.yougram.navbar.NavBarStyle

/** Выбор вида нижнего навбара: обычный / прилегающий, в связанной группе кнопок. */
@Composable
fun NavBarStyleRow(selected: NavBarStyle, onSelect: (NavBarStyle) -> Unit) {
    SettingRow(
        title = "Вид навбара",
        subtitle = selected.hint,
        belowFullWidth = true,
        below = {
            ConnectedChoiceGroup(
                options = NavBarStyle.entries,
                selected = selected,
                label = { it.title },
                onSelect = onSelect,
            )
        },
    )
}
