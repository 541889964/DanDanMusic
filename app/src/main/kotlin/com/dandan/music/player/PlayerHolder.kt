package com.dandan.music.player

import android.content.Context
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.dandan.music.data.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

object PlayerHolder {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    lateinit var player: ExoPlayer private set
    val queue = MutableStateFlow<List<Song>>(emptyList())
    val index = MutableStateFlow(-1)
    val playing = MutableStateFlow(false)
    val position = MutableStateFlow(0L)
    val duration = MutableStateFlow(0L)
    val lyrics = MutableStateFlow<List<LyricLine>>(emptyList())
    val loopMode = MutableStateFlow(0) // 0列表 1单曲 2随机
    val error = MutableStateFlow("")
    private var loadJob: Job? = null

    val current: Song? get() = queue.value.getOrNull(index.value)

    fun init(ctx: Context) {
        if (::player.isInitialized) return
        player = ExoPlayer.Builder(ctx)
            .setAudioAttributes(AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(), true)
            .setHandleAudioBecomingNoisy(true)
            .build()
        player.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(p: Boolean) { playing.value = p }
            override fun onPlaybackStateChanged(s: Int) { if (s == Player.STATE_ENDED) onEnded() }
            override fun onPlayerError(e: PlaybackException) { error.value = "播放出错: " + e.errorCodeName }
        })
        scope.launch {
            while (isActive) {
                if (player.isPlaying) {
                    position.value = player.currentPosition
                    if (player.duration > 0) duration.value = player.duration
                }
                delay(200)
            }
        }
    }

    private fun onEnded() { if (loopMode.value == 1) { player.seekTo(0); player.play() } else next() }

    fun play(list: List<Song>, i: Int) { queue.value = list; index.value = i; load() }
    fun next() {
        val q = queue.value
        if (q.isEmpty()) return
        index.value = if (loopMode.value == 2) {
            var r = (0 until q.size).random()
            if (q.size > 1 && r == index.value) r = (r + 1) % q.size
            r
        } else (index.value + 1) % q.size
        load()
    }
    fun prev() {
        val q = queue.value
        if (q.isEmpty()) return
        index.value = if (index.value - 1 < 0) q.size - 1 else index.value - 1
        load()
    }
    fun toggle() { if (player.isPlaying) player.pause() else player.play() }
    fun seek(ms: Long) { player.seekTo(ms); position.value = ms }
    fun cycleLoop() { loopMode.value = (loopMode.value + 1) % 3 }

    private fun load() {
        val s = current ?: return
        loadJob?.cancel()
        position.value = 0
        duration.value = s.duration
        lyrics.value = emptyList()
        error.value = ""
        loadJob = scope.launch {
            try {
                val url = withContext(Dispatchers.IO) { KuwoApi.playUrl(s.id, Store.quality.value) }
                val info = withContext(Dispatchers.IO) { runCatching { KuwoApi.songInfo(s.id) }.getOrDefault(SongInfo("", "", "", emptyList())) }
                lyrics.value = info.lyrics
                // 封面与歌名回填：搜索接口漏封面时，用详情接口的高清图补上
                if (info.pic.isNotEmpty() && s.pic.isEmpty()) {
                    val q = queue.value.toMutableList()
                    q[index.value] = s.copy(pic = info.pic, name = if (s.name.isEmpty()) info.name else s.name)
                    queue.value = q
                }
                Store.addHistory(s)
                player.setMediaItem(MediaItem.fromUri(url))
                player.prepare()
                player.play()
            } catch (e: Exception) {
                if (e !is CancellationException) error.value = "加载失败: " + e.message
            }
        }
    }
}
