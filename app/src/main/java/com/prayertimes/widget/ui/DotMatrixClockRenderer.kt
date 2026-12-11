package com.prayertimes.widget.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.annotation.ColorInt
import kotlin.math.ceil

/**
 * Pure Kotlin + Android [Canvas] 5x7 dot-matrix clock renderer used by the Umar Pasha theme
 * in both the companion app hero card and all home-screen [android.widget.RemoteViews] widgets.
 */
object DotMatrixClockRenderer {

    const val ROWS = 7
    const val CHAR_GAP = 1

    private val SPACE_GLYPH = arrayOf(
        "..",
        "..",
        "..",
        "..",
        "..",
        "..",
        ".."
    )

    private val GLYPHS: Map<Char, Array<String>> = mapOf(
        '0' to arrayOf(".###.", "#...#", "#..##", "#.#.#", "##..#", "#...#", ".###."),
        '1' to arrayOf("..#..", ".###.", "..#..", "..#..", "..#..", "..#..", ".###."),
        '2' to arrayOf(".###.", "#...#", "....#", "..##.", ".#...", "#....", "#####"),
        '3' to arrayOf(".###.", "#...#", "....#", "..##.", "....#", "#...#", ".###."),
        '4' to arrayOf("...#.", "..##.", ".#.#.", "#..#.", "#####", "...#.", "...#."),
        '5' to arrayOf("#####", "#....", "####.", "....#", "....#", "#...#", ".###."),
        '6' to arrayOf(".###.", "#....", "####.", "#...#", "#...#", "#...#", ".###."),
        '7' to arrayOf("#####", "....#", "...#.", "..#..", ".#...", ".#...", ".#..."),
        '8' to arrayOf(".###.", "#...#", "#...#", ".###.", "#...#", "#...#", ".###."),
        '9' to arrayOf(".###.", "#...#", "#...#", ".####", "....#", "...#.", ".##.."),
        'A' to arrayOf(".###.", "#...#", "#...#", "#####", "#...#", "#...#", "#...#"),
        'B' to arrayOf("####.", "#...#", "#...#", "####.", "#...#", "#...#", "####."),
        'C' to arrayOf(".####", "#....", "#....", "#....", "#....", "#....", ".####"),
        'D' to arrayOf("####.", "#...#", "#...#", "#...#", "#...#", "#...#", "####."),
        'E' to arrayOf("#####", "#....", "#....", "####.", "#....", "#....", "#####"),
        'F' to arrayOf("#####", "#....", "#....", "####.", "#....", "#....", "#...."),
        'G' to arrayOf(".####", "#....", "#....", "#..##", "#...#", "#...#", ".###."),
        'H' to arrayOf("#...#", "#...#", "#...#", "#####", "#...#", "#...#", "#...#"),
        'I' to arrayOf(".###.", "..#..", "..#..", "..#..", "..#..", "..#..", ".###."),
        'J' to arrayOf("..###", "...#.", "...#.", "...#.", "#..#.", "#..#.", ".##.."),
        'K' to arrayOf("#...#", "#..#.", "#.#..", "##...", "#.#..", "#..#.", "#...#"),
        'L' to arrayOf("#....", "#....", "#....", "#....", "#....", "#....", "#####"),
        'M' to arrayOf("#...#", "##.##", "#.#.#", "#.#.#", "#...#", "#...#", "#...#"),
        'N' to arrayOf("#...#", "##..#", "#.#.#", "#..##", "#...#", "#...#", "#...#"),
        'O' to arrayOf(".###.", "#...#", "#...#", "#...#", "#...#", "#...#", ".###."),
        'P' to arrayOf("####.", "#...#", "#...#", "####.", "#....", "#....", "#...."),
        'Q' to arrayOf(".###.", "#...#", "#...#", "#...#", "#.#.#", "#..#.", ".##.#"),
        'R' to arrayOf("####.", "#...#", "#...#", "####.", "#.#..", "#..#.", "#...#"),
        'S' to arrayOf(".####", "#....", "#....", ".###.", "....#", "....#", "####."),
        'T' to arrayOf("#####", "..#..", "..#..", "..#..", "..#..", "..#..", "..#.."),
        'U' to arrayOf("#...#", "#...#", "#...#", "#...#", "#...#", "#...#", ".###."),
        'V' to arrayOf("#...#", "#...#", "#...#", "#...#", "#...#", ".#.#.", "..#.."),
        'W' to arrayOf("#...#", "#...#", "#...#", "#.#.#", "#.#.#", "##.##", "#...#"),
        'X' to arrayOf("#...#", "#...#", ".#.#.", "..#..", ".#.#.", "#...#", "#...#"),
        'Y' to arrayOf("#...#", "#...#", ".#.#.", "..#..", "..#..", "..#..", "..#.."),
        'Z' to arrayOf("#####", "....#", "...#.", "..#..", ".#...", "#....", "#####"),
        ':' to arrayOf("..", "..", ".#", "..", ".#", "..", ".."),
        '.' to arrayOf("..", "..", "..", "..", "..", "..", ".#"),
        '-' to arrayOf("....", "....", "....", "####", "....", "....", "...."),
        ' ' to SPACE_GLYPH
    )

    fun glyphFor(ch: Char): Array<String> = GLYPHS[ch.uppercaseChar()] ?: SPACE_GLYPH

    fun measureColumns(text: String): Int {
        if (text.isEmpty()) return 1
        var totalCols = 0
        for (index in text.indices) {
            totalCols += glyphFor(text[index])[0].length
            if (index < text.lastIndex) {
                totalCols += CHAR_GAP
            }
        }
        return totalCols.coerceAtLeast(1)
    }

    fun renderBitmap(
        context: Context,
        text: String,
        @ColorInt color: Int,
        heightDp: Float,
        maxDensity: Float = 3.5f
    ): Bitmap {
        val totalCols = measureColumns(text)
        val scale = context.resources.displayMetrics.density.coerceIn(1f, maxDensity)
        val cellPx = (heightDp * scale) / ROWS
        val widthPx = ceil(totalCols * cellPx).toInt().coerceAtLeast(1)
        val heightPx = ceil(ROWS * cellPx).toInt().coerceAtLeast(1)

        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.FILL
        }

        val radius = cellPx * 0.40f
        var colOffset = 0
        for (index in text.indices) {
            val glyph = glyphFor(text[index])
            val glyphCols = glyph[0].length
            for (r in 0 until ROWS) {
                val rowStr = glyph[r]
                for (c in 0 until glyphCols) {
                    if (rowStr[c] == '#') {
                        val cx = (colOffset + c + 0.5f) * cellPx
                        val cy = (r + 0.5f) * cellPx
                        canvas.drawCircle(cx, cy, radius, paint)
                    }
                }
            }
            colOffset += glyphCols + CHAR_GAP
        }

        return bitmap
    }
}
