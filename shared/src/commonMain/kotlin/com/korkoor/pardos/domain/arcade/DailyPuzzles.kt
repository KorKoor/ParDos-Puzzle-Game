package com.korkoor.pardos.domain.arcade

/**
 * Los tres acertijos del día: los mismos para todo el mundo, de fácil a difícil y con un solo intento cada uno.
 * [marks] guarda lo jugado hoy ('1' acertado, '0' fallado) y [streak] los días seguidos terminando los tres.
 */
data class DailyProgress(val day: Long = 0, val marks: String = "", val streak: Int = 0, val lastDone: Long = 0)

object DailyPuzzles {
    const val COUNT = 3
    const val COINS_EACH = 15
    const val COINS_PERFECT = 15
    private val LEVELS = listOf(6, 14, 24)

    fun puzzle(day: Long, index: Int): Puzzle = Arcade.puzzle(LEVELS[index], seed = 100_000 + day.toInt() * COUNT + index)

    /** El progreso visto desde [day]: al cambiar de día se vacía, y la racha se pierde si se saltó uno. */
    fun on(p: DailyProgress, day: Long): DailyProgress =
        if (p.day == day) p else DailyProgress(day, "", if (p.lastDone >= day - 1) p.streak else 0, p.lastDone)

    /** Apunta un intento y devuelve el nuevo progreso junto con las monedas ganadas. */
    fun record(p: DailyProgress, day: Long, solved: Boolean): Pair<DailyProgress, Int> {
        val today = on(p, day)
        if (today.marks.length >= COUNT) return today to 0
        val marks = today.marks + if (solved) "1" else "0"
        var coins = if (solved) COINS_EACH else 0
        if (marks.length < COUNT) return today.copy(marks = marks) to coins
        if (marks.all { it == '1' }) coins += COINS_PERFECT
        return today.copy(marks = marks, streak = today.streak + 1, lastDone = day) to coins
    }

    /** Resultado sin destripar las soluciones, para compartir. */
    fun share(p: DailyProgress): String =
        "ParDos · Acertijos del día\n" + p.marks.map { if (it == '1') "🟩" else "⬜" }.joinToString("") +
            "\n🔥 Racha de ${p.streak} días"
}
