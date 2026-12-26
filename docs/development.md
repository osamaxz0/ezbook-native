# Development guide

This is a single-module Android app (Kotlin + Jetpack Compose). Builds use the
pinned Gradle wrapper in the repository.

## Prerequisites

- **JDK 17** (the gradle wrapper and AGP 9.4.1 expect a JDK 17 toolchain; AGP's
  built-in Kotlin targets JVM 17).
- **Android SDK** with:
  - platform **37** (`platforms;android-37.0` / `android-37`),
  - build-tools **37.0.0** (36.0.0 also works),
  - `platform-tools`.
- `local.properties` (gitignored, never commit) with the SDK path:

  ```properties
  sdk.dir=/path/to/android-sdk
  ```

  For a signed release build, add your signing material (or leave it out and
  the release build falls back to debug signing so it stays runnable):

  ```properties
  key.store=/path/to/your-release.keystore
  key.storePassword=<password>
  key.alias=<alias>
  key.keyPassword=<password>
  ```

  The release keystore and passwords must never be committed. For the public
  project release APKs, keep the dedicated keystore backed up and consistent
  across releases (changing the signing key prevents in-place updates).

## Build and test

```bash
./gradlew testDebugUnitTest --no-daemon \
  -Pkotlin.compiler.execution.strategy=in-process

./gradlew assembleRelease --no-daemon \
  -Pkotlin.compiler.execution.strategy=in-process
```

The debug variant is built the same way with `assembleDebug`. The APK lands in
`dist/` at the project root as `ezbooknative-<versionName>-<variant>.apk` (a
`dist*` task runs after every assemble); the copy in `dist/` is the artifact to
verify and ship — do not hunt for it under `app/build/`.

Useful variants while iterating:

```bash
./gradlew assembleRelease --no-daemon -x lintVitalRelease \
  -Pkotlin.compiler.execution.strategy=in-process
```

Run the full build (including lint) once before shipping.

### Verification before shipping

1. `testDebugUnitTest` passes, including `LedgerSchemaGuardTest`.
2. `aapt dump badging dist/ezbooknative-<version>-release.apk | head -1`
   shows the expected `versionCode` / `versionName` / package id.
3. `apksigner verify --print-certs <apk>` shows the expected signer.
4. `git status` is clean of generated output, secrets and `local.properties`.
5. Update `CHANGELOG.md`, `AGENTS.md` (if an invariant/build rule changed),
   and `README.md`'s current-release line in the same change.

APK tool locations are SDK-specific, e.g.
`$ANDROID_SDK/build-tools/37.0.0/aapt` and `.../apksigner`.

## Build performance

The build is CPU-bound. `org.gradle.configuration-cache=true` is enabled in
`gradle.properties`; `--no-daemon` avoids leaving a Gradle daemon resident, at
the cost of JVM startup. Keeping
`-Pkotlin.compiler.execution.strategy=in-process` avoids a separate Kotlin
compiler daemon. `-x lintVitalRelease` roughly halves the iteration build time;
run lint at least once before shipping.

`material-icons-extended` is intentionally **not** a dependency — the handful
of extra glyphs the app needs live in `ui/icons/ExtendedIcons.kt`. Do not add
the whole artifact back; it bloats the dex.

## Source layout

```text
app/src/main/java/io/github/osamaxz0/ezbooknative/
├── core/       money, time, preferences, privacy, motion, shared utilities
├── data/       API client, token/profile storage, repositories, DB, backup
├── share/      Android share target
└── ui/         Compose screens, components, navigation, theme
```

- `Api.call` is blocking and callers run it on `Dispatchers.IO`.
- Keep money as `Long` minor units.
- Parse server IDs as strings before converting to `Long`; JSON IDs can exceed
  the exact range of a floating-point number.
- The ledger mirror is Room-backed; schema export is enabled and the exported
  JSON lives under `app/schemas/`. See [AGENTS.md](../AGENTS.md) for the
  migration rules.

### Transaction photos

Photos follow the upstream lifecycle: compress and upload the image first,
include the returned `pictureId` in the transaction request, and remove an
uploaded image through `remove_unused.json` if it is discarded before saving.

`modify.json` replaces the picture set wholesale, so an edit form must start
from the transaction's current photos and resend the kept IDs — an empty or
absent `pictureIds` clears them. Read them with
`GET /transactions/get.json?id=…&with_pictures=true`; without that flag the
response has no `pictures` key at all.

Displaying a picture URL needs the **account's sign-in token** appended as
`?token=` — since 0.21 that is the only token an account holds (the old type-8
API token is gone). Accounts that have not signed in since upgrading from
0.20.x still carry a type-8 token, which media endpoints reject; those
accounts must sign in once.

## Upstream reference

`docs/api.md` documents the ezBookkeeping JSON API. When checking a route,
request shape or web behaviour, clone the upstream repository shallow outside
this repository:

```bash
git clone --depth 1 --branch v2.2.0 \
  https://github.com/mayswind/ezbookkeeping.git ~/dev/ezbk-v2.2.0
rg -n "pictureIds|uploadTransactionPicture" ~/dev/ezbk-v2.2.0/pkg
```

Do not modify or commit an upstream checkout as part of this repository.

## API smoke test

The smoke script creates and deletes a transaction and needs a web-issued API
token:

```bash
EBK_URL=https://your-server \
EBK_TOKEN='...' \
bash docs/recon/smoke.sh
```

It can leave a soft-deleted record on servers that retain deletion history, so
confirm the result in the web UI when testing against a real ledger. Never
print or commit the token.

## Transport security

The server URL is typed by the user, so it can be a public host behind a real
certificate, a LAN box on plain `http`, or something private behind a
self-signed or private-CA certificate. Two platform defaults would break the
last two cases, and both are opted back in by
`app/src/main/res/xml/network_security_config.xml` (referenced from
`<application android:networkSecurityConfig>`):

- API 24+ stops trusting **user-installed CAs**, so a private certificate fails
  with `SSLHandshakeException` however the device is configured.
- API 28+ blocks **cleartext http** outright.

The exceptions are app-wide rather than per-host because no host can be
enumerated ahead of time. Trusting the `user` store only widens trust to
certificates the device owner installed deliberately — it does not accept
arbitrary certificates. Everything on the network path reads this file:
`HttpURLConnection` in `data/Api.kt` and Coil (ktor3 → OkHttp) for
account/category icons both use the platform default `TrustManager`.

Do not replace this with a permissive `TrustManager` or `HostnameVerifier`;
that would disable verification for every host instead of trusting one
certificate. If a server later needs a pinned private CA, add it under
`res/raw/` and reference it here rather than relaxing the base config.

## Common troubleshooting

### Build fails after changing dependencies

Resolve dependency versions from the configured repositories instead of
guessing. Compose compiler and Kotlin versions must match exactly.

### Schema guard test fails

`LedgerSchemaGuardTest` pins `LedgerDb.SCHEMA_VERSION` and the mirror entity
columns. If you changed an entity, bump the version, add the `Migration`, update
the pinned lists in the test, and commit the exported schema JSON under
`app/schemas/`. See [AGENTS.md](../AGENTS.md).

### The app shows stale accounts or transactions

Repositories and caches are scoped to the active profile and account. Use the
existing invalidation methods after writes; do not add a second ad-hoc cache.
On config edits (categories/tags/accounts), `LedgerBus` revisions clear cached
lists across repository instances.

### API calls fail around midnight

Check both `X-Timezone-Offset` and `X-Timezone-Name`. Transaction `time` is
Unix seconds, while `utcOffset` is stored with the transaction in minutes.

### A write may have timed out

Do not automatically resend a POST. The server may have accepted it even when
the response was lost; inspect the ledger first. Offline writes queue locally
and reconcile against the server copy on reconnect.

### Need to inspect the app on a device

Use `adb logcat` / the in-app Logs screen, or `adb shell am start -n
io.github.osamaxz0.ezbooknative/.MainActivity`. Debug builds sign with the
release key when `local.properties` supplies one, so debug builds can upgrade
release installations in place without losing app data.
