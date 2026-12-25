package devpaul.business.piensarapido.activities.detaildashboard.perfil.operations

import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.ImageView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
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
import devpaul.business.piensarapido.model.bestRecordedScore

internal class OperationStatsController(
    private val activity: AppCompatActivity,
    private val root: View,
    private val defaultOperation: StatsOperation = StatsOperation.SUM,
    private val segmentedOperations: Boolean = false,
    private val operationCardIds: List<Int> = listOf(
        R.id.stats_sum,
        R.id.stats_rest,
        R.id.stats_mult,
        R.id.stats_div
    ),
    private val initialType: String? = null
) {
    private lateinit var operation: StatsOperation
    private val listeners = mutableListOf<ListenerRegistration>()
    private val ranking = RankingAdapter()
    private var started = false
    private var profileName = ""
    private var historyRequest = 0
    private var historyLoading: CompactLoadingDialog? = null
    private var scoresGeneration = 0
    private val tabs get() = operationCardIds

    fun bind(savedInstanceState: Bundle?) {
        operation = StatsOperation.fromType(
            savedInstanceState?.getString("operation") ?: initialType,
            defaultOperation
        )
        findViewById<RecyclerView>(R.id.stats_ranking).apply {
            layoutManager = LinearLayoutManager(activity)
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
    }

    fun start() {
        started = true
        loadScores()
    }

    fun stop() {
        started = false
        historyRequest++
        resetHistoryButton()
        clearListeners()
    }

    fun saveState(outState: Bundle) {
        outState.putString("operation", operation.type)
    }

    private fun clearListeners() {
        scoresGeneration++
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
        optionalView<TextView>(R.id.stats_operation_name)?.setText(operation.title)
    }

    private fun loadScores() {
        clearListeners()
        val generation = scoresGeneration
        val selected = operation
        var storedBest = 0L
        var historyBest = 0L
        var latestLoaded = false
        var historyLoaded = false
        fun renderBest() {
            val best = maxOf(storedBest, historyBest)
            text(R.id.stats_best, best.toString())
            ranking.updateOwnBest(best)
            if (latestLoaded && historyLoaded) {
                optionalView<StatsSkeletonLayout>(R.id.stats_player_skeleton)?.setLoading(false)
            }
        }

        val user = Firebase.auth.currentUser
        optionalView<StatsSkeletonLayout>(R.id.stats_player_skeleton)?.setLoading(true)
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
            optionalView<StatsSkeletonLayout>(R.id.stats_player_skeleton)?.setLoading(false)
            text(R.id.stats_own_state, getString(R.string.stats_sign_in))
            showRankingMessage(true, R.string.stats_sign_in)
            return
        }
        listeners += Firebase.firestore.collection(Constants.PATH_USERS).document(user.uid)
            .addSnapshotListener { document, _ ->
                if (!started || selected != operation || generation != scoresGeneration) return@addSnapshotListener
                val fullName =
                    listOfNotNull(document?.getString("name"), document?.getString("lastname"))
                        .filter { it.isNotBlank() }.joinToString(" ")
                if (fullName.isNotBlank()) {
                    profileName = fullName; showPlayerName()
                }
            }
        listeners += Firebase.firestore.collection(selected.pointsPath).document(user.uid)
            .addSnapshotListener { document, error ->
                if (!started || selected != operation || generation != scoresGeneration) return@addSnapshotListener
                latestLoaded = true
                if (error != null) {
                    text(R.id.stats_own_state, getString(R.string.stats_scores_error))
                    activity.showAppError(error)
                } else {
                    val exists = document?.exists() == true
                    findViewById<View>(R.id.stats_own_state).visibility =
                        if (exists || !segmentedOperations) View.VISIBLE else View.GONE
                    text(
                        R.id.stats_own_state,
                        getString(if (exists) R.string.stats_last_attempt else R.string.stats_no_attempts)
                    )
                    text(R.id.stats_last, scoreText(document?.get("lastTry")))
                    storedBest = bestRecordedScore(document?.data)
                    showDate(document?.getString("lastTimePlayed"))
                }
                renderBest()
            }
        listeners += Firebase.firestore.collection(selected.resultsPath)
            .whereEqualTo("userId", user.uid)
            .addSnapshotListener { result, error ->
                if (!started || selected != operation || generation != scoresGeneration) return@addSnapshotListener
                historyLoaded = true
                if (error == null) {
                    historyBest =
                        result?.documents?.maxOfOrNull { bestRecordedScore(it.data) } ?: 0L
                } else {
                    activity.showAppError(error)
                }
                renderBest()
            }
        listeners += Firebase.firestore.collection(selected.pointsPath)
            .orderBy("bestPoints", Query.Direction.DESCENDING)
            .addSnapshotListener { result, error ->
                if (!started || selected != operation || generation != scoresGeneration) return@addSnapshotListener
                setRankingLoading(false)
                val documents = result?.documents.orEmpty()
                ranking.submit(documents, user.uid, maxOf(storedBest, historyBest))
                showRankingMessage(
                    documents.isEmpty(),
                    if (error != null) R.string.stats_scores_error else R.string.stats_ranking_empty
                )
                if (error != null) activity.showAppError(error)
            }
    }

    private fun <T : View> findViewById(id: Int): T = requireNotNull(root.findViewById<T>(id))
    private fun <T : View> optionalView(id: Int): T? = root.findViewById(id)
    private fun getString(id: Int, vararg args: Any): String = activity.getString(id, *args)
    private fun text(id: Int, value: String) {
        findViewById<TextView>(id).text = value
    }

    private fun checkHistory() {
        if (historyLoading?.isShowing == true) return
        val user = Firebase.auth.currentUser
        if (user == null) {
            AppErrorDialog.show(
                activity,
                getString(R.string.stats_history_title),
                getString(R.string.stats_sign_in)
            )
            return
        }
        val selected = operation
        val request = ++historyRequest
        findViewById<View>(R.id.view_history).isEnabled = false
        historyLoading = CompactLoadingDialog(activity).also { it.show() }
        Firebase.firestore.collection(selected.resultsPath).whereEqualTo("userId", user.uid)
            .limit(1)
            .get(Source.SERVER).addOnCompleteListener(activity) { task ->
                if (!started || request != historyRequest) return@addOnCompleteListener
                resetHistoryButton()
                if (selected != operation) return@addOnCompleteListener
                if (!task.isSuccessful) {
                    activity.showAppError(task.exception)
                } else {
                    showHistoryResult(!task.result.isEmpty)
                }
            }
    }

    internal fun showHistoryResult(hasRecords: Boolean) {
        if (hasRecords) {
            activity.startActivity(
                Intent(activity, LaderboardActivity::class.java).putExtra(
                    "type",
                    operation.type
                )
            )
        } else {
            AppErrorDialog.show(
                activity,
                getString(R.string.stats_history_empty_title),
                getString(R.string.stats_history_empty_message, getString(operation.title))
            )
        }
    }

    private fun resetHistoryButton() {
        historyLoading?.dismiss()
        historyLoading = null
        optionalView<StatsSkeletonLayout>(R.id.stats_history_skeleton)?.setLoading(false)
        findViewById<View>(R.id.view_history).isEnabled = true
        text(R.id.view_history, getString(R.string.stats_history))
    }

    private fun showRankingMessage(visible: Boolean, message: Int) {
        val container = optionalView<View>(R.id.stats_empty_state)
        (container ?: findViewById<View>(R.id.stats_empty)).visibility =
            if (visible) View.VISIBLE else View.GONE
        val empty = message == R.string.stats_ranking_empty
        optionalView<TextView>(R.id.stats_empty_title)?.setText(
            if (empty) R.string.stats_no_scores_title else R.string.stats_scores_unavailable_title
        )
        text(
            R.id.stats_empty,
            getString(if (container != null && empty) R.string.stats_no_scores_body else message)
        )
    }

    private fun setRankingLoading(loading: Boolean) {
        optionalView<StatsSkeletonLayout>(R.id.stats_ranking_skeleton)?.setLoading(loading)
        optionalView<View>(R.id.stats_loading)?.visibility =
            if (loading) View.VISIBLE else View.GONE
    }

    private fun showDate(raw: String?) {
        val yearView = optionalView<TextView>(R.id.stats_date_year)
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
        optionalView<TextView>(R.id.stats_player)?.text = profileName
        optionalView<TextView>(R.id.stats_user_name)?.text = profileName
    }
}

private class RankingAdapter : RecyclerView.Adapter<RankingAdapter.Holder>() {
    private var documents = emptyList<DocumentSnapshot>()
    private var sourceDocuments = emptyList<DocumentSnapshot>()
    private var baseScores = emptyMap<String, Long>()
    private var uid: String? = null
    private var ownBest = 0L
    fun submit(items: List<DocumentSnapshot>, userId: String?, best: Long = 0L) {
        sourceDocuments = items
        baseScores = items.associate { it.id to bestRecordedScore(it.data) }
        uid = userId
        ownBest = best
        sortRanking()
    }

    fun updateOwnBest(best: Long) {
        if (best == ownBest) return
        ownBest = best
        sortRanking()
    }

    private fun scoreFor(document: DocumentSnapshot): Long = maxOf(
        baseScores[document.id] ?: 0L,
        if (document.id == uid || document.getString("userId") == uid) ownBest else 0L
    )

    private fun sortRanking() {
        documents = sourceDocuments.sortedByDescending { scoreFor(it) }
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
            text = scoreFor(document).toString()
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
