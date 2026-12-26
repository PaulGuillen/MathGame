package devpaul.business.piensarapido.challenge

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import devpaul.business.piensarapido.R

/** A complete navigation destination; choosing a world returns to its existing level map. */
class ExploreWorldsActivity : AppCompatActivity() {
    private lateinit var identity: String
    private var selected = 0

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        identity = state?.getString("identity") ?: currentIdentity()
        val progress = ChallengeStore(this, identity).load()
        selected = state?.getInt(EXTRA_WORLD) ?: intent.getIntExtra(EXTRA_WORLD, 0)
        if (selected !in Campaign.worlds.indices || progress.missing(Campaign.levels[selected * 10]) != null) selected = 0
        setContentView(R.layout.activity_explore_worlds)
        window.statusBarColor = mapColor(R.color.challenge_map_paper)
        window.navigationBarColor = mapColor(R.color.challenge_map_paper)
        findViewById<FrameLayout>(R.id.explore_worlds_back).apply {
            background = mapPanel(mapColor(R.color.challenge_map_surface), 28f, mapColor(R.color.challenge_map_outline))
            elevation = mapDp(1f)
            addView(MapIcon(context, "back", mapColor(R.color.challenge_map_ink)), FrameLayout.LayoutParams(dp(24), dp(24), Gravity.CENTER))
            setOnClickListener { finish() }
        }
        val stars = progress.best.values.sumOf { it.stars }
        val maximum = Campaign.levels.size * 3
        findViewById<LinearLayout>(R.id.explore_worlds_stars).apply {
            background = mapPanel(mapColor(R.color.challenge_map_road), 28f)
            contentDescription = getString(R.string.challenge_explore_total_description, stars, maximum)
            addView(MapIcon(context, "star", 0xfff59f00.toInt()), LinearLayout.LayoutParams(dp(16), dp(16)))
            addView(mapText(getString(R.string.challenge_explore_total, stars, maximum), 14f, true).apply {
                setPadding(dp(4), 0, 0, 0)
            })
        }
        findViewById<LinearLayout>(R.id.explore_worlds_list).apply {
            Campaign.worlds.indices.forEach { world ->
                addView(worldExplorerCard(world, progress, selected == world) { select(world) },
                    LinearLayout.LayoutParams(-1, -2).apply { if (world > 0) topMargin = dp(16) })
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (currentIdentity() != identity) finish()
    }

    private fun select(world: Int) {
        if (currentIdentity() != identity || ChallengeStore(this, identity).load().missing(Campaign.levels[world * 10]) != null) return
        setResult(Activity.RESULT_OK, Intent().putExtra(EXTRA_WORLD, world))
        finish()
    }

    override fun onSaveInstanceState(state: Bundle) {
        state.putString("identity", identity)
        state.putInt(EXTRA_WORLD, selected)
        super.onSaveInstanceState(state)
    }

    private fun currentIdentity() = FirebaseAuth.getInstance().currentUser?.uid ?: "guest"
    private fun dp(value: Int) = mapDp(value.toFloat()).toInt()

    companion object { const val EXTRA_WORLD = "challenge_world" }
}
