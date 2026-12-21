package com.prayertimes.widget.standby

import android.service.dreams.DreamService
import android.view.LayoutInflater
import com.prayertimes.widget.R
import com.prayertimes.widget.data.AppLocaleHelper
import com.prayertimes.widget.data.PrayerPreferences

/**
 * Native Android Screen Saver (`DreamService`) providing an iPhone StandBy-style
 * charging/docked prayer desk clock with Night Red Mode and OLED burn-in shift.
 */
class PrayerStandByDreamService : DreamService() {

    private var controller: StandByClockController? = null

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        val prefs = PrayerPreferences(this)
        isInteractive = true
        isFullscreen = true
        isScreenBright = !prefs.standbyNightRedEnabled

        val localized = AppLocaleHelper.wrap(this, prefs.appLanguage)
        val view = LayoutInflater.from(localized).inflate(R.layout.view_standby_clock, null)
        setContentView(view)

        controller = StandByClockController(
            context = localized,
            rootView = view,
            onCloseRequested = { finish() },
            onNightRedToggled = { nightRed -> isScreenBright = !nightRed }
        )
    }

    override fun onDreamingStarted() {
        super.onDreamingStarted()
        controller?.start()
    }

    override fun onDreamingStopped() {
        controller?.stop()
        super.onDreamingStopped()
    }

    override fun onDetachedFromWindow() {
        controller?.stop()
        controller = null
        super.onDetachedFromWindow()
    }
}
