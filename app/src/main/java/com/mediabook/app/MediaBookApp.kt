package com.mediabook.app

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.VideoFrameDecoder
import com.mediabook.app.data.AppPrefs
import com.mediabook.app.data.MediaDatabase

class MediaBookApp : Application(), ImageLoaderFactory {

    val database by lazy { MediaDatabase.getInstance(this) }
    val prefs by lazy { AppPrefs(this) }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .components {
                add(VideoFrameDecoder.Factory())
            }
            .crossfade(true)
            .build()
    }
}
