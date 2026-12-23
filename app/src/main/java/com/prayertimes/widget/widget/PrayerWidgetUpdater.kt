package com.prayertimes.widget.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Build
import android.os.Bundle
import android.text.format.DateFormat
import android.util.SizeF
import android.view.View
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import com.prayertimes.widget.R
import com.prayertimes.widget.calculation.HijriDateFormatter
import com.prayertimes.widget.calculation.NextPrayerResolver
import com.prayertimes.widget.calculation.PrayerScheduleState
import com.prayertimes.widget.calculation.PrayerTimeCalculator
import com.prayertimes.widget.data.AppLocaleHelper
import com.prayertimes.widget.data.PrayerPreferences
import com.prayertimes.widget.location.DeviceLocationProvider
import com.prayertimes.widget.model.AppLanguage
import com.prayertimes.widget.model.PrayerType
import com.prayertimes.widget.model.UserLocation
import com.prayertimes.widget.model.WidgetColorTheme
import com.prayertimes.widget.notification.PrayerLiveUpdateManager
import com.prayertimes.widget.shortcut.AppShortcutManager
import com.prayertimes.widget.tile.PrayerQuickSettingsTileService
import com.prayertimes.widget.ui.DotMatrixClockRenderer
import com.prayertimes.widget.ui.MainActivity
import com.prayertimes.widget.ui.StyledClockRenderer
import com.prayertimes.widget.ui.ThemeTypography
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

/**
 * Computes prayer times for the device's current time zone and location and renders
 * localized, themed, responsive [RemoteViews] for every active home-screen widget instance.
 *
 * Supports 14 Light/Dark color palettes (including Liquid Glass, Material You Dynamic, Umar Pasha
 * Dot Matrix, and 7 OS themes with SIL OFL 1.1 hero clock bitmaps) and supplies a `Map<SizeF, RemoteViews>` on Android 12+
 * (API 31+, including Samsung Galaxy Z Fold series & tablets) for instant zero-flicker layout
 * transitions, as well as live Android 15+ widget picker previews (Home Screen & Keyguard/Hub).
 */
object PrayerWidgetUpdater {

    private val PREVIEW_FALLBACK_LOCATION = UserLocation(
        latitude = 3.1390,
        longitude = 101.6869,
        cityName = "Kuala Lumpur, MY",
        countryCode = "MY",
        isManual = true
    )

    suspend fun updateAllWidgets(
        context: Context,
        refreshDeviceLocation: Boolean = false
    ) {
        val appContext = context.applicationContext
        val appWidgetManager = AppWidgetManager.getInstance(appContext)
        val componentName = ComponentName(appContext, PrayerTimesWidgetProvider::class.java)
        val widgetIds = appWidgetManager.getAppWidgetIds(componentName)

        val prefs = PrayerPreferences(appContext)
        val location = resolveLocation(appContext, prefs, refreshDeviceLocation)

        updateWidgetsWithLocation(appContext, appWidgetManager, widgetIds, prefs, location)
    }

    fun updateWidgetsFromCache(
        context: Context,
        widgetIds: IntArray? = null
    ) {
        val appContext = context.applicationContext
        val appWidgetManager = AppWidgetManager.getInstance(appContext)
        val ids = widgetIds ?: appWidgetManager.getAppWidgetIds(
            ComponentName(appContext, PrayerTimesWidgetProvider::class.java)
        )

        val prefs = PrayerPreferences(appContext)
        val location = prefs.getSavedLocation()
        updateWidgetsWithLocation(appContext, appWidgetManager, ids, prefs, location)
    }

    fun buildPreviewRemoteViews(
        context: Context,
        variantOverride: WidgetLayoutVariant? = null
    ): RemoteViews {
        val appContext = context.applicationContext
        val prefs = PrayerPreferences(appContext)
        val language = prefs.appLanguage
        val theme = prefs.colorTheme
        val localizedContext = AppLocaleHelper.wrap(appContext, language)
        val zoneId = ZoneId.systemDefault()
        val now = ZonedDateTime.now(zoneId)
        val today = now.toLocalDate()
        val location = prefs.getSavedLocation() ?: PREVIEW_FALLBACK_LOCATION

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
        val scheduleState = NextPrayerResolver.resolve(now, todayTimes, tomorrowTimes)
        val use24Hour = prefs.use24HourOverride ?: DateFormat.is24HourFormat(appContext)

        val previewVariant = variantOverride ?: if (appContext.resources.configuration.smallestScreenWidthDp >= 600) {
            WidgetLayoutVariant.TABLET_DASHBOARD
        } else {
            WidgetLayoutVariant.MEDIUM_STRIP
        }

        val clockBitmap = renderSpecialClockBitmap(
            context = localizedContext,
            theme = theme,
            language = language,
            state = scheduleState,
            use24Hour = use24Hour,
            heightDp = if (previewVariant == WidgetLayoutVariant.TABLET_DASHBOARD) 28f else 22f
        )

        return buildVariantViews(
            context = localizedContext,
            language = language,
            theme = theme,
            variant = previewVariant,
            location = location,
            state = scheduleState,
            today = today,
            methodLabel = prefs.calculationMethod.shortName,
            use24Hour = use24Hour,
            specialClockBitmap = clockBitmap
        )
    }

    fun updateWidgetPickerPreview(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) return
        val appContext = context.applicationContext
        val isLargeScreen = appContext.resources.configuration.smallestScreenWidthDp >= 600
        runCatching {
            val appWidgetManager = AppWidgetManager.getInstance(appContext)
            val provider = ComponentName(appContext, PrayerTimesWidgetProvider::class.java)
            appWidgetManager.setWidgetPreview(
                provider,
                AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN,
                buildPreviewRemoteViews(
                    appContext,
                    if (isLargeScreen) WidgetLayoutVariant.TABLET_DASHBOARD else WidgetLayoutVariant.MEDIUM_STRIP
                )
            )
            appWidgetManager.setWidgetPreview(
                provider,
                AppWidgetProviderInfo.WIDGET_CATEGORY_KEYGUARD,
                buildPreviewRemoteViews(
                    appContext,
                    if (isLargeScreen) WidgetLayoutVariant.WIDE_UNFOLDED else WidgetLayoutVariant.COMPACT
                )
            )
        }
    }

    private suspend fun resolveLocation(
        context: Context,
        prefs: PrayerPreferences,
        refreshDeviceLocation: Boolean
    ): UserLocation? {
        val cached = prefs.getSavedLocation()
        if (cached != null && cached.isManual) {
            return cached
        }

        val locationProvider = DeviceLocationProvider(context)
        if (!locationProvider.hasLocationPermission()) {
            return cached
        }

        if (!refreshDeviceLocation && cached != null &&
            (!prefs.autoTravelLocationEnabled || !locationProvider.hasBackgroundLocationPermission())
        ) {
            return cached
        }

        val shouldFetch = refreshDeviceLocation ||
            cached == null ||
            (System.currentTimeMillis() - cached.updatedAtMillis) > LOCATION_STALE_MS

        if (shouldFetch) {
            val fresh = locationProvider.fetchLocation(requestFreshFix = refreshDeviceLocation)
            if (fresh != null) {
                if (!refreshDeviceLocation && cached != null &&
                    !DeviceLocationProvider.shouldAcceptLocationUpdate(
                        cached,
                        fresh.latitude,
                        fresh.longitude
                    )
                ) {
                    val refreshedTimestamp = cached.copy(updatedAtMillis = System.currentTimeMillis())
                    prefs.saveLocation(refreshedTimestamp)
                    return refreshedTimestamp
                }
                prefs.applyDetectedLocation(fresh)
                return fresh
            }
        }
        return cached
    }

    private fun updateWidgetsWithLocation(
        context: Context,
        appWidgetManager: AppWidgetManager,
        widgetIds: IntArray,
        prefs: PrayerPreferences,
        location: UserLocation?
    ) {
        val language = prefs.appLanguage
        val theme = prefs.colorTheme
        val localizedContext = AppLocaleHelper.wrap(context, language)
        val zoneId = ZoneId.systemDefault()
        val now = ZonedDateTime.now(zoneId)
        val today = now.toLocalDate()

        val scheduleState = if (location != null) {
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
            NextPrayerResolver.resolve(now, todayTimes, tomorrowTimes)
        } else {
            null
        }

        val use24Hour = prefs.use24HourOverride ?: DateFormat.is24HourFormat(context)
        val methodLabel = prefs.calculationMethod.shortName
        val sharedSpecialClockBitmap = if (location != null && scheduleState != null) {
            renderSpecialClockBitmap(localizedContext, theme, language, scheduleState, use24Hour, 22f)
        } else {
            null
        }
        val tabletSpecialClockBitmap = if (location != null && scheduleState != null) {
            renderSpecialClockBitmap(localizedContext, theme, language, scheduleState, use24Hour, 28f)
        } else {
            null
        }

        for (widgetId in widgetIds) {
            val views = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val sizeMap = mapOf(
                    SizeF(130f, 100f) to buildVariantViews(
                        localizedContext, language, theme, WidgetLayoutVariant.COMPACT, location, scheduleState, today, methodLabel, use24Hour, sharedSpecialClockBitmap
                    ),
                    SizeF(220f, 110f) to buildVariantViews(
                        localizedContext, language, theme, WidgetLayoutVariant.COVER_GRID, location, scheduleState, today, methodLabel, use24Hour, sharedSpecialClockBitmap
                    ),
                    SizeF(300f, 110f) to buildVariantViews(
                        localizedContext, language, theme, WidgetLayoutVariant.MEDIUM_STRIP, location, scheduleState, today, methodLabel, use24Hour, sharedSpecialClockBitmap
                    ),
                    SizeF(420f, 110f) to buildVariantViews(
                        localizedContext, language, theme, WidgetLayoutVariant.WIDE_UNFOLDED, location, scheduleState, today, methodLabel, use24Hour, sharedSpecialClockBitmap
                    ),
                    SizeF(220f, 220f) to buildVariantViews(
                        localizedContext, language, theme, WidgetLayoutVariant.LARGE_VERTICAL, location, scheduleState, today, methodLabel, use24Hour, sharedSpecialClockBitmap
                    ),
                    SizeF(480f, 220f) to buildVariantViews(
                        localizedContext, language, theme, WidgetLayoutVariant.TABLET_DASHBOARD, location, scheduleState, today, methodLabel, use24Hour, tabletSpecialClockBitmap
                    )
                )
                RemoteViews(sizeMap)
            } else {
                val options: Bundle = appWidgetManager.getAppWidgetOptions(widgetId)
                val minWidth = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 300)
                val minHeight = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 110)
                val variant = WidgetLayoutSelector.select(minWidth, minHeight)
                val clockBitmap = if (variant == WidgetLayoutVariant.TABLET_DASHBOARD) {
                    tabletSpecialClockBitmap
                } else {
                    sharedSpecialClockBitmap
                }
                buildVariantViews(
                    localizedContext, language, theme, variant, location, scheduleState, today, methodLabel, use24Hour, clockBitmap
                )
            }
            appWidgetManager.updateAppWidget(widgetId, views)
        }

        if (scheduleState != null && (widgetIds.isNotEmpty() || prefs.notificationsEnabled || prefs.liveUpdateEnabled)) {
            PrayerWidgetScheduler.scheduleNextBoundaryAlarm(
                context,
                scheduleState.nextPrayerTime.toInstant()
            )
        }

        updateWidgetPickerPreview(context)
        PrayerLiveUpdateManager.sync(context, now)
        PrayerQuickSettingsTileService.requestTileUpdate(context)
        AppShortcutManager.syncShortcuts(context)
    }

    private fun renderSpecialClockBitmap(
        context: Context,
        theme: WidgetColorTheme,
        language: AppLanguage,
        state: PrayerScheduleState,
        use24Hour: Boolean,
        heightDp: Float
    ): Bitmap? {
        val nextTimeText = state.nextPrayerTime.format(
            DateTimeFormatter.ofPattern(if (use24Hour) "HH:mm" else "h:mm a", language.locale)
        )
        return when (theme) {
            WidgetColorTheme.UMAR_PASHA -> DotMatrixClockRenderer.renderBitmap(
                context = context,
                text = nextTimeText,
                color = ContextCompat.getColor(context, theme.heroGoldColorRes),
                heightDp = heightDp
            )
            else -> if (ThemeTypography.fontAssetPathFor(theme) != null) {
                StyledClockRenderer.renderBitmap(
                    context = context,
                    theme = theme,
                    text = nextTimeText,
                    color = ContextCompat.getColor(context, theme.heroGoldColorRes),
                    heightDp = heightDp
                )
            } else {
                null
            }
        }
    }

    private fun buildVariantViews(
        context: Context,
        language: AppLanguage,
        theme: WidgetColorTheme,
        variant: WidgetLayoutVariant,
        location: UserLocation?,
        state: PrayerScheduleState?,
        today: LocalDate,
        methodLabel: String,
        use24Hour: Boolean,
        specialClockBitmap: Bitmap? = null
    ): RemoteViews {
        val layoutId = when (variant) {
            WidgetLayoutVariant.COMPACT -> R.layout.widget_prayer_compact
            WidgetLayoutVariant.COVER_GRID -> R.layout.widget_prayer_cover
            WidgetLayoutVariant.MEDIUM_STRIP -> R.layout.widget_prayer_medium
            WidgetLayoutVariant.WIDE_UNFOLDED -> R.layout.widget_prayer_wide
            WidgetLayoutVariant.LARGE_VERTICAL -> R.layout.widget_prayer_large
            WidgetLayoutVariant.TABLET_DASHBOARD -> R.layout.widget_prayer_tablet
        }

        val views = RemoteViews(context.packageName, layoutId)

        // Apply selected color palette to card surface, hero banner, icons, and typography
        val primaryColor = ContextCompat.getColor(context, theme.textPrimaryColorRes)
        val secondaryColor = ContextCompat.getColor(context, theme.textSecondaryColorRes)
        val heroTextColor = ContextCompat.getColor(context, theme.heroTextColorRes)
        val heroSubtextColor = ContextCompat.getColor(context, theme.heroSubtextColorRes)
        val heroGoldColor = ContextCompat.getColor(context, theme.heroGoldColorRes)
        val iconTintColor = ContextCompat.getColor(context, theme.iconTintColorRes)

        views.setInt(R.id.widget_root, "setBackgroundResource", theme.widgetBgRes)
        views.setInt(R.id.hero_container, "setBackgroundResource", theme.heroBgRes)
        views.setInt(R.id.iv_location, "setColorFilter", iconTintColor)
        views.setInt(R.id.btn_refresh, "setColorFilter", iconTintColor)

        views.setTextColor(R.id.tv_setup_title, primaryColor)
        views.setTextColor(R.id.tv_setup_subtitle, secondaryColor)
        views.setTextColor(
            R.id.tv_location,
            if (variant == WidgetLayoutVariant.COMPACT) secondaryColor else primaryColor
        )
        views.setTextColor(R.id.tv_next_prayer_header, heroSubtextColor)
        views.setTextColor(R.id.tv_next_prayer_name, heroTextColor)
        views.setTextColor(R.id.tv_next_prayer_time, heroGoldColor)
        views.setTextColor(R.id.tv_countdown, heroSubtextColor)

        // Explicitly bind static labels using localizedContext so launcher locale never overrides user choice
        views.setTextViewText(R.id.tv_setup_title, context.getString(R.string.widget_setup_title))
        views.setTextViewText(R.id.tv_setup_subtitle, context.getString(R.string.widget_setup_subtitle))
        views.setTextViewText(R.id.tv_next_prayer_header, context.getString(R.string.next_prayer_label))
        views.setTextViewCompoundDrawablesRelative(
            R.id.tv_next_prayer_header,
            if (theme == WidgetColorTheme.UMAR_PASHA) R.drawable.ic_dot_indicator_red else 0,
            0,
            0,
            0
        )

        // Root tap opens companion settings & full timetable
        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openAppPendingIntent = PendingIntent.getActivity(
            context,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_root, openAppPendingIntent)

        // Refresh icon triggers immediate location + prayer calculation refresh
        val refreshIntent = Intent(context, PrayerTimesWidgetProvider::class.java).apply {
            action = PrayerTimesWidgetProvider.ACTION_REFRESH_WIDGET
        }
        val refreshPendingIntent = PendingIntent.getBroadcast(
            context,
            1,
            refreshIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.btn_refresh, refreshPendingIntent)

        if (location == null || state == null) {
            views.setViewVisibility(R.id.content_container, View.GONE)
            views.setViewVisibility(R.id.setup_container, View.VISIBLE)
            return views
        }

        views.setViewVisibility(R.id.setup_container, View.GONE)
        views.setViewVisibility(R.id.content_container, View.VISIBLE)

        val locale = language.locale
        val timeFormatter = DateTimeFormatter.ofPattern(if (use24Hour) "HH:mm" else "h:mm a", locale)
        val compactFormatter = DateTimeFormatter.ofPattern(if (use24Hour) "HH:mm" else "h:mm", locale)
        val gregorianFormatter = DateTimeFormatter.ofPattern("EEE, d MMM", locale)

        views.setTextViewText(R.id.tv_location, location.displayLabel())

        val prayerDisplayName = state.nextPrayer.labelFor(language, short = false)
        val nextLabel = if (state.isNextPrayerTomorrow) {
            "$prayerDisplayName (${context.getString(R.string.tomorrow_suffix)})"
        } else {
            prayerDisplayName
        }
        views.setTextViewText(R.id.tv_next_prayer_name, nextLabel)

        val formattedNextTime = state.nextPrayerTime.format(timeFormatter)
        views.setTextViewText(R.id.tv_next_prayer_time, formattedNextTime)
        if (ThemeTypography.usesCustomWidgetClockBitmap(theme)) {
            val clockBitmap = specialClockBitmap ?: renderSpecialClockBitmap(
                context = context,
                theme = theme,
                language = language,
                state = state,
                use24Hour = use24Hour,
                heightDp = if (variant == WidgetLayoutVariant.TABLET_DASHBOARD) 28f else 22f
            )
            if (clockBitmap != null) {
                views.setImageViewBitmap(R.id.iv_next_prayer_time_dots, clockBitmap)
                views.setContentDescription(R.id.iv_next_prayer_time_dots, formattedNextTime)
                views.setViewVisibility(R.id.tv_next_prayer_time, View.GONE)
                views.setViewVisibility(R.id.iv_next_prayer_time_dots, View.VISIBLE)
            }
        } else {
            views.setViewVisibility(R.id.tv_next_prayer_time, View.VISIBLE)
            views.setViewVisibility(R.id.iv_next_prayer_time_dots, View.GONE)
        }

        views.setTextViewText(
            R.id.tv_countdown,
            NextPrayerResolver.formatCountdown(state.timeRemaining, language)
        )

        if (variant != WidgetLayoutVariant.COMPACT) {
            val hijri = HijriDateFormatter.format(today, language)
            val gregorian = today.format(gregorianFormatter)
            val dateHeader = when (variant) {
                WidgetLayoutVariant.LARGE_VERTICAL,
                WidgetLayoutVariant.WIDE_UNFOLDED,
                WidgetLayoutVariant.TABLET_DASHBOARD ->
                    if (hijri.isNotBlank()) "$hijri • $gregorian" else gregorian
                else -> hijri.ifBlank { gregorian }
            }
            views.setTextViewText(R.id.tv_hijri_date, dateHeader)
            views.setTextColor(R.id.tv_hijri_date, secondaryColor)

            if (variant == WidgetLayoutVariant.LARGE_VERTICAL ||
                variant == WidgetLayoutVariant.WIDE_UNFOLDED ||
                variant == WidgetLayoutVariant.TABLET_DASHBOARD
            ) {
                views.setTextViewText(R.id.tv_method_badge, methodLabel)
                views.setTextColor(R.id.tv_method_badge, secondaryColor)
                views.setInt(R.id.tv_method_badge, "setBackgroundResource", theme.itemBgRes)
            }

            if (variant == WidgetLayoutVariant.TABLET_DASHBOARD) {
                views.setTextViewText(
                    R.id.tv_tablet_schedule_title,
                    context.getString(R.string.section_today_schedule)
                )
                views.setTextColor(R.id.tv_tablet_schedule_title, secondaryColor)
            }

            val useShortLabels = variant == WidgetLayoutVariant.MEDIUM_STRIP
            val slotFormatter = when (variant) {
                WidgetLayoutVariant.LARGE_VERTICAL,
                WidgetLayoutVariant.WIDE_UNFOLDED,
                WidgetLayoutVariant.TABLET_DASHBOARD -> timeFormatter
                else -> compactFormatter
            }

            bindPrayerSchedule(
                context = context,
                language = language,
                theme = theme,
                views = views,
                state = state,
                formatter = slotFormatter,
                useShortLabels = useShortLabels
            )
        }

        return views
    }

    private fun bindPrayerSchedule(
        context: Context,
        language: AppLanguage,
        theme: WidgetColorTheme,
        views: RemoteViews,
        state: PrayerScheduleState,
        formatter: DateTimeFormatter,
        useShortLabels: Boolean
    ) {
        val activeTextColor = ContextCompat.getColor(context, theme.pillTextColorRes)
        val primaryTextColor = ContextCompat.getColor(context, theme.textPrimaryColorRes)
        val secondaryTextColor = ContextCompat.getColor(context, theme.textSecondaryColorRes)
        val passedTextColor = ContextCompat.getColor(context, theme.textPassedColorRes)

        val now = ZonedDateTime.now(state.nextPrayerTime.zone)

        val slots = listOf(
            PrayerSlot(PrayerType.FAJR, R.id.slot_fajr, R.id.tv_fajr_label, R.id.tv_fajr_time),
            PrayerSlot(PrayerType.SUNRISE, R.id.slot_sunrise, R.id.tv_sunrise_label, R.id.tv_sunrise_time),
            PrayerSlot(PrayerType.DHUHR, R.id.slot_dhuhr, R.id.tv_dhuhr_label, R.id.tv_dhuhr_time),
            PrayerSlot(PrayerType.ASR, R.id.slot_asr, R.id.tv_asr_label, R.id.tv_asr_time),
            PrayerSlot(PrayerType.MAGHRIB, R.id.slot_maghrib, R.id.tv_maghrib_label, R.id.tv_maghrib_time),
            PrayerSlot(PrayerType.ISHA, R.id.slot_isha, R.id.tv_isha_label, R.id.tv_isha_time)
        )

        for (slot in slots) {
            val prayerTime = state.todayTimes.timeFor(slot.type)
            val isNextToday = !state.isNextPrayerTomorrow && state.nextPrayer == slot.type
            val hasPassed = prayerTime.isBefore(now)

            views.setTextViewText(
                slot.labelViewId,
                slot.type.labelFor(language, short = useShortLabels)
            )
            views.setTextViewText(slot.timeViewId, prayerTime.format(formatter))

            views.setInt(
                slot.containerId,
                "setBackgroundResource",
                if (isNextToday) theme.activePillRes else theme.itemBgRes
            )

            val labelColor = when {
                isNextToday -> activeTextColor
                hasPassed -> passedTextColor
                else -> secondaryTextColor
            }
            val timeColor = when {
                isNextToday -> activeTextColor
                hasPassed -> passedTextColor
                else -> primaryTextColor
            }

            views.setTextColor(slot.labelViewId, labelColor)
            views.setTextColor(slot.timeViewId, timeColor)
        }
    }

    private data class PrayerSlot(
        val type: PrayerType,
        val containerId: Int,
        val labelViewId: Int,
        val timeViewId: Int
    )

    private const val LOCATION_STALE_MS = 30 * 60 * 1000L
}
