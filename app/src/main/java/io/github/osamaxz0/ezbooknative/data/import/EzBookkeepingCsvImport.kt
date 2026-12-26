package io.github.osamaxz0.ezbooknative.data.import

import io.github.osamaxz0.ezbooknative.data.Account
import io.github.osamaxz0.ezbooknative.data.LedgerRepo
import io.github.osamaxz0.ezbooknative.data.TagItem
import io.github.osamaxz0.ezbooknative.data.Tx
import io.github.osamaxz0.ezbooknative.data.TxTag
import java.io.InputStream
import java.nio.charset.Charset
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import kotlin.math.roundToLong

/**
 * Imports an ezBookkeeping default CSV/TSV transaction export into a local
 * ledger. Local-ledger only: it never writes to the server.
 *
 * Format (server export / pkg/converters/default): header
 * Time,Timezone,Type,Category,Sub Category,Account,Account Currency,Amount,
 * Account2,Account2 Currency,Account2 Amount,Geographic Location,Tags,Description
 */
object EzBookkeepingCsvImport {

    data class ParsedRow(
        val line: Int,
        val time: Long?,
        val utcOffsetMinutes: Int?,
        val type: Int?,
        val typeName: String,
        val category: String,
        val subCategory: String,
        val account: String,
        val accountCurrency: String,
        val amountMinor: Long?,
        val account2: String,
        val account2Currency: String,
        val amount2Minor: Long?,
        val longitude: Double?,
        val latitude: Double?,
        val tags: List<String>,
        val comment: String,
        val errors: List<String>,
    )

    data class Preview(
        val rows: List<ParsedRow>,
        val totalRows: Int,
        val validRows: Int,
        val invalidRows: Int,
        val transferRows: Int,
        val newAccounts: List<String>,
        val newCategories: List<String>,
        val newTags: List<String>,
        val warnings: List<String>,
    )

    data class ImportResult(
        val imported: Int,
        val skipped: Int,
        val createdAccounts: Int,
        val createdCategories: Int,
        val createdTags: Int,
        val errors: List<String>,
    )

    private val TIME_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
    private val HEADER = listOf(
        "Time", "Timezone", "Type", "Category", "Sub Category", "Account", "Account Currency",
        "Amount", "Account2", "Account2 Currency", "Account2 Amount", "Geographic Location", "Tags", "Description",
    )

    fun parse(input: InputStream, fileName: String? = null): List<ParsedRow> {
        val sep = if (fileName?.endsWith(".tsv", ignoreCase = true) == true) '\t' else ','
        val text = input.readBytes().toString(Charset.forName("UTF-8")).replace("\uFEFF", "")
        val lines = readDelimited(text, sep)
        if (lines.isEmpty()) return emptyList()
        val header = lines.first().map { it.trim() }
        val index = header.mapIndexed { i, h -> h.lowercase() to i }.toMap()
        val hasKnownHeader = HEADER.any { index.containsKey(it.lowercase()) }
        val dataLines = if (hasKnownHeader) lines.drop(1) else lines
        val idx = if (hasKnownHeader) index else HEADER.mapIndexed { i, h -> h.lowercase() to i }.toMap()
        fun rowOf(raw: List<String>, lineNo: Int): ParsedRow {
            fun col(name: String): String = idx[name.lowercase()]?.let { raw.getOrNull(it) }?.trim().orEmpty()
            val errors = mutableListOf<String>()
            val timeStr = col("Time")
            val tzStr = col("Timezone")
            val typeName = col("Type")
            val type = when (typeName.lowercase()) {
                "balance modification", "modify balance" -> 1
                "income" -> Tx.TYPE_INCOME
                "expense" -> Tx.TYPE_EXPENSE
                "transfer" -> Tx.TYPE_TRANSFER
                else -> null
            }
            if (type == null) errors += "Unknown type \"$typeName\""
            if (type == 1) errors += "Balance modification rows are not supported for local import"
            val offset = parseOffsetMinutes(tzStr)
            if (offset == null) errors += "Bad timezone \"$tzStr\""
            val time = parseTime(timeStr, offset ?: 0)
            if (time == null) errors += "Bad time \"$timeStr\""
            val amountMinor = parseAmountMinor(col("Amount"))
            if (amountMinor == null) errors += "Bad amount \"${col("Amount")}\""
            val amount2Raw = col("Account2 Amount")
            val amount2Minor = if (amount2Raw.isBlank()) null else parseAmountMinor(amount2Raw)
            val typeVal = type
            if (typeVal == Tx.TYPE_TRANSFER && amount2Raw.isNotBlank() && amount2Minor == null) {
                errors += "Bad destination amount \"$amount2Raw\""
            }
            val account = col("Account")
            if (account.isBlank()) errors += "Missing account"
            val account2 = col("Account2")
            if (typeVal == Tx.TYPE_TRANSFER && account2.isBlank()) errors += "Missing destination account"
            val (lon, lat) = parseGeo(col("Geographic Location"))
            val tags = col("Tags").split(';').map { it.trim() }.filter { it.isNotEmpty() }
            return ParsedRow(
                line = lineNo,
                time = time,
                utcOffsetMinutes = offset,
                type = type,
                typeName = typeName,
                category = col("Category"),
                subCategory = col("Sub Category"),
                account = account,
                accountCurrency = col("Account Currency"),
                amountMinor = amountMinor,
                account2 = account2,
                account2Currency = col("Account2 Currency"),
                amount2Minor = amount2Minor,
                longitude = lon,
                latitude = lat,
                tags = tags,
                comment = col("Description"),
                errors = errors,
            )
        }
        return dataLines.mapIndexedNotNull { i, raw ->
            if (raw.all { it.isBlank() }) null else rowOf(raw, i + (if (hasKnownHeader) 2 else 1))
        }
    }

    private fun parseTime(s: String, offsetMinutes: Int): Long? {
        if (s.isBlank()) return null
        val t = s.trim()
        val fmts = listOf(TIME_FMT, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
        for (fmt in fmts) {
            try {
                val ldt = LocalDateTime.parse(t, fmt)
                return ldt.toEpochSecond(ZoneOffset.ofTotalSeconds(offsetMinutes * 60))
            } catch (_: DateTimeParseException) {
            }
        }
        return null
    }

    private fun parseOffsetMinutes(s: String): Int? {
        val t = s.trim()
        if (t.isEmpty()) return 0
        if (t.equals("Z", true) || t.equals("UTC", true)) return 0
        val m = Regex("""^([+-])(\d{2}):?(\d{2})$""").matchEntire(t) ?: return null
        val sign = if (m.groupValues[1] == "-") -1 else 1
        val h = m.groupValues[2].toIntOrNull() ?: return null
        val min = m.groupValues[3].toIntOrNull() ?: return null
        if (h > 14 || min > 59) return null
        return sign * (h * 60 + min)
    }

    private fun parseAmountMinor(s: String, decimalPlaces: Int = 2): Long? {
        val t = s.trim().replace(",", "").replace(" ", "")
        if (t.isEmpty()) return null
        val neg = t.startsWith("-")
        val body = t.removePrefix("-").removePrefix("+")
        if (body.isEmpty()) return null
        val parts = body.split('.')
        if (parts.size > 2) return null
        val whole = parts[0].ifEmpty { "0" }
        if (!whole.all { it.isDigit() }) return null
        val fracRaw = parts.getOrNull(1) ?: ""
        if (!fracRaw.all { it.isDigit() }) return null
        if (fracRaw.length > decimalPlaces) {
            // allow common ezbk export (2) but reject ambiguous extra precision
            if (fracRaw.drop(decimalPlaces).any { it != '0' }) return null
        }
        val frac = (fracRaw + "0".repeat(decimalPlaces)).take(decimalPlaces)
        val wholeVal = whole.toLongOrNull() ?: return null
        val fracVal = frac.toLongOrNull() ?: return null
        val minor = wholeVal * pow10(decimalPlaces) + fracVal
        return if (neg) -minor else minor
    }

    private fun pow10(n: Int): Long {
        var r = 1L
        repeat(n) { r *= 10 }
        return r
    }

    private fun parseGeo(s: String): Pair<Double?, Double?> {
        val t = s.trim()
        if (t.isEmpty()) return null to null
        val parts = t.split(Regex("\\s+"))
        if (parts.size != 2) return null to null
        val lon = parts[0].toDoubleOrNull()
        val lat = parts[1].toDoubleOrNull()
        return lon to lat
    }

    // Minimal RFC4180-style CSV/TSV reader.
    private fun readDelimited(text: String, sep: Char): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val row = mutableListOf<String>()
        val field = StringBuilder()
        var i = 0
        var inQuotes = false
        while (i < text.length) {
            val c = text[i]
            when {
                inQuotes && c == '"' && i + 1 < text.length && text[i + 1] == '"' -> {
                    field.append('"'); i += 2; continue
                }
                inQuotes && c == '"' -> { inQuotes = false; i++; continue }
                !inQuotes && c == '"' && field.isEmpty() -> { inQuotes = true; i++; continue }
                !inQuotes && c == sep -> { row += field.toString(); field.setLength(0); i++; continue }
                !inQuotes && (c == '\n' || c == '\r') -> {
                    if (c == '\r' && i + 1 < text.length && text[i + 1] == '\n') i++
                    row += field.toString(); field.setLength(0)
                    rows += row.toList(); row.clear(); i++; continue
                }
                else -> { field.append(c); i++; continue }
            }
        }
        if (field.isNotEmpty() || row.isNotEmpty()) {
            row += field.toString()
            rows += row.toList()
        }
        return rows
    }

    fun preview(repo: LedgerRepo, rows: List<ParsedRow>): Preview {
        val accounts = runCatching { repo.cachedAccounts() ?: emptyList() }.getOrDefault(emptyList())
        val tags = runCatching { repo.localTags() }.getOrDefault(emptyList())
        val incomeCats = runCatching { repo.localCategories(1) }.getOrDefault(emptyList())
        val expenseCats = runCatching { repo.localCategories(2) }.getOrDefault(emptyList())
        val transferCats = runCatching { repo.localCategories(3) }.getOrDefault(emptyList())

        val existingAccounts = accounts.map { "${it.name.trim().lowercase()}|${it.currency.trim().uppercase()}" }.toMutableSet()
        val existingTags = tags.map { it.name.trim().lowercase() }.toMutableSet()
        fun catKey(serverType: Int, parent: String, sub: String): String =
            "$serverType|${parent.trim().lowercase()}|${sub.trim().lowercase()}"
        val existingCats = mutableSetOf<String>()
        fun addCats(serverType: Int, list: List<io.github.osamaxz0.ezbooknative.ui.quickadd.CatItem>) {
            list.forEach { c ->
                val parent = c.parent?.trim().orEmpty()
                val name = c.name.trim()
                if (parent.isBlank()) existingCats += catKey(serverType, name, name)
                else existingCats += catKey(serverType, parent, name)
            }
        }
        addCats(1, incomeCats); addCats(2, expenseCats); addCats(3, transferCats)

        val newAccounts = linkedSetOf<String>()
        val newCategories = linkedSetOf<String>()
        val newTags = linkedSetOf<String>()
        val warnings = mutableListOf<String>()
        var transferRows = 0
        var valid = 0

        for (r in rows) {
            if (r.errors.isNotEmpty()) continue
            valid++
            if (r.type == Tx.TYPE_TRANSFER) transferRows++
            val cur = r.accountCurrency.trim().uppercase().ifBlank { "USD" }
            val aKey = "${r.account.trim().lowercase()}|$cur"
            if (aKey !in existingAccounts) { existingAccounts += aKey; newAccounts += "${r.account.trim()} ($cur)" }
            if (r.type == Tx.TYPE_TRANSFER && r.account2.isNotBlank()) {
                val cur2 = r.account2Currency.trim().uppercase().ifBlank { cur }
                val a2Key = "${r.account2.trim().lowercase()}|$cur2"
                if (a2Key !in existingAccounts) { existingAccounts += a2Key; newAccounts += "${r.account2.trim()} ($cur2)" }
            }
            val serverType = when (r.type) {
                Tx.TYPE_INCOME -> 1
                Tx.TYPE_EXPENSE -> 2
                Tx.TYPE_TRANSFER -> 3
                else -> null
            }
            if (serverType != null) {
                val parent = r.category.trim().ifBlank { r.subCategory.trim() }
                val sub = r.subCategory.trim().ifBlank { parent }
                if (parent.isNotBlank()) {
                    val ck = catKey(serverType, parent, sub)
                    if (ck !in existingCats) {
                        existingCats += ck
                        val label = if (parent.equals(sub, true)) parent else "$parent / $sub"
                        newCategories += label
                    }
                }
            }
            for (t in r.tags) {
                val k = t.lowercase()
                if (k !in existingTags) { existingTags += k; newTags += t }
            }
        }
        if (valid > 0) warnings += "Importing the same file twice will create duplicate transactions (CSV has no stable transaction id)."
        if (rows.any { it.errors.isNotEmpty() }) warnings += "Rows with errors will be skipped."

        return Preview(
            rows = rows,
            totalRows = rows.size,
            validRows = valid,
            invalidRows = rows.size - valid,
            transferRows = transferRows,
            newAccounts = newAccounts.toList(),
            newCategories = newCategories.toList(),
            newTags = newTags.toList(),
            warnings = warnings,
        )
    }

    fun importIntoLocal(repo: LedgerRepo, rows: List<ParsedRow>): ImportResult {
        require(repo.isLocalScope()) { "Import is only available for a local ledger" }
        val errors = mutableListOf<String>()
        var imported = 0
        var skipped = 0
        var createdAccounts = 0
        var createdCategories = 0
        var createdTags = 0

        fun norm(s: String) = s.trim().lowercase()
        val accounts = repo.cachedAccounts()?.toMutableList() ?: mutableListOf()
        fun findAccount(name: String, currency: String): Account? {
            val n = norm(name)
            val c = currency.trim().uppercase()
            return accounts.firstOrNull { norm(it.name) == n && (c.isBlank() || it.currency.equals(c, true)) }
                ?: accounts.firstOrNull { norm(it.name) == n }
        }
        fun ensureAccount(name: String, currency: String): Account? {
            val existing = findAccount(name, currency)
            if (existing != null) return existing
            val cur = currency.trim().uppercase().ifBlank { repo.localLedgerCurrency() ?: "USD" }
            val created = runCatching {
                repo.localAddAccount(name = name.trim(), initialBalanceMinor = 0L, type = 1, isAsset = true, isLiability = false, currency = cur)
            }.getOrNull() ?: return null
            accounts += created
            createdAccounts++
            return created
        }

        val tags = runCatching { repo.localTags() }.getOrDefault(emptyList()).toMutableList()
        fun ensureTag(name: String): TagItem? {
            val n = norm(name)
            tags.firstOrNull { norm(it.name) == n }?.let { return it }
            val created = runCatching { repo.localAddTag(name.trim()) }.getOrNull() ?: return null
            tags += created
            createdTags++
            return created
        }

        data class CatKey(val serverType: Int, val parent: String, val name: String)
        fun catKey(serverType: Int, parent: String, name: String) = CatKey(serverType, norm(parent), norm(name))
        val catMaps = mutableMapOf<Int, MutableMap<CatKey, Long>>() // serverType -> key -> id
        val catNames = mutableMapOf<Long, Pair<String, String?>>() // id -> name,parentName
        fun loadCats(serverType: Int): MutableMap<CatKey, Long> {
            return catMaps.getOrPut(serverType) {
                val map = mutableMapOf<CatKey, Long>()
                val list = runCatching { repo.localCategories(serverType) }.getOrDefault(emptyList())
                for (c in list) {
                    val parent = c.parent?.trim().orEmpty()
                    val name = c.name.trim()
                    if (parent.isBlank()) {
                        map[catKey(serverType, name, name)] = c.id
                        catNames[c.id] = name to null
                    } else {
                        map[catKey(serverType, parent, name)] = c.id
                        catNames[c.id] = name to parent
                    }
                }
                map
            }
        }
        fun ensureCategory(serverType: Int, category: String, subCategory: String): Pair<Long?, String?> {
            val parent = category.trim().ifBlank { subCategory.trim() }
            val sub = subCategory.trim().ifBlank { parent }
            if (parent.isBlank()) return null to null
            val map = loadCats(serverType)
            val k = catKey(serverType, parent, sub)
            map[k]?.let { id -> val p = catNames[id]; return id to p?.first }
            // ensure parent
            val parentKey = catKey(serverType, parent, parent)
            var parentId = map[parentKey]
            if (parentId == null) {
                val createdParent = runCatching { repo.localAddCategory(serverType = serverType, name = parent) }.getOrNull()
                if (createdParent != null) {
                    parentId = createdParent.optString("id").toLongOrNull()
                    if (parentId != null) {
                        map[parentKey] = parentId
                        catNames[parentId] = parent to null
                        createdCategories++
                    }
                }
            }
            val targetName = sub
            if (norm(targetName) == norm(parent)) {
                return parentId to parent
            }
            if (parentId == null) return null to null
            val createdSub = runCatching { repo.localAddCategory(serverType = serverType, parentId = parentId, name = targetName) }.getOrNull()
            val subId = createdSub?.optString("id")?.toLongOrNull()
            if (subId != null) {
                map[k] = subId
                catNames[subId] = targetName to parent
                createdCategories++
                return subId to targetName
            }
            return parentId to parent
        }

        val toImport = mutableListOf<Tx>()
        for (r in rows) {
            if (r.errors.isNotEmpty()) {
                skipped++
                errors += "Line ${r.line}: ${r.errors.joinToString("; ")}"
                continue
            }
            val rowType = r.type ?: run { skipped++; errors += "Line ${r.line}: unknown type"; continue }
            val rowTime = r.time ?: run { skipped++; errors += "Line ${r.line}: bad time"; continue }
            val offset = r.utcOffsetMinutes ?: 0
            val amountMinor = r.amountMinor ?: run { skipped++; errors += "Line ${r.line}: bad amount"; continue }
            val source = ensureAccount(r.account, r.accountCurrency)
            if (source == null) { skipped++; errors += "Line ${r.line}: could not create account \"${r.account}\""; continue }
            val dest = if (rowType == Tx.TYPE_TRANSFER) ensureAccount(r.account2, r.account2Currency.ifBlank { r.accountCurrency }) else null
            if (rowType == Tx.TYPE_TRANSFER && dest == null) { skipped++; errors += "Line ${r.line}: could not create destination account \"${r.account2}\""; continue }

            val serverType = when (rowType) {
                Tx.TYPE_INCOME -> 1
                Tx.TYPE_EXPENSE -> 2
                Tx.TYPE_TRANSFER -> 3
                else -> null
            }
            val (catId, catName) = if (serverType != null) ensureCategory(serverType, r.category, r.subCategory) else (null to null)
            val txTags = r.tags.mapNotNull { ensureTag(it) }.map { TxTag(it.id, it.name, it.hidden) }

            val tx = Tx(
                id = 0L,
                type = rowType,
                time = rowTime,
                timeSequenceId = rowTime * 1000L,
                utcOffset = offset,
                sourceAmount = amountMinor,
                destinationAmount = if (rowType == Tx.TYPE_TRANSFER) (r.amount2Minor ?: amountMinor) else null,
                categoryId = catId,
                categoryName = catName ?: r.subCategory.ifBlank { r.category }.ifBlank { null },
                categoryColor = null,
                categoryIconId = null,
                categoryIconType = 0,
                categoryIconUrl = null,
                accountName = source.name,
                accountColor = source.color,
                accountIconId = source.iconId,
                accountIconType = source.iconType,
                accountIconUrl = source.iconUrl,
                destinationAccountName = dest?.name,
                destinationAccountColor = dest?.color,
                destinationAccountIconId = dest?.iconId,
                destinationAccountIconType = dest?.iconType ?: 0,
                destinationAccountIconUrl = dest?.iconUrl,
                comment = r.comment,
                editable = true,
                latitude = r.latitude,
                longitude = r.longitude,
                tags = txTags,
                pictures = emptyList(),
                sourceAccountId = source.id,
                destinationAccountId = dest?.id,
                sourceCurrency = source.currency,
                destinationCurrency = dest?.currency ?: source.currency,
            )
            toImport += tx
        }

        imported = runCatching { repo.localImportTransactions(toImport) }.getOrElse {
            errors += "Import failed: ${it.message ?: it::class.simpleName}"
            0
        }
        return ImportResult(
            imported = imported,
            skipped = skipped,
            createdAccounts = createdAccounts,
            createdCategories = createdCategories,
            createdTags = createdTags,
            errors = errors,
        )
    }
}
