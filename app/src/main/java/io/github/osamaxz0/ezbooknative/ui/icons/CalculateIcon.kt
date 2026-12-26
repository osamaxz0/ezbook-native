package io.github.osamaxz0.ezbooknative.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Small calculator glyph for the Add-sheet amount field (0.101.0). Hand-drawn
 * in the Material 24 dp grid (no material-icons-extended dependency).
 */
val CalculateIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "Calculate",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ) {
            // Calculator body.
            moveTo(7f, 3f)
            lineTo(17f, 3f)
            curveToRelative(1.66f, 0f, 3f, 1.34f, 3f, 3f)
            lineTo(20f, 18f)
            curveToRelative(0f, 1.66f, -1.34f, 3f, -3f, 3f)
            lineTo(7f, 21f)
            curveToRelative(-1.66f, 0f, -3f, -1.34f, -3f, -3f)
            lineTo(4f, 6f)
            curveToRelative(0f, -1.66f, 1.34f, -3f, 3f, -3f)
            close()
            // Display line.
            moveTo(8f, 7.5f)
            lineTo(16f, 7.5f)
            // Key dots (short segments with a round cap read as dots).
            moveTo(8f, 11.6f)
            lineTo(8.1f, 11.6f)
            moveTo(12f, 11.6f)
            lineTo(12.1f, 11.6f)
            moveTo(16f, 11.6f)
            lineTo(16.1f, 11.6f)
            moveTo(8f, 15.6f)
            lineTo(8.1f, 15.6f)
            moveTo(12f, 15.6f)
            lineTo(12.1f, 15.6f)
            moveTo(16f, 15.6f)
            lineTo(16.1f, 15.6f)
        }
    }.build()
}
