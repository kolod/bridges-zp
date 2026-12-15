package io.github.kolod.bridgeszp

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

sealed interface RefreshResult {
    /** The server answered; [changes] are the new history entries (empty on 304 or no change). */
    data class Success(val changes: List<HistoryEntry>) : RefreshResult
    data class Failure(val error: Throwable) : RefreshResult
}

/**
 * The single source of truth. The stored state is loaded at creation, so the last answer is on
 * screen before any request. Concurrent callers (the screen and the background worker) share
 * one request in flight instead of sending their own.
 */
class BridgeRepository(
    private val source: TrafficSource,
    private val store: StateStore,
    private val scope: CoroutineScope,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private val _state = MutableStateFlow(store.load())
    val state: StateFlow<StoredState> = _state.asStateFlow()

    private val _refreshing = MutableStateFlow(false)
    val refreshing: StateFlow<Boolean> = _refreshing.asStateFlow()

    private val lock = Any()
    private var inFlight: Deferred<RefreshResult>? = null

    suspend fun refresh(): RefreshResult {
        val request = synchronized(lock) {
            inFlight?.takeIf { it.isActive } ?: scope.async { doRefresh() }.also { inFlight = it }
        }
        return request.await()
    }

    private suspend fun doRefresh(): RefreshResult {
        _refreshing.value = true
        try {
            val current = _state.value
            val etag = current.snapshot?.etag
            val result = source.fetch(etag)
            val now = clock()
            val changes = when (result) {
                FetchResult.NotModified -> {
                    // A 304 is only valid for what we hold; without a snapshot it means nothing.
                    _state.update { it.copy(lastCheckAt = now) }
                    emptyList()
                }
                is FetchResult.Fresh -> {
                    val items = TrafficRules.parse(result.body).items
                    val changes = TrafficRules.diff(current.snapshot?.locations, items, now)
                    // Same content under a new ETag keeps its original receipt time.
                    val receivedAt = current.snapshot?.takeIf { changes.isEmpty() }?.receivedAt ?: now
                    _state.update {
                        it.copy(
                            snapshot = Snapshot(
                                locations = items,
                                receivedAt = receivedAt,
                                etag = result.etag,
                            ),
                            history = TrafficRules.appendHistory(it.history, changes),
                            lastCheckAt = now,
                        )
                    }
                    changes
                }
            }
            store.save(_state.value)
            return RefreshResult.Success(changes)
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            return RefreshResult.Failure(e)
        } finally {
            _refreshing.value = false
        }
    }
}
