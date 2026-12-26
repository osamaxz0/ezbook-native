package io.github.osamaxz0.ezbooknative.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import io.github.osamaxz0.ezbooknative.core.rememberMotionAllowed
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import io.github.osamaxz0.ezbooknative.ui.theme.ezExtra

/** What to show in the confirmation banner after a successful save. */
data class NoticeInfo(
    val title: String,
    val detail: String,
    val positive: Boolean,
    // A destructive outcome (delete). Painted with `colorScheme.error` and a
    // delete glyph so it never reads as a successful save; `positive` alone
    // only distinguishes income from the everyday primary tone.
    val negative: Boolean = false,
    // When present, this amount is rendered through AmountText instead
    // of being folded into [detail] as a Money.format() string. That keeps
    // the Material-shapes cover working in privacy mode (the fallback
    // glyph string never leaking into the toast).
    val amountMinor: Long? = null,
    val amountDp: Int = 2,
    val amountCurrency: String? = null,
    // Overrides the glyph. Save/delete keep their check/bin defaults; a
    // failed refresh is not a destructive write and must not show a bin.
    val icon: ImageVector? = null,
    // Deferred delete (0.106.0): the transaction id an Undo tap restores.
    val undoTxId: Long? = null,
    // How long the card stays up before auto-dismissing. Delete-undo banners
    // outlive the usual 3.4 s so the whole undo window is visible.
    val durationMs: Long = 3400L,
)

/**
 * Small card that grows in from the top edge and dismisses itself.
 *
 * Kept as an overlay (not a Snackbar) so it can sit above the status bar area
 * and carry the transaction's own details — amount, category, account.
 *
 * **One slot, one rule.** Every message in the app goes here: saves, deletes,
 * failed deletes, failed refreshes, "New changes" after a pull, and
 * privacy-mode changes. It was
 * briefly bottom-anchored (0.51) for exactly one reason — a top banner landed
 * on the pull-to-refresh ✓/✗ — and that flourish is gone, so the reason is too.
 * There is deliberately no `bottom` variant any more: two slots for one class
 * of message is a rule the user cannot learn, and two hosts at the same
 * alignment could draw on top of each other.
 */
@Composable
fun NoticeBannerHost(
    info: NoticeInfo?,
    onDismiss: () -> Unit,
    onUndo: ((NoticeInfo) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    var last by remember { mutableStateOf<NoticeInfo?>(null) }

    LaunchedEffect(info) {
        if (info != null) {
            last = info
            delay(info.durationMs)
            onDismiss()
        }
    }

    // While a banner is up it breathes (0.90.5, owner's call): alpha
    // oscillates between dim and opaque for its whole display life instead of
    // the one quick fadeIn that read as a translucent ghost flashing over the
    // header. The scale spring (enter and exit) is unchanged; the exit fade
    // multiplies whatever alpha the pulse has reached when it starts.
    val pulse = remember { Animatable(0.75f) }
    // D1: the breathing pulse is motion — gate it. Enter/exit spring stays as
    // signed off (0.86.x); with the gate off the card sits at full alpha.
    val motionAllowed = rememberMotionAllowed()
    LaunchedEffect(info != null, motionAllowed) {
        if (info == null) return@LaunchedEffect
        if (!motionAllowed) {
            pulse.snapTo(1f)
            return@LaunchedEffect
        }
        while (true) {
            pulse.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
            pulse.animateTo(0.75f, tween(900, easing = FastOutSlowInEasing))
        }
    }

    val shown = info ?: last

    AnimatedVisibility(
        visible = info != null,
        modifier = modifier,
        // No fadeIn: the breathing pulse above owns alpha from the first
        // frame (starts dim, rises to opaque), so there is no separate quick
        // fade flashing a translucent card over the header. The vertical
        // expand is what pushes the content below down as the banner takes
        // layout space (the host now sits in flow above the tabs, 0.90.5) —
        // scale alone is a graphics-layer effect and would move nothing.
        enter = scaleIn(
            animationSpec = spring(dampingRatio = 0.85f, stiffness = 340f),
            initialScale = 0.78f,
            transformOrigin = TransformOrigin(0.5f, 0f),
        ) + expandVertically(animationSpec = tween(320, easing = FastOutSlowInEasing)),
        // The way out is the way in, run backwards: the same spring, the same
        // scale and the same origin, with the fade moved to the end of the
        // trip instead of the start. A tween here reads as a different motion
        // no matter how it is tuned — a spring decelerates into place, a tween
        // accelerates out of it, and the eye notices that mismatch more than it
        // notices the duration. The shrink gives the taken height back, so
        // the content below rises as the banner leaves.
        exit = scaleOut(
            animationSpec = spring(dampingRatio = 0.85f, stiffness = 340f),
            targetScale = 0.78f,
            transformOrigin = TransformOrigin(0.5f, 0f),
        ) + fadeOut(tween(180)) + shrinkVertically(
            animationSpec = tween(240, easing = FastOutSlowInEasing),
        ),
    ) {
        shown?.let { s ->
            val accent = when {
                s.negative -> MaterialTheme.colorScheme.error
                s.positive -> ezExtra.income
                else -> MaterialTheme.colorScheme.primary
            }
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    // The whole card breathes, not just its text.
                    .graphicsLayer { alpha = pulse.value }
                    // TalkBack (polish wave): the card auto-dismisses in 3.4s
                    // and was invisible to AT; announce the FULL text (the
                    // visual detail ellipsises at 2 lines) politely, and
                    // label the tap-to-dismiss. Semantics only — the banner
                    // motion/physics are untouched by invariant.
                    .semantics {
                        liveRegion = LiveRegionMode.Polite
                        contentDescription = buildString {
                            append(if (s.detail.isNotBlank()) "${s.title}. ${s.detail}" else s.title)
                            if (s.undoTxId != null && onUndo != null) append(". Undo available")
                        }
                    }
                    .clickable(onClickLabel = "Dismiss") { onDismiss() },
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, ezExtra.cardBorder),
                shadowElevation = 10.dp,
            ) {
                Row(
                    Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        modifier = Modifier.size(32.dp),
                        shape = CircleShape,
                        color = accent.copy(alpha = 0.18f),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                s.icon ?: if (s.negative) Icons.Rounded.Delete else Icons.Rounded.Check,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            s.title,
                            style = MaterialTheme.typography.titleSmallEmphasized,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (s.amountMinor != null) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                AmountText(
                                    minor = s.amountMinor,
                                    decimalPlace = s.amountDp,
                                    color = accent,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (!s.amountCurrency.isNullOrBlank()) {
                                    Text(
                                        s.amountCurrency,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                        if (s.detail.isNotBlank()) {
                            Text(
                                s.detail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (s.undoTxId != null && onUndo != null) {
                        TextButton(onClick = { onUndo(s) }) { Text("Undo") }
                    }
                }
            }
        }
    }
}
