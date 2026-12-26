package io.github.osamaxz0.ezbooknative.core

import android.content.Context
import android.os.Build
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import io.github.osamaxz0.ezbooknative.data.TokenStore

/**
 * The auto-lock decision and the biometric prompt, shared by every entry point
 * that can show ledger data ([io.github.osamaxz0.ezbooknative.MainActivity] and the
 * quick-add overlay).
 *
 * The timing rule lives here and nowhere else: an entry point asks [decide]
 * on start, and only a `Locked` answer may block content. Keeping it in one
 * object is what makes the overlay behave exactly like the app instead of
 * inventing its own "always prompt" rule.
 */
object LockGate {

    /**
     * [Unchanged] means "the timeout has not elapsed" — the caller should leave
     * its current lock state alone (MainActivity relies on this to stay
     * unlocked across a quick background trip).
     */
    enum class Decision { Unchanged, Unlocked, Locked }

    /** Guards against stacking two prompts (onResume + a button tap). */
    @Volatile
    private var prompting = false

    fun isPrompting(): Boolean = prompting

    /**
     * Locks if the auto-lock timeout is set, the user is signed in, and the app
     * has been in the background for at least that long.
     *
     * Never locks when the device has no way to authenticate (no enrolled
     * biometrics and no device credential): a lock with no key would trap the
     * user out of their own ledger.
     */
    fun decide(ctx: Context, store: TokenStore): Decision {
        val minutes = store.autoLockMinutes
        if (minutes <= 0 || !store.isSignedIn()) return Decision.Unlocked
        val since = store.lastBackgroundedAt
        if (since <= 0L) return Decision.Unlocked
        val idleMs = System.currentTimeMillis() - since
        if (idleMs < minutes * 60_000L) return Decision.Unchanged
        if (!canUnlock(ctx)) {
            Debug.log("lock", "auto-lock skipped: no biometrics/credential available")
            return Decision.Unlocked
        }
        Debug.log("lock", "locked after ${idleMs / 1000}s in the background (timeout ${minutes}m)")
        return Decision.Locked
    }

    /**
     * Shows the system prompt. [onSettled] receives `true` when the caller may
     * show content, `false` when the prompt was cancelled or failed and the
     * lock should stay up. Never leaves the user locked out of their own
     * ledger when the hardware disappears mid-session.
     */
    fun request(
        activity: FragmentActivity,
        store: TokenStore,
        onSettled: (Boolean) -> Unit,
    ) {
        if (prompting) return
        if (!canUnlock(activity)) {
            // Nothing to authenticate against — let the user back in.
            store.clearBgTimestamp()
            onSettled(true)
            return
        }
        prompting = true
        val prompt = BiometricPrompt(
            activity,
            ContextCompat.getMainExecutor(activity),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    prompting = false
                    Debug.log("lock", "unlocked")
                    store.clearBgTimestamp()
                    onSettled(true)
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    prompting = false
                    Debug.log("lock", "unlock failed ($errorCode): $errString")
                    // Hardware gone or all biometrics removed while the app was
                    // backgrounded: unlocking is safer than a permanent lockout.
                    if (errorCode == BiometricPrompt.ERROR_HW_NOT_PRESENT ||
                        errorCode == BiometricPrompt.ERROR_HW_UNAVAILABLE ||
                        errorCode == BiometricPrompt.ERROR_NO_BIOMETRICS
                    ) {
                        store.clearBgTimestamp()
                        onSettled(true)
                    } else {
                        onSettled(false)
                    }
                }

                // A single non-matching attempt: keep the prompt open.
                override fun onAuthenticationFailed() {}
            },
        )
        try {
            prompt.authenticate(promptInfo())
        } catch (t: Throwable) {
            prompting = false
            Debug.log("lock", "prompt failed: ${t.message}")
            onSettled(false)
        }
    }

    /** Device credential is only combinable with biometrics on Android 11+. */
    fun authenticators(): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            BiometricManager.Authenticators.BIOMETRIC_WEAK or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL
        } else {
            BiometricManager.Authenticators.BIOMETRIC_WEAK
        }

    fun canUnlock(ctx: Context): Boolean =
        BiometricManager.from(ctx).canAuthenticate(authenticators()) ==
            BiometricManager.BIOMETRIC_SUCCESS

    fun promptInfo(): BiometricPrompt.PromptInfo {
        val auth = authenticators()
        val builder = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Unlock ezBookkeeping")
            .setSubtitle("Confirm it's you to get back to your ledger")
            .setAllowedAuthenticators(auth)
        // With DEVICE_CREDENTIAL the system supplies its own cancel path; a
        // negative button is not allowed there.
        if (auth and BiometricManager.Authenticators.DEVICE_CREDENTIAL == 0) {
            builder.setNegativeButtonText("Cancel")
        }
        return builder.build()
    }
}
