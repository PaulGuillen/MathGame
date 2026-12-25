package devpaul.business.piensarapido.activities.login


import android.annotation.SuppressLint
import devpaul.business.piensarapido.ui.loading.CompactLoadingDialog
import android.content.Intent
import android.content.pm.ActivityInfo
import android.os.Bundle
import android.text.TextUtils
import android.util.Log
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.ktx.auth
import com.google.firebase.ktx.Firebase
import devpaul.business.piensarapido.ui.error.showAuthError
import devpaul.business.piensarapido.ui.error.showFieldError
import devpaul.business.piensarapido.R
import devpaul.business.piensarapido.activities.MainActivity
import java.util.*

class LoginActivity : AppCompatActivity() {

    var TAG = "LoginActivity"

    //Vistas necesarias
    private var viewRegister: Button? = null
    var edtEmail: EditText? = null
    var edtPassword: EditText? = null
    private var btnIniciarsesion: Button? = null

    private lateinit var auth: FirebaseAuth

    @Suppress("DEPRECATION")
    var progressDialog: CompactLoadingDialog? = null

    @SuppressLint("SourceLockedOrientationActivity")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT

        progressDialog = CompactLoadingDialog(this)

        auth = Firebase.auth
        viewRegister = findViewById(R.id.imgb_next)
        edtEmail = findViewById(R.id.edt_correo)
        edtPassword = findViewById(R.id.edt_password)
        btnIniciarsesion = findViewById(R.id.btn_ingresar)

        btnIniciarsesion?.setOnClickListener {
            goToMainView()
        }

        viewRegister?.setOnClickListener {
            val i = Intent(this@LoginActivity, RegisterActivity::class.java)
            startActivity(i)
        }

    }

    private fun goToMainView() {
        val email = edtEmail?.text.toString().trim()
        val password = edtPassword?.text.toString()

        if (isValidForm(email = email, password = password)) {
            progressDialog!!.show()
            auth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(this) { task ->
                    if (task.isSuccessful) {

                        Toast.makeText(
                            this@LoginActivity,
                            "Usuario autentificado.",
                            Toast.LENGTH_SHORT
                        ).show()
                        progressDialog?.dismiss()
                        goToHomeActivity()

                    } else {
                        progressDialog?.dismiss()
                        showAuthError(task.exception, registering = false)
                        Log.w(TAG, "Error: Usuario no encontrado", task.exception)
                    }
                }
        }
    }

    override fun onDestroy() {
        progressDialog?.dismiss()
        super.onDestroy()
    }

    override fun onStart() {
        super.onStart()
        if (auth.currentUser != null) {
            goToHomeActivity()
            finish()
        }
    }

    private fun String.isEmailValid(): Boolean {
        return !TextUtils.isEmpty(this) && android.util.Patterns.EMAIL_ADDRESS.matcher(this)
            .matches()
    }

    private fun isValidForm(email: String, password: String): Boolean {

        if (email.isBlank()) {
            showFieldError(R.string.error_email_required, R.id.edt_correo)
            return false
        }

        if (password.isBlank()) {
            showFieldError(R.string.error_password_required, R.id.edt_password)
            return false
        }

        if (!email.isEmailValid()) {
            showFieldError(R.string.error_invalid_email, R.id.edt_correo)
            return false
        }

        return true
    }

    private fun goToHomeActivity() {
        val pendingUid =
            getSharedPreferences("pending_registration", MODE_PRIVATE).getString("uid", null)
        if (pendingUid != null && pendingUid == auth.currentUser?.uid) {
            startActivity(Intent(this, RegisterActivity::class.java))
            finish()
            return
        }
        val i = Intent(this, MainActivity::class.java)
        i.flags =
            Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK // Eliminar el historial de pantallas
        startActivity(i)
    }
}