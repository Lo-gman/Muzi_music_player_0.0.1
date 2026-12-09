package com.logman.muzi

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.util.LruCache
import java.util.concurrent.Executors

/** Loads cover art (custom image first, then the picture embedded in the song file). */
object Covers {
    private val cache = object : LruCache<String, Bitmap>(24 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }
    private val exec = Executors.newFixedThreadPool(2)
    private val main = Handler(Looper.getMainLooper())

    private fun ck(t: Track, px: Int) = t.key + "|" + px

    fun peek(t: Track, px: Int): Bitmap? = cache.get(ck(t, px))

    fun invalidate(key: String) {
        for (k in cache.snapshot().keys) if (k.startsWith("$key|")) cache.remove(k)
    }

    fun load(ctx: Context, t: Track, px: Int, cb: (Bitmap?) -> Unit) {
        val hit = cache.get(ck(t, px))
        if (hit != null) { cb(hit); return }
        val appCtx = ctx.applicationContext
        exec.execute {
            val bmp = decode(appCtx, t, px)
            if (bmp != null) cache.put(ck(t, px), bmp)
            main.post { cb(bmp) }
        }
    }

    private fun decode(ctx: Context, t: Track, px: Int): Bitmap? {
        try {
            var bytes: ByteArray? = null
            if (t.customCover) {
                val f = Lib.coverFile(t.key)
                if (f.isFile) bytes = f.readBytes()
            }
            if (bytes == null) {
                val r = MediaMetadataRetriever()
                try {
                    r.setDataSource(ctx, Uri.parse(t.uri))
                    bytes = r.embeddedPicture
                } finally { try { r.release() } catch (e: Exception) { } }
            }
            val data = bytes
            if (data == null) {
                return generateDefaultCover(t, px)
            }
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(data, 0, data.size, bounds)
            var sample = 1
            while (bounds.outWidth / (sample * 2) >= px && bounds.outHeight / (sample * 2) >= px) sample *= 2
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            val bmp = BitmapFactory.decodeByteArray(data, 0, data.size, opts) ?: return generateDefaultCover(t, px)
            val s = minOf(bmp.width, bmp.height)
            val sq = Bitmap.createBitmap(bmp, (bmp.width - s) / 2, (bmp.height - s) / 2, s, s)
            return if (s > px) Bitmap.createScaledBitmap(sq, px, px, true) else sq
        } catch (e: Exception) {
            return generateDefaultCover(t, px)
        } catch (e: OutOfMemoryError) {
            return generateDefaultCover(t, px)
        }
    }

    private fun generateDefaultCover(t: Track, px: Int): Bitmap {
        val bmp = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bmp)
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)

        // 1. Light blue background matching the turntable image
        paint.color = android.graphics.Color.parseColor("#74CEF5")
        canvas.drawRect(0f, 0f, px.toFloat(), px.toFloat(), paint)

        // 2. White turntable body square (centered with padding)
        val pad = px * 0.08f
        val bodyRect = android.graphics.RectF(pad, pad, px - pad, px - pad)
        paint.color = android.graphics.Color.WHITE
        canvas.drawRoundRect(bodyRect, px * 0.04f, px * 0.04f, paint)

        // 3. Outer ring of turntable platter
        val cx = px / 2f
        val cy = px / 2f - px * 0.02f
        val radius = px * 0.35f
        paint.color = android.graphics.Color.parseColor("#CFD8DC")
        canvas.drawCircle(cx, cy, radius + px * 0.02f, paint)

        // 4. Transparent blue vinyl record grooves with realistic sheen
        paint.shader = android.graphics.LinearGradient(
            cx - radius, cy - radius, cx + radius, cy + radius,
            intArrayOf(android.graphics.Color.parseColor("#80D8FF"), android.graphics.Color.parseColor("#01579B"), android.graphics.Color.parseColor("#29B6F6")),
            floatArrayOf(0f, 0.5f, 1f),
            android.graphics.Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, radius, paint)
        paint.shader = null

        // Vinyl groove rings
        paint.style = android.graphics.Paint.Style.STROKE
        paint.strokeWidth = px * 0.003f
        paint.color = android.graphics.Color.argb(70, 255, 255, 255)
        var r = radius * 0.85f
        while (r > radius * 0.35f) {
            canvas.drawCircle(cx, cy, r, paint)
            r -= px * 0.035f
        }
        paint.style = android.graphics.Paint.Style.FILL

        // 5. Center record label (white circle)
        paint.color = android.graphics.Color.WHITE
        canvas.drawCircle(cx, cy, radius * 0.3f, paint)

        // Center spindle hole
        paint.color = android.graphics.Color.parseColor("#212121")
        canvas.drawCircle(cx, cy, radius * 0.05f, paint)

        // 6. Tonearm on the right side
        paint.strokeWidth = px * 0.025f
        paint.color = android.graphics.Color.parseColor("#37474F")
        paint.strokeCap = android.graphics.Paint.Cap.ROUND
        canvas.drawLine(cx + radius * 0.8f, cy - radius * 0.7f, cx + radius * 0.8f, cy + radius * 0.2f, paint)
        
        // Tonearm base/head
        paint.color = android.graphics.Color.parseColor("#212121")
        canvas.drawCircle(cx + radius * 0.8f, cy - radius * 0.7f, px * 0.035f, paint)

        // 7. Control knobs at bottom
        paint.color = android.graphics.Color.parseColor("#B0BEC5")
        canvas.drawCircle(cx - px * 0.25f, px - pad - px * 0.12f, px * 0.045f, paint)
        paint.color = android.graphics.Color.parseColor("#78909C")
        canvas.drawCircle(cx - px * 0.25f, px - pad - px * 0.12f, px * 0.035f, paint)

        return bmp
    }
}
