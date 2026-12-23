package com.example.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

data class WidgetRingSpec(
    val progress: Float,
    val color: Int,
    val trackColor: Int
)

/**
 * Lightweight, anti-aliased Bitmap renderers for Android home-screen widgets.
 * Capped at 2.0x density so bitmaps stay razor-sharp while remaining well under
 * Android's RemoteViews IPC memory limits across all OEM launchers.
 */
object WidgetBitmapRenderer {

    private const val COLOR_CREAM = 0xFFF6F1E7.toInt()
    private const val COLOR_SAGE = 0xFFA8BFA0.toInt()
    private const val COLOR_FOREST_DARK = 0xFF1F3D2B.toInt()
    private const val COLOR_DEEP_GLASS = 0xFF0E1B16.toInt()
    private const val COLOR_TEAL = 0xFF38BDF8.toInt()
    private const val COLOR_MINT = 0xFF34D399.toInt()

    private fun dpToPx(context: Context, dp: Float): Int {
        val density = context.resources.displayMetrics.density.coerceIn(1.5f, 2.0f)
        return (dp * density).toInt().coerceAtLeast(12)
    }

    fun renderCircularRing(
        context: Context,
        sizeDp: Float,
        progress: Float,
        accentColor: Int,
        trackColor: Int,
        centerPrimary: String,
        centerSecondary: String = "",
        strokeDp: Float = 7.5f,
        secondaryColor: Int = COLOR_SAGE
    ): Bitmap {
        val px = dpToPx(context, sizeDp)
        val bitmap = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val density = px / sizeDp
        val strokePx = strokeDp * density
        val inset = strokePx * 0.72f
        val rect = RectF(inset, inset, px - inset, px - inset)
        val cx = px / 2f
        val cy = px / 2f
        val radius = (rect.width() / 2f).coerceAtLeast(1f)
        val clamped = if (progress.isFinite()) progress.coerceIn(0f, 1f) else 0f

        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = strokePx
            color = trackColor
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawArc(rect, -90f, 360f, false, trackPaint)

        if (clamped > 0.008f) {
            val sweep = (360f * clamped).coerceAtLeast(2f)
            val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = strokePx
                color = accentColor
                strokeCap = Paint.Cap.ROUND
            }
            canvas.drawArc(rect, -90f, sweep, false, arcPaint)

            if (clamped > 0.03f) {
                val headRad = (-90.0 + sweep) * (PI / 180.0)
                val dx = cx + (radius * cos(headRad)).toFloat()
                val dy = cy + (radius * sin(headRad)).toFloat()
                val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    color = Color.argb(95, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))
                }
                val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    color = COLOR_CREAM
                }
                canvas.drawCircle(dx, dy, strokePx * 0.65f, glowPaint)
                canvas.drawCircle(dx, dy, strokePx * 0.28f, dotPaint)
            }
        }

        val primaryPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_CREAM
            textAlign = Paint.Align.CENTER
            textSize = if (centerSecondary.isNotEmpty()) px * 0.22f else px * 0.24f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        if (centerSecondary.isNotEmpty()) {
            canvas.drawText(centerPrimary, cx, cy + px * 0.03f, primaryPaint)
            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = secondaryColor
                textAlign = Paint.Align.CENTER
                textSize = px * 0.115f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText(centerSecondary, cx, cy + px * 0.18f, subPaint)
        } else {
            val fm = primaryPaint.fontMetrics
            val baseline = cy - (fm.ascent + fm.descent) / 2f
            canvas.drawText(centerPrimary, cx, baseline, primaryPaint)
        }

        return bitmap
    }

    fun renderConcentricRings(
        context: Context,
        sizeDp: Float,
        rings: List<WidgetRingSpec>,
        centerPrimary: String = "",
        centerSecondary: String = "",
        strokeDp: Float = 6.2f,
        gapDp: Float = 2.8f
    ): Bitmap {
        val px = dpToPx(context, sizeDp)
        val bitmap = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val density = px / sizeDp
        val strokePx = strokeDp * density
        val gapPx = gapDp * density
        val cx = px / 2f
        val cy = px / 2f

        rings.take(3).forEachIndexed { idx, spec ->
            val inset = strokePx * 0.72f + idx * (strokePx + gapPx)
            val diameter = px - inset * 2f
            if (diameter <= strokePx) return@forEachIndexed

            val rect = RectF(inset, inset, px - inset, px - inset)
            val radius = diameter / 2f
            val clamped = if (spec.progress.isFinite()) spec.progress.coerceIn(0f, 1f) else 0f

            val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = strokePx
                color = spec.trackColor
                strokeCap = Paint.Cap.ROUND
            }
            canvas.drawArc(rect, -90f, 360f, false, trackPaint)

            if (clamped > 0.008f) {
                val sweep = (360f * clamped).coerceAtLeast(2f)
                val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = strokePx
                    color = spec.color
                    strokeCap = Paint.Cap.ROUND
                }
                canvas.drawArc(rect, -90f, sweep, false, arcPaint)

                if (clamped > 0.03f) {
                    val headRad = (-90.0 + sweep) * (PI / 180.0)
                    val dx = cx + (radius * cos(headRad)).toFloat()
                    val dy = cy + (radius * sin(headRad)).toFloat()
                    val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.FILL
                        color = Color.argb(90, Color.red(spec.color), Color.green(spec.color), Color.blue(spec.color))
                    }
                    val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.FILL
                        color = COLOR_CREAM
                    }
                    canvas.drawCircle(dx, dy, strokePx * 0.62f, glowPaint)
                    canvas.drawCircle(dx, dy, strokePx * 0.28f, dotPaint)
                }
            }
        }

        if (centerPrimary.isNotEmpty()) {
            val primaryPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_CREAM
                textAlign = Paint.Align.CENTER
                textSize = if (rings.size >= 3) px * 0.165f else px * 0.195f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            if (centerSecondary.isNotEmpty()) {
                canvas.drawText(centerPrimary, cx, cy + px * 0.02f, primaryPaint)
                val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = COLOR_SAGE
                    textAlign = Paint.Align.CENTER
                    textSize = px * 0.095f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                canvas.drawText(centerSecondary, cx, cy + px * 0.14f, subPaint)
            } else {
                val fm = primaryPaint.fontMetrics
                val baseline = cy - (fm.ascent + fm.descent) / 2f
                canvas.drawText(centerPrimary, cx, baseline, primaryPaint)
            }
        }

        return bitmap
    }

    fun renderHydrationBottle(
        context: Context,
        widthDp: Float,
        heightDp: Float,
        progress: Float,
        percent: Int
    ): Bitmap {
        val w = dpToPx(context, widthDp).toFloat()
        val h = dpToPx(context, heightDp).toFloat()
        val bitmap = Bitmap.createBitmap(w.toInt(), h.toInt(), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val clamped = if (progress.isFinite()) progress.coerceIn(0f, 1f) else 0f
        val goalReached = clamped >= 1f

        val capW = w * 0.42f
        val capH = h * 0.085f
        val neckW = w * 0.48f
        val neckTop = capH * 0.92f
        val shoulderY = h * 0.22f
        val bodyLeft = w * 0.10f
        val bodyRight = w * 0.90f
        val bodyBottom = h * 0.955f
        val cornerR = w * 0.19f

        val capPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = if (goalReached) Color.argb(190, 168, 191, 160) else Color.argb(95, 246, 241, 231)
        }
        canvas.drawRoundRect(
            RectF((w - capW) / 2f, 0f, (w + capW) / 2f, capH),
            capH * 0.45f,
            capH * 0.45f,
            capPaint
        )

        val nLeft = (w - neckW) / 2f
        val nRight = (w + neckW) / 2f
        val bottlePath = Path().apply {
            moveTo(nLeft, neckTop)
            lineTo(nRight, neckTop)
            lineTo(nRight, neckTop + h * 0.05f)
            cubicTo(nRight, shoulderY * 0.84f, bodyRight, shoulderY * 0.90f, bodyRight, shoulderY + cornerR * 0.55f)
            lineTo(bodyRight, bodyBottom - cornerR)
            quadTo(bodyRight, bodyBottom, bodyRight - cornerR, bodyBottom)
            lineTo(bodyLeft + cornerR, bodyBottom)
            quadTo(bodyLeft, bodyBottom, bodyLeft, bodyBottom - cornerR)
            lineTo(bodyLeft, shoulderY + cornerR * 0.55f)
            cubicTo(bodyLeft, shoulderY * 0.90f, nLeft, shoulderY * 0.84f, nLeft, neckTop + h * 0.05f)
            close()
        }

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = COLOR_DEEP_GLASS
        }
        canvas.drawPath(bottlePath, bgPaint)

        canvas.save()
        canvas.clipPath(bottlePath)

        val innerTop = shoulderY * 0.86f
        val innerH = (bodyBottom - innerTop).coerceAtLeast(1f)
        val fillY = bodyBottom - innerH * clamped

        if (clamped > 0.008f) {
            val topColor = if (goalReached) COLOR_MINT else COLOR_TEAL
            val bottomColor = if (goalReached) COLOR_FOREST_DARK else 0xFF103F52.toInt()
            val waveAmp = if (clamped >= 0.98f) 0f else h * 0.022f

            val wavePath = Path().apply {
                moveTo(bodyLeft - 2f, bodyBottom + 2f)
                lineTo(bodyLeft - 2f, fillY)
                val steps = 18
                for (i in 0..steps) {
                    val t = i / steps.toFloat()
                    val x = bodyLeft + (bodyRight - bodyLeft) * t
                    val y = fillY + sin(t * PI * 2.0 + 0.6).toFloat() * waveAmp
                    lineTo(x, y)
                }
                lineTo(bodyRight + 2f, bodyBottom + 2f)
                close()
            }
            val liquidPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                shader = LinearGradient(
                    0f, fillY, 0f, bodyBottom,
                    topColor, bottomColor, Shader.TileMode.CLAMP
                )
            }
            canvas.drawPath(wavePath, liquidPaint)

            val crestPath = Path().apply {
                val steps = 18
                for (i in 0..steps) {
                    val t = i / steps.toFloat()
                    val x = bodyLeft + (bodyRight - bodyLeft) * t
                    val y = fillY + sin(t * PI * 2.0 + 0.6).toFloat() * waveAmp
                    if (i == 0) moveTo(x, y) else lineTo(x, y)
                }
            }
            val crestPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = (h * 0.02f).coerceAtLeast(1.5f)
                color = Color.argb(125, 246, 241, 231)
                strokeCap = Paint.Cap.ROUND
            }
            canvas.drawPath(crestPath, crestPaint)
        }

        val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (w * 0.018f).coerceAtLeast(1.5f)
            color = Color.argb(72, 246, 241, 231)
            strokeCap = Paint.Cap.ROUND
        }
        for (mark in 1..3) {
            val y = bodyBottom - innerH * (mark / 4f)
            val tickW = if (mark == 2) w * 0.16f else w * 0.10f
            canvas.drawLine(bodyRight - tickW - w * 0.05f, y, bodyRight - w * 0.05f, y, tickPaint)
        }

        val sheenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (w * 0.045f).coerceAtLeast(2f)
            color = Color.argb(46, 246, 241, 231)
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawLine(
            bodyLeft + w * 0.11f, shoulderY + h * 0.09f,
            bodyLeft + w * 0.11f, bodyBottom - h * 0.14f,
            sheenPaint
        )

        canvas.restore()

        val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (w * 0.028f).coerceAtLeast(2f)
            shader = LinearGradient(
                0f, 0f, 0f, h,
                if (goalReached) Color.argb(195, 168, 191, 160) else Color.argb(120, 246, 241, 231),
                if (goalReached) COLOR_MINT else COLOR_TEAL,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawPath(bottlePath, rimPaint)

        val pctPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_CREAM
            textAlign = Paint.Align.CENTER
            textSize = w * 0.24f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("$percent%", w / 2f, h * 0.62f, pctPaint)

        return bitmap
    }

    fun renderMacroBar(
        context: Context,
        widthDp: Float,
        heightDp: Float,
        proteinGrams: Int,
        carbsGrams: Int,
        fatGrams: Int,
        proteinColor: Int,
        carbsColor: Int,
        fatColor: Int,
        trackColor: Int
    ): Bitmap {
        val w = dpToPx(context, widthDp).toFloat()
        val h = dpToPx(context, heightDp).toFloat().coerceAtLeast(8f)
        val bitmap = Bitmap.createBitmap(w.toInt(), h.toInt(), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val radius = h / 2f

        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = trackColor
        }
        canvas.drawRoundRect(RectF(0f, 0f, w, h), radius, radius, trackPaint)

        val pCal = proteinGrams.coerceAtLeast(0) * 4f
        val cCal = carbsGrams.coerceAtLeast(0) * 4f
        val fCal = fatGrams.coerceAtLeast(0) * 9f
        val total = pCal + cCal + fCal
        if (total <= 0f) return bitmap

        val clipPath = Path().apply {
            addRoundRect(RectF(0f, 0f, w, h), radius, radius, Path.Direction.CW)
        }
        canvas.save()
        canvas.clipPath(clipPath)

        val gap = h * 0.45f
        val nonZeroCount = listOf(pCal, cCal, fCal).count { it > 0f }
        val usableW = (w - gap * (nonZeroCount - 1).coerceAtLeast(0)).coerceAtLeast(1f)
        var x = 0f

        listOf(pCal to proteinColor, cCal to carbsColor, fCal to fatColor).forEach { (cal, col) ->
            if (cal > 0f) {
                val segW = usableW * (cal / total)
                val segPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    color = col
                }
                canvas.drawRoundRect(RectF(x, 0f, x + segW, h), radius, radius, segPaint)
                x += segW + gap
            }
        }
        canvas.restore()
        return bitmap
    }
}
