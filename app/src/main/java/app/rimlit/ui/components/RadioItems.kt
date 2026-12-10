package app.rimlit.ui.components

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable

fun <T : Enum<T>> LazyListScope.radioItems(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    title: @Composable (T) -> String,
    subtitle: @Composable (T) -> String,
) {
    items(options, key = { "${it.declaringJavaClass.name}_${it.name}" }) { option ->
        RadioCard(
            title = title(option),
            selected = selected == option,
            onSelect = { onSelect(option) },
            subtitle = subtitle(option),
        )
    }
}
