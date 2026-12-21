package devpaul.business.piensarapido.ui.shell
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import devpaul.business.piensarapido.Constants
import devpaul.business.piensarapido.R
import devpaul.business.piensarapido.adapter.NewsAdapter
import devpaul.business.piensarapido.model.NewsGame
import devpaul.business.piensarapido.ui.error.showAppError
import devpaul.business.piensarapido.ui.loading.CompactLoadingDialog
class NewsFragment : Fragment(R.layout.activity_news_game) {
 private var listener: ListenerRegistration? = null
 private var loading: CompactLoadingDialog? = null
 override fun onViewCreated(view: View,state: Bundle?) {
  val recycler = view.findViewById<RecyclerView>(R.id.recyclerview_view_all)
  recycler.layoutManager = LinearLayoutManager(requireContext())
  val entries = arrayListOf<NewsGame>()
  val adapter = NewsAdapter(requireActivity(),entries)
  recycler.adapter = adapter
  loading = CompactLoadingDialog(requireContext()).also { it.show() }
  listener = Firebase.firestore.collection(Constants.PATH_NEWS).orderBy("fecha",Query.Direction.ASCENDING).addSnapshotListener { result,error ->
   if(!isAdded || this.view == null) return@addSnapshotListener
   loading?.dismiss()
   if(error != null || result == null) { (activity as? AppCompatActivity)?.showAppError(error); return@addSnapshotListener }
   entries.clear(); entries.addAll(result.toObjects(NewsGame::class.java)); adapter.notifyDataSetChanged()
   recycler.visibility = if(entries.isEmpty()) View.GONE else View.VISIBLE
   view.findViewById<View>(R.id.linearlayout_nodata).visibility = if(entries.isEmpty()) View.VISIBLE else View.GONE
  }
 }
 override fun onDestroyView() { listener?.remove(); loading?.dismiss(); loading = null; super.onDestroyView() }
}
