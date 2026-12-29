package com.korkoor.pardos

import com.korkoor.pardos.domain.events.NewYear
import com.korkoor.pardos.domain.retention.Civil
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class NewYearTest {
    private fun day(y: Int, m: Int, d: Int) = Civil.toEpochDay(y, m, d)

    @Test fun windowCrossesTheYear() {
        assertFalse(NewYear.isWindow(day(2026, 12, 28)))
        assertTrue(NewYear.isWindow(day(2026, 12, 29)))
        assertTrue(NewYear.isWindow(day(2027, 1, 10)))
        assertFalse(NewYear.isWindow(day(2027, 1, 11)))
        assertEquals(2027, NewYear.celebratedYear(day(2026, 12, 31)))
        assertEquals(2027, NewYear.celebratedYear(day(2027, 1, 1)))
    }

    @Test fun twelveBellsAreAllReachableByWinning() {
        assertEquals((1..12).toList(), NewYear.bells.map { it.number })
        var p = NewYear.Progress()
        assertFalse(NewYear.bells.any { it.done(p) })
        repeat(20) { p = p.afterWin(stars = 3, merges = 30, maxTile = 256, daily = it == 0, boss = it == 1) }
        assertTrue(NewYear.bells.all { it.done(p) }, "con 20 victorias buenas se completan las 12")
        assertEquals(20, NewYear.bells.last().value(p))
    }
}
