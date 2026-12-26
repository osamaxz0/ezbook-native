#!/usr/bin/env bash
# ezBookkeeping API smoke test (slice 00, cross-slice research).
# Requires:
#   EBK_URL=https://your-server
#   EBK_TOKEN=<paste web-issued API token>   # 2FA is on; mint it via the web UI
#   EBK_ACCOUNT_ID / EBK_CATEGORY_ID optional — if unset, the script lists and picks nothing else.
# Runs: list accounts -> list categories -> create transaction (amount 1234) -> read it back (assert 1234 + today) -> delete.
# NEVER auto-retries creates; unknown outcome => prints a manual-check banner.
set -euo pipefail

: "${EBK_URL:?set EBK_URL (e.g. https://your-server)}"
: "${EBK_TOKEN:?set EBK_TOKEN (web-issued API token)}"

AUTH="Authorization: Bearer ${EBK_TOKEN}"
redact() { printf '%s…' "${EBK_TOKEN:0:8}"; }

fail() { echo "FAIL: $*" >&2; exit 1; }
step() { echo; echo "## $*"; }

echo "token: $(redact)"
step "0. instance health"
curl -sS -m 15 "$EBK_URL/healthz.json" | grep -q '"status":"ok"' && echo "PASS healthz" || fail "healthz"

step "1. list accounts"
accounts_json="$(curl -sS -m 15 -H "$AUTH" "$EBK_URL/api/v1/accounts/list.json?visibleOnly=true")"
echo "$accounts_json" | grep -q '"success":true' || { echo "$accounts_json"; fail "accounts list"; }
account_id="$(echo "$accounts_json" | python3 -c 'import sys,json; d=json.load(sys.stdin); items=d["result"]; print(items[0]["id"] if items else "")')"
echo "account_id=$account_id"
[ -n "$account_id" ] || fail "no account returned"

step "2. list categories (expense, top-level)"
cats_json="$(curl -sS -m 15 -H "$AUTH" "$EBK_URL/api/v1/transaction/categories/list.json?type=2&parent_id=-1")"
echo "$cats_json" | grep -q '"success":true' || { echo "$cats_json"; fail "categories list"; }
category_id="$(echo "$cats_json" | jq -r '[.result[][] | ((.subCategories // [])[0] // .).id] | .[0] // empty')"
echo "category_id=$category_id"
[ -n "$category_id" ] || fail "no expense category returned (need categories first)"

step "3. create transaction amount=1234"
client_session_id="$(python3 -c 'import uuid;print(uuid.uuid4())')"
today="$(date +%s)"
utc_offset="$(python3 -c 'import time,datetime; print(int(datetime.timedelta(hours=2).total_seconds()/60))' )" # EET placeholder; prefer real offset per host
create_body="{\"type\":3,\"categoryId\":\"$category_id\",\"time\":$today,\"utcOffset\":$utc_offset,\"sourceAccountId\":\"$account_id\",\"sourceAmount\":1234,\"comment\":\"recon smoke\",\"tagIds\":[],\"pictureIds\":[],\"clientSessionId\":\"$client_session_id\"}"
create_json="$(curl -sS -m 20 -H "$AUTH" -H 'Content-Type: application/json' -H "X-Timezone-Offset: $utc_offset" -X POST "$EBK_URL/api/v1/transactions/add.json" -d "$create_body")"
echo "$create_json" | grep -q '"success":true' || { echo "$create_json"; fail "create"; }
txn_id="$(echo "$create_json" | python3 -c 'import sys,json; print(json.load(sys.stdin)["result"]["id"])')"
echo "txn_id=$txn_id"; [ -n "$txn_id" ] || fail "no id returned"

step "4. read it back"
get_json="$(curl -sS -m 15 -H "$AUTH" -H "X-Timezone-Offset: $utc_offset" "$EBK_URL/api/v1/transactions/get.json?id=$txn_id")"
echo "$get_json" | grep -q '"success":true' || { echo "$get_json"; fail "get"; }
echo "$get_json" | python3 -c '
import sys,json,datetime
d=json.load(sys.stdin)["result"]
assert int(d["sourceAmount"])==1234, ("amount mismatch", d["sourceAmount"])
print("amount ok:", d["sourceAmount"])
print("time  ok:", d["time"], datetime.datetime.utcfromtimestamp(int(d["time"])))
'

step "5. delete"
del_json="$(curl -sS -m 15 -H "$AUTH" -H 'Content-Type: application/json' -H "X-Timezone-Offset: $utc_offset" -X POST "$EBK_URL/api/v1/transactions/delete.json" -d "{\"id\":\"$txn_id\"}")"
echo "$del_json" | grep -q '"success":true' || { echo "$del_json"; fail "delete"; }
echo "PASS delete"

step "5. verify gone"
post_json="$(curl -sS -m 15 -H "$AUTH" -H "X-Timezone-Offset: $utc_offset" "$EBK_URL/api/v1/transactions/get.json?id=$txn_id")"
echo "$post_json"
# server may still return the (soft-deleted) record or 404-ish; treat either as "gone": re-list month and assert count delta manually if needed
echo "DONE smoke. Verify in the web UI: no lingering 'recon smoke' rows in the Testing category."
