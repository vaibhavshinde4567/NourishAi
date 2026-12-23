package com.example.util

import android.graphics.Bitmap
import kotlin.math.max

object ImageResizer {
    /**
     * Safely downscales high-resolution camera or gallery bitmaps to max 1024px on the longest edge.
     * Prevents OutOfMemory exceptions and reduces network payload for Gemini multimodal inference.
     */
    fun downscaleBitmap(source: Bitmap, maxDimension: Int = 1024): Bitmap {
        val width = source.width
        val height = source.height
        val longest = max(width, height)
        if (longest <= maxDimension) {
            return source
        }
        val ratio = maxDimension.toFloat() / longest.toFloat()
        val targetWidth = (width * ratio).toInt().coerceAtLeast(1)
        val targetHeight = (height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, targetWidth, targetHeight, true)
    }
}
