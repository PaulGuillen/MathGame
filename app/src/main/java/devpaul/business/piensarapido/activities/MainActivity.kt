package devpaul.business.piensarapido.activities

import android.os.Build
import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import android.view.View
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
import devpaul.business.piensarapido.challenge.ExploreWorldsActivity
import devpaul.business.piensarapido.ui.shell.HomeFragment
import devpaul.business.piensarapido.ui.shell.ChallengeFragment
import devpaul.business.piensarapido.ui.shell.StatsFragment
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
        val defaultNavBackground = nav.itemBackground
        nav.setOnItemSelectedListener { item ->
            val challenge = item.itemId == R.id.nav_challenge
            (toolbar.parent as View).visibility = if (challenge) View.GONE else View.VISIBLE
            nav.itemBackground = if (challenge) ContextCompat.getDrawable(this, R.drawable.challenge_nav_item) else defaultNavBackground
            window.statusBarColor = ContextCompat.getColor(this, if (challenge) R.color.challenge_map_paper else R.color.design_surface)
            toolbar.title =
                if (item.itemId == R.id.nav_stats) getString(R.string.stats_title) else item.title
            val fragment: Fragment = when (item.itemId) {
                R.id.nav_challenge -> ChallengeFragment()
                R.id.nav_stats -> StatsFragment()
                R.id.nav_settings -> SettingsFragment()
                else -> HomeFragment()
            }
            if (supportFragmentManager.findFragmentById(R.id.shell_content)?.javaClass != fragment.javaClass) {
                supportFragmentManager.beginTransaction().replace(R.id.shell_content, fragment)
                    .commit()
            }
            true
        }
        nav.selectedItemId =
            state?.getInt("selected_tab", R.id.nav_home) ?: intent.getIntExtra("tab", R.id.nav_home)
        toolbar.title =
            if (nav.selectedItemId == R.id.nav_stats) getString(R.string.stats_title) else nav.menu.findItem(
                nav.selectedItemId
            ).title
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (nav.selectedItemId != R.id.nav_home) nav.selectedItemId = R.id.nav_home
                else if (supportFragmentManager.findFragmentByTag("logout") == null) LogoutDialogFragment().show(
                    supportFragmentManager,
                    "logout"
                )
            }
        })
        if (state == null) navigateToChallengeWorld(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        navigateToChallengeWorld(intent)
    }

    private fun navigateToChallengeWorld(intent: Intent) {
        if (!intent.hasExtra(ExploreWorldsActivity.EXTRA_WORLD)) return
        val world = intent.getIntExtra(ExploreWorldsActivity.EXTRA_WORLD, -1)
        window.decorView.post {
            findViewById<BottomNavigationView>(R.id.bottom_navigation).selectedItemId = R.id.nav_challenge
            supportFragmentManager.executePendingTransactions()
            (supportFragmentManager.findFragmentById(R.id.shell_content) as? ChallengeFragment)?.showWorld(world)
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putInt(
            "selected_tab",
            findViewById<BottomNavigationView>(R.id.bottom_navigation).selectedItemId
        )
        super.onSaveInstanceState(outState)
    }
}
