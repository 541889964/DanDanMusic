package com.dandan.music.data

data class Song(val id: String, val name: String, val artist: String, val album: String = "", val pic: String = "", val duration: Long = 0)
data class LyricLine(val time: Long, val text: String, val words: List<Long> = emptyList())
data class SongInfo(val pic: String, val name: String, val artist: String, val lyrics: List<LyricLine>)

object LyricUtil {
    fun index(ls: List<LyricLine>, pos: Long): Int {
        var r = -1
        for (i in ls.indices) { if (ls[i].time <= pos) r = i else break }
        return r
    }
}

val HOT_WORDS = listOf("热门", "抖音热歌", "轻音乐", "粤语金曲", "经典老歌", "民谣", "摇滚", "电子", "周杰伦", "邓紫棋", "陈奕迅", "林俊杰", "薛之谦", "Taylor Swift")

fun fmtTime(ms: Long): String {
    val s = ms / 1000
    return "%02d:%02d".format(s / 60, s % 60)
}

data class ParsedShare(
    val type: String = "",
    val title: String = "",
    val cover: String = "",
    val video: String = "",
    val images: List<String> = emptyList()
)
