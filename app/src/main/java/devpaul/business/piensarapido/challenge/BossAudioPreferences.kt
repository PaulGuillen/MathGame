package devpaul.business.piensarapido.challenge

import android.content.Context
import android.content.SharedPreferences

/** Independent, device-local controls for boss music and effects. Home audio is untouched. */
class BossAudioPreferences(context: Context) {
    internal val preferences = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)
    var musicEnabled: Boolean
        get() = preferences.getBoolean("music_enabled", true)
        set(value) { preferences.edit().putBoolean("music_enabled", value).apply() }
    var effectsEnabled: Boolean
        get() = preferences.getBoolean("effects_enabled", true)
        set(value) { preferences.edit().putBoolean("effects_enabled", value).apply() }
    var musicVolume: Float
        get() = preferences.getFloat("music_volume", .20f).coerceIn(0f, 1f)
        set(value) { preferences.edit().putFloat("music_volume", value.coerceIn(0f, 1f)).apply() }
    var effectsVolume: Float
        get() = preferences.getFloat("effects_volume", .65f).coerceIn(0f, 1f)
        set(value) { preferences.edit().putFloat("effects_volume", value.coerceIn(0f, 1f)).apply() }
    fun observe(listener: SharedPreferences.OnSharedPreferenceChangeListener) = preferences.registerOnSharedPreferenceChangeListener(listener)
    fun removeObserver(listener: SharedPreferences.OnSharedPreferenceChangeListener) = preferences.unregisterOnSharedPreferenceChangeListener(listener)

    companion object { const val FILE = "boss_audio" }
}
