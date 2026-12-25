package devpaul.business.piensarapido.activities.detaildashboard.perfil.operations.historical

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import devpaul.business.piensarapido.R
import devpaul.business.piensarapido.adapter.PointsDetailedAdapter
import devpaul.business.piensarapido.model.PointsDetailed
import devpaul.business.piensarapido.activities.detaildashboard.perfil.operations.laderboard.LaderboardActivity
import devpaul.business.piensarapido.ui.error.showAppError
import devpaul.business.piensarapido.ui.loading.CompactLoadingDialog

class ViewHistoricalStudentActivity : AppCompatActivity() {
    private var listener: ListenerRegistration? = null
    private var loading: CompactLoadingDialog? = null
    override fun onCreate(state: Bundle?) {
        super.onCreate(state); setContentView(R.layout.activity_view_historical_student)
        findViewById<View>(R.id.btn_back).setOnClickListener { finish() }
        val type = intent.getStringExtra("type") ?: "Suma"
        findViewById<View>(R.id.laderboard).setOnClickListener {
            startActivity(
                Intent(
                    this,
                    LaderboardActivity::class.java
                ).putExtra("type", type).putExtra("userId", Firebase.auth.currentUser?.uid)
            )
        }
        val uid = Firebase.auth.currentUser?.uid
        if (uid == null) {
            showAppError(
                FirebaseFirestoreException(
                    "session",
                    FirebaseFirestoreException.Code.UNAUTHENTICATED
                )
            )
            return
        }
        val path = when (type) {
            "Resta" -> "AllResultsRest"; "Multiplicacion" -> "AllResultsMul"; "Division" -> "AllResultsDiv"; else -> "AllResultsSum"
        }
        val recycler = findViewById<RecyclerView>(R.id.recyclerView)
        recycler.layoutManager = LinearLayoutManager(this)
        val entries = arrayListOf<PointsDetailed>();
        val adapter = PointsDetailedAdapter(this, entries); recycler.adapter = adapter
        loading = CompactLoadingDialog(this).also { it.show() }
        listener = Firebase.firestore.collection(path).whereEqualTo("userId", uid)
            .addSnapshotListener { result, error ->
                loading?.dismiss()
                if (isFinishing || isDestroyed) return@addSnapshotListener
                if (error != null || result == null) {
                    showAppError(error); return@addSnapshotListener
                }
                entries.clear(); entries.addAll(result.toObjects(PointsDetailed::class.java)); adapter.notifyDataSetChanged()
                recycler.visibility = if (entries.isEmpty()) View.GONE else View.VISIBLE
                findViewById<View>(R.id.linearlayout_nodata).visibility =
                    if (entries.isEmpty()) View.VISIBLE else View.GONE
            }
    }

    override fun onDestroy() {
        listener?.remove(); loading?.dismiss(); super.onDestroy()
    }
}
