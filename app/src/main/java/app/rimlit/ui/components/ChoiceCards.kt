package app.rimlit.ui.components

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role

/** A [SettingCard] that is one switch: tapping anywhere on it toggles [checked], and it reads as one switch. */
@Composable
fun SwitchCard(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    prominent: Boolean = false,
    enabled: Boolean = true,
    leading: (@Composable () -> Unit)? = null,
) {
    SettingCard(
        title,
        modifier.toggled(checked, onCheckedChange, enabled, Role.Switch),
        subtitle = subtitle,
        enabled = enabled,
        prominent = prominent,
        leading = leading,
        trailing = { Switch(checked = checked, onCheckedChange = null, enabled = enabled) },
    )
}

/** A [SettingCard] that is one radio option: tapping anywhere on it selects it, and it reads as one radio button. */
@Composable
fun RadioCard(
    title: String,
    selected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    enabled: Boolean = true,
    leading: (@Composable () -> Unit)? = null,
) {
    SettingCard(
        title,
        modifier.selectable(
            selected = selected,
            enabled = enabled,
            role = Role.RadioButton,
            onClick = onSelect,
        ),
        subtitle = subtitle,
        enabled = enabled,
        leading = leading,
        // Display only, as in SwitchCard: the card handles the selection.
        trailing = { RadioButton(selected = selected, onClick = null, enabled = enabled) },
    )
}

/** A [SettingCard] that is one checkbox: tapping anywhere on it toggles [checked], and it reads as one checkbox. */
@Composable
fun CheckboxCard(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    SettingCard(
        title,
        modifier.toggled(checked, onCheckedChange, enabled, Role.Checkbox),
        enabled = enabled,
        trailing = { Checkbox(checked = checked, onCheckedChange = null, enabled = enabled) },
    )
}

private fun Modifier.toggled(checked: Boolean, onCheckedChange: (Boolean) -> Unit, enabled: Boolean, role: Role) =
    toggleable(value = checked, enabled = enabled, role = role, onValueChange = onCheckedChange)

fun <T : Enum<T>> LazyListScope.radioItems(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    titleRes: (T) -> Int,
    subtitle: @Composable (T) -> String,
) {
    items(options, key = { "${it.declaringJavaClass.name}_${it.name}" }) { option ->
        RadioCard(
            title = stringResource(titleRes(option)),
            selected = selected == option,
            onSelect = { onSelect(option) },
            subtitle = subtitle(option),
        )
    }
}
