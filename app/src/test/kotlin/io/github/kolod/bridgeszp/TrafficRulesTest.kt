package io.github.kolod.bridgeszp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TrafficRulesTest {

    @Test
    fun parsesTheLiveServerAnswer() {
        val response = TrafficRules.parse(Fixtures.LIVE)
        assertEquals("Перекрито", response.widgetStatus)
        assertEquals(5, response.items.size)
        val dam = response.items.first()
        assertEquals(1, dam.id)
        assertEquals("ДніпроГЕС", dam.location)
        assertEquals(1, dam.statusId)
        assertEquals("10.12.2026 13:16", dam.updateDate)
        assertNull(dam.direction)
    }

    @Test
    fun toleratesUnknownFieldsAndNulls() {
        val response = TrafficRules.parse(
            """{"items":[{"id":9,"location":"Новий міст","statusId":2,"status":null,"extra":{"a":1}}],"more":true}""",
        )
        assertEquals("", response.items.single().status)
    }

    @Test
    fun kindsFromIdsAndFromText() {
        assertEquals(StatusKind.CLOSED, TrafficRules.kindOf(1, ""))
        assertEquals(StatusKind.RESTRICTED, TrafficRules.kindOf(2, ""))
        assertEquals(StatusKind.OPEN, TrafficRules.kindOf(3, ""))
        assertEquals(StatusKind.CLOSED, TrafficRules.kindOf(7, "Рух ПЕРЕКРИТО"))
        assertEquals(StatusKind.OPEN, TrafficRules.kindOf(7, "рух відкрито"))
        assertEquals(StatusKind.UNKNOWN, TrafficRules.kindOf(7, "щось інше"))
    }

    @Test
    fun firstAnswerRecordsEveryLocationAsFirstSeen() {
        val items = TrafficRules.parse(Fixtures.LIVE).items
        val changes = TrafficRules.diff(null, items, now = 100)
        assertEquals(items.map { it.id }, changes.map { it.locationId })
        assertTrue(changes.all { it.fromStatusId == null && it.detectedAt == 100L })
        assertFalse(changes.any(TrafficRules::isNotifiable))
    }

    @Test
    fun sameStateIsNoChangeEvenWithANewUpdateDate() {
        val items = TrafficRules.parse(Fixtures.LIVE).items
        val touched = items.map { it.copy(updateDate = "15.12.2026 12:00") }
        assertTrue(TrafficRules.diff(items, touched, now = 1).isEmpty())
    }

    @Test
    fun closingABridgeIsANotifiableChange() {
        val items = TrafficRules.parse(Fixtures.LIVE).items
        val closed = items.map { if (it.id == 2) it.copy(statusId = 1, status = "рух перекрито", updateDate = "15.12.2026 12:00") else it }
        val change = TrafficRules.diff(items, closed, now = 5).single()
        assertEquals("Арковий міст", change.location)
        assertEquals(3, change.fromStatusId)
        assertEquals(1, change.toStatusId)
        assertEquals("15.12.2026 12:00", change.updateDate)
        assertTrue(TrafficRules.isNotifiable(change))
    }

    @Test
    fun aNewCommentIsRecordedButNotNotified() {
        val items = TrafficRules.parse(Fixtures.LIVE).items
        val commented = items.map { if (it.id == 1) it.copy(comm = "до 18:00") else it }
        val change = TrafficRules.diff(items, commented, now = 5).single()
        assertEquals("до 18:00", change.comm)
        assertFalse(TrafficRules.isNotifiable(change))
    }

    @Test
    fun historyIsNewestFirstAndCapped() {
        val entry = { t: Long -> HistoryEntry(1, "x", 1, "a", 3, "b", detectedAt = t) }
        val old = (1..TrafficRules.HISTORY_LIMIT).map { entry(it.toLong()) }
        val merged = TrafficRules.appendHistory(old, listOf(entry(5000), entry(5001)))
        assertEquals(TrafficRules.HISTORY_LIMIT, merged.size)
        assertEquals(listOf(5000L, 5001L, 1L), merged.take(3).map { it.detectedAt })
    }

    @Test
    fun retryDelaysGrowAndStayBounded() {
        assertEquals(TrafficRules.FOREGROUND_PERIOD_MS, TrafficRules.nextDelayMs(0))
        assertEquals(15_000L, TrafficRules.nextDelayMs(1))
        assertEquals(30_000L, TrafficRules.nextDelayMs(2))
        assertEquals(600_000L, TrafficRules.nextDelayMs(50))
    }
}
