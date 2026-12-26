package io.github.osamaxz0.ezbooknative.ui.quickadd

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.osamaxz0.ezbooknative.core.CalcEval
import io.github.osamaxz0.ezbooknative.ui.components.AnchoredDialog
import io.github.osamaxz0.ezbooknative.ui.components.SquishButton

/**
 * Add-sheet mini calculator (0.101.0).
 *
 * A compact keypad dialog anchored to the amount field: expressions are
 * evaluated live with [CalcEval] (BigDecimal, no floating point), and the
 * apply key writes the rounded result into the amount field — the evaluated
 * number is saved, never the expression. Pure UI: offline and local-ledger
 * paths behave identically because nothing here touches the repo or network.
 */
@Composable
internal fun AmountCalculatorDialog(
    initial: String,
    decimalPlace: Int,
    currency: String,
    anchor: Rect?,
    onApply: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var expr by remember(initial) {
        mutableStateOf(
            initial.filter { it.isDigit() || it in ".+-*/()×÷−" }
                .take(CalcEval.MAX_LENGTH),
        )
    }
    val trimmed = expr.trim()
    val incomplete = remember(trimmed) { CalcEval.isIncomplete(trimmed) }
    val evaluated = remember(trimmed) { CalcEval.evaluate(trimmed) }
    val amount = remember(trimmed, decimalPlace) { CalcEval.evaluateAmount(trimmed, decimalPlace) }
    val preview = remember(evaluated, decimalPlace) {
        evaluated?.let { CalcEval.formatResult(it, decimalPlace) }
    }
    val error: String? = when {
        trimmed.isEmpty() || incomplete -> null
        evaluated == null -> "Invalid expression"
        evaluated.signum() <= 0 -> "Amount must be greater than 0"
        amount == null -> "Rounds to 0 at $decimalPlace decimal ${if (decimalPlace == 1) "place" else "places"}"
        else -> null
    }

    fun appendKey(key: String) {
        if (key != "C" && key != "⌫" && expr.length >= CalcEval.MAX_LENGTH) return
        when (key) {
            "C" -> expr = ""
            "⌫" -> if (expr.isNotEmpty()) expr = expr.dropLast(1)
            "+", "-", "×", "÷", "−" -> {
                if (expr.isEmpty()) {
                    if (key == "-" || key == "−") expr = key
                } else {
                    var base = expr
                    if (base.endsWith(".")) base = base.dropLast(1)
                    val last = base.lastOrNull()
                    if (last != null && last in "+-×÷−") {
                        // Replace a trailing operator instead of stacking two.
                        val keepUnary = (key == "-" || key == "−") && last in "×÷("
                        expr = if (keepUnary) base + key else base.dropLast(1) + key
                    } else if (last == '(') {
                        if (key == "-" || key == "−") expr = base + key
                    } else {
                        expr = base + key
                    }
                }
            }
            "." -> {
                val lastOp = expr.indexOfLast { it in "+-×÷−(" }
                val segment = if (lastOp >= 0) expr.substring(lastOp + 1) else expr
                if (!segment.contains('.') && !expr.endsWith(")")) {
                    expr = if (segment.isEmpty()) expr + "0." else expr + "."
                }
            }
            "(" -> {
                val last = expr.lastOrNull()
                if (last == null || last in "+-×÷−(") expr += "("
            }
            ")" -> {
                val open = expr.count { it == '(' }
                val close = expr.count { it == ')' }
                val last = expr.lastOrNull()
                if (open > close && last != null && last !in "+-×÷−(" && last != '.') expr += ")"
            }
            else -> {
                val last = expr.lastOrNull()
                if (last != ')') expr += key
            }
        }
    }

    val titleFocus = remember { FocusRequester() }
    AnchoredDialog(
        onDismissRequest = onDismiss,
        anchor = anchor,
        fallbackOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 0.5f),
    ) { close ->
        LaunchedEffect(Unit) {
            withFrameNanos { }
            runCatching { titleFocus.requestFocus() }
        }
        Box(Modifier.fillMaxSize()) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.32f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClickLabel = "Dismiss",
                    ) { close { onDismiss() } },
            )
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(20.dp)
                    // Swallow taps inside the card so blank card space does
                    // not reach the dismiss scrim behind it.
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) awaitPointerEvent()
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth(),
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    tonalElevation = 2.dp,
                    shadowElevation = 8.dp,
                ) {
                    Column(
                        Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "Calculator",
                                style = MaterialTheme.typography.titleLarge,
                                modifier = Modifier
                                    .weight(1f)
                                    .focusRequester(titleFocus)
                                    .semantics { heading() }
                                    .focusable(),
                            )
                            IconButton(onClick = { close { onDismiss() } }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Close")
                            }
                        }

                        // Expression + live result/error. Fixed-ish min height
                        // so the keypad does not jump as lines appear.
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .height(88.dp)
                                .padding(horizontal = 4.dp),
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                if (expr.isEmpty()) "0" else expr,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.End,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(Modifier.height(4.dp))
                            when {
                                error != null -> Text(
                                    error,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                preview != null -> Text(
                                    "= $preview" + if (currency.isBlank()) "" else " $currency",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }

                        val rows = listOf(
                            listOf("C", "(", ")", "÷"),
                            listOf("7", "8", "9", "×"),
                            listOf("4", "5", "6", "−"),
                            listOf("1", "2", "3", "+"),
                            listOf(".", "0", "⌫", "="),
                        )
                        rows.forEach { row ->
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                row.forEach { key ->
                                    val label = when (key) {
                                        "÷" -> "Divide"
                                        "×" -> "Multiply"
                                        "−" -> "Minus"
                                        "⌫" -> "Backspace"
                                        "C" -> "Clear"
                                        "=" -> "Apply result"
                                        else -> null
                                    }
                                    val keyModifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                        .then(
                                            if (label != null) {
                                                Modifier.semantics { contentDescription = label }
                                            } else {
                                                Modifier
                                            },
                                        )
                                    if (key == "=") {
                                        SquishButton(
                                            onClick = {
                                                val result = amount ?: return@SquishButton
                                                close { onApply(result) }
                                            },
                                            enabled = amount != null,
                                            shape = RoundedCornerShape(16.dp),
                                            modifier = keyModifier,
                                        ) {
                                            Text("=", style = MaterialTheme.typography.titleMedium)
                                        }
                                    } else {
                                        FilledTonalButton(
                                            onClick = { appendKey(key) },
                                            shape = RoundedCornerShape(16.dp),
                                            contentPadding = PaddingValues(0.dp),
                                            modifier = keyModifier,
                                        ) {
                                            Text(
                                                key,
                                                style = MaterialTheme.typography.titleMedium,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
