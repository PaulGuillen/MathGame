package devpaul.business.piensarapido.activities.detaildashboard.game.mult

import android.annotation.SuppressLint
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.ActivityInfo
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import devpaul.business.piensarapido.Constants
import devpaul.business.piensarapido.R
import devpaul.business.piensarapido.activities.MainActivity
import devpaul.business.piensarapido.activities.detaildashboard.game.GameOperation
import devpaul.business.piensarapido.activities.detaildashboard.game.GameResultUi
import devpaul.business.piensarapido.activities.detaildashboard.game.LevelActivity
import devpaul.business.piensarapido.data.GameResultStore
import devpaul.business.piensarapido.model.Points
import devpaul.business.piensarapido.ui.error.showAppError
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class GameOverMultiplicacionActivity : AppCompatActivity() {


    private val division get() = intent.getStringExtra("operation") == "div"
    private val pointsPath get() = if (division) Constants.PATH_POINTS_DIV else Constants.PATH_POINTS_MUL
    private val historyPath get() = if (division) "AllResultsDiv" else "AllResultsMul"
    var TAG = "GameOverMultip"

    var tvPoints: TextView? = null
    var sharedPreferences: SharedPreferences? = null
    var ivHighScore: ImageView? = null
    var tvHighScore: TextView? = null

    var tvName: TextView? = null
    var tvLastname: TextView? = null

    private lateinit var auth: FirebaseAuth
    private val db = Firebase.firestore


    @SuppressLint("SourceLockedOrientationActivity")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_game_over_multiplicacion)

        //desactivar rotacion pantalla
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT

        auth = Firebase.auth

        ivHighScore = findViewById(R.id.ivHighScore)
        tvHighScore = findViewById(R.id.tvHighScore)
        val points = intent.extras!!.getInt("points")
        tvPoints = findViewById(R.id.tvPoints)

        tvName = findViewById(R.id.nombre)
        tvLastname = findViewById(R.id.apellido)

        sharedPreferences = getSharedPreferences(if (division) "prefdiv" else "prefmult", 0)
        var pointsSP = sharedPreferences?.getInt(scorePreferenceKey(), 0)
        val editor = sharedPreferences?.edit()
        if (points > pointsSP!!) {
            pointsSP = points
            editor?.putInt(scorePreferenceKey(), pointsSP)
            editor?.apply()
            ivHighScore?.visibility = View.VISIBLE
        }
        tvPoints?.text = "" + points
        tvHighScore?.text = "" + pointsSP

        GameResultUi.bind(
            this,
            if (division) GameOperation.DIV else GameOperation.MULT,
            { restart(null) },
            { exit(null) })
        if (savedInstanceState == null) getUserData()

    }


    private fun scorePreferenceKey() = "pointsSP_${auth.currentUser?.uid ?: "guest"}"

    private fun getUserData(): Boolean {
        val user = FirebaseFirestore.getInstance()
        val uid = auth.currentUser?.uid
        if (uid == null) {
            showAppError(
                FirebaseFirestoreException(
                    "session",
                    FirebaseFirestoreException.Code.UNAUTHENTICATED
                )
            )
            return false
        }
        val usersRef = user.collection(Constants.PATH_USERS)
        usersRef.document(uid).get().addOnCompleteListener { task ->
            if (task.isSuccessful) {
                val document = task.result
                if (document.exists()) {
                    val name = document.getString("name")
                    val lastname = document.getString("lastname").orEmpty()
                    tvName?.text = name
                    tvLastname?.text = lastname
                    sendData()

                }

            } else {
                showAppError(task.exception)
            }
        }

        return true
    }

    @SuppressLint("SimpleDateFormat")
    private fun sendData() {

        FirebaseAuth.getInstance().currentUser?.metadata?.apply {

            val uiduser = auth.currentUser?.uid
            val bestPoints = tvHighScore?.text.toString().toInt()
            val lastTry = tvPoints?.text.toString() + "\r" + "puntos"
            val name = tvName?.text.toString()
            val lastname = tvLastname?.text.toString()

            // LasTimeJoinTotheApp
            val lastSignInDate = Date(lastSignInTimestamp)
            val lastTimeAccess = SimpleDateFormat("yyyy/MM/dd").format(lastSignInDate)

            // LastTimePLayed
            val date = getCurrentDateTime()
            val dateInString = date.toString("yyyy/MM/dd")


            val timePlayed = 30
            val type = if (division) "Division" else "Multiplicacion"

            val level = intent.getStringExtra("level")

            val incorrectAnswers = intent.extras!!.getInt("incorrectAnswers")
            val correctAnswers = intent.extras!!.getInt("points")
            val numberofQuestions = intent.extras!!.getInt("numberQuestions")

            val dataPoints = Points(
                uiduser.toString(),
                name,
                lastname,
                bestPoints,
                lastTry,
                dateInString,
                lastTimeAccess,
                incorrectAnswers,
                numberofQuestions,
                correctAnswers,
                timePlayed,
                type,
                level
            )

            GameResultStore.save(db, pointsPath, historyPath, dataPoints)
                .addOnSuccessListener { saved ->
                    tvHighScore?.text = saved.best.toString()
                    ivHighScore?.visibility = if (saved.isNewRecord) View.VISIBLE else View.GONE
                    sharedPreferences?.edit()
                        ?.putInt(
                            "pointsSP_$uiduser",
                            saved.best.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
                        )
                        ?.apply()
                }
                .addOnFailureListener { error ->
                    showAppError(error, R.string.error_save_title)
                    Log.v(TAG, "Error saving game result", error)
                }

        }

    }

    private fun Date.toString(format: String, locale: Locale = Locale.getDefault()): String {
        val formatter = SimpleDateFormat(format, locale)
        return formatter.format(this)
    }

    private fun getCurrentDateTime(): Date {
        return Calendar.getInstance().time
    }


    fun restart(view: View?) {
        val callInt = Intent(applicationContext, LevelActivity::class.java)
        callInt.flags =
            Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK // Eliminar el historial de pantallas
        if (division) callInt.putExtra("div", "/") else callInt.putExtra("mult", "*")
        callInt.putExtra(
            "level",
            intent.getStringExtra("level")?.lowercase()?.replace("\u00e1", "a") ?: "facil"
        )
        callInt.putExtra("startImmediately", true)
        startActivity(callInt)
        finish()
    }

    fun exit(view: View?) {
        val intent = Intent(this@GameOverMultiplicacionActivity, MainActivity::class.java)
        intent.flags =
            Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK // Eliminar el historial de pantallas
        startActivity(intent)
        finish()
    }

}