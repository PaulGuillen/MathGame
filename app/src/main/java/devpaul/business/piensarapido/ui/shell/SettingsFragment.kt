package devpaul.business.piensarapido.ui.shell

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.RadioGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.fragment.app.Fragment
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.radiobutton.MaterialRadioButton
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import devpaul.business.piensarapido.BuildConfig
import devpaul.business.piensarapido.Constants
import devpaul.business.piensarapido.R
import devpaul.business.piensarapido.activities.LogoutDialogFragment
import devpaul.business.piensarapido.activities.detaildashboard.perfil.PerfilActivity
import devpaul.business.piensarapido.activities.detaildashboard.settings.LegalActivity
import devpaul.business.piensarapido.ui.error.AppErrorDialog
import devpaul.business.piensarapido.ui.error.showAppError

class SettingsFragment : Fragment(R.layout.fragment_settings) {
    private var profileListener: ListenerRegistration? = null
    private var name = ""
    private var email = ""
    override fun onViewCreated(view: View, state: Bundle?) {
        view.findViewById<TextView>(R.id.settings_version).text =
            getString(R.string.shell_version, BuildConfig.VERSION_NAME)
        view.findViewById<View>(R.id.settings_edit).setOnClickListener {
            if (Firebase.auth.currentUser == null) {
                requireLogin(); return@setOnClickListener
            }
            if (parentFragmentManager.findFragmentByTag("edit_name") == null) EditNameDialog.create(
                name,
                email
            ).show(parentFragmentManager, "edit_name")
        }
        view.findViewById<View>(R.id.settings_stats).setOnClickListener {
            if (Firebase.auth.currentUser == null) requireLogin()
            else startActivity(Intent(requireContext(), PerfilActivity::class.java))
        }
        view.findViewById<View>(R.id.settings_language).setOnClickListener {
            showPreferenceDialog(
                R.string.settings_language,
                arrayOf(getString(R.string.shell_spanish)),
                0,
                false
            ) { }
        }
        view.findViewById<View>(R.id.settings_appearance).setOnClickListener { appearanceDialog() }
        view.findViewById<View>(R.id.settings_feedback).setOnClickListener {
            if (Firebase.auth.currentUser == null) {
                requireLogin(); return@setOnClickListener
            }
            if (parentFragmentManager.findFragmentByTag("feedback") == null) FeedbackDialog().show(
                parentFragmentManager,
                "feedback"
            )
        }
        view.findViewById<View>(R.id.settings_share).setOnClickListener {
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"; putExtra(
                Intent.EXTRA_TEXT,
                getString(R.string.shell_share_message, BuildConfig.APPLICATION_ID)
            )
            }
            startActivity(Intent.createChooser(send, getString(R.string.settings_share)))
        }
        view.findViewById<View>(R.id.settings_terms).setOnClickListener { legal(false) }
        view.findViewById<View>(R.id.settings_privacy).setOnClickListener { legal(true) }
        view.findViewById<View>(R.id.settings_logout).setOnClickListener {
            if (parentFragmentManager.findFragmentByTag("logout") == null) LogoutDialogFragment().show(
                parentFragmentManager,
                "logout"
            )
        }
        showProfile(view)
        showAppearance(view)
    }

    override fun onStart() {
        super.onStart()
        val user = Firebase.auth.currentUser ?: return
        email = user.email.orEmpty()
        if (name.isBlank()) name = user.displayName.orEmpty()
        view?.let { showProfile(it) }
        profileListener = Firebase.firestore.collection(Constants.PATH_USERS).document(user.uid)
            .addSnapshotListener { snapshot, error ->
                val content = view ?: return@addSnapshotListener
                if (error != null) {
                    (activity as? AppCompatActivity)?.showAppError(error); return@addSnapshotListener
                }
                name = snapshot?.getString("name") ?: user.displayName.orEmpty()
                showProfile(content)
            }
    }

    private fun showProfile(view: View) {
        view.findViewById<TextView>(R.id.settings_name).text =
            name.ifBlank { getString(R.string.settings_user) }
        view.findViewById<TextView>(R.id.settings_email).text = email
        view.findViewById<TextView>(R.id.settings_initials).text =
            name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.take(2)
                .joinToString("") { it.take(1).uppercase() }.ifBlank { "?" }
    }

    private fun appearanceDialog() {
        val preferences = requireContext().getSharedPreferences("appearance", 0)
        val modes = intArrayOf(
            AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM,
            AppCompatDelegate.MODE_NIGHT_NO,
            AppCompatDelegate.MODE_NIGHT_YES
        )
        val selected = modes.indexOf(preferences.getInt("mode", modes[0])).coerceAtLeast(0)
        showPreferenceDialog(
            R.string.settings_appearance,
            resources.getStringArray(R.array.shell_appearance_modes),
            selected,
            true
        ) { which ->
            preferences.edit().putInt("mode", modes[which]).apply()
            AppCompatDelegate.setDefaultNightMode(modes[which])
            view?.let { showAppearance(it) }
        }
    }

    private fun showPreferenceDialog(
        title: Int,
        options: Array<String>,
        selected: Int,
        dismissOnSelection: Boolean,
        onSelected: (Int) -> Unit
    ) {
        val content = layoutInflater.inflate(R.layout.dialog_preference, null)
        content.findViewById<TextView>(R.id.preference_title).setText(title)
        val group = content.findViewById<RadioGroup>(R.id.preference_options)
        val ids = options.map { label ->
            val option = layoutInflater.inflate(
                R.layout.item_preference_option,
                group,
                false
            ) as MaterialRadioButton
            option.id = View.generateViewId()
            option.text = label
            group.addView(option)
            option.id
        }
        group.check(ids[selected])
        val dialog =
            MaterialAlertDialogBuilder(requireContext(), R.style.ShellDialog).setView(content)
                .create()
        group.setOnCheckedChangeListener { _, id ->
            val index = ids.indexOf(id)
            if (index >= 0) {
                if (dismissOnSelection) dialog.dismiss()
                onSelected(index)
            }
        }
        content.findViewById<View>(R.id.preference_close).setOnClickListener { dialog.dismiss() }
        dialog.show()
    }

    private fun showAppearance(view: View) {
        val mode = requireContext().getSharedPreferences("appearance", 0)
            .getInt("mode", AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
        val index = when (mode) {
            AppCompatDelegate.MODE_NIGHT_NO -> 1; AppCompatDelegate.MODE_NIGHT_YES -> 2; else -> 0
        }
        view.findViewById<TextView>(R.id.settings_appearance_value).text =
            resources.getStringArray(R.array.shell_appearance_modes)[index]
    }

    private fun legal(privacy: Boolean) {
        startActivity(
            Intent(requireContext(), LegalActivity::class.java).putExtra(
                "privacy",
                privacy
            )
        )
    }

    private fun requireLogin() {
        AppErrorDialog.show(
            requireActivity() as AppCompatActivity,
            getString(R.string.error_review_title),
            getString(R.string.error_session),
            getString(R.string.error_go_login),
            AppErrorDialog.REAUTH
        )
    }

    override fun onStop() {
        profileListener?.remove(); profileListener = null; super.onStop()
    }
}
