package com.dandan.music.lyrics

import android.app.Service
import android.content.Intent
import android.graphics.*
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import com.dandan.music.data.LyricUtil
import com.dandan.music.data.Store
import com.dandan.music.player.PlayerHolder
import kotlinx.coroutines.*
import kotlin.math.abs

/** 悬浮歌词：内容全部由 Canvas 绘制，可拖动，单击显示关闭按钮 */
class LyricView(ctx: android.content.Context) : View(ctx) {
    private val d = resources.displayMetrics.density
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Typeface.DEFAULT_BOLD }
    private val closePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 13f * d; color = Color.WHITE }
    private val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(70, 0, 0, 0) }
    var lp: WindowManager.LayoutParams? = null
    var wm: WindowManager? = null
    var onClose: (() -> Unit)? = null
    private var line1 = ""
    private var line2 = ""
    private var progress = 0f
    private var showClose = false
    private var offX = 0f
    private var offY = 0f
    private var downX = 0f
    private var downY = 0f
    private var moved = false

    fun update() {
        val pos = PlayerHolder.position.value
        val ls = PlayerHolder.lyrics.value
        if (ls.isEmpty()) {
            val s = PlayerHolder.current
            val a = s?.name ?: ""
            val b = s?.artist ?: ""
            val du = PlayerHolder.duration.value
            progress = if (du > 0) (pos.toFloat() / du).coerceIn(0f, 1f) else 0f
            if (a != line1 || b != line2) { line1 = a; line2 = b }
        } else {
            val i = LyricUtil.index(ls, pos)
            val a = ls.getOrNull(i)?.text ?: ls[0].text
            val b = ls.getOrNull(i + 1)?.text ?: ""
            val ct = ls.getOrNull(i)?.time ?: 0L
            val nt = ls.getOrNull(i + 1)?.time ?: (ct + 3000)
            progress = ((pos - ct).toFloat() / (nt - ct).coerceAtLeast(1)).coerceIn(0f, 1f)
            if (a != line1 || b != line2) { line1 = a; line2 = b }
        }
        invalidate()
    }

    override fun onDraw(c: Canvas) {
        val w = width.toFloat()
        val pad = 40f * d
        c.drawRoundRect(RectF(8f * d, 4f * d, w - 8f * d, height - 4f * d), 30f * d, 30f * d, bg)
        if (line1.isEmpty()) {
            paint.textSize = 14f * d
            paint.color = Color.argb(200, 220, 220, 240)
            c.drawText("蛋蛋音乐 · 悬浮歌词已开启", pad, height * 0.5f + paint.textSize / 3, paint)
            return
        }
        val maxW = w - pad * 2 - (if (showClose) 60f * d else 0f)
        var ts = Store.lyricSize.value * 1.2f * d
        paint.textSize = ts
        while (paint.measureText(line1) > maxW && ts > 13f * d) { ts -= 1.5f * d; paint.textSize = ts }
        val tw = paint.measureText(line1)
        val x = pad
        val y1 = height * 0.46f
        paint.setShadowLayer(8f, 0f, 2f, Color.argb(170, 0, 0, 0))
        paint.color = Color.argb(140, 255, 255, 255)
        c.drawText(line1, x, y1, paint)
        if (progress > 0f) {
            paint.shader = LinearGradient(x, 0f, x + tw, 0f, intArrayOf(0xFF7C6CF6.toInt(), 0xFF2DD4CF.toInt(), 0xFFFF6B9D.toInt()), null, Shader.TileMode.CLAMP)
            c.save()
            c.clipRect(x, y1 - ts * 1.1f, x + tw * progress, y1 + ts * 0.5f)
            c.drawText(line1, x, y1, paint)
            c.restore()
            paint.shader = null
        }
        paint.textSize = ts * 0.58f
        paint.color = Color.argb(120, 255, 255, 255)
        if (line2.isNotEmpty()) c.drawText(line2, x, y1 + ts * 1.05f, paint)
        if (showClose) {
            val t = "关闭"
            c.drawText(t, w - pad - closePaint.measureText(t) + 20f * d, height * 0.5f + closePaint.textSize / 3, closePaint)
        }
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        val p = lp ?: return false
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> { offX = p.x - e.rawX; offY = p.y + e.rawY; downX = e.rawX; downY = e.rawY; moved = false }
            MotionEvent.ACTION_MOVE -> {
                if (abs(e.rawX - downX) + abs(e.rawY - downY) > 14f) moved = true
                p.x = (offX + e.rawX).toInt()
                p.y = (offY - e.rawY).toInt().coerceAtLeast(0)
                wm?.updateViewLayout(this, p)
            }
            MotionEvent.ACTION_UP -> if (!moved) {
                if (showClose && e.rawX > width - 70f * d) onClose?.invoke()
                else { showClose = !showClose; invalidate() }
            }
        }
        return true
    }
}

class FloatLyricService : Service() {
    companion object { var running = false }
    private lateinit var wm: WindowManager
    private var view: LyricView? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    override fun onBind(intent: Intent?): IBinder? = null
    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        val v = LyricView(this)
        view = v
        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        )
        lp.gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
        lp.y = (120 * resources.displayMetrics.density).toInt()
        v.lp = lp
        v.wm = wm
        v.onClose = { stopSelf() }
        wm.addView(v, lp)
        running = true
        scope.launch { while (isActive) { v.update(); delay(100) } }
    }
    override fun onDestroy() {
        scope.cancel()
        view?.let { runCatching { wm.removeView(it) } }
        view = null
        running = false
        super.onDestroy()
    }
}
