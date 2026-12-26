package io.github.osamaxz0.ezbooknative.data

import org.json.JSONArray
import org.json.JSONObject

/**
 * Upstream ezBookkeeping default category presets
 * (`src/consts/category.ts`: DEFAULT_EXPENSE_CATEGORIES,
 * DEFAULT_INCOME_CATEGORIES, DEFAULT_TRANSFER_CATEGORIES).
 *
 * Seeded into every new local (serverless) ledger by [seedLocalLedgerMeta]
 * so a fresh ledger starts with the same familiar categories the server
 * creates for a new user, instead of empty pickers.
 */
internal object PresetCategories {

    private data class Sub(val name: String, val icon: String, val color: String)
    private data class Top(val name: String, val icon: String, val color: String, val subs: List<Sub>)

    private val expense: List<Top> = listOf(
        Top("Food & Drink", "1", "ff6b22", listOf(
            Sub("Food", "2", "ff6b22"), Sub("Drink", "30", "ff6b22"),
            Sub("Fruit & Snack", "70", "ff6b22"),
        )),
        Top("Clothing & Appearance", "100", "673ab7", listOf(
            Sub("Clothing", "110", "673ab7"), Sub("Jewelry", "170", "673ab7"),
            Sub("Cosmetic", "180", "673ab7"), Sub("Hair Cuts & Salon", "190", "673ab7"),
        )),
        Top("Housing & Houseware", "200", "8d6e63", listOf(
            Sub("Houseware", "210", "8d6e63"), Sub("Electronics", "230", "8d6e63"),
            Sub("Repairs & Maintenance", "250", "8d6e63"),
            Sub("Housekeeping Services", "260", "8d6e63"),
            Sub("Utilities Expense", "270", "8d6e63"), Sub("Rent & Mortgage", "290", "8d6e63"),
        )),
        Top("Transportation", "300", "009688", listOf(
            Sub("Public Transit", "310", "009688"), Sub("Taxi & Car Rental", "320", "009688"),
            Sub("Personal Car Expense", "330", "009688"), Sub("Train Tickets", "370", "009688"),
            Sub("Airline Tickets", "390", "009688"),
        )),
        Top("Communication", "400", "2196f3", listOf(
            Sub("Telephone Bill", "420", "2196f3"), Sub("Internet Bill", "430", "2196f3"),
            Sub("Express Fee", "480", "2196f3"),
        )),
        Top("Entertainment", "500", "ff2d55", listOf(
            Sub("Sports & Fitness", "510", "ff2d55"), Sub("Party Expense", "540", "ff2d55"),
            Sub("Movies & Shows", "550", "ff2d55"), Sub("Toys & Games", "560", "ff2d55"),
            Sub("Subscriptions", "570", "ff2d55"), Sub("Pet Expense", "580", "ff2d55"),
            Sub("Travelling", "590", "ff2d55"),
        )),
        Top("Education & Studying", "600", "cddc39", listOf(
            Sub("Books & Newspaper & Magazines", "610", "cddc39"),
            Sub("Training Courses", "660", "cddc39"),
            Sub("Certification & Examination", "680", "cddc39"),
        )),
        Top("Gifts & Donations", "700", "4cd964", listOf(
            Sub("Gifts", "710", "4cd964"), Sub("Donations", "780", "4cd964"),
        )),
        Top("Medical & Healthcare", "800", "ff3b30", listOf(
            Sub("Diagnosis & Treatment", "840", "ff3b30"), Sub("Medications", "860", "ff3b30"),
            Sub("Medical Devices", "890", "ff3b30"),
        )),
        Top("Finance & Insurance", "900", "ff9500", listOf(
            Sub("Tax Expense", "910", "ff9500"), Sub("Service Charge", "930", "ff9500"),
            Sub("Insurance Expense", "950", "ff9500"), Sub("Interest Expense", "970", "ff9500"),
            Sub("Compensation & Fine", "990", "ff9500"),
        )),
        Top("Miscellaneous", "1000", "8e8e93", listOf(
            Sub("Other Expense", "1010", "8e8e93"),
        )),
    )

    private val income: List<Top> = listOf(
        Top("Occupational Earnings", "2000", "ff6b22", listOf(
            Sub("Salary Income", "2010", "ff6b22"), Sub("Bonus Income", "2020", "ff6b22"),
            Sub("Overtime Pay", "231", "ff6b22"), Sub("Side Job Income", "2080", "ff6b22"),
        )),
        Top("Finance & Investment", "900", "ff9500", listOf(
            Sub("Investment Income", "2100", "ff9500"), Sub("Rental Income", "290", "ff9500"),
            Sub("Interest Income", "970", "ff9500"),
        )),
        Top("Miscellaneous", "1000", "8e8e93", listOf(
            Sub("Gift & Lucky Money", "710", "8e8e93"),
            Sub("Winnings Income", "564", "8e8e93"),
            Sub("Windfall", "5200", "8e8e93"), Sub("Other Income", "3010", "8e8e93"),
        )),
    )

    private val transfer: List<Top> = listOf(
        Top("General Transfer", "4000", "ff6b22", listOf(
            Sub("Bank Transfer", "900", "ff6b22"), Sub("Credit Card Repayment", "980", "ff6b22"),
            Sub("Deposits & Withdrawals", "981", "ff6b22"),
        )),
        Top("Loan & Debt", "950", "ff9500", listOf(
            Sub("Borrowing Money", "910", "ff9500"), Sub("Lending Money", "290", "ff9500"),
            Sub("Repayment", "930", "ff9500"), Sub("Debt Collection", "5030", "ff9500"),
        )),
        Top("Miscellaneous", "1000", "8e8e93", listOf(
            Sub("Out-of-Pocket Expense", "2010", "8e8e93"),
            Sub("Reimbursement", "920", "8e8e93"), Sub("Other Transfer", "4900", "8e8e93"),
        )),
    )

    private fun node(
        id: Long,
        serverType: Int,
        parentId: Long,
        name: String,
        icon: String,
        color: String,
        displayOrder: Int,
        subs: JSONArray? = null,
    ): JSONObject = JSONObject()
        .put("id", id.toString())
        .put("type", serverType)
        .put("parentId", parentId.toString())
        .put("name", name)
        .put("color", color)
        .put("icon", icon)
        .put("iconType", 0)
        .put("comment", "")
        .put("hidden", false)
        .put("displayOrder", displayOrder)
        .apply { if (subs != null) put("subCategories", subs) }

    /**
     * Mirror meta for `cats_manage_<serverType>` (server types 1 income,
     * 2 expense, 3 transfer) plus the flattened picker caches
     * `cats_<txType>` (tx types 2/3/4) in the exact shape
     * [LedgerRepo]'s server and local paths already write.
     */
    fun metaPairs(): List<Pair<String, String>> {
        val out = mutableListOf<Pair<String, String>>()
        var nextId = 1L
        val groups = listOf(1 to income, 2 to expense, 3 to transfer)
        for ((serverType, tops) in groups) {
            val arr = JSONArray()
            val flat = JSONArray()
            for ((topIndex, top) in tops.withIndex()) {
                val parentId = nextId++
                val subsArr = JSONArray()
                for ((subIndex, sub) in top.subs.withIndex()) {
                    val subId = nextId++
                    subsArr.put(node(subId, serverType, parentId, sub.name, sub.icon, sub.color, subIndex))
                    flat.put(
                        JSONObject()
                            .put("id", subId)
                            .put("name", sub.name)
                            .put("parent", top.name)
                            .put("color", sub.color)
                            .put("iconId", sub.icon)
                            .put("iconType", 0)
                            .put("parentIconId", top.icon)
                            .put("parentIconType", 0)
                            .put("parentColor", top.color),
                    )
                }
                arr.put(node(parentId, serverType, 0L, top.name, top.icon, top.color, topIndex, subsArr))
                if (subsArr.length() == 0) {
                    flat.put(
                        JSONObject()
                            .put("id", parentId)
                            .put("name", top.name)
                            .put("parent", "")
                            .put("color", top.color)
                            .put("iconId", top.icon)
                            .put("iconType", 0)
                            .put("parentIconId", "")
                            .put("parentIconType", 0)
                            .put("parentColor", ""),
                    )
                }
            }
            val root = JSONObject().put(serverType.toString(), arr)
            out += "cats_manage_$serverType" to root.toString()
            val txType = when (serverType) {
                1 -> Tx.TYPE_INCOME
                3 -> Tx.TYPE_TRANSFER
                else -> Tx.TYPE_EXPENSE
            }
            out += "cats_$txType" to flat.toString()
        }
        return out
    }
}
