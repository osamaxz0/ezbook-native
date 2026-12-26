package io.github.osamaxz0.ezbooknative.core

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Share-to-app handoff (0.92.11). The fields are snapshot state on a
 * process singleton on purpose: ShareActivity is opaque, so starting it
 * fully covers MainActivity — its window detaches and the whole AppRoot
 * composition is disposed, taking plain `remember` seeds and even
 * saveable state (saved before the share lands) with it. Cold shares
 * survived that because nothing was composed yet; warm shares died in
 * the dispose/re-enter cycle. State held HERE survives it: AppRoot
 * peeks (never destructively consumes) and the holder is cleared when
 * the sheet it opened closes.
 */
object PrefillHolder {
    var amount by mutableStateOf<String?>(null)
        private set
    var note by mutableStateOf<String?>(null)
        private set

    fun set(amount: String?, note: String?) {
        this.amount = amount
        this.note = note
        Debug.log("share", "set hasAmount=${amount != null} noteLen=${note?.length ?: 0}")
    }

    fun clear() {
        amount = null
        note = null
    }
}
