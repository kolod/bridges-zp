package io.github.kolod.bridgeszp

import kotlinx.serialization.Serializable

/**
 * Response of `GET https://digital.zp.gov.ua/hub/api/traffic/locations`, the public endpoint the
 * "Цифрове Запоріжжя" app reads for its road-traffic screen. Only the bridges and the
 * DniproHES dam are listed there; the app's other notifications (alerts, news) need an account
 * and are deliberately not used.
 */
@Serializable
data class TrafficResponse(
    val widgetStatus: String? = null,
    val items: List<Location> = emptyList(),
)

@Serializable
data class Location(
    val id: Int,
    val location: String,
    val statusId: Int,
    val status: String = "",
    val direction: String? = null,
    val detourDescription: String? = null,
    val comm: String? = null,
    /** Server-local time the status was set, "dd.MM.yyyy HH:mm". */
    val updateDate: String? = null,
)

/** The last good answer of the server, kept on disk so it is shown at once on the next start. */
@Serializable
data class Snapshot(
    val locations: List<Location>,
    /** When this content was first received (epoch ms). */
    val receivedAt: Long,
    val etag: String? = null,
)

/** One status change of one location, as noticed by this app. */
@Serializable
data class HistoryEntry(
    val locationId: Int,
    val location: String,
    /** Null when the location was seen for the first time. */
    val fromStatusId: Int?,
    val fromStatus: String?,
    val toStatusId: Int,
    val toStatus: String,
    val direction: String? = null,
    val detourDescription: String? = null,
    val comm: String? = null,
    val updateDate: String? = null,
    /** When this app noticed the change (epoch ms). */
    val detectedAt: Long,
)

@Serializable
data class StoredState(
    val snapshot: Snapshot? = null,
    /** Newest first. */
    val history: List<HistoryEntry> = emptyList(),
    /** Last time the server answered at all, 200 or 304 (epoch ms). */
    val lastCheckAt: Long? = null,
)

enum class StatusKind { CLOSED, RESTRICTED, OPEN, UNKNOWN }
