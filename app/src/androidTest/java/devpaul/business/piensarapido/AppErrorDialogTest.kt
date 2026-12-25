package devpaul.business.piensarapido

import android.graphics.Bitmap
import android.os.SystemClock
import android.widget.EditText
import android.widget.TextView
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.android.material.button.MaterialButton
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.firestore.FirebaseFirestoreException
import devpaul.business.piensarapido.activities.login.RegisterActivity
import devpaul.business.piensarapido.ui.error.AppErrorDialog
import devpaul.business.piensarapido.ui.error.AppErrorMessages
import devpaul.business.piensarapido.ui.error.showAuthError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class AppErrorDialogTest {
    @Test
    fun authAndDataFailuresHaveSpecificMessages() {
        assertEquals(
            R.string.error_credentials,
            AppErrorMessages.message(
                FirebaseAuthInvalidCredentialsException(
                    "ERROR_WRONG_PASSWORD",
                    "test"
                )
            )
        )
        assertEquals(
            R.string.error_invalid_email,
            AppErrorMessages.message(
                FirebaseAuthInvalidCredentialsException(
                    "ERROR_INVALID_EMAIL",
                    "test"
                )
            )
        )
        assertEquals(
            R.string.error_network,
            AppErrorMessages.message(FirebaseNetworkException("test"))
        )
        assertEquals(
            R.string.error_permission,
            AppErrorMessages.message(
                FirebaseFirestoreException(
                    "test",
                    FirebaseFirestoreException.Code.PERMISSION_DENIED
                )
            )
        )
    }

    @Test
    fun duplicateEmailDialogSurvivesRecreationAndFocusesEmail() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        ActivityScenario.launch(RegisterActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                val error = FirebaseAuthUserCollisionException("ERROR_EMAIL_ALREADY_IN_USE", "test")
                activity.showAuthError(error, registering = true)
                activity.showAuthError(error, registering = true)
                assertEquals(
                    1,
                    activity.supportFragmentManager.fragments.count { it is AppErrorDialog })
            }
            scenario.recreate()
            instrumentation.waitForIdleSync()
            SystemClock.sleep(1200)
            val folder = File(
                instrumentation.targetContext.getExternalFilesDir(null),
                "error-review"
            ).apply { mkdirs() }
            val bitmap = instrumentation.uiAutomation.takeScreenshot()
            File(folder, "correo-existente.png").outputStream()
                .use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            bitmap.recycle()
            scenario.onActivity { activity ->
                val fragment =
                    activity.supportFragmentManager.findFragmentByTag("app_error") as AppErrorDialog
                val dialog = fragment.requireDialog()
                assertEquals(
                    activity.getString(R.string.error_register_title),
                    dialog.findViewById<TextView>(R.id.error_title).text
                )
                assertEquals(
                    activity.getString(R.string.error_go_login),
                    dialog.findViewById<MaterialButton>(R.id.error_primary).text
                )
                dialog.findViewById<MaterialButton>(R.id.error_secondary).performClick()
            }
            instrumentation.waitForIdleSync()
            scenario.onActivity { activity ->
                assertNull(activity.supportFragmentManager.findFragmentByTag("app_error"))
                assertTrue(activity.findViewById<EditText>(R.id.edt_email).hasFocus())
            }
        }
    }
}
