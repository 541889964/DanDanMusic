package com.dandan.music.data

import android.os.Environment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

object Downloader {

    private val badChars = Regex("""[\\/:*?"<>|\r\n]+""")
    private const val UA = "Mozilla/5.0 (Linux; Android 12) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0 Mobile Safari/537.36"

    private fun safeName(name: String): String =
        badChars.replace(name, "_").take(60).ifEmpty { "download" }

    private fun extOf(ct: String): String = when {
        ct.contains("video") -> ".mp4"
        ct.contains("jpeg") || ct.contains("jpg") -> ".jpg"
        ct.contains("png") -> ".png"
        ct.contains("mp4") -> ".m4a"
        ct.contains("audio") || ct.contains("mpeg") -> ".mp3"
        else -> ""
    }

    /** 返回保存后的文件路径，onProgress 回调 0-100 */
    suspend fun download(url: String, name: String, onProgress: (Int) -> Unit = {}): String = withContext(Dispatchers.IO) {
        val con = URL(url).openConnection() as HttpURLConnection
        con.connectTimeout = 30000
        con.readTimeout = 30000
        con.setRequestProperty("User-Agent", UA)
        if (con.responseCode >= 400) throw IllegalStateException("upstream ${con.responseCode}")
        val ct = con.contentType ?: "application/octet-stream"
        val ext = extOf(ct)
        var base = safeName(name)
        if (ext.isNotEmpty() && base.lowercase().endsWith(ext)) base = base.dropLast(ext.length)
        val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS).resolve("DanDanMusic")
        dir.mkdirs()
        var target = File(dir, base + ext)
        var i = 1
        while (target.exists()) { target = File(dir, "${base}_$i$ext"); i++ }

        val total = con.contentLength
        var done = 0L
        con.inputStream.use { ins ->
            target.outputStream().use { out ->
                val buf = ByteArray(256 * 1024)
                while (true) {
                    val n = ins.read(buf)
                    if (n < 0) break
                    out.write(buf, 0, n)
                    done += n
                    if (total > 0) onProgress((done * 100 / total).toInt())
                }
            }
        }
        con.disconnect()
        onProgress(100)
        target.absolutePath
    }
}
