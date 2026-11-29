package com.harsha.myapplication.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlin.coroutines.cancellation.CancellationException

/**
 * Small dependency-free image loader: memory cache + disk cache (works offline after the first
 * load) + downsampling. If the image can't be loaded the caller's background shows through.
 */
object RemoteImageLoader {
    private val memory = object : LruCache<String, Bitmap>(
        ((Runtime.getRuntime().maxMemory() / 1024) / 16).toInt().coerceAtLeast(4 * 1024)
    ) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount / 1024
    }

    fun cached(url: String): Bitmap? = memory.get(url)

    suspend fun load(context: Context, url: String): Bitmap? = withContext(Dispatchers.IO) {
        memory.get(url)?.let { return@withContext it }
        if (!url.startsWith("https://")) return@withContext null
        val dir = File(context.cacheDir, "remote_images").apply { mkdirs() }
        val file = File(dir, Integer.toHexString(url.hashCode()) + "_" + url.length)
        try {
            if (!file.exists() || file.length() == 0L) download(url, file)
            decode(file)?.also { memory.put(url, it) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            file.delete()
            null
        }
    }

    private fun download(url: String, target: File) {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 15_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "MinistryAssistant/1.0")
        }
        try {
            if (conn.responseCode !in 200..299) error("HTTP ${conn.responseCode}")
            val tmp = File(target.path + ".tmp")
            conn.inputStream.use { input -> tmp.outputStream().use { out -> input.copyTo(out) } }
            if (!tmp.renameTo(target)) tmp.delete()
        } finally {
            conn.disconnect()
        }
    }

    private fun decode(file: File, maxWidth: Int = 1200): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path, bounds)
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= maxWidth) sample *= 2
        return BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = sample })
    }
}

/** Fills its bounds with the image at [url], fading in when ready. Draws nothing until then. */
@Composable
fun RemoteImage(
    url: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    if (url.isBlank()) return
    val context = LocalContext.current.applicationContext
    val bitmap by produceState<Bitmap?>(RemoteImageLoader.cached(url), url) {
        if (value == null) value = RemoteImageLoader.load(context, url)
    }
    Crossfade(targetState = bitmap, modifier = modifier, label = "remoteImage") { bmp ->
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = contentDescription,
                modifier = Modifier.fillMaxSize(),
                contentScale = contentScale,
            )
        }
    }
}
