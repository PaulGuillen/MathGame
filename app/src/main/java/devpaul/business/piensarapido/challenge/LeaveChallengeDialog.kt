package devpaul.business.piensarapido.challenge

import android.app.Dialog
import android.content.DialogInterface
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.Window
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import androidx.core.content.res.ResourcesCompat
import androidx.fragment.app.DialogFragment
import com.google.android.material.button.MaterialButton
import devpaul.business.piensarapido.R

/** Keeps the round paused while the confirmation survives rotation or backgrounding. */
class LeaveChallengeDialog : DialogFragment() {
    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val context = requireContext()
        fun dp(value: Int) = context.mapDp(value.toFloat()).toInt()
        val ink = context.mapColor(R.color.challenge_map_ink)
        val outline = context.mapColor(R.color.challenge_map_outline)
        val surface = context.mapColor(R.color.challenge_map_surface)
        val body = LinearLayout(context).apply {
            id = R.id.challenge_exit_content
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(24), dp(28), dp(24), dp(24))
            background = context.mapPanel(surface, 28f, outline)
        }
        val icon = FrameLayout(context).apply {
            background = context.mapPanel(0xffffedbd.toInt(), 36f)
            addView(MapIcon(context, "back", 0xff795500.toInt()), FrameLayout.LayoutParams(dp(32), dp(32), Gravity.CENTER))
        }
        body.addView(icon, LinearLayout.LayoutParams(dp(72), dp(72)))
        body.addView(context.mapText(getString(R.string.challenge_exit_title), 22f, true), LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(20) })
        body.addView(context.mapText(getString(R.string.challenge_exit_message), 14f, tint = context.mapColor(R.color.challenge_sheet_muted)).apply {
            setLineSpacing(context.mapDp(3f), 1f)
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        val reassurance = LinearLayout(context).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = context.mapPanel(context.mapColor(R.color.challenge_sheet_low), 16f)
            addView(MapIcon(context, "shield", 0xff3e6a00.toInt()), LinearLayout.LayoutParams(dp(24), dp(24)))
            addView(context.mapText(getString(R.string.challenge_exit_saved), 12f, tint = ink).apply {
                gravity = Gravity.START or Gravity.CENTER_VERTICAL
            }, LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = dp(10) })
        }
        body.addView(reassurance, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(20) })
        fun button(label: Int, primary: Boolean) = MaterialButton(context).apply {
            text = getString(label); textSize = 15f; isAllCaps = false
            typeface = ResourcesCompat.getFont(context, R.font.challenge_bold)
            cornerRadius = dp(28); insetTop = 0; insetBottom = 0
            setPadding(dp(16), dp(14), dp(16), dp(14))
            minHeight = dp(56)
            elevation = 0f; translationZ = 0f; stateListAnimator = null
            backgroundTintList = ColorStateList.valueOf(if (primary) 0xff3e6a00.toInt() else surface)
            setTextColor(if (primary) Color.WHITE else 0xffa12828.toInt())
            if (!primary) { strokeWidth = dp(1); strokeColor = ColorStateList.valueOf(outline) }
        }
        body.addView(button(R.string.challenge_exit_continue, true).apply {
            id = R.id.challenge_exit_continue
            setOnClickListener { dismiss() }
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(24) })
        body.addView(button(R.string.challenge_exit_leave, false).apply {
            id = R.id.challenge_exit_leave
            setOnClickListener { requireActivity().finish(); dismiss() }
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
        return Dialog(context).apply {
            requestWindowFeature(Window.FEATURE_NO_TITLE)
            setContentView(ScrollView(context).apply { isFillViewport = false; addView(body) })
            window?.apply {
                setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
                addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND or WindowManager.LayoutParams.FLAG_SECURE)
                attributes = attributes.apply { dimAmount = 0.55f }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        val metrics = resources.displayMetrics
        val width = minOf(metrics.widthPixels - requireContext().mapDp(32f).toInt(), requireContext().mapDp(420f).toInt())
        dialog?.window?.setLayout(width, WindowManager.LayoutParams.WRAP_CONTENT)
    }

    override fun onDismiss(dialog: DialogInterface) {
        super.onDismiss(dialog)
        (activity as? ChallengeActivity)?.onExitDialogDismissed()
    }

    companion object { const val TAG = "challenge_exit_confirmation" }
}
