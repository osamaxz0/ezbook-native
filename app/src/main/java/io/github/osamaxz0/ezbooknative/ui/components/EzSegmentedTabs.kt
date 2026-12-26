package io.github.osamaxz0.ezbooknative.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

/**
 * The Categories | Tags switcher from Manage, generalised.
 *
 * One implementation for every small set of mutually exclusive views (Manage's
 * Categories/Tags, Details' filters, Statistics' Income/Expenses) so they cannot
 * drift apart visually or in behaviour.
 *
 * Width is no longer animated: every button now takes an equal share of the
 * row, so changing the selection cannot change the row's size — `weight` plus
 * a single-line label is what keeps the control from collapsing on narrow
 * screens.
 */
@Composable
fun EzSegmentedTabs(
    labels: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    labelStyle: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.labelSmall,
) {
    // Every button takes an equal share, so a long label in a narrow panel
    // (Details' four sort options) ellipsized mid-word ("Amoun…"). Shrink to
    // fit instead, down to a readable floor (F1/B-05).
    val maxLabel = labelStyle.fontSize.takeIf { it != TextUnit.Unspecified }
    val fit = maxLabel?.let { TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = it, stepSize = 0.5.sp) }
    SingleChoiceSegmentedButtonRow(modifier) {
        labels.forEachIndexed { index, label ->
            SegmentedButton(
                // Equal shares of the row. Without this every button sizes to
                // its label, so four labels in a ~296dp filter panel squeezed
                // "Expenses" into a two-line block that grew taller than its
                // neighbours. A weight can never overflow — the label is
                // single-line and shrinks (then ellipsises) instead.
                modifier = Modifier.weight(1f),
                selected = index == selectedIndex,
                onClick = { onSelect(index) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = labels.size),
            ) {
                Text(
                    label,
                    // One line, always. `softWrap = false` is what stops a
                    // narrow panel from stacking the word and turning the
                    // button into a square.
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    // labelSmall (0.92.36, bughunt #16): labelMedium still
                    // clipped "Expense" to "Expen…" at phone widths once
                    // padding and the selected tick were counted.
                    style = labelStyle,
                    autoSize = fit,
                )
            }
        }
    }
}
