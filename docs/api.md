# ezBookkeeping API contract

**Reference server:** **ezBookkeeping 2.2.0** (upstream tag `v2.2.0`, source at https://github.com/mayswind/ezbookkeeping). These notes were originally written against `v2.0.1`/`v2.0.2` (commit `323cf0c`) and reconciled against 2.2.0; **re-check any route you touch against the v2.2.0 source before relying on it.**
**Source reviewed:** clone the reference source shallow, outside this repository: `git clone --depth 1 --branch v2.2.0 https://github.com/mayswind/ezbookkeeping.git ~/dev/ezbk-v2.2.0`.
**Companion:** this repository (`osamaxz0/ezbook-native`). Auth uses **web-issued API tokens** (the in-app mint route is effectively blocked by 2FA — see Auth).

Language is **English only** and the ledger is **EGP (2 decimals)**; this doc assumes both. `Money` scale comes from `java.util.Currency.getDefaultFractionDigits()` (EGP → 2), because the backend carries the currency as an ISO-4217 code only and has no `decimalPlace` field anywhere.

---

## Top-level

- Base path: `/api/v1/...` (every route below is under `/api/v1/` unless noted). Unversioned: `/api/authorize.json`, `/api/2fa/*`, `/api/register.json`, `/api/logout.json`, `/healthz.json` → `{"result":{"status":"ok","version":"2.0.1","commit":"323cf0c"},"success":true}`.
- Default health/version: `GET /api/v1/systems/version.json` (requires token).
- Transport: HTTPS, JSON, `Content-Type: application/json` on POST.
- Envelope (every route):
  - Success: `{"success": true, "result": <payload>}`.
  - Error: `{"success": false, "errorCode": <int>, "errorMessage": <str>, "path": <str>, "context": <obj?>}`. `context` only for some failures.
  - HTTP status carries the failure class (401 unauth, 400 invalid input, etc.).
- Errors to expect at minimum: empty token (401-ish, code 202012 `"token is empty"`), bad input (code 100003-ish, see `errs.ErrIncompleteOrIncorrectSubmission`), not found, not allowed, token requires 2FA.
- CORS / framing unknown; all calls from the phone go through the public URL with `Authorization: Bearer <token>`.

---

## Headers the client must send

| Header | Value | When |
|---|---|---|
| `Authorization` | `Bearer <token>` | Every `/api/v1/*` request. (Header token only — no query/cookie for API paths.) |
| `Content-Type: application/json` | — | All POSTs with a JSON body. |
| `X-Timezone-Offset` | minutes (e.g. `+120`) | Required by transaction/account balance endpoints; required for month boundaries and "created at" rules. Append `X-Timezone-Name` too when the name is trustworthy (`time.LoadLocation`), falling back to the fixed offset. |
| `X-Timezone-Name` | IANA name (e.g. `Africa/Cairo`) | Optional but preferred; server tries name first, then fixed offset. |
| `X-Client-Session-Id` | n/a | Supply inside the JSON body as `clientSessionId` (see idempotency). |

Timezone quirk: `Transaction.UtcOffset` is the offset **stored on the transaction** in minutes (`int16`, range −720…+840). Sending a transaction near midnight in EET (UTC+2) needs `utcOffset: 120` and an epoch `time` in UTC seconds — **verify a 23:55 Cairo transaction lands on the right day** in the smoke test. `time` is **unix seconds**, never ms.

---

## Auth and tokens

### Login (cookie/2FA flow)

`POST /api/authorize.json` body: `{"loginName": "...", "password": "..."}` (`loginName` is username or email, six..128 chars). Returns a session token (cookie) whose type may be `REQUIRE_2FA` (claim type ~7-ish); in that state `/api/v1/*` rejects with "token requires 2fa" until you complete:

`POST /api/2fa/authorize.json` (POST) with the passcode + the temporary token, body shape from `UserTwoFactorAuthorizeResponse`. Endpoint exists (returns `bindApiWithTokenUpdate`), so base the request on the web client's actual payload (`{"passcode": "..."}` is the best guess — confirm when capturing).

There is also `POST /api/2fa/recovery.json` (recovery code).

**Status (2026-10-27):** `enable_api_token` was `false` in the container's default config, which is why no `Settings → Tokens` page existed. It is now **enabled and persisted** (`/srv/docker/ezBookkeeping/conf/ezbookkeeping.ini` bind-mounted + `enable_api_token = true`), so the API tokens page is available under `Settings → API Tokens` after signing in. `api_token_allowed_remote_ips` is blank (all IPs), which is what the phone path needs.

**Recommendation for the Android app:** still skip the whole password+TOTP dance at runtime. Create **one** long-lived token from the now-unlocked `Settings → API Tokens` page (expiresInSeconds 0) and paste it into the app. The mint route exists if slice 03 ever needs it, but it requires the password (and 2FA to still be satisfied), so paste-once wins for both UX and security. The app's only auth requirement then is holding + refreshing a token. This also explains why the plan's in-app "mint token" screen changes to "paste token" — 2FA makes in-app minting painful and unnecessary. Token generation needs the current password (`password` field, optional but for non-default sessions required), so an automated re-mint without 2FA consent is not supported anyway.

### API tokens on `/api/v1/tokens/*`

- `GET /api/v1/tokens/list.json` → `TokenInfoResponseSlice`: `{tokenId, tokenType, userAgent, lastSeen, isCurrent}`.
- `POST /api/v1/tokens/generate/api.json` body: `{"expiresInSeconds": N, "password": "..."}`. Returns `{"token", "apiBaseUrl"}`.
  - `expiresInSeconds`: 0 means **no expiry** (confirmed not dead). Range 0..2^32. Our choice: `0` for a kiosk-style device, or 2^31 minus a few days — pick `0`, since revoke is one API call away. Concurrent mint allows multiple tokens, so a lost phone can be revoked from the web UI without breaking the desktop.
- `POST /api/v1/tokens/generate/mcp.json` → MCP URL (irrelevant for the app).
- `POST /api/v1/tokens/revoke.json` body: `{"tokenId": "..."}` (revoking requires a token of a permitted type; revoking the current token terminates the session).
- `POST /api/v1/tokens/revoke_all.json`.
- `POST /api/v1/tokens/refresh.json` → `TokenRefreshResponse` (`newToken`, `oldTokenId`, `user`, `applicationCloudSettings`, `notificationContent`). Use on 401 before falling back to sign-in.

Transport for API calls: `Authorization: Bearer <token>` **only**. Query (`?token=…`) and cookie are accepted by middleware for other paths but API routes (`/api/v1/*`) pin to the header.

### Logout

`GET /api/logout.json` revokes the current token.

---

## Money (integers, never floats)

- `Transaction.Amount`, `SourceAmount`, `DestinationAmount`, `Account.Balance`, `RelatedAccountAmount` are all `int64` in **minor units**.
- Range: ±999,999,999,999,999 (14-ish digits). Fits `Long` comfortably.
- Transfer dual amounts: `SourceAmount` (out) and `DestinationAmount` (`*int64`, nil-able on non-transfers) for the incoming side. Same-currency transfers must have equal magnitudes (`205004` otherwise — enforced in `pkg/services/transactions.go` only when `sourceAccount.Currency == destinationAccount.Currency`); across currencies unequal amounts are accepted. The app groups by currency and never converts (no exchange-rate calls).
- `Balance` on `AccountInfoResponse` comes back as a **string** (`"1234"`), even in JSON (`json:"balance"` is string). Parse with `Long.parseLong`, never `toDouble()` first. Similar for `creditCardLimit`, `accountOpeningBalance`, `totalAmount` in statistics.
- Negative = expense-ish? Transaction type tells intent; amount itself is positive and `type` indicates flow. Specifically:
  - `Type` ∈ {1 `MODIFY_BALANCE`, 2 `INCOME`, 3 `EXPENSE`, 4 `TRANSFER`} (API types; there is no API type 5).
  - Transfer is stored as two DB rows: `TRANSFER_OUT` (DB type 4, source account) and `TRANSFER_IN` (DB type 5, destination account). The API never surfaces type 5: unfiltered listings return only the OUT row, and get/account-filtered listings/reconciliation substitute the OUT partner for an IN row — both DB types map to API `type: 4` (`TransactionDbType.ToTransactionType`). There is no creatable "debt transfer" type: `add`/`modify` with `type: 5` → `400 205002 transaction type is invalid` (verified on the demo account Dec 15 2026, all payload shapes). The app does not special-case 5. DB type-5 rows are the in-halves of ordinary transfers already shown as such. (`ACCOUNT_CATEGORY_DEBT = 5` is an *account* category, unrelated.) The API creates a transfer via `sourceAccountId` + `destinationAccountId`; same-currency amounts must be equal (`205004` otherwise) and the category must be a transfer category (`206002` otherwise).
- `HideAmount` exists on transactions for privacy; don't render the figure when true.
- `Comment` (note) capped 255 chars.

**No server-side splits.** A transaction has one `categoryId`. There is no `items[]` / line-item shape. So slice 03's F9 ("Splits") is **not achievable against this backend** — remove it from the backlog; if split-like behaviour is wanted, it has to be approximated as multiple child transactions at the client. Record this correction in the slice docs when re-reading them.

---

## Time

- `TransactionTime` / `sourceTransaction.Time` is unix seconds (`int64`).
- `UtcOffset` is the client offset in minutes at creation (int16, −720…+840). Server uses it for "can edit this time?" checks and date bucketing.
- Two transaction creation views: `time` + `utcOffset` (timezone travels **with** the row). The list-by-month endpoint takes `year` + `month` (1..12) — these are interpreted server-side with the client timezone header; send `X-Timezone-Offset`/`Name` or Jan 15 in Cairo shows up in the wrong month.
- Headers above are mandatory for correct date bucketing. `TimezoneUtcOffset` is also stored on the row (`TimezoneUtcOffset int16` field), separate from the `Time`.
- Year boundaries, "last 30 days", recurring cron all live in server time; the phone's job is to always send offset/name.

---

## Transfers and the "counts as income/expense" rule

- Treat a transaction with `type == 4 TRANSFER` as **neither income nor expense** — exclude from Home totals.
- Transfer row visibly distinct (`⇄`), and shows `sourceAccount` + `destinationAccount` + both amounts.
- The statistic handler itself aggregates transfer_out/transfer_in separately (`RelatedAccountId`, `RelatedAccountType`), so an aggregate query returns transfer buckets we ignore for sums.
- Hidden accounts: `Account.Hidden` flag; account list supports `?visibleOnly=true`. Transactions of hidden accounts still **appear** in lists (the list endpoint does not drop them; it drops only missing accounts). The web's visibility rule for transactions of hidden accounts should be checked during smoke testing — by default the home totals should include them to match the web unless the web filter says otherwise (the slice-02 DoD calls this out explicitly). Our plan: include them to match "all transactions", like the backend.

---

## Accounts

`GET /api/v1/accounts/list.json?visibleOnly=<bool>`

Response: `AccountInfoResponse[]` (top-level accounts, sorted; children under `subAccounts` sorted):

```
{"id:string","name","parentId:string","category":AccountCategory,"type":AccountType,
 "icon":string,"iconType","color","currency","balance":string,"lastReconciledTime?","comment",
 "creditCardStatementDate?","creditCardLimit?","displayOrder","isAsset","isLiability",
 "hidden","subAccounts":[...]}
```

Account categories are 1..9 (cash, checking, credit card, virtual, debt, receivables, investment, savings, CD) split into asset/liability. Type: 1 single, 2 multi-sub.

CRUD (F5/F6 era, not slice 01/02): `/accounts/{get,add,modify,hide,move,delete}.json`, `/accounts/sub_account/delete.json`, `/accounts/update/last_reconciled_time.json`. Balance is entered as string (minor units). Multi-sub accounts use `subAccounts` arrays.

For slice 01/02 we only read; balance display via `Money.fromMinorString`.

---

## Transaction categories

`GET /api/v1/transaction/categories/list.json?type=&parent_id=<id|-1>` — `parent_id=-1` means top-level only (the slice-01 picker needs `parent_id` to walk the tree; query once with `-1` for roots then per parent). Type is 1 income / 2 expense / 3 transfer.

`TransactionCategoryInfoResponse`:

```
{id:string, name, parentId:string, type, displayOrder, icon:string, iconType, color, hidden, comment, createdTime, updatedTime, deletedTime?}
```

CRUD routes: `get/add/add_batch/modify/hide/move/delete`. Modify body includes `hidden` bool. Delete may fail when transactions reference the category (surface server message in app).

---

## Tags and tag groups

- Tag groups: `GET /api/v1/transaction/tags/groups/list.json` → group `{id, name, displayOrder}`;
  CRUD `get/add/modify/move/delete`.
- Tags: `GET /api/v1/transaction/tags/list.json?tagGroupId=…` → `{id, name, groupId:string, displayOrder, hidden}`; CRUD including `hide`, `move`, batch.
- Max 10 tags per transaction (`MaximumTagsCountOfTransaction`).
- Tag filter syntax on list requests:
  - `tag_filter = ""` or `"none"` → no filter.
  - Otherwise `"<type>:<comma-ids>"` repeated and joined with `;`.
  - Type: `0` has-any, `1` has-all, `2` not-has-any, `3` not-has-all. Example: `"1:1,2;2:3"` = has-all of (1,2) AND not-has-any of (3).

---

## Transactions

### Types

`type` ∈ {1 modify-balance, 2 income, 3 expense, 4 transfer}. API body always uses these; DB also separates transfers into out/in (DB type 5 = transfer-in, never sent by the API — see Money above).

### Create (POST `/api/v1/transactions/add.json`)

Body (`TransactionCreateRequest`):

```
{"type": int,
 "categoryId": "str",
 "time": seconds,
 "utcOffset": minutes,
 "sourceAccountId": "str",
 "destinationAccountId": "str" (transfer only),
 "sourceAmount": int64,
 "destinationAmount": int64 (transfer; null/non-transfer),
 "hideAmount": bool,
 "tagIds": ["str"],
 "pictureIds": ["str"],
 "comment": "str <=255",
 "geoLocation": {"latitude": float64, "longitude": float64} (optional),
 "clientSessionId": "str" (for dedup)}
```

Rules: type 1 MODIFY_BALANCE cannot set category. Non-transfer cannot set destination account/amount. Transfer must source≠dest. Amount validation is server-side. Tags ≤ 10, pictures ≤ 10.

Response: `TransactionInfoResponse` (below). The result's id is the server id — **the app never invents transaction ids.**

### Idempotency (important)

If `EnableDuplicateSubmissionsCheck` is on and `clientSessionId` is provided, the server memoizes the created transaction id and replays it on an identical re-send (`remark` in the duplicate-checker). There is no client-side UUID accepted — the session id is just a string we send, so generate a per-save UUID locally and reuse it on retry. However: if the request goes out, the network drops, and we *don't* receive a response, we can't tell whether it landed. Treat unknown outcome as "check the ledger" state (toast + banner), **never auto-resend a write without a fingerprint check** — this matches the plan's offline-queue stance. `save` double-tapping without a clientSessionId risks a duplicate row (unless EnableDuplicateSubmissionsCheck is currently on; report it after recon via the live smoke test).

### Modify (POST `/api/v1/transactions/modify.json`)

`TransactionModifyRequest` — same fields as create plus `id`. No `clientSessionId` (modifies don't dedup). Optimistic-concurrency: no `updatedUnixTime` check; send the full body. Edit (F1) must not reuse create's "keep category after save" reset — confirmed invariant in the slice plan.

### Delete (POST `/api/v1/transactions/delete.json`)

Body uses the transaction id. Returns success result. Used by slice 02 (confirm dialog, optimistic removal, restore-on-fail).

### Batch

`add_batch`, `batch_delete`, `batch_update/{category,account}`, `batch_update/tag/{add,remove,clear}`, `move/all`. Note `batch_update/account` takes destination account for mass moves. Columns used for re-categorizing in bulk (F6) — lower priority.

### Read

Three listing flavours (all take `type`, `category_ids`, `account_ids`, `tag_filter`, `amount_filter`, `keyword`, `match_mode` (0 partial, 1 exact), `must_have_pictures`):

1. **`GET /transactions/list.json`** — paged by max-time sequence id.
   - Query: `max_time` (sequence id cursor), `min_time`, `page`, `count` (1..50, required), `with_count`, `with_pictures`, `trim_account`, `trim_category`, `trim_tag`.
   - Returns `TransactionInfoPageWrapperResponse`: `{"items": TransactionInfoResponse[], "nextTimeSequenceId": "str"? (cursor), "totalCount"?}`. `tags`/`pictures` populated when `with_pictures` true; accounts/categories trimmed with the trim flags.
   - `count=50` and page with `maxTime` until items exhausted; `nextTimeSequenceId` is the next cursor. Note: `MaxTime` is the **sequence id** (`TransactionTime` value used as cursor), not a Unix time — walk until items < requested count.
2. **`GET /transactions/list/by_month.json`** — `?year=&month=` plus the filters above. Returns `TransactionInfoPageWrapperResponse2`: `{"items": [...], "totalCount": int64}`. No paging; the whole month.
3. **`GET /transactions/list/all.json`** — `start_time`, `end_time` (required? both min 0) + filters; also `with_pictures`, `trim_account/category/tag`. Returns the full range. Used for all-time search (F10).

Plus:
- `GET /transactions/count.json` — total count (same filters, plus max/min_time). `total_count` returned.
- `GET /transactions/get.json?id=` — one transaction. **Takes `with_pictures=true` too**: without it the response has no `pictures` key at all (verified live, `null` vs a populated array). Use it before any edit, since `modify.json` replaces the whole picture set.
- `GET /transactions/reconciliation_statements.json?account_id=&start_time=&end_time=`
- `GET /transactions/unreconciled_transaction_counts.json`
- `GET /transactions/statistics.json?start_time=&end_time=&tag_filter=&keyword=&match_mode=&use_transaction_timezone=` → `TransactionStatisticResponse`: `{startTime, endTime, items:[{categoryId:string, accountId:string, totalAmount:string, relatedAccountId?, relatedAccountType?}]}`. Total as string. This is the cleanest per-account-per-category monthly rollup — use it for Home totals instead of summing by hand if it matches the web's view; recommend recomputing to be safe per slice-02 DoD (the two must agree).
- `GET /transactions/statistics/trends.json` — `YearMonthRangeRequest` shape; needs verification at runtime for shape (year start, month count, etc.). Good source for charts (F3).
- `GET /transactions/statistics/asset_trends.json` — start/end.
- `GET /transactions/amounts.json?query=&exclude_account_ids=&exclude_category_ids=&tag_filter=&use_transaction_timezone=` and `/transactions/amounts/daily.json?start_time=&end_time=` — for sparklines.

### `TransactionInfoResponse` shape

```
{"id":"str","timeSequenceId":"str","type":int,
 "categoryId":"str","category":{...}? (omit when trimmed),
 "time": seconds,
 "utcOffset": int (minutes),
 "sourceAccountId":"str","sourceAccount":{...}?,
 "destinationAccountId":"str?","destinationAccount":{...}?,
 "sourceAmount": int64,
 "destinationAmount": int64?,
 "hideAmount": bool,
 "tagIds":["str"],
 "tags":[{"id","name","groupId","displayOrder","hidden"}] (omit trimmed),
 "pictures":[{"pictureId":"str","originalUrl"}],
 "comment":"str",
 "geoLocation":{"latitude","longitude"}?,
 "editable": bool
}
```

Notes: ids are strings even though they're int64s internally (`json:"id,string"`). `category`/`sourceAccount`/etc. included unless `trim_*`. Tags come back as resolved objects with `tags`, but `tagIds` is always present. `editable` reflects whether the client is allowed to edit this transaction's time — the web uses it to gate modify; the app should too (hide/disable edit when false).
**Currencies (verified against v2.2.0 `pkg/models/transaction.go`/`account.go`):** `TransactionInfoResponse` has **no** top-level currency fields (no `sourceCurrencyCode` etc.). Per-side codes exist only on the nested account objects — `sourceAccount.currency` / `destinationAccount.currency` (`AccountInfoResponse.currency`, always present when the account object is). The app fetches untrimmed (`trim_account=false`, `get.json` untrimmed), so both are available; it parses them into `Tx.sourceCurrency`/`destinationCurrency` (mirror DB v4), falling back to an account-id join, then the ledger code.

### Envelope entries

`TransactionCountRequest`/list also take `amount_filter` of form `gt:1234`, `lt:1234`, `eq:…`, `ne:…`, `bt:min:max`, `nb:min:max` on minor units; `keyword` + `match_mode` (0 partial, 1 exact). All combinable.

### Transaction reference data

- Currency: on `sourceAccount.currency` / account list.
- Pictures: `POST /api/v1/transaction/pictures/upload.json` multipart, field name `picture` (single file; 10 MB, jpg/jpeg/png/gif/webp), optional `clientSessionId`. Returns `{pictureId, originalUrl}`. Images are referenced by id in create/modify (`pictureIds`). Also `/remove_unused.json` with `{id}` for uploads that have not yet been attached to a transaction.
  - **`modify.json` replaces the picture set wholesale** — an omitted or empty `pictureIds` clears every photo on the transaction. Read the current set with `get.json?id=…&with_pictures=true` (or `by_month.json?with_pictures=true`) and resend the kept IDs.
- **Rendering needs the account's sign-in token:** `originalUrl?token=<sign-in token>`
  returns 200. Since 0.21 the account stores exactly one token (the type-1
  sign-in token from `POST /api/authorize.json`), so there is no longer a
  type-8 vs type-1 distinction on the client. Accounts that have not signed in
  since upgrading from 0.20.x still carry a type-8 token, which media endpoints
  reject — those accounts must sign in once.
  - `/remove_unused.json` answers `211001 transaction picture not found` once the owning transaction is gone — deleting a transaction already drops its pictures.

### Accounts get, modify, hide, move, delete

See routes. Important: ` GET /accounts/get.json?id=` and modify payload includes `hidden` + `subAccounts` (full tree rewrite — careful on modify).

---

## Insights, templates, custom icons (slice 03)

- `GET /transactions/templates/list.json?templateType=` (1 normal, 2 recurring). Templates mirror the transaction but add cron fields: `scheduledFrequency`/`frequencyType`/start/end/timezone. CRUD routes exist. For F4, start with templates (manual one-tap); recurring is a settings surface.
- `GET /insights/explorers/list.json` + CRUD — saved queries. Low priority.
- Custom icons: upload/move/delete if `EnableUserCustomIcon`.
- Exchange rates: `GET /exchange_rates/latest.json`, user-custom update/delete — **out of scope** (single currency).

## User profile & data

- `GET /api/v1/users/profile/get.json` → `{defaultAccountId, defaultCurrency, currencyDisplayType, ...}`. Default account/currency used at sign-in for the quick-add defaults.
- `POST /api/v1/users/profile/update.json` — **sign-in (type-1) token only.** Sends only the fields being changed (`email` / `nickname` / `password` + `oldPassword` / `defaultCurrency` / …); an empty field means "no change". Response: `result.user` (nested) plus `result.newToken`, which is issued **only when the password changed** — and that revokes the old tokens. No password change ⇒ no `newToken`, keep using the current one.
  - There is **no standalone password-change endpoint**; it is a field pair on this route.
- `POST /api/v1/users/avatar/update.json` — sign-in token only, `multipart/form-data`, field name **`avatar`**. The response `result` is **flat**, not nested under `user`: `result.avatar` becomes the new absolute URL (`https://<server>/avatar/<uid>.<ext>`) and `avatarProvider` becomes `internal`.
- `POST /api/v1/users/avatar/remove.json` — sign-in token only → `result.avatar` = `""`. `avatarProvider` may stay `internal` with an empty URL, which means "fall back to initials".
- Reading an avatar is the one GET that carries its token in the **query string**: `<avatar-url>?token=<sign-in token>` → 200 image. No token → 400; a type-8 API token → 401 (only relevant to the pre-0.21 dual-token model — the app has held a single type-1 token per account since 0.21).
- Data stats / export CSV / TSV: `GET /api/v1/data/statistics.json`, exports.
- Two-factor status: `GET /users/2fa/status.json`.
- LLM endpoints may be enabled (`/llm/transactions/recognize_text.json`, `recognize_receipt_image.json`, `/llm/code/generate.json`) — contingent on server config; out of scope for now.
- System: `GET /systems/version.json` → version string. `GET /healthz.json` (unauthed).

## Consistency and concrete rules for slice 00's smoke test

1. Create "Test" category? Categories are Expense type → create via `/transaction/categories/add.json` with `name="Testing"`, `type=2`, `icon`, `color`, `parentId=0`. (Optional — could reuse a sentinel category, but the plan asks for a dedicated "Testing" category so stray runs are obvious. Create it in the smoke script only if absent; otherwise use existing.) Simpler: use an existing category id from the user's list; leave "Testing" category creation as an opt-in helper.
2. Token: passed via `EBK_TOKEN` env (`Authorization: Bearer …`). No password in script. If 2FA blocked web mint entirely, the user mints once via UI.
3. Login path omitted from the smoke script because 2FA makes automated login non-trivial; recon (00) documents the cookie/2FA flow, and slice 01 implements "paste token" sign-in plus optional server side auth.
4. Create body: amount `1234`, type 3 (expense), `categoryId` from list, `sourceAccountId` from list, `time=$now`, `utcOffset=120`, `comment="recon smoke"`, `clientSessionId=<uuid>`.
5. Read back and assert `sourceAmount == 1234` and `time` falls on today's date using the same offset.
6. Delete using the returned id; assert list-by-month count decreases by one.
7. Redact token in any output (`${EBK_TOKEN:0:8}…`).

## Slices cross-reference (what these routes buy)

- **Slice 01 (Capture):** auth/`/users/profile/get.json`, accounts list (`visibleOnly=true` for default picker), categories list nested, tags list, token refresh, create, picture upload (multipart, field `picture`), transaction dates with timezone.
- **Slice 02 (Read):** `list/by_month` for Home, `list` cursor paging for infinite scroll, `list/all` for global search, `count`, `get`, `delete`, statistics endpoint for cross-check, account/tag filters.
- **Slice 03 (features):** modify (F1), templates (F4), accounts/categories/tags CRUD (F5/F6), pictures (F7), icons (F8), charts via statistics + trends + asset_trends + amounts/daily (F3), global all listing (F10), no idempotent write-queue claim without fingerprint (F2, but the server *does* expose `clientSessionId`/duplicate-submission check and `batch_*` operations — F2 becomes feasible, though with the caveat that network loss mid-request leaves an unknown outcome, so fingerprint before re-send).

## Out of scope deliberately (locked decision)

- Currency conversion / exchange rates (the app groups by currency and never converts; multi-currency display itself is supported).
- Locale switching, RTL, Arabic (English only).
- Splits/line items (backend has no such shape; F9 dropped).
- Import/export beyond reusing the CSV route if needed.

## Notes on "editable" and source-account selection

- `editable: bool` on `TransactionInfoResponse` — gate the edit affordance on it.
- `comment` max 255; backend rejects > that.
- Amount max ±999999999999999 minor units — anything else hard-fails.
- Transactions with `type=3 EXPENSE` use `sourceAccount`/`sourceAmount`; `destinationAccount*` null. Transfers populate both.

---

## How to keep this doc correct

- Source-of-truth is the upstream Go code in `pkg/api` and `pkg/models` — clone as in the header (`~/dev/ezbk-v2.2.0`). Do NOT re-derive prices from memory; re-scan the relevant file.
- `/api/systems/version.json` confirms backend version; update this doc + smoke script on upgrade (user controls the container version).
- When you add a new API surface to a slice, append a 3-line note here rather than a new file.

 Progress log (research pass)
 - 2026-10-27: Full recon (cross-slice) completed; 2FA confirmed on (paste-token design). Rules: `X-Timezone-Offset` in minutes + optional name; envelope `{success,result}`/`{success,errorCode,...}`; time is unix seconds; money is int64 minor units; no splits; currency has no decimal place field (client-side `Currency.getDefaultFractionDigits`); transfers are type 4 with dual amounts and must be excluded from sums; hidden accounts need `visibleOnly=true` for pickers; idempotency via `clientSessionId` when `EnableDuplicateSubmissionsCheck` is on. Smoke script: `docs/recon/smoke.sh` (needs a web-issued token).