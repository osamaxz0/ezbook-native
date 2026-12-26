package io.github.osamaxz0.ezbooknative.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.osamaxz0.ezbooknative.ui.theme.EzMono

/**
 * Scrollable monospace viewer for crash reports and the in-app log, with
 * optional copy/share actions.
 */
@Composable
fun ReportDialog(
    title: String,
    text: String,
    onDismiss: () -> Unit,
    onCopy: (() -> Unit)? = null,
    onShare: (() -> Unit)? = null,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(
                    text,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = EzMono),
                )
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (onCopy != null) TextButton(onClick = onCopy) { Text("Copy") }
                if (onShare != null) TextButton(onClick = onShare) { Text("Share") }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Dismiss") }
        },
    )
}
