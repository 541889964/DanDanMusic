package com.dandan.music

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory

class AppLoader : Application(), ImageLoaderFactory {
    override fun onCreate() {
        super.onCreate()
        com.dandan.music.data.Downloader.ctx = this
    }
    override fun newImageLoader(): ImageLoader = ImageLoader.Builder(this)
        .okHttpClient {
            okhttp3.OkHttpClient.Builder()
                .addInterceptor { chain ->
                    chain.proceed(chain.request().newBuilder()
                        .header("User-Agent", "Mozilla/5.0 (Linux; Android 12) AppleWebKit/537.36 Chrome/120.0 Mobile Safari/537.36")
                        .header("Referer", "https://www.kuwo.cn/")
                        .build())
                }
                .build()
        }
        .crossfade(true)
        .build()
}
