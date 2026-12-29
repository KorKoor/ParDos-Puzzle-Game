package com.korkoor.pardos.domain.i18n

import kotlin.test.Test
import kotlin.test.assertEquals

class TranslatorTest {
    private val t = Translator(
        mapOf(
            "Jugar" to "Play", "Cofre" to "Chest", "Te faltan {0} estrellas" to "{0} stars to go",
            "{0} de {1}" to "{0} of {1}", "Nivel {0}" to "Level {0}", "Premio: {0}" to "Prize: {0}", "{0} {1}" to "nunca"
        )
    )

    @Test
    fun exactPatternsUppercaseAndParts() {
        assertEquals("Play", t.translate("Jugar"))
        assertEquals("PLAY", t.translate("JUGAR"))
        assertEquals("7 stars to go", t.translate("Te faltan 7 estrellas"))
        assertEquals("3 of 60", t.translate("3 de 60"))
        assertEquals("Prize: Chest", t.translate("Premio: Cofre"))
        assertEquals("Level 4 · Play", t.translate("Nivel 4 · Jugar"))
        assertEquals("Sin traducir", t.translate("Sin traducir"))
    }
}
