package devpaul.business.piensarapido.challenge

import android.app.Application
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData

class ChallengeViewModel(application: Application) : AndroidViewModel(application) {
    private val mutable = MutableLiveData<RoundState>()
    val state: LiveData<RoundState> = mutable
    private var session: Session? = null
    private val handler = Handler(Looper.getMainLooper())
    private var store: ChallengeStore? = null
    private var saved = false
    private var deliveredBossHit = -1
    private var foreground = false
    private var transformed = false
    private var transformationSoundDelivered = false
    private var resultSoundDelivered = false
    var bossTransitionPending = false
        private set
    var rewardXp = 0
        private set
    var record = 0
        private set
    var saveError: String? = null
        private set
    private val ticker = object : Runnable {
        override fun run() {
            session?.tick(); publish()
            if (foreground && !bossTransitionPending && (session?.state?.phase != Phase.FINISHED || saveError != null)) handler.postDelayed(this, 100)
        }
    }
    fun start(id: Int, identity: String) {
        if (session != null) return
        val level = Campaign.levels.getOrNull(id) ?: return
        store = ChallengeStore(getApplication(), identity)
        if (store!!.load().missing(level) != null) return
        record = store!!.load().best[id]?.score ?: 0
        session = newSession(level)
        publish()
    }
    private fun newSession(level: Level) = Session(level, object : MonotonicClock { override fun now() = SystemClock.elapsedRealtime() }, Generator())
    fun resume() {
        foreground = true; handler.removeCallbacks(ticker)
        if (bossTransitionPending) { publish(); return }
        session?.resume(); ticker.run()
    }
    fun pause() { foreground = false; handler.removeCallbacks(ticker); session?.pause(); publish() }
    fun answer(value: Int?, token: Int) { if (!bossTransitionPending) session?.submit(value, token); publish() }
    fun next() { if (!bossTransitionPending) session?.next(); publish() }
    fun retry() {
        val level = session?.state?.level ?: return
        session = newSession(level); saved = false; deliveredBossHit = -1; rewardXp = 0; saveError = null
        transformed = false; transformationSoundDelivered = false; resultSoundDelivered = false; bossTransitionPending = false
        if (foreground) resume() else publish()
    }
    fun completeBossTransition() {
        if (!bossTransitionPending) return
        bossTransitionPending = false
        if (foreground) resume() else publish()
    }
    fun consumeBossTransformation(): Boolean {
        if (!bossTransitionPending || transformationSoundDelivered) return false
        transformationSoundDelivered = true
        return true
    }
    fun consumeBossResult(): Boolean {
        val current = state.value ?: return false
        if (current.level.mode != Mode.BOSS || current.phase != Phase.FINISHED || resultSoundDelivered) return false
        resultSoundDelivered = true
        return true
    }
    /** Presentation events are consumed once across timer updates and activity recreation. */
    fun consumeBossHit(): BossHit? {
        val hit = state.value?.bossHit ?: return null
        if (hit.id <= deliveredBossHit) return null
        deliveredBossHit = hit.id
        return hit
    }
    private fun publish() {
        var current = session?.state ?: return
        if (!transformed && current.level.mode == Mode.BOSS && current.phase != Phase.FINISHED && current.hp <= current.level.maxHp / 2) {
            transformed = true; bossTransitionPending = true
            handler.removeCallbacks(ticker); session?.pause()
            current = session?.state ?: return
        }
        if (current.phase == Phase.FINISHED && !saved) {
            try {
                val before = store!!.load()
                val after = store!!.record(current.level.id, current.stars, current.score)
                rewardXp = after.xp - before.xp
                record = after.best[current.level.id]?.score ?: 0
                saved = true; saveError = null
            } catch (error: IllegalStateException) { saveError = error.message }
        }
        mutable.value = current
    }
    override fun onCleared() { handler.removeCallbacks(ticker) }
}
