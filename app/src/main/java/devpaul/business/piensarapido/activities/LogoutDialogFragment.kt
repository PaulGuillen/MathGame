package devpaul.business.piensarapido.activities

import android.app.Dialog
import android.content.Intent
import android.os.Bundle
import androidx.fragment.app.DialogFragment
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.auth.ktx.auth
import com.google.firebase.ktx.Firebase
import devpaul.business.piensarapido.R
import devpaul.business.piensarapido.activities.login.LoginActivity

class LogoutDialogFragment : DialogFragment() {
    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val content = layoutInflater.inflate(R.layout.dialog_logout, null)
        content.findViewById<MaterialButton>(R.id.button_cancel_logout).setOnClickListener {
            dismiss()
        }
        content.findViewById<MaterialButton>(R.id.button_confirm_logout).setOnClickListener {
            Firebase.auth.signOut()
            startActivity(Intent(requireContext(), LoginActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            })
            dismiss()
            activity?.finish()
        }
        return MaterialAlertDialogBuilder(requireContext(), R.style.ShellDialog)
            .setView(content)
            .create()
    }
}
