package com.dandan.music.ui

import android.content.Context
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.dandan.music.ui.C

object Wallpaper {
    private var ctx: Context? = null
    private val prefs by lazy { ctx!!.getSharedPreferences("wallpaper", Context.MODE_PRIVATE) }
    fun init(c: Context) { ctx = c }
    // type: ""无  "image"图片  "video"视频
    fun get(isLandscape: Boolean): Pair<String, String> =
        prefs.getString((if (isLandscape) "h_" else "v_") + "type", "")!! to
        prefs.getString((if (isLandscape) "h_" else "v_") + "uri", "")!!
    fun set(isLandscape: Boolean, type: String, uri: String) {
        prefs.edit().putString((if (isLandscape) "h_" else "v_") + "type", type)
            .putString((if (isLandscape) "h_" else "v_") + "uri", uri).apply()
    }
    // 遮罩浓度(%)：默认 35，可调 0~70，让壁纸真正透出来
    fun dimOf(isLandscape: Boolean): Int = prefs.getString((if (isLandscape) "h_" else "v_") + "type", "")!!.let {
        prefs.getInt((if (isLandscape) "h_" else "v_") + "dim", 35)
    }
    fun setDim(isLandscape: Boolean, v: Int) {
        prefs.edit().putInt((if (isLandscape) "h_" else "v_") + "dim", v.coerceIn(0, 70)).apply(); bump()
    }
    private val _rev = mutableStateOf(0)
    val rev: State<Int> = _rev
    fun bump() { _rev.value++ }
}

@Composable
fun AppWallpaper(isLandscape: Boolean, content: @Composable () -> Unit) {
    Wallpaper.rev.value
    val (type, uri) = Wallpaper.get(isLandscape)
    val dim = Wallpaper.dimOf(isLandscape) / 100f
    Box(Modifier.fillMaxSize()) {
        if (type == "image" && uri.isNotEmpty()) {
            AsyncImage(model = uri, contentDescription = null, contentScale = androidx.compose.ui.layout.ContentScale.Crop, modifier = Modifier.fillMaxSize())
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = dim)))
        } else if (type == "video" && uri.isNotEmpty()) {
            Box(Modifier.fillMaxSize()) { VideoWallpaper(uri) }
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = dim)))
        } else Box(Modifier.fillMaxSize().background(C.bg))
        content()
    }
}

@Composable
private fun VideoWallpaper(uri: String) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val player = remember(uri) {
        ExoPlayer.Builder(ctx).build().apply {
            setMediaItem(MediaItem.fromUri(uri)); repeatMode = ExoPlayer.REPEAT_MODE_ONE
            volume = 0f; prepare(); play()
        }
    }
    DisposableEffect(uri) { onDispose { player.release() } }
    AndroidView(factory = { PlayerView(it).apply { this.player = player; useController = false; resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM } }, modifier = Modifier.fillMaxSize())
}

@Composable
fun WallpaperSettings(isLandscape: Boolean) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val (type, uri) = Wallpaper.get(isLandscape)
    var rev by remember { mutableStateOf(0) }
    val pickImg = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.GetContent()) {
        if (it != null) { val dst = java.io.File(ctx.filesDir, if (isLandscape) "wp_h_img" else "wp_v_img"); ctx.contentResolver.openInputStream(it)!!.use { i -> dst.outputStream().use { o -> i.copyTo(o) } }; Wallpaper.set(isLandscape, "image", android.net.Uri.fromFile(dst).toString()); Wallpaper.bump() }
    }
    val pickVid = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.GetContent()) {
        if (it != null) { val dst = java.io.File(ctx.filesDir, if (isLandscape) "wp_h_vid" else "wp_v_vid"); ctx.contentResolver.openInputStream(it)!!.use { i -> dst.outputStream().use { o -> i.copyTo(o) } }; Wallpaper.set(isLandscape, "video", android.net.Uri.fromFile(dst).toString()); Wallpaper.bump() }
    }
    Column(Modifier.padding(top = 8.dp)) {
        Text("${if (isLandscape) "横屏" else "竖屏"}壁纸", color = C.text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        rev
        Text(if (type.isEmpty()) "当前：默认纯色" else "当前：${if (type == "image") "图片" else "动态视频"}", color = C.sub, fontSize = 12.sp, modifier = Modifier.padding(vertical = 6.dp))
        val dm = Wallpaper.dimOf(isLandscape)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("遮罩浓度", color = C.sub, fontSize = 12.sp, modifier = Modifier.padding(end = 4.dp))
            listOf(0, 20, 35, 55).forEach { v ->
                Text(if (v == dm) "●$v%" else "$v%", color = if (v == dm) C.cyan else C.sub, fontSize = 12.sp,
                    modifier = Modifier.padding(end = 4.dp).clickable { Wallpaper.setDim(isLandscape, v) }.padding(6.dp))
            }
        }
        Row {
            listOf("选图片" to { pickImg.launch("image/*") }, "选视频" to { pickVid.launch("video/*") },
                "恢复默认" to { Wallpaper.set(isLandscape, "", ""); Wallpaper.bump() }).forEach { (label, act) ->
                Text(label, color = C.cyan, fontSize = 13.sp, modifier = Modifier.padding(end = 10.dp)
                    .glass()
                    .clickable(onClick = act)
                    .padding(horizontal = 16.dp, vertical = 8.dp))
            }
        }
    }
}
