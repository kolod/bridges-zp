package io.github.kolod.bridgeszp

/** Where the bridge statuses come from. Replaced by a fake in tests. */
interface TrafficSource {
    /** Sends `If-None-Match: [etag]` when given. Throws on network or HTTP errors. */
    suspend fun fetch(etag: String?): FetchResult
}

sealed interface FetchResult {
    data object NotModified : FetchResult
    data class Fresh(val body: String, val etag: String?) : FetchResult
}

/** Persists [StoredState]. Replaced by an in-memory store in tests. */
interface StateStore {
    fun load(): StoredState
    fun save(state: StoredState)
}
