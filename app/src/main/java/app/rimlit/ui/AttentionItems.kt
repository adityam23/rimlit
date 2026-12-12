package app.rimlit.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.rimlit.R
import app.rimlit.permissions.Need
import app.rimlit.permissions.PermissionKind
import app.rimlit.ui.components.NavCard
import app.rimlit.ui.components.SectionTitle
import app.rimlit.ui.components.StatusLabel
import app.rimlit.ui.components.WholeSheet

internal fun LazyListScope.attentionItems(title: Int, attentions: List<Attention>, onOpen: (Attention) -> Unit) {
    if (attentions.isEmpty()) return
    item(key = "attention_title") { SectionTitle(stringResource(title)) }
    items(attentions, key = { "attention_${it.kind.name}_${it is Attention.ServiceNotRunning}" }) { attention ->
        NavCard(
            icon = attention.icon,
            title = attention.title(),
            subtitle = attention.reason(),
            onClick = { onOpen(attention) },
            badge = { NeedLabel(attention.need) },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AttentionSheet(
    attention: Attention?,
    onOpenSettings: (PermissionKind) -> Unit,
    onNotNow: ((Attention) -> Unit)?,
    onClose: () -> Unit,
) {
    attention ?: return
    WholeSheet(onDismiss = onClose, modifier = Modifier.padding(horizontal = 24.dp)) {
        Text(attention.title(), style = MaterialTheme.typography.headlineSmall)
        NeedLabel(attention.need)
        Text(
            attention.explanation(),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
            if (onNotNow != null && attention.dismissible) {
                TextButton(
                    onClick = {
                        onNotNow(attention)
                        onClose()
                    },
                ) { Text(stringResource(R.string.attention_not_now)) }
            }
            Button(
                onClick = {
                    onOpenSettings(attention.kind)
                    onClose()
                },
            ) { Text(stringResource(R.string.attention_open_settings)) }
        }
    }
}

@Composable
internal fun NeedLabel(need: Need) {
    StatusLabel(
        text = stringResource(
            when (need) {
                Need.REQUIRED -> R.string.status_needed
                Need.RECOMMENDED -> R.string.status_recommended
            },
        ),
        color = need.color(),
    )
}

@Composable
@ReadOnlyComposable
private fun Need.color(): Color = when (this) {
    Need.REQUIRED -> MaterialTheme.colorScheme.error
    Need.RECOMMENDED -> MaterialTheme.colorScheme.tertiary
}
