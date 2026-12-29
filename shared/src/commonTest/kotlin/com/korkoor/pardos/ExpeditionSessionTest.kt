package com.korkoor.pardos

import com.korkoor.pardos.domain.session.ExpeditionSession
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ExpeditionSessionTest {
    @Test
    fun aRunCanBeSavedAndResumed() {
        val s = ExpeditionSession()
        s.open("", "TURTLE", 0, 7)
        repeat(8) { s.move(it % 4) }
        val saved = s.saved()
        val other = ExpeditionSession()
        other.open(saved, "BUNNY", 0, 99)
        assertEquals(saved, other.saved())
        assertTrue(other.snapshot().contains("\"lives\":"))
    }

    @Test
    fun undoGoesBackOneMove() {
        val s = ExpeditionSession()
        s.open("", "BUNNY", 0, 3)
        val start = s.saved()
        var dir = 0
        while (s.saved() == start) s.move(dir++)
        s.undo()
        assertEquals(start.substringAfter('|').substringBefore('|'), s.saved().substringAfter('|').substringBefore('|'))
    }

    @Test
    fun theGardenListsItsPieces() {
        val json = ExpeditionSession().garden(30, "Uno|Dos", "BUNNY:12")
        assertTrue(json.contains("\"bond\":2") && json.contains("\"name\":\"Dos\""), json)
    }
}
