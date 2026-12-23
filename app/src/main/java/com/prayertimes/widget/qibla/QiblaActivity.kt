package com.prayertimes.widget.qibla

import android.content.Context
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.Bundle
import android.view.HapticFeedbackConstants
import android.view.Surface
import android.view.View
import android.view.WindowManager
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.prayertimes.widget.R
import com.prayertimes.widget.data.AppLocaleHelper
import com.prayertimes.widget.data.PrayerPreferences
import com.prayertimes.widget.model.AppLanguage
import com.prayertimes.widget.ui.ThemeTypography
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Built-in offline Qibla compass powered by Android's `TYPE_ROTATION_VECTOR` sensor
 * (with accelerometer + magnetometer fallback), geomagnetic declination correction to true north,
 * and debounced haptic feedback when aligned with the Kaaba.
 */
class QiblaActivity : AppCompatActivity(), SensorEventListener {

    private lateinit var prefs: PrayerPreferences
    private lateinit var sensorManager: SensorManager
    private lateinit var compassView: QiblaCompassView
    private lateinit var tvGuidance: TextView
    private lateinit var tvLocation: TextView
    private lateinit var tvBearingValue: TextView
    private lateinit var tvHeadingValue: TextView
    private lateinit var tvDistance: TextView
    private lateinit var tvSensorStatus: TextView

    private var rotationSensor: Sensor? = null
    private var accelSensor: Sensor? = null
    private var magSensor: Sensor? = null
    private var usingFallbackSensors = false
    private var hasCompassSensor = false

    private val gravity = FloatArray(3)
    private val geomagnetic = FloatArray(3)
    private var hasGravity = false
    private var hasGeomagnetic = false
    private val rotationMatrix = FloatArray(9)
    private val remappedMatrix = FloatArray(9)
    private val orientation = FloatArray(3)

    private var qiblaBearing: Double? = null
    private var declinationDeg: Float = 0f
    private var lastAlignedState = false
    private var sensorAccuracyLabel: String = ""

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocaleHelper.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_qibla)

        prefs = PrayerPreferences(this)
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager

        val root = findViewById<View>(R.id.qibla_root)
        val isNight = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !isNight
            isAppearanceLightNavigationBars = !isNight
        }
        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        compassView = findViewById(R.id.qibla_compass_view)
        tvGuidance = findViewById(R.id.tv_qibla_guidance)
        tvLocation = findViewById(R.id.tv_qibla_location)
        tvBearingValue = findViewById(R.id.tv_qibla_bearing_value)
        tvHeadingValue = findViewById(R.id.tv_qibla_heading_value)
        tvDistance = findViewById(R.id.tv_qibla_distance)
        tvSensorStatus = findViewById(R.id.tv_qibla_sensor_status)

        findViewById<MaterialButton>(R.id.btn_qibla_back).setOnClickListener {
            finish()
        }

        applyThemeColors(root)
        bindLocationData()
        setupSensors()
    }

    override fun onResume() {
        super.onResume()
        registerSensors()
    }

    override fun onPause() {
        super.onPause()
        sensorManager.unregisterListener(this)
    }

    @Suppress("DEPRECATION")
    private fun applyThemeColors(root: View) {
        val theme = prefs.colorTheme
        val appBg = ContextCompat.getColor(this, theme.appBgColorRes)
        val cardBg = ContextCompat.getColor(this, theme.appCardColorRes)
        val borderColor = ContextCompat.getColor(this, theme.borderColorRes)
        val pillBg = ContextCompat.getColor(this, theme.pillBgColorRes)
        val pillText = ContextCompat.getColor(this, theme.pillTextColorRes)
        val primaryText = ContextCompat.getColor(this, theme.textPrimaryColorRes)
        val secondaryText = ContextCompat.getColor(this, theme.textSecondaryColorRes)
        val iconColor = ContextCompat.getColor(this, theme.iconTintColorRes)

        window.statusBarColor = appBg
        window.navigationBarColor = appBg
        root.setBackgroundColor(appBg)

        val boldFont = ThemeTypography.bold(this, theme)
        val regularFont = ThemeTypography.regular(this, theme)

        findViewById<TextView>(R.id.tv_qibla_title).apply {
            setTextColor(primaryText)
            typeface = boldFont
        }
        tvLocation.setTextColor(secondaryText)
        tvLocation.typeface = regularFont
        tvGuidance.setBackgroundResource(theme.activePillRes)
        tvGuidance.setTextColor(pillText)
        tvGuidance.typeface = boldFont

        findViewById<MaterialButton>(R.id.btn_qibla_back).apply {
            strokeColor = ColorStateList.valueOf(borderColor)
            setTextColor(primaryText)
            typeface = boldFont
        }

        findViewById<MaterialCardView>(R.id.qibla_info_card).apply {
            setCardBackgroundColor(cardBg)
            strokeColor = borderColor
            radius = theme.cardCornerRadiusDp * resources.displayMetrics.density
        }

        findViewById<TextView>(R.id.tv_qibla_bearing_label).apply {
            setTextColor(secondaryText)
            typeface = regularFont
        }
        findViewById<TextView>(R.id.tv_qibla_heading_label).apply {
            setTextColor(secondaryText)
            typeface = regularFont
        }
        tvBearingValue.setTextColor(primaryText)
        tvBearingValue.typeface = boldFont
        tvHeadingValue.setTextColor(primaryText)
        tvHeadingValue.typeface = boldFont
        tvDistance.setTextColor(primaryText)
        tvDistance.typeface = boldFont
        tvSensorStatus.setTextColor(secondaryText)
        tvSensorStatus.typeface = regularFont
        findViewById<TextView>(R.id.tv_qibla_calibrate_hint).apply {
            setTextColor(secondaryText)
            typeface = regularFont
        }

        val language = prefs.appLanguage
        if (language == AppLanguage.MALAY) {
            compassView.setCardinalLabels("U", "T", "S", "B")
        } else {
            compassView.setCardinalLabels("N", "E", "S", "W")
        }
        compassView.applyColors(
            surface = cardBg,
            ring = borderColor,
            textPrimary = primaryText,
            textSecondary = secondaryText,
            accent = pillBg,
            alignedAccent = iconColor
        )
    }

    private fun bindLocationData() {
        val language = prefs.appLanguage
        val location = prefs.getSavedLocation()
        if (location == null) {
            qiblaBearing = null
            tvLocation.text = getString(R.string.location_not_set)
            tvGuidance.text = getString(R.string.qibla_no_location)
            tvBearingValue.text = "--°"
            tvHeadingValue.text = "--°"
            tvDistance.text = ""
            compassView.updateAngles(0.0, null, false)
            return
        }

        val bearing = QiblaCalculator.calculateBearing(location.latitude, location.longitude)
        val distanceKm = QiblaCalculator.calculateDistanceKm(location.latitude, location.longitude)
        val cardinal = QiblaCalculator.cardinalDirection(bearing, language)
        qiblaBearing = bearing

        declinationDeg = runCatching {
            GeomagneticField(
                location.latitude.toFloat(),
                location.longitude.toFloat(),
                0f,
                System.currentTimeMillis()
            ).declination
        }.getOrDefault(0f)

        tvLocation.text = "${location.displayLabel()} (${location.formattedCoordinates()})"
        tvBearingValue.text = "${bearing.roundToInt()}° $cardinal"
        tvDistance.text = getString(R.string.qibla_distance_format, distanceKm.roundToInt())
        tvGuidance.text = "${bearing.roundToInt()}° $cardinal"
        compassView.updateAngles(bearing, null, false)
    }

    private fun setupSensors() {
        rotationSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        if (rotationSensor != null) {
            usingFallbackSensors = false
            hasCompassSensor = true
        } else {
            accelSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            magSensor = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
            usingFallbackSensors = accelSensor != null && magSensor != null
            hasCompassSensor = usingFallbackSensors
        }

        if (!hasCompassSensor) {
            tvSensorStatus.text = getString(R.string.qibla_no_sensor)
        }
    }

    private fun registerSensors() {
        if (rotationSensor != null) {
            sensorManager.registerListener(this, rotationSensor, SensorManager.SENSOR_DELAY_UI)
        } else if (usingFallbackSensors) {
            sensorManager.registerListener(this, accelSensor, SensorManager.SENSOR_DELAY_UI)
            sensorManager.registerListener(this, magSensor, SensorManager.SENSOR_DELAY_UI)
        }
    }

    override fun onSensorChanged(event: SensorEvent) {
        val bearing = qiblaBearing ?: return

        val matrixReady = if (event.sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
            SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
            true
        } else if (event.sensor.type == Sensor.TYPE_ACCELEROMETER) {
            System.arraycopy(event.values, 0, gravity, 0, 3)
            hasGravity = true
            hasGeomagnetic && SensorManager.getRotationMatrix(rotationMatrix, null, gravity, geomagnetic)
        } else if (event.sensor.type == Sensor.TYPE_MAGNETIC_FIELD) {
            System.arraycopy(event.values, 0, geomagnetic, 0, 3)
            hasGeomagnetic = true
            hasGravity && SensorManager.getRotationMatrix(rotationMatrix, null, gravity, geomagnetic)
        } else {
            false
        }

        if (!matrixReady) return

        val (axisX, axisY) = resolveDisplayAxes()
        SensorManager.remapCoordinateSystem(rotationMatrix, axisX, axisY, remappedMatrix)
        SensorManager.getOrientation(remappedMatrix, orientation)

        val magneticAzimuthDeg = Math.toDegrees(orientation[0].toDouble())
        val trueAzimuthDeg = QiblaCalculator.normalizeDegrees(magneticAzimuthDeg + declinationDeg)

        val relative = QiblaCalculator.relativeAngle(bearing, trueAzimuthDeg)
        val absRel = abs(relative)
        val isNowAligned = if (lastAlignedState) absRel <= 10.0 else absRel <= 4.0

        if (isNowAligned && !lastAlignedState) {
            val hapticConstant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                HapticFeedbackConstants.CONFIRM
            } else {
                HapticFeedbackConstants.VIRTUAL_KEY
            }
            compassView.performHapticFeedback(hapticConstant)
        }
        lastAlignedState = isNowAligned

        val language = prefs.appLanguage
        val headingCardinal = QiblaCalculator.cardinalDirection(trueAzimuthDeg, language)
        tvHeadingValue.text = "${trueAzimuthDeg.roundToInt()}° $headingCardinal"

        tvGuidance.text = when {
            isNowAligned -> getString(R.string.qibla_facing)
            relative > 0 -> getString(R.string.qibla_turn_right, absRel.roundToInt())
            else -> getString(R.string.qibla_turn_left, absRel.roundToInt())
        }

        if (sensorAccuracyLabel.isNotEmpty()) {
            tvSensorStatus.text = sensorAccuracyLabel
        }

        compassView.updateAngles(bearing, trueAzimuthDeg, isNowAligned)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        sensorAccuracyLabel = when (accuracy) {
            SensorManager.SENSOR_STATUS_ACCURACY_HIGH -> getString(R.string.qibla_accuracy_high)
            SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM -> getString(R.string.qibla_accuracy_medium)
            else -> getString(R.string.qibla_accuracy_low)
        }
        tvSensorStatus.text = sensorAccuracyLabel
    }

    @Suppress("DEPRECATION")
    private fun resolveDisplayAxes(): Pair<Int, Int> {
        val rotation = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            display?.rotation ?: Surface.ROTATION_0
        } else {
            (getSystemService(Context.WINDOW_SERVICE) as? WindowManager)?.defaultDisplay?.rotation
                ?: Surface.ROTATION_0
        }
        return when (rotation) {
            Surface.ROTATION_90 -> SensorManager.AXIS_Y to SensorManager.AXIS_MINUS_X
            Surface.ROTATION_180 -> SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Y
            Surface.ROTATION_270 -> SensorManager.AXIS_MINUS_Y to SensorManager.AXIS_X
            else -> SensorManager.AXIS_X to SensorManager.AXIS_Y
        }
    }
}
