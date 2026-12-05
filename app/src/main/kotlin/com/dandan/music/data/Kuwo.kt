package com.dandan.music.data

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Base64

/** 酷我 mobi.s 参数加密（DES 变体），常量表提取自官方 App 的 Java 实现 */
object Des {
    private val KEY = "ylzsxkwm".toByteArray()
    val IP = intArrayOf(57, 49, 41, 33, 25, 17, 9, 1, 59, 51, 43, 35, 27, 19, 11, 3, 61, 53, 45, 37, 29, 21, 13, 5, 63, 55, 47, 39, 31, 23, 15, 7, 56, 48, 40, 32, 24, 16, 8, 0, 58, 50, 42, 34, 26, 18, 10, 2, 60, 52, 44, 36, 28, 20, 12, 4, 62, 54, 46, 38, 30, 22, 14, 6)
    val IPi = intArrayOf(39, 7, 47, 15, 55, 23, 63, 31, 38, 6, 46, 14, 54, 22, 62, 30, 37, 5, 45, 13, 53, 21, 61, 29, 36, 4, 44, 12, 52, 20, 60, 28, 35, 3, 43, 11, 51, 19, 59, 27, 34, 2, 42, 10, 50, 18, 58, 26, 33, 1, 41, 9, 49, 17, 57, 25, 32, 0, 40, 8, 48, 16, 56, 24)
    val SH = intArrayOf(1, 1, 2, 2, 2, 2, 2, 2, 1, 2, 2, 2, 2, 2, 2, 1)
    val WRAP = intArrayOf(0, 1048577, 3145731)
    val E = intArrayOf(31, 0, 1, 2, 3, 4, -1, -1, 3, 4, 5, 6, 7, 8, -1, -1, 7, 8, 9, 10, 11, 12, -1, -1, 11, 12, 13, 14, 15, 16, -1, -1, 15, 16, 17, 18, 19, 20, -1, -1, 19, 20, 21, 22, 23, 24, -1, -1, 23, 24, 25, 26, 27, 28, -1, -1, 27, 28, 29, 30, 31, 30, -1, -1)
    val PC1 = intArrayOf(56, 48, 40, 32, 24, 16, 8, 0, 57, 49, 41, 33, 25, 17, 9, 1, 58, 50, 42, 34, 26, 18, 10, 2, 59, 51, 43, 35, 62, 54, 46, 38, 30, 22, 14, 6, 61, 53, 45, 37, 29, 21, 13, 5, 60, 52, 44, 36, 28, 20, 12, 4, 27, 19, 11, 3)
    val PC2 = intArrayOf(13, 16, 10, 23, 0, 4, -1, -1, 2, 27, 14, 5, 20, 9, -1, -1, 22, 18, 11, 3, 25, 7, -1, -1, 15, 6, 26, 19, 12, 1, -1, -1, 40, 51, 30, 36, 46, 54, -1, -1, 29, 39, 50, 44, 32, 47, -1, -1, 43, 48, 38, 55, 33, 52, -1, -1, 45, 41, 49, 35, 28, 31, -1, -1)
    val P = intArrayOf(15, 6, 19, 20, 28, 11, 27, 16, 0, 14, 22, 25, 4, 17, 30, 9, 1, 7, 23, 13, 31, 26, 2, 8, 18, 12, 29, 5, 21, 10, 3, 24)
    val S = arrayOf(
        intArrayOf(14, 4, 3, 15, 2, 13, 5, 3, 13, 14, 6, 9, 11, 2, 0, 5, 4, 1, 10, 12, 15, 6, 9, 10, 1, 8, 12, 7, 8, 11, 7, 0, 0, 15, 10, 5, 14, 4, 9, 10, 7, 8, 12, 3, 13, 1, 3, 6, 15, 12, 6, 11, 2, 9, 5, 0, 4, 2, 11, 14, 1, 7, 8, 13),
        intArrayOf(15, 0, 9, 5, 6, 10, 12, 9, 8, 7, 2, 12, 3, 13, 5, 2, 1, 14, 7, 8, 11, 4, 0, 3, 14, 11, 13, 6, 4, 1, 10, 15, 3, 13, 12, 11, 15, 3, 6, 0, 4, 10, 1, 7, 8, 4, 11, 14, 13, 8, 0, 6, 2, 15, 9, 5, 7, 1, 10, 12, 14, 2, 5, 9),
        intArrayOf(10, 13, 1, 11, 6, 8, 11, 5, 9, 4, 12, 2, 15, 3, 2, 14, 0, 6, 13, 1, 3, 15, 4, 10, 14, 9, 7, 12, 5, 0, 8, 7, 13, 1, 2, 4, 3, 6, 12, 11, 0, 13, 5, 14, 6, 8, 15, 2, 7, 10, 8, 15, 4, 9, 11, 5, 9, 0, 14, 3, 10, 7, 1, 12),
        intArrayOf(7, 10, 1, 15, 0, 12, 11, 5, 14, 9, 8, 3, 9, 7, 4, 8, 13, 6, 2, 1, 6, 11, 12, 2, 3, 0, 5, 14, 10, 13, 15, 4, 13, 3, 4, 9, 6, 10, 1, 12, 11, 0, 2, 5, 0, 13, 14, 2, 8, 15, 7, 4, 15, 1, 10, 7, 5, 6, 12, 11, 3, 8, 9, 14),
        intArrayOf(2, 4, 8, 15, 7, 10, 13, 6, 4, 1, 3, 12, 11, 7, 14, 0, 12, 2, 5, 9, 10, 13, 0, 3, 1, 11, 15, 5, 6, 8, 9, 14, 14, 11, 5, 6, 4, 1, 3, 10, 2, 12, 15, 0, 13, 2, 8, 5, 11, 8, 0, 15, 7, 14, 9, 4, 12, 7, 10, 9, 1, 13, 6, 3),
        intArrayOf(12, 9, 0, 7, 9, 2, 14, 1, 10, 15, 3, 4, 6, 12, 5, 11, 1, 14, 13, 0, 2, 8, 7, 13, 15, 5, 4, 10, 8, 3, 11, 6, 10, 4, 6, 11, 7, 9, 0, 6, 4, 2, 13, 1, 9, 15, 3, 8, 15, 3, 1, 14, 12, 5, 11, 0, 2, 12, 14, 7, 5, 10, 8, 13),
        intArrayOf(4, 1, 3, 10, 15, 12, 5, 0, 2, 11, 9, 6, 8, 7, 6, 9, 11, 4, 12, 15, 0, 3, 10, 5, 14, 13, 7, 8, 13, 14, 1, 2, 13, 6, 14, 9, 4, 1, 2, 14, 11, 13, 5, 0, 1, 10, 8, 3, 0, 11, 3, 5, 9, 4, 15, 2, 7, 8, 12, 15, 10, 7, 6, 12),
        intArrayOf(13, 7, 10, 0, 6, 9, 5, 15, 8, 4, 3, 10, 11, 14, 12, 5, 2, 11, 9, 6, 15, 12, 0, 3, 4, 1, 14, 13, 1, 2, 7, 8, 1, 2, 12, 15, 10, 4, 0, 3, 13, 14, 6, 9, 7, 8, 9, 6, 15, 1, 5, 12, 3, 10, 14, 5, 8, 7, 11, 0, 4, 13, 2, 11)
    )

    private fun perm(t: IntArray, x: Long): Long {
        var r = 0L
        for (i in t.indices) {
            val p = t[i]
            if (p >= 0 && ((x ushr p) and 1L) == 1L) r = r or (1L shl i)
        }
        return r
    }

    private val rk: List<Long> by lazy {
        var k = 0L
        for (i in 0 until 8) k = k or ((KEY[i].toLong() and 0xFF) shl (i * 8))
        var m = perm(PC1, k)
        val out = ArrayList<Long>(16)
        for (i in 0 until 16) {
            val s = SH[i]
            val w = WRAP[s].toLong()
            m = ((((m and w.inv()) and -1L) ushr s) or ((w and m) shl (28 - s))) and -1L
            out.add(perm(PC2, m))
        }
        out
    }

    private fun block(j: Long): Long {
        val x = perm(IP, j)
        var L = x and 0xFFFFFFFFL
        var R = (x ushr 32) and 0xFFFFFFFFL
        for (i in 0 until 16) {
            val t = perm(E, R) xor rk[i]
            val b = IntArray(8) { ((t ushr (it * 8)) and 0xFF).toInt() }
            var s = 0L
            for (k in 7 downTo 0) s = (s shl 4) or S[k][b[k]].toLong()
            val n = L xor perm(P, s)
            L = R
            R = n
        }
        return perm(IPi, (L shl 32) or R)
    }

    fun encrypt(text: String): String {
        val b = text.toByteArray()
        val n = b.size
        val full = n / 8
        val tail = n % 8
        val out = ByteArray((full + 1) * 8)
        var o = 0
        for (i in 0..full) {
            var v = 0L
            val base = i * 8
            val cnt = if (i < full) 8 else tail
            for (j in 0 until cnt) v = v or ((b[base + j].toLong() and 0xFF) shl (j * 8))
            val c = block(v)
            for (j in 0 until 8) out[o++] = ((c ushr (j * 8)) and 0xFF).toByte()
        }
        return Base64.getEncoder().encodeToString(out)
    }
}

object KuwoApi {
    private const val UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Chrome/120.0 Safari/537.36"
    private const val MUA = "Mozilla/5.0 (iPhone; CPU iPhone OS 16_0 like Mac OS X) AppleWebKit/605.1.15 Mobile/15E148"

    fun get(url: String, ua: String = UA): String {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 15000
        c.readTimeout = 15000
        c.setRequestProperty("User-Agent", ua)
        return c.inputStream.bufferedReader().use { it.readText() }
    }

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

    private fun mobi(rid: String, br: Int, fmt: String = "aac"): Pair<String, String>? {
        return runCatching {
            val q = Des.encrypt(PARAM.format(br, fmt, rid))
            val body = get("http://nmobi.kuwo.cn/mobi.s?f=kuwo&q=" + enc(q), "kuwo/4.3.0.8")
            val u = body.lineSequence().firstOrNull { it.startsWith("url=") }?.substring(4)?.trim()
            val bt = body.lineSequence().firstOrNull { it.startsWith("bitrate=") }?.substring(8)?.trim()
            if (u.isNullOrEmpty()) null else u to (bt ?: "")
        }.getOrNull()
    }

    private fun anti(rid: String): String? {
        return runCatching {
            val body = get("http://antiserver.kuwo.cn/anti.s?type=convert_url&format=mp3&response=url&rid=MUSIC_$rid")
            body.trim().takeIf { it.startsWith("http") }
        }.getOrNull()
    }

    fun playUrl(rid: String, br: Int = 48): String {
        // ① 与实测脚本一致：mobi.s 优先（br=48 aac 出 m4a 直链），bitrate=0 表示无流
        for (b in intArrayOf(br, 48, 128)) {
            val r = mobi(rid, b) ?: continue
            val bt = r.second.toIntOrNull() ?: 0
            if (bt <= 6) continue  // bitrate=6 是防盗链提示音"该资源无法播放"，绝不能播
            return r.first
        }
        // ② 兜底: anti.s
        anti(rid)?.let { return it }
        for (f in listOf("aac", "mp3")) {
            runCatching {
                val u = get("http://antiserver.kuwo.cn/anti.s?type=convert_url&format=$f&response=url&rid=MUSIC_$rid").trim()
                if (u.startsWith("http")) return u
            }
        }
        throw IllegalStateException("无播放地址（可能是VIP歌曲）")
    }

    private const val PARAM = "user=0&android_id=0&prod=kwplayerhd_ar_4.3.0.8&corp=kuwo&vipver=4.3.0.8&source=kwplayerhd_ar_4.3.0.8_tianbao_T1A_qirui.apk&notrace=0&type=convert_url2&br=%s&format=%s&sig=0&rid=%s&priority=bitrate&loginUid=0&network=WIFI&loginSid=0&mode=down"

    private val objRe = Regex("""\{[^{}]*DC_TARGETID[^{}]*\}""")
    private val kvRe = Regex("""(\w+):\s*(?:'((?:[^'\\]|\\.)*)'|"((?:[^"\\]|\\.)*)"|(\d+))""")
    private val lrcRe = Regex("""\[(\d{1,2}):(\d{1,2})(?:[.:](\d{1,3}))?\](.*)""")

    /** 封面取值：hts_MVPIC(完整地址) > MVPIC(补域名) > 旧 album 字段(图床多已失效) */
    fun coverOf(o: JSONObject): String {
        o.optString("hts_MVPIC", "").takeIf { it.startsWith("http") }?.let { return it }
        val mv = o.optString("MVPIC", "").trim()
        if (mv.startsWith("http")) return mv
        if (mv.isNotEmpty()) return "https://img3.kuwo.cn/wmvpic/" + mv.removePrefix("/")
        val alb = o.optString("web_albumpic_short", "").trim()
        return when {
            alb.startsWith("http") -> alb
            alb.startsWith("//") -> "https:" + alb
            alb.isNotEmpty() -> "https://img1.kuwo.cn/star/starheads/" + alb.removePrefix("/")
            else -> ""
        }
    }

    fun search(q: String, page: Int = 0): List<Song> {
        val url = "http://search.kuwo.cn/r.s?all=" + enc(q) +
            "&ft=music&client=kt&mobi=1&vipver=1&pn=" + (page * 30) + "&rn=30&rformat=json&encoding=utf8"
        val txt = get(url)
        return runCatching {
            val arr = JSONObject(txt).optJSONArray("abslist") ?: return emptyList()
            val out = ArrayList<Song>(arr.length())
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                var rid = o.optString("MUSICRID", "").replace("MUSIC_", "")
                if (rid.isEmpty() || !rid.all { it.isDigit() }) rid = o.optString("DC_TARGETID", "")
                if (rid.isEmpty() || !rid.all { it.isDigit() }) continue
                if (rid.isEmpty()) continue
                val pic = coverOf(o)
                out.add(Song(rid, o.optString("SONGNAME", ""), o.optString("ARTIST", ""), o.optString("ALBUM", ""), pic,
                    o.optString("DURATION", "0").toLongOrNull()?.times(1000) ?: 0L))
            }
            out
        }.getOrDefault(emptyList())
    }

    private fun clean(s: String): String =
        Regex("""\\u([0-9a-fA-F]{4})""").replace(s) { String(Character.toChars(it.groupValues[1].toInt(16))) }
            .replace(Regex("""\s+"""), " ").trim()

    private val tagRe = Regex("""\[\d{1,2}:\d{2}(?:[.:]\d{1,3})?]""")

    fun parseLrc(text: String): List<LyricLine> {
        val out = ArrayList<LyricLine>()
        runCatching {
            val root = JSONObject(text)
            val d = root.optJSONObject("data")
            // 逐字歌词：新接口 lyricContent，每行带 times 数组
            d?.optJSONArray("lyricContent")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val txt = tagRe.replace(o.optString("lineLyric"), "").trim()
                    if (txt.isEmpty()) continue
                    val wt = ArrayList<Long>()
                    o.optJSONArray("times")?.let { ts ->
                        for (j in 0 until ts.length()) wt.add((ts.optDouble(j, -1.0) * 1000).toLong())
                    }
                    val times = wt.filter { it >= 0 }.sorted()
                    out.add(LyricLine(if (times.isEmpty()) 0L else times.first(), txt, times))
                }
            }
            // 回退普通歌词
            if (out.isEmpty()) d?.optJSONArray("lrclist")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val txt = tagRe.replace(o.optString("lineLyric"), "").trim()
                    val t = (o.optDouble("time", 0.0) * 1000).toLong()
                    if (txt.isNotEmpty()) out.add(LyricLine(t, txt))
                }
            }
        }
        out.sortBy { it.time }
        return out
    }

    fun songInfo(rid: String): SongInfo {
        return runCatching {
            val body = get("http://m.kuwo.cn/newh5/singles/songinfoandlrc?musicId=$rid&httpsStatus=1")
            val root = JSONObject(body)
            val data = root.optJSONObject("data") ?: return SongInfo("", "", "", emptyList())
            val si = data.optJSONObject("songinfo")
            SongInfo(si?.optString("pic") ?: "", si?.optString("songName") ?: "", si?.optString("artist") ?: "", parseLrc(body))
        }.getOrDefault(SongInfo("", "", "", emptyList()))
    }

    private val urlRe = Regex("""https?://[\w\-._~:/?#\[\]@!$&'()*+,;=%]+""")

    fun parseShare(text: String): ParsedShare {
        val m = urlRe.find(text) ?: throw IllegalStateException("没有在输入里找到链接，请粘贴抖音的完整分享文案")
        val link = m.value.dropLastWhile { it in "),.;，。" }
        val errs = ArrayList<String>()
        // 一级：sco1 聚合解析
        runCatching {
            val root = JSONObject(get("https://api.sco1.cn/Interface/ParseAll/?url=" + enc(link), MUA))
            if (!root.optBoolean("success")) throw IllegalStateException(root.optString("message", "上游解析失败"))
            val d = root.optJSONObject("data") ?: throw IllegalStateException("解析结果为空")
            val r = ParsedShare(
                type = d.optString("type") + (if (d.optString("platform").isNotEmpty()) " · " + d.optString("platform") else ""),
                title = d.optString("title"), cover = d.optString("cover"),
                video = d.optString("video"),
                images = d.optJSONArray("images")?.let { a -> (0 until a.length()).map { a.getString(it) } } ?: emptyList()
            )
            if (r.video.isNotEmpty() || r.images.isNotEmpty()) return r
            errs.add("sco1: 结果缺 video/images")
        }.onFailure { errs.add("sco1: ${it.message}") }
        // 二级：直接抓分享页，正则提 playAddr / 图集 URL
        runCatching {
            val html = get(link, MUA)
            val vRe = Regex(""""playAddr"?\s*[:=]\s*\[?\s*\{[^}]*?"src"?\s*[:=]\s*"(https?://[^"]+)"""")
            val vm = vRe.find(html)
            val imgs = Regex(""(https?://[^"\s]+(?:tos-cn[^"\s]*|\.jpe?g|\.png|\.webp))""", RegexOption.IGNORECASE)
                .findAll(html).map { it.groupValues[1] }.filter { "playAddr" !in it }.distinct().take(9).toList()
            if (vm != null || imgs.isNotEmpty()) {
                // 三级跳转地址顺手刷新 cover
                return ParsedShare(type = "视频 · 抖音", title = Regex("""<title>([^<]*)""").find(html)?.groupValues?.get(1) ?: "抖音分享",
                    cover = imgs.firstOrNull() ?: "", video = vm?.groupValues?.get(1) ?: "", images = if (vm == null) imgs else emptyList())
            }
            errs.add("share-page: 未提取到播放地址")
        }.onFailure { errs.add("share-page: ${it.message}") }
        throw IllegalStateException("解析失败：" + errs.joinToString("；"))
    }
}
