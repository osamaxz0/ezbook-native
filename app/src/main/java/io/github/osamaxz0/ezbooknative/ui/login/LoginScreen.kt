package io.github.osamaxz0.ezbooknative.ui.login

import android.util.Log
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import io.github.osamaxz0.ezbooknative.data.Api
import io.github.osamaxz0.ezbooknative.data.ProbeResult
import io.github.osamaxz0.ezbooknative.data.ServerProfile
import io.github.osamaxz0.ezbooknative.data.isLocal
import io.github.osamaxz0.ezbooknative.data.loadProfiles
import io.github.osamaxz0.ezbooknative.core.ProfileCache
import io.github.osamaxz0.ezbooknative.core.ServerUrl
import io.github.osamaxz0.ezbooknative.data.TokenStore
import io.github.osamaxz0.ezbooknative.data.Tokens
import io.github.osamaxz0.ezbooknative.data.addServer
import io.github.osamaxz0.ezbooknative.ui.TwoFactorRetryException
import io.github.osamaxz0.ezbooknative.ui.failureText
import io.github.osamaxz0.ezbooknative.ui.twoFactorRetryMessage
import io.github.osamaxz0.ezbooknative.ui.icons.Visibility
import io.github.osamaxz0.ezbooknative.ui.icons.VisibilityOff
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.runtime.remember
import io.github.osamaxz0.ezbooknative.ui.components.SquishButton

/** Why the sign-in screen is on screen. */
internal enum class SignInReason {
    /** A backup restored server profiles without passwords/tokens. */
    RestoredSignedOut,
    /** A saved server profile exists but has no accounts signed in. */
    SignedOut,
    /** First-run / wizard setup has not been completed yet. */
    Unfinished,
}

internal data class SignInContext(
    val reason: SignInReason,
    val restoredProfile: ServerProfile? = null,
)

/**
 * Derives the sign-in screen's context from the saved profiles so the reason
 * survives process death (a server-only backup restore leaves tokenless
 * placeholder accounts, not an active session).
 */
internal fun signInContext(profiles: List<ServerProfile>): SignInContext {
    val restored = profiles.firstOrNull { p ->
        !p.isLocal && p.accounts.isNotEmpty() && p.accounts.all { it.token.isBlank() }
    }
    if (restored != null) return SignInContext(SignInReason.RestoredSignedOut, restored)
    if (profiles.any { !it.isLocal && it.accounts.isEmpty() }) {
        return SignInContext(SignInReason.SignedOut)
    }
    return SignInContext(SignInReason.Unfinished)
}

@Composable
private fun SignInReasonNotice(context: SignInContext) {
    val title: String
    val detail: String
    when (context.reason) {
        SignInReason.RestoredSignedOut -> {
            val server = context.restoredProfile?.name?.takeIf { it.isNotBlank() }
                ?: context.restoredProfile?.url?.substringAfter("://").orEmpty()
            title = "Restored from backup"
            detail = if (server.isNotBlank()) {
                "\"$server\" was restored without its password or sign-in token, so it is signed out. Sign in again to continue."
            } else {
                "The saved server was restored without its password or sign-in token, so it is signed out. Sign in again to continue."
            }
        }
        SignInReason.SignedOut -> {
            title = "Signed out"
            detail = "You signed out of this account. Sign in again to continue."
        }
        SignInReason.Unfinished -> {
            title = "Finish signing in"
            detail = "Your setup isn't finished yet. Sign in to continue."
        }
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.secondaryContainer,
    ) {
        Column(
            Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            Text(
                detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }
    }
}

/**
 * Two-stage sign-in.
 *
 * Stage 1 asks only for the instance URL and proves it really is an
 * ezBookkeeping instance (`GET /api/v1/systems/version.json` → `202012
 * token is empty`). Stage 2 then asks for username / password / 2FA.
 *
 * There is exactly ONE token in play: the type-1 sign-in token returned as
 * `result.token` by `POST /api/authorize.json`. It is used for API calls,
 * profile edits, avatars and transaction pictures alike. The old type-8
 * "API token" flow (mint with password + 2FA, never refreshable) is gone.
 *
 * First-run wizard embedding (`wizardStage` non-null, `SetupWizard.kt`): the
 * wizard host drives which stage shows — 1 = server probe only, 2 =
 * credentials only — and learns of a successful probe via [onProbed] /
 * of a "change server" tap via [onBackToServer]. All state stays in this
 * composable either way, so flipping stages inside the wizard keeps the
 * typed URL/credentials exactly like the stage flip does here. With the
 * defaults (`wizardStage == null`) this is the original bare login and the
 * stage is driven by [probedUrl] alone, unchanged.
 */
@Composable
fun LoginScreen(
    store: TokenStore,
    onSignedIn: () -> Unit,
    wizardStage: Int? = null,
    initialProbedUrl: String? = null,
    onProbed: (String) -> Unit = {},
    onBackToServer: () -> Unit = {},
) {
    val signIn = remember(store) { signInContext(store.loadProfiles()) }
    val restoredUrl = signIn.restoredProfile?.url?.trim()?.takeIf { it.isNotBlank() }
    var baseUrl by remember {
        mutableStateOf(
            initialProbedUrl?.trim()?.takeIf { !it.isNullOrBlank() }
                ?: restoredUrl
                ?: store.baseUrl.trim(),
        )
    }
    /** Stage 1 → 2. Set to the URL that was actually probed. */
    var probedUrl by remember { mutableStateOf(initialProbedUrl) }
    var probing by remember { mutableStateOf(false) }
    /** Soft warning from a probe that could not positively identify the host. */
    var probeNote by remember { mutableStateOf<String?>(null) }

    /** Named after the account itself once the profile is fetched. */
    var accountLabel by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf<String?>(null) }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    /** Eye toggle shared by the password + 2FA fields (0.91.5). */
    var showPassword by remember { mutableStateOf(false) }
    /** Pre-auth JWT held between the password step and the 2FA verification step. */
    var twoFAToken by remember { mutableStateOf<String?>(null) }
    var twoFACode by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    /** Normalizes whatever was typed into a bare `https://host[:port]`. */
    fun normalize(raw: String): String = ServerUrl.normalize(raw)

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        val scroll = rememberScrollState()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .verticalScroll(scroll)
                .padding(horizontal = 16.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp),
                shape = MaterialTheme.shapes.extraLarge,
            ) {
                Column(
                    Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("Sign in", style = MaterialTheme.typography.titleLargeEmphasized)
                    SignInReasonNotice(signIn)

                    if (if (wizardStage != null) wizardStage == 1 else probedUrl == null) {
                        // ── Stage 1: instance URL ────────────────────────────
                        Text(
                            "Enter your ezBookkeeping server address.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall,
                        )
                        val biv1 = remember { BringIntoViewRequester() }
                        val bivScope1 = rememberCoroutineScope()
                        OutlinedTextField(
                            value = baseUrl,
                            onValueChange = { baseUrl = it; probeNote = null; err = null },
                            label = { Text("Server URL") },
                            placeholder = { Text("https://your.ezbookkeeping.server") },
                            singleLine = true,
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                keyboardType = androidx.compose.ui.text.input.KeyboardType.Uri,
                                imeAction = androidx.compose.ui.text.input.ImeAction.Go,
                            ),
                            modifier = Modifier.fillMaxWidth().bringIntoViewRequester(biv1)
                            .onFocusChanged { if (it.isFocused) bivScope1.launch {
                kotlinx.coroutines.delay(300)
                biv1.bringIntoView()
            } }
                        )
                        probeNote?.let {
                            Text(it, color = MaterialTheme.colorScheme.tertiary, style = MaterialTheme.typography.bodySmall)
                        }
                        if (err != null) {
                            Text(err!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                        }
                        SquishButton(
                            enabled = !probing && baseUrl.isNotBlank(),
                            onClick = {
                                probing = true; err = null; probeNote = null
                                scope.launch {
                                    val u = normalize(baseUrl)
                                    baseUrl = u
                                    try {
                                        val verdict = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                            Api.probeInstance(u)
                                        }
                                        when (verdict) {
                                            ProbeResult.Confirmed -> {
                                                probedUrl = u
                                                onProbed(u)
                                                Log.i("ezbk", "probe ok")
                                            }
                                            ProbeResult.NotEzBookkeeping -> {
                                                err = "That address answered, but it does not look like an ezBookkeeping server."
                                            }
                                            ProbeResult.Unreachable -> {
                                                // A typo, a dead host, or no network. Stay on
                                                // this stage: letting an unreachable address
                                                // through made the test decorative, which is
                                                // exactly how a garbage URL reached the
                                                // password form.
                                                err = "Couldn't reach that address. Check the server URL and your connection."
                                            }
                                        }
                                    } catch (t: Throwable) {
                                        err = "${t::class.simpleName}: ${t.message}"
                                        Log.e("ezbk", "probe failed", t)
                                    } finally {
                                        probing = false
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            if (probing) CircularProgressIndicator(modifier = Modifier.size(18.dp))
                            else Text("Test connection")
                        }
                    } else {
                        // ── Stage 2: credentials ─────────────────────────────
                        val u = probedUrl ?: initialProbedUrl.orEmpty()
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                u.substringAfter("://"),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            TextButton(
                                onClick = {
                                    probedUrl = null
                                    probeNote = null
                                    err = null
                                    twoFAToken = null
                                    twoFACode = ""
                                    onBackToServer()
                                },
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                            ) { Text("change", style = MaterialTheme.typography.labelSmall) }
                        }
                        Text(
                            "Sign in with your account password.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall,
                        )
                        val biv2 = remember { BringIntoViewRequester() }
                        val bivScope2 = rememberCoroutineScope()
                        OutlinedTextField(
                            value = username,
                            onValueChange = { username = it },
                            label = { Text("Username or email") },
                            singleLine = true,
                            // Autofill (0.91.6): tells password managers this
                            // field is the credential's username half.
                            modifier = Modifier.semantics { contentType = ContentType.Username }
                                .fillMaxWidth().bringIntoViewRequester(biv2)
                            .onFocusChanged { if (it.isFocused) bivScope2.launch {
                kotlinx.coroutines.delay(300)
                biv2.bringIntoView()
            } }
                        )
                        val biv3 = remember { BringIntoViewRequester() }
                        val bivScope3 = rememberCoroutineScope()
                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = { Text("Password") },
                            visualTransformation = if (showPassword) androidx.compose.ui.text.input.VisualTransformation.None
                                else PasswordVisualTransformation(),
                            // KeyboardType.Password (0.91.5): without it the
                            // IME echoes the password in its suggestion strip
                            // and learns it — masking the field is not enough.
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                keyboardType = androidx.compose.ui.text.input.KeyboardType.Password,
                            ),
                            trailingIcon = {
                                IconButton(onClick = { showPassword = !showPassword }) {
                                    Icon(
                                        if (showPassword) androidx.compose.material.icons.Icons.Rounded.VisibilityOff
                                        else androidx.compose.material.icons.Icons.Rounded.Visibility,
                                        contentDescription = if (showPassword) "Hide password" else "Show password",
                                    )
                                }
                            },
                            modifier = Modifier.semantics { contentType = ContentType.Password }
                                .fillMaxWidth().bringIntoViewRequester(biv3)
                            .onFocusChanged { if (it.isFocused) bivScope3.launch {
                kotlinx.coroutines.delay(300)
                biv3.bringIntoView()
            } }
                        )
                        if (twoFAToken != null) {
                            val biv4 = remember { BringIntoViewRequester() }
                            val bivScope4 = rememberCoroutineScope()
                            OutlinedTextField(
                                value = twoFACode,
                                onValueChange = { twoFACode = it.filter { ch -> !ch.isWhitespace() } },
                                // Codes are secrets too — same IME treatment, no
                                // suggestion-strip echo (0.91.5).
                                visualTransformation = if (showPassword) androidx.compose.ui.text.input.VisualTransformation.None
                                    else PasswordVisualTransformation(),
                                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                    keyboardType = androidx.compose.ui.text.input.KeyboardType.Password,
                                ),
                                label = { Text(if (twoFACode.length > 6) "Recovery code" else "Authenticator code") },
                                supportingText = {
                                    Text(
                                        if (twoFACode.length > 6) "11-character recovery code"
                                        else "6-digit code from your authenticator app — a recovery code also works",
                                    )
                                },
                                singleLine = true,
                                // No OneTimeCode content type exists in
                                // Compose 1.12.1's autofill API — the 2FA field
                                // relies on KeyboardType.Password (0.91.5) for
                                // the no-echo treatment only.
                                modifier = Modifier.fillMaxWidth().bringIntoViewRequester(biv4)
                                .onFocusChanged { if (it.isFocused) bivScope4.launch {
                kotlinx.coroutines.delay(300)
                biv4.bringIntoView()
            } }
                            )
                            Row(horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
                                TextButton(onClick = {
                                    twoFAToken = null
                                    twoFACode = ""
                                    err = null
                                }) { Text("← back to password") }
                            }
                        }
                        if (wizardStage == null) {
                            val biv5 = remember { BringIntoViewRequester() }
                            val bivScope5 = rememberCoroutineScope()
                            OutlinedTextField(
                                value = accountLabel,
                                onValueChange = { accountLabel = it },
                                label = { Text("Account label") },
                                placeholder = { Text(username.trim().ifBlank { "named from your profile" }) },
                                supportingText = {
                                    Text("How this account is named inside the app. Leave it empty and your profile name is used.")
                                },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().bringIntoViewRequester(biv5)
                                .onFocusChanged { if (it.isFocused) bivScope5.launch {
                    kotlinx.coroutines.delay(300)
                    biv5.bringIntoView()
                } }
                            )
                        }
                        if (err != null) {
                            Text(err!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                        }
                        SquishButton(
                            enabled = !busy && (
                                if (twoFAToken != null) twoFACode.trim().let { it.length == 6 || it.length == 11 }
                                else password.isNotBlank() && username.isNotBlank()
                                ),
                            onClick = {
                                busy = true; err = null
                                scope.launch {
                                    try {
                                        // 1) password sign-in → the one and only
                                        // token. A server with 2FA enabled first
                                        // returns a pre-auth JWT + need2FA; the
                                        // screen flips to a code field and
                                        // finishes the sign-in there.
                                        val auth = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                            val t = twoFAToken
                                            if (t != null) {
                                                val code = twoFACode.trim()
                                                try {
                                                    if (code.length > 6) Api.authorizeByRecoveryCode(u, t, code)
                                                    else Api.authorize2FA(u, t, code)
                                                } catch (e: Throwable) {
                                                    // A pre-auth token is single-use:
                                                    // a wrong code spends it, so the
                                                    // next attempt 401s forever.
                                                    // Re-authenticate for a fresh one.
                                                    val fresh = try {
                                                        Api.authorizeLogin(u, username.trim(), password)
                                                    } catch (renewError: Throwable) {
                                                        twoFAToken = null
                                                        twoFACode = ""
                                                        Log.w("ezbk", "2FA challenge renewal failed", renewError)
                                                        throw TwoFactorRetryException(
                                                            twoFactorRetryMessage(code, e, challengeRenewed = false),
                                                        )
                                                    }
                                                    if (!fresh.optBoolean("need2FA", false)) {
                                                        fresh
                                                    } else {
                                                        twoFAToken = fresh.optString("token", "").trim()
                                                        twoFACode = ""
                                                        throw TwoFactorRetryException(
                                                            twoFactorRetryMessage(code, e, challengeRenewed = true),
                                                        )
                                                    }
                                                }
                                            } else {
                                                Api.authorizeLogin(u, username.trim(), password).also {
                                                    if (it.optBoolean("need2FA", false)) {
                                                        twoFAToken = it.optString("token", "").trim()
                                                        throw Needs2FA()
                                                    }
                                                }
                                            }
                                        }
                                        val signInToken = auth.optString("token", "")
                                        if (signInToken.isBlank()) throw IllegalStateException("Server returned no token.")
                                        // 2) name the account from its own profile
                                        val testApi = Api(u, signInToken)
                                        val prof = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { testApi.userProfile() }
                                        val auto = prof.displayName.ifBlank { prof.username }.trim()
                                        // Empty label: resolve it from the account
                                        // instead of the old hardcoded "Default".
                                        if (auto.isNotBlank() && accountLabel.isBlank()) {
                                            accountLabel = auto
                                        }
                                        // 3) store it — token, URL, label, expiry.
                                        // No mint call: this token covers the API
                                        // and every media endpoint.
                                        val profile = store.addServer(
                                            "",
                                            u,
                                            accountLabel,
                                            signInToken,
                                            // 🔴 Without this the first account on a
                                            // fresh install was saved with no
                                            // username, and every later add of the
                                            // same account created a duplicate —
                                            // this screen is where the first
                                            // account is born.
                                            username = prof.username,
                                        )
                                        if (profile == null) throw IllegalArgumentException("URL and password are required.")
                                        // Hand Settings the profile we just
                                        // fetched; otherwise the first visit
                                        // repeats this exact request.
                                        ProfileCache.seed(signInToken, prof)
                                        busy = false
                                        Log.i("ezbk", "login success")
                                        onSignedIn()
                                    } catch (t: Needs2FA) {
                                        // First step done — the screen has flipped to
                                        // the code field; next tap verifies.
                                        busy = false
                                        err = null
                                    } catch (t: Throwable) {
                                        busy = false
                                        err = failureText(t)
                                        Log.e("ezbk", "login failed", t)
                                        store.token = null
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            if (busy) CircularProgressIndicator(modifier = Modifier.size(18.dp))
                            else Text(if (twoFAToken != null) "Verify" else "Sign in")
                        }
                    }
                }
            }
        }
    }
}

/** Internal flow marker: the first password step succeeded and returned a
 * pre-auth JWT — the screen is now waiting for the 2FA code, not an error. */
private class Needs2FA : RuntimeException("2FA required")
