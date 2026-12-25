package devpaul.business.piensarapido.ui.shell

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.button.MaterialButton
import com.google.firebase.auth.FirebaseAuth
import devpaul.business.piensarapido.challenge.Campaign
import devpaul.business.piensarapido.challenge.ChallengeActivity
import devpaul.business.piensarapido.challenge.ChallengeMapHeader
import devpaul.business.piensarapido.challenge.ChallengeMapView
import devpaul.business.piensarapido.challenge.ChallengeStore
import devpaul.business.piensarapido.challenge.Level
import devpaul.business.piensarapido.challenge.panel
import devpaul.business.piensarapido.challenge.Progress
import devpaul.business.piensarapido.challenge.QuestArt
import devpaul.business.piensarapido.R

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
    private var sheet: BottomSheetDialog? = null
    private val operations = listOf("Suma", "Resta", "Multiplicación", "División", "Operaciones mixtas", "Combinadas", "Todas las operaciones")
    private val titles = Campaign.worlds.map { it.name }

    private fun label(value: String, size: Int = 14, tint: Int = QuestArt.ink) =
        TextView(requireContext()).apply {
            text = value
            textSize = size.toFloat()
            setTextColor(tint)
            gravity = Gravity.CENTER
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setPadding(dp(5), dp(6), dp(5), dp(6))
        }

    private fun column() = LinearLayout(requireContext()).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
    }

    private fun strip(vararg values: String) = LinearLayout(requireContext()).apply {
        values.forEach { value ->
            addView(label(value, 13).apply {
                panel(Color.WHITE)
                minHeight = dp(44)
            }, LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(dp(2), dp(4), dp(2), dp(4)) })
        }
    }

    private fun card(index: Int, progress: Progress, compact: Boolean): View {
        val world = Campaign.worlds[index]
        val locked = progress.missing(Campaign.levels[index * 10]) != null
        val count = progress.best.count { it.key / 10 == index && it.value.stars > 0 }
        val status = when {
            locked -> "🔒 Vence a " + Campaign.worlds[index - 1].boss
            else -> "$count/10 niveles     ★ ${progress.worldStars(index)}/30     " + if (compact) "Cambiar  ›" else "Continuar  ›"
        }
        return FrameLayout(requireContext()).apply {
            background = android.graphics.drawable.GradientDrawable().apply {
                cornerRadius = dp(20).toFloat()
                setColor(Color.BLACK)
            }
            clipToOutline = true
            addView(ImageView(context).apply {
                setImageResource(QuestArt.worlds[index])
                scaleType = ImageView.ScaleType.CENTER_CROP
                alpha = if (locked) .45f else .64f
            }, FrameLayout.LayoutParams(-1, -1))
            addView(column().apply {
                minimumHeight = dp(128)
                gravity = Gravity.CENTER
                setPaddingRelative(dp(6), dp(8), dp(104), dp(8))
                setBackgroundColor(0x65000000)
                addView(label("MUNDO ${index + 1}  ·  ${operations[index]}", 12, Color.WHITE))
                addView(label(titles[index], 19, Color.WHITE))
                addView(label("Jefe · ${world.boss}", 15, 0xffffde89.toInt()))
                addView(label(status, 14, Color.WHITE))
                if (!locked) addView(android.widget.ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal).apply {
                    max = 10
                    progressTintList = android.content.res.ColorStateList.valueOf(0xffbde98c.toInt())
                    setProgress(count)
                }, LinearLayout.LayoutParams(-1, dp(10)))
            }, FrameLayout.LayoutParams(-1, -2))
            // Reuse the battle artwork. Keep the portrait clear of the text.
            addView(ImageView(context).apply {
                setImageResource(QuestArt.enemy(index, false))
                scaleType = ImageView.ScaleType.CENTER_CROP
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                panel(Color.BLACK, 14)
                clipToOutline = true
            }, FrameLayout.LayoutParams(dp(90), dp(112), Gravity.END or Gravity.CENTER_VERTICAL).apply {
                marginEnd = dp(7)
            })
            if (!locked) setOnClickListener {
                if (compact) explore(progress) else {
                    selected = index
                    store?.scroll = -1
                    sheet?.dismiss()
                    render()
                }
            }
        }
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
        content.findViewById<ChallengeMapHeader>(R.id.challenge_map_header).bind(selected, progress) { explore(progress) }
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
    private fun showSheet(body: LinearLayout) {
        sheet?.dismiss()
        body.setPadding(dp(16), dp(16), dp(16), dp(24))
        body.panel(QuestArt.paper)
        sheet = BottomSheetDialog(requireContext()).apply {
            setContentView(ScrollView(context).apply { addView(body) })
            show()
            behavior.state = com.google.android.material.bottomsheet.BottomSheetBehavior.STATE_EXPANDED
        }
    }

    private fun explore(progress: Progress) {
        val body = column()
        body.addView(label("Explorar mundos   ★ ${progress.best.values.sumOf { it.stars }}/${Campaign.levels.size * 3}", 20))
        titles.indices.forEach { i ->
            body.addView(card(i, progress, false), LinearLayout.LayoutParams(-1,-2).apply { topMargin = dp(10) })
        }
        showSheet(body)
    }

    private fun detail(level: Level) {
        if (parentFragmentManager.findFragmentByTag(LevelDetailSheet.TAG) != null) return
        view?.findViewById<ChallengeMapView>(R.id.challenge_map)?.setPulseActive(false)
        LevelDetailSheet.create(level.id).show(parentFragmentManager, LevelDetailSheet.TAG)
    }
    override fun onDestroyView() {
        sheet?.dismiss()
        sheet = null
        super.onDestroyView()
    }
    override fun onPause() {
        view?.findViewById<ChallengeMapView>(R.id.challenge_map)?.setPulseActive(false)
        view?.findViewById<ScrollView>(R.id.challenge_scroll)?.let { store?.scroll = it.scrollY }
        super.onPause()
    }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    companion object {
        val names = listOf("Principiante", "Intermedio", "Avanzado", "Experto", "Contrarreloj", "Memoria", "Número oculto", "Supervivencia", "Frenesí", "Jefe")
        val objectives = listOf("5 preguntas con cuatro alternativas. 70 / 85 / 100 % para 1 / 2 / 3 estrellas.", "10 preguntas con cuatro alternativas. 70 / 85 / 100 %.", "10 preguntas con teclado. 70 / 85 / 100 %.", "15 preguntas con teclado. 70 / 85 / 100 %.", "Consigue 8 / 12 / 16 aciertos netos. Cada error resta uno, mínimo cero.", "Memoriza 10 operaciones y escribe su respuesta. 70 / 85 / 100 %.", "Encuentra el operando oculto en 10 preguntas. 70 / 85 / 100 %.", "Consigue 8 / 12 / 15 aciertos seguidos. El primer error termina la partida.", "20 preguntas en cuatro bloques de dificultad creciente. 70 / 85 / 100 %.", "Derrota al jefe de 1000 PV con tres corazones y hasta 20 preguntas. 60 de daño; 100 antes de 3 s; cada quinto acierto seguido añade 150. Al 50 % pasa a experto. Las estrellas equivalen a corazones restantes.")
    }
}
