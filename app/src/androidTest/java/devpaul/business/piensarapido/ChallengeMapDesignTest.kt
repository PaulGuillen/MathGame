package devpaul.business.piensarapido

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.view.ViewGroup
import android.widget.ScrollView
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.firebase.auth.FirebaseAuth
import devpaul.business.piensarapido.activities.MainActivity
import devpaul.business.piensarapido.challenge.ChallengeMapView
import devpaul.business.piensarapido.challenge.ChallengeStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class ChallengeMapDesignTest {
    @Test fun stitchLayoutKeepsHeaderFixedAndRestoresScrollWithoutChangingProgress() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val preferences = context.getSharedPreferences("challenge_campaign_v1", 0)
        val backup = preferences.all.toMap()
        val identity = FirebaseAuth.getInstance().currentUser?.uid ?: "guest"
        try {
            preferences.edit().remove(identity).remove("scroll:$identity").commit()
            val store = ChallengeStore(context, identity)
            repeat(4) { store.record(it, 3, 100) }
            store.claim(2)
            ActivityScenario.launch(MainActivity::class.java).use { scenario ->
                scenario.onActivity { it.findViewById<BottomNavigationView>(R.id.bottom_navigation).selectedItemId = R.id.nav_challenge }
                instrumentation.waitForIdleSync()
                var headerTop = 0; var savedScroll = 0
                scenario.onActivity {
                    val map = it.findViewById<ChallengeMapView>(R.id.challenge_map)
                    val nodes = (0 until map.childCount).map { index -> map.getChildAt(index) }.filter { node -> node.contentDescription?.startsWith("Nivel ") == true }
                    assertEquals(10, nodes.size)
                    assertTrue(nodes[4].contentDescription.contains("Disponible"))
                    assertTrue(nodes[5].contentDescription.contains("Bloqueado"))
                    assertEquals(nodes[7].top, nodes[8].top)
                    assertTrue(nodes[7].right < nodes[8].left)
                    assertEquals(View.GONE, (it.findViewById<View>(R.id.section_toolbar).parent as View).visibility)
                    headerTop = it.findViewById<View>(R.id.challenge_map_header).top
                    it.findViewById<ScrollView>(R.id.challenge_scroll).scrollTo(0, 0)
                    capture(it.window.decorView, "challenge-stitch-top.png")
                }
                scenario.onActivity {
                    val scroll = it.findViewById<ScrollView>(R.id.challenge_scroll)
                    scroll.scrollTo(0, (500 * it.resources.displayMetrics.density).toInt())
                    assertEquals(headerTop, it.findViewById<View>(R.id.challenge_map_header).top)
                    capture(it.window.decorView, "challenge-stitch-middle.png")
                    scroll.scrollTo(0, scroll.getChildAt(0).height - scroll.height)
                }
                instrumentation.waitForIdleSync()
                scenario.onActivity {
                    val scroll = it.findViewById<ScrollView>(R.id.challenge_scroll)
                    savedScroll = scroll.scrollY
                    capture(it.window.decorView, "challenge-stitch-bottom.png")
                }
                scenario.recreate(); instrumentation.waitForIdleSync()
                scenario.onActivity {
                    assertEquals(savedScroll, it.findViewById<ScrollView>(R.id.challenge_scroll).scrollY)
                    it.findViewById<BottomNavigationView>(R.id.bottom_navigation).selectedItemId = R.id.nav_home
                    assertEquals(View.VISIBLE, (it.findViewById<View>(R.id.section_toolbar).parent as View).visibility)
                }
            }
            assertEquals(300, store.load().xp); assertEquals(10, store.load().gems)
        } finally {
            preferences.edit().clear().apply { backup.forEach { (key, value) -> when (value) { is String -> putString(key, value); is Int -> putInt(key, value) } } }.commit()
        }
    }
    private fun capture(view: View, name: String) {
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        File(context.getExternalFilesDir(null), name).outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
    }
}
