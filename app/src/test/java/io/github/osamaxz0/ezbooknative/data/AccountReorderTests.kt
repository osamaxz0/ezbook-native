package io.github.osamaxz0.ezbooknative.data

import org.junit.Assert.assertEquals
import org.junit.Test

class AccountReorderTests {

    private fun acc(id: Long, parent: Long? = null) = Account(
        id = id, name = "A$id", currency = "USD", balanceMinor = 0L,
        isAsset = true, isLiability = false, hidden = false,
        parentName = parent?.let { "A$it" }, parentId = parent, type = 1,
    )

    private fun ids(list: List<Account>) = list.map { it.id }

    @Test fun movesNamedAccountsIntoTheirOwnSlots() {
        val list = listOf(acc(1), acc(2), acc(3), acc(4))
        // Only 1 and 3 are in the section; 2 and 4 (other section/hidden) keep their slots.
        assertEquals(listOf(3L, 2L, 1L, 4L), ids(LedgerRepo.reorderedAccounts(list, listOf(3, 1))))
    }

    @Test fun fullReorderFollowsWantedOrder() {
        val list = listOf(acc(1), acc(2), acc(3))
        assertEquals(listOf(2L, 3L, 1L), ids(LedgerRepo.reorderedAccounts(list, listOf(2, 3, 1))))
    }

    @Test fun subAccountsStayBehindTheirParent() {
        val list = listOf(acc(1), acc(10, parent = 1), acc(2))
        assertEquals(listOf(2L, 1L, 10L), ids(LedgerRepo.reorderedAccounts(list, listOf(2, 1))))
    }

    @Test fun unknownIdsAndSingletonsAreNoOps() {
        val list = listOf(acc(1), acc(2))
        assertEquals(listOf(1L, 2L), ids(LedgerRepo.reorderedAccounts(list, listOf(9, 2))))
        assertEquals(listOf(1L, 2L), ids(LedgerRepo.reorderedAccounts(list, emptyList())))
    }
}
