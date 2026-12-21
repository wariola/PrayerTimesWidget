package com.prayertimes.widget.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.annotation.ColorInt
import androidx.core.content.ContextCompat
import com.prayertimes.widget.R
import kotlin.math.ceil

/**
 * Pure Kotlin + Android [Canvas] split flip-clock tile renderer inspired by classic HTC Sense.
 * Renders crisp hour and minute tiles with subtle top/bottom bevel shading, rounded corners,
 * a horizontal center hinge crease, and an optional compact AM/PM period indicator.
 */
object FlipClockRenderer {

    /**
     * Parses a formatted clock string (e.g. `"4:32 PM"`, `"16:32"`, `"12:05 PTG"`, `"--:--"`)
     * into `(hours, minutes, period)`. Returns empty `minutes` if no colon is present.
     */
    fun parseClockParts(text: String): Triple<String, String, String> {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return Triple("--", "--", "")
        val tokens = trimmed.split(Regex("\\s+"), limit = 2)
        val timePart = tokens[0]
        val period = tokens.getOrElse(1) { "" }
        val colonIdx = timePart.indexOf(':')
        if (colonIdx <= 0 || colonIdx >= timePart.lastIndex) {
            return Triple(timePart, "", period)
        }
        return Triple(
            timePart.substring(0, colonIdx),
            timePart.substring(colonIdx + 1),
            period
        )
    }

    fun renderBitmap(
        context: Context,
        text: String,
        @ColorInt numeralColor: Int,
        tileHeightDp: Float,
        @ColorInt tileTopColor: Int = ContextCompat.getColor(context, R.color.sense_flip_tile_top),
        @ColorInt tileBottomColor: Int = ContextCompat.getColor(context, R.color.sense_flip_tile_bottom),
        @ColorInt tileBorderColor: Int = ContextCompat.getColor(context, R.color.sense_flip_tile_border),
        @ColorInt hingeColor: Int = ContextCompat.getColor(context, R.color.sense_flip_tile_hinge),
        maxDensity: Float = 3.5f
    ): Bitmap {
        val (hours, minutes, period) = parseClockParts(text)
        val density = context.resources.displayMetrics.density.coerceIn(1f, maxDensity)
        val tileH = tileHeightDp * density
        val tilePaddingH = tileH * 0.24f
        val cornerRadius = tileH * 0.16f
        val gap = tileH * 0.10f
        val borderWidth = (1f * density).coerceAtLeast(1f)
        val hingeHeight = (1.1f * density).coerceAtLeast(1f)

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = numeralColor
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textSize = tileH * 0.62f
            textAlign = Paint.Align.CENTER
        }
        val colonPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = numeralColor
            alpha = 180
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textSize = tileH * 0.56f
            textAlign = Paint.Align.CENTER
        }
        val periodPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = numeralColor
            alpha = 200
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textSize = tileH * 0.24f
            textAlign = Paint.Align.LEFT
        }

        val hoursDisplay = hours.ifEmpty { "--" }
        val minsDisplay = minutes.ifEmpty { "" }
        val minTileW = tileH * 1.02f
        val hoursTileW = maxOf(minTileW, textPaint.measureText(hoursDisplay) + tilePaddingH * 2f)
        val minsTileW = if (minsDisplay.isNotEmpty()) {
            maxOf(minTileW, textPaint.measureText(minsDisplay) + tilePaddingH * 2f)
        } else {
            0f
        }
        val colonW = if (minsDisplay.isNotEmpty()) colonPaint.measureText(":") + gap * 0.4f else 0f
        val periodW = if (period.isNotEmpty()) gap * 0.9f + periodPaint.measureText(period) else 0f

        val shadowPad = (2f * density)
        val totalW = ceil(hoursTileW + (if (minsDisplay.isNotEmpty()) gap + colonW + gap + minsTileW else 0f) + periodW + shadowPad * 2f).toInt().coerceAtLeast(1)
        val totalH = ceil(tileH + shadowPad * 2f).toInt().coerceAtLeast(1)

        val bitmap = Bitmap.createBitmap(totalW, totalH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = tileBorderColor
            strokeWidth = borderWidth
        }
        val hingePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = hingeColor
        }

        fun drawTile(left: Float, width: Float, label: String) {
            val rect = RectF(left, shadowPad, left + width, shadowPad + tileH)
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, rect.top, 0f, rect.bottom,
                    intArrayOf(tileTopColor, tileTopColor, tileBottomColor, tileBottomColor),
                    floatArrayOf(0f, 0.485f, 0.515f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRoundRect(rect, cornerRadius, cornerRadius, fillPaint)

            val fm = textPaint.fontMetrics
            val baseline = rect.centerY() - (fm.ascent + fm.descent) / 2f
            canvas.drawText(label, rect.centerX(), baseline, textPaint)

            val hingeTop = rect.centerY() - hingeHeight / 2f
            canvas.drawRect(rect.left + borderWidth, hingeTop, rect.right - borderWidth, hingeTop + hingeHeight, hingePaint)
            canvas.drawRoundRect(rect, cornerRadius, cornerRadius, borderPaint)
        }

        var cursorX = shadowPad
        drawTile(cursorX, hoursTileW, hoursDisplay)
        cursorX += hoursTileW

        if (minsDisplay.isNotEmpty()) {
            cursorX += gap
            val fm = colonPaint.fontMetrics
            val colonBaseline = shadowPad + tileH / 2f - (fm.ascent + fm.descent) / 2f
            canvas.drawText(":", cursorX + colonW / 2f, colonBaseline, colonPaint)
            cursorX += colonW + gap
            drawTile(cursorX, minsTileW, minsDisplay)
            cursorX += minsTileW
        }

        if (period.isNotEmpty()) {
            cursorX += gap * 0.9f
            canvas.drawText(period, cursorX, shadowPad + tileH * 0.84f, periodPaint)
        }

        return bitmap
    }
}
