package devpaul.business.piensarapido.ui.shell

import android.app.Dialog
import android.os.Bundle
import android.widget.EditText
import android.widget.RatingBar
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.DialogFragment
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import devpaul.business.piensarapido.R
import devpaul.business.piensarapido.ui.error.showAppError
import devpaul.business.piensarapido.ui.loading.CompactLoadingDialog

class FeedbackDialog : DialogFragment() {
    private var loading: CompactLoadingDialog? = null
    override fun onCreateDialog(state: Bundle?): Dialog {
        val content = layoutInflater.inflate(R.layout.dialog_feedback, null)
        content.isFocusableInTouchMode = true
        content.requestFocus()
        val rating = content.findViewById<RatingBar>(R.id.feedback_rating)
        val comment = content.findViewById<EditText>(R.id.feedback_comment)
        val send = content.findViewById<MaterialButton>(R.id.feedback_send)
        send.isEnabled = false
        rating.setOnRatingBarChangeListener { _, value, _ -> send.isEnabled = value >= 1f }
        content.findViewById<MaterialButton>(R.id.feedback_cancel).setOnClickListener { dismiss() }
        send.setOnClickListener {
            val user = Firebase.auth.currentUser ?: return@setOnClickListener
            if (rating.rating < 1f) return@setOnClickListener
            send.isEnabled = false; isCancelable = false
            loading = CompactLoadingDialog(requireContext()).also { it.show() }
            Firebase.firestore.collection("Feedback").document(user.uid).set(
                mapOf(
                    "userId" to user.uid,
                    "rating" to rating.rating.toInt(),
                    "comment" to comment.text.toString().trim(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
                .addOnSuccessListener {
                    loading?.dismiss()
                    if (!isAdded) return@addOnSuccessListener
                    Toast.makeText(
                        requireContext(),
                        R.string.shell_feedback_sent,
                        Toast.LENGTH_SHORT
                    ).show(); dismiss()
                }.addOnFailureListener { error ->
                    loading?.dismiss()
                    if (!isAdded) return@addOnFailureListener
                    isCancelable = true; send.isEnabled = true
                    (activity as? AppCompatActivity)?.showAppError(error, R.string.error_save_title)
                }
        }
        return MaterialAlertDialogBuilder(requireContext(), R.style.ShellDialog).setView(content)
            .create()
    }

    override fun onDestroyView() {
        loading?.dismiss(); loading = null; super.onDestroyView()
    }
}
