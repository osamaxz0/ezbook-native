package io.github.osamaxz0.ezbooknative.core

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.graphics.shapes.RoundedPolygon
import kotlin.random.Random

/**
 * Global privacy cover: when [hidden] is true every `Money.format()` renders
 * a masked value instead of the real amount. Driven by Overview's card eye and
 * the (optional) shake-to-hide sensor; no per-screen plumbing required.
 */
object PrivacyMode {
    var hidden by mutableStateOf(false)
    var toggleCount by mutableStateOf(0)

    /**
     * Fresh entropy every time privacy mode is switched on. All masks read
     * this, so re-hiding always produces new shape combinations instead of
     * replaying the previous set. Changing it invalidates every masked amount.
     */
    var sessionSeed by mutableStateOf(Random.nextLong())
        private set

    fun toggle() {
        hidden = !hidden
        toggleCount++
        if (hidden) sessionSeed = Random.nextLong()
    }

    /**
     * The real Material 3 expressive shape library, used by `AmountText` when
     * it can draw the mask as composables. Shapes are the stock
     * `MaterialShapes` polygons, so the cover looks like the M3 shape system
     * rather than a row of punctuation.
     */
    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    private val MATERIAL_SHAPES = listOf(
        MaterialShapes.Circle,
        MaterialShapes.Square,
        MaterialShapes.Diamond,
        MaterialShapes.Triangle,
        MaterialShapes.Pentagon,
        MaterialShapes.Gem,
        MaterialShapes.Heart,
        MaterialShapes.Pill,
        MaterialShapes.Oval,
        MaterialShapes.Sunny,
        MaterialShapes.VerySunny,
        MaterialShapes.Cookie4Sided,
        MaterialShapes.Cookie6Sided,
        MaterialShapes.Cookie7Sided,
        MaterialShapes.Cookie9Sided,
        MaterialShapes.Cookie12Sided,
        MaterialShapes.Clover4Leaf,
        MaterialShapes.Clover8Leaf,
        // Boom/Burst/PixelTriangle excluded by the original decision
        // (CHANGELOG, privacy-masks section) — including their Soft variants,
        // which crept back in via the 2175910 sync (0.91.10).
        MaterialShapes.Flower,
        MaterialShapes.Puffy,
        MaterialShapes.PuffyDiamond,
        MaterialShapes.PixelCircle,
        MaterialShapes.Bun,
        MaterialShapes.Arch,
        MaterialShapes.Fan,
        MaterialShapes.Slanted,
        MaterialShapes.Arrow,
        MaterialShapes.SemiCircle,
        MaterialShapes.ClamShell,
        MaterialShapes.Ghostish,
    )

    /**
     * String contexts (snackbar text, semantics, edit-field prefill) get
     * plain bullets — never emoji-like glyphs (owner call, 0.91.9: the
     * Unicode stand-ins read as emojis next to the real polygons). The
     * amount surfaces that can host composables use [maskShapes].
     */
    private const val MASK_TEXT = "\u2022\u2022\u2022\u2022"

    private const val MASK_LENGTH = 4

    /**
     * Random shape indexes for one amount instance.
     *
     * [salt] is a per-composable random value supplied by `AmountText`, so two
     * equal amounts in different places (a transaction row, the asset card,
     * a statistics total) get different combinations. [sessionSeed] changes
     * every time privacy mode is turned on, so re-hiding reshuffles everything.
     * Both are stable across recompositions and the 5-second poll, which keeps
     * the cover from flickering while it is on screen.
     */
    private fun indicesFor(minor: Long, decimalPlace: Int, salt: Long = 0L): IntArray {
        val random = Random(
            sessionSeed xor salt xor minor xor (decimalPlace.toLong() shl 56)
        )
        return IntArray(MASK_LENGTH) { random.nextInt(MATERIAL_SHAPES.size) }
    }

    /** The actual Material shapes for one amount, in display order. */
    fun maskShapes(minor: Long, decimalPlace: Int, salt: Long = 0L): List<RoundedPolygon> =
        indicesFor(minor, decimalPlace, salt).map { MATERIAL_SHAPES[it] }

    /** String fallback for contexts that cannot host composables: bullets. */
    fun maskFor(minor: Long, decimalPlace: Int, salt: Long = 0L): String = MASK_TEXT
}
