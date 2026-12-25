package devpaul.business.piensarapido.ui.shell

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import devpaul.business.piensarapido.R
import devpaul.business.piensarapido.activities.detaildashboard.perfil.operations.OperationStatsController

class StatsFragment : Fragment(R.layout.activity_perfil) {
    private var controller: OperationStatsController? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        view.findViewById<View>(R.id.stats_toolbar).visibility = View.GONE
        view.findViewById<View>(R.id.stats_toolbar_divider).visibility = View.GONE
        controller = OperationStatsController(
            requireActivity() as AppCompatActivity, view,
            segmentedOperations = true,
            operationCardIds = listOf(
                R.id.sumar_data,
                R.id.restar_data,
                R.id.multiplicar_data,
                R.id.division_data
            )
        ).also { it.bind(savedInstanceState) }
    }

    override fun onStart() {
        super.onStart(); controller?.start()
    }

    override fun onStop() {
        controller?.stop(); super.onStop()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        controller?.saveState(outState)
        super.onSaveInstanceState(outState)
    }

    override fun onDestroyView() {
        controller?.stop()
        controller = null
        super.onDestroyView()
    }
}
