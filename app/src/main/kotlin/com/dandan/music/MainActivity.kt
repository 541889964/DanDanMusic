package com.dandan.music

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.content.res.Configuration
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.dandan.music.data.Store
import com.dandan.music.lyrics.FloatLyricService
import com.dandan.music.player.PlayerHolder
import com.dandan.music.ui.*

class MainActivity : ComponentActivity() {
    private val permLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) {}
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Store.init(this)
        com.dandan.music.ui.Wallpaper.init(this)
        PlayerHolder.init(this)
        if (Build.VERSION.SDK_INT >= 33) permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        startService(Intent(this, com.dandan.music.player.MusicService::class.java))
        setContent {
            val cfg = androidx.compose.ui.platform.LocalConfiguration.current
            com.dandan.music.ui.AppWallpaper(cfg.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE) { App() }
        }
    }
}

@Composable
fun App() {
    var tab by remember { mutableStateOf(0) }
    var showPlayer by remember { mutableStateOf(false) }
    var playlistOpen by remember { mutableStateOf<String?>(null) }
    var videoUrl by remember { mutableStateOf<String?>(null) }
    var showLyric by remember { mutableStateOf(FloatLyricService.running) }
    var clipToast by remember { mutableStateOf<String?>(null) }
    var pendingParse by remember { mutableStateOf<String?>(null) }
    var lastClip by remember { mutableStateOf("") }
    var clipText by remember { mutableStateOf<String?>(null) }
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val cur by PlayerHolder.index.collectAsState()
    val queue by PlayerHolder.queue.collectAsState()
    val playing by PlayerHolder.playing.collectAsState()
    val pos by PlayerHolder.position.collectAsState()
    val song = queue.getOrNull(cur)
    androidx.compose.runtime.LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(1500)
            val clip = runCatching {
                val cm = ctx.getSystemService(android.content.ClipboardManager::class.java)
                cm?.primaryClip?.getItemAt(0)?.coerceToText(ctx)?.toString()
            }.getOrNull() ?: continue
            if (clip != null && clip.length in 4..300 && clip != pendingParse && clip != lastClip) {
                val urlRe = Regex("https?://[\\w\\-._~:/?#\\[\\]@!$&'()*+,;=%]+")
                if (urlRe.containsMatchIn(clip)) { lastClip = clip; pendingParse = clip }
            }
        }
    }

    Box(Modifier.fillMaxSize().background(C.bg)) {
        pendingParse?.let { clip ->
            AlertDialog(onDismissRequest = { pendingParse = null },
                containerColor = C.card,
                title = { Text("检测到分享链接", color = C.text, fontWeight = FontWeight.Bold) },
                text = { Text("是否解析剪贴板中的链接？", color = C.sub, fontSize = 14.sp) },
                confirmButton = { TextButton(onClick = { clipText = clip; pendingParse = null; tab = 2 }) { Text("解析", color = C.cyan) } },
                dismissButton = { TextButton(onClick = { pendingParse = null }) { Text("取消", color = C.sub) } })
        }
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Box(Modifier.weight(1f)) {
                AnimatedContent(targetState = playlistOpen ?: tab, transitionSpec = {
                    (slideInHorizontally(tween(280)) { it / 4 } + fadeIn(tween(280))) togetherWith
                        (slideOutHorizontally(tween(280)) { -it / 4 } + fadeOut(tween(280)))
                }, label = "page") { t ->
                    when (t) {
                        is String -> PlaylistScreen(t) { playlistOpen = null }
                        0 -> SearchScreen()
                        1 -> LibraryScreen { playlistOpen = it }
                        2 -> VideoScreen(clipText) { clipText = null; videoUrl = it }
                        else -> SettingsScreen()
                    }
                }
                // 迷你播放条
                if (song != null) {
                    MiniBar(song, playing, pos, Modifier.align(Alignment.BottomCenter).clickable { showPlayer = true })
                }
            }
            // 底部导航：全部代码绘制
            Row(Modifier.fillMaxWidth().glass().navigationBarsPadding().padding(vertical = 6.dp)) {
                listOf("搜索", "音乐库", "视频", "设置").forEachIndexed { i, label ->
                    val on = tab == i && playlistOpen == null
                    Column(Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).clickable { playlistOpen = null; tab = i }.padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        NavIcon(i, on)
                        Spacer(Modifier.height(3.dp))
                        Text(label, color = if (on) C.cyan else C.sub, fontSize = 11.sp)
                    }
                }
            }
        }
        // 全屏播放页
        AnimatedVisibility(visible = showPlayer, enter = slideInVertically(tween(320)) { it } + fadeIn(tween(320)),
            exit = slideOutVertically(tween(320)) { it } + fadeOut(tween(320))) {
            PlayerScreen { showPlayer = false }
        }
        // 悬浮歌词开关
        Text(if (showLyric) "歌词开" else "歌词关", color = if (showLyric) C.cyan else C.sub, fontSize = 11.sp,
            modifier = Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(end = 12.dp, top = 8.dp)
                .clip(RoundedCornerShape(16.dp)).glass().clickable {
                    showLyric = !showLyric
                    if (showLyric) {
                        if (android.provider.Settings.canDrawOverlays(ctx)) ctx.startService(Intent(ctx, FloatLyricService::class.java))
                        else ctx.startActivity(Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION, android.net.Uri.parse("package:" + ctx.packageName)))
                    } else ctx.stopService(Intent(ctx, FloatLyricService::class.java))
                }.padding(horizontal = 14.dp, vertical = 8.dp))
    }
    videoUrl?.let { VideoDialog(it) { videoUrl = null } }
}

@Composable
private fun NavIcon(i: Int, on: Boolean) {
    val c = if (on) C.cyan else C.sub
    androidx.compose.foundation.Canvas(Modifier.size(22.dp)) {
        when (i) {
            0 -> { // 放大镜
                drawCircle(c, size.minDimension * 0.32f, androidx.compose.ui.geometry.Offset(size.width * 0.42f, size.height * 0.42f), style = androidx.compose.ui.graphics.drawscope.Stroke(2.5f))
                drawLine(c, androidx.compose.ui.geometry.Offset(size.width * 0.65f, size.height * 0.65f), androidx.compose.ui.geometry.Offset(size.width * 0.92f, size.height * 0.92f), 3f, androidx.compose.ui.graphics.StrokeCap.Round)
            }
            1 -> { // 音符
                drawLine(c, androidx.compose.ui.geometry.Offset(size.width * 0.62f, size.height * 0.12f), androidx.compose.ui.geometry.Offset(size.width * 0.62f, size.height * 0.68f), 2.8f, androidx.compose.ui.graphics.StrokeCap.Round)
                drawLine(c, androidx.compose.ui.geometry.Offset(size.width * 0.62f, size.height * 0.12f), androidx.compose.ui.geometry.Offset(size.width * 0.9f, size.height * 0.22f), 2.8f, androidx.compose.ui.graphics.StrokeCap.Round)
                drawCircle(c, size.minDimension * 0.16f, androidx.compose.ui.geometry.Offset(size.width * 0.48f, size.height * 0.74f))
            }
            2 -> { // 播放三角
                val p = androidx.compose.ui.graphics.Path().apply {
                    moveTo(size.width * 0.3f, size.height * 0.14f)
                    lineTo(size.width * 0.86f, size.height * 0.5f)
                lineTo(size.width * 0.3f, size.height * 0.86f)
                    close()
                }
                drawPath(p, c)
            }
            else -> { // 齿轮
                drawCircle(c, size.minDimension * 0.22f, style = androidx.compose.ui.graphics.drawscope.Stroke(2.5f))
                for (a in 0 until 8) {
                    val ang = Math.toRadians(a * 45.0)
                    val r1 = size.minDimension * 0.3f
                    val r2 = size.minDimension * 0.45f
                    drawLine(c, androidx.compose.ui.geometry.Offset((size.width / 2 + r1 * Math.cos(ang)).toFloat(), (size.height / 2 + r1 * Math.sin(ang)).toFloat()),
                        androidx.compose.ui.geometry.Offset((size.width / 2 + r2 * Math.cos(ang)).toFloat(), (size.height / 2 + r2 * Math.sin(ang)).toFloat(),), 2.5f, androidx.compose.ui.graphics.StrokeCap.Round)
                }
            }
        }
    }
}

@Composable
fun MiniBar(song: com.dandan.music.data.Song, playing: Boolean, pos: Long, modifier: Modifier) {
    Row(modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)
        .glass(C.cardHi, RoundedCornerShape(18.dp)).padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically) {
            Vinyl(song.pic, playing, 40.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(song.name, color = C.text, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                LinearProgressIndicator(progress = { if (PlayerHolder.duration.value > 0) (pos.toFloat() / PlayerHolder.duration.value).coerceIn(0f, 1f) else 0f },
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp).height(3.dp), color = C.primary, trackColor = C.line)
            }
            Spacer(Modifier.width(10.dp))
            Text(if (playing) "暂停" else "播放", color = C.cyan, fontSize = 13.sp, modifier = Modifier.clickable { PlayerHolder.toggle() })
            Spacer(Modifier.width(12.dp))
            Text("下一首", color = C.sub, fontSize = 13.sp, modifier = Modifier.clickable { PlayerHolder.next() })
        }
}

@Composable
fun VideoDialog(url: String, onDismiss: () -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val player = remember { ExoPlayer.Builder(ctx).build().apply { setMediaItem(MediaItem.fromUri(url)); prepare(); play() } }
    DisposableEffect(Unit) { onDispose { player.release() } }
    AlertDialog(onDismissRequest = onDismiss, containerColor = Color.Black,
        confirmButton = { TextButton(onClick = onDismiss) { Text("关闭", color = C.cyan) } },
        text = {
            AndroidView(factory = { PlayerView(it).apply { this.player = player; useController = true } }, modifier = Modifier.fillMaxWidth().height(220.dp))
        })
}
