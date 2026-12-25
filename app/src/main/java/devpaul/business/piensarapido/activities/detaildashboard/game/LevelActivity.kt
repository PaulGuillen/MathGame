package devpaul.business.piensarapido.activities.detaildashboard.game

import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.google.android.material.appbar.MaterialToolbar
import devpaul.business.piensarapido.R
import devpaul.business.piensarapido.activities.detaildashboard.game.sum.SumActivity
import devpaul.business.piensarapido.activities.detaildashboard.game.rest.RestActivity
import devpaul.business.piensarapido.activities.detaildashboard.game.mult.MultActivity
import devpaul.business.piensarapido.activities.detaildashboard.game.division.DivisionActivity

class LevelActivity : AppCompatActivity() {
    override fun onCreate(state: Bundle?) {
        super.onCreate(state); setContentView(R.layout.activity_level)
        findViewById<MaterialToolbar>(R.id.level_toolbar).setNavigationOnClickListener { finish() }
        val operation = when {
            intent.getStringExtra("div") == "/" -> R.string.level_div
            intent.getStringExtra("sum") == "+" -> R.string.level_sum
            intent.getStringExtra("rest") == "-" -> R.string.level_rest
            else -> R.string.level_mult
        }
        findViewById<TextView>(R.id.level_operation).text =
            getString(R.string.level_operation, getString(operation))
        window.statusBarColor = ContextCompat.getColor(this, R.color.design_surface)
        window.navigationBarColor = ContextCompat.getColor(this, R.color.design_background)
        window.decorView.post {
            WindowInsetsControllerCompat(window, window.decorView).apply {
                val light =
                    resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK != Configuration.UI_MODE_NIGHT_YES
                isAppearanceLightStatusBars = light
                isAppearanceLightNavigationBars = light
            }
        }
        mapOf(
            R.id.cardview_facil to "facil",
            R.id.cardview_intermedio to "intermedio",
            R.id.cardview_avanzado to "avanzado",
            R.id.cardview_experto to "experto"
        ).forEach { (id, level) ->
            findViewById<View>(id).setOnClickListener {
                val destination = when {
                    intent.getStringExtra("div") == "/" -> DivisionActivity::class.java
                    intent.getStringExtra("sum") == "+" -> SumActivity::class.java
                    intent.getStringExtra("rest") == "-" -> RestActivity::class.java
                    else -> MultActivity::class.java
                }
                startActivity(Intent(this, destination).putExtra("level", level))
            }
        }
    }
}
