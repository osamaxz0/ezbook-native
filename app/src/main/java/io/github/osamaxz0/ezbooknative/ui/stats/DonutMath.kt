package io.github.osamaxz0.ezbooknative.ui.stats

import kotlin.math.abs

/**
 * Angle arithmetic for [Donut], free of Compose so it can be reasoned about
 * (and run) on its own. Angles are degrees clockwise from 12 o'clock.
 */
internal object DonutMath {
    /** Smallest slot a slice is drawn in, so a 0.3 % category stays visible. */
    const val MIN_SWEEP = 4.5f

    /** Slices narrower than this get a wider touch target than their paint. */
    private const val SMALL_SWEEP = 14f

    /**
     * Sweeps summing to 360, proportional to [values] except that nothing goes
     * under [MIN_SWEEP]; the larger slices pay for it.
     */
    fun sweeps(values: List<Long>): List<Float> {
        val n = values.size
        if (n == 0) return emptyList()
        if (n * MIN_SWEEP >= 360f) return List(n) { 360f / n }
        val pinned = BooleanArray(n)
        while (true) {
            val free = 360f - pinned.count { it } * MIN_SWEEP
            val sum = values.indices.sumOf { if (pinned[it]) 0L else values[it] }
            val out = List(n) {
                if (pinned[it]) MIN_SWEEP else (values[it].toDouble() / sum * free).toFloat()
            }
            var again = false
            for (i in 0 until n) {
                if (!pinned[i] && out[i] < MIN_SWEEP) {
                    pinned[i] = true
                    again = true
                }
            }
            if (!again) return out
        }
    }

    /**
     * True when one ring can flow into the other: they share slices and those
     * keep their order, so no arc ever has to cross another.
     */
    fun canMorph(old: List<String>, new: List<String>): Boolean {
        val oldSet = old.toHashSet()
        val newSet = new.toHashSet()
        val shared = old.filter { it in newSet }
        return shared.isNotEmpty() && shared == new.filter { it in oldSet }
    }

    /** [new], with each key that is leaving kept after its old neighbour. */
    fun mergedOrder(old: List<String>, new: List<String>): List<String> {
        val out = new.toMutableList()
        old.forEachIndexed { i, key ->
            if (key !in out) {
                val after = if (i == 0) -1 else out.indexOf(old[i - 1])
                out.add(after + 1, key)
            }
        }
        return out
    }

    /**
     * The index [delta] places round the ring from [current], wrapping. With
     * nothing selected (-1), forward lands on the first and back on the last.
     */
    fun step(count: Int, current: Int, delta: Int): Int {
        if (count == 0) return -1
        val from = if (current >= 0) current else if (delta > 0) -1 else 0
        return Math.floorMod(from + delta, count)
    }

    /**
     * Index of the slice a tap at [deg] means, or -1. A small slice within
     * half of [SMALL_SWEEP] wins over the big neighbour that owns the pixel.
     */
    fun hit(sweeps: List<Float>, deg: Float): Int {
        var start = 0f
        var containing = -1
        var small = -1
        var smallDistance = SMALL_SWEEP / 2f
        sweeps.forEachIndexed { i, sweep ->
            if (deg >= start && deg < start + sweep) containing = i
            if (sweep < SMALL_SWEEP) {
                val raw = abs(deg - (start + sweep / 2f))
                val distance = minOf(raw, 360f - raw)
                if (distance < smallDistance) {
                    small = i
                    smallDistance = distance
                }
            }
            start += sweep
        }
        return if (small >= 0) small else containing
    }
}
