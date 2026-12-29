package com.korkoor.pardos.i18n

import android.content.Context
import com.korkoor.pardos.domain.i18n.Translator
import org.json.JSONObject

/** Idioma del juego: español, portugués o inglés (para cualquier otro idioma del teléfono). */
object I18n {
    @Volatile private var translator: Translator? = null
    private var loaded: String? = null

    fun init(context: Context) {
        val system = context.resources.configuration.locales[0].language
        val language = if (system == "es" || system == "pt") system else "en"
        if (language == loaded) return
        loaded = language
        translator = if (language == "es") null else runCatching {
            val json = JSONObject(context.assets.open("i18n/$language.json").bufferedReader().use { it.readText() })
            val map = HashMap<String, String>(json.length())
            json.keys().forEach { map[it] = json.getString(it) }
            Translator(map)
        }.getOrNull()
    }

    fun tr(text: String): String = translator?.translate(text) ?: text
}

fun tr(text: String): String = I18n.tr(text)
