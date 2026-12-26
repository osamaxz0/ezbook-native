package io.github.osamaxz0.ezbooknative.core

/**
 * Decides when a headline amount may roll like an odometer.
 *
 * A different number is not enough: month switches and cache fills change it
 * too, and those swap instantly. It rolls only if a write or a pull
 * ([expectChange]) happened since this key's value was last shown — or if the
 * caller armed a one-shot roll ([expectRoll]) for a deliberate, user-driven
 * meaning change such as tapping the Details type filter. Values are
 * remembered for the process, not the composable, so a change made on another
 * tab still rolls on return.
 */
object AmountMotion {
    private class Seen(val value: Long, val stamp: Int)

    private val seen = HashMap<String, Seen>()

    @Volatile
    private var stamp = 0

    /** Call *before* a write or pull can move any figure. */
    fun expectChange() {
        stamp++
    }

    private val rollRequested = HashSet<String>()

    /**
     * Arm [key] so its next different value rolls even without a write/pull:
     * an explicit user action (a filter tap) changed what the figure means.
     * One-shot: consumed by the next [rollFrom] that sees a different value.
     */
    fun expectRoll(key: String) {
        rollRequested += key
    }

    fun knows(key: String): Boolean = key in seen

    fun forget(key: String) {
        seen.remove(key)
    }

    /**
     * The value to roll from, or null if [value] should just be shown.
     * A pending [expectRoll] for [key] is consumed when a roll is granted, so
     * a request made for a value that never changed cannot leak into a later
     * context swap.
     */
    fun rollFrom(key: String, value: Long): Long? {
        val entry = seen[key] ?: return null
        if (entry.value == value) return null
        return if (key in rollRequested || stamp > entry.stamp) {
            rollRequested.remove(key)
            entry.value
        } else {
            null
        }
    }

    fun saw(key: String, value: Long) {
        seen[key] = Seen(value, stamp)
    }
}
