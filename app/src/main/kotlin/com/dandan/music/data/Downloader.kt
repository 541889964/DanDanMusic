package com.dandan.music.data

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

object Downloader {

    private val badChars = Regex("""[\\/:*?"<>|\r\n]+""")
    private const val UA = "Mozilla/5.0 (Linux; Android 12) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0 Mobile Safari/537.36"
    lateinit var ctx: Context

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

    private fun mimeOf(ext: String): String = when (ext) {
        ".mp4" -> "video/mp4"
        ".jpg" -> "image/jpeg"
        ".png" -> "image/png"
        ".m4a" -> "audio/mp4"
        else -> "audio/mpeg"
    }

    /** 返回保存后的位置描述，onProgress 回调 0-100 */
    suspend fun download(url: String, name: String, onProgress: (Int) -> Unit = {}): String = withContext(Dispatchers.IO) {
        val con = URL(url).openConnection() as HttpURLConnection
        con.connectTimeout = 30000
        con.readTimeout = 30000
        con.setRequestProperty("User-Agent", UA)
        if (con.responseCode >= 400) throw IllegalStateException("upstream ${con.responseCode}")
        val ct = con.contentType ?: "application/octet-stream"
        var ext = extOf(ct)
        if (ext.isEmpty()) ext = if (url.contains(".mp4")) ".mp4" else if (url.contains(".mp3")) ".mp3" else ""
        val mime = mimeOf(ext)
        var base = safeName(name)
        if (ext.isNotEmpty() && base.lowercase().endsWith(ext)) base = base.dropLast(ext.length)

        val relPath = Environment.DIRECTORY_DOWNLOADS + "/DanDanMusic"
        val cv = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, "$base$ext")
            put(MediaStore.MediaColumns.MIME_TYPE, mime)
            if (Build.VERSION.SDK_INT >= 29) put(MediaStore.MediaColumns.RELATIVE_PATH, relPath)
        }

        val collection = if (Build.VERSION.SDK_INT >= 29) {
            when {
                mime.startsWith("video") -> MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                mime.startsWith("image") -> MediaStore.Images.Media.EXTERNAL_CONTENT_URI
                else -> MediaStore.Downloads.EXTERNAL_CONTENT_URI
            }
        } else {
            @Suppress("DEPRECATION")
            val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS).resolve("DanDanMusic")
            dir.mkdirs()
            @Suppress("DEPRECATION")
            MediaStore.Files.getContentUri("external")
        }

        val resolver = ctx.contentResolver
        var uri = resolver.insert(collection, cv) ?: throw IllegalStateException("无法创建下载文件")
        val total = con.contentLength
        var done = 0L
        try {
            con.inputStream.use { ins ->
                resolver.openOutputStream(uri)?.use { out ->
                    val buf = ByteArray(256 * 1024)
                    while (true) {
                        val n = ins.read(buf)
                        if (n < 0) break
                        out.write(buf, 0, n)
                        done += n
                        if (total > 0) onProgress((done * 100 / total).toInt())
                    }
                } ?: throw IllegalStateException("无法写入文件")
            }
            cv.clear()
            cv.put(MediaStore.MediaColumns.IS_PENDING, 0)
            resolver.update(uri, cv, null, null)
        } catch (e: Exception) {
            runCatching { resolver.delete(uri, null, null) }
            throw e
        }
        con.disconnect()
        onProgress(100)
        "Download/DanDanMusic/$base$ext"
    }
}
