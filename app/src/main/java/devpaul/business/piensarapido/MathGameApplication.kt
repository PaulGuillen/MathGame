package devpaul.business.piensarapido

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate

class MathGameApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        AppCompatDelegate.setDefaultNightMode(
            getSharedPreferences(
                "appearance",
                MODE_PRIVATE
            ).getInt("mode", AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
        )
    }
}
