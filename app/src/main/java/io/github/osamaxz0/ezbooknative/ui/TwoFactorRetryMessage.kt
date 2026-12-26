package io.github.osamaxz0.ezbooknative.ui

import io.github.osamaxz0.ezbooknative.core.FriendlyError

/**
 * User-facing 2FA retry outcome. This is thrown internally to keep the login
 * screen in 2FA mode while carrying text that must be shown without the
 * Kotlin exception class prefix.
 */
internal class TwoFactorRetryException(message: String) : IllegalStateException(message)

/**
 * Text for an error line. A [TwoFactorRetryException] already carries wording
 * written for the user, so it is shown as-is; everything else goes through
 * [FriendlyError] (0.92.15, bughunt #6) — a wrong password used to print
 * `ApiException: API 401 …` on the login screen. The full throwable still
 * lands in the log (`Log.e` at the call site), so diagnostics lose nothing.
 */
internal fun failureText(t: Throwable): String =
    if (t is TwoFactorRetryException) t.message.orEmpty()
    else FriendlyError.of(t, "Sign-in failed. Check your details and try again.")

/** Human guidance shown after a failed second-factor verification attempt. */
internal fun twoFactorRetryMessage(
    code: String,
    failure: Throwable,
    challengeRenewed: Boolean,
): String {
    val serverMessage = failure.message.orEmpty().lowercase()
    val rejected = "401" in serverMessage || "invalid" in serverMessage
    val reason = when {
        code.length > 6 && rejected ->
            "That recovery code was rejected. Recovery codes are single-use; try an unused code."
        code.length > 6 ->
            "The recovery-code attempt did not complete. If that code was already used, try an unused one."
        rejected ->
            "That authenticator code was rejected. It may have expired or already been used. " +
                "Wait until your authenticator shows the next code before trying again."
        else ->
            "The verification attempt did not complete. Use the current authenticator code; " +
                "if it may have expired or been reused, wait for the next one."
    }
    return if (challengeRenewed) {
        "$reason A fresh sign-in challenge is ready."
    } else {
        "$reason I couldn't renew the sign-in challenge. Wait for the next code, then start sign-in again."
    }
}
