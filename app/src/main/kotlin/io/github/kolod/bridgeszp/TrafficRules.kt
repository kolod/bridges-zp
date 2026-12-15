package io.github.kolod.bridgeszp

import kotlinx.serialization.json.Json
import kotlin.math.min

/** Pure decisions: parsing, change detection, history trimming and retry delays. */
object TrafficRules {
    const val HISTORY_LIMIT = 1000

    /** Polling period while the app is on screen. With ETag most answers are an empty 304. */
    const val FOREGROUND_PERIOD_MS = 60_000L
    private const val FIRST_RETRY_MS = 15_000L
    private const val MAX_RETRY_MS = 10 * 60_000L

    val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        coerceInputValues = true
    }

    fun parse(body: String): TrafficResponse = json.decodeFromString(TrafficResponse.serializer(), body)

    /**
     * statusId 1 and 3 are seen on the live server ("рух перекрито" / "рух відкрито"); 2 is the
     * original app's "Ускладнення". The text is a fallback for ids the server may add later.
     */
    fun kindOf(statusId: Int?, status: String?): StatusKind = when (statusId) {
        1 -> StatusKind.CLOSED
        2 -> StatusKind.RESTRICTED
        3 -> StatusKind.OPEN
        else -> {
            val text = status.orEmpty().lowercase()
            when {
                "перекрит" in text || "закрит" in text -> StatusKind.CLOSED
                "відкрит" in text -> StatusKind.OPEN
                "ускладн" in text || "обмеж" in text || "частков" in text -> StatusKind.RESTRICTED
                else -> StatusKind.UNKNOWN
            }
        }
    }

    /** What makes two answers about one location "the same state" for the history. */
    private fun Location.stateKey() = listOf(statusId.toString(), status.trim(), direction?.trim(), detourDescription?.trim(), comm?.trim())

    /**
     * Changes between the previous and the new list, in the new list's order. A location that is
     * new (or everything, on the very first answer) gets an entry with a null "from" state.
     * Locations that disappeared are ignored.
     */
    fun diff(old: List<Location>?, new: List<Location>, now: Long): List<HistoryEntry> {
        val previous = old.orEmpty().associateBy { it.id }
        return new.mapNotNull { current ->
            val before = previous[current.id]
            if (before != null && before.stateKey() == current.stateKey()) return@mapNotNull null
            HistoryEntry(
                locationId = current.id,
                location = current.location,
                fromStatusId = before?.statusId,
                fromStatus = before?.status,
                toStatusId = current.statusId,
                toStatus = current.status,
                direction = current.direction,
                detourDescription = current.detourDescription,
                comm = current.comm,
                updateDate = current.updateDate,
                detectedAt = now,
            )
        }
    }

    /** Newest batch first (a batch keeps the server's order), capped. */
    fun appendHistory(history: List<HistoryEntry>, changes: List<HistoryEntry>): List<HistoryEntry> =
        (changes + history).take(HISTORY_LIMIT)

    /** Delay before the next poll: the normal period, or a growing pause after failures. */
    fun nextDelayMs(consecutiveFailures: Int): Long {
        if (consecutiveFailures <= 0) return FOREGROUND_PERIOD_MS
        val shift = min(consecutiveFailures - 1, 10)
        return min(FIRST_RETRY_MS shl shift, MAX_RETRY_MS)
    }

    /** True when the change is worth a notification (not the very first sighting). */
    fun isNotifiable(entry: HistoryEntry): Boolean =
        entry.fromStatusId != null && kindOf(entry.fromStatusId, entry.fromStatus) != kindOf(entry.toStatusId, entry.toStatus)
}
