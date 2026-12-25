package devpaul.business.piensarapido

import android.annotation.SuppressLint
import android.content.Intent
import android.content.res.Configuration
import android.content.pm.ActivityInfo
import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.viewpager.widget.ViewPager
import com.google.android.material.button.MaterialButton
import devpaul.business.piensarapido.activities.login.LoginActivity
import devpaul.business.piensarapido.adapter.OnBoardingViewPagerAdapter
import devpaul.business.piensarapido.model.OnBoardingData

class OnBoardingActivity : AppCompatActivity() {
    private lateinit var pager: ViewPager
    private lateinit var step: TextView
    private lateinit var skip: TextView
    private lateinit var next: MaterialButton
    private lateinit var indicators: LinearLayout

    @SuppressLint("SourceLockedOrientationActivity")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (getSharedPreferences("pref", MODE_PRIVATE).getBoolean("isFirstTImeRun", false)) {
            openLogin()
            return
        }
        setContentView(R.layout.activity_on_boarding)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        WindowCompat.setDecorFitsSystemWindows(window, true)
        window.statusBarColor = ContextCompat.getColor(this, R.color.design_background)
        window.navigationBarColor = ContextCompat.getColor(this, R.color.design_background)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars =
                resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK != Configuration.UI_MODE_NIGHT_YES
            isAppearanceLightNavigationBars =
                resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK != Configuration.UI_MODE_NIGHT_YES
        }

        step = findViewById(R.id.onboarding_step)
        skip = findViewById(R.id.onboarding_skip)
        next = findViewById(R.id.next)
        indicators = findViewById(R.id.tab_indicator)
        pager = findViewById(R.id.screenViewPager)
        val pages = listOf(
            OnBoardingData(
                getString(R.string.onboarding_title_one),
                getString(R.string.onboarding_body_one),
                R.drawable.first_view
            ),
            OnBoardingData(
                getString(R.string.onboarding_title_two),
                getString(R.string.onboarding_body_two),
                R.drawable.second_view
            ),
            OnBoardingData(
                getString(R.string.onboarding_title_three),
                getString(R.string.onboarding_body_three),
                R.drawable.third_view
            )
        )
        pager.adapter = OnBoardingViewPagerAdapter(this, pages)
        pager.addOnPageChangeListener(object : ViewPager.SimpleOnPageChangeListener() {
            override fun onPageSelected(position: Int) = updatePage(position)
        })
        next.setOnClickListener {
            if (pager.currentItem == pages.lastIndex) completeOnboarding()
            else pager.currentItem += 1
        }
        skip.setOnClickListener {
            if (pager.currentItem == pages.lastIndex) pager.currentItem -= 1
            else completeOnboarding()
        }
        pager.currentItem = savedInstanceState?.getInt("page", 0) ?: 0
        updatePage(pager.currentItem)
    }

    private fun updatePage(position: Int) {
        step.text = getString(R.string.design_step, position + 1)
        skip.setText(if (position == 2) R.string.onboarding_back else R.string.design_skip)
        next.setText(if (position == 2) R.string.onboarding_start else R.string.siguiente)
        next.setIconResource(if (position == 2) R.drawable.ic_onboarding_check else R.drawable.ic_onboarding_forward)
        indicators.removeAllViews()
        val density = resources.displayMetrics.density
        repeat(3) { index ->
            indicators.addView(View(this).apply {
                layoutParams = LinearLayout.LayoutParams(
                    ((if (index == position) 24 else 10) * density).toInt(), (10 * density).toInt()
                ).apply { if (index > 0) marginStart = (8 * density).toInt() }
                setBackgroundResource(if (index == position) R.drawable.onboarding_dot_active else R.drawable.onboarding_dot_inactive)
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            })
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        if (::pager.isInitialized) outState.putInt("page", pager.currentItem)
        super.onSaveInstanceState(outState)
    }

    private fun completeOnboarding() {
        getSharedPreferences("pref", MODE_PRIVATE).edit().putBoolean("isFirstTImeRun", true).apply()
        openLogin()
    }

    private fun openLogin() {
        startActivity(Intent(this, LoginActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        })
        finish()
    }
}
