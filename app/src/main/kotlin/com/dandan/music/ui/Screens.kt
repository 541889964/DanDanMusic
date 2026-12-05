package com.dandan.music.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dandan.music.data.*
import com.dandan.music.player.PlayerHolder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun tfColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = C.primary, unfocusedBorderColor = C.line,
    focusedTextColor = C.text, unfocusedTextColor = C.text, cursorColor = C.cyan
)

@Composable
fun SongRow(s: Song, i: Int, list: List<Song>) {
    val cur by PlayerHolder.index.collectAsState()
    val queue by PlayerHolder.queue.collectAsState()
    val isCur = queue.getOrNull(cur)?.id == s.id
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 3.dp)
            .glass(if (isCur) C.cardHi else C.card.copy(alpha = 0.72f), RoundedCornerShape(18.dp))
            .clickable { PlayerHolder.play(list, i) }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 有封面显示封面，没有则渐变占位
        Box(Modifier.size(46.dp).clip(RoundedCornerShape(12.dp)).background(accent()), contentAlignment = Alignment.Center) {
            if (s.pic.isNotEmpty()) {
                coil.compose.AsyncImage(model = s.pic, contentDescription = null, modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp)))
                if (isCur) Box(Modifier.fillMaxSize().background(Color(0x66000000)), contentAlignment = Alignment.Center) { Equalizer() }
            } else if (isCur) Equalizer()
            else Text((i + 1).toString(), color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(s.name, color = if (isCur) C.cyan else C.text, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(s.artist + if (s.album.isNotEmpty()) " · " + s.album else "", color = C.sub, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (Store.isFav(s)) Text("喜欢", color = C.pink, fontSize = 10.sp,
            modifier = Modifier.clip(CircleShape).background(C.pink.copy(alpha = .15f)).padding(horizontal = 8.dp, vertical = 3.dp))
        Text(fmtTime(s.duration), color = C.sub, fontSize = 11.sp, modifier = Modifier.padding(start = 8.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen() {
    var q by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<Song>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var msg by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    fun doSearch(k: String) {
        if (k.isBlank()) return
        loading = true; msg = ""
        scope.launch {
            val r = withContext(Dispatchers.IO) { runCatching { KuwoApi.search(k) } }
            loading = false
            results = r.getOrDefault(emptyList())
            msg = if (results.isEmpty()) "没有找到内容，换个关键词试试" else ""
            Store.addWord(k)
        }
    }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = q, onValueChange = { q = it }, modifier = Modifier.weight(1f),
                placeholder = { Text("搜索歌曲、歌手", color = C.sub) },
                singleLine = true, shape = RoundedCornerShape(24.dp), colors = tfColors()
            )
            Spacer(Modifier.width(10.dp))
            GradientButton("搜索") { doSearch(q) }
        }
        if (loading) LinearProgressIndicator(Modifier.fillMaxWidth().height(2.dp), color = C.primary, trackColor = C.line)
        if (msg.isNotEmpty()) Text(msg, color = C.sub, modifier = Modifier.padding(16.dp))
        if (results.isEmpty()) {
            Text("热门搜索", color = C.text, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(16.dp))
            FlowRow(Modifier.padding(horizontal = 16.dp)) {
                HOT_WORDS.forEach { wd ->
                    Text(wd, color = C.sub, fontSize = 13.sp, modifier = Modifier
                        .padding(5.dp).clip(RoundedCornerShape(18.dp)).glass()
                        .clickable { q = wd; doSearch(wd) }.padding(horizontal = 16.dp, vertical = 8.dp))
                }
            }
            val words by Store.words.collectAsState()
            if (words.isNotEmpty()) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("搜索历史", color = C.text, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text("清空", color = C.pink, fontSize = 12.sp, modifier = Modifier.clickable { Store.clearWords() })
                }
                FlowRow(Modifier.padding(horizontal = 16.dp)) {
                    words.forEach { wd ->
                        Text(wd, color = C.sub, fontSize = 13.sp, modifier = Modifier
                            .padding(5.dp).clip(RoundedCornerShape(18.dp)).glass()
                            .clickable { q = wd; doSearch(wd) }.padding(horizontal = 16.dp, vertical = 8.dp))
                    }
                }
            }
        } else {
            LazyColumn {
                items(results.size) { i -> SongRow(results[i], i, results) }
            }
        }
    }
}

@Composable
fun SectionCard(title: String, sub: String, brush: Brush, onClick: () -> Unit) {
    Row(
        Modifier.padding(horizontal = 16.dp, vertical = 6.dp).fillMaxWidth().height(72.dp)
            .clip(RoundedCornerShape(16.dp)).background(brush).clickable(onClick = onClick)
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.weight(1f))
        Text(sub, color = Color.White.copy(alpha = .85f), fontSize = 12.sp)
    }
}

@Composable
fun LibraryScreen(onOpenPlaylist: (String) -> Unit) {
    var showCreate by remember { mutableStateOf(false) }
    val favs by Store.favorites.collectAsState()
    val his by Store.history.collectAsState()
    val pls by Store.playlists.collectAsState()
    LazyColumn(Modifier.fillMaxSize()) {
        item {
            Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("我的音乐", color = C.text, fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                GradientButton("新建歌单") { showCreate = true }
            }
        }
        item { SectionCard("我喜欢的音乐", "${favs.size} 首", accent()) { if (favs.isNotEmpty()) PlayerHolder.play(favs, 0) } }
        item { SectionCard("最近播放", "${his.size} 首", Brush.horizontalGradient(listOf(C.pink, C.primary))) { if (his.isNotEmpty()) PlayerHolder.play(his, 0) } }
        item { Text("自建歌单", color = C.text, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(16.dp)) }
        items(pls.keys.toList()) { name ->
            val list = pls[name] ?: emptyList()
            Row(
                Modifier.fillMaxWidth().clickable { onOpenPlaylist(name) }.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(46.dp).clip(RoundedCornerShape(12.dp)).background(accent()), contentAlignment = Alignment.Center) {
                    Text(list.size.toString(), color = Color.White, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(12.dp))
                Text(name, color = C.text, fontSize = 15.sp, modifier = Modifier.weight(1f))
                Text("${list.size} 首", color = C.sub, fontSize = 12.sp)
            }
        }
    }
    if (showCreate) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreate = false },
            containerColor = C.card,
            title = { Text("新建歌单", color = C.text) },
            text = { OutlinedTextField(name, { name = it }, placeholder = { Text("歌单名称", color = C.sub) }, singleLine = true, colors = tfColors()) },
            confirmButton = { TextButton({ Store.createPlaylist(name); showCreate = false }) { Text("创建", color = C.cyan) } },
            dismissButton = { TextButton({ showCreate = false }) { Text("取消", color = C.sub) } }
        )
    }
}

@Composable
fun PlaylistScreen(name: String, onBack: () -> Unit) {
    val pls by Store.playlists.collectAsState()
    val list = pls[name] ?: emptyList()
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("返回", color = C.cyan, fontSize = 15.sp, modifier = Modifier.clickable(onClick = onBack))
            Spacer(Modifier.width(16.dp))
            Text(name, color = C.text, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        }
        LazyColumn {
            items(list.size) { i -> SongRow(list[i], i, list) }
        }
    }
}

@Composable
fun SettingsScreen() {
    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("设置", color = C.text, fontSize = 24.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 8.dp))
        }
        item {
            Box(Modifier.glass(C.card.copy(alpha = 0.78f), RoundedCornerShape(18.dp))) {
                Column(Modifier.fillMaxWidth().padding(16.dp)) {
                    Text("壁纸设置", color = C.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    WallpaperSettings(false)
                }
            }
        }
        item {
            Box(Modifier.glass(C.card.copy(alpha = 0.78f), RoundedCornerShape(18.dp))) {
                Column(Modifier.fillMaxWidth().padding(16.dp)) {
                    Text("悬浮歌词样式", color = C.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    FloatLyricStyle()
                }
            }
        }
        item {
            Box(Modifier.glass(C.card.copy(alpha = 0.78f), RoundedCornerShape(18.dp))) {
                Column(Modifier.fillMaxWidth().padding(16.dp)) {
                    Text("关于", color = C.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text("蛋蛋音乐 v1.0 · 纯代码绘制的极简播放器", color = C.sub, fontSize = 13.sp)
                }
            }
        }
    }
}
