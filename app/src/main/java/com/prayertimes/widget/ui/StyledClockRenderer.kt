package com.prayertimes.widget.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import androidx.annotation.ColorInt
import com.prayertimes.widget.model.WidgetColorTheme
import kotlin.math.ceil

/**
 * Pure Kotlin + Android [Canvas] hero clock renderer for OS themes using bundled SIL OFL 1.1 fonts.
 *
 * Android `RemoteViews` blocks custom `@font` XML resources in launcher contexts, so widgets render
 * only the hero next-prayer time to a compact bitmap (matching the `UMAR_PASHA` dot-matrix pattern),
 * keeping native `TextView` ellipsizing, scaling, and lean Binder IPC memory for all other text.
 */
object StyledClockRenderer {

    private const val CAP_HEIGHT_RATIO = 0.78f

    fun renderBitmap(
        context: Context,
        theme: WidgetColorTheme,
        text: String,
        @ColorInt color: Int,
        heightDp: Float,
        maxDensity: Float = 3.5f
    ): Bitmap {
        val safeText = text.ifBlank { "--:--" }
        val scale = context.resources.displayMetrics.density.coerceIn(1f, maxDensity)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            this.color = color
            typeface = ThemeTypography.bold(context, theme)
            textSize = (heightDp * scale) / CAP_HEIGHT_RATIO
            textAlign = Paint.Align.LEFT
        }

        val bounds = Rect()
        paint.getTextBounds(safeText, 0, safeText.length, bounds)

        val padPx = ceil(1.5f * scale).toInt().coerceAtLeast(1)
        val textWidth = maxOf(bounds.width(), ceil(paint.measureText(safeText)).toInt())
        val textHeight = maxOf(bounds.height(), ceil(heightDp * scale).toInt())
        val widthPx = (textWidth + padPx * 2).coerceAtLeast(1)
        val heightPx = (textHeight + padPx * 2).coerceAtLeast(1)

        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val drawX = padPx - bounds.left.coerceAtMost(0).toFloat()
        val drawY = padPx + (textHeight - bounds.height()) / 2f - bounds.top.toFloat()
        canvas.drawText(safeText, drawX, drawY, paint)
        return bitmap
    }
}
