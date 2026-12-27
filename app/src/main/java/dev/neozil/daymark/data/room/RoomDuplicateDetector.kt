package dev.neozil.daymark.data.room

/**
 * A suggestion only. No record is merged, excluded, hidden or deleted by this detector.
 * Users can always keep every matching record.
 */
data class ManagedRecordDuplicateSuggestion(
    val stableKey: String,
    val title: String,
    val description: String,
    val records: List<ManagedRecordItem>
)

object RoomDuplicateDetector {
    private data class Fingerprint(
        val module: ManagedRecordModule,
        val normalizedTitle: String,
        val date: String,
        val normalizedDetail: String
    )

    private fun windowMillis(module: ManagedRecordModule): Long = when (module) {
        ManagedRecordModule.HABIT_PROGRESS -> 60_000L
        ManagedRecordModule.SLEEP_REST -> 5L * 60_000L
        ManagedRecordModule.TIMED_ACTIVITY -> 5L * 60_000L
        ManagedRecordModule.CALORIES -> 2L * 60_000L
        ManagedRecordModule.BODY_WEIGHT -> 24L * 60L * 60_000L
        ManagedRecordModule.ALL -> 0L
    }

    /**
     * Detect exact same-module/date/title/detail fingerprints recorded close together.
     * Time windows differ by record type to avoid flagging ordinary repeated progress.
     * Excluded rows are still considered because Record Manager must keep them visible.
     */
    fun findSuggestions(records: List<ManagedRecordItem>): List<ManagedRecordDuplicateSuggestion> {
        val groups = records.asSequence()
            .filter { it.module != ManagedRecordModule.ALL }
            .groupBy { record ->
                Fingerprint(
                    module = record.module,
                    normalizedTitle = record.title.trim().lowercase(),
                    date = record.date,
                    normalizedDetail = record.detail.trim().replace(Regex("\\s+"), " ").lowercase()
                )
            }

        val suggestions = mutableListOf<ManagedRecordDuplicateSuggestion>()
        groups.forEach { (fingerprint, candidates) ->
            val window = windowMillis(fingerprint.module)
            if (window <= 0L || candidates.size < 2) return@forEach
            val ordered = candidates.sortedWith(
                compareBy<ManagedRecordItem> { it.sortTimestamp }.thenBy { it.stableKey }
            )
            var cluster = mutableListOf<ManagedRecordItem>()
            ordered.forEach { candidate ->
                if (cluster.isEmpty() ||
                    candidate.sortTimestamp - cluster.first().sortTimestamp <= window
                ) {
                    cluster += candidate
                } else {
                    addSuggestion(fingerprint, cluster, suggestions)
                    cluster = mutableListOf(candidate)
                }
            }
            addSuggestion(fingerprint, cluster, suggestions)
        }
        return suggestions.sortedWith(
            compareByDescending<ManagedRecordDuplicateSuggestion> {
                it.records.maxOfOrNull(ManagedRecordItem::sortTimestamp) ?: 0L
            }.thenBy { it.stableKey }
        )
    }

    private fun addSuggestion(
        fingerprint: Fingerprint,
        cluster: List<ManagedRecordItem>,
        destination: MutableList<ManagedRecordDuplicateSuggestion>
    ) {
        if (cluster.size < 2) return
        val keys = cluster.map { it.stableKey }.sorted()
        destination += ManagedRecordDuplicateSuggestion(
            stableKey = keys.joinToString("|"),
            title = "Possible duplicate ${fingerprint.module.label.lowercase()}",
            description = "${cluster.size} matching records for ${fingerprint.date}. Review them individually; nothing has been changed.",
            records = cluster.toList()
        )
    }
}
