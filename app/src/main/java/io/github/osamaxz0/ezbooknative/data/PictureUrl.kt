package io.github.osamaxz0.ezbooknative.data

/**
 * The `token=` query parameter of a transaction picture URL, with its
 * separator (`?` or `&`) so stripping it leaves a clean URL.
 *
 * The server derives this value per request — `time.Now()` expiry plus a random
 * AES-GCM nonce — which makes it volatile in two ways that matter here:
 *
 * 1. **Equality.** Two responses for the same month differ in this parameter
 *    and nothing else, so any comparison of picture rows has to run on URLs
 *    with it removed, or a month holding one picture reports "changed" on every
 *    pull. (That was the 0.86.4 bug.)
 * 2. **Storage.** A stored token expires and is a secret in plain text. The
 *    mirror stores the URL without it and rebuilds the signed URL at read time
 *    from the current sign-in token.
 */
internal val PICTURE_TOKEN_PARAM = Regex("[?&]token=[^&]*")

/** [url] with any `token=` parameter removed. Idempotent. */
internal fun stripPictureToken(url: String): String =
    if (!url.contains("token=")) url else url.replace(PICTURE_TOKEN_PARAM, "")
