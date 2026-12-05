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

/** 悬浮歌词：wrap_content 自适应胶囊，iOS 液态玻璃风格，逐字进度同步 */
class LyricView(ctx: android.content.Context) : View(ctx) {
    private val d = resources.displayMetrics.density
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Typeface.DEFAULT_BOLD }
    private val closePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 13f * d; color = Color.WHITE }
    // 液态玻璃底：高斯柔化感用多层半透明叠加模拟，兼容 8.1
    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(88, 30, 32, 48)
        setShadowLayer(12f * d, 0f, 4f * d, Color.argb(90, 0, 0, 0))
    }
    private val glossPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(36, 255, 255, 255) }
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(70, 255, 255, 255); style = Paint.Style.STROKE; strokeWidth = 1.2f * d
    }
    var lp: WindowManager.LayoutParams? = null
    var wm: WindowManager? = null
    var onClose: (() -> Unit)? = null
    private var rows: List<String> = listOf("")
    private var cfgRows = 2
    private var cfgSubScale = 0.58f
    private var lastH = -1
    private var progress = 0f
    private var showClose = false
    private var offX = 0f
    private var offY = 0f
    private var downX = 0f
    private var downY = 0f
    private var moved = false
    private var lastW = -1
    // 自定义配置（SharedPreferences: lyric_cfg），UI 改动时把 rev +1 即可实时生效
    private val cfg by lazy { context.getSharedPreferences("lyric_cfg", android.content.Context.MODE_PRIVATE) }
    private var cfgRev = -1
    private var c1 = 0xFF7C6CF6.toInt(); private var c2 = 0xFF2DD4CF.toInt(); private var c3 = 0xFFFF6B9D.toInt()
    private var txtColor = Color.argb(155, 255, 255, 255)
    private var cfgW = 0
    private var closeAt = 0L
    private fun applyCfg() {
        cfgRev = cfg.getInt("rev", 0)
        c1 = cfg.getInt("c1", c1); c2 = cfg.getInt("c2", c2); c3 = cfg.getInt("c3", c3)
        txtColor = cfg.getInt("txt", txtColor)
        cfgW = cfg.getInt("width", 0)
        cfgRows = cfg.getInt("rows", 2).coerceIn(2, 4)
        cfgSubScale = cfg.getFloat("sub_scale", 0.58f).coerceIn(0.3f, 1f)
        bgPaint.color = Color.argb(cfg.getInt("bgAlpha", 88).coerceIn(0, 255), 30, 32, 48)
        lastW = -1
        requestCapsuleWidth()
    }

    /** 逐字进度：有 words 时间戳时按当前字精确插值，否则按行插值 */
    private fun wordProgress(ls: List<com.dandan.music.data.LyricLine>, i: Int, pos: Long): Float {
        val cur = ls.getOrNull(i) ?: return 0f
        val w = cur.words
        val nt = ls.getOrNull(i + 1)?.time ?: (cur.time + 6000)
        if (w.size >= 2) {
            if (pos <= w.first()) return 0f
            if (pos >= nt) return 1f
            val last = w.size - 1
            for (k in 0..last) {
                // 最后一个字一直延伸到下一行开头：拖音/长音时进度慢慢走，而不是瞬间填满
                val end = if (k < last) w[k + 1] else nt
                if (pos >= w[k] && pos < end) return (k + (pos - w[k]).toFloat() / (end - w[k]).coerceAtLeast(1)) / w.size
            }
            return 1f
        }
        return ((pos - cur.time).toFloat() / (nt - cur.time).coerceAtLeast(1)).coerceIn(0f, 1f)
    }

    fun update() {
        if (cfg.getInt("rev", 0) != cfgRev) applyCfg()
        // ✕ 4 秒内没点就自动收起，避免误触退出
        if (showClose && System.currentTimeMillis() - closeAt > 4000) { showClose = false; lastW = -1; requestCapsuleWidth() }
        val p = PlayerHolder.player
        // 用 exoplayer 实时位置 + 播放速率外推，消除 200ms 轮询带来的滞后
        val pos = if (p.isPlaying) p.currentPosition else PlayerHolder.position.value
        val ls = PlayerHolder.lyrics.value
        if (ls.isEmpty()) {
            val s = PlayerHolder.current
            val nr = listOf(s?.name ?: "", s?.artist ?: "")
            val du = PlayerHolder.duration.value
            progress = if (du > 0) (pos.toFloat() / du).coerceIn(0f, 1f) else 0f
            if (nr != rows) { rows = nr; requestCapsuleWidth() }
        } else {
            val i = LyricUtil.index(ls, pos)
            val nr = (0 until cfgRows).map { k -> ls.getOrNull(i + k)?.text ?: "" }
            progress = wordProgress(ls, i, pos)
            if (nr != rows) { rows = nr; requestCapsuleWidth() }
        }
        invalidate()
    }

    /** 按歌词实宽调整窗口宽度：所有行取最大宽，长行各自缩字，防止超出圆角 */
    private fun requestCapsuleWidth() {
        val p = lp ?: return
        val wMax = (resources.displayMetrics.widthPixels * 0.92f).toInt()
        val baseTs = Store.lyricSize.value * 1.2f * d
        val availW = wMax - 90f * d
        var wNeed = 0f
        rows.forEachIndexed { k, t ->
            if (t.isEmpty()) return@forEachIndexed
            val sc = if (k == 0) 1f else cfgSubScale
            var ts = baseTs * sc
            paint.textSize = ts
            while (paint.measureText(t) > availW && ts > 11f * d) { ts -= 1.5f * d; paint.textSize = ts }
            wNeed = maxOf(wNeed, paint.measureText(t))
        }
        var w = (wNeed + 64f * d).coerceIn(120f * d, wMax.toFloat()).toInt()
        if (cfgW > 0) w = (cfgW * d).toInt().coerceIn((120f * d).toInt(), wMax)
        val visRows = rows.count { it.isNotEmpty() }.coerceAtLeast(1)
        val h = ((baseTs * (1f + cfgSubScale * (visRows - 1))) + 34f * d).toInt().coerceIn((44f * d).toInt(), (200f * d).toInt())
        if (w != lastW || h != lastH) {
            lastW = w; lastH = h
            p.width = w
            try { p.height = h } catch (_: Exception) {}
            wm?.updateViewLayout(this, p)
        }
    }

    override fun onDraw(c: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val r = RectF(2f * d, 2f * d, w - 2f * d, h - 2f * d)
        c.drawRoundRect(r, h / 2f, h / 2f, bgPaint)
        // 顶部高光条：液态玻璃质感
        c.save()
        c.clipRect(r.left, r.top, r.right, r.top + h * 0.45f)
        c.drawRoundRect(r, h / 2f, h / 2f, glossPaint)
        c.restore()
        c.drawRoundRect(r, h / 2f, h / 2f, borderPaint)
        if (rows.isEmpty() || rows[0].isEmpty()) {
            paint.textSize = 14f * d
            paint.color = Color.argb(210, 225, 225, 245)
            c.drawText("蛋蛋音乐 · 悬浮歌词已开启", 28f * d, h * 0.5f + paint.textSize / 3, paint)
            return
        }
        val pad = 26f * d
        val baseTs = Store.lyricSize.value * 1.2f * d
        val maxW = w - pad * 2 - (if (showClose) 50f * d else 0f)
        val vis = rows.indices.filter { rows[it].isNotEmpty() }
        // 每行独立缩字：行长的自己缩，不再连累别的行，也绝不超出圆角
        val sizes = vis.map { k ->
            var ts = baseTs * (if (k == 0) 1f else cfgSubScale)
            paint.textSize = ts
            while (paint.measureText(rows[k]) > maxW && ts > 11f * d) { ts -= 1.5f * d; paint.textSize = ts }
            ts
        }
        val totalH = sizes.sum()
        var y = (h - totalH) / 2f + sizes[0] * 0.85f
        paint.setShadowLayer(6f, 0f, 2f, Color.argb(150, 0, 0, 0))
        vis.forEachIndexed { idx, k ->
            val ts = sizes[idx]
            val t = rows[k]
            paint.textSize = ts
            paint.color = if (k == 0) txtColor else Color.argb(150, 255, 255, 255)
            val tw = paint.measureText(t)
            c.drawText(t, pad, y, paint)
            if (k == 0 && progress > 0f) {
                paint.shader = LinearGradient(pad, 0f, pad + tw, 0f, intArrayOf(c1, c2, c3), null, Shader.TileMode.CLAMP)
                c.save()
                c.clipRect(pad, y - ts * 1.1f, pad + tw * progress, y + ts * 0.5f)
                c.drawText(t, pad, y, paint)
                c.restore()
                paint.shader = null
            }
            y += ts * 1.18f
        }
        if (showClose) {
            val t = "✕"
            c.drawText(t, w - pad - closePaint.measureText(t), h * 0.5f + closePaint.textSize / 3, closePaint)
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
                val cx = width - 26f * d - closePaint.measureText("✕")
                val hitClose = showClose && e.x >= cx - 14f * d && abs(e.y - height / 2f) < 24f * d
                if (hitClose) onClose?.invoke()
                else { showClose = !showClose; closeAt = System.currentTimeMillis(); lastW = -1; requestCapsuleWidth(); invalidate() }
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
        val hPx = ((Store.lyricSize.value * 1.2f + 26f) * resources.displayMetrics.density * 2.05f).toInt()
        val lp = WindowManager.LayoutParams(
            (160 * resources.displayMetrics.density).toInt(), hPx,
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
        // 40ms 高频刷新：逐字进度丝滑无延迟
        scope.launch { while (isActive) { v.update(); delay(40) } }
    }
    override fun onDestroy() {
        scope.cancel()
        view?.let { runCatching { wm.removeView(it) } }
        view = null
        running = false
        super.onDestroy()
    }
}
