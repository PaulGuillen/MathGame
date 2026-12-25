package devpaul.business.piensarapido.activities.detaildashboard.perfil.operations

import android.content.Intent
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.ImageView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.card.MaterialCardView
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import devpaul.business.piensarapido.Constants
import devpaul.business.piensarapido.R
import devpaul.business.piensarapido.activities.detaildashboard.perfil.operations.laderboard.LaderboardActivity
import devpaul.business.piensarapido.ui.error.showAppError
import devpaul.business.piensarapido.ui.error.AppErrorDialog
import devpaul.business.piensarapido.ui.loading.StatsSkeletonLayout
import devpaul.business.piensarapido.ui.loading.CompactLoadingDialog

open class OperationStatsActivity : AppCompatActivity() {
    protected open val defaultOperation = StatsOperation.SUM
    protected open val statsLayout = R.layout.activity_operation_stats
    protected open val toolbarId = R.id.operation_toolbar
    protected open val segmentedOperations = false
    protected open val operationCardIds =
        listOf(R.id.stats_sum, R.id.stats_rest, R.id.stats_mult, R.id.stats_div)
    private lateinit var operation: StatsOperation
    private val listeners = mutableListOf<ListenerRegistration>()
    private val ranking = RankingAdapter()
    private var started = false
    private var profileName = ""
    private var historyRequest = 0
    private var historyLoading: CompactLoadingDialog? = null
    private val tabs get() = operationCardIds

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(statsLayout)
        operation = StatsOperation.fromType(
            savedInstanceState?.getString("operation") ?: intent.getStringExtra("type"),
            defaultOperation
        )
        findViewById<MaterialToolbar>(toolbarId).setNavigationOnClickListener { finish() }
        findViewById<RecyclerView>(R.id.stats_ranking).apply {
            layoutManager = LinearLayoutManager(this@OperationStatsActivity)
            adapter = ranking
            isNestedScrollingEnabled = false
        }
        tabs.forEachIndexed { index, id ->
            findViewById<View>(id).setOnClickListener {
                val next = StatsOperation.values()[index]
                if (next != operation) {
                    operation = next
                    historyRequest++
                    resetHistoryButton()
                    renderSelection()
                    if (started) loadScores()
                }
            }
        }
        findViewById<View>(R.id.view_history).setOnClickListener {
            checkHistory()
        }
        renderSelection()
        applyStatsSystemBars()
    }

    override fun onStart() {
        super.onStart()
        started = true
        loadScores()
    }

    override fun onStop() {
        started = false
        historyRequest++
        resetHistoryButton()
        clearListeners()
        super.onStop()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("operation", operation.type)
        super.onSaveInstanceState(outState)
    }

    private fun clearListeners() {
        listeners.forEach { it.remove() }
        listeners.clear()
    }

    private fun renderSelection() {
        tabs.forEachIndexed { index, id ->
            val selected = StatsOperation.values()[index] == operation
            findViewById<MaterialCardView>(id).apply {
                isSelected = selected
                val background = if (segmentedOperations) {
                    if (selected) R.color.design_primary else R.color.design_secondary_button
                } else if (selected) R.color.design_container else R.color.design_surface
                setCardBackgroundColor(ContextCompat.getColor(context, background))
                strokeColor = ContextCompat.getColor(
                    context,
                    if (selected) R.color.design_primary else R.color.design_outline
                )
                strokeWidth =
                    if (segmentedOperations) 0 else ((if (selected) 2 else 1) * resources.displayMetrics.density).toInt()
                findViewWithTag<TextView>("operation_label")?.setTextColor(
                    ContextCompat.getColor(
                        context,
                        if (selected) R.color.design_on_primary else R.color.design_muted
                    )
                )
                findViewWithTag<ImageView>("operation_indicator")?.setImageResource(
                    if (selected) R.drawable.ic_stats_selected else R.drawable.ic_level_chevron
                )
            }
        }
        findViewById<TextView>(R.id.stats_operation_name)?.setText(operation.title)
    }

    private fun loadScores() {
        clearListeners()
        val selected = operation
        val user = Firebase.auth.currentUser
        findViewById<StatsSkeletonLayout>(R.id.stats_player_skeleton)?.setLoading(true)
        profileName = user?.displayName.orEmpty().ifBlank { getString(R.string.settings_user) }
        showPlayerName()
        text(R.id.stats_last, "—")
        text(R.id.stats_best, "—")
        showDate(null)
        text(R.id.stats_own_state, getString(R.string.stats_scores_loading))
        findViewById<View>(R.id.stats_own_state).visibility =
            if (segmentedOperations) View.GONE else View.VISIBLE
        ranking.submit(emptyList(), user?.uid)
        setRankingLoading(true)
        showRankingMessage(false, R.string.stats_ranking_empty)
        if (user == null) {
            setRankingLoading(false)
            findViewById<StatsSkeletonLayout>(R.id.stats_player_skeleton)?.setLoading(false)
            text(R.id.stats_own_state, getString(R.string.stats_sign_in))
            showRankingMessage(true, R.string.stats_sign_in)
            return
        }
        listeners += Firebase.firestore.collection(Constants.PATH_USERS).document(user.uid)
            .addSnapshotListener { document, _ ->
                if (!started || selected != operation) return@addSnapshotListener
                val fullName =
                    listOfNotNull(document?.getString("name"), document?.getString("lastname"))
                        .filter { it.isNotBlank() }.joinToString(" ")
                if (fullName.isNotBlank()) {
                    profileName = fullName; showPlayerName()
                }
            }
        listeners += Firebase.firestore.collection(selected.pointsPath).document(user.uid)
            .addSnapshotListener { document, error ->
                if (!started || selected != operation) return@addSnapshotListener
                findViewById<StatsSkeletonLayout>(R.id.stats_player_skeleton)?.setLoading(false)
                if (error != null) {
                    text(R.id.stats_own_state, getString(R.string.stats_scores_error))
                    showAppError(error)
                } else {
                    val exists = document?.exists() == true
                    findViewById<View>(R.id.stats_own_state).visibility =
                        if (exists || !segmentedOperations) View.VISIBLE else View.GONE
                    text(
                        R.id.stats_own_state,
                        getString(if (exists) R.string.stats_last_attempt else R.string.stats_no_attempts)
                    )
                    text(R.id.stats_last, scoreText(document?.get("lastTry")))
                    text(R.id.stats_best, document?.get("bestPoints")?.toString() ?: "0")
                    showDate(document?.getString("lastTimePlayed"))
                }
            }
        listeners += Firebase.firestore.collection(selected.pointsPath)
            .orderBy("bestPoints", Query.Direction.DESCENDING)
            .addSnapshotListener { result, error ->
                if (!started || selected != operation) return@addSnapshotListener
                setRankingLoading(false)
                val documents = result?.documents.orEmpty()
                ranking.submit(documents, user.uid)
                showRankingMessage(
                    documents.isEmpty(),
                    if (error != null) R.string.stats_scores_error else R.string.stats_ranking_empty
                )
                if (error != null) showAppError(error)
            }
    }

    private fun text(id: Int, value: String) {
        findViewById<TextView>(id).text = value
    }

    private fun checkHistory() {
        if (historyLoading?.isShowing == true) return
        val user = Firebase.auth.currentUser
        if (user == null) {
            AppErrorDialog.show(
                this,
                getString(R.string.stats_history_title),
                getString(R.string.stats_sign_in)
            )
            return
        }
        val selected = operation
        val request = ++historyRequest
        findViewById<View>(R.id.view_history).isEnabled = false
        historyLoading = CompactLoadingDialog(this).also { it.show() }
        Firebase.firestore.collection(selected.resultsPath).whereEqualTo("userId", user.uid)
            .limit(1)
            .get(Source.SERVER).addOnCompleteListener(this) { task ->
                if (!started || request != historyRequest) return@addOnCompleteListener
                resetHistoryButton()
                if (selected != operation) return@addOnCompleteListener
                if (!task.isSuccessful) {
                    showAppError(task.exception)
                } else {
                    showHistoryResult(!task.result.isEmpty)
                }
            }
    }

    internal fun showHistoryResult(hasRecords: Boolean) {
        if (hasRecords) {
            startActivity(
                Intent(this, LaderboardActivity::class.java).putExtra(
                    "type",
                    operation.type
                )
            )
        } else {
            AppErrorDialog.show(
                this,
                getString(R.string.stats_history_empty_title),
                getString(R.string.stats_history_empty_message, getString(operation.title))
            )
        }
    }

    private fun resetHistoryButton() {
        historyLoading?.dismiss()
        historyLoading = null
        findViewById<StatsSkeletonLayout>(R.id.stats_history_skeleton)?.setLoading(false)
        findViewById<View>(R.id.view_history).isEnabled = true
        text(R.id.view_history, getString(R.string.stats_history))
    }

    private fun showRankingMessage(visible: Boolean, message: Int) {
        val container = findViewById<View>(R.id.stats_empty_state)
        (container ?: findViewById<View>(R.id.stats_empty)).visibility =
            if (visible) View.VISIBLE else View.GONE
        val empty = message == R.string.stats_ranking_empty
        findViewById<TextView>(R.id.stats_empty_title)?.setText(
            if (empty) R.string.stats_no_scores_title else R.string.stats_scores_unavailable_title
        )
        text(
            R.id.stats_empty,
            getString(if (container != null && empty) R.string.stats_no_scores_body else message)
        )
    }

    private fun setRankingLoading(loading: Boolean) {
        findViewById<StatsSkeletonLayout>(R.id.stats_ranking_skeleton)?.setLoading(loading)
        findViewById<View>(R.id.stats_loading)?.visibility =
            if (loading) View.VISIBLE else View.GONE
    }

    private fun showDate(raw: String?) {
        val yearView = findViewById<TextView>(R.id.stats_date_year)
        if (yearView == null) {
            text(R.id.stats_date, raw?.takeIf { it.isNotBlank() } ?: "—")
            return
        }
        val parts = raw.orEmpty().split('/', '-')
        if (parts.size == 3 && parts.all { it.toIntOrNull() != null }) {
            val yearFirst = parts[0].length == 4
            text(
                R.id.stats_date,
                if (yearFirst) "${parts[2]}/${parts[1]}" else "${parts[0]}/${parts[1]}"
            )
            yearView.text = if (yearFirst) parts[0] else parts[2]
        } else {
            text(R.id.stats_date, raw?.takeIf { it.isNotBlank() } ?: "—")
            yearView.text = ""
        }
    }

    private fun showPlayerName() {
        findViewById<TextView>(R.id.stats_player)?.text = profileName
        findViewById<TextView>(R.id.stats_user_name)?.text = profileName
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

private class RankingAdapter : RecyclerView.Adapter<RankingAdapter.Holder>() {
    private var documents = emptyList<DocumentSnapshot>()
    private var uid: String? = null
    fun submit(items: List<DocumentSnapshot>, userId: String?) {
        documents = items
        uid = userId
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = Holder(
        LayoutInflater.from(parent.context).inflate(R.layout.item_stats_ranking, parent, false)
    )

    override fun getItemCount() = documents.size
    override fun onBindViewHolder(holder: Holder, position: Int) {
        val document = documents[position]
        val context = holder.itemView.context
        val own = uid != null && (document.id == uid || document.getString("userId") == uid)
        holder.itemView.findViewById<MaterialCardView>(R.id.ranking_card).apply {
            setCardBackgroundColor(
                ContextCompat.getColor(
                    context,
                    if (own) R.color.design_header else R.color.design_surface
                )
            )
            strokeColor = ContextCompat.getColor(
                context,
                if (own) R.color.design_border else R.color.design_outline
            )
            strokeWidth = ((if (own) 2 else 1) * resources.displayMetrics.density).toInt()
        }
        holder.itemView.findViewById<TextView>(R.id.ranking_position).apply {
            text = (position + 1).toString()
            backgroundTintList = ColorStateList.valueOf(
                ContextCompat.getColor(
                    context,
                    if (own) R.color.light_green_primary else if (position == 0) R.color.design_container else R.color.design_secondary_button
                )
            )
            setTextColor(
                ContextCompat.getColor(
                    context,
                    if (own) R.color.stats_on_brand else R.color.design_on_container
                )
            )
        }
        val name =
            listOfNotNull(document.getString("name"), document.getString("lastname"))
                .filter { it.isNotBlank() }.joinToString(" ")
                .ifBlank { context.getString(R.string.settings_user) }
        holder.itemView.findViewById<TextView>(R.id.ranking_name).text =
            if (own) context.getString(R.string.stats_ranking_you, name) else name
        holder.itemView.findViewById<TextView>(R.id.ranking_latest).text = context.getString(
            R.string.stats_ranking_latest, scoreText(document.get("lastTry")),
            document.getString("lastTimePlayed").orEmpty().ifBlank { "—" }
        )
        holder.itemView.findViewById<TextView>(R.id.ranking_points).apply {
            text = document.get("bestPoints")?.toString() ?: "0"
            setTextColor(
                ContextCompat.getColor(
                    context,
                    if (own || position == 0) R.color.design_primary else R.color.design_ink
                )
            )
        }
    }

    class Holder(view: View) : RecyclerView.ViewHolder(view)
}
