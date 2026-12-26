# ezBookkeeping native — contributor & agent invariants

This file holds the project's engineering invariants, gotchas and build rules.
Keep it lean: write rules, not release history (release notes belong in
`CHANGELOG.md`). Any change that touches app code, build config, a dependency
or a documented invariant updates this file and `CHANGELOG.md` in the same
batch.

## Facts

- **Application id / namespace:** `io.github.osamaxz0.ezbooknative`
- **Current release:** see `README.md` / `CHANGELOG.md` (`versionCode` strictly
  increases with every installable APK). The public repo starts at `1.0.0`.
- **Toolchain:** AGP 9.4.1, Gradle 9.9.4 (wrapper pinned and SHA-256 summed),
  Kotlin 2.4.21, KSP 2.3.14, Room 2.8.5, Compose UI 1.12.1, Material 3
  Expressive `1.5.0-beta01`, Haze 1.7.3.
- **Platform policy:** `compileSdk 37`, `minSdk 26`, `targetSdk 36`. Native
  libs are 16 KB-aligned. Do not raise `targetSdk` casually.
- **Wrapper:** `gradle/wrapper/gradle-wrapper.jar` and
  `gradle-wrapper.properties` are tracked; the 145 MB wrapper zip is
  gitignored and re-downloaded by `gradlew` when needed. Keep Gradle at the
  verified 9.9.4 unless deliberately upgrading (update the wrapper SHA-256).
- **No `material-icons-extended`:** vendor glyphs into `ui/icons/`. Re-adding
  the dependency balloons the dex.
- **Never commit** `local.properties`, keystores, `dist/`, `build/`, or tokens.

## Build & test rules

- Build/test with `--no-daemon` and
  `-Pkotlin.compiler.execution.strategy=in-process` to avoid lingering JVM
  daemons.
- The release workflow runs `testDebugUnitTest` before `assembleRelease`.
  Every release must pass the unit tests (including `LedgerSchemaGuardTest`).
- Every `assemble*` copies the variant APK to
  `dist/ezbooknative-<versionName>-<variant>.apk` via the `dist` task. Never
  look for shipped APKs in `app/build/`; verify the `dist/` copy with
  `aapt dump badging` and `apksigner verify --print-certs` before shipping.
- **Warning-clean build:** `allWarningsAsErrors = true` is set for Kotlin app
  and test compilations. Fix compiler warnings; only unavoidable platform
  deprecations may use a narrow `@Suppress` with a comment explaining why and
  the API-range guard. Current documented suppressions:
  - `TokenStore`: `MasterKey` / `EncryptedSharedPreferences` deprecated as a
    whole, no AndroidX replacement.
  - `NetState`: `getAllNetworks` used once to seed physical networks while a
    VPN is default; callbacks afterwards.
  - `Insets`: `SOFT_INPUT_ADJUST_RESIZE` only pre-R; R+ uses
    `decorFitsSystemWindows=false` + insets.
  - `Debug`: `Thread.id` only pre-33; `threadId()` on 33+.
- Groovy assignments in `app/build.gradle` use `=`. Only AGP's own
  `Configuration.setVisible(boolean)` deprecation remains at configuration
  time.

## Core correctness invariants

1. **Money is integer minor units, never float.** Currency decimal places come
   from `java.util.Currency.getDefaultFractionDigits()`. No currency conversion
   anywhere.
2. **Every date carries a timezone offset.** Send `X-Timezone-Offset` (minutes)
   and `X-Timezone-Name`; store the transaction's own `utcOffset`. Transaction
   `time` is Unix seconds; `utcOffset` is minutes.
3. **Server IDs are strings** before converting to `Long` — JSON ids exceed
   the exact range of a double.
4. **No blind retry on writes.** Without an idempotency key a retried POST
   duplicates a transaction. Offline writes queue in a local DB and reconcile
   against the server copy.
5. **Cancellation is control flow, not an error (0.85.1).** Every loader or
   effect that catches `Throwable` must rethrow `CancellationException` before
   touching UI state; `FriendlyError.of()` is for real failures only.
6. **Nothing blocks during composition.** Repo parsing belongs on
   `Dispatchers.IO`; composition may seed from O(1) in-memory caches and fill in
   afterwards. Do not key an effect on `Tx.hashCode()` (a large data class) —
   use `System.identityHashCode`, wrapped in `remember`.
7. **Never wrap every row of a list in `AnimatedVisibility`** — it destroys
   draw performance. Use one sheet/card-level animation or per-row
   `animateDpAsState` for checkbox slots.
8. **Transaction photos:** upload first, include returned `pictureId`s;
   `modify.json` replaces `pictureIds` wholesale, so edits resend the kept set
   read from `get.json?with_pictures=true`. Display URLs need the account's
   sign-in token in `?token=`. Media endpoints reject type-8 API tokens; those
   accounts must sign in once. The app has only one token per account (type-1
   sign-in token) since 0.21.
9. **Mirror picture URLs are stored without `token=`** (strip and rebuild on
   read with the current sign-in token). Never store tokens or derived tokens
   in the mirror.

## Ledger mirror, migrations & backup (0.99.x+)

- Mirror DB lives in Room (`data/db/LedgerDb.kt`, schema v5). **Everything is
  keyed by `scope`** (`profileId:accountId`), children carry `(scope, txId)`.
  Never read a child without the scope; never `@Relation` month children (a
  relation joins on one parent column and leaks other scopes).
- **Schema export is on.** Schema JSON is committed at
  `app/schemas/io.github.osamaxz0.ezbooknative.data.db.LedgerDb/<version>.json`.
  `LedgerSchemaGuardTest` pins `SCHEMA_VERSION` and entity columns. Every
  version bump requires: a `Migration` from the previous version, updating
  the pinned lists in the test, and committing the new exported JSON.
- `LedgerDb` uses `fallbackToDestructiveMigrationFrom(true, 1, 2, 3, 4)` —
  only cache-only v1–v4 may drop. **From v5 a missing `Migration` throws at
  open with the file intact** (local ledgers must never be wiped). Future DB
  bumps MUST add a `Migration`, never a destructive fallback.
- `month_at_<ym>` and `accounts_at` are freshness stamps (60 s). A single-row
  write (`putTx`) leaves the month stamp alone. `invalidateMonth` drops the
  memory cache and stamp without deleting the stored month.
- Ordering is `time DESC, timeSequenceId DESC, id DESC` everywhere.
- Server write responses are flat (ids only). `putServerTx` must refetch via
  `get.json` when the parse is incomplete and write nothing if it stays
  incomplete. Never adjust balances by hand — refetch the account list; the
  server owns balance arithmetic. `putServerTx` is for the server path;
  local ledgers recompute locally with `LedgerRepo.recomputeBalancesPure`.
- Startup sync runs once after Home's first load: stale cached months (60 s
  stamps) and accounts, sequentially, with the `StaleChip` showing sync
  progress. A tap on the already-active server card/account row must not
  trigger a connection reset.
- **Offline write queue:** user writes live in `ledger-queue.db` (own Room DB;
  never destructive-migrate it). Temp creates use negative ids (`-opId`) with
  `file://` local pictures; edits/deletes of pending creates fold/drop. Create
  retries resend the same `clientSessionId`. Update/delete compare the server
  row against the queued base — changed ⇒ CONFLICT + review sheet, never
  silent overwrite. Conflict "Yours" reads the queued `payloadJson`, never the
  mirror row. Account edits queue as `ACCOUNT_MODIFY`, fold per account, and
  push before transaction ops. QuickAdd seeds accounts/categories synchronously
  from cached lists (`cachedAccounts()`, `cachedCategories(type)`) and a type
  switch clears the old category list before fetching.
- **Deferred delete / undo (0.106.0):** `LedgerRepo.deleteTransaction`
  soft-deletes the mirror row, then commits the real delete after
  `DELETE_UNDO_WINDOW_MS` (6 s) on an IO scope. `undoDelete(txId)` cancels and
  restores the snapshot; delete banners carry `NoticeInfo.undoTxId` +
  `durationMs`. Delete screens must not force-refetch the month immediately
  (it would resurrect the row); the commit bumps `LedgerBus`.
- **User media never lives in `cacheDir`** — `filesDir/pending-queue/`,
  `filesDir/avatar-local/`; paths are persisted in mirror rows and the queue
  DB. Moving them requires a path rewrite (`StorageMigration`; remember
  org.json stores `/` as `\/`). Server avatars stay in `cacheDir/avatar`.
  Clear-cache wipes only disposable cache, never local ledgers or user media.
- **Backup/restore (`.ezbk`):** `data/backup/` (`BackupCrypto` chunked
  AES-256-GCM + PBKDF2 600k, `BackupModel` own mapping, `BackupArchive` zip +
  validation). No balances and no secrets in backups. Export only prefs on
  `BackupRules.PREF_SPEC` whitelist — never tokens, auto-lock, saved-profile
  tokens, or the active connection. Restore validates + stages, swaps the ledger
  in ONE Room transaction, recomputes balances, deletes replaced photo files
  only after commit and only inside `pendingPhotoDir`. Restored servers come
  back signed out; tokenless shells stay as "Needs sign in". Previews compare
  backup vs current ledger age/count, warn on older backups, and make a
  rolling safety copy before replacing. `allowBackup=false` (manual `.ezbk`
  is the supported path). Any new ledger column must extend `BackupModel` and
  the engine mapping in the same change.
- Local scopes use `local:<ledgerId>` and seed upstream default categories via
  `PresetCategories.metaPairs()` into mirror meta `cats_manage_<serverType>` +
  flattened `cats_<txType>`. Clear-cache is scope-aware.

## Auth & profiles

- One token per account: the type-1 sign-in token (API + media). Type-8 tokens
  from pre-0.21 accounts authenticate API calls but are refused by media;
  `Tokens.tokenType()` reads the JWT `type` claim, and those accounts must sign
  in once. Server 2.2.0+ issues opaque `ebk-…` tokens (not JWTs) — never rely
  on JWT claims for expiry; `TokenRefresh` treats a null expiry as "refresh on
  this start" and lets the server throttle. Failed refresh never signs out;
  only a real 401 does.
- Login is two-stage: URL probe (`GET /api/v1/systems/version.json`,
  `errorCode 202012` proves the host), then credentials. 2FA recovery codes are
  single-use; on retry request a fresh challenge and explain a rejected TOTP
  may have expired or been used.
- Account label: empty label resolves via `defaultAccountLabel` → JWT
  username else "Account N"; never hardcode "Default". `ensureProfiles()`
  reconciles the active token on every start. Duplicate sign-in merges through
  `mergeSignedInAccount` and must refresh the stored token.
- **Secret fields** set `KeyboardType.Password`, show/hide eye trailing icon,
  and autofill semantics (`Username`/`Password`/`NewPassword`). Masking alone
  does not stop the IME from learning secrets.

## UI, motion & accessibility

- **Motion gate:** `rememberMotionAllowed()` in `core/ReduceMotion.kt`
  (`EffectsMode.enabled && !rememberReduceMotion() && !rememberTalkBackEnabled()`)
  is the only motion gate. `MotionScheme` is a spec, never a gate. Gate off =
  appearance surfaces cross-fade 200 ms, layout collapses swap instantly, no
  slide/scale/expand/animateContentSize/lerped scheme/sliding pill/squish/spin.
  Every new animation site calls `rememberMotionAllowed()` itself.
- Motion/effects prefs live in Settings (Effects mode: Auto/On/Off, persisted
  via `EffectsMode`; Auto drops effects in battery saver). Reduced-motion and
  TalkBack always force the instant/cross-fade path.
- **Press squish (0.100.10):** `SquishButton`/`pressSquish` is the only
  press-scale path (`graphicsLayer` only; bounds unchanged; gated; never on
  list rows).
- **Overlays:** every in-composition overlay panel carries
  `panelAccessibility(title, rememberPanelFocus(visible))` and focus/traversal
  semantics. Bottom-anchored sheets/dialogs clear both nav bar and IME with
  `navAndImePadding()`, never bottom-only `imePadding()` (landscape IME or
  3-button bar docks to a side). Compose `Dialog`s call `DialogImeResize()`
  (own window, doesn't inherit activity `adjustResize`), cap card height and
  scroll the middle. Never replace stock M3 menus/dialogs; popovers use
  `AnchoredDialog`/`anchoredGrowEnter` with `anchorBoundsInScreen`.
- **Short windows (< `SHORT_WINDOW_HEIGHT_DP` = 480 dp):** never auto-focus a
  text field that raises the IME over a just-opened panel; compact fixed
  vertical costs; cap bottom cards with `heightIn(max = …)` + `verticalScroll`.
- **Accessibility labels** belong on the clickable node (IconButton modifier,
  tap-catcher Box, merged row), not only on a child icon/text. Read-only fields
  behind tap catchers clear semantics so they don't double-speak. List rows in
  Stats use `indication = null` where focus tint is unwanted.
- **Odometer (`RollingAmount`):** rolls only when `AmountMotion.expectChange()`
  ran since that key's last value (fetch paths and write paths call it; any
  new write path must too). Natural digit widths, right-to-left position
  matching, no fixed slots or `tnum`. Privacy toggle rolls to polygon masks
  (`MaskGlyph`) in composable amount surfaces; never render amounts via
  `Money.format()` where a composable mask is expected. `AmountText` elsewhere
  swaps instantly.
- **Photos / viewer:** one `awaitEachGesture` handler owns the gesture stream
  (no stacked `pointerInput`/`detectTapGestures`). Tap toggles chrome only
  (dismiss = drag-down, back, Close); stills never auto-hide chrome. Viewer is
  hosted above the Scaffold from AppRoot (`LocalPhotoPresenter`) in its own
  Dialog; host window insets controller + back dispatcher come from the host
  view. Flight/chrome/back follow the ported opencode-mobile MIT implementation
  (see `THIRD_PARTY_NOTICES.md`); zoom/paging live in `ui/media/`.
- **UI copy/state:** loading effects settle only the fields they own into
  baselines (e.g. QuickAdd `baseline.copy(...)`) so typed text is never
  swallowed into a full snapshot and Discard still confirms.
- **Add sheet:** `QuickAddSectionGap` (18 dp) / `QuickAddGap` (8 dp) tokens for
  vertical gaps; destination field laid out at final width inside clipped
  reveal slot; type picker uses `EzSegmentedTabs`; calculator
  (`AmountCalculatorDialog`) writes only the evaluated number, never the
  expression (`core/CalcEval.kt`).
- **Rotation/rail:** `applyRotationPolicy()` pins portrait only when
  smallest-width < 600 dp, not multi-window, and not a landscape-shaped display
  with auto-rotate off (`core/Rotation.kt`, unit-tested). Tablet rail is
  enforced only in landscape-shaped ≥ 600 dp windows (`useNavRail`), as a
  Scaffold sibling, never wrapping the Scaffold. Never fix orientation/bench
  size through `wm size`.
- **Credits & links:** every external link in Credits (and the photo viewer
  notice) opens a confirmation naming the destination URL before `openUrl`;
  inline links use `LinkAnnotation.Clickable`, not `LinkAnnotation.Url`.
- **Update story:** Settings version row opens About; F-Droid-family installer
  ⇒ link to F-Droid, otherwise GitHub Releases. No network update check ever.
- **Material shapes masks** are polygons/bullets only; never render via glyph
  strings.

## F-Droid & reproducible builds

- **Listing metadata lives in `fastlane/metadata/android/en-US/`** (title,
  short/full description, 512px `images/icon.png`, `images/phoneScreenshots/`,
  `changelogs/<versionCode>.txt`). Keep screenshots in sync with the site.
- **Release builds are reproducible:** the `release` build type sets
  `vcsInfo { include = false }` so no `META-INF/version-control-info.textproto`
  is embedded (it would contain the builder's commit/tag state). Never remove
  that block. A rebuild from the release tag must match the shipped APK after
  copying signatures (`apksigcopier compare`), not necessarily in raw SHA-256.
- Build releases with JDK 17 (the app targets Java 17); F-Droid's metadata
  installs `platforms;android-37.0` and `build-tools;37.0.0` in `prebuild`.
- F-Droid metadata (`metadata/io.github.osamaxz0.ezbooknative.yml` in
  fdroiddata) pins `Binaries` to the GitHub release APK and
  `AllowedAPKSigningKeys` to the release certificate SHA-256. When the signing
  key changes, update that fingerprint too.

## Versioning & workflow

- Scheme `MAJOR.MINOR.PATCH` (`1.x` for the public line); `versionCode` strictly
  increases for every installable APK. `versionName`/`versionCode` live in `app/build.gradle`
  (source of truth); keep `README.md`'s current-release line and
  `CHANGELOG.md` in the same batch as every shipped version.
- One item per version; cosmetic-only items fold into the next real batch.
- `CHANGELOG.md` is mandatory for every version and must be updated in the
  same batch as the code, before the commit that ships it.
- Before publishing: build, run unit tests (`testDebugUnitTest`), verify the
  `dist/` APK's badging and signature, and ensure no secrets/generated files
  are staged.
