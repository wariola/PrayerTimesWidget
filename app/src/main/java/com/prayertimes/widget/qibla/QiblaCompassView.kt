package com.prayertimes.widget.qibla

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.View
import androidx.annotation.ColorInt
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Custom Canvas compass view showing a rotating degree dial, N/E/S/W markers,
 * fixed device-heading triangle at 12 o'clock, and a smooth Qibla pointer arrow
 * that highlights when aligned with Makkah.
 */
class QiblaCompassView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var qiblaBearingDeg: Float = 0f
    private var smoothedSin: Double = 0.0
    private var smoothedCos: Double = 1.0
    private var hasHeading: Boolean = false
    private var aligned: Boolean = false

    @ColorInt private var ringColor: Int = Color.parseColor("#334155")
    @ColorInt private var surfaceColor: Int = Color.parseColor("#111813")
    @ColorInt private var textPrimaryColor: Int = Color.WHITE
    @ColorInt private var textSecondaryColor: Int = Color.LTGRAY
    @ColorInt private var accentColor: Int = Color.parseColor("#007A33")
    @ColorInt private var alignedColor: Int = Color.parseColor("#24B45E")

    private val cardinals = arrayOf("N", "E", "S", "W")

    private val surfacePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
    private val cardinalPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    private val pointerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val markerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val kaabaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val arrowPath = Path()

    fun applyColors(
        @ColorInt surface: Int,
        @ColorInt ring: Int,
        @ColorInt textPrimary: Int,
        @ColorInt textSecondary: Int,
        @ColorInt accent: Int,
        @ColorInt alignedAccent: Int = accent
    ) {
        surfaceColor = surface
        ringColor = ring
        textPrimaryColor = textPrimary
        textSecondaryColor = textSecondary
        accentColor = accent
        alignedColor = alignedAccent
        invalidate()
    }

    fun setCardinalLabels(north: String, east: String, south: String, west: String) {
        cardinals[0] = north
        cardinals[1] = east
        cardinals[2] = south
        cardinals[3] = west
        invalidate()
    }

    fun updateAngles(qiblaBearing: Double, deviceAzimuth: Double?, isAligned: Boolean) {
        qiblaBearingDeg = qiblaBearing.toFloat()
        aligned = isAligned
        if (deviceAzimuth != null) {
            val rad = Math.toRadians(deviceAzimuth)
            val s = sin(rad)
            val c = cos(rad)
            if (!hasHeading) {
                smoothedSin = s
                smoothedCos = c
                hasHeading = true
            } else {
                val alpha = 0.22
                smoothedSin = smoothedSin + alpha * (s - smoothedSin)
                smoothedCos = smoothedCos + alpha * (c - smoothedCos)
            }
        } else {
            hasHeading = false
            smoothedSin = 0.0
            smoothedCos = 1.0
        }
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        val cx = w / 2f
        val cy = h / 2f
        val density = resources.displayMetrics.density
        val radius = (min(w, h) / 2f) - 18f * density
        if (radius <= 0f) return

        val azimuthDeg = if (hasHeading) {
            QiblaCalculator.normalizeDegrees(Math.toDegrees(atan2(smoothedSin, smoothedCos))).toFloat()
        } else {
            0f
        }

        // Outer disc and subtle rim
        surfacePaint.color = surfaceColor
        canvas.drawCircle(cx, cy, radius, surfacePaint)

        ringPaint.color = if (aligned) alignedColor else ringColor
        ringPaint.strokeWidth = (if (aligned) 4f else 2f) * density
        canvas.drawCircle(cx, cy, radius, ringPaint)

        // Subtle inner guide ring
        ringPaint.color = ringColor
        ringPaint.strokeWidth = 1f * density
        canvas.drawCircle(cx, cy, radius * 0.72f, ringPaint)

        // Fixed device-heading notch at 12 o'clock
        markerPaint.color = if (aligned) alignedColor else textPrimaryColor
        arrowPath.reset()
        arrowPath.moveTo(cx, cy - radius - 12f * density)
        arrowPath.lineTo(cx - 6f * density, cy - radius - 2f * density)
        arrowPath.lineTo(cx + 6f * density, cy - radius - 2f * density)
        arrowPath.close()
        canvas.drawPath(arrowPath, markerPaint)

        // Rotating compass dial
        canvas.save()
        canvas.rotate(-azimuthDeg, cx, cy)

        for (i in 0 until 72) {
            val angleDeg = i * 5f
            val isMajor = angleDeg % 90f == 0f
            val isMid = angleDeg % 30f == 0f
            val tickLen = when {
                isMajor -> 12f * density
                isMid -> 8f * density
                else -> 4f * density
            }
            tickPaint.color = when {
                i == 0 -> alignedColor
                isMajor -> textPrimaryColor
                else -> textSecondaryColor
            }
            tickPaint.alpha = if (isMajor || isMid) 235 else 110
            tickPaint.strokeWidth = (if (isMajor) 2.4f else 1.2f) * density

            val rad = Math.toRadians((angleDeg - 90f).toDouble())
            val outerR = radius - 6f * density
            val innerR = outerR - tickLen
            canvas.drawLine(
                cx + (cos(rad) * outerR).toFloat(),
                cy + (sin(rad) * outerR).toFloat(),
                cx + (cos(rad) * innerR).toFloat(),
                cy + (sin(rad) * innerR).toFloat(),
                tickPaint
            )
        }

        // Cardinal letters
        cardinalPaint.textSize = 14f * density
        val fm = cardinalPaint.fontMetrics
        val textOffsetY = -(fm.ascent + fm.descent) / 2f
        val labelRadius = radius - 30f * density
        for (idx in 0 until 4) {
            val rad = Math.toRadians((idx * 90.0) - 90.0)
            val lx = cx + (cos(rad) * labelRadius).toFloat()
            val ly = cy + (sin(rad) * labelRadius).toFloat() + textOffsetY
            cardinalPaint.color = if (idx == 0) accentColor else textSecondaryColor
            canvas.drawText(cardinals[idx], lx, ly, cardinalPaint)
        }

        // Qibla needle pointing toward Kaaba azimuth on the dial
        canvas.save()
        canvas.rotate(qiblaBearingDeg, cx, cy)

        pointerPaint.color = if (aligned) alignedColor else accentColor
        arrowPath.reset()
        arrowPath.moveTo(cx, cy - radius + 16f * density)
        arrowPath.lineTo(cx - 10f * density, cy + 8f * density)
        arrowPath.lineTo(cx, cy - 2f * density)
        arrowPath.lineTo(cx + 10f * density, cy + 8f * density)
        arrowPath.close()
        canvas.drawPath(arrowPath, pointerPaint)

        // Small Kaaba diamond/square marker at needle tip
        val sq = 5.5f * density
        val sqY = cy - radius + 44f * density
        kaabaPaint.color = if (aligned) alignedColor else accentColor
        canvas.drawRect(cx - sq, sqY - sq, cx + sq, sqY + sq, kaabaPaint)

        canvas.restore()
        canvas.restore()

        // Center pivot cap
        dotPaint.color = if (aligned) alignedColor else accentColor
        canvas.drawCircle(cx, cy, 8f * density, dotPaint)
        dotPaint.color = surfaceColor
        canvas.drawCircle(cx, cy, 3.2f * density, dotPaint)
    }
}
