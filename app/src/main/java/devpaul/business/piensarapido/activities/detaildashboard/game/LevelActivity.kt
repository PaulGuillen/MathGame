package devpaul.business.piensarapido.activities.detaildashboard.game
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import devpaul.business.piensarapido.R
import devpaul.business.piensarapido.activities.MainActivity
import devpaul.business.piensarapido.activities.detaildashboard.game.sum.SumActivity
import devpaul.business.piensarapido.activities.detaildashboard.game.rest.RestActivity
import devpaul.business.piensarapido.activities.detaildashboard.game.mult.MultActivity
import devpaul.business.piensarapido.activities.detaildashboard.game.division.DivisionActivity
class LevelActivity : AppCompatActivity() {
 override fun onCreate(state: Bundle?) {
  super.onCreate(state);setContentView(R.layout.activity_level)
  findViewById<View>(R.id.btn_volver_dashboard).setOnClickListener { finish() }
  mapOf(R.id.cardview_facil to "facil",R.id.cardview_intermedio to "intermedio",R.id.cardview_avanzado to "avanzado",R.id.cardview_experto to "experto").forEach { (id,level) ->
   findViewById<View>(id).setOnClickListener {
    val destination = when {
     intent.getStringExtra("div") == "/" -> DivisionActivity::class.java
     intent.getStringExtra("sum") == "+" -> SumActivity::class.java
     intent.getStringExtra("rest") == "-" -> RestActivity::class.java
     else -> MultActivity::class.java
    }
    startActivity(Intent(this,destination).putExtra("level",level))
   }
  }
 }
}
