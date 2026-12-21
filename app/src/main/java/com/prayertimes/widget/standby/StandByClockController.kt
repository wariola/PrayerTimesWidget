package com.prayertimes.widget.standby

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.text.format.DateFormat
import android.view.View
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.prayertimes.widget.R
import com.prayertimes.widget.calculation.HijriDateFormatter
import com.prayertimes.widget.calculation.NextPrayerResolver
import com.prayertimes.widget.calculation.PrayerTimeCalculator
import com.prayertimes.widget.data.AppLocaleHelper
import com.prayertimes.widget.data.PrayerPreferences
import com.prayertimes.widget.model.PrayerType
import com.prayertimes.widget.model.WidgetColorTheme
import com.prayertimes.widget.notification.PrayerLiveUpdateManager
import com.prayertimes.widget.ui.DotMatrixClockRenderer
import com.prayertimes.widget.ui.FlipClockRenderer
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.cos
import kotlin.math.sin

/**
 * Shared controller binding `view_standby_clock.xml` (both portrait and landscape 2-pane)
 * for [PrayerStandByDreamService] and [StandByActivity].
 *
 * Supports theme-matched giant clocks (Dot-Matrix for Umar Pasha, Flip-Clock for HTC Sense),
 * AMOLED Night Red Mode, and subtle per-minute OLED burn-in pixel shift.
 */
class StandByClockController(
    private val context: Context,
    private val rootView: View,
    private val onCloseRequested: () -> Unit,
    private val onNightRedToggled: (Boolean) -> Unit = {}
) {
    private val prefs = PrayerPreferences(context)
    private val handler = Handler(Looper.getMainLooper())
    private var running = false
    private var minuteTick = 0L

    private val shiftContainer: View = rootView.findViewById(R.id.standby_shift_container)
    private val tvClock: TextView = rootView.findViewById(R.id.tv_standby_clock)
    private val ivClockArt: ImageView = rootView.findViewById(R.id.iv_standby_clock_art)
    private val tvDate: TextView = rootView.findViewById(R.id.tv_standby_date)
    private val tvLocation: TextView = rootView.findViewById(R.id.tv_standby_location)
    private val heroBox: View = rootView.findViewById(R.id.standby_hero_box)
    private val tvNextLabel: TextView = rootView.findViewById(R.id.tv_standby_next_label)
    private val tvNextName: TextView = rootView.findViewById(R.id.tv_standby_next_name)
    private val tvNextTime: TextView = rootView.findViewById(R.id.tv_standby_next_time)
    private val tvCountdown: TextView = rootView.findViewById(R.id.tv_standby_countdown)
    private val progressBar: ProgressBar = rootView.findViewById(R.id.progress_standby)
    private val btnNightRed: TextView = rootView.findViewById(R.id.btn_standby_night_red)
    private val btnClose: TextView = rootView.findViewById(R.id.btn_standby_close)

    private val slots: List<SlotViews> = listOf(
        SlotViews(PrayerType.FAJR, rootView.findViewById(R.id.slot_standby_fajr), rootView.findViewById(R.id.tv_standby_fajr_label), rootView.findViewById(R.id.tv_standby_fajr_time)),
        SlotViews(PrayerType.SUNRISE, rootView.findViewById(R.id.slot_standby_sunrise), rootView.findViewById(R.id.tv_standby_sunrise_label), rootView.findViewById(R.id.tv_standby_sunrise_time)),
        SlotViews(PrayerType.DHUHR, rootView.findViewById(R.id.slot_standby_dhuhr), rootView.findViewById(R.id.tv_standby_dhuhr_label), rootView.findViewById(R.id.tv_standby_dhuhr_time)),
        SlotViews(PrayerType.ASR, rootView.findViewById(R.id.slot_standby_asr), rootView.findViewById(R.id.tv_standby_asr_label), rootView.findViewById(R.id.tv_standby_asr_time)),
        SlotViews(PrayerType.MAGHRIB, rootView.findViewById(R.id.slot_standby_maghrib), rootView.findViewById(R.id.tv_standby_maghrib_label), rootView.findViewById(R.id.tv_standby_maghrib_time)),
        SlotViews(PrayerType.ISHA, rootView.findViewById(R.id.slot_standby_isha), rootView.findViewById(R.id.tv_standby_isha_label), rootView.findViewById(R.id.tv_standby_isha_time))
    )

    private val tickRunnable = object : Runnable {
        override fun run() {
            if (!running) return
            minuteTick++
            render()
            scheduleNextMinuteTick()
        }
    }

    init {
        btnClose.setOnClickListener { onCloseRequested() }
        btnNightRed.setOnClickListener {
            val next = !prefs.standbyNightRedEnabled
            prefs.standbyNightRedEnabled = next
            onNightRedToggled(next)
            render()
        }
    }

    fun start() {
        running = true
        render()
        scheduleNextMinuteTick()
    }

    fun stop() {
        running = false
        handler.removeCallbacks(tickRunnable)
    }

    fun render() {
        val language = prefs.appLanguage
        val theme = prefs.colorTheme
        val nightRed = prefs.standbyNightRedEnabled
        val localized = AppLocaleHelper.wrap(context, language)
        val density = context.resources.displayMetrics.density

        val zoneId = ZoneId.systemDefault()
        val now = ZonedDateTime.now(zoneId)
        val today = now.toLocalDate()
        val use24Hour = prefs.use24HourOverride ?: DateFormat.is24HourFormat(context)
        val timePattern = if (use24Hour) "HH:mm" else "h:mm a"
        val timeFormatter = DateTimeFormatter.ofPattern(timePattern, language.locale)
        val clockText = now.format(timeFormatter)

        // Colors: AMOLED dim red mode vs theme dark StandBy palette
        val bgColor = if (nightRed) Color.BLACK else Color.parseColor("#060809")
        val primaryColor = if (nightRed) Color.parseColor("#E03A2E") else Color.WHITE
        val secondaryColor = if (nightRed) Color.parseColor("#8F261E") else Color.parseColor("#B8C0C8")
        val accentBg = if (nightRed) Color.parseColor("#2B0B08") else ContextCompat.getColor(localized, theme.pillBgColorRes)
        val accentText = if (nightRed) Color.parseColor("#FF5A4E") else ContextCompat.getColor(localized, theme.pillTextColorRes)
        val goldColor = if (nightRed) Color.parseColor("#E03A2E") else ContextCompat.getColor(localized, theme.heroGoldColorRes)
        val boxBg = if (nightRed) Color.parseColor("#140504") else Color.parseColor("#1AFFFFFF")
        val slotBg = if (nightRed) Color.parseColor("#120504") else Color.parseColor("#14FFFFFF")
        val strokeColor = if (nightRed) Color.parseColor("#3D100C") else Color.parseColor("#26FFFFFF")

        val isMono = theme == WidgetColorTheme.UMAR_PASHA
        val boldFont = if (isMono) Typeface.create(Typeface.MONOSPACE, Typeface.BOLD) else Typeface.DEFAULT_BOLD
        val regularFont = if (isMono) Typeface.MONOSPACE else Typeface.DEFAULT

        rootView.setBackgroundColor(bgColor)

        val (shiftXdp, shiftYdp) = computeBurnInOffsetDp(minuteTick)
        shiftContainer.translationX = shiftXdp * density
        shiftContainer.translationY = shiftYdp * density

        val pillRadius = 10f * density
        btnNightRed.text = localized.getString(
            if (nightRed) R.string.standby_night_red_on else R.string.standby_night_red_off
        )
        btnNightRed.setTextColor(if (nightRed) accentText else primaryColor)
        btnNightRed.background = roundedBox(if (nightRed) accentBg else boxBg, strokeColor, pillRadius, density)
        btnClose.text = localized.getString(R.string.standby_close)
        btnClose.setTextColor(secondaryColor)
        btnClose.background = roundedBox(boxBg, strokeColor, pillRadius, density)

        heroBox.background = roundedBox(boxBg, strokeColor, 16f * density, density)
        tvNextLabel.text = localized.getString(R.string.next_prayer_label)
        tvNextLabel.setTextColor(secondaryColor)
        tvNextLabel.typeface = boldFont
        tvNextName.typeface = boldFont
        tvNextName.setTextColor(primaryColor)
        tvNextTime.typeface = boldFont
        tvNextTime.setTextColor(goldColor)
        tvCountdown.typeface = regularFont
        tvCountdown.setTextColor(secondaryColor)

        progressBar.progressTintList = ColorStateList.valueOf(if (nightRed) Color.parseColor("#B82920") else ContextCompat.getColor(localized, theme.pillBgColorRes))
        progressBar.progressBackgroundTintList = ColorStateList.valueOf(strokeColor)

        // Render giant live clock
        tvClock.text = clockText
        tvClock.setTextColor(primaryColor)
        tvClock.typeface = boldFont
        when (theme) {
            WidgetColorTheme.UMAR_PASHA -> {
                val bmp = DotMatrixClockRenderer.renderBitmap(
                    context = localized,
                    text = clockText,
                    color = primaryColor,
                    heightDp = 60f
                )
                ivClockArt.setImageBitmap(bmp)
                ivClockArt.contentDescription = clockText
                ivClockArt.visibility = View.VISIBLE
                tvClock.visibility = View.GONE
            }
            WidgetColorTheme.HTC_SENSE -> {
                val bmp = if (nightRed) {
                    FlipClockRenderer.renderBitmap(
                        context = localized,
                        text = clockText,
                        numeralColor = Color.parseColor("#E03A2E"),
                        tileHeightDp = 64f,
                        tileTopColor = Color.parseColor("#1D0706"),
                        tileBottomColor = Color.parseColor("#110403"),
                        tileBorderColor = Color.parseColor("#4A1410"),
                        hingeColor = Color.parseColor("#CC000000")
                    )
                } else {
                    FlipClockRenderer.renderBitmap(
                        context = localized,
                        text = clockText,
                        numeralColor = Color.WHITE,
                        tileHeightDp = 64f,
                        tileTopColor = Color.parseColor("#3A4047"),
                        tileBottomColor = Color.parseColor("#1E2227"),
                        tileBorderColor = Color.parseColor("#4E5760"),
                        hingeColor = Color.parseColor("#99000000")
                    )
                }
                ivClockArt.setImageBitmap(bmp)
                ivClockArt.contentDescription = clockText
                ivClockArt.visibility = View.VISIBLE
                tvClock.visibility = View.GONE
            }
            else -> {
                ivClockArt.setImageDrawable(null)
                ivClockArt.visibility = View.GONE
                tvClock.visibility = View.VISIBLE
            }
        }

        val hijri = HijriDateFormatter.format(today, language)
        val greg = today.format(DateTimeFormatter.ofPattern("EEEE, d MMM yyyy", language.locale))
        tvDate.text = if (hijri.isNotBlank()) "$hijri • $greg" else greg
        tvDate.setTextColor(secondaryColor)
        tvDate.typeface = regularFont

        val location = prefs.getSavedLocation()
        if (location == null) {
            tvLocation.text = localized.getString(R.string.location_not_set)
            tvLocation.setTextColor(secondaryColor)
            tvNextName.text = localized.getString(R.string.widget_setup_title)
            tvNextTime.text = "--:--"
            tvCountdown.text = localized.getString(R.string.location_prompt_short)
            progressBar.progress = 0
            for (slot in slots) {
                slot.labelView.text = slot.type.labelFor(language, short = true)
                slot.timeView.text = "--:--"
                slot.container.background = roundedBox(slotBg, strokeColor, 10f * density, density)
                slot.labelView.setTextColor(secondaryColor)
                slot.timeView.setTextColor(primaryColor)
            }
            return
        }

        tvLocation.text = location.displayLabel()
        tvLocation.setTextColor(secondaryColor)

        val todayTimes = PrayerTimeCalculator.calculate(
            date = today,
            latitude = location.latitude,
            longitude = location.longitude,
            zoneId = zoneId,
            method = prefs.calculationMethod,
            asrMethod = prefs.asrMethod,
            highLatitudeRule = prefs.highLatitudeRule
        )
        val tomorrowTimes = PrayerTimeCalculator.calculate(
            date = today.plusDays(1),
            latitude = location.latitude,
            longitude = location.longitude,
            zoneId = zoneId,
            method = prefs.calculationMethod,
            asrMethod = prefs.asrMethod,
            highLatitudeRule = prefs.highLatitudeRule
        )
        val state = NextPrayerResolver.resolve(now, todayTimes, tomorrowTimes)
        val nextLabel = state.nextPrayer.labelFor(language)
        tvNextName.text = if (state.isNextPrayerTomorrow) {
            "$nextLabel (${localized.getString(R.string.tomorrow_suffix)})"
        } else {
            nextLabel
        }
        tvNextTime.text = state.nextPrayerTime.format(timeFormatter)
        tvCountdown.text = NextPrayerResolver.formatCountdown(state.timeRemaining, language)

        val previousBoundary = if (state.isNextPrayerTomorrow) {
            todayTimes.isha
        } else {
            todayTimes.asOrderedList().lastOrNull { (_, t) -> !t.isAfter(now) }?.second
                ?: PrayerTimeCalculator.calculate(
                    date = today.minusDays(1),
                    latitude = location.latitude,
                    longitude = location.longitude,
                    zoneId = zoneId,
                    method = prefs.calculationMethod,
                    asrMethod = prefs.asrMethod,
                    highLatitudeRule = prefs.highLatitudeRule
                ).isha
        }
        progressBar.progress = PrayerLiveUpdateManager.computeProgressPercent(
            periodStart = previousBoundary,
            periodEnd = state.nextPrayerTime,
            now = now
        )

        val slotRadius = 10f * density
        for (slot in slots) {
            val isNextToday = !state.isNextPrayerTomorrow && state.nextPrayer == slot.type
            val time = todayTimes.timeFor(slot.type)
            val passed = time.isBefore(now)

            slot.labelView.text = slot.type.labelFor(language, short = true)
            slot.labelView.typeface = boldFont
            slot.timeView.text = time.format(timeFormatter)
            slot.timeView.typeface = boldFont

            slot.container.background = roundedBox(
                fillColor = if (isNextToday) accentBg else slotBg,
                strokeColor = if (isNextToday) accentBg else strokeColor,
                radiusPx = slotRadius,
                density = density
            )
            val lc = when {
                isNextToday -> accentText
                passed -> Color.argb(120, Color.red(secondaryColor), Color.green(secondaryColor), Color.blue(secondaryColor))
                else -> secondaryColor
            }
            val tc = when {
                isNextToday -> accentText
                passed -> Color.argb(120, Color.red(primaryColor), Color.green(primaryColor), Color.blue(primaryColor))
                else -> primaryColor
            }
            slot.labelView.setTextColor(lc)
            slot.timeView.setTextColor(tc)
        }
    }

    private fun scheduleNextMinuteTick() {
        handler.removeCallbacks(tickRunnable)
        val nowMs = System.currentTimeMillis()
        val delayMs = (60_000L - (nowMs % 60_000L)).coerceAtLeast(1_000L)
        handler.postDelayed(tickRunnable, delayMs)
    }

    private fun roundedBox(fillColor: Int, strokeColor: Int, radiusPx: Float, density: Float): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radiusPx
            setColor(fillColor)
            setStroke((1f * density).toInt().coerceAtLeast(1), strokeColor)
        }
    }

    private data class SlotViews(
        val type: PrayerType,
        val container: View,
        val labelView: TextView,
        val timeView: TextView
    )

    companion object {
        /**
         * Pure deterministic OLED burn-in protection shift bounded strictly within `[-8dp, +8dp]`.
         */
        fun computeBurnInOffsetDp(minuteTick: Long): Pair<Float, Float> {
            val angle = (minuteTick % 12L) * (Math.PI / 6.0)
            val x = (cos(angle) * 6.0).toFloat().coerceIn(-8f, 8f)
            val y = (sin(angle * 2.0) * 5.0).toFloat().coerceIn(-8f, 8f)
            return x to y
        }
    }
}
