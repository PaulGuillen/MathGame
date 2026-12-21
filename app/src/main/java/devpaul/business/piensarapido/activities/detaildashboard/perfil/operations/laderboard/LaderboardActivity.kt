package devpaul.business.piensarapido.activities.detaildashboard.perfil.operations.laderboard

import android.annotation.SuppressLint
import android.app.ProgressDialog
import android.content.pm.ActivityInfo
import android.graphics.Color
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.constraintlayout.widget.ConstraintLayout
import com.github.mikephil.charting.animation.Easing
import com.github.mikephil.charting.charts.PieChart
import com.github.mikephil.charting.components.Legend
import com.github.mikephil.charting.data.PieData
import com.github.mikephil.charting.data.PieDataSet
import com.github.mikephil.charting.data.PieEntry
import com.github.mikephil.charting.formatter.PercentFormatter
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import devpaul.business.piensarapido.ui.error.showAppError
import devpaul.business.piensarapido.R
import java.util.*

class LaderboardActivity : AppCompatActivity() {

    var TAG = "Laderboard"

    lateinit var auth: FirebaseAuth
    lateinit var firestore: FirebaseFirestore
    private val db = Firebase.firestore

    @Suppress("DEPRECATION")
    var progressDialog: ProgressDialog? = null

    var textfullname : TextView? = null
    var textnumberQuestion : TextView? = null
    var TextIncorrect : TextView? = null
    var textCorrect : TextView? = null
    var textTimePlayed : TextView? = null
    var textTipoOperacion : TextView? = null
    var textbestPoints : TextView? = null
    var btnBack: Button? = null

    var pieChart : PieChart? = null


    var linearnoData: LinearLayout? = null

    var constraintData: ConstraintLayout? = null

    @SuppressLint("SourceLockedOrientationActivity")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_laderboard)

        //desactivar rotacion pantalla
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT

        linearnoData = findViewById(R.id.linearlayout_nodata)

        constraintData = findViewById(R.id.constraintdatageneral)

        progressDialog = ProgressDialog(this)

        auth = Firebase.auth

        btnBack = findViewById(R.id.btn_back)
        btnBack?.setOnClickListener {
            onBackPressed()
        }


        textfullname = findViewById(R.id.text_fullname)

        textnumberQuestion = findViewById(R.id.text_number_questions)
        TextIncorrect = findViewById(R.id.text_incorrect_general)
        textCorrect = findViewById(R.id.text_correct_general)
        textTimePlayed = findViewById(R.id.text_time_played)
        textTipoOperacion = findViewById(R.id.text_tipo_operacion)
        textbestPoints = findViewById(R.id.text_best_point)

        pieChart = findViewById(R.id.pieChart)

        getUserInformation()

        initPieChart()
    }

    private fun getUserInformation(){

        val idUser = intent.getStringExtra("userId")
        val type = intent.getStringExtra("type")


        if (type != null && type.equals("Suma", ignoreCase = true)) {
            progressDialog!!.show()
            progressDialog?.setContentView(R.layout.charge_dialog)
            Objects.requireNonNull(progressDialog!!.window)?.setBackgroundDrawableResource(android.R.color.transparent)
            db.collection("AllResultsSum").whereEqualTo("userId", idUser).get()
                .addOnSuccessListener { dataSnapshot ->

                    var sumQuestions = 0
                    var correctAnswers = 0
                    var incorrectAnswers = 0
                    var timeplayed = 0

                    if (!dataSnapshot.isEmpty){

                        for (data in dataSnapshot.documents) {
                            progressDialog?.dismiss()

                            val name = data.getString("name").orEmpty()
                            val lastname = data.getString("lastname").orEmpty()
                            val type = data.getString("type").orEmpty()
                            val bestPoints = (data.getLong("bestPoints") ?: 0L).toInt()

                            sumQuestions += (data.getLong("numberofQuestions") ?: 0L).toInt()
                            correctAnswers += (data.getLong("correctAnswers") ?: 0L).toInt()
                            incorrectAnswers += (data.getLong("incorrectAnswers") ?: 0L).toInt()
                            timeplayed += (data.getLong("timePlayed") ?: 0L).toInt()

                            textTipoOperacion?.text = type
                            textfullname?.text = listOf(name, lastname).filter { it.isNotBlank() }.joinToString(" ")
                            textnumberQuestion?.text = sumQuestions.toString()
                            TextIncorrect?.text = incorrectAnswers.toString()
                            textCorrect?.text = correctAnswers.toString()
                            textTimePlayed?.text = "$timeplayed\rSegundos"
                            textbestPoints?.text = "$bestPoints\rpuntos"


                            pieChart?.setUsePercentValues(true)
                            val dataEntries = ArrayList<PieEntry>()
                            dataEntries.add(PieEntry(textCorrect?.text.toString().toFloat(), "Correctas"))
                            dataEntries.add(PieEntry(TextIncorrect?.text.toString().toFloat(), "Incorrectas"))

                            val colors: ArrayList<Int> = ArrayList()
                            colors.add(Color.parseColor("#4DD0E1"))
                            colors.add(Color.parseColor("#FFF176"))

                            val dataSet = PieDataSet(dataEntries, "")
                            val datachart = PieData(dataSet)
                            datachart.setValueTextSize(15f)

                            // In Percentage
                            datachart.setValueFormatter(PercentFormatter())
                            dataSet.sliceSpace = 3f
                            dataSet.colors = colors
                            pieChart?.data = datachart
                            datachart.setValueTextSize(15f)
                            pieChart?.setExtraOffsets(5f, 10f, 5f, 5f)
                            pieChart?.animateY(1400, Easing.EaseInOutQuad)

                            //create hole in center
                            pieChart?.holeRadius = 58f
                            pieChart?.transparentCircleRadius = 61f
                            pieChart?.isDrawHoleEnabled = true
                            pieChart?.setHoleColor(Color.WHITE)


                            //add text in cente
                            pieChart?.setDrawCenterText(true)
                            pieChart?.centerText = "EstadÃ­stica"
                            pieChart?.setCenterTextSize(15f)
                            pieChart?.invalidate()

                        }
                    }else{
                        progressDialog?.dismiss()
                        linearnoData?.visibility = View.VISIBLE
                        constraintData?.visibility = View.GONE
                        Log.v(TAG,"No data found: $sumQuestions")
                    }

                }.addOnFailureListener { error ->
                    showAppError(error)
                    linearnoData?.visibility = View.VISIBLE
                    constraintData?.visibility = View.GONE
                    progressDialog?.dismiss()
                    Log.v(TAG,"No data found $error")
                }
        }

        if (type != null && type.equals("Resta", ignoreCase = true)) {
            progressDialog!!.show()
            progressDialog?.setContentView(R.layout.charge_dialog)
            Objects.requireNonNull(progressDialog!!.window)?.setBackgroundDrawableResource(android.R.color.transparent)
            db.collection("AllResultsRest").whereEqualTo("userId", idUser).get()
                .addOnSuccessListener { dataSnapshot ->

                    var sumQuestions = 0
                    var correctAnswers = 0
                    var incorrectAnswers = 0
                    var timeplayed = 0

                    if (!dataSnapshot.isEmpty){

                        for (data in dataSnapshot.documents) {
                            progressDialog?.dismiss()

                            val name = data.getString("name").orEmpty()
                            val lastname = data.getString("lastname").orEmpty()
                            val type = data.getString("type").orEmpty()
                            val bestPoints = (data.getLong("bestPoints") ?: 0L).toInt()

                            sumQuestions += (data.getLong("numberofQuestions") ?: 0L).toInt()
                            correctAnswers += (data.getLong("correctAnswers") ?: 0L).toInt()
                            incorrectAnswers += (data.getLong("incorrectAnswers") ?: 0L).toInt()
                            timeplayed += (data.getLong("timePlayed") ?: 0L).toInt()

                            textTipoOperacion?.text = type
                            textfullname?.text = listOf(name, lastname).filter { it.isNotBlank() }.joinToString(" ")
                            textnumberQuestion?.text = sumQuestions.toString()
                            TextIncorrect?.text = incorrectAnswers.toString()
                            textCorrect?.text = correctAnswers.toString()
                            textTimePlayed?.text = "$timeplayed\rSegundos"
                            textbestPoints?.text = "$bestPoints\rpuntos"


                            pieChart?.setUsePercentValues(true)
                            val dataEntries = ArrayList<PieEntry>()
                            dataEntries.add(PieEntry(textCorrect?.text.toString().toFloat(), "Correctas"))
                            dataEntries.add(PieEntry(TextIncorrect?.text.toString().toFloat(), "Incorrectas"))

                            val colors: ArrayList<Int> = ArrayList()
                            colors.add(Color.parseColor("#4DD0E1"))
                            colors.add(Color.parseColor("#FFF176"))

                            val dataSet = PieDataSet(dataEntries, "")
                            val datachart = PieData(dataSet)
                            datachart.setValueTextSize(15f)

                            // In Percentage
                            datachart.setValueFormatter(PercentFormatter())
                            dataSet.sliceSpace = 3f
                            dataSet.colors = colors
                            pieChart?.data = datachart
                            datachart.setValueTextSize(15f)
                            pieChart?.setExtraOffsets(5f, 10f, 5f, 5f)
                            pieChart?.animateY(1400, Easing.EaseInOutQuad)

                            //create hole in center
                            pieChart?.holeRadius = 58f
                            pieChart?.transparentCircleRadius = 61f
                            pieChart?.isDrawHoleEnabled = true
                            pieChart?.setHoleColor(Color.WHITE)


                            //add text in cente
                            pieChart?.setDrawCenterText(true)
                            pieChart?.centerText = "EstadÃ­stica"
                            pieChart?.setCenterTextSize(15f)
                            pieChart?.invalidate()

                        }
                    }else{
                        progressDialog?.dismiss()
                        linearnoData?.visibility = View.VISIBLE
                        constraintData?.visibility = View.GONE
                        Log.v(TAG,"No data found: $sumQuestions")
                    }

                }.addOnFailureListener { error ->
                    showAppError(error)
                    linearnoData?.visibility = View.VISIBLE
                    constraintData?.visibility = View.GONE
                    progressDialog?.dismiss()
                    Log.v(TAG,"No data found $error")
                }
        }

        if (type != null && type.equals("Multiplicacion", ignoreCase = true)) {
            progressDialog!!.show()
            progressDialog?.setContentView(R.layout.charge_dialog)
            Objects.requireNonNull(progressDialog!!.window)?.setBackgroundDrawableResource(android.R.color.transparent)
            db.collection("AllResultsMul").whereEqualTo("userId", idUser).get()
                .addOnSuccessListener { dataSnapshot ->

                    var sumQuestions = 0
                    var correctAnswers = 0
                    var incorrectAnswers = 0
                    var timeplayed = 0

                    if (!dataSnapshot.isEmpty){

                        for (data in dataSnapshot.documents) {
                            progressDialog?.dismiss()

                            val name = data.getString("name").orEmpty()
                            val lastname = data.getString("lastname").orEmpty()
                            val type = data.getString("type").orEmpty()
                            val bestPoints = (data.getLong("bestPoints") ?: 0L).toInt()

                            sumQuestions += (data.getLong("numberofQuestions") ?: 0L).toInt()
                            correctAnswers += (data.getLong("correctAnswers") ?: 0L).toInt()
                            incorrectAnswers += (data.getLong("incorrectAnswers") ?: 0L).toInt()
                            timeplayed += (data.getLong("timePlayed") ?: 0L).toInt()

                            textTipoOperacion?.text = type
                            textfullname?.text = listOf(name, lastname).filter { it.isNotBlank() }.joinToString(" ")
                            textnumberQuestion?.text = sumQuestions.toString()
                            TextIncorrect?.text = incorrectAnswers.toString()
                            textCorrect?.text = correctAnswers.toString()
                            textTimePlayed?.text = "$timeplayed\rSegundos"
                            textbestPoints?.text = "$bestPoints\rpuntos"


                            pieChart?.setUsePercentValues(true)
                            val dataEntries = ArrayList<PieEntry>()
                            dataEntries.add(PieEntry(textCorrect?.text.toString().toFloat(), "Correctas"))
                            dataEntries.add(PieEntry(TextIncorrect?.text.toString().toFloat(), "Incorrectas"))

                            val colors: ArrayList<Int> = ArrayList()
                            colors.add(Color.parseColor("#4DD0E1"))
                            colors.add(Color.parseColor("#FFF176"))

                            val dataSet = PieDataSet(dataEntries, "")
                            val datachart = PieData(dataSet)
                            datachart.setValueTextSize(15f)

                            // In Percentage
                            datachart.setValueFormatter(PercentFormatter())
                            dataSet.sliceSpace = 3f
                            dataSet.colors = colors
                            pieChart?.data = datachart
                            datachart.setValueTextSize(15f)
                            pieChart?.setExtraOffsets(5f, 10f, 5f, 5f)
                            pieChart?.animateY(1400, Easing.EaseInOutQuad)

                            //create hole in center
                            pieChart?.holeRadius = 58f
                            pieChart?.transparentCircleRadius = 61f
                            pieChart?.isDrawHoleEnabled = true
                            pieChart?.setHoleColor(Color.WHITE)


                            //add text in cente
                            pieChart?.setDrawCenterText(true)
                            pieChart?.centerText = "EstadÃ­stica"
                            pieChart?.setCenterTextSize(15f)
                            pieChart?.invalidate()

                        }
                    }else{
                        progressDialog?.dismiss()
                        linearnoData?.visibility = View.VISIBLE
                        constraintData?.visibility = View.GONE
                        Log.v(TAG,"No data found: $sumQuestions")
                    }

                }.addOnFailureListener { error ->
                    showAppError(error)
                    linearnoData?.visibility = View.VISIBLE
                    constraintData?.visibility = View.GONE
                    progressDialog?.dismiss()
                    Log.v(TAG,"No data found $error")
                }
        }

        if (type != null && type.equals("division", ignoreCase = true)) {
            progressDialog!!.show()
            progressDialog?.setContentView(R.layout.charge_dialog)
            Objects.requireNonNull(progressDialog!!.window)?.setBackgroundDrawableResource(android.R.color.transparent)
            db.collection("AllResultsDiv").whereEqualTo("userId", idUser).get()
                .addOnSuccessListener { dataSnapshot ->

                    var sumQuestions = 0
                    var correctAnswers = 0
                    var incorrectAnswers = 0
                    var timeplayed = 0

                    if (!dataSnapshot.isEmpty){

                        for (data in dataSnapshot.documents) {
                            progressDialog?.dismiss()

                            val name = data.getString("name").orEmpty()
                            val lastname = data.getString("lastname").orEmpty()
                            val type = data.getString("type").orEmpty()
                            val bestPoints = (data.getLong("bestPoints") ?: 0L).toString()

                            sumQuestions += (data.getLong("numberofQuestions") ?: 0L).toInt()
                            correctAnswers += (data.getLong("correctAnswers") ?: 0L).toInt()
                            incorrectAnswers += (data.getLong("incorrectAnswers") ?: 0L).toInt()
                            timeplayed += (data.getLong("timePlayed") ?: 0L).toInt()

                            textTipoOperacion?.text = type
                            textfullname?.text = listOf(name, lastname).filter { it.isNotBlank() }.joinToString(" ")
                            textnumberQuestion?.text = sumQuestions.toString()
                            TextIncorrect?.text = incorrectAnswers.toString()
                            textCorrect?.text = correctAnswers.toString()
                            textTimePlayed?.text = "$timeplayed\rSegundos"
                            textbestPoints?.text = bestPoints


                            pieChart?.setUsePercentValues(true)
                            val dataEntries = ArrayList<PieEntry>()
                            dataEntries.add(PieEntry(textCorrect?.text.toString().toFloat(), "Correctas"))
                            dataEntries.add(PieEntry(TextIncorrect?.text.toString().toFloat(), "Incorrectas"))

                            val colors: ArrayList<Int> = ArrayList()
                            colors.add(Color.parseColor("#4DD0E1"))
                            colors.add(Color.parseColor("#FFF176"))

                            val dataSet = PieDataSet(dataEntries, "")
                            val datachart = PieData(dataSet)
                            datachart.setValueTextSize(15f)

                            // In Percentage
                            datachart.setValueFormatter(PercentFormatter())
                            dataSet.sliceSpace = 3f
                            dataSet.colors = colors
                            pieChart?.data = datachart
                            datachart.setValueTextSize(15f)
                            pieChart?.setExtraOffsets(5f, 10f, 5f, 5f)
                            pieChart?.animateY(1400, Easing.EaseInOutQuad)

                            //create hole in center
                            pieChart?.holeRadius = 58f
                            pieChart?.transparentCircleRadius = 61f
                            pieChart?.isDrawHoleEnabled = true
                            pieChart?.setHoleColor(Color.WHITE)


                            //add text in cente
                            pieChart?.setDrawCenterText(true)
                            pieChart?.centerText = "EstadÃ­stica"
                            pieChart?.setCenterTextSize(15f)
                            pieChart?.invalidate()

                        }
                    }else{
                        progressDialog?.dismiss()
                        linearnoData?.visibility = View.VISIBLE
                        constraintData?.visibility = View.GONE
                        Log.v(TAG,"No data found: $sumQuestions")
                    }

                }.addOnFailureListener { error ->
                    showAppError(error)
                    linearnoData?.visibility = View.VISIBLE
                    constraintData?.visibility = View.GONE
                    progressDialog?.dismiss()
                    Log.v(TAG,"No data found $error")
                }
        }
    }

    private fun initPieChart() {
        pieChart?.setUsePercentValues(true)
        pieChart?.description?.text = ""
        //hollow pie chart
        pieChart?.isDrawHoleEnabled = false
        pieChart?.setTouchEnabled(false)
        pieChart?.setDrawEntryLabels(false)
        //adding padding
        pieChart?.setExtraOffsets(20f, 0f, 20f, 20f)
        pieChart?.setUsePercentValues(true)
        pieChart?.isRotationEnabled = false
        pieChart?.setDrawEntryLabels(false)
        pieChart?.legend?.orientation = Legend.LegendOrientation.VERTICAL
        pieChart?.legend?.isWordWrapEnabled = true

    }

}