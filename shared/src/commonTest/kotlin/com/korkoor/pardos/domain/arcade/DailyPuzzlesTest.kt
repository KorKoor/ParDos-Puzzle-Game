package com.korkoor.pardos.domain.arcade

import com.korkoor.pardos.domain.logic.Direction
import kotlin.test.Test
import kotlin.test.assertEquals

class DailyPuzzlesTest {
    @Test
    fun sixtyDaysHaveExactlyOneAnswerEach() {
        for (day in 20_800L until 20_860L) repeat(DailyPuzzles.COUNT) { i ->
            val p = DailyPuzzles.puzzle(day, i)
            val start = Arcade.start(ArcadeMode.PUZZLE, p.spec, 1)
            assertEquals(1, Direction.entries.count { Arcade.solve(p, start, it).status == ArcadeStatus.WON }, "día $day, $i")
        }
    }

    @Test
    fun streakCoinsAndDayChange() {
        var p = DailyProgress()
        var coins = 0
        repeat(4) { val r = DailyPuzzles.record(p, 10, true); p = r.first; coins += r.second }
        assertEquals("111", p.marks)
        assertEquals(1, p.streak)
        assertEquals(60, coins)
        assertEquals("", DailyPuzzles.on(p, 11).marks)
        assertEquals(1, DailyPuzzles.on(p, 11).streak)
        assertEquals(0, DailyPuzzles.on(p, 12).streak)
    }
}
