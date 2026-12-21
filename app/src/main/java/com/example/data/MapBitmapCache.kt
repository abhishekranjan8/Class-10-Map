package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.R

/**
 * Decodes the 4K political India map exactly once off the main thread using RGB_565
 * (50% less RAM, 2x faster GPU upload, zero alpha overhead for an opaque map).
 */
object MapBitmapCache {
    @Volatile
    private var cachedMap: ImageBitmap? = null

    fun peek(): ImageBitmap? = cachedMap

    fun loadBlocking(context: Context): ImageBitmap? {
        cachedMap?.let { return it }
        return synchronized(this) {
            cachedMap?.let { return it }
            val opts = BitmapFactory.Options().apply {
                inScaled = false
                inPreferredConfig = Bitmap.Config.RGB_565
                inDither = false
            }
            val bmp = runCatching {
                BitmapFactory.decodeResource(context.resources, R.drawable.india_political_map, opts)
            }.getOrNull() ?: run {
                // Safe fallback if a low-memory device rejects full 4K allocation
                val fallback = BitmapFactory.Options().apply {
                    inScaled = false
                    inPreferredConfig = Bitmap.Config.RGB_565
                    inSampleSize = 2
                }
                BitmapFactory.decodeResource(context.resources, R.drawable.india_political_map, fallback)
            }
            val imageBitmap = bmp?.asImageBitmap()
            cachedMap = imageBitmap
            imageBitmap
        }
    }
}
