package com.dandan.music.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dandan.music.data.Store
import androidx.compose.ui.graphics.toArgb

/** 悬浮歌词样式面板：直接写 lyric_cfg，悬浮窗每次 update 检测 rev 变化即生效 */
@Composable
fun FloatLyricStyle() {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val cfg = remember { ctx.getSharedPreferences("lyric_cfg", android.content.Context.MODE_PRIVATE) }
    var size by remember { mutableStateOf(Store.lyricSize.value) }
    var width by remember { mutableStateOf(cfg.getInt("width", 0)) }
    var bgAlpha by remember { mutableStateOf(cfg.getInt("bgAlpha", 88)) }
    var txt by remember { mutableStateOf(cfg.getInt("txt", Color.argb(155, 255, 255, 255).toArgb())) }
    var c1 by remember { mutableStateOf(cfg.getInt("c1", 0xFF7C6CF6.toInt())) }
    var c2 by remember { mutableStateOf(cfg.getInt("c2", 0xFF2DD4CF.toInt())) }
    var c3 by remember { mutableStateOf(cfg.getInt("c3", 0xFFFF6B9D.toInt())) }
    var showAdv by remember { mutableStateOf(false) }
    var rows by remember { mutableStateOf(cfg.getInt("rows", 2)) }
    var subScale by remember { mutableStateOf(cfg.getFloat("sub_scale", 0.58f)) }
    fun bump() { cfg.edit().putInt("rev", cfg.getInt("rev", 0) + 1).apply() }
    val palette = listOf(0xFF7C6CF6.toInt(), 0xFF2DD4CF.toInt(), 0xFFFF6B9D.toInt(), 0xFFFFB74D.toInt(), 0xFF4DABF7.toInt(), 0xFFFFFFFF.toInt())

    Column {
        // 字号
        Text("字号：${size}sp", color = C.text, fontSize = 13.sp)
        androidx.compose.material3.Slider(value = size.toFloat(), onValueChange = { size = it.toInt(); Store.setLyricSize(size) }, valueRange = 20f..48f, steps = 27)
        // 宽度模式
        Text(if (width == 0) "宽度：随文字自适应" else "宽度：固定 ${width}dp", color = C.text, fontSize = 13.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("自适应" to 0, "180" to 180, "220" to 220, "260" to 260).forEach { (l, v) ->
                val on = width == v
                Text(l, color = if (on) C.cyan else C.sub, fontSize = 12.sp,
                    modifier = Modifier.glass().clickable { width = v; cfg.edit().putInt("width", v).apply(); bump() }.padding(horizontal = 10.dp, vertical = 6.dp))
            }
        }
        Spacer(Modifier.height(6.dp))
        // 行数
        Text("显示行数：${rows} 条", color = C.text, fontSize = 13.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(2, 3, 4).forEach { v ->
                val on = rows == v
                Text("${v} 条", color = if (on) C.cyan else C.sub, fontSize = 12.sp,
                    modifier = Modifier.glass().clickable { rows = v; cfg.edit().putInt("rows", v).apply(); bump() }.padding(horizontal = 10.dp, vertical = 6.dp))
            }
        }
        // 副行字号
        Text("副行字号：${(subScale * 100).toInt()}%", color = C.text, fontSize = 13.sp)
        androidx.compose.material3.Slider(value = subScale, onValueChange = { subScale = it; cfg.edit().putFloat("sub_scale", it).apply(); bump() }, valueRange = 0.35f..1f)
        Spacer(Modifier.height(6.dp))
        // 渐变色
        Text("渐变色（点色块换色）", color = C.text, fontSize = 13.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(c1, c2, c3).forEachIndexed { i, c ->
                Box(Modifier.size(22.dp).background(Color(c), CircleShape).clickable {
                    val next = palette[(palette.indexOf(c) + 1) % palette.size]
                    when (i) { 0 -> c1 = next; 1 -> c2 = next; else -> c3 = next }
                    cfg.edit().putInt("c${i + 1}", next).apply(); bump()
                })
            }
        }
        Spacer(Modifier.height(6.dp))
        Text("更多（透明度 / 文字颜色）", color = C.cyan, fontSize = 12.sp, modifier = Modifier.clickable { showAdv = !showAdv })
        if (showAdv) {
            Text("底色透明度：${(100 - bgAlpha / 2.55f).toInt()}%", color = C.text, fontSize = 12.sp)
            androidx.compose.material3.Slider(value = bgAlpha.toFloat(), onValueChange = { bgAlpha = it.toInt(); cfg.edit().putInt("bgAlpha", bgAlpha).apply(); bump() }, valueRange = 20f..200f)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0xFFFFFFFF.toInt(), 0xFFE1E1F5.toInt(), 0xFF2DD4CF.toInt(), 0xFFFF6B9D.toInt(), 0xFF1A1A2E.toInt()).forEach { c ->
                    Box(Modifier.size(22.dp).background(Color(c), CircleShape)
                        .border(1.dp, if (txt == c) C.cyan else Color.Transparent, CircleShape).clickable { txt = c; cfg.edit().putInt("txt", c).apply(); bump() })
                }
            }
        }
    }
}
