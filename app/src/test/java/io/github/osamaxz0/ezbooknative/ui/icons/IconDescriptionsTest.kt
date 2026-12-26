package io.github.osamaxz0.ezbooknative.ui.icons

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Roadmap A7: the icon picker's name-or-number search. The pure filter is
 * exercised on synthetic maps (predictable), plus coverage guards against
 * the real bundled maps — a glyph added to `LineAwesomeIcons.kt` without a
 * description fails here on purpose, even though the runtime fallback
 * ("Icon <id>") would keep it usable until then.
 */
class IconDescriptionsTest {

    private val sampleIds = listOf("1", "51", "510", "9")
    private val sampleDescriptions = mapOf(
        "1" to "Wallet",
        "51" to "Ticket",
        "510" to "Bus",
        // "9" deliberately unlabelled: exercises the fallback.
    )

    @Test
    fun blankQueryKeepsEverythingInOrder() {
        assertEquals(sampleIds, filterIconIds(sampleIds, sampleDescriptions, ""))
        assertEquals(sampleIds, filterIconIds(sampleIds, sampleDescriptions, "   "))
    }

    @Test
    fun descriptionMatchIsSubstringAndCaseInsensitive() {
        assertEquals(listOf("1"), filterIconIds(sampleIds, sampleDescriptions, "WALL"))
        assertEquals(listOf("1"), filterIconIds(sampleIds, sampleDescriptions, " wallet "))
    }

    @Test
    fun idMatchIsSubstringNotPrefix() {
        assertEquals(listOf("51", "510"), filterIconIds(sampleIds, sampleDescriptions, "51"))
        // Substring anywhere in the id, not only at the front.
        assertEquals(listOf("510"), filterIconIds(sampleIds, sampleDescriptions, "10"))
    }

    @Test
    fun inputOrderPreservedForIdAndDescriptionMatches() {
        val reversed = listOf("510", "51", "9")
        assertEquals(listOf("510", "51"), filterIconIds(reversed, sampleDescriptions, "51"))
        val coinIds = listOf("3", "2")
        val coinDescriptions = mapOf("2" to "Coin", "3" to "Coin Purse")
        assertEquals(listOf("3", "2"), filterIconIds(coinIds, coinDescriptions, "coin"))
    }

    @Test
    fun fallbackLabelIsUsedAndSearchable() {
        assertEquals("Icon 9", iconDescription(sampleDescriptions, "9"))
        assertEquals(listOf("9"), filterIconIds(sampleIds, sampleDescriptions, "icon 9"))
    }

    @Test
    fun noMatchReturnsEmpty() {
        assertEquals(emptyList<String>(), filterIconIds(sampleIds, sampleDescriptions, "zeppelin"))
    }

    @Test
    fun everyBundledGlyphHasADescription() {
        assertEquals(ACCOUNT_ICONS.keys, ACCOUNT_ICON_DESCRIPTIONS.keys)
        assertEquals(CATEGORY_ICONS.keys, CATEGORY_ICON_DESCRIPTIONS.keys)
        assertTrue(ACCOUNT_ICON_DESCRIPTIONS.values.none { it.startsWith("Icon ") })
        assertTrue(CATEGORY_ICON_DESCRIPTIONS.values.none { it.startsWith("Icon ") })
    }

    @Test
    fun realMapsSearchByName() {
        val accountIds = ACCOUNT_ICONS.keys.toList()
        assertTrue("1" in filterIconIds(accountIds, ACCOUNT_ICON_DESCRIPTIONS, "wallet"))
        val categoryIds = CATEGORY_ICONS.keys.toList()
        assertTrue("390" in filterIconIds(categoryIds, CATEGORY_ICON_DESCRIPTIONS, "Plane"))
        assertTrue("390" in filterIconIds(categoryIds, CATEGORY_ICON_DESCRIPTIONS, "390"))
    }
}
