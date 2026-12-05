package com.dandan.music.ui

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dandan.music.data.KuwoApi
import com.dandan.music.data.*
import com.dandan.music.player.PlayerHolder
import kotlinx.coroutines.launch

@Composable
fun PlayerScreen(onClose: () -> Unit) {
    val cur by PlayerHolder.index.collectAsState()
    val queue by PlayerHolder.queue.collectAsState()
    val playing by PlayerHolder.playing.collectAsState()
    val pos by PlayerHolder.position.collectAsState()
    val dur by PlayerHolder.duration.collectAsState()
    val lyrics by PlayerHolder.lyrics.collectAsState()
    val loop by PlayerHolder.loopMode.collectAsState()
    val err by PlayerHolder.error.collectAsState()
    val s = queue.getOrNull(cur)
    var dlState by remember { mutableStateOf("") }
    val lineIdx = remember(lyrics, pos) { LyricUtil.index(lyrics, pos) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    LaunchedEffect(lineIdx) {
        if (lineIdx >= 0) listState.animateScrollToItem((lineIdx - 2).coerceAtLeast(0))
    }
    Box(Modifier.fillMaxSize().background(C.bg)) {
        Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 24.dp)) {
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("收起", color = C.sub, fontSize = 13.sp, modifier = Modifier.clickable(onClick = onClose))
            }
            Spacer(Modifier.height(8.dp))
            Vinyl(s?.pic, playing, 260.dp, Modifier.align(Alignment.CenterHorizontally))
            Spacer(Modifier.height(20.dp))
            Text(s?.name ?: "未在播放", color = C.text, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            Text(s?.artist ?: "", color = C.sub, fontSize = 14.sp, modifier = Modifier.fillMaxWidth().padding(top = 4.dp), textAlign = TextAlign.Center)
            Spacer(Modifier.height(8.dp))
            if (lyrics.isNotEmpty()) {
                LazyColumn(state = listState, modifier = Modifier.weight(1f).fillMaxWidth()) {
                    itemsIndexed(lyrics) { i, l ->
                        val on = i == lineIdx
                        Text(l.text, color = if (on) C.cyan else C.sub, fontSize = (if (on) 17 else 14).sp,
                            fontWeight = if (on) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp))
                    }
                }
            } else Spacer(Modifier.weight(1f))
            if (err.isNotEmpty()) Text(err, color = C.pink, fontSize = 12.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(fmtTime(pos), color = C.sub, fontSize = 11.sp)
                ProgressBar(pos, dur, { PlayerHolder.seek(it) }, Modifier.weight(1f))
                Text(fmtTime(dur), color = C.sub, fontSize = 11.sp)
            }
            if (dlState.isNotEmpty()) Text(dlState, color = C.cyan, fontSize = 12.sp, modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp), textAlign = TextAlign.Center)
            Row(Modifier.fillMaxWidth().padding(bottom = 32.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(when (loop) { 0 -> "列表"; 1 -> "单曲"; else -> "随机" }, color = C.sub, fontSize = 12.sp,
                    modifier = Modifier.clip(CircleShape).glass().clickable { PlayerHolder.cycleLoop() }.padding(10.dp))
                Spacer(Modifier.weight(1f))
                Text("上一首", color = C.text, fontSize = 14.sp, modifier = Modifier.clickable { PlayerHolder.prev() })
                Spacer(Modifier.width(24.dp))
                Box(Modifier.size(64.dp).clip(CircleShape).background(accent()).clickable { PlayerHolder.toggle() }, contentAlignment = Alignment.Center) {
                    Text(if (playing) "暂停" else "播放", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
                Spacer(Modifier.width(24.dp))
                Text("下一首", color = C.text, fontSize = 14.sp, modifier = Modifier.clickable { PlayerHolder.next() })
                Spacer(Modifier.weight(1f))
                Text("下载", color = C.cyan, fontSize = 12.sp,
                    modifier = Modifier.clip(CircleShape).background(C.cyan.copy(alpha = .12f)).clickable {
                        if (s == null) return@clickable
                        val song = s
                        if (dlState.startsWith("下载中")) return@clickable
                        dlState = "下载中 0%"
                        scope.launch {
                            val r = runCatching {
                                val url = KuwoApi.playUrl(song.id, 128)
                                Downloader.download(url, "${song.artist} - ${song.name}") { p -> dlState = "下载中 $p%" }
                            }
                            dlState = r.fold({ "已保存到 $it" }, { "下载失败: ${it.message}" })
                        }
                    }.padding(10.dp))
                Spacer(Modifier.width(10.dp))
                Text(if (s != null && Store.isFav(s)) "已喜欢" else "喜欢", color = C.pink, fontSize = 12.sp,
                    modifier = Modifier.clip(CircleShape).background(C.pink.copy(alpha = .12f)).clickable { s?.let { Store.toggleFav(it) } }.padding(10.dp))
            }
        }
    }
}
