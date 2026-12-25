package devpaul.business.piensarapido.ui.shell

import android.app.Dialog
import android.os.Bundle
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.DialogFragment
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import devpaul.business.piensarapido.Constants
import devpaul.business.piensarapido.R
import devpaul.business.piensarapido.ui.error.showAppError
import devpaul.business.piensarapido.ui.loading.CompactLoadingDialog

class EditNameDialog : DialogFragment() {
    private var loading: CompactLoadingDialog? = null
    override fun onCreateDialog(state: Bundle?): Dialog {
        val content = layoutInflater.inflate(R.layout.dialog_edit_name, null)
        val input = content.findViewById<EditText>(R.id.edit_profile_name)
        val save = content.findViewById<MaterialButton>(R.id.edit_profile_save)
        val original = requireArguments().getString("name").orEmpty()
        content.isFocusableInTouchMode = true
        content.requestFocus()
        input.setText(original)
        content.findViewById<TextView>(R.id.edit_profile_email).text =
            requireArguments().getString("email")
        save.isEnabled = false
        input.doAfterTextChanged {
            save.isEnabled = !it.isNullOrBlank() && it.toString().trim() != original.trim()
        }
        content.findViewById<MaterialButton>(R.id.edit_profile_cancel)
            .setOnClickListener { dismiss() }
        save.setOnClickListener {
            val user = Firebase.auth.currentUser ?: return@setOnClickListener
            val updated = input.text.toString().trim()
            if (updated.isBlank() || updated == original.trim()) return@setOnClickListener
            save.isEnabled = false
            isCancelable = false
            loading = CompactLoadingDialog(requireContext()).also { it.show() }
            Firebase.firestore.collection(Constants.PATH_USERS).document(user.uid)
                .update("name", updated)
                .addOnSuccessListener {
                    loading?.dismiss()
                    if (!isAdded) return@addOnSuccessListener
                    Toast.makeText(requireContext(), R.string.shell_name_saved, Toast.LENGTH_SHORT)
                        .show()
                    dismiss()
                }.addOnFailureListener { error ->
                    loading?.dismiss()
                    if (!isAdded) return@addOnFailureListener
                    isCancelable = true; save.isEnabled = true
                    (activity as? AppCompatActivity)?.showAppError(error, R.string.error_save_title)
                }
        }
        return MaterialAlertDialogBuilder(requireContext(), R.style.ShellDialog).setView(content)
            .create()
    }

    override fun onDestroyView() {
        loading?.dismiss(); loading = null; super.onDestroyView()
    }

    companion object {
        fun create(name: String, email: String) = EditNameDialog().apply {
            arguments = Bundle().apply { putString("name", name); putString("email", email) }
        }
    }
}
