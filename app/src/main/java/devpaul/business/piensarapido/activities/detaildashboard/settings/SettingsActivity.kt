package devpaul.business.piensarapido.activities.detaildashboard.settings

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import devpaul.business.piensarapido.R
import devpaul.business.piensarapido.ui.shell.SettingsFragment

class SettingsActivity : AppCompatActivity() {
    override fun onCreate(state: Bundle?) {
        super.onCreate(state); setContentView(R.layout.activity_settings)
        if (state == null) supportFragmentManager.beginTransaction()
            .replace(R.id.legacy_settings_container, SettingsFragment()).commit()
    }
}
