package com.prayertimes.widget.data

import android.content.Context
import android.content.res.Configuration
import com.prayertimes.widget.model.AppLanguage

/**
 * Wraps a [Context] with the user's selected [AppLanguage] locale (defaulting to Bahasa Melayu)
 * so both activities and RemoteViews widgets render consistently regardless of OS locale.
 */
object AppLocaleHelper {

    fun wrap(base: Context, language: AppLanguage? = null): Context {
        val target = language ?: PrayerPreferences(base).appLanguage
        val config = Configuration(base.resources.configuration)
        config.setLocale(target.locale)
        return base.createConfigurationContext(config)
    }
}
