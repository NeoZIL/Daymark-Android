package dev.neozil.daymark.ui.screens

import dev.neozil.daymark.data.room.ManagedRecordItem
import java.time.LocalDate

internal enum class RecordVisibilityFilter(val key: String, val label: String) {
    ALL("all", "All"),
    INCLUDED("included", "Included"),
    EXCLUDED("excluded", "Excluded")
}

internal data class RecordDateRange(
    val from: LocalDate?,
    val to: LocalDate?
) {
    init {
        require(from == null || to == null || !from.isAfter(to)) {
            "The start date must be on or before the end date."
        }
    }

    fun contains(date: LocalDate): Boolean =
        (from == null || !date.isBefore(from)) &&
            (to == null || !date.isAfter(to))
}

internal sealed interface RecordDateRangeInput {
    data class Valid(val range: RecordDateRange?) : RecordDateRangeInput
    data class Invalid(val message: String) : RecordDateRangeInput
}

internal data class ManagedRecordSummary(
    val total: Int,
    val included: Int,
    val excluded: Int
)

internal fun parseRecordDateRange(fromText: String, toText: String): RecordDateRangeInput {
    val from = fromText.trim().takeIf { it.isNotEmpty() }?.let {
        runCatching { LocalDate.parse(it) }.getOrElse {
            return RecordDateRangeInput.Invalid("Enter the start date as YYYY-MM-DD.")
        }
    }
    val to = toText.trim().takeIf { it.isNotEmpty() }?.let {
        runCatching { LocalDate.parse(it) }.getOrElse {
            return RecordDateRangeInput.Invalid("Enter the end date as YYYY-MM-DD.")
        }
    }
    if (from != null && to != null && from.isAfter(to)) {
        return RecordDateRangeInput.Invalid("The start date must be on or before the end date.")
    }
    return RecordDateRangeInput.Valid(
        if (from == null && to == null) null else RecordDateRange(from, to)
    )
}

internal fun summarizeManagedRecords(records: List<ManagedRecordItem>): ManagedRecordSummary {
    val included = records.count { it.included }
    return ManagedRecordSummary(
        total = records.size,
        included = included,
        excluded = records.size - included
    )
}

internal fun filterManagedRecords(
    records: List<ManagedRecordItem>,
    search: String,
    visibility: RecordVisibilityFilter,
    dateRange: RecordDateRange?,
    newestFirst: Boolean
): List<ManagedRecordItem> {
    val query = search.trim()
    val filtered = records.filter { record ->
        val visibilityMatches = when (visibility) {
            RecordVisibilityFilter.ALL -> true
            RecordVisibilityFilter.INCLUDED -> record.included
            RecordVisibilityFilter.EXCLUDED -> !record.included
        }
        val searchMatches = query.isEmpty() ||
            record.searchableText.contains(query, ignoreCase = true)
        val dateMatches = if (dateRange == null) {
            true
        } else {
            val date = runCatching { LocalDate.parse(record.date) }.getOrNull()
            date != null && dateRange.contains(date)
        }
        visibilityMatches && searchMatches && dateMatches
    }

    return if (newestFirst) {
        filtered.sortedWith(
            compareByDescending<ManagedRecordItem> { it.sortTimestamp }
                .thenBy { it.stableKey }
        )
    } else {
        filtered.sortedWith(
            compareBy<ManagedRecordItem> { it.sortTimestamp }
                .thenBy { it.stableKey }
        )
    }
}
