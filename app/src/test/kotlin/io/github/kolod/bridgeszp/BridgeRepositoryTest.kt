package io.github.kolod.bridgeszp

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class BridgeRepositoryTest {

    private class MemoryStore(var saved: StoredState = StoredState()) : StateStore {
        var saves = 0
        override fun load() = saved
        override fun save(state: StoredState) {
            saved = state
            saves++
        }
    }

    private class FakeSource : TrafficSource {
        val requests = mutableListOf<String?>()
        var next: suspend () -> FetchResult = { FetchResult.Fresh(Fixtures.LIVE, "e1") }
        override suspend fun fetch(etag: String?): FetchResult {
            requests += etag
            return next()
        }
    }

    private var now = 1_000L

    private fun TestScope.repository(source: TrafficSource, store: StateStore) =
        BridgeRepository(source, store, backgroundScope, clock = { now })

    @Test
    fun storedStateIsAvailableBeforeAnyRequest() = runTest {
        val cached = StoredState(snapshot = Snapshot(TrafficRules.parse(Fixtures.LIVE).items, 1, "e0"), lastCheckAt = 1)
        val source = FakeSource()
        val repo = repository(source, MemoryStore(cached))
        assertEquals(5, repo.state.value.snapshot!!.locations.size)
        assertTrue(source.requests.isEmpty())
    }

    @Test
    fun firstAnswerIsSavedWithItsEtagAndFirstSeenHistory() = runTest {
        val store = MemoryStore()
        val repo = repository(FakeSource(), store)
        val result = repo.refresh() as RefreshResult.Success
        assertEquals(5, result.changes.size)
        assertEquals("e1", store.saved.snapshot!!.etag)
        assertEquals(5, store.saved.history.size)
        assertEquals(now, store.saved.lastCheckAt)
    }

    @Test
    fun notModifiedOnlyMovesTheCheckTime() = runTest {
        val store = MemoryStore()
        val source = FakeSource()
        val repo = repository(source, store)
        repo.refresh()
        now = 2_000
        source.next = { FetchResult.NotModified }
        val result = repo.refresh() as RefreshResult.Success
        assertTrue(result.changes.isEmpty())
        assertEquals(listOf(null, "e1"), source.requests)
        assertEquals(2_000L, store.saved.lastCheckAt)
        assertEquals(1_000L, store.saved.snapshot!!.receivedAt)
        assertEquals(5, store.saved.history.size)
    }

    @Test
    fun aClosureIsAddedOnTopOfTheHistory() = runTest {
        val store = MemoryStore()
        val source = FakeSource()
        val repo = repository(source, store)
        repo.refresh()
        now = 3_000
        source.next = { FetchResult.Fresh(Fixtures.ARCH_CLOSED, "e2") }
        val change = (repo.refresh() as RefreshResult.Success).changes.single()
        assertEquals("Арковий міст", change.location)
        assertEquals(change, store.saved.history.first())
        assertEquals(3_000L, store.saved.snapshot!!.receivedAt)
    }

    @Test
    fun failureKeepsTheCachedData() = runTest {
        val store = MemoryStore()
        val source = FakeSource()
        val repo = repository(source, store)
        repo.refresh()
        val before = store.saved
        source.next = { throw IOException("timeout") }
        val result = repo.refresh()
        assertTrue(result is RefreshResult.Failure)
        assertEquals(before, repo.state.value)
        assertEquals(1, store.saves)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun concurrentCallersShareOneRequest()= runTest(StandardTestDispatcher()) {
        val gate = CompletableDeferred<Unit>()
        val source = FakeSource().apply { next = { gate.await(); FetchResult.Fresh(Fixtures.LIVE, "e1") } }
        val repo = repository(source, MemoryStore())
        val first = async { repo.refresh() }
        val second = async { repo.refresh() }
        runCurrent()
        assertTrue(repo.refreshing.value)
        gate.complete(Unit)
        assertNotNull(first.await())
        assertEquals(first.await(), second.await())
        assertEquals(1, source.requests.size)
    }
}
