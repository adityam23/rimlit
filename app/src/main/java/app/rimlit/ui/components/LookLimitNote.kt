package app.rimlit.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import app.rimlit.R
import app.rimlit.model.MAX_LOOKS

@Composable
fun LookLimitNote(modifier: Modifier = Modifier) {
    NoteText(text = pluralStringResource(R.plurals.look_limit, MAX_LOOKS, MAX_LOOKS), modifier = modifier)
}
