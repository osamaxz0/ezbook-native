package io.github.osamaxz0.ezbooknative.ui.manage

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ManageCatSeedTests {

    private fun flat(id: Long, name: String, parent: String? = null) =
        CategoryCache.FlatCatItem(id, name, parent, null, "1", 0)

    @Test fun tree_groupsSubsByParentName() {
        val tree = CategoryCache.catTreeFromFlat(
            listOf(
                flat(1, "Food"), flat(2, "Groceries", "Food"), flat(3, "Restaurants", "Food"),
                flat(4, "Salary"),
            ),
            type = 3,
        )
        assertEquals(listOf(1L, 4L), tree.map { it.id })
        assertEquals(listOf(2L, 3L), tree[0].subs.map { it.id })
        assertEquals(1L, tree[0].subs[0].parentId)
        assertEquals(3, tree[0].subs[0].type)
    }

    @Test fun tree_orphanBecomesPrimary() {
        val tree = CategoryCache.catTreeFromFlat(
            listOf(flat(1, "Food"), flat(9, "Ghost", "Missing Parent")),
            type = 2,
        )
        assertEquals(listOf(1L, 9L), tree.map { it.id })
        assertTrue(tree[1].subs.isEmpty())
    }

    @Test fun tree_emptyStaysEmpty() {
        assertTrue(CategoryCache.catTreeFromFlat(emptyList(), type = 2).isEmpty())
    }

    // The picker cache is keyed by transaction type (2/3/4), Manage's tabs by
    // server type (1/2/3): reading cats_<serverType> shifted every tab by one.
    @Test fun flatMetaKey_mapsServerTypeToTransactionType() {
        assertEquals("cats_2", CategoryCache.flatMetaKey(1)) // income
        assertEquals("cats_3", CategoryCache.flatMetaKey(2)) // expense
        assertEquals("cats_4", CategoryCache.flatMetaKey(3)) // transfer
    }
}
