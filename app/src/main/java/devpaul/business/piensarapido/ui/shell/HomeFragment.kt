package devpaul.business.piensarapido.ui.shell

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import devpaul.business.piensarapido.R
import devpaul.business.piensarapido.activities.detaildashboard.game.LevelActivity

class HomeFragment : Fragment(R.layout.fragment_home) {
    override fun onViewCreated(view: View, state: Bundle?) {
        mapOf(
            R.id.cardview_suma to "sum",
            R.id.cardview_resta to "rest",
            R.id.cardview_multiplicacion to "mult",
            R.id.cardview_division to "div"
        ).forEach { (id, operation) ->
            view.findViewById<View>(id).setOnClickListener {
                startActivity(Intent(requireContext(), LevelActivity::class.java).apply {
                    putExtra(
                        operation, when (operation) {
                            "sum" -> "+"; "rest" -> "-"; "div" -> "/"; else -> "*"
                        }
                    )
                })
            }
        }
    }
}
