package com.prayertimes.widget.ui

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.text.InputType
import android.text.format.DateFormat
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.prayertimes.widget.R
import com.prayertimes.widget.calculation.HijriDateFormatter
import com.prayertimes.widget.calculation.NextPrayerResolver
import com.prayertimes.widget.calculation.PrayerTimeCalculator
import com.prayertimes.widget.data.AppLocaleHelper
import com.prayertimes.widget.data.PrayerPreferences
import com.prayertimes.widget.databinding.ActivityMainBinding
import com.prayertimes.widget.location.DeviceLocationProvider
import com.prayertimes.widget.model.AppLanguage
import com.prayertimes.widget.model.AsrMethod
import com.prayertimes.widget.model.CalculationMethod
import com.prayertimes.widget.model.HighLatitudeRule
import com.prayertimes.widget.model.PrayerType
import com.prayertimes.widget.model.UserLocation
import com.prayertimes.widget.model.WidgetColorTheme
import com.prayertimes.widget.notification.PrayerNotificationManager
import com.prayertimes.widget.widget.PrayerTimesWidgetProvider
import com.prayertimes.widget.widget.PrayerWidgetScheduler
import com.prayertimes.widget.widget.PrayerWidgetUpdater
import kotlinx.coroutines.launch
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

/**
 * Companion screen and widget reconfiguration activity (Iwani Edition).
 *
 * Defaults to Bahasa Melayu, JAKIM (Malaysia), and Emerald & Gold, allowing users to
 * switch language, choose from 8 color themes, enable native prayer notifications with
 * the default system message beep, grant location access, and pin the widget.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var prefs: PrayerPreferences
    private lateinit var locationProvider: DeviceLocationProvider

    private var appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID
    private var suppressSpinnerCallbacks: Boolean = false

    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true ||
            permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true
        if (granted) {
            fetchDeviceLocation()
        } else {
            Toast.makeText(
                this,
                R.string.location_permission_denied,
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            enableNotifications()
        } else {
            prefs.notificationsEnabled = false
            syncNotificationUi()
            Toast.makeText(
                this,
                R.string.notification_permission_denied,
                Toast.LENGTH_LONG
            ).show()
        }
    }

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocaleHelper.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applySystemBarInsets()

        prefs = PrayerPreferences(this)
        locationProvider = DeviceLocationProvider(this)

        appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            setResult(RESULT_CANCELED)
        }

        setupSpinners()
        setupButtons()
        applyColorTheme()
        renderSchedule()

        val saved = prefs.getSavedLocation()
        if (saved == null && locationProvider.hasLocationPermission()) {
            fetchDeviceLocation()
        }
    }

    private fun applySystemBarInsets() {
        val isNightMode = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val insetsController = WindowCompat.getInsetsController(window, window.decorView)
        insetsController.isAppearanceLightStatusBars = !isNightMode
        insetsController.isAppearanceLightNavigationBars = !isNightMode

        binding.root.clipToPadding = false
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, windowInsets ->
            val bars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            windowInsets
        }
        ViewCompat.requestApplyInsets(binding.root)
    }

    override fun onResume() {
        super.onResume()
        applyColorTheme()
        renderSchedule()
    }

    private fun setupSpinners() {
        suppressSpinnerCallbacks = true
        val language = prefs.appLanguage

        val languageLabels = AppLanguage.entries.map { it.displayName }
        binding.spinnerLanguage.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            languageLabels
        )
        binding.spinnerLanguage.setSelection(AppLanguage.entries.indexOf(language))
        binding.spinnerLanguage.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                if (suppressSpinnerCallbacks) return
                val selected = AppLanguage.entries[position]
                if (selected != prefs.appLanguage) {
                    prefs.appLanguage = selected
                    PrayerWidgetUpdater.updateWidgetsFromCache(this@MainActivity)
                    recreate()
                }
            }

            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        }

        val themeLabels = WidgetColorTheme.entries.map { it.labelFor(language) }
        binding.spinnerColorTheme.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            themeLabels
        )
        binding.spinnerColorTheme.setSelection(WidgetColorTheme.entries.indexOf(prefs.colorTheme))
        binding.spinnerColorTheme.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                if (suppressSpinnerCallbacks) return
                val selected = WidgetColorTheme.entries[position]
                if (selected != prefs.colorTheme) {
                    prefs.colorTheme = selected
                    applyColorTheme()
                    onSettingsChanged()
                }
            }

            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        }

        val methodLabels = CalculationMethod.entries.map { it.labelFor(language) }
        binding.spinnerMethod.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            methodLabels
        )
        binding.spinnerMethod.setSelection(CalculationMethod.entries.indexOf(prefs.calculationMethod))
        binding.spinnerMethod.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                if (suppressSpinnerCallbacks) return
                prefs.calculationMethod = CalculationMethod.entries[position]
                onSettingsChanged()
            }

            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        }

        val asrLabels = AsrMethod.entries.map { it.labelFor(language) }
        binding.spinnerAsr.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            asrLabels
        )
        binding.spinnerAsr.setSelection(AsrMethod.entries.indexOf(prefs.asrMethod))
        binding.spinnerAsr.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                if (suppressSpinnerCallbacks) return
                prefs.asrMethod = AsrMethod.entries[position]
                onSettingsChanged()
            }

            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        }

        val highLatLabels = HighLatitudeRule.entries.map { it.labelFor(language) }
        binding.spinnerHighLat.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            highLatLabels
        )
        binding.spinnerHighLat.setSelection(HighLatitudeRule.entries.indexOf(prefs.highLatitudeRule))
        binding.spinnerHighLat.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                if (suppressSpinnerCallbacks) return
                prefs.highLatitudeRule = HighLatitudeRule.entries[position]
                onSettingsChanged()
            }

            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        }

        val timeFormatLabels = listOf(
            getString(R.string.time_format_system),
            getString(R.string.time_format_12h),
            getString(R.string.time_format_24h)
        )
        binding.spinnerTimeFormat.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            timeFormatLabels
        )
        val initialTimeIndex = when (prefs.use24HourOverride) {
            false -> 1
            true -> 2
            null -> 0
        }
        binding.spinnerTimeFormat.setSelection(initialTimeIndex)
        binding.spinnerTimeFormat.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                if (suppressSpinnerCallbacks) return
                prefs.use24HourOverride = when (position) {
                    1 -> false
                    2 -> true
                    else -> null
                }
                onSettingsChanged()
            }

            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        }

        binding.root.post { suppressSpinnerCallbacks = false }
    }

    private fun applyColorTheme() {
        val theme = prefs.colorTheme
        val appBg = ContextCompat.getColor(this, theme.appBgColorRes)
        val cardBg = ContextCompat.getColor(this, theme.appCardColorRes)
        val borderColor = ContextCompat.getColor(this, theme.borderColorRes)
        val pillBg = ContextCompat.getColor(this, theme.pillBgColorRes)
        val pillText = ContextCompat.getColor(this, theme.pillTextColorRes)
        val heroText = ContextCompat.getColor(this, theme.heroTextColorRes)
        val heroSub = ContextCompat.getColor(this, theme.heroSubtextColorRes)
        val heroGold = ContextCompat.getColor(this, theme.heroGoldColorRes)
        val primaryText = ContextCompat.getColor(this, theme.textPrimaryColorRes)
        val secondaryText = ContextCompat.getColor(this, theme.textSecondaryColorRes)

        window.statusBarColor = appBg
        window.navigationBarColor = appBg
        binding.root.setBackgroundColor(appBg)

        binding.tvAppTitle.setTextColor(primaryText)
        binding.tvEditionBadge.setText(theme.editionLabelRes())
        binding.tvEditionBadge.setBackgroundResource(theme.activePillRes)
        binding.tvEditionBadge.setTextColor(pillText)

        binding.heroCard.setBackgroundResource(theme.heroBgRes)
        binding.tvNextPrayerHeader.setTextColor(heroSub)
        binding.tvNextPrayerName.setTextColor(heroText)
        binding.tvNextPrayerTime.setTextColor(heroGold)
        binding.tvNextCountdown.setTextColor(heroSub)

        binding.tvDates.setTextColor(secondaryText)
        binding.tvLocationStatus.setTextColor(secondaryText)

        for (header in listOf(
            binding.tvSectionLocation,
            binding.tvSectionSchedule,
            binding.tvSectionSettings,
            binding.tvLabelNotifications
        )) {
            header.setTextColor(primaryText)
        }

        for (label in listOf(
            binding.tvLabelLanguage,
            binding.tvLabelColorTheme,
            binding.tvLabelCalcMethod,
            binding.tvLabelAsrMethod,
            binding.tvLabelHighLat,
            binding.tvLabelTimeFormat,
            binding.tvLabelNotificationsHint
        )) {
            label.setTextColor(secondaryText)
        }

        for (card in listOf(binding.locationCard, binding.scheduleCard, binding.settingsCard)) {
            card.setCardBackgroundColor(cardBg)
            card.strokeColor = borderColor
        }

        binding.btnUseDeviceLocation.backgroundTintList = ColorStateList.valueOf(pillBg)
        binding.btnUseDeviceLocation.setTextColor(pillText)

        binding.btnAddWidget.backgroundTintList = ColorStateList.valueOf(pillBg)
        binding.btnAddWidget.setTextColor(pillText)

        binding.btnManualLocation.strokeColor = ColorStateList.valueOf(borderColor)
        binding.btnManualLocation.setTextColor(primaryText)

        val switchStates = arrayOf(
            intArrayOf(android.R.attr.state_checked),
            intArrayOf(-android.R.attr.state_checked)
        )
        binding.switchNotifications.trackTintList = ColorStateList(switchStates, intArrayOf(pillBg, appBg))
        binding.switchNotifications.thumbTintList = ColorStateList(switchStates, intArrayOf(pillText, secondaryText))
        binding.switchNotifications.trackDecorationTintList = ColorStateList(switchStates, intArrayOf(pillBg, secondaryText))

        binding.btnTestNotification.backgroundTintList = ColorStateList.valueOf(pillBg)
        binding.btnTestNotification.setTextColor(pillText)
    }

    private fun setupButtons() {
        syncNotificationUi()
        binding.switchNotifications.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                if (PrayerNotificationManager.hasNotificationPermission(this)) {
                    enableNotifications()
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            } else {
                prefs.notificationsEnabled = false
                syncNotificationUi()
            }
        }

        binding.btnTestNotification.setOnClickListener {
            PrayerNotificationManager.sendTestNotification(this)
        }

        binding.btnUseDeviceLocation.setOnClickListener {
            if (locationProvider.hasLocationPermission()) {
                prefs.clearManualLocationFlag()
                fetchDeviceLocation()
            } else {
                locationPermissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_COARSE_LOCATION,
                        Manifest.permission.ACCESS_FINE_LOCATION
                    )
                )
            }
        }

        binding.btnManualLocation.setOnClickListener {
            showManualLocationDialog()
        }

        if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            binding.btnAddWidget.text = getString(R.string.btn_save_widget_config)
            binding.btnAddWidget.setOnClickListener {
                PrayerWidgetScheduler.schedulePeriodicUpdates(this)
                PrayerWidgetUpdater.updateWidgetsFromCache(this, intArrayOf(appWidgetId))
                val result = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                setResult(RESULT_OK, result)
                finish()
            }
        } else {
            binding.btnAddWidget.text = getString(R.string.btn_add_widget)
            binding.btnAddWidget.setOnClickListener {
                requestPinWidget()
            }
        }
    }

    private fun enableNotifications() {
        prefs.notificationsEnabled = true
        PrayerNotificationManager.ensureChannel(this)
        PrayerWidgetScheduler.schedulePeriodicUpdates(this)
        syncNotificationUi()
        renderSchedule()
    }

    private fun syncNotificationUi() {
        val enabled = prefs.notificationsEnabled &&
            PrayerNotificationManager.hasNotificationPermission(this)
        if (binding.switchNotifications.isChecked != enabled) {
            binding.switchNotifications.isChecked = enabled
        }
        binding.btnTestNotification.visibility = if (enabled) View.VISIBLE else View.GONE
    }

    private fun fetchDeviceLocation() {
        binding.btnUseDeviceLocation.isEnabled = false
        binding.tvLocationStatus.text = getString(R.string.location_fetching)

        lifecycleScope.launch {
            val fresh = locationProvider.fetchLocation(requestFreshFix = true)
            binding.btnUseDeviceLocation.isEnabled = true

            if (fresh != null) {
                prefs.saveLocation(fresh)
                onSettingsChanged()
            } else {
                binding.tvLocationStatus.text = getString(R.string.location_unavailable)
                Toast.makeText(
                    this@MainActivity,
                    R.string.location_unavailable,
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun showManualLocationDialog() {
        val current = prefs.getSavedLocation()
        val paddingPx = (20 * resources.displayMetrics.density).toInt()
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(paddingPx, paddingPx / 2, paddingPx, 0)
        }

        val cityInput = EditText(this).apply {
            hint = getString(R.string.manual_city_hint)
            setText(current?.cityName.orEmpty())
        }
        val latInput = EditText(this).apply {
            hint = getString(R.string.manual_lat_hint)
            inputType = InputType.TYPE_CLASS_NUMBER or
                InputType.TYPE_NUMBER_FLAG_DECIMAL or
                InputType.TYPE_NUMBER_FLAG_SIGNED
            setText(current?.latitude?.toString().orEmpty())
        }
        val lonInput = EditText(this).apply {
            hint = getString(R.string.manual_lon_hint)
            inputType = InputType.TYPE_CLASS_NUMBER or
                InputType.TYPE_NUMBER_FLAG_DECIMAL or
                InputType.TYPE_NUMBER_FLAG_SIGNED
            setText(current?.longitude?.toString().orEmpty())
        }

        container.addView(cityInput)
        container.addView(latInput)
        container.addView(lonInput)

        AlertDialog.Builder(this)
            .setTitle(R.string.manual_location_title)
            .setView(container)
            .setPositiveButton(R.string.action_save) { _, _ ->
                val lat = latInput.text.toString().trim().toDoubleOrNull()
                val lon = lonInput.text.toString().trim().toDoubleOrNull()
                if (lat == null || lon == null || lat !in -90.0..90.0 || lon !in -180.0..180.0) {
                    Toast.makeText(
                        this,
                        R.string.manual_location_invalid,
                        Toast.LENGTH_SHORT
                    ).show()
                    return@setPositiveButton
                }
                val city = cityInput.text.toString().trim()
                prefs.saveLocation(
                    UserLocation(
                        latitude = lat,
                        longitude = lon,
                        cityName = city,
                        isManual = true
                    )
                )
                onSettingsChanged()
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun requestPinWidget() {
        val appWidgetManager = AppWidgetManager.getInstance(this)
        val provider = ComponentName(this, PrayerTimesWidgetProvider::class.java)
        if (appWidgetManager.isRequestPinAppWidgetSupported) {
            appWidgetManager.requestPinAppWidget(provider, null, null)
        } else {
            Toast.makeText(
                this,
                R.string.pin_widget_unsupported,
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun onSettingsChanged() {
        renderSchedule()
        PrayerWidgetUpdater.updateWidgetsFromCache(this)
    }

    private fun renderSchedule() {
        val language = prefs.appLanguage
        val theme = prefs.colorTheme
        val locale = language.locale
        val zoneId = ZoneId.systemDefault()
        val now = ZonedDateTime.now(zoneId)
        val today = now.toLocalDate()

        val hijri = HijriDateFormatter.format(today, language)
        val gregorian = today.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", locale))
        binding.tvDates.text = if (hijri.isNotBlank()) "$hijri  •  $gregorian" else gregorian

        val location = prefs.getSavedLocation()
        if (location == null) {
            binding.tvLocationStatus.text = getString(R.string.location_not_set)
            binding.tvNextPrayerName.text = getString(R.string.widget_setup_title)
            binding.tvNextPrayerTime.text = "--:--"
            binding.tvNextCountdown.text = getString(R.string.location_prompt_short)
            binding.scheduleCard.visibility = View.GONE
            return
        }

        val modeTag = getString(
            if (location.isManual) R.string.location_mode_manual else R.string.location_mode_gps
        )
        binding.tvLocationStatus.text =
            "${location.displayLabel()} (${location.formattedCoordinates()}) • $modeTag • ${zoneId.id}"
        binding.scheduleCard.visibility = View.VISIBLE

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
        if (prefs.notificationsEnabled) {
            PrayerWidgetScheduler.scheduleNextBoundaryAlarm(this, state.nextPrayerTime.toInstant())
        }
        val use24Hour = prefs.use24HourOverride ?: DateFormat.is24HourFormat(this)
        val formatter = DateTimeFormatter.ofPattern(
            if (use24Hour) "HH:mm" else "h:mm a",
            locale
        )

        val nextPrayerDisplay = state.nextPrayer.labelFor(language)
        binding.tvNextPrayerName.text = if (state.isNextPrayerTomorrow) {
            "$nextPrayerDisplay (${getString(R.string.tomorrow_suffix)})"
        } else {
            nextPrayerDisplay
        }
        binding.tvNextPrayerTime.text = state.nextPrayerTime.format(formatter)
        binding.tvNextCountdown.text = NextPrayerResolver.formatCountdown(state.timeRemaining, language)

        val activeBg = ContextCompat.getDrawable(this, theme.activePillRes)
        val defaultBg = ContextCompat.getDrawable(this, theme.itemBgRes)
        val activeColor = ContextCompat.getColor(this, theme.pillTextColorRes)
        val primaryColor = ContextCompat.getColor(this, theme.textPrimaryColorRes)
        val secondaryColor = ContextCompat.getColor(this, theme.textSecondaryColorRes)

        val rows = listOf(
            Triple(PrayerType.FAJR, binding.rowFajr, binding.tvRowFajrTime to binding.tvRowFajrLabel),
            Triple(PrayerType.SUNRISE, binding.rowSunrise, binding.tvRowSunriseTime to binding.tvRowSunriseLabel),
            Triple(PrayerType.DHUHR, binding.rowDhuhr, binding.tvRowDhuhrTime to binding.tvRowDhuhrLabel),
            Triple(PrayerType.ASR, binding.rowAsr, binding.tvRowAsrTime to binding.tvRowAsrLabel),
            Triple(PrayerType.MAGHRIB, binding.rowMaghrib, binding.tvRowMaghribTime to binding.tvRowMaghribLabel),
            Triple(PrayerType.ISHA, binding.rowIsha, binding.tvRowIshaTime to binding.tvRowIshaLabel)
        )

        for ((type, rowView, views) in rows) {
            val (timeView, labelView) = views
            val time = todayTimes.timeFor(type)
            val isNextToday = !state.isNextPrayerTomorrow && state.nextPrayer == type

            labelView.text = type.labelFor(language)
            timeView.text = time.format(formatter)
            rowView.background = if (isNextToday) activeBg else defaultBg
            labelView.setTextColor(if (isNextToday) activeColor else secondaryColor)
            timeView.setTextColor(if (isNextToday) activeColor else primaryColor)
        }
    }
}
