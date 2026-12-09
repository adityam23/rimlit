package app.rimlit.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier

@Composable
fun LayeredScreen(layer: @Composable () -> Unit, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(modifier = modifier.fillMaxSize()) {
        content()
        layer()
    }
}

@Composable
fun DragPreviewScreen(
    preview: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (onDragging: (Boolean) -> Unit) -> Unit,
) {
    var dragging by remember { mutableStateOf(false) }
    LayeredScreen(layer = { if (dragging) preview() }, modifier = modifier) { content { dragging = it } }
}
