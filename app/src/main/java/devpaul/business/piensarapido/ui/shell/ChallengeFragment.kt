package devpaul.business.piensarapido.ui.shell

import android.content.Intent
import android.graphics.Color
import android.widget.ImageView
import android.widget.FrameLayout
import com.google.android.material.bottomsheet.BottomSheetDialog
import devpaul.business.piensarapido.challenge.QuestArt
import devpaul.business.piensarapido.challenge.panel
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.google.android.material.button.MaterialButton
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
        val root = view?.findViewById<LinearLayout>(R.id.challenge_map) ?: return
        val scroll = requireView().findViewById<ScrollView>(R.id.challenge_scroll)
        val progress = store!!.load()
        val next = Campaign.levels.firstOrNull { progress.missing(it) == null && (progress.best[it.id]?.stars ?: 0) == 0 }
        if (selected !in Campaign.worlds.indices || progress.missing(Campaign.levels[selected * 10]) != null) {
            selected = next?.world ?: Campaign.levels.last { progress.missing(it) == null }.world
        }
        root.removeAllViews()
        scroll.setBackgroundColor(QuestArt.paper)
        root.addView(strip("★ ${progress.best.values.sumOf { it.stars }}/${Campaign.levels.size * 3}", "💎 ${progress.gems}", "⚡ ${progress.xp} XP"))
        root.addView(card(selected, progress, true))
        if ((progress.best[Campaign.levels.lastIndex]?.stars ?: 0) > 0) root.addView(label("¡Campaña completada!", 18))
        if (next?.world == selected) {
            root.addView(label("¡Vamos por el siguiente reto!", 14, QuestArt.green).apply {
                val guide = ContextCompat.getDrawable(context, R.drawable.quest_map2)
                guide?.setBounds(0, 0, dp(42), dp(42))
                setCompoundDrawables(guide, null, null, null)
                compoundDrawablePadding = dp(8)
            }, LinearLayout.LayoutParams(-2, -2).apply { gravity = Gravity.CENTER_HORIZONTAL })
        }
        val stops = listOf(Gravity.START, Gravity.CENTER_HORIZONTAL, Gravity.END, Gravity.START, Gravity.END,
            Gravity.CENTER_HORIZONTAL, Gravity.START, Gravity.CENTER_HORIZONTAL, Gravity.END, Gravity.CENTER_HORIZONTAL)
        var current: View? = null
        Campaign.levels.filter { it.world == selected }.forEach { level ->
            val stars = progress.best[level.id]?.stars ?: 0
            val blocked = progress.missing(level) != null
            val active = level == next
            val boss = level.number == 10
            val name = if (boss) Campaign.worlds[selected].boss else names[level.number - 1]
            val node = column().apply {
                tag = selected
                val shade = when {
                    blocked -> 0xffdadfcf.toInt()
                    boss -> Color.RED
                    stars > 0 -> 0xff197338.toInt()
                    else -> 0xff91c849.toInt()
                }
                if (active) addView(label("▶ JUGAR", 12, Color.WHITE).apply { panel(QuestArt.green) })
                val badge = FrameLayout(context).apply {
                    panel(shade, 60)
                    elevation = dp(5).toFloat()
                    clipToOutline = true
                    if (boss) addView(ImageView(context).apply {
                        setImageResource(QuestArt.enemy(selected, false))
                        scaleType = ImageView.ScaleType.CENTER_CROP
                        if (blocked) alpha = .42f
                    }, FrameLayout.LayoutParams(-1, -1))
                    val icon = when {
                        blocked -> "🔒"
                        boss -> ""
                        else -> listOf("①","②","③","④","⏱","◉","?","♥","ϟ")[level.number - 1]
                    }
                    addView(label(icon, 28, if (stars > 0) Color.WHITE else QuestArt.ink), FrameLayout.LayoutParams(-1,-1))
                }
                val side = dp(if (boss) 94 else if (active) 80 else 68)
                addView(badge, LinearLayout.LayoutParams(side, side))
                if (stars > 0) addView(label("★".repeat(stars) + "☆".repeat(3 - stars), 16, 0xffad6200.toInt()))
                addView(label("${level.number}. $name", 13).apply { panel(QuestArt.paper) })
                contentDescription = "Nivel ${level.number}, $name, " + when {
                    blocked -> "Bloqueado"
                    stars > 0 -> "Completado, $stars estrellas"
                    else -> "Disponible"
                }
                isFocusable = true
                setOnClickListener { detail(level) }
            }
            root.addView(node, LinearLayout.LayoutParams(dp(128), -2).apply {
                gravity = stops[level.number - 1]
                topMargin = dp(18)
            })
            if (active) current = node
            val reward = Progress.chestReward(level.id)
            if (reward > 0) {
                val claimed = level.id in progress.chests
                root.addView(label(if (claimed) "✓ Cofre abierto" else "🎁  Cofre · $reward gemas").apply {
                    panel(Color.WHITE)
                    minHeight = dp(48)
                    if (!claimed && stars > 0) setOnClickListener {
                        store!!.scroll = scroll.scrollY
                        runCatching { store!!.claim(level.id) }.onFailure {
                            android.widget.Toast.makeText(context, "No se pudo guardar el cofre", android.widget.Toast.LENGTH_SHORT).show()
                        }
                        render()
                    }
                }, LinearLayout.LayoutParams(-2, -2).apply { gravity = Gravity.END })
            }
        }
        val saved = store!!.scroll
        scroll.post { scroll.scrollTo(0, if (saved >= 0) saved else ((current?.top ?: 0) - scroll.height / 2).coerceAtLeast(0)) }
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
        val progress = store!!.load()
        val best = progress.best[level.id]
        val stars = best?.stars ?: 0
        val missing = progress.missing(level)
        val body = column()
        val title = if (level.number == 10) Campaign.worlds[selected].boss else names[level.number - 1]
        body.addView(label("NIVEL ${level.number}  ·  ${operations[selected]}", 13, QuestArt.green))
        body.addView(label(title, 25))
        body.addView(label(objectives[level.number - 1].replace("1000", level.maxHp.toString())
            .replace("60 de daño", "${level.hit} de daño").replace("100 antes", "${level.critical} antes")))
        val clock = when (level.number) {
            1 -> "Sin reloj"
            6 -> "3 + 10 s"
            9 -> "12 → 6 s"
            else -> "${level.seconds} s" + if (level.globalTimer) " total" else " c/u"
        }
        body.addView(strip(clock, if (level.number == 5) "∞ preguntas" else "${level.questions} preguntas", "Récord\n${best?.score ?: 0} pts"))
        body.addView(label("Objetivos de estrellas   ·   $stars/3", 16))
        val targets = when (level.number) {
            5 -> listOf("8 netos","12 netos","16 netos")
            8 -> listOf("8 seguidos","12 seguidos","15 seguidos")
            10 -> listOf("1 ♥","2 ♥","3 ♥")
            else -> listOf("70 %","85 %","100 %")
        }
        body.addView(strip(*targets.mapIndexed { i, goal -> (if (i < stars) "★" else "☆").repeat(i + 1) + "\n$goal" }.toTypedArray()))
        val gems = if (level.id in progress.chests) 0 else Progress.chestReward(level.id)
        body.addView(label("⚡ +${25 * (3 - stars)} XP posibles" + if (gems > 0) "   🎁 $gems gemas" else "", 16, QuestArt.green))
        if (missing != null) body.addView(label(missing)) else body.addView(MaterialButton(requireContext()).apply {
            text = if (stars > 0) "Reintentar" else "Comenzar reto"
            isAllCaps = false
            cornerRadius = dp(32)
            minHeight = dp(60)
            backgroundTintList = android.content.res.ColorStateList.valueOf(QuestArt.green)
            setTextColor(Color.WHITE)
            setOnClickListener {
                sheet?.dismiss()
                startActivity(Intent(requireContext(), ChallengeActivity::class.java).putExtra("level", level.id))
            }
        }, LinearLayout.LayoutParams(-1,-2))
        body.addView(label("Volver al mapa").apply { minHeight = dp(48); setOnClickListener { sheet?.dismiss() } }, LinearLayout.LayoutParams(-1,-2))
        showSheet(body)
    }

    override fun onDestroyView() {
        sheet?.dismiss()
        sheet = null
        super.onDestroyView()
    }
    override fun onPause() { view?.findViewById<ScrollView>(R.id.challenge_scroll)?.let { store?.scroll = it.scrollY }; super.onPause() }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    companion object {
        val names = listOf("Principiante", "Intermedio", "Avanzado", "Experto", "Contrarreloj", "Memoria", "Número oculto", "Supervivencia", "Frenesí", "Jefe")
        val objectives = listOf("5 preguntas con cuatro alternativas. 70 / 85 / 100 % para 1 / 2 / 3 estrellas.", "10 preguntas con cuatro alternativas. 70 / 85 / 100 %.", "10 preguntas con teclado. 70 / 85 / 100 %.", "15 preguntas con teclado. 70 / 85 / 100 %.", "Consigue 8 / 12 / 16 aciertos netos. Cada error resta uno, mínimo cero.", "Memoriza 10 operaciones y escribe su respuesta. 70 / 85 / 100 %.", "Encuentra el operando oculto en 10 preguntas. 70 / 85 / 100 %.", "Consigue 8 / 12 / 15 aciertos seguidos. El primer error termina la partida.", "20 preguntas en cuatro bloques de dificultad creciente. 70 / 85 / 100 %.", "Derrota al jefe de 1000 PV con tres corazones y hasta 20 preguntas. 60 de daño; 100 antes de 3 s; cada quinto acierto seguido añade 150. Al 50 % pasa a experto. Las estrellas equivalen a corazones restantes.")
    }
}
