package com.dandan.music.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import coil.compose.AsyncImage
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dandan.music.data.KuwoApi
import com.dandan.music.data.Downloader
import com.dandan.music.data.ParsedShare
import com.dandan.music.data.Store
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun VideoScreen(initial: String? = null, onPlay: (String) -> Unit) {
    var text by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<ParsedShare?>(null) }
    val scope = rememberCoroutineScope()
    val his by Store.videoHistory.collectAsState()
    LaunchedEffect(initial) {
        if (!initial.isNullOrBlank()) { text = initial; loading = true; msg = ""; result = null
            val r = withContext(Dispatchers.IO) { runCatching { KuwoApi.parseShare(initial) } }
            loading = false
            r.onSuccess { result = it; Store.addVideo(it.video.ifEmpty { it.images.firstOrNull() ?: "" }) }
                .onFailure { msg = "解析失败: ${it.message}" }
        }
    }
    LazyColumn(Modifier.fillMaxSize()) {
        item {
            Text("链接解析", color = C.text, fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(16.dp))
            OutlinedTextField(text, { text = it }, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                placeholder = { Text("粘贴抖音分享文案或链接，自动识别", color = C.sub) },
                minLines = 2, maxLines = 4, shape = RoundedCornerShape(20.dp), colors = tfColors())
            Row(Modifier.padding(16.dp)) {
                if (text.isNotEmpty()) Text("清空", color = C.sub, fontSize = 13.sp,
                    modifier = Modifier.clickable { text = ""; result = null; msg = "" }.padding(end = 20.dp, top = 12.dp))
                GradientButton("解析") {
                    if (text.isNotBlank()) {
                        loading = true; msg = ""; result = null
                        scope.launch {
                            val r = withContext(Dispatchers.IO) { runCatching { KuwoApi.parseShare(text) } }
                            loading = false
                            r.onSuccess { result = it; Store.addVideo(it.video.ifEmpty { it.images.firstOrNull() ?: "" }) }
                                .onFailure { msg = "解析失败: ${it.message}" }
                        }
                    }
                }
            }
            if (loading) {
                Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(16.dp), color = C.primary, strokeWidth = 2.dp)
                    Spacer(Modifier.width(10.dp))
                    Text("正在提取链接并解析…", color = C.sub, fontSize = 13.sp)
                }
            }
            if (msg.isNotEmpty()) Text(msg, color = C.pink, fontSize = 13.sp, modifier = Modifier.padding(16.dp))
            result?.let { ShareCard(it, onPlay) }
            Text("支持抖音视频 / 图文分享链接，粘贴整段文案即可自动提取", color = C.sub, fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
            if (his.isNotEmpty()) Text("解析历史", color = C.text, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(16.dp))
        }
        items(his) { u ->
            Text(u, color = C.sub, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth().clickable { text = u }.padding(horizontal = 16.dp, vertical = 8.dp))
            }
    }
}

@Composable
private fun ShareCard(r: ParsedShare, onPlay: (String) -> Unit) {
    var downloading by remember { mutableStateOf(false) }
    var dlMsg by remember { mutableStateOf("") }
    var dlP by remember { mutableStateOf(0) }
    val scope = rememberCoroutineScope()
    Column(Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(C.card).padding(14.dp)) {
        if (r.cover.isNotEmpty()) AsyncImage(model = r.cover, contentDescription = null, Modifier.fillMaxWidth().height(200.dp).clip(RoundedCornerShape(14.dp)), contentScale = ContentScale.Crop)
        Spacer(Modifier.height(12.dp))
        if (r.type.isNotEmpty()) Text(r.type, color = C.cyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text(r.title.ifEmpty { "未命名作品" }, color = C.text, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 3, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(14.dp))
        if (r.video.isNotEmpty()) GradientButton("播放视频", onClick = { onPlay(r.video) })
        if (r.video.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            GradientButton(if (downloading) "下载中 $dlP%" else "下载视频") {
                downloading = true; dlMsg = ""; dlP = 0
                scope.launch {
                    val r2 = runCatching { Downloader.download(r.video, r.title.ifEmpty { "video" }) { p -> dlP = p } }
                    downloading = false
                    dlMsg = r2.fold({ "已保存到 Download/DanDanMusic" }, { "下载失败: ${it.message}" })
                }
            }
        }
        if (r.images.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            GradientButton("保存图集") {
                downloading = true; dlMsg = ""
                scope.launch {
                    var ok = 0
                    r.images.forEachIndexed { i, u -> runCatching { Downloader.download(u, r.title.ifEmpty { "image" } + "_$i") }.onSuccess { ok++ } }
                    downloading = false
                    dlMsg = "图集已保存 $ok/${r.images.size} 张"
                }
            }
        }
        if (dlMsg.isNotEmpty()) Text(dlMsg, color = C.cyan, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
        if (r.images.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Text("图集 ${r.images.size} 张", color = C.sub, fontSize = 13.sp)
            LazyRow(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(r.images) { img -> AsyncImage(model = img, contentDescription = null, Modifier.size(84.dp).clip(RoundedCornerShape(10.dp)), contentScale = ContentScale.Crop) }
            }
        }
    }
}
