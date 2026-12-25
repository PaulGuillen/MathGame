package devpaul.business.piensarapido.activities.login

import devpaul.business.piensarapido.ui.loading.CompactLoadingDialog
import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.util.Log
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import devpaul.business.piensarapido.Constants
import devpaul.business.piensarapido.ui.error.AppErrorDialog
import devpaul.business.piensarapido.ui.error.showAuthError
import devpaul.business.piensarapido.ui.error.showFieldError
import devpaul.business.piensarapido.R
import devpaul.business.piensarapido.activities.MainActivity
import devpaul.business.piensarapido.model.User
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Suppress("DEPRECATION")
class RegisterActivity : AppCompatActivity() {
    private val auth = Firebase.auth
    private val db = Firebase.firestore
    private lateinit var nameInput: EditText
    private lateinit var emailInput: EditText
    private lateinit var passwordInput: EditText
    private lateinit var registerButton: Button
    private lateinit var progress: CompactLoadingDialog
    private var pendingProfile: User? = null
    private val pendingRegistration by lazy {
        getSharedPreferences(
            "pending_registration",
            MODE_PRIVATE
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)
        nameInput = findViewById(R.id.edt_name)
        emailInput = findViewById(R.id.edt_email)
        passwordInput = findViewById(R.id.edt_password)
        registerButton = findViewById(R.id.btn_registrar)
        progress = CompactLoadingDialog(this)
        pendingProfile = savedInstanceState?.getString("pendingUid")?.let { uid ->
            User(
                userId = uid, name = savedInstanceState.getString("pendingName"),
                email = savedInstanceState.getString("pendingEmail"),
                created = savedInstanceState.getString("pendingCreated")
            )
        }
        if (pendingProfile == null && pendingRegistration.getString(
                "uid",
                null
            ) == auth.currentUser?.uid
        ) {
            pendingProfile = pendingRegistration.getString("uid", null)?.let { uid ->
                User(
                    userId = uid, name = pendingRegistration.getString("name", ""),
                    email = pendingRegistration.getString("email", ""),
                    created = pendingRegistration.getString("created", "")
                )
            }
        }
        pendingProfile?.let {
            nameInput.setText(it.name)
            emailInput.setText(it.email)
            nameInput.isEnabled = false
            emailInput.isEnabled = false
            passwordInput.isEnabled = false
            registerButton.text = "Reintentar guardar perfil"
        }
        registerButton.setOnClickListener { registerUser() }
        findViewById<Button>(R.id.imgb_back).setOnClickListener { finish() }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        pendingProfile?.let {
            outState.putString("pendingUid", it.userId)
            outState.putString("pendingName", it.name)
            outState.putString("pendingEmail", it.email)
            outState.putString("pendingCreated", it.created)
        }
        super.onSaveInstanceState(outState)
    }

    private fun registerUser() {
        pendingProfile?.let {
            saveProfile(it)
            return
        }
        val name = nameInput.text.toString().trim()
        val email = emailInput.text.toString().trim()
        val password = passwordInput.text.toString()
        if (name.isBlank()) {
            showFieldError(R.string.error_name_required, R.id.edt_name)
            return
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            showFieldError(R.string.error_invalid_email, R.id.edt_email)
            return
        }
        if (password.length < 6) {
            showFieldError(R.string.error_weak_password, R.id.edt_password)
            return
        }
        setLoading(true)
        auth.createUserWithEmailAndPassword(email, password)
            .addOnSuccessListener { result ->
                val uid = result.user!!.uid
                val profile = User(
                    userId = uid, name = name, email = email,
                    created = SimpleDateFormat("yyyy/MM/dd", Locale.ROOT).format(Date())
                )
                pendingRegistration.edit().putString("uid", uid).putString("name", name)
                    .putString("email", email).putString("created", profile.created).apply()
                pendingProfile = profile
                passwordInput.text.clear()
                saveProfile(profile)
            }
            .addOnFailureListener { error ->
                setLoading(false)
                showAuthError(error, registering = true)
            }
    }

    private fun saveProfile(profile: User) {
        setLoading(true)
        db.collection(Constants.PATH_USERS).document(profile.userId!!).set(profile)
            .addOnSuccessListener {
                pendingRegistration.edit().clear().apply()
                pendingProfile = null
                setLoading(false)
                Toast.makeText(this, "Registro exitoso", Toast.LENGTH_SHORT).show()
                startActivity(Intent(this, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                })
                finish()
            }
            .addOnFailureListener {
                setLoading(false)
                registerButton.text = "Reintentar guardar perfil"
                nameInput.isEnabled = false
                emailInput.isEnabled = false
                passwordInput.isEnabled = false
                AppErrorDialog.show(
                    this,
                    getString(R.string.error_save_title),
                    getString(R.string.error_profile_pending),
                    getString(R.string.error_retry),
                    AppErrorDialog.CLICK,
                    R.id.btn_registrar,
                    secondary = getString(R.string.error_later)
                )
            }
    }

    private fun setLoading(loading: Boolean) {
        registerButton.isEnabled = !loading
        if (loading) progress.show() else progress.dismiss()
    }

    override fun onDestroy() {
        progress.dismiss()
        super.onDestroy()
    }
}
