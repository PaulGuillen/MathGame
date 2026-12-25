package devpaul.business.piensarapido.activities.detaildashboard.settings

import android.content.res.Configuration
import android.os.Bundle
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.google.android.material.appbar.MaterialToolbar
import devpaul.business.piensarapido.R

class LegalActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_legal)
        val privacy = intent.getBooleanExtra("privacy", false)
        val icon = if (privacy) R.drawable.ic_shield else R.drawable.ic_document
        findViewById<MaterialToolbar>(R.id.legal_toolbar).apply {
            setTitle(if (privacy) R.string.settings_privacy else R.string.settings_terms)
            setNavigationOnClickListener { finish() }
        }
        findViewById<ImageView>(R.id.legal_intro_icon).setImageResource(icon)
        findViewById<TextView>(R.id.legal_intro_title).setText(if (privacy) R.string.legal_privacy_intro_title else R.string.legal_terms_intro_title)
        findViewById<TextView>(R.id.legal_intro_body).setText(if (privacy) R.string.legal_privacy_intro_body else R.string.legal_terms_intro_body)
        val titles =
            resources.getStringArray(if (privacy) R.array.legal_privacy_titles else R.array.legal_terms_titles)
        val bodies =
            resources.getStringArray(if (privacy) R.array.legal_privacy_bodies else R.array.legal_terms_bodies)
        val sections = findViewById<LinearLayout>(R.id.legal_sections)
        titles.forEachIndexed { index, title ->
            val card = layoutInflater.inflate(R.layout.item_legal_section, sections, false)
            card.findViewById<ImageView>(R.id.legal_section_icon).setImageResource(icon)
            card.findViewById<TextView>(R.id.legal_section_title).text = title
            card.findViewById<TextView>(R.id.legal_section_body).text = bodies[index]
            sections.addView(card)
        }
        window.statusBarColor = ContextCompat.getColor(this, R.color.design_surface)
        window.navigationBarColor = ContextCompat.getColor(this, R.color.design_background)
        window.decorView.post {
            WindowInsetsControllerCompat(window, window.decorView).apply {
                val light =
                    resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK != Configuration.UI_MODE_NIGHT_YES
                isAppearanceLightStatusBars = light
                isAppearanceLightNavigationBars = light
            }
        }
    }
}
