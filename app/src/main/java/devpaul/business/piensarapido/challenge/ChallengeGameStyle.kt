package devpaul.business.piensarapido.challenge

import android.content.Context
import android.graphics.drawable.ClipDrawable
import android.graphics.drawable.LayerDrawable
import android.view.Gravity
import android.widget.ProgressBar

internal fun Context.gameSurface(fill: Int, edge: Int, radius: Float = 16f) = LayerDrawable(arrayOf(mapPanel(edge, radius), mapPanel(fill, radius))).apply {
    setLayerInset(1, 0, 0, 0, mapDp(5f).toInt())
}
internal fun ProgressBar.gameTrack(fill: Int, track: Int) {
    progressDrawable = LayerDrawable(arrayOf(context.mapPanel(track, 6f), ClipDrawable(context.mapPanel(fill, 6f), Gravity.START, ClipDrawable.HORIZONTAL))).apply {
        setId(0, android.R.id.background); setId(1, android.R.id.progress)
    }
}
