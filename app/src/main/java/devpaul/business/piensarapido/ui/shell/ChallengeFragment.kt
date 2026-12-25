package devpaul.business.piensarapido.ui.shell

import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.auth.FirebaseAuth
import devpaul.business.piensarapido.R
import devpaul.business.piensarapido.challenge.Campaign
import devpaul.business.piensarapido.challenge.ChallengeActivity
import devpaul.business.piensarapido.challenge.ChallengeStore
import devpaul.business.piensarapido.challenge.Level
import devpaul.business.piensarapido.challenge.Progress

class ChallengeFragment : Fragment(R.layout.fragment_challenge) {
    private var store: ChallengeStore? = null
    override fun onResume() {
        super.onResume()
        store = ChallengeStore(requireContext(), FirebaseAuth.getInstance().currentUser?.uid ?: "guest")
        render()
    }
    private fun render() {
        val root = view?.findViewById<LinearLayout>(R.id.challenge_map) ?: return
        val scroll = requireView().findViewById<ScrollView>(R.id.challenge_scroll)
        root.removeAllViews()
        val progress = store!!.load()
        fun label(text: String, size: Float = 18f): TextView = TextView(requireContext()).apply {
            this.text = text; textSize = size; setTextColor(ContextCompat.getColor(context, R.color.design_ink))
            setPadding(dp(8), dp(16), dp(8), dp(16)); root.addView(this)
        }
        label("Tu aventura · ${progress.xp} XP · ${progress.gems} gemas", 22f)
        label("${if (FirebaseAuth.getInstance().currentUser == null) "Invitado" else "Tu campaña"} · Disponible sin conexión")
        if ((progress.best[39]?.stars ?: 0) > 0) label("¡Campaña completada! ${progress.best.values.sumOf { it.stars }} / 120 estrellas. Repite niveles para mejorar tus récords.")
        var current: View? = null
        val nextId = Campaign.levels.firstOrNull { progress.missing(it) == null && (progress.best[it.id]?.stars ?: 0) == 0 }?.id
        Campaign.worlds.forEachIndexed { world, data ->
            label("${world + 1}. ${data.name}\n${data.operation.symbol} · ${progress.worldStars(world)} / 30 estrellas · ${progress.best.filterKeys { it / 10 == world }.count { it.value.stars > 0 }} / 10 niveles", 22f)
            Campaign.levels.filter { it.world == world }.forEach { level ->
                val stars = progress.best[level.id]?.stars ?: 0
                val blocked = progress.missing(level)
                val button = MaterialButton(requireContext()).apply {
                    text = "${level.number}. ${if (level.number == 10) data.boss else names[level.number - 1]}\n${if (stars > 0) "✓ Completado · ${"★".repeat(stars)}" else if (blocked == null) "▷ Disponible" else "▣ Bloqueado"}"
                    isAllCaps = false; minHeight = dp(72); cornerRadius = dp(36); tag = level.world
                    icon = ContextCompat.getDrawable(context, if (stars > 0) R.drawable.ic_result_check_circle else if (blocked != null) R.drawable.ic_challenge_lock else R.drawable.ic_challenge)
                    if (blocked != null) {
                        backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(context, R.color.design_container))
                        setTextColor(ContextCompat.getColor(context, R.color.design_ink))
                        iconTint = ColorStateList.valueOf(ContextCompat.getColor(context, R.color.design_ink))
                    }
                    layoutParams = LinearLayout.LayoutParams(dp(260), LinearLayout.LayoutParams.WRAP_CONTENT).apply { gravity = if (level.number % 2 == 0) Gravity.END else Gravity.START }
                    setOnClickListener { detail(level) }
                }
                root.addView(button)
                if (level.id == nextId) current = button
                if (Progress.chestReward(level.id) > 0) {
                    root.addView(MaterialButton(requireContext()).apply {
                        text = if (level.id in progress.chests) "Cofre reclamado" else "Abrir cofre · ${Progress.chestReward(level.id)} gemas"
                        isAllCaps = false; minHeight = dp(48)
                        isEnabled = stars > 0 && level.id !in progress.chests
                        setOnClickListener { store!!.scroll = scroll.scrollY; store!!.claim(level.id); render() }
                    })
                }
                root.addView(View(requireContext()), LinearLayout.LayoutParams(1, dp(32)))
            }
        }
        scroll.post { scroll.scrollTo(0, if (store!!.scroll >= 0) store!!.scroll else ((current?.top ?: 0) - scroll.height / 2).coerceAtLeast(0)) }
    }
    private fun detail(level: Level) {
        val progress = store!!.load()
        val missing = progress.missing(level)
        val message = "${objectives[level.number - 1]}\n\n${if (level.number == 1) "Sin reloj" else if (level.globalTimer) "${level.seconds} s en total" else if (level.number == 6) "3 s para memorizar y 10 s para responder" else if (level.number == 9) "12 / 10 / 8 / 6 s por bloque" else "${level.seconds} s por pregunta"}\n25 XP por estrella nueva.\nRécord: ${progress.best[level.id]?.score ?: 0} puntos.\n${missing ?: "Una estrella basta para aprobar. Reintentos ilimitados."}"
        val dialog = MaterialAlertDialogBuilder(requireContext()).setTitle("Nivel ${level.number} · ${Campaign.worlds[level.world].name}").setMessage(message).setNegativeButton("Volver", null)
        if (missing == null) dialog.setPositiveButton(if ((progress.best[level.id]?.stars ?: 0) > 0) "Reintentar" else "Jugar") { _, _ ->
            startActivity(Intent(requireContext(), ChallengeActivity::class.java).putExtra("level", level.id))
        }
        dialog.show()
    }
    override fun onPause() { view?.findViewById<ScrollView>(R.id.challenge_scroll)?.let { store?.scroll = it.scrollY }; super.onPause() }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    companion object {
        val names = listOf("Principiante", "Intermedio", "Avanzado", "Experto", "Contrarreloj", "Memoria", "Número oculto", "Supervivencia", "Frenesí", "Jefe")
        val objectives = listOf("5 preguntas con cuatro alternativas. 70 / 85 / 100 % para 1 / 2 / 3 estrellas.", "10 preguntas con cuatro alternativas. 70 / 85 / 100 %.", "10 preguntas con teclado. 70 / 85 / 100 %.", "15 preguntas con teclado. 70 / 85 / 100 %.", "Consigue 8 / 12 / 16 aciertos netos. Cada error resta uno, mínimo cero.", "Memoriza 10 operaciones y escribe su respuesta. 70 / 85 / 100 %.", "Encuentra el operando oculto en 10 preguntas. 70 / 85 / 100 %.", "Consigue 8 / 12 / 15 aciertos seguidos. El primer error termina la partida.", "20 preguntas en cuatro bloques de dificultad creciente. 70 / 85 / 100 %.", "Derrota al jefe de 1000 PV con tres corazones y hasta 20 preguntas. 60 de daño; 100 antes de 3 s; cada quinto acierto seguido añade 150. Al 50 % pasa a experto. Las estrellas equivalen a corazones restantes.")
    }
}
