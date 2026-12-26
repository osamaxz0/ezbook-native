package io.github.osamaxz0.ezbooknative.core

/**
 * True when the first strong character in [text] reads right-to-left.
 *
 * Used only for free-text boxes (notes). Numbers, punctuation and spaces are
 * skipped because they carry no direction of their own, so "123" or "..." keep
 * the field's default direction instead of flipping on a digit.
 */
fun isRtlText(text: String): Boolean {
    var i = 0
    while (i < text.length) {
        val cp = text.codePointAt(i)
        when (Character.getDirectionality(cp)) {
            Character.DIRECTIONALITY_LEFT_TO_RIGHT -> return false
            Character.DIRECTIONALITY_RIGHT_TO_LEFT,
            Character.DIRECTIONALITY_RIGHT_TO_LEFT_ARABIC,
            -> return true
        }
        i += Character.charCount(cp)
    }
    return false
}
