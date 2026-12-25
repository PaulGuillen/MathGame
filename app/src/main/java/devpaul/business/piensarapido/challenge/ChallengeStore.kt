package devpaul.business.piensarapido.challenge

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class ChallengeStore(context: Context, private val identity: String) {
    private val prefs = context.getSharedPreferences("challenge_campaign_v1", Context.MODE_PRIVATE)
    fun load(): Progress = synchronized(lock) {
        val json = JSONObject(prefs.getString(identity, "{}") ?: "{}")
        val rows = json.optJSONObject("best") ?: JSONObject()
        val best = rows.keys().asSequence().associate { key ->
            val row = rows.getJSONObject(key)
            key.toInt() to Best(row.getInt("stars"), row.getInt("score"))
        }
        val chests = json.optJSONArray("chests") ?: JSONArray()
        Progress(best, (0 until chests.length()).map { chests.getInt(it) }.toSet())
    }
    fun record(id: Int, stars: Int, score: Int): Progress = update { it.record(id, stars, score) }
    fun claim(id: Int): Progress = update { it.claim(id) }
    private fun update(transform: (Progress) -> Progress): Progress = synchronized(lock) {
        val updated = transform(load())
        val best = JSONObject()
        updated.best.forEach { (id, row) -> best.put(id.toString(), JSONObject().put("stars", row.stars).put("score", row.score)) }
        check(prefs.edit().putString(identity, JSONObject().put("best", best).put("chests", JSONArray(updated.chests.toList())).toString()).commit()) { "No se pudo guardar el progreso. Reintenta." }
        updated
    }
    var scroll: Int
        get() = prefs.getInt("scroll:$identity", -1)
        set(value) { prefs.edit().putInt("scroll:$identity", value).apply() }
    companion object { private val lock = Any() }
}
