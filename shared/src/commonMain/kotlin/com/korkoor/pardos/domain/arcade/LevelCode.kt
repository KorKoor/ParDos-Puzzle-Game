package com.korkoor.pardos.domain.arcade

import com.korkoor.pardos.domain.expedition.ExKind

/**
 * Los niveles del editor viajan como un código corto que se pega en el juego, por ejemplo "PD1-47.a1#P...-x".
 * Formato: PD1-<tamaño><meta><casillas>-<control>. Casillas: '.' vacía, '#' hueco, 'O' portal, o tipo + exponente.
 */
object LevelCode {
    private const val PREFIX = "PD1-"
    private const val DIGITS = "0123456789abcdefghij"
    const val MIN_SIZE = 3
    const val MAX_SIZE = 7

    private val letters = mapOf(
        ExKind.NORMAL to 'N', ExKind.WILD to 'W', ExKind.BOMB to 'B', ExKind.ICE to 'I',
        ExKind.MAGNET to 'M', ExKind.CHAIN to 'C', ExKind.GHOST to 'G', ExKind.ROCK to 'R'
    )

    private fun checksum(body: String): Char = DIGITS[body.foldIndexed(7) { i, acc, ch -> (acc + ch.code * (i % 7 + 1)) % DIGITS.length }]

    private fun exponent(value: Int): Int = if (value <= 0) 0 else value.countTrailingZeroBits()

    fun encode(spec: BoardSpec): String {
        val byCell = spec.tiles.associateBy { it.first }
        val doors = spec.portals?.let { setOf(it.first, it.second) }.orEmpty()
        val body = buildString {
            append(spec.size)
            append(DIGITS[exponent(spec.goal)])
            for (cell in 0 until spec.size * spec.size) {
                val tile = byCell[cell]
                when {
                    cell in spec.walls -> append('#')
                    cell in doors -> append('O')
                    tile != null -> append(letters.getValue(tile.third)).append(DIGITS[exponent(tile.second)])
                    else -> append('.')
                }
            }
        }
        return PREFIX + body + "-" + checksum(body)
    }

    /** null si el código está incompleto, mal copiado o no es de ParDos. Admite espacios y texto alrededor. */
    fun decode(text: String): BoardSpec? {
        val start = text.indexOf(PREFIX)
        if (start < 0) return null
        val code = text.substring(start + PREFIX.length).takeWhile { !it.isWhitespace() }
        if (code.length < 4 || code[code.length - 2] != '-') return null
        val body = code.dropLast(2)
        if (checksum(body) != code.last()) return null
        val size = body[0].digitToIntOrNull() ?: return null
        if (size !in MIN_SIZE..MAX_SIZE) return null
        val goalExp = DIGITS.indexOf(body[1])
        if (goalExp < 0) return null
        val walls = HashSet<Int>()
        val doors = ArrayList<Int>()
        val tiles = ArrayList<Triple<Int, Int, ExKind>>()
        var i = 2
        for (cell in 0 until size * size) {
            val ch = body.getOrNull(i++) ?: return null
            when (ch) {
                '.' -> Unit
                '#' -> walls.add(cell)
                'O' -> doors.add(cell)
                else -> {
                    val kind = letters.entries.firstOrNull { it.value == ch }?.key ?: return null
                    val exp = DIGITS.indexOf(body.getOrNull(i++) ?: return null)
                    if (exp < 0) return null
                    tiles.add(Triple(cell, if (exp == 0) 0 else 1 shl exp, kind))
                }
            }
        }
        if (i != body.length || (doors.isNotEmpty() && doors.size != 2)) return null
        return BoardSpec(size, walls, if (doors.size == 2) doors[0] to doors[1] else null, if (goalExp == 0) 0 else 1 shl goalExp, tiles)
    }
}
