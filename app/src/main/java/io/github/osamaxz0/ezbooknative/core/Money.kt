package io.github.osamaxz0.ezbooknative.core

import java.util.Currency

/**
 * Money is the ONLY way to touch an amount. Minor units (long), scale from
 * Currency.getDefaultFractionDigits(). Never a Double/Float/Number.
 */
data class Money(
    val minor: Long,
    val decimalPlace: Int,
) {
    fun format(grouped: Boolean = true, mask: Boolean = true): String {
        if (mask && PrivacyMode.hidden) return PrivacyMode.maskFor(minor, decimalPlace)
        val scale = decimalPlace
        val negative = minor < 0
        val absMinor = if (negative) -minor else minor
        val whole = absMinor / pow10(scale)
        val frac = absMinor % pow10(scale)
        val wholeText = if (grouped) String.format(java.util.Locale.US, "%,d", whole) else whole.toString()
        val body = if (scale == 0) wholeText else "$wholeText.${frac.toString().padStart(scale, '0')}"
        return if (negative) "-$body" else body
    }

    companion object {
        /**
         * Scale for a persisted currency code, or **null** when the value cannot
         * be trusted (blank, the server's `"---"` not-set sentinel, or a code
         * Java does not know).
         *
         * The distinction matters: `""` used to come back as "2 fractional
         * digits", so every "currency not known yet" path quietly claimed a scale
         * and then *changed it* once the accounts landed. Overview paints from a
         * disk cache before the network replies, so a wrong here-guess was a
         * visible swap on the big number (e.g. 177.15 → 17715 → 177.15).
         *
         * Callers that must draw choose a default; callers that label the number
         * use [isKnown] to decide whether the currency code may be shown at all.
         */
        fun decimalPlaceOrNull(currency: String): Int? =
            runCatching { Currency.getInstance(currency.trim().uppercase(java.util.Locale.US)).defaultFractionDigits }
                .getOrNull()
                ?.takeIf { it >= 0 && it <= 4 }

        fun isKnown(currency: String): Boolean = decimalPlaceOrNull(currency) != null

        /** [decimalPlaceOrNull] with a 2-digit fallback, for render paths. */
        fun decimalPlaceFor(currency: String): Int = decimalPlaceOrNull(currency) ?: 2

        fun parse(text: String, decimalPlace: Int): Money? {
            var t = text.trim()
            if (t.isEmpty()) return null
            var negative = false
            if (t.startsWith("-")) { negative = true; t = t.drop(1) }
            // strip thousand separators/spaces/currency symbols conservatively
            t = t.replace(",", "").replace(" ", "")
            val parts = t.split(".")
            val whole = parts.getOrElse(0) { "0" }
            val fracRaw = parts.getOrElse(1) { "" }
            if (whole == "" && fracRaw == "") return null
            if (fracRaw.length > decimalPlace) return null
            val fracPadded = fracRaw.padEnd(decimalPlace, '0')
            val minorStr = (whole + fracPadded).ifEmpty { "0" }
            val v = minorStr.toLongOrNull() ?: return null
            return Money(if (negative) -v else v, decimalPlace)
        }

        private fun pow10(n: Int): Long { var r = 1L; repeat(n) { r *= 10 }; return r }
    }
}