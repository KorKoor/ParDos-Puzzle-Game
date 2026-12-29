package com.korkoor.pardos.data.local

import android.content.Context
import com.korkoor.pardos.domain.garden.Companion
import com.korkoor.pardos.domain.garden.Garden

/** Guardianes recuperados, compañero elegido, vínculo y lo que ya se leyó de la historia. */
class GardenStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("pardos_garden", Context.MODE_PRIVATE)

    val recovered: Set<String> get() = prefs.getStringSet("recovered", emptySet()).orEmpty()

    /** Devuelve true si este guardián es nuevo en el jardín. */
    fun recover(name: String): Boolean {
        val now = recovered
        if (name in now) return false
        prefs.edit().putStringSet("recovered", HashSet(now) + name).apply()
        return true
    }

    var companion: Companion
        get() = Companion.entries.firstOrNull { it.name == prefs.getString("companion", null) } ?: Companion.BUNNY
        set(value) = prefs.edit().putString("companion", value.name).apply()

    fun bond(c: Companion): Int = Garden.bond(prefs.getInt("bond_${c.name}", 0))

    fun addStageTogether() {
        val key = "bond_${companion.name}"
        prefs.edit().putInt(key, prefs.getInt(key, 0) + 1).apply()
    }

    /** Páginas de la historia ya leídas (por su número de semillas). */
    var readUpTo: Int
        get() = prefs.getInt("story", -1)
        set(value) = prefs.edit().putInt("story", value).apply()
}
