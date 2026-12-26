package io.github.osamaxz0.ezbooknative.ui.transactions

import io.github.osamaxz0.ezbooknative.data.Tx
import java.time.LocalDate

/**
 * User-selectable ordering for Details (roadmap #5).
 *
 * Date sorts keep the day-card presentation: days run newest-first or
 * oldest-first and rows inside a day follow the same direction (time, then
 * the server's `timeSequenceId`, then id — the tie-break chain the mirror
 * queries already use, so same-second rows never reshuffle).
 *
 * Amount sorts are a different presentation, not just a different order:
 * they flatten every shown row into a single card sorted by absolute
 * amount, with no day separators (see the flat card in TransactionsScreen).
 * [groupedByDayForDetails] therefore returns an empty map for amount sorts
 * and callers must render [sortedForDetails] flat instead.
 */
enum class DetailsSort(val label: String) {
    NEWEST_FIRST("Newest"),
    OLDEST_FIRST("Oldest"),
    // Arrow first (F1/B-05): four segments at phone width ellipsize, and the
    // distinguishing arrow used to be the part cut off ("Amoun…" twice). The
    // leading arrow survives any truncation.
    AMOUNT_HIGH_TO_LOW("\u2193 Amount"),
    AMOUNT_LOW_TO_HIGH("\u2191 Amount");

    /** True for the two amount orderings, which flatten day cards. */
    val isAmountSort: Boolean
        get() = this == AMOUNT_HIGH_TO_LOW || this == AMOUNT_LOW_TO_HIGH

    companion object {
        fun fromOrdinal(ordinal: Int): DetailsSort =
            entries.getOrElse(ordinal) { NEWEST_FIRST }
    }
}

/** Newest-first chain used by the mirror queries since 0.90.22. */
private val newestFirst: Comparator<Tx> =
    compareByDescending<Tx> { it.time }
        .thenByDescending { it.timeSequenceId }
        .thenByDescending { it.id }

private val oldestFirst: Comparator<Tx> =
    compareBy<Tx> { it.time }
        .thenBy { it.timeSequenceId }
        .thenBy { it.id }

/**
 * The rows in the selected order. Amount ties fall back to newest-first so
 * equal amounts keep a stable, familiar order in both amount directions.
 * Pure in-memory work over the already-loaded list (a month is a few
 * hundred rows) — nothing here touches disk or the network.
 */
fun List<Tx>.sortedForDetails(sort: DetailsSort): List<Tx> = when (sort) {
    DetailsSort.NEWEST_FIRST -> sortedWith(newestFirst)
    DetailsSort.OLDEST_FIRST -> sortedWith(oldestFirst)
    DetailsSort.AMOUNT_HIGH_TO_LOW ->
        sortedWith(compareByDescending<Tx> { kotlin.math.abs(it.sourceAmount) }.then(newestFirst))
    DetailsSort.AMOUNT_LOW_TO_HIGH ->
        sortedWith(compareBy<Tx> { kotlin.math.abs(it.sourceAmount) }.then(newestFirst))
}

/**
 * Exact-day filter for Details: keep rows whose own calendar day
 * ([Tx.local]) lies in `[from]..[to]`; a null end is open. Pure and
 * in-memory — the caller decides the drilldown override (span wins).
 */
fun List<Tx>.inDayRange(from: LocalDate?, to: LocalDate?): List<Tx> {
    if (from == null && to == null) return this
    return filter {
        val d = it.local.toLocalDate()
        (from == null || !d.isBefore(from)) && (to == null || !d.isAfter(to))
    }
}

/**
 * Day groups for the date sorts, days and rows both directional. Empty for
 * amount sorts (single flattened card — see the enum doc).
 */
fun List<Tx>.groupedByDayForDetails(sort: DetailsSort): Map<LocalDate, List<Tx>> {
    if (sort.isAmountSort) return emptyMap()
    val withinDay = if (sort == DetailsSort.OLDEST_FIRST) oldestFirst else newestFirst
    val byDay = groupBy { it.local.toLocalDate() }.mapValues { (_, day) -> day.sortedWith(withinDay) }
    return if (sort == DetailsSort.OLDEST_FIRST) {
        byDay.toSortedMap()
    } else {
        byDay.toSortedMap(compareByDescending { it })
    }
}
