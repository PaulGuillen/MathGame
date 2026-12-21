package devpaul.business.piensarapido.activities.detaildashboard.settings
import android.os.Bundle
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import devpaul.business.piensarapido.R
import devpaul.business.piensarapido.ui.error.showAppError
class LegalActivity : AppCompatActivity() {
 private lateinit var web: WebView
 override fun onCreate(state: Bundle?) {
  super.onCreate(state); setContentView(R.layout.activity_legal)
  val privacy = intent.getBooleanExtra("privacy",false)
  findViewById<TextView>(R.id.legal_title).setText(if(privacy) R.string.settings_privacy else R.string.settings_terms)
  findViewById<android.view.View>(R.id.legal_back).setOnClickListener { finish() }
  web=findViewById(R.id.legal_web)
  web.webViewClient=object : WebViewClient() {
   override fun onReceivedError(view: WebView,request: WebResourceRequest,error: WebResourceError) {
    if(request.isForMainFrame) showAppError()
   }
  }
  if(state == null) web.loadUrl(if(privacy) "https://paulguillen.github.io/Think-Privacy/" else "https://paulguillen.github.io/Think-Terms-Conditions/")
  else web.restoreState(state)
 }
 override fun onSaveInstanceState(out: Bundle) { web.saveState(out);super.onSaveInstanceState(out) }
 override fun onDestroy() { web.destroy();super.onDestroy() }
}
