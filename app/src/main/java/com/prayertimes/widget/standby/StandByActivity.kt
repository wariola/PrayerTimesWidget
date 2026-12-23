package com.prayertimes.widget.standby

import android.content.Context
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.prayertimes.widget.R
import com.prayertimes.widget.data.AppLocaleHelper
import com.prayertimes.widget.data.PrayerPreferences

/**
 * Full-screen immersive StandBy Desk/Bedside Clock activity that can be launched manually
 * from the companion app or via long-press launcher app shortcut.
 */
class StandByActivity : AppCompatActivity() {

    private var controller: StandByClockController? = null

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocaleHelper.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
        }
        setContentView(R.layout.view_standby_clock)

        val insetsController = WindowCompat.getInsetsController(window, window.decorView)
        insetsController.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        insetsController.hide(WindowInsetsCompat.Type.systemBars())

        val prefs = PrayerPreferences(this)
        applyNightRedBrightness(prefs.standbyNightRedEnabled)

        controller = StandByClockController(
            context = this,
            rootView = findViewById(R.id.standby_root),
            onCloseRequested = { finish() },
            onNightRedToggled = { nightRed -> applyNightRedBrightness(nightRed) }
        )
    }

    override fun onResume() {
        super.onResume()
        controller?.start()
    }

    override fun onPause() {
        controller?.stop()
        super.onPause()
    }

    private fun applyNightRedBrightness(nightRed: Boolean) {
        val attrs = window.attributes
        attrs.screenBrightness = if (nightRed) {
            0.08f
        } else {
            WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        }
        window.attributes = attrs
    }
}
