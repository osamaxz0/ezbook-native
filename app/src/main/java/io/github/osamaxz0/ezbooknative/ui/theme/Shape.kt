package io.github.osamaxz0.ezbooknative.ui.theme

import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

// Material 3 Expressive corner scale (mirrors Astra's Shape.kt).
private val CornerExtraSmall = RoundedCornerShape(4.dp)
private val CornerSmall = RoundedCornerShape(8.dp)
private val CornerMedium = RoundedCornerShape(12.dp)
private val CornerLarge = RoundedCornerShape(16.dp)
private val CornerExtraLarge = RoundedCornerShape(28.dp)
private val CornerExtraLargeIncreased = RoundedCornerShape(32.dp)
private val CornerExtraExtraLarge = RoundedCornerShape(48.dp)

val EzShapes = Shapes(
    extraSmall = CornerExtraSmall,
    small = CornerSmall,
    medium = CornerMedium,
    large = CornerLarge,
    extraLarge = CornerExtraLarge,
)

object ExpressiveShapes {
    val extraLargeIncreased: CornerBasedShape = CornerExtraLargeIncreased
    val extraExtraLarge: CornerBasedShape = CornerExtraExtraLarge
}

const val FullCornerPercent: Int = 50

fun fullRoundedShape(): CornerBasedShape = RoundedCornerShape(
    topStart = CornerSize(FullCornerPercent),
    topEnd = CornerSize(FullCornerPercent),
    bottomStart = CornerSize(FullCornerPercent),
    bottomEnd = CornerSize(FullCornerPercent),
)
