package devpaul.business.piensarapido.challenge

import android.content.Context
import android.util.AttributeSet
import android.widget.LinearLayout
import androidx.core.view.ViewCompat
import com.google.android.material.slider.Slider
import com.google.android.material.switchmaterial.SwitchMaterial
import devpaul.business.piensarapido.R
import kotlin.math.round

class BossAudioSettingsView(context: Context, attrs: AttributeSet? = null) : LinearLayout(context, attrs) {
    init {
        orientation = VERTICAL
        val padding = context.mapDp(16f).toInt(); setPadding(padding, padding, padding, padding)
        background = context.mapPanel(context.mapColor(R.color.design_surface), 20f, context.mapColor(R.color.design_outline))
        val preferences = BossAudioPreferences(context)
        addView(context.mapText(context.getString(R.string.boss_audio_title), 16f, true).apply {
            ViewCompat.setAccessibilityHeading(this, true)
        }, LayoutParams(-1, -2))
        addView(context.mapText(context.getString(R.string.boss_audio_subtitle), 12f, tint = context.mapColor(R.color.design_muted)), LayoutParams(-1, -2).apply { topMargin = padding / 2 })
        fun control(label: Int, switchId: Int, sliderId: Int, enabled: Boolean, volume: Float, toggle: (Boolean) -> Unit, change: (Float) -> Unit) {
            val slider = Slider(context).apply {
                id = sliderId; valueFrom = 0f; valueTo = 100f; stepSize = 5f
                value = (round(volume * 20f) * 5f).coerceIn(0f, 100f)
                isEnabled = enabled; contentDescription = context.getString(label)
                setLabelFormatter { context.getString(R.string.boss_audio_percent, it.toInt()) }
                addOnChangeListener { _, value, fromUser -> if (fromUser) change(value / 100f) }
            }
            addView(SwitchMaterial(context).apply {
                id = switchId; text = context.getString(label); textSize = 14f
                setTextColor(context.mapColor(R.color.design_ink)); minimumHeight = context.mapDp(48f).toInt()
                isChecked = enabled
                setOnCheckedChangeListener { _, checked -> toggle(checked); slider.isEnabled = checked }
            }, LayoutParams(-1, -2).apply { topMargin = padding / 2 })
            addView(slider, LayoutParams(-1, context.mapDp(48f).toInt()))
        }
        control(R.string.boss_audio_music, R.id.boss_music_enabled, R.id.boss_music_volume, preferences.musicEnabled, preferences.musicVolume,
            { preferences.musicEnabled = it }, { preferences.musicVolume = it })
        control(R.string.boss_audio_effects, R.id.boss_effects_enabled, R.id.boss_effects_volume, preferences.effectsEnabled, preferences.effectsVolume,
            { preferences.effectsEnabled = it }, { preferences.effectsVolume = it })
    }
}
