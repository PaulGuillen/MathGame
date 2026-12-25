package devpaul.business.piensarapido.activities.detaildashboard.perfil.operations

import android.content.res.Configuration
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.google.android.material.appbar.MaterialToolbar
import devpaul.business.piensarapido.R

open class OperationStatsActivity : AppCompatActivity() {
    protected open val defaultOperation = StatsOperation.SUM
    protected open val statsLayout = R.layout.activity_operation_stats
    protected open val toolbarId = R.id.operation_toolbar
    protected open val segmentedOperations = false
    protected open val operationCardIds =
        listOf(R.id.stats_sum, R.id.stats_rest, R.id.stats_mult, R.id.stats_div)
    private lateinit var controller: OperationStatsController

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(statsLayout)
        controller = OperationStatsController(
            this, findViewById(android.R.id.content), defaultOperation,
            segmentedOperations, operationCardIds, intent.getStringExtra("type")
        )
        controller.bind(savedInstanceState)
        findViewById<MaterialToolbar>(toolbarId).setNavigationOnClickListener { finish() }
        applyStatsSystemBars()
    }

    override fun onStart() {
        super.onStart(); controller.start()
    }

    override fun onStop() {
        controller.stop(); super.onStop()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        controller.saveState(outState)
        super.onSaveInstanceState(outState)
    }

    internal fun showHistoryResult(hasRecords: Boolean) {
        controller.showHistoryResult(hasRecords)
    }
}

internal fun AppCompatActivity.applyStatsSystemBars() {
    window.statusBarColor = ContextCompat.getColor(this, R.color.design_surface)
    window.navigationBarColor = ContextCompat.getColor(this, R.color.design_background)
    window.decorView.post {
        val light =
            resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK != Configuration.UI_MODE_NIGHT_YES
        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = light
            isAppearanceLightNavigationBars = light
        }
    }
}
