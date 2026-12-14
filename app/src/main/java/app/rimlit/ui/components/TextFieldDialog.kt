package app.rimlit.ui.components

import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.rimlit.R

@Composable
fun TextFieldDialog(
    title: String,
    label: String,
    initial: String,
    errorFor: (String) -> String?,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    confirmLabel: String = stringResource(R.string.save),
) {
    var text by rememberSaveable { mutableStateOf(initial) }
    val error = errorFor(text.trim())
    DialogFrame(
        title = title,
        confirmLabel = confirmLabel,
        onConfirm = { onConfirm(text.trim()) },
        onDismiss = onDismiss,
        modifier = modifier,
        confirmEnabled = error == null,
    ) {
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            label = { Text(label) },
            isError = error != null,
            supportingText = error?.let { { Text(it) } },
            singleLine = true,
        )
    }
}
