package devpaul.business.piensarapido.ui.loading

import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.ViewGroup
import android.view.Window
import devpaul.business.piensarapido.R

class CompactLoadingDialog(context: Context) : Dialog(context) {
    init {
        requestWindowFeature(Window.FEATURE_NO_TITLE)
        setContentView(R.layout.dialog_compact_loading)
        setCancelable(false)
        setCanceledOnTouchOutside(false)
        window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
    }

    override fun onStart() {
        super.onStart()
        val density = context.resources.displayMetrics.density
        window?.apply {
            setLayout(
                minOf(
                    (160 * density).toInt(),
                    context.resources.displayMetrics.widthPixels - (32 * density).toInt()
                ), ViewGroup.LayoutParams.WRAP_CONTENT
            )
            setDimAmount(0.3f)
        }
    }
}
