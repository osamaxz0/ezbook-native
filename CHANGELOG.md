# Changelog

## 2.1.0 (Jan 1 2027)

- Offline saves when the server is unreachable: they are queued, and real 4xx errors still show.
- Offline sync reliability: pending entries stay visible across refresh, retries are safe, no false failures.
- Reorder improvements: drag in both directions, staged display order with a Save/Reset card, discard confirmation.
- Delete undo no longer reverses on refresh.
- Edits made while the server is unreachable are kept.

## 2.0.0 (Jan 1 2027)

Happy New Year! 🎉

Second public release.

**New:**
- Drag to reorder accounts within Assets or Liabilities; saves to the server (`accounts/move.json`) or local ledger and rolls back on failure.

**Fixes:**
- Account, category and tag pickers stay cached offline and resync on startup, reconnect and edits; failed refreshes keep the last good cache.
- Manage asks before discarding unsaved order changes when leaving or switching tabs.
- Quick Add keeps the Transfer swap centred with a smooth reveal, and ellipsizes long account/category names.

**Bugs:**
- Manage category tabs now show the correct lists.
- Restoring a server-only backup no longer stalls on the setup wizard; it goes to sign-in with the server URL prefilled and the reason shown.

- **Easter egg:** 👀

## 1.0.0 (Dec 26 2026)

First public release.

- Native Android client for any **ezBookkeeping 2.x** server over its JSON API,
  or a **serverless local ledger** on the device (no server required).
- Multiple server profiles and accounts, sign-in with password + 2FA and
  recovery codes, two-stage server URL probing (https, LAN http, user-installed
  CAs), biometric app lock with auto-lock, and private amount masking.
- **Overview** with net assets, account strip and recent transactions;
  **Details** with month navigation, search across cached months, type/day
  filters, sorting, transaction photos, tags, location and edit/delete with a
  6-second Undo banner.
- **Quick Add** sheet with expense/income/transfer, calculator input, account
  and category pickers, saved drafts, share-target input and launcher shortcut.
- **Statistics** with expense/income switcher, donut chart, category progress
  rows, and a Range totals page with per-account / per-category breakdowns and
  multi-select drilldown.
- **Manage** categories, tags, accounts, and profile editing with avatar crop.
- **Offline support:** scoped Room mirror for fast/offline browsing, local
  write queue with conflict review (keep yours / use server), and automatic
  reconnect sync with progress indicator.
- **Backup & restore:** encrypted `.ezbk` export/import with preview, warnings
  and rolling safety copy; CSV/TSV import; log/crash-report export.
- **Material 3 Expressive UI:** dynamic colour or nine seed palettes,
  System/Light/Dark appearance, frosted headers, Effects mode (Auto/On/Off),
  reduced-motion and TalkBack-aware motion, tablet rail and adaptive layouts.
- **Privacy:** no telemetry, no Google services, and no update-check network
  call (the About row links to F-Droid or GitHub Releases as appropriate).
- **Build quality:** Kotlin build is warning-clean (`allWarningsAsErrors`),
  Room schema v5 exported and guarded by `LedgerSchemaGuardTest`, and the
  release workflow runs unit tests before `assembleRelease`. Release APKs are
  reproducible (no VCS metadata embedded) and the F-Droid listing metadata is
  shipped under `fastlane/`.

Licensed under Apache-2.0; third-party notices are in
[THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
