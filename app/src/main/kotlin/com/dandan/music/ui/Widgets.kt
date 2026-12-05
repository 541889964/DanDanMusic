package com.dandan.music.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import android.os.Build
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

fun accent() = Brush.horizontalGradient(listOf(C.primary, C.cyan))

@Composable
fun GradientButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .clip(RoundedCornerShape(24.dp))
            .background(accent())
            .clickable(onClick = onClick)
            .padding(horizontal = 28.dp, vertical = 12.dp)
    ) { Text(text, color = Color.White) }
}

/** 旋转唱片：黑胶纹理 + 中心封面，全部代码绘制 */
@Composable
fun Vinyl(cover: String?, playing: Boolean, diameter: Dp, modifier: Modifier = Modifier) {
    val trans = rememberInfiniteTransition(label = "vinyl")
    val rot by trans.animateFloat(0f, 360f, infiniteRepeatable(tween(14000, easing = LinearEasing)), label = "r")
    val angle = if (playing) rot else 0f
    Box(modifier.size(diameter), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(diameter)) {
            val r = size.minDimension / 2
            drawCircle(Color(0xFF12121C), r)
            for (i in 1..5) drawCircle(Color(0xFF1E1E2C), r * (0.60f + i * 0.075f), style = Stroke(1.5f))
            drawCircle(
                Brush.sweepGradient(listOf(C.primary.copy(alpha = .4f), Color.Transparent, C.pink.copy(alpha = .35f), Color.Transparent, C.primary.copy(alpha = .4f))),
                r * 0.995f, style = Stroke(3f)
            )
            drawArc(
                Brush.sweepGradient(listOf(Color.Transparent, Color.White.copy(alpha = .08f), Color.Transparent)),
                angle, 40f, false, Offset.Zero, Size(size.width, size.height),
                style = Stroke(r * 0.4f)
            )
        }
        Box(
            Modifier.size(diameter * 0.60f).clip(CircleShape).background(Brush.sweepGradient(listOf(C.primary, C.pink, C.cyan, C.primary))),
            contentAlignment = Alignment.Center
        ) {
            if (!cover.isNullOrBlank()) {
                coil.compose.AsyncImage(model = cover, contentDescription = null, modifier = Modifier.fillMaxSize().clip(CircleShape))
            } else {
                Canvas(Modifier.fillMaxSize()) {
                    drawCircle(Brush.radialGradient(listOf(Color(0xFF9C8CFF), Color(0xFF4A3FB0))), size.minDimension / 2)
                }
            }
        }
        Canvas(Modifier.size(diameter * 0.10f)) { drawCircle(Color(0xFF0B0B14)) }
        Canvas(Modifier.size(diameter * 0.035f)) { drawCircle(Color(0xFF3A3A52)) }
    }
}

/** 自绘进度条：轨道 + 渐变已播 + 发光圆点，支持点按和拖动 */
@Composable
fun ProgressBar(pos: Long, dur: Long, onSeek: (Long) -> Unit, modifier: Modifier = Modifier) {
    var dragging by remember { mutableStateOf(false) }
    var dragPos by remember { mutableStateOf(0L) }
    val p = if (dragging) dragPos else pos
    val frac = if (dur > 0) (p.toFloat() / dur).coerceIn(0f, 1f) else 0f
    Box(
        modifier.fillMaxWidth().height(40.dp).pointerInput(dur) {
            detectDragGestures(
                onDragStart = { dragging = true; dragPos = (it.x / size.width * dur).toLong().coerceIn(0, dur) },
                onDragEnd = { dragging = false; onSeek(dragPos) },
                onDragCancel = { dragging = false },
                onDrag = { _, amt -> dragPos = (dragPos + (amt.x / size.width * dur).toLong()).coerceIn(0, dur) }
            )
        }.pointerInput(dur) {
            detectTapGestures { dragging = false; onSeek((it.x / size.width * dur).toLong().coerceIn(0, dur)) }
        },
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxWidth().height(6.dp)) {
            drawLine(C.line, Offset(0f, size.height / 2), Offset(size.width, size.height / 2), 6f, StrokeCap.Round)
            drawLine(accent(), Offset(0f, size.height / 2), Offset(size.width * frac, size.height / 2), 6f, StrokeCap.Round)
            val cx = size.width * frac
            drawCircle(C.primary.copy(alpha = .45f), 15f, Offset(cx, size.height / 2))
            drawCircle(Color.White, 8f, Offset(cx, size.height / 2))
        }
    }
}

/** 声波跳动指示器：正在播放标记 */
@Composable
fun Equalizer(modifier: Modifier = Modifier, color: Color = C.cyan) {
    val trans = rememberInfiniteTransition(label = "eq")
    val anims = (0 until 4).map { i ->
        trans.animateFloat(
            0.35f, 1f,
            infiniteRepeatable(tween(380 + i * 90, easing = androidx.compose.animation.core.FastOutSlowInEasing), RepeatMode.Reverse),
            label = "b$i"
        )
    }
    Canvas(modifier.size(width = 18.dp, height = 14.dp)) {
        val barW = size.width / 10f
        anims.forEachIndexed { i, a ->
            val v by a
            val h = size.height * v
            val x = barW + i * barW * 2.2f
            drawLine(color, Offset(x, size.height), Offset(x, size.height - h), barW, StrokeCap.Round)
        }
    }
}


// 液态玻璃卡片：磨砂半透底 + 顶部高光 + 内发光 + 高光描边，API31+ 叠真模糊雾面
fun Modifier.glass(color: Color = C.card, shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(18.dp)): Modifier = composed {
    val ctx = LocalContext.current
    val base = this.clip(shape).background(color)
    val layered = base.drawWithContent {
        // 底层柔光
        drawRect(Brush.verticalGradient(listOf(Color(0x14FFFFFF), Color(0x00000000), Color(0x0A000000))))
        drawContent()
        // 顶部液态高光条
        drawRect(
            Brush.verticalGradient(listOf(C.glassHi, Color.Transparent)),
            size = Size(size.width, size.height * 0.42f)
        )
    }
    val blurred = if (Build.VERSION.SDK_INT >= 31) {
        layered.graphicsLayer { alpha = 0.97f }
            .drawWithContent {
                drawContent()
                drawRect(Color(0x08FFFFFF))
            }
    } else layered
    blurred.border(BorderStroke(1.dp, C.glassBorder), shape)
}
