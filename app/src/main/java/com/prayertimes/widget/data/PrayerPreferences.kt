package com.prayertimes.widget.data

import android.content.Context
import android.content.SharedPreferences
import com.prayertimes.widget.model.AppLanguage
import com.prayertimes.widget.model.AsrMethod
import com.prayertimes.widget.model.CalculationMethod
import com.prayertimes.widget.model.HighLatitudeRule
import com.prayertimes.widget.model.UserLocation
import com.prayertimes.widget.model.WidgetColorTheme

/**
 * SharedPreferences-backed storage for prayer calculation preferences, display language,
 * color theme, and cached device location.
 *
 * Defaults to Bahasa Melayu ([AppLanguage.MALAY]), [CalculationMethod.JAKIM] (Malaysia),
 * and [WidgetColorTheme.EMERALD].
 */
class PrayerPreferences(context: Context) {

    private val prefs: SharedPreferences = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var appLanguage: AppLanguage
        get() = AppLanguage.fromCodeOrDefault(prefs.getString(KEY_LANGUAGE, null), AppLanguage.MALAY)
        set(value) {
            prefs.edit().putString(KEY_LANGUAGE, value.code).apply()
        }

    var colorTheme: WidgetColorTheme
        get() = WidgetColorTheme.fromNameOrDefault(
            prefs.getString(KEY_COLOR_THEME, null),
            WidgetColorTheme.EMERALD
        )
        set(value) {
            prefs.edit().putString(KEY_COLOR_THEME, value.name).apply()
        }

    var calculationMethod: CalculationMethod
        get() = CalculationMethod.fromNameOrDefault(
            prefs.getString(KEY_CALC_METHOD, null),
            CalculationMethod.JAKIM
        )
        set(value) {
            prefs.edit()
                .putString(KEY_CALC_METHOD, value.name)
                .putBoolean(KEY_CALC_METHOD_EXPLICIT, true)
                .apply()
        }

    val isCalculationMethodCustomized: Boolean
        get() = prefs.getBoolean(KEY_CALC_METHOD_EXPLICIT, false)

    var asrMethod: AsrMethod
        get() = AsrMethod.fromNameOrDefault(prefs.getString(KEY_ASR_METHOD, null))
        set(value) {
            prefs.edit().putString(KEY_ASR_METHOD, value.name).apply()
        }

    var highLatitudeRule: HighLatitudeRule
        get() = HighLatitudeRule.fromNameOrDefault(prefs.getString(KEY_HIGH_LAT_RULE, null))
        set(value) {
            prefs.edit().putString(KEY_HIGH_LAT_RULE, value.name).apply()
        }

    /**
     * Null means follow Android system 12/24-hour setting; true = force 24h; false = force 12h.
     */
    var use24HourOverride: Boolean?
        get() = when (prefs.getInt(KEY_TIME_FORMAT_MODE, TIME_FORMAT_SYSTEM)) {
            TIME_FORMAT_24H -> true
            TIME_FORMAT_12H -> false
            else -> null
        }
        set(value) {
            val encoded = when (value) {
                true -> TIME_FORMAT_24H
                false -> TIME_FORMAT_12H
                null -> TIME_FORMAT_SYSTEM
            }
            prefs.edit().putInt(KEY_TIME_FORMAT_MODE, encoded).apply()
        }

    fun getSavedLocation(): UserLocation? {
        if (!prefs.contains(KEY_LATITUDE) || !prefs.contains(KEY_LONGITUDE)) {
            return null
        }
        val lat = java.lang.Double.longBitsToDouble(prefs.getLong(KEY_LATITUDE, 0L))
        val lon = java.lang.Double.longBitsToDouble(prefs.getLong(KEY_LONGITUDE, 0L))
        if (lat.isNaN() || lon.isNaN()) return null
        return UserLocation(
            latitude = lat,
            longitude = lon,
            cityName = prefs.getString(KEY_CITY_NAME, "") ?: "",
            countryCode = prefs.getString(KEY_COUNTRY_CODE, null),
            isManual = prefs.getBoolean(KEY_IS_MANUAL_LOCATION, false),
            updatedAtMillis = prefs.getLong(KEY_LOCATION_UPDATED_AT, 0L)
        )
    }

    fun saveLocation(location: UserLocation) {
        prefs.edit()
            .putLong(KEY_LATITUDE, java.lang.Double.doubleToRawLongBits(location.latitude))
            .putLong(KEY_LONGITUDE, java.lang.Double.doubleToRawLongBits(location.longitude))
            .putString(KEY_CITY_NAME, location.cityName)
            .putString(KEY_COUNTRY_CODE, location.countryCode)
            .putBoolean(KEY_IS_MANUAL_LOCATION, location.isManual)
            .putLong(KEY_LOCATION_UPDATED_AT, location.updatedAtMillis)
            .apply()
    }

    fun clearManualLocationFlag() {
        prefs.edit().putBoolean(KEY_IS_MANUAL_LOCATION, false).apply()
    }

    var notificationsEnabled: Boolean
        get() = prefs.getBoolean(KEY_NOTIFICATIONS_ENABLED, false)
        set(value) {
            prefs.edit().putBoolean(KEY_NOTIFICATIONS_ENABLED, value).apply()
        }

    var lastNotifiedPrayerKey: String?
        get() = prefs.getString(KEY_LAST_NOTIFIED_PRAYER, null)
        set(value) {
            prefs.edit().putString(KEY_LAST_NOTIFIED_PRAYER, value).apply()
        }

    var liveUpdateEnabled: Boolean
        get() = prefs.getBoolean(KEY_LIVE_UPDATE_ENABLED, false)
        set(value) {
            prefs.edit().putBoolean(KEY_LIVE_UPDATE_ENABLED, value).apply()
        }

    var dynamicAppIconEnabled: Boolean
        get() = prefs.getBoolean(KEY_DYNAMIC_APP_ICON_ENABLED, true)
        set(value) {
            prefs.edit().putBoolean(KEY_DYNAMIC_APP_ICON_ENABLED, value).apply()
        }

    var autoTravelLocationEnabled: Boolean
        get() = prefs.getBoolean(KEY_AUTO_TRAVEL_LOCATION, false)
        set(value) {
            prefs.edit().putBoolean(KEY_AUTO_TRAVEL_LOCATION, value).apply()
        }

    var autoSwitchCalcMethodEnabled: Boolean
        get() = prefs.getBoolean(KEY_AUTO_SWITCH_CALC_METHOD, true)
        set(value) {
            prefs.edit().putBoolean(KEY_AUTO_SWITCH_CALC_METHOD, value).apply()
        }

    var standbyNightRedEnabled: Boolean
        get() = prefs.getBoolean(KEY_STANDBY_NIGHT_RED, false)
        set(value) {
            prefs.edit().putBoolean(KEY_STANDBY_NIGHT_RED, value).apply()
        }

    fun applyAutoCalculationMethod(method: CalculationMethod): Boolean {
        if (calculationMethod == method) return false
        prefs.edit().putString(KEY_CALC_METHOD, method.name).apply()
        return true
    }

    fun applyDetectedLocation(fresh: UserLocation): Boolean {
        saveLocation(fresh)
        if (autoSwitchCalcMethodEnabled && !fresh.countryCode.isNullOrBlank()) {
            return applyAutoCalculationMethod(
                CalculationMethod.defaultForCountryCode(fresh.countryCode)
            )
        }
        return false
    }

    companion object {
        private const val PREFS_NAME = "prayer_times_widget_prefs"
        private const val KEY_LANGUAGE = "app_language"
        private const val KEY_COLOR_THEME = "color_theme"
        private const val KEY_CALC_METHOD = "calc_method"
        private const val KEY_CALC_METHOD_EXPLICIT = "calc_method_explicit"
        private const val KEY_ASR_METHOD = "asr_method"
        private const val KEY_HIGH_LAT_RULE = "high_lat_rule"
        private const val KEY_TIME_FORMAT_MODE = "time_format_mode"
        private const val KEY_NOTIFICATIONS_ENABLED = "notifications_enabled"
        private const val KEY_LAST_NOTIFIED_PRAYER = "last_notified_prayer_key"
        private const val KEY_LIVE_UPDATE_ENABLED = "live_update_enabled"
        private const val KEY_DYNAMIC_APP_ICON_ENABLED = "dynamic_app_icon_enabled"
        private const val KEY_AUTO_TRAVEL_LOCATION = "auto_travel_location_enabled"
        private const val KEY_AUTO_SWITCH_CALC_METHOD = "auto_switch_calc_method_enabled"
        private const val KEY_STANDBY_NIGHT_RED = "standby_night_red_enabled"
        private const val KEY_LATITUDE = "location_lat_bits"
        private const val KEY_LONGITUDE = "location_lon_bits"
        private const val KEY_CITY_NAME = "location_city"
        private const val KEY_COUNTRY_CODE = "location_country_code"
        private const val KEY_IS_MANUAL_LOCATION = "location_is_manual"
        private const val KEY_LOCATION_UPDATED_AT = "location_updated_at"

        private const val TIME_FORMAT_SYSTEM = 0
        private const val TIME_FORMAT_12H = 1
        private const val TIME_FORMAT_24H = 2
    }
}
