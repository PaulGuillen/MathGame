package devpaul.business.piensarapido.activities

import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.core.content.ContextCompat
import android.content.res.Configuration
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.WindowCompat
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.bottomnavigation.BottomNavigationView
import devpaul.business.piensarapido.R
import devpaul.business.piensarapido.ui.shell.HomeFragment
import devpaul.business.piensarapido.ui.shell.ChallengeFragment
import devpaul.business.piensarapido.ui.shell.NewsFragment
import devpaul.business.piensarapido.ui.shell.SettingsFragment

class MainActivity : AppCompatActivity() {
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        setContentView(R.layout.activity_main)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        WindowCompat.setDecorFitsSystemWindows(window, true)
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
        window.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS or WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION)
        window.statusBarColor = ContextCompat.getColor(this, R.color.design_surface)
        window.navigationBarColor = ContextCompat.getColor(this, R.color.design_surface)
        window.decorView.post {
            WindowInsetsControllerCompat(window, window.decorView).apply {
                val light =
                    resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK != Configuration.UI_MODE_NIGHT_YES
                isAppearanceLightStatusBars = light
                isAppearanceLightNavigationBars = light
            }
        }
        val toolbar = findViewById<MaterialToolbar>(R.id.section_toolbar)
        val nav = findViewById<BottomNavigationView>(R.id.bottom_navigation)
        nav.setOnItemSelectedListener { item ->
            toolbar.title = item.title
            val fragment: Fragment = when (item.itemId) {
                R.id.nav_challenge -> ChallengeFragment()
                R.id.nav_news -> NewsFragment()
                R.id.nav_settings -> SettingsFragment()
                else -> HomeFragment()
            }
            supportFragmentManager.beginTransaction().replace(R.id.shell_content, fragment).commit()
            true
        }
        if (state == null) nav.selectedItemId = intent.getIntExtra("tab", R.id.nav_home)
        toolbar.title = nav.menu.findItem(nav.selectedItemId).title
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (nav.selectedItemId != R.id.nav_home) nav.selectedItemId = R.id.nav_home
                else if (supportFragmentManager.findFragmentByTag("logout") == null) LogoutDialogFragment().show(
                    supportFragmentManager,
                    "logout"
                )
            }
        })
    }
}
