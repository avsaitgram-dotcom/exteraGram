/*

 LAZERGRAM additions on top of exteraGram (GPL, see LICENSE and ADDITIONAL_TERMS.md).
 Искры при печати: у курсора в поле ввода вылетают маленькие светящиеся искры и звёздочки.
 Рисуется в ViewGroupOverlay корневого view, поэтому ничего в разметке менять не нужно.

*/

package com.exteragram.messenger

import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.drawable.Drawable
import android.os.SystemClock
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import java.util.WeakHashMap
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

object LazerSparks {
    private val layers = WeakHashMap<View, SparkLayer>()
    private var lastBurst = 0L

    /** Вызывать при вводе символа. Безопасно: любая ошибка просто гасит эффект. */
    @JvmStatic
    fun burst(edit: EditText?) {
        if (edit == null) return
        if (!LazerGate.isActivated()) return
        val now = SystemClock.uptimeMillis()
        if (now - lastBurst < 28) return
        lastBurst = now
        try {
            val layout = edit.layout ?: return
            val root = edit.rootView as? ViewGroup ?: return
            val offset = min(max(edit.selectionStart, 0), edit.text.length)
            val line = layout.getLineForOffset(offset)
            var x = layout.getPrimaryHorizontal(offset) + edit.totalPaddingLeft - edit.scrollX
            var y = (layout.getLineTop(line) + layout.getLineBottom(line)) / 2f + edit.totalPaddingTop - edit.scrollY
            x = min(max(x, 0f), edit.width.toFloat())
            y = min(max(y, 0f), edit.height.toFloat())
            val a = IntArray(2)
            val b = IntArray(2)
            edit.getLocationInWindow(a)
            root.getLocationInWindow(b)
            val layer = layers.getOrPut(root) { SparkLayer().also { root.overlay.add(it) } }
            layer.burst(a[0] - b[0] + x, a[1] - b[1] + y, 6 + Random.nextInt(4), 1f, root.width, root.height)
        } catch (e: Throwable) {
        }
    }

    private class P(
        var x: Float, var y: Float, var vx: Float, var vy: Float,
        val born: Long, val life: Long, val r: Float, val color: Int, val star: Boolean, var rot: Float, val vr: Float
    )

    private class SparkLayer : Drawable() {
        private val ps = ArrayList<P>()
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val starPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt() }
        private val star = Path()
        private val filters = HashMap<Int, ColorFilter>()
        private val glow = RadialGradient(0f, 0f, 1f, intArrayOf(0xFFFFFFFF.toInt(), 0x80FFFFFF.toInt(), 0x00FFFFFF), floatArrayOf(0f, .3f, 1f), Shader.TileMode.CLAMP)
        private var last = 0L
        private var w = 0
        private var h = 0
        private val colors = intArrayOf(0xFF18D4FF.toInt(), 0xFF965AFF.toInt(), 0xFFFFFFFF.toInt(), 0xFFFF5FD7.toInt(), 0xFFFFD764.toInt(), 0xFF6EAAFF.toInt())

        init {
            paint.shader = glow
            star.moveTo(0f, -1f); star.quadTo(0f, 0f, 1f, 0f); star.quadTo(0f, 0f, 0f, 1f)
            star.quadTo(0f, 0f, -1f, 0f); star.quadTo(0f, 0f, 0f, -1f); star.close()
        }

        fun burst(x: Float, y: Float, n: Int, pow: Float, rw: Int, rh: Int) {
            w = rw; h = rh
            val now = SystemClock.uptimeMillis()
            for (i in 0 until n) {
                val ang = (-Math.PI / 2 + (Random.nextFloat() - .5f) * Math.PI * 1.35).toFloat()
                val sp = (60f + Random.nextFloat() * 200f) * pow * 3f
                ps.add(P(x, y, cos(ang) * sp, sin(ang) * sp, now, 550L + Random.nextLong(600L),
                    3f + Random.nextFloat() * 5f, colors[Random.nextInt(colors.size)], Random.nextFloat() < .4f,
                    Random.nextFloat() * 6f, (Random.nextFloat() - .5f) * 12f))
            }
            while (ps.size > 200) ps.removeAt(0)
            setBounds(0, 0, rw, rh)
            invalidateSelf()
        }

        override fun draw(canvas: Canvas) {
            val now = SystemClock.uptimeMillis()
            val dt = min(0.04f, (now - (if (last == 0L) now else last)) / 1000f)
            last = now
            val it = ps.iterator()
            while (it.hasNext()) {
                val p = it.next()
                val age = now - p.born
                if (age >= p.life) { it.remove(); continue }
                p.vy += 900f * dt
                p.vx *= 1f - 1.7f * dt
                p.x += p.vx * dt
                p.y += p.vy * dt
                p.rot += p.vr * dt
                val k = 1f - age.toFloat() / p.life
                val rr = p.r * 3.2f * (.5f + k * .5f) * 2f
                paint.colorFilter = filters.getOrPut(p.color) { PorterDuffColorFilter(p.color, PorterDuff.Mode.SRC_IN) }
                paint.alpha = (255 * min(1f, k * 1.4f)).toInt()
                canvas.save()
                canvas.translate(p.x, p.y)
                canvas.scale(rr, rr)
                canvas.drawCircle(0f, 0f, 1f, paint)
                canvas.restore()
                if (p.star) {
                    val s = p.r * 1.8f * k + 2f
                    starPaint.alpha = (255 * k).toInt()
                    canvas.save()
                    canvas.translate(p.x, p.y)
                    canvas.rotate(Math.toDegrees(p.rot.toDouble()).toFloat())
                    canvas.scale(s, s)
                    canvas.drawPath(star, starPaint)
                    canvas.restore()
                }
            }
            if (ps.isNotEmpty()) invalidateSelf() else last = 0L
        }

        override fun setAlpha(alpha: Int) {}
        override fun setColorFilter(colorFilter: ColorFilter?) {}
        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
    }
}
