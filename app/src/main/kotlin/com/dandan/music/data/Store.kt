package com.dandan.music.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import org.json.JSONArray
import org.json.JSONObject

object Store {
    private lateinit var sp: SharedPreferences
    val favorites = MutableStateFlow<List<Song>>(emptyList())
    val history = MutableStateFlow<List<Song>>(emptyList())
    val words = MutableStateFlow<List<String>>(emptyList())
    val videoHistory = MutableStateFlow<List<String>>(emptyList())
    val playlists = MutableStateFlow<Map<String, List<Song>>>(emptyMap())
    val parseApi = MutableStateFlow("")
    val lyricSize = MutableStateFlow(34)
    val quality = MutableStateFlow(128)

    fun init(ctx: Context) {
        if (::sp.isInitialized) return
        sp = ctx.getSharedPreferences("store", Context.MODE_PRIVATE)
        favorites.value = decode(sp.getString("fav", "[]"))
        history.value = decode(sp.getString("his", "[]"))
        words.value = sp.getString("words", "")!!.split("|").filter { it.isNotBlank() }
        videoHistory.value = sp.getString("vhis", "")!!.split("\n").filter { it.isNotBlank() }
        val pl = LinkedHashMap<String, List<Song>>()
        runCatching {
            val o = JSONObject(sp.getString("pl", "{}")!!)
            o.keys().forEach { k -> pl[k] = decode(o.optString(k)) }
        }
        playlists.value = pl
        parseApi.value = sp.getString("api", "")!!
        lyricSize.value = sp.getInt("lsize", 34)
        quality.value = sp.getInt("q", 128)
    }

    private fun encode(l: List<Song>) = JSONArray().apply {
        l.forEach { s -> put(JSONObject().put("id", s.id).put("n", s.name).put("a", s.artist).put("al", s.album).put("p", s.pic).put("d", s.duration)) }
    }.toString()

    private fun decode(j: String?): List<Song> = try {
        val a = JSONArray(j ?: "[]")
        List(a.length()) { i -> val o = a.getJSONObject(i); Song(o.optString("id"), o.optString("n"), o.optString("a"), o.optString("al"), o.optString("p"), o.optLong("d")) }
    } catch (e: Exception) { emptyList() }

    fun isFav(s: Song) = favorites.value.any { it.id == s.id }
    fun toggleFav(s: Song) {
        favorites.value = if (isFav(s)) favorites.value.filter { it.id != s.id } else listOf(s) + favorites.value
        sp.edit().putString("fav", encode(favorites.value)).apply()
    }
    fun addHistory(s: Song) {
        history.value = (listOf(s) + history.value.filter { it.id != s.id }).take(100)
        sp.edit().putString("his", encode(history.value)).apply()
    }
    fun addWord(w: String) {
        words.value = (listOf(w) + words.value.filter { it != w }).take(20)
        sp.edit().putString("words", words.value.joinToString("|")).apply()
    }
    fun clearWords() { words.value = emptyList(); sp.edit().putString("words", "").apply() }
    fun addVideo(u: String) {
        videoHistory.value = (listOf(u) + videoHistory.value.filter { it != u }).take(30)
        sp.edit().putString("vhis", videoHistory.value.joinToString("\n")).apply()
    }
    private fun savePl() {
        val o = JSONObject()
        playlists.value.forEach { (k, v) -> o.put(k, encode(v)) }
        sp.edit().putString("pl", o.toString()).apply()
    }
    fun createPlaylist(name: String) {
        val n = name.trim()
        if (n.isNotBlank() && !playlists.value.containsKey(n)) { playlists.value = playlists.value + (n to emptyList()); savePl() }
    }
    fun addToPlaylist(name: String, s: Song) {
        val cur = playlists.value[name] ?: emptyList()
        if (cur.none { it.id == s.id }) { playlists.value = playlists.value + (name to (cur + s)); savePl() }
    }
    fun removeFromPlaylist(name: String, id: String) {
        playlists.value = playlists.value + (name to (playlists.value[name] ?: emptyList()).filter { it.id != id }); savePl()
    }
    fun deletePlaylist(name: String) { playlists.value = playlists.value - name; savePl() }
    fun setApi(v: String) { parseApi.value = v.trim(); sp.edit().putString("api", parseApi.value).apply() }
    fun setLyricSize(v: Int) { lyricSize.value = v; sp.edit().putInt("lsize", v).apply() }
    fun setQuality(v: Int) { quality.value = v; sp.edit().putInt("q", v).apply() }
}
