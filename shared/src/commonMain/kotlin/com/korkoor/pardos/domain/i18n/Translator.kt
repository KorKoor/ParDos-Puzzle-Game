package com.korkoor.pardos.domain.i18n

/**
 * Traduce los textos del juego, que están escritos en español en el código. El diccionario va de la frase en español a la
 * frase traducida; las partes variables se escriben {0}, {1}... Lo que no está en el diccionario se deja como está.
 */
class Translator(dictionary: Map<String, String>) {
    private class Pattern(val regex: Regex, val order: List<Int>, val target: String, val weight: Int)

    private val exact = HashMap<String, String>()
    private val upper = HashMap<String, String>()
    private val patterns = ArrayList<Pattern>()
    private val cache = HashMap<String, String>()
    private val hole = Regex("\\{(\\d+)\\}")

    init {
        for ((source, target) in dictionary) {
            if (!hole.containsMatchIn(source)) {
                exact[source] = target
                upper[source.uppercase()] = target.uppercase()
                continue
            }
            val literal = hole.replace(source, "")
            // Un patrón sin apenas palabras fijas encajaría con cualquier cosa
            if (literal.count { it.isLetter() } < 2) continue
            val order = ArrayList<Int>()
            val body = StringBuilder()
            var last = 0
            for (match in hole.findAll(source)) {
                body.append(Regex.escape(source.substring(last, match.range.first))).append("([\\s\\S]*?)")
                order.add(match.groupValues[1].toInt())
                last = match.range.last + 1
            }
            body.append(Regex.escape(source.substring(last)))
            patterns.add(Pattern(Regex("^$body$"), order, target, literal.length))
        }
        // Primero los patrones más específicos
        patterns.sortByDescending { it.weight }
    }

    fun translate(text: String): String {
        if (text.isEmpty()) return text
        exact[text]?.let { return it }
        cache[text]?.let { return it }
        val result = resolve(text, 0)
        if (cache.size > 3000) cache.clear()
        cache[text] = result
        return result
    }

    private fun resolve(text: String, depth: Int): String {
        exact[text]?.let { return it }
        if (depth > 3 || text.none { it.isLetter() }) return text
        if (text == text.uppercase()) upper[text]?.let { return it }
        for (p in patterns) {
            val match = p.regex.find(text) ?: continue
            val values = HashMap<Int, String>()
            p.order.forEachIndexed { i, n -> values[n] = resolve(match.groupValues[i + 1], depth + 1) }
            return hole.replace(p.target) { values[it.groupValues[1].toInt()] ?: it.value }
        }
        if ('\n' in text) return text.split('\n').joinToString("\n") { resolve(it, depth + 1) }
        if ("  " in text) return text.split("  ").joinToString("  ") { resolve(it, depth + 1) }
        // "Algo · otra cosa": cada parte por separado
        if (" · " in text) return text.split(" · ").joinToString(" · ") { resolve(it, depth + 1) }
        return text
    }
}
