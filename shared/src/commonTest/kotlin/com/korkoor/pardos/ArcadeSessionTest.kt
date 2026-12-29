package com.korkoor.pardos

import com.korkoor.pardos.domain.arcade.Shape
import com.korkoor.pardos.domain.session.ArcadeSession
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ArcadeSessionTest {
    @Test
    fun everyModeStartsAndAnswersWithABoard() {
        val s = ArcadeSession()
        val all = listOf(s.startTime(1), s.startRelax(2), s.startPuzzle(3), s.startDaily(20_800, 2)) +
            Shape.entries.indices.map { s.startShape(it, 4) }
        all.forEach { assertTrue(it.startsWith("{\"size\":") && it.contains("\"tiles\":[{"), it) }
        repeat(4) { assertTrue(s.move(it).contains("\"status\"")) }
    }

    @Test
    fun aDraftTravelsThroughItsCode() {
        val s = ArcadeSession()
        s.setSize(4); s.paint(0, "number", 8); s.paint(1, "wall", 0); s.paint(2, "portal", 0); s.paint(15, "portal", 0)
        val other = ArcadeSession()
        assertTrue(other.load("juega: " + s.code()))
        assertEquals(s.editor(), other.editor())
        assertFalse(other.load("PN1-nada"))
    }

    @Test
    fun dailyProgressKeepsTheStreak() {
        val s = ArcadeSession()
        var json = s.dailyRecord(10, 0, "", 0, 0, true)
        json = s.dailyRecord(10, 10, "1", 0, 0, true)
        json = s.dailyRecord(10, 10, "11", 0, 0, true)
        assertEquals("{\"day\":10,\"marks\":\"111\",\"streak\":1,\"lastDone\":10,\"coins\":30}", json)
    }
}
