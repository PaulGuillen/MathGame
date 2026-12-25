package devpaul.business.piensarapido.activities.detaildashboard.perfil

import devpaul.business.piensarapido.R
import devpaul.business.piensarapido.activities.detaildashboard.perfil.operations.OperationStatsActivity

class PerfilActivity : OperationStatsActivity() {
    override val statsLayout = R.layout.activity_perfil
    override val toolbarId = R.id.stats_toolbar
    override val segmentedOperations = true
    override val operationCardIds = listOf(
        R.id.sumar_data, R.id.restar_data, R.id.multiplicar_data, R.id.division_data
    )
}
