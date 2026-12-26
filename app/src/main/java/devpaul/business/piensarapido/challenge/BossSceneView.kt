package devpaul.business.piensarapido.challenge

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View

/** A continuous scene; the camera fits the character between the native HUD and cards. */
class BossSceneView(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val shade = Paint()
    private val ambient = Paint(Paint.FILTER_BITMAP_FLAG)
    private val horizontalFade = Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN) }
    private val verticalFade = Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN) }
    private val camera = Matrix()
    private val arena = RectF()
    private val focus = RectF()
    private val source = RectF()
    private val imageBounds = RectF()
    private var texture: BitmapShader? = null
    private var currentArt = 0
    private var previousFrame: Bitmap? = null
    private val blendPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    var phaseBlend = 1f
        set(value) { field = value.coerceIn(0f, 1f); invalidate() }
    var cameraZoom = 1f
        set(value) { if (field != value) { field = value; updateCamera() } }

    internal fun setScene(scene: BossScene) {
        if (currentArt == scene.artwork) return
        currentArt = scene.artwork
        val bitmap = BitmapFactory.decodeResource(resources, scene.artwork)
        source.set(0f, 0f, bitmap.width.toFloat(), bitmap.height.toFloat())
        ambient.shader = BitmapShader(Bitmap.createScaledBitmap(bitmap, 12, 12, true), Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
            setLocalMatrix(Matrix().apply { setScale(width / 12f, height / 12f) })
        }
        texture = BitmapShader(bitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        paint.shader = texture
        focus.set(scene.character.left * bitmap.width, scene.character.top * bitmap.height,
            scene.character.right * bitmap.width, scene.character.bottom * bitmap.height)
        updateCamera()
    }

    /** Bounded snapshot keeps the crossfade inexpensive even on high-resolution devices. */
    internal fun crossfadeTo(scene: BossScene) {
        clearCrossfade()
        if (width > 0 && height > 0) {
            val scale = minOf(1f, 720f / width)
            previousFrame = Bitmap.createBitmap((width * scale).toInt().coerceAtLeast(1), (height * scale).toInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888).also {
                val canvas = Canvas(it); canvas.scale(scale, scale); draw(canvas)
            }
        }
        setScene(scene); phaseBlend = 0f
    }

    internal fun clearCrossfade() { previousFrame?.recycle(); previousFrame = null; phaseBlend = 1f }

    fun setArena(bounds: RectF) {
        if (arena == bounds) return
        arena.set(bounds)
        updateCamera()
    }

    fun characterBounds(): RectF = RectF(focus).apply { camera.mapRect(this) }

    private fun updateCamera() {
        if (arena.isEmpty || focus.isEmpty) return
        val safe = RectF(arena).apply { inset(12f * resources.displayMetrics.density, 12f * resources.displayMetrics.density) }
        camera.setRectToRect(focus, safe, Matrix.ScaleToFit.CENTER)
        camera.postScale(cameraZoom, cameraZoom, arena.centerX(), arena.centerY())
        texture?.setLocalMatrix(camera)
        imageBounds.set(source)
        camera.mapRect(imageBounds)
        val feather = 24f * resources.displayMetrics.density
        val colors = intArrayOf(Color.TRANSPARENT, Color.WHITE, Color.WHITE, Color.TRANSPARENT)
        val horizontal = (feather / imageBounds.width()).coerceAtMost(.25f)
        val vertical = (feather / imageBounds.height()).coerceAtMost(.25f)
        horizontalFade.shader = LinearGradient(imageBounds.left, 0f, imageBounds.right, 0f, colors,
            floatArrayOf(0f, horizontal, 1f - horizontal, 1f), Shader.TileMode.CLAMP)
        verticalFade.shader = LinearGradient(0f, imageBounds.top, 0f, imageBounds.bottom, colors,
            floatArrayOf(0f, vertical, 1f - vertical, 1f), Shader.TileMode.CLAMP)
        invalidate()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        ambient.shader?.setLocalMatrix(Matrix().apply { setScale(w / 12f, h / 12f) })
        shade.shader = LinearGradient(0f, 0f, 0f, h.toFloat(),
            intArrayOf(0x66000000, Color.TRANSPARENT, Color.TRANSPARENT, 0x99000000.toInt()),
            floatArrayOf(0f, .20f, .65f, 1f), Shader.TileMode.CLAMP)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (texture == null) return
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), ambient)
        canvas.drawColor(0x88000000.toInt())
        val layer = canvas.saveLayer(0f, 0f, width.toFloat(), height.toFloat(), null)
        canvas.drawRect(imageBounds, paint)
        canvas.drawRect(imageBounds, horizontalFade)
        canvas.drawRect(imageBounds, verticalFade)
        canvas.restoreToCount(layer)
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), shade)
        previousFrame?.let {
            blendPaint.alpha = ((1f - phaseBlend) * 255).toInt()
            canvas.drawBitmap(it, null, RectF(0f, 0f, width.toFloat(), height.toFloat()), blendPaint)
        }
    }

    override fun onDetachedFromWindow() { clearCrossfade(); super.onDetachedFromWindow() }
}
