package devpaul.business.piensarapido.ui.error

import android.app.Dialog
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.DialogFragment
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.ktx.auth
import com.google.firebase.ktx.Firebase
import com.google.firebase.firestore.FirebaseFirestoreException
import devpaul.business.piensarapido.R
import devpaul.business.piensarapido.activities.login.LoginActivity

/** Arguments and actions survive rotation; no Activity callbacks are retained. */
class AppErrorDialog : DialogFragment() {
    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val args = requireArguments()
        val content = layoutInflater.inflate(R.layout.dialog_app_error, null)
        content.findViewById<TextView>(R.id.error_title).text = args.getString("title")
        content.findViewById<TextView>(R.id.error_message).text = args.getString("message")
        content.findViewById<MaterialButton>(R.id.error_primary).apply {
            text = args.getString("primary")
            setOnClickListener {
                act(
                    args.getString("primaryAction"),
                    args.getInt("primaryTarget", View.NO_ID)
                )
            }
        }
        content.findViewById<MaterialButton>(R.id.error_secondary).apply {
            val label = args.getString("secondary")
            visibility = if (label == null) View.GONE else View.VISIBLE
            text = label
            setOnClickListener {
                act(
                    args.getString("secondaryAction"),
                    args.getInt("secondaryTarget", View.NO_ID)
                )
            }
        }
        return MaterialAlertDialogBuilder(requireContext())
            .setBackground(ColorDrawable(Color.TRANSPARENT))
            .setView(content)
            .create()
    }

    override fun onStart() {
        super.onStart()
        val density = resources.displayMetrics.density
        dialog?.window?.apply {
            setLayout(
                minOf(
                    resources.displayMetrics.widthPixels - (32 * density).toInt(),
                    (380 * density).toInt()
                ), -2
            )
            setDimAmount(0.4f)
        }
    }

    private fun act(action: String?, target: Int) {
        val host = activity ?: return
        dismiss()
        when (action) {
            LOGIN, REAUTH -> {
                if (action == REAUTH) Firebase.auth.signOut()
                host.startActivity(Intent(host, LoginActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                })
            }

            FOCUS -> host.findViewById<View>(target)?.requestFocus()
            CLICK -> host.findViewById<View>(target)?.performClick()
        }
    }

    companion object {
        const val FOCUS = "focus"
        const val CLICK = "click"
        const val LOGIN = "login"
        const val REAUTH = "reauth"
        private const val TAG = "app_error"

        fun show(
            activity: AppCompatActivity,
            title: String,
            message: String,
            primary: String = activity.getString(R.string.error_understood),
            primaryAction: String? = null,
            primaryTarget: Int = View.NO_ID,
            secondary: String? = null,
            secondaryAction: String? = null,
            secondaryTarget: Int = View.NO_ID
        ) {
            val manager = activity.supportFragmentManager
            if (activity.isFinishing || activity.isDestroyed || manager.isStateSaved || manager.findFragmentByTag(
                    TAG
                ) != null
            ) return
            AppErrorDialog().apply {
                arguments = Bundle().apply {
                    putString("title", title)
                    putString("message", message)
                    putString("primary", primary)
                    putString("primaryAction", primaryAction)
                    putInt("primaryTarget", primaryTarget)
                    putString("secondary", secondary)
                    putString("secondaryAction", secondaryAction)
                    putInt("secondaryTarget", secondaryTarget)
                }
            }.showNow(manager, TAG)
        }
    }
}

object AppErrorMessages {
    @StringRes
    fun message(error: Exception?): Int {
        if (error is FirebaseNetworkException) return R.string.error_network
        if (error is FirebaseTooManyRequestsException) return R.string.error_too_many_requests
        if (error is FirebaseFirestoreException) return when (error.code) {
            FirebaseFirestoreException.Code.UNAVAILABLE,
            FirebaseFirestoreException.Code.DEADLINE_EXCEEDED -> R.string.error_network

            FirebaseFirestoreException.Code.PERMISSION_DENIED -> R.string.error_permission
            FirebaseFirestoreException.Code.UNAUTHENTICATED -> R.string.error_session
            else -> R.string.error_generic_message
        }
        return when ((error as? FirebaseAuthException)?.errorCode) {
            "ERROR_EMAIL_ALREADY_IN_USE" -> R.string.error_email_exists
            "ERROR_INVALID_EMAIL" -> R.string.error_invalid_email
            "ERROR_WRONG_PASSWORD", "ERROR_USER_NOT_FOUND", "ERROR_INVALID_CREDENTIAL",
            "ERROR_INVALID_LOGIN_CREDENTIALS" -> R.string.error_credentials

            "ERROR_WEAK_PASSWORD" -> R.string.error_weak_password
            "ERROR_USER_DISABLED" -> R.string.error_user_disabled
            "ERROR_TOO_MANY_REQUESTS" -> R.string.error_too_many_requests
            "ERROR_NETWORK_REQUEST_FAILED" -> R.string.error_network
            "ERROR_OPERATION_NOT_ALLOWED", "ERROR_APP_NOT_AUTHORIZED", "ERROR_INVALID_API_KEY",
            "ERROR_CONFIGURATION_NOT_FOUND" -> R.string.error_service_configuration

            else -> R.string.error_generic_message
        }
    }
}

fun AppCompatActivity.showAppError(
    error: Exception? = null,
    @StringRes title: Int = R.string.error_load_title
) {
    val message = AppErrorMessages.message(error)
    if (message == R.string.error_session) {
        AppErrorDialog.show(
            this, getString(title), getString(message),
            getString(R.string.error_go_login), AppErrorDialog.REAUTH
        )
    } else {
        AppErrorDialog.show(this, getString(title), getString(message))
    }
}

fun AppCompatActivity.showFieldError(@StringRes message: Int, target: Int) {
    AppErrorDialog.show(
        this, getString(R.string.error_review_title), getString(message),
        getString(R.string.error_correct), AppErrorDialog.FOCUS, target
    )
}

fun AppCompatActivity.showAuthError(error: Exception?, registering: Boolean) {
    val title =
        getString(if (registering) R.string.error_register_title else R.string.error_login_title)
    val message = getString(AppErrorMessages.message(error))
    if (registering && (error as? FirebaseAuthException)?.errorCode == "ERROR_EMAIL_ALREADY_IN_USE") {
        AppErrorDialog.show(
            this,
            title,
            message,
            getString(R.string.error_go_login),
            AppErrorDialog.LOGIN,
            secondary = getString(R.string.error_correct_email),
            secondaryAction = AppErrorDialog.FOCUS,
            secondaryTarget = R.id.edt_email
        )
    } else if (AppErrorMessages.message(error) in setOf(
            R.string.error_invalid_email,
            R.string.error_credentials,
            R.string.error_weak_password
        )
    ) {
        val target = if (AppErrorMessages.message(error) == R.string.error_invalid_email) {
            if (registering) R.id.edt_email else R.id.edt_correo
        } else R.id.edt_password
        AppErrorDialog.show(
            this,
            title,
            message,
            getString(R.string.error_correct),
            AppErrorDialog.FOCUS,
            target
        )
    } else {
        AppErrorDialog.show(this, title, message)
    }
}
