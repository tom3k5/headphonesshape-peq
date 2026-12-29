package io.github.tom3k5.headphonesshapepeq.model

import android.content.Context
import androidx.core.content.edit
import io.github.tom3k5.headphonesshapepeq.core.AutoEqTargets
import io.github.tom3k5.headphonesshapepeq.core.SimulationTargetDelta
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** Reuses a user-confirmed target difference for the same pair of OPRA presets. */
object SimulationTargetStore {
    private const val PREFS = "simulation_target_deltas"
    private val json = Json { ignoreUnknownKeys = true }

    private fun key(a: String, b: String) = "${a.length}:$a$b"

    fun valid(delta: SimulationTargetDelta): Boolean =
        delta.db.size in setOf(AutoEqTargets.GRID_POINTS, AutoEqTargets.EVALUATION_GRID.size) &&
            delta.db.all { it.isFinite() } && delta.attribution.isNotBlank()

    fun load(context: Context, a: String, b: String): SimulationTargetDelta? {
        if (a == b) return null
        val reverse = a > b
        val k = if (reverse) key(b, a) else key(a, b)
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(k, null) ?: return null
        val stored = runCatching { json.decodeFromString<SimulationTargetDelta>(raw) }.getOrNull()
            ?.takeIf(::valid) ?: return null
        return if (reverse) stored.copy(db = stored.db.map { -it }) else stored
    }

    fun save(context: Context, a: String, b: String, delta: SimulationTargetDelta) {
        require(a != b && valid(delta))
        val reverse = a > b
        val k = if (reverse) key(b, a) else key(a, b)
        val stored = if (reverse) delta.copy(db = delta.db.map { -it }) else delta
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit { putString(k, json.encodeToString(stored)) }
    }

    fun remove(context: Context, a: String, b: String) {
        val k = if (a > b) key(b, a) else key(a, b)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit { remove(k) }
    }
}
