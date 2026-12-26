package devpaul.business.piensarapido.challenge

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.view.View
import android.view.WindowManager
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.doOnAttach
import androidx.core.view.updatePadding
import kotlin.math.max

/** Draw the boss scene behind system bars while keeping gameplay inside safe insets. */
internal class BossSystemBars(
    private val activity: AppCompatActivity,
    private val scene: View,
    private val controls: View,
    private val statusScrim: View,
    private val navigationScrim: View
) {
    private val window = activity.window
    private val controller = WindowInsetsControllerCompat(window, window.decorView)
    private val statusColor = window.statusBarColor
    private val navigationColor = window.navigationBarColor
    private val lightStatus = if (Build.VERSION.SDK_INT >= 23) booleanAttribute(android.R.attr.windowLightStatusBar, controller.isAppearanceLightStatusBars) else false
    private val lightNavigation = if (Build.VERSION.SDK_INT >= 27) booleanAttribute(android.R.attr.windowLightNavigationBar, controller.isAppearanceLightNavigationBars) else false
    private val statusContrast = if (Build.VERSION.SDK_INT >= 29) window.isStatusBarContrastEnforced else false
    private val navigationContrast = if (Build.VERSION.SDK_INT >= 29) window.isNavigationBarContrastEnforced else false
    private val cutoutMode = if (Build.VERSION.SDK_INT >= 28) window.attributes.layoutInDisplayCutoutMode else 0
    private var active = false

    init {
        statusScrim.background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(0x66000000, Color.TRANSPARENT))
        navigationScrim.background = GradientDrawable(GradientDrawable.Orientation.BOTTOM_TOP, intArrayOf(0x66000000, Color.TRANSPARENT))
        ViewCompat.setOnApplyWindowInsetsListener(scene) { _, insets -> applyInsets(insets); insets }
        scene.doOnAttach { ViewCompat.requestApplyInsets(it) }
    }
    fun setActive(bossBattle: Boolean) {
        if (active == bossBattle) return
        active = bossBattle
        WindowCompat.setDecorFitsSystemWindows(window, !active)
        window.statusBarColor = if (active) Color.TRANSPARENT else statusColor
        window.navigationBarColor = if (active) Color.TRANSPARENT else navigationColor
        controller.isAppearanceLightStatusBars = if (active) false else lightStatus
        controller.isAppearanceLightNavigationBars = if (active) false else lightNavigation
        if (Build.VERSION.SDK_INT >= 29) {
            window.isStatusBarContrastEnforced = if (active) false else statusContrast
            window.isNavigationBarContrastEnforced = if (active) false else navigationContrast
        }
        if (Build.VERSION.SDK_INT >= 28) window.attributes = window.attributes.apply {
            layoutInDisplayCutoutMode = when {
                active || cutoutMode == WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES -> WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                cutoutMode == WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_NEVER -> WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_NEVER
                Build.VERSION.SDK_INT >= 30 && cutoutMode == WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS -> WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                else -> WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_DEFAULT
            }
        }
        statusScrim.visibility = if (active) View.VISIBLE else View.GONE
        navigationScrim.visibility = if (active) View.VISIBLE else View.GONE
        if (!active) controls.updatePadding(0, 0, 0, 0)
        ViewCompat.getRootWindowInsets(scene)?.let { applyInsets(it) }
        ViewCompat.requestApplyInsets(scene)
    }
    private fun applyInsets(insets: WindowInsetsCompat) {
        if (!active) return
        val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
        val keyboard = insets.getInsets(WindowInsetsCompat.Type.ime())
        controls.updatePadding(bars.left, bars.top, bars.right, max(bars.bottom, keyboard.bottom))
        resize(statusScrim, bars.top)
        resize(navigationScrim, bars.bottom)
    }
    private fun resize(view: View, height: Int) {
        if (view.layoutParams.height != height) view.layoutParams = view.layoutParams.apply { this.height = height }
    }
    private fun booleanAttribute(id: Int, fallback: Boolean): Boolean {
        val attributes = activity.obtainStyledAttributes(intArrayOf(id))
        return try { attributes.getBoolean(0, fallback) } finally { attributes.recycle() }
    }
}
