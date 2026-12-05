package com.dandan.music.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dandan.music.data.Store
import com.dandan.music.data.VideoParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun VideoScreen(onPlay: (String) -> Unit) {
    var url by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val his by Store.videoHistory.collectAsState()
    LazyColumn(Modifier.fillMaxSize()) {
        item {
            Text("视频解析", color = C.text, fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(16.dp))
            Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(url, { url = it }, modifier = Modifier.weight(1f),
                    placeholder = { Text("粘贴视频页面链接或直链", color = C.sub) },
                    singleLine = true, shape = RoundedCornerShape(24.dp), colors = tfColors())
                Spacer(Modifier.width(10.dp))
                GradientButton("解析") {
                    if (url.isNotBlank()) {
                        loading = true; msg = ""
                        scope.launch {
                            val r = withContext(Dispatchers.IO) { runCatching { VideoParser.resolve(url, Store.parseApi.value) } }
                            loading = false
                            r.onSuccess { Store.addVideo(url); onPlay(it) }
                                .onFailure { msg = "解析失败: ${it.message}" }
                        }
                    }
                }
            }
            if (loading) LinearProgressIndicator(Modifier.fillMaxWidth().padding(16.dp).height(2.dp), color = C.primary, trackColor = C.line)
            if (msg.isNotEmpty()) Text(msg, color = C.pink, fontSize = 13.sp, modifier = Modifier.padding(16.dp))
            Text("支持 mp4 / m3u8 / flv / mkv / webm 直链；网页链接自动嗅探媒体地址，也可在设置中配置解析接口", color = C.sub, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
            if (his.isNotEmpty()) Text("解析历史", color = C.text, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(16.dp))
        }
        items(his) { u ->
            Text(u, color = C.sub, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth().clickable { url = u }.padding(horizontal = 16.dp, vertical = 8.dp))
        }
    }
}

@Composable
fun SettingsScreen() {
    val api by Store.parseApi.collectAsState()
    val size by Store.lyricSize.collectAsState()
    val q by Store.quality.collectAsState()
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("设置", color = C.text, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        com.dandan.music.ui.WallpaperSettings(isLandscape = androidx.compose.ui.platform.LocalConfiguration.current.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE)
        Spacer(Modifier.height(16.dp))
        Text("视频解析接口", color = C.text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        OutlinedTextField(api, { Store.setApi(it) }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            placeholder = { Text("https://xxx.com/api?url={url}", color = C.sub) },
            singleLine = true, shape = RoundedCornerShape(16.dp), colors = tfColors())
        Spacer(Modifier.height(24.dp))
        Text("悬浮歌词字号: $size", color = C.text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        Slider(value = size.toFloat(), onValueChange = { Store.setLyricSize(it.toInt()) }, valueRange = 22f..48f,
            colors = SliderDefaults.colors(activeTrackColor = C.primary, inactiveTrackColor = C.line, thumbColor = C.cyan))
        Spacer(Modifier.height(8.dp))
        Text("音质偏好: ${if (q >= 320) "高品" else "标准"}($q k)", color = C.text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        Row(Modifier.padding(top = 8.dp)) {
            listOf(128, 320).forEach { b ->
                Text(if (b == 128) "标准 128k" else "高品 320k",
                    color = if (q == b) Color.White else C.sub, fontSize = 13.sp,
                    modifier = Modifier.padding(end = 10.dp).clip(RoundedCornerShape(20.dp))
                        .background(if (q == b) C.primary else C.card)
                        .clickable { Store.setQuality(b) }.padding(horizontal = 18.dp, vertical = 10.dp))
            }
        }
        Spacer(Modifier.height(32.dp))
        Text("蛋蛋音乐 v1.0.0 · 界面全部由代码绘制", color = C.sub, fontSize = 12.sp)
    }
}
