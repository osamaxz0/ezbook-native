package io.github.osamaxz0.ezbooknative.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.osamaxz0.ezbooknative.ui.theme.ezExtra

/**
 * Animated host for [DisplayOrderCard]. Kept as a plain composable so it can
 * sit over a LazyColumn inside a Box without hitting the ColumnScope
 * AnimatedVisibility receiver ambiguity.
 */
@Composable
fun DisplayOrderOverlay(
    visible: Boolean,
    error: String?,
    saving: Boolean,
    motionAllowed: Boolean,
    onReset: () -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
    saveLabel: String = "Save order",
) {
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = if (motionAllowed) expandVertically() + fadeIn() else fadeIn(tween(200)),
        exit = if (motionAllowed) shrinkVertically() + fadeOut() else fadeOut(tween(200)),
    ) {
        DisplayOrderCard(
            error = error,
            saving = saving,
            onReset = onReset,
            onSave = onSave,
            saveLabel = saveLabel,
        )
    }
}

/**
 * Floating "Display order changed" card shared by Accounts and Manage
 * (2.0.2). Same tokens as NoticeBanner: theme high surface, card border,
 * large shape, shadow, and the action row for Save / Reset. Save failures
 * show inline here and keep the staged order on screen for retry.
 */
@Composable
fun DisplayOrderCard(
    error: String?,
    saving: Boolean,
    onReset: () -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
    saveLabel: String = "Save order",
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, ezExtra.cardBorder),
        shadowElevation = 10.dp,
    ) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            if (error != null) {
                Text(
                    error,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                )
                Spacer(Modifier.height(6.dp))
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    modifier = Modifier.size(32.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Rounded.Edit,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                Text(
                    "Display order changed",
                    style = MaterialTheme.typography.titleSmallEmphasized,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onReset, enabled = !saving) { Text("Reset") }
                SquishButton(onClick = onSave, enabled = !saving) {
                    if (saving) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Text(saveLabel)
                    }
                }
            }
        }
    }
}
