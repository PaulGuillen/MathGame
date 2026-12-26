package devpaul.business.piensarapido.ui.shell

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ScrollView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import com.google.firebase.auth.FirebaseAuth
import devpaul.business.piensarapido.R
import devpaul.business.piensarapido.challenge.Campaign
import devpaul.business.piensarapido.challenge.ChallengeMapHeader
import devpaul.business.piensarapido.challenge.ChallengeMapView
import devpaul.business.piensarapido.challenge.ChallengeStore
import devpaul.business.piensarapido.challenge.ExploreWorldsActivity
import devpaul.business.piensarapido.challenge.Level

class ChallengeFragment : Fragment(R.layout.fragment_challenge) {
    private var store: ChallengeStore? = null
    override fun onResume() {
        super.onResume()
        store = ChallengeStore(requireContext(), FirebaseAuth.getInstance().currentUser?.uid ?: "guest")
        render()
        view?.findViewById<ChallengeMapView>(R.id.challenge_map)?.setPulseActive(parentFragmentManager.findFragmentByTag(LevelDetailSheet.TAG) == null)
    }
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        parentFragmentManager.setFragmentResultListener(LevelDetailSheet.CLOSED, viewLifecycleOwner) { _, _ ->
            this.view?.findViewById<ChallengeMapView>(R.id.challenge_map)?.setPulseActive(isResumed)
        }
    }

    private var selected = -1
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        selected = savedInstanceState?.getInt("questWorld", -1) ?: -1
    }
    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt("questWorld", selected)
    }
    private val worldPicker = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val world = result.data?.getIntExtra(ExploreWorldsActivity.EXTRA_WORLD, -1) ?: -1
            val currentStore = ChallengeStore(requireContext(), FirebaseAuth.getInstance().currentUser?.uid ?: "guest")
            if (world in Campaign.worlds.indices && currentStore.load().missing(Campaign.levels[world * 10]) == null) {
                if (selected != world) currentStore.scroll = -1
                selected = world
                store = currentStore
                if (isResumed) render()
            }
        }
    }

    private fun explore() {
        worldPicker.launch(Intent(requireContext(), ExploreWorldsActivity::class.java)
            .putExtra(ExploreWorldsActivity.EXTRA_WORLD, selected))
    }

    fun showWorld(world: Int) {
        val currentStore = ChallengeStore(requireContext(), FirebaseAuth.getInstance().currentUser?.uid ?: "guest")
        if (world !in Campaign.worlds.indices || currentStore.load().missing(Campaign.levels[world * 10]) != null) return
        if (selected != world) currentStore.scroll = -1
        selected = world; store = currentStore
        if (view != null) render()
    }

    private fun render() {
        val content = view ?: return
        val map = content.findViewById<ChallengeMapView>(R.id.challenge_map)
        val scroll = content.findViewById<ScrollView>(R.id.challenge_scroll)
        val progress = store!!.load()
        val next = Campaign.levels.firstOrNull { progress.missing(it) == null && (progress.best[it.id]?.stars ?: 0) == 0 }
        if (selected !in Campaign.worlds.indices || progress.missing(Campaign.levels[selected * 10]) != null) {
            selected = next?.world ?: Campaign.levels.last { progress.missing(it) == null }.world
        }
        content.findViewById<ChallengeMapHeader>(R.id.challenge_map_header).bind(selected, progress) { explore() }
        map.bind(selected, progress, { detail(it) }) { level ->
            when {
                level.id in progress.chests -> Toast.makeText(requireContext(), "Este cofre ya está abierto", Toast.LENGTH_SHORT).show()
                (progress.best[level.id]?.stars ?: 0) == 0 -> Toast.makeText(requireContext(), "Aprueba el nivel ${level.number} para abrir este cofre", Toast.LENGTH_LONG).show()
                else -> {
                    store!!.scroll = scroll.scrollY
                    runCatching { store!!.claim(level.id) }.onFailure {
                        Toast.makeText(requireContext(), "No se pudo guardar el cofre", Toast.LENGTH_SHORT).show()
                    }
                    render()
                }
            }
        }
        val saved = store!!.scroll
        scroll.post {
            if (view === content) scroll.scrollTo(0, if (saved >= 0) saved else (map.currentTop() - scroll.height / 2).coerceAtLeast(0))
        }
    }
    private fun detail(level: Level) {
        if (parentFragmentManager.findFragmentByTag(LevelDetailSheet.TAG) != null) return
        view?.findViewById<ChallengeMapView>(R.id.challenge_map)?.setPulseActive(false)
        LevelDetailSheet.create(level.id).show(parentFragmentManager, LevelDetailSheet.TAG)
    }
    override fun onPause() {
        view?.findViewById<ChallengeMapView>(R.id.challenge_map)?.setPulseActive(false)
        view?.findViewById<ScrollView>(R.id.challenge_scroll)?.let { store?.scroll = it.scrollY }
        super.onPause()
    }
    companion object {
        val names = listOf("Principiante", "Intermedio", "Avanzado", "Experto", "Contrarreloj", "Memoria", "Número oculto", "Supervivencia", "Frenesí", "Jefe")
        val objectives = listOf("5 preguntas con cuatro alternativas. 70 / 85 / 100 % para 1 / 2 / 3 estrellas.", "10 preguntas con cuatro alternativas. 70 / 85 / 100 %.", "10 preguntas con cuatro alternativas. 70 / 85 / 100 %.", "15 preguntas con cuatro alternativas. 70 / 85 / 100 %.", "Consigue 8 / 12 / 16 aciertos netos. Cada error resta uno, mínimo cero.", "Memoriza 10 operaciones y selecciona la respuesta correcta. 70 / 85 / 100 %.", "Selecciona el operando oculto en 10 preguntas. 70 / 85 / 100 %.", "Consigue 8 / 12 / 15 aciertos seguidos. El primer error termina la partida.", "20 preguntas con alternativas en cuatro bloques de dificultad creciente. 70 / 85 / 100 %.", "Derrota al jefe de 1000 PV con tres corazones y hasta 20 preguntas. 60 de daño; 100 antes de 3 s; cada quinto acierto seguido añade 150. Al 50 % pasa a experto. Las estrellas equivalen a corazones restantes.")
    }
}
