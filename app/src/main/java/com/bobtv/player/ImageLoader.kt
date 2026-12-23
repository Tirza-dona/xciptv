package com.bobtv.player

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Handler
import android.os.Looper
import android.util.LruCache
import android.widget.ImageView
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

object ImageLoader {
    private val cache = object : LruCache<String, Bitmap>(8 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount / 1024
    }
    private val pool = Executors.newFixedThreadPool(4)
    private val main = Handler(Looper.getMainLooper())

    fun load(iv: ImageView, url: String?) {
        iv.setImageBitmap(null)
        if (url.isNullOrBlank()) {
            iv.tag = null
            return
        }
        iv.tag = url
        val hit = cache.get(url)
        if (hit != null) {
            iv.setImageBitmap(hit)
            return
        }
        pool.execute {
            val bmp = fetch(url) ?: return@execute
            cache.put(url, bmp)
            main.post {
                if (iv.tag == url) iv.setImageBitmap(bmp)
            }
        }
    }

    private fun fetch(url: String): Bitmap? {
        return try {
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10000
                readTimeout = 15000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android TV) BOB-TV/1.0")
            }
            if (conn.responseCode !in 200..299) {
                conn.disconnect()
                return null
            }
            val stream = conn.inputStream
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeStream(stream, null, opts)
            stream.close()
            conn.disconnect()

            // Reabre para decodificar de verdade, reduzindo se for grande.
            val conn2 = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10000
                readTimeout = 15000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android TV) BOB-TV/1.0")
            }
            val o2 = BitmapFactory.Options().apply {
                var sample = 1
                var w = opts.outWidth
                var h = opts.outHeight
                while (w > 360 || h > 540) {
                    sample *= 2
                    w /= 2
                    h /= 2
                }
                inSampleSize = sample
            }
            val bmp = BitmapFactory.decodeStream(conn2.inputStream, null, o2)
            conn2.disconnect()
            bmp
        } catch (e: Exception) {
            null
        }
    }
}
