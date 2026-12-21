package com.prayertimes.widget.ui

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.text.format.DateFormat
import android.view.View
import android.view.ViewGroup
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
import com.google.android.material.color.DynamicColors
import com.prayertimes.widget.R
import com.prayertimes.widget.calculation.HijriDateFormatter
import com.prayertimes.widget.calculation.NextPrayerResolver
import com.prayertimes.widget.calculation.PrayerTimeCalculator
import com.prayertimes.widget.data.AppLocaleHelper
import com.prayertimes.widget.data.PrayerPreferences
import com.prayertimes.widget.databinding.ActivityMainBinding
import com.prayertimes.widget.location.DeviceLocationProvider
import com.prayertimes.widget.location.TravelLocationManager
import com.prayertimes.widget.model.AppLanguage
import com.prayertimes.widget.model.AsrMethod
import com.prayertimes.widget.model.CalculationMethod
import com.prayertimes.widget.model.HighLatitudeRule
import com.prayertimes.widget.model.PrayerType
import com.prayertimes.widget.model.UserLocation
import com.prayertimes.widget.model.WidgetColorTheme
import com.prayertimes.widget.notification.PrayerLiveUpdateManager
import com.prayertimes.widget.notification.PrayerNotificationManager
import com.prayertimes.widget.qibla.QiblaActivity
import com.prayertimes.widget.shortcut.AppShortcutManager
import com.prayertimes.widget.standby.StandByActivity
import com.prayertimes.widget.tile.PrayerQuickSettingsTileService
import com.prayertimes.widget.widget.PrayerTimesWidgetProvider
import com.prayertimes.widget.widget.PrayerWidgetScheduler
import com.prayertimes.widget.widget.PrayerWidgetUpdater
import kotlinx.coroutines.launch
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.function.Consumer

/**
 * Companion screen and widget reconfiguration activity.
 *
 * Defaults to Bahasa Melayu, JAKIM (Malaysia), and Boston Celtics (Emerald & Gold), supporting
 * 14 Light/Dark themes (Material You Dynamic, Liquid Glass, OS design-system themes including
 * Ubuntu/Fedora/HTC Sense, Umar Pasha Dot Matrix, and club themes), theme-matched launcher app
 * icons, long-press app shortcuts, built-in Qibla compass, StandBy DreamService desk clock,
 * prayer notifications with smartwatch/Android Auto metadata, Android 16 Live Updates, Quick
 * Settings tile integration, opt-in background travel GPS, automatic country-based calculation
 * methods, Android 15+ live widget previews, and predictive back gestures.
 */
class MainActivity : AppCompatActivity() {

    private enum class PendingNotificationFeature {
        PRAYER_ALERTS,
        LIVE_UPDATE
    }

    private lateinit var binding: ActivityMainBinding
    private lateinit var prefs: PrayerPreferences
    private lateinit var locationProvider: DeviceLocationProvider

    private var appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID
    private var suppressSpinnerCallbacks: Boolean = false
    private var suppressSwitchCallbacks: Boolean = false
    private var crossWindowBlurEnabled: Boolean = false
    private var appliedBackgroundBlurRadius: Int = -1
    private var blurEnabledListener: Consumer<Boolean>? = null
    private var pendingPermissionTarget: PendingNotificationFeature? = null
    private var pendingAutoTravelEnable: Boolean = false
    private var silentRefreshInFlight: Boolean = false

    private val backgroundLocationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            enableAutoTravelLocation()
        } else {
            prefs.autoTravelLocationEnabled = false
            TravelLocationManager.syncTracking(this)
            syncAutoTravelUi()
            Toast.makeText(
                this,
                R.string.auto_travel_permission_denied,
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true ||
            permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val wantsAutoTravel = pendingAutoTravelEnable
        pendingAutoTravelEnable = false
        if (granted) {
            if (wantsAutoTravel) {
                if (locationProvider.hasBackgroundLocationPermission()) {
                    enableAutoTravelLocation()
                } else {
                    requestBackgroundLocationWithDisclosure()
                }
            } else {
                fetchDeviceLocation()
            }
        } else {
            if (wantsAutoTravel) {
                prefs.autoTravelLocationEnabled = false
                syncAutoTravelUi()
            }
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
        val target = pendingPermissionTarget
        pendingPermissionTarget = null
        if (granted) {
            when (target) {
                PendingNotificationFeature.LIVE_UPDATE -> enableLiveUpdate()
                else -> enableNotifications()
            }
        } else {
            when (target) {
                PendingNotificationFeature.LIVE_UPDATE -> {
                    prefs.liveUpdateEnabled = false
                    syncLiveUpdateUi()
                }
                else -> {
                    prefs.notificationsEnabled = false
                    syncNotificationUi()
                }
            }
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
        val initialTheme = PrayerPreferences(this).colorTheme
        when {
            initialTheme.usesLiveBlur -> setTheme(R.style.Theme_PrayerTimesWidget_LiquidGlass)
            initialTheme == WidgetColorTheme.DYNAMIC -> DynamicColors.applyToActivityIfAvailable(this)
        }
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
        if (intent?.action == ACTION_SHORTCUT_REFRESH_GPS) {
            handleShortcutIntent(intent)
        } else if (saved == null && locationProvider.hasLocationPermission()) {
            fetchDeviceLocation()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleShortcutIntent(intent)
    }

    override fun onStart() {
        super.onStart()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && prefs.colorTheme.usesLiveBlur) {
            crossWindowBlurEnabled = windowManager.isCrossWindowBlurEnabled
            val listener = Consumer<Boolean> { enabled ->
                crossWindowBlurEnabled = enabled
                applyColorTheme()
            }
            blurEnabledListener = listener
            windowManager.addCrossWindowBlurEnabledListener(mainExecutor, listener)
        } else {
            crossWindowBlurEnabled = false
        }
    }

    override fun onResume() {
        super.onResume()
        applyColorTheme()
        syncNotificationUi()
        syncLiveUpdateUi()
        syncDynamicIconUi()
        syncAutoTravelUi()
        syncAutoMethodUi()
        syncStandByUi()
        syncMethodSpinnerSelection()
        TravelLocationManager.syncTracking(this)
        renderSchedule()
        PrayerWidgetUpdater.updateWidgetPickerPreview(this)
        AppShortcutManager.syncShortcuts(this)
        maybeSilentlyRefreshForegroundLocation()
    }

    override fun onStop() {
        super.onStop()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            blurEnabledListener?.let { listener ->
                runCatching { windowManager.removeCrossWindowBlurEnabledListener(listener) }
            }
            blurEnabledListener = null
        }
        AppIconManager.syncLauncherIcon(
            context = applicationContext,
            targetTheme = prefs.colorTheme,
            enabled = prefs.dynamicAppIconEnabled
        )
    }

    private fun applySystemBarInsets() {
        val isNightMode = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val insetsController = WindowCompat.getInsetsController(window, window.decorView)
        insetsController.isAppearanceLightStatusBars = !isNightMode
        insetsController.isAppearanceLightNavigationBars = !isNightMode

        binding.root.clipToPadding = false
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, windowInsets ->
            val bars = windowInsets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            applyTabletWidthCap()
            windowInsets
        }
        applyTabletWidthCap()
        ViewCompat.requestApplyInsets(binding.root)
    }

    private fun applyTabletWidthCap() {
        val density = resources.displayMetrics.density
        val availableWidthPx = resources.displayMetrics.widthPixels -
            binding.root.paddingLeft - binding.root.paddingRight
        val maxContentWidthPx = (MAX_TABLET_CONTENT_WIDTH_DP * density).toInt()
        val desiredWidth = if (availableWidthPx > maxContentWidthPx) {
            maxContentWidthPx
        } else {
            ViewGroup.LayoutParams.MATCH_PARENT
        }
        val params = binding.contentContainer.layoutParams ?: return
        if (params.width != desiredWidth) {
            params.width = desiredWidth
            binding.contentContainer.layoutParams = params
        }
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
                    PrayerQuickSettingsTileService.requestTileUpdate(this@MainActivity)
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
                val previous = prefs.colorTheme
                val selected = WidgetColorTheme.entries[position]
                if (selected != previous) {
                    prefs.colorTheme = selected
                    if (previous.usesLiveBlur != selected.usesLiveBlur ||
                        previous == WidgetColorTheme.DYNAMIC ||
                        selected == WidgetColorTheme.DYNAMIC
                    ) {
                        onSettingsChanged()
                        recreate()
                    } else {
                        applyColorTheme()
                        onSettingsChanged()
                    }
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

    @Suppress("DEPRECATION")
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

        val liveGlassActive = theme.usesLiveBlur &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            crossWindowBlurEnabled

        val targetBlurRadius = if (liveGlassActive) 24 else 0
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && appliedBackgroundBlurRadius != targetBlurRadius) {
            runCatching { window.setBackgroundBlurRadius(targetBlurRadius) }
            appliedBackgroundBlurRadius = targetBlurRadius
        }

        if (liveGlassActive) {
            window.statusBarColor = Color.TRANSPARENT
            window.navigationBarColor = Color.TRANSPARENT
            binding.root.setBackgroundColor(ContextCompat.getColor(this, theme.blurWindowScrimColorRes()))
        } else {
            window.statusBarColor = appBg
            window.navigationBarColor = appBg
            binding.root.setBackgroundColor(appBg)
        }

        binding.ivAppIconBg.setImageResource(theme.appIconBgRes)
        binding.ivAppIconFg.setImageResource(theme.appIconFgRes)
        binding.appIconCard.strokeColor = borderColor

        val isUmarPasha = theme == WidgetColorTheme.UMAR_PASHA
        val boldTypeface = if (isUmarPasha) {
            Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        } else {
            Typeface.DEFAULT_BOLD
        }
        val regularTypeface = if (isUmarPasha) Typeface.MONOSPACE else Typeface.DEFAULT

        binding.tvAppTitle.setTextColor(primaryText)
        binding.tvAppTitle.typeface = boldTypeface

        binding.heroCard.setBackgroundResource(theme.heroBgRes)
        binding.tvNextPrayerHeader.setTextColor(heroSub)
        binding.tvNextPrayerHeader.typeface = boldTypeface
        binding.tvNextPrayerHeader.setCompoundDrawablesRelativeWithIntrinsicBounds(
            if (isUmarPasha) R.drawable.ic_dot_indicator_red else 0,
            0,
            0,
            0
        )
        binding.tvNextPrayerName.setTextColor(heroText)
        binding.tvNextPrayerName.typeface = boldTypeface
        binding.tvNextPrayerTime.setTextColor(heroGold)
        binding.tvNextPrayerTime.typeface = boldTypeface
        binding.tvNextCountdown.setTextColor(heroSub)
        binding.tvNextCountdown.typeface = regularTypeface

        binding.tvDates.setTextColor(secondaryText)
        binding.tvDates.typeface = regularTypeface
        binding.tvLocationStatus.setTextColor(secondaryText)
        binding.tvLocationStatus.typeface = regularTypeface

        for (header in listOf(
            binding.tvSectionLocation,
            binding.tvSectionSchedule,
            binding.tvSectionSettings,
            binding.tvSectionTools,
            binding.tvLabelAutoTravel,
            binding.tvLabelAutoMethod,
            binding.tvLabelNotifications,
            binding.tvLabelLiveUpdate,
            binding.tvLabelDynamicIcon,
            binding.tvLabelStandbyNightRed
        )) {
            header.setTextColor(primaryText)
            header.typeface = boldTypeface
        }

        for (rowText in listOf(
            binding.tvRowFajrLabel,
            binding.tvRowSunriseLabel,
            binding.tvRowDhuhrLabel,
            binding.tvRowAsrLabel,
            binding.tvRowMaghribLabel,
            binding.tvRowIshaLabel,
            binding.tvRowFajrTime,
            binding.tvRowSunriseTime,
            binding.tvRowDhuhrTime,
            binding.tvRowAsrTime,
            binding.tvRowMaghribTime,
            binding.tvRowIshaTime
        )) {
            rowText.typeface = boldTypeface
        }

        for (label in listOf(
            binding.tvLabelLanguage,
            binding.tvLabelColorTheme,
            binding.tvLabelCalcMethod,
            binding.tvLabelAutoTravelHint,
            binding.tvLabelAutoMethodHint,
            binding.tvLabelAsrMethod,
            binding.tvLabelHighLat,
            binding.tvLabelTimeFormat,
            binding.tvLabelNotificationsHint,
            binding.tvLabelLiveUpdateHint,
            binding.tvLabelDynamicIconHint,
            binding.tvLabelStandbyNightRedHint
        )) {
            label.setTextColor(secondaryText)
        }

        val effectiveCardBg = if (liveGlassActive) {
            ContextCompat.getColor(this, theme.blurCardBgColorRes())
        } else {
            cardBg
        }
        val cardRadiusPx = theme.cardCornerRadiusDp * resources.displayMetrics.density
        for (card in listOf(binding.locationCard, binding.scheduleCard, binding.settingsCard, binding.toolsCard)) {
            card.setCardBackgroundColor(effectiveCardBg)
            card.strokeColor = borderColor
            card.radius = cardRadiusPx
        }

        binding.btnUseDeviceLocation.backgroundTintList = ColorStateList.valueOf(pillBg)
        binding.btnUseDeviceLocation.setTextColor(pillText)

        binding.btnAddWidget.backgroundTintList = ColorStateList.valueOf(pillBg)
        binding.btnAddWidget.setTextColor(pillText)

        binding.btnOpenQibla.backgroundTintList = ColorStateList.valueOf(pillBg)
        binding.btnOpenQibla.setTextColor(pillText)

        binding.btnOpenStandby.backgroundTintList = ColorStateList.valueOf(pillBg)
        binding.btnOpenStandby.setTextColor(pillText)

        binding.btnManualLocation.strokeColor = ColorStateList.valueOf(borderColor)
        binding.btnManualLocation.setTextColor(primaryText)

        binding.btnLiveUpdateSettings.strokeColor = ColorStateList.valueOf(borderColor)
        binding.btnLiveUpdateSettings.setTextColor(primaryText)

        binding.btnDreamSettings.strokeColor = ColorStateList.valueOf(borderColor)
        binding.btnDreamSettings.setTextColor(primaryText)

        val switchStates = arrayOf(
            intArrayOf(android.R.attr.state_checked),
            intArrayOf(-android.R.attr.state_checked)
        )
        val trackTint = ColorStateList(switchStates, intArrayOf(pillBg, appBg))
        val thumbTint = ColorStateList(switchStates, intArrayOf(pillText, secondaryText))
        val decorationTint = ColorStateList(switchStates, intArrayOf(pillBg, secondaryText))

        for (switch in listOf(
            binding.switchAutoTravel,
            binding.switchAutoMethod,
            binding.switchNotifications,
            binding.switchLiveUpdate,
            binding.switchDynamicIcon,
            binding.switchStandbyNightRed
        )) {
            switch.trackTintList = trackTint
            switch.thumbTintList = thumbTint
            switch.trackDecorationTintList = decorationTint
        }

        binding.btnTestNotification.backgroundTintList = ColorStateList.valueOf(pillBg)
        binding.btnTestNotification.setTextColor(pillText)
    }

    private fun setupButtons() {
        syncNotificationUi()
        syncLiveUpdateUi()
        syncDynamicIconUi()
        syncAutoTravelUi()
        syncAutoMethodUi()
        syncStandByUi()

        binding.btnOpenQibla.setOnClickListener {
            startActivity(Intent(this, QiblaActivity::class.java))
        }

        binding.btnOpenStandby.setOnClickListener {
            startActivity(Intent(this, StandByActivity::class.java))
        }

        binding.btnDreamSettings.setOnClickListener {
            openDreamSettings()
        }

        binding.switchStandbyNightRed.setOnCheckedChangeListener { _, isChecked ->
            if (suppressSwitchCallbacks) return@setOnCheckedChangeListener
            prefs.standbyNightRedEnabled = isChecked
        }

        binding.switchNotifications.setOnCheckedChangeListener { _, isChecked ->
            if (suppressSwitchCallbacks) return@setOnCheckedChangeListener
            if (isChecked) {
                if (PrayerNotificationManager.hasNotificationPermission(this)) {
                    enableNotifications()
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pendingPermissionTarget = PendingNotificationFeature.PRAYER_ALERTS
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

        binding.switchLiveUpdate.setOnCheckedChangeListener { _, isChecked ->
            if (suppressSwitchCallbacks) return@setOnCheckedChangeListener
            if (isChecked) {
                if (PrayerNotificationManager.hasNotificationPermission(this)) {
                    enableLiveUpdate()
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pendingPermissionTarget = PendingNotificationFeature.LIVE_UPDATE
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            } else {
                prefs.liveUpdateEnabled = false
                PrayerLiveUpdateManager.cancel(this)
                syncLiveUpdateUi()
            }
        }

        binding.btnLiveUpdateSettings.setOnClickListener {
            openLiveUpdateSettings()
        }

        binding.switchDynamicIcon.setOnCheckedChangeListener { _, isChecked ->
            if (suppressSwitchCallbacks) return@setOnCheckedChangeListener
            prefs.dynamicAppIconEnabled = isChecked
        }

        binding.switchAutoTravel.setOnCheckedChangeListener { _, isChecked ->
            if (suppressSwitchCallbacks) return@setOnCheckedChangeListener
            if (isChecked) {
                when {
                    !locationProvider.hasLocationPermission() -> {
                        pendingAutoTravelEnable = true
                        locationPermissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_COARSE_LOCATION,
                                Manifest.permission.ACCESS_FINE_LOCATION
                            )
                        )
                    }
                    !locationProvider.hasBackgroundLocationPermission() -> {
                        requestBackgroundLocationWithDisclosure()
                    }
                    else -> enableAutoTravelLocation()
                }
            } else {
                prefs.autoTravelLocationEnabled = false
                TravelLocationManager.syncTracking(this)
                renderSchedule()
            }
        }

        binding.switchAutoMethod.setOnCheckedChangeListener { _, isChecked ->
            if (suppressSwitchCallbacks) return@setOnCheckedChangeListener
            prefs.autoSwitchCalcMethodEnabled = isChecked
            if (isChecked) {
                val countryCode = prefs.getSavedLocation()?.countryCode
                if (!countryCode.isNullOrBlank()) {
                    val changed = prefs.applyAutoCalculationMethod(
                        CalculationMethod.defaultForCountryCode(countryCode)
                    )
                    if (changed) {
                        syncMethodSpinnerSelection()
                        onSettingsChanged()
                    }
                }
            }
        }

        binding.btnUseDeviceLocation.setOnClickListener {
            if (locationProvider.hasLocationPermission()) {
                prefs.clearManualLocationFlag()
                fetchDeviceLocation()
            } else {
                pendingAutoTravelEnable = false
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

    private fun enableLiveUpdate() {
        prefs.liveUpdateEnabled = true
        PrayerLiveUpdateManager.sync(this)
        PrayerWidgetScheduler.schedulePeriodicUpdates(this)
        syncLiveUpdateUi()
        renderSchedule()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA && !PrayerLiveUpdateManager.canPostPromoted(this)) {
            Toast.makeText(
                this,
                R.string.live_update_promotion_hint,
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun syncNotificationUi() {
        val enabled = prefs.notificationsEnabled &&
            PrayerNotificationManager.hasNotificationPermission(this)
        setSwitchCheckedSafely(binding.switchNotifications, enabled)
        binding.btnTestNotification.visibility = if (enabled) View.VISIBLE else View.GONE
    }

    private fun syncLiveUpdateUi() {
        val enabled = prefs.liveUpdateEnabled &&
            PrayerNotificationManager.hasNotificationPermission(this)
        setSwitchCheckedSafely(binding.switchLiveUpdate, enabled)
        val showPromoSettings = enabled &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA &&
            !PrayerLiveUpdateManager.canPostPromoted(this)
        binding.btnLiveUpdateSettings.visibility = if (showPromoSettings) View.VISIBLE else View.GONE
    }

    private fun syncDynamicIconUi() {
        setSwitchCheckedSafely(binding.switchDynamicIcon, prefs.dynamicAppIconEnabled)
    }

    private fun syncAutoTravelUi() {
        val enabled = prefs.autoTravelLocationEnabled &&
            locationProvider.hasBackgroundLocationPermission()
        setSwitchCheckedSafely(binding.switchAutoTravel, enabled)
    }

    private fun syncAutoMethodUi() {
        setSwitchCheckedSafely(binding.switchAutoMethod, prefs.autoSwitchCalcMethodEnabled)
    }

    private fun syncStandByUi() {
        setSwitchCheckedSafely(binding.switchStandbyNightRed, prefs.standbyNightRedEnabled)
    }

    private fun openDreamSettings() {
        val dreamIntent = Intent(Settings.ACTION_DREAM_SETTINGS)
        runCatching { startActivity(dreamIntent) }.onFailure {
            runCatching { startActivity(Intent(Settings.ACTION_DISPLAY_SETTINGS)) }.onFailure {
                Toast.makeText(
                    this,
                    R.string.dream_settings_unavailable,
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun handleShortcutIntent(intent: Intent?) {
        if (intent?.action != ACTION_SHORTCUT_REFRESH_GPS) return
        intent.action = null
        if (locationProvider.hasLocationPermission()) {
            prefs.clearManualLocationFlag()
            fetchDeviceLocation()
        } else {
            pendingAutoTravelEnable = false
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.ACCESS_FINE_LOCATION
                )
            )
        }
    }

    private fun syncMethodSpinnerSelection() {
        val targetIndex = CalculationMethod.entries.indexOf(prefs.calculationMethod)
        if (targetIndex >= 0 && binding.spinnerMethod.selectedItemPosition != targetIndex) {
            val prevSuppress = suppressSpinnerCallbacks
            suppressSpinnerCallbacks = true
            binding.spinnerMethod.setSelection(targetIndex)
            binding.root.post { suppressSpinnerCallbacks = prevSuppress }
        }
    }

    private fun enableAutoTravelLocation() {
        prefs.autoTravelLocationEnabled = true
        prefs.clearManualLocationFlag()
        TravelLocationManager.syncTracking(this)
        syncAutoTravelUi()
        if (prefs.getSavedLocation() == null) {
            fetchDeviceLocation()
        } else {
            renderSchedule()
        }
    }

    private fun requestBackgroundLocationWithDisclosure() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q || locationProvider.hasBackgroundLocationPermission()) {
            enableAutoTravelLocation()
            return
        }
        AlertDialog.Builder(this)
            .setTitle(R.string.auto_travel_disclosure_title)
            .setMessage(R.string.auto_travel_disclosure_message)
            .setPositiveButton(R.string.auto_travel_disclosure_continue) { _, _ ->
                backgroundLocationPermissionLauncher.launch(
                    Manifest.permission.ACCESS_BACKGROUND_LOCATION
                )
            }
            .setNegativeButton(android.R.string.cancel) { _, _ ->
                prefs.autoTravelLocationEnabled = false
                syncAutoTravelUi()
            }
            .setOnCancelListener {
                prefs.autoTravelLocationEnabled = false
                syncAutoTravelUi()
            }
            .show()
    }

    private fun maybeSilentlyRefreshForegroundLocation() {
        if (silentRefreshInFlight) return
        val saved = prefs.getSavedLocation() ?: return
        if (saved.isManual || !locationProvider.hasLocationPermission()) return
        if ((System.currentTimeMillis() - saved.updatedAtMillis) <= FOREGROUND_LOCATION_STALE_MS) return

        silentRefreshInFlight = true
        lifecycleScope.launch {
            try {
                val fresh = locationProvider.fetchLocation(requestFreshFix = true) ?: return@launch
                if (DeviceLocationProvider.shouldAcceptLocationUpdate(
                        saved,
                        fresh.latitude,
                        fresh.longitude
                    )
                ) {
                    val methodChanged = prefs.applyDetectedLocation(fresh)
                    if (methodChanged) {
                        syncMethodSpinnerSelection()
                    }
                    onSettingsChanged()
                }
            } finally {
                silentRefreshInFlight = false
            }
        }
    }

    private fun setSwitchCheckedSafely(
        switchView: com.google.android.material.materialswitch.MaterialSwitch,
        checked: Boolean
    ) {
        if (switchView.isChecked == checked) return
        suppressSwitchCallbacks = true
        switchView.isChecked = checked
        suppressSwitchCallbacks = false
    }

    private fun openLiveUpdateSettings() {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {
            Intent(Settings.ACTION_APP_NOTIFICATION_PROMOTION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
            }
        } else {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
            }
        }
        runCatching { startActivity(intent) }.onFailure {
            runCatching {
                startActivity(
                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                        putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
                    }
                )
            }
        }
    }

    private fun fetchDeviceLocation() {
        binding.btnUseDeviceLocation.isEnabled = false
        binding.tvLocationStatus.text = getString(R.string.location_fetching)

        lifecycleScope.launch {
            val fresh = locationProvider.fetchLocation(requestFreshFix = true)
            binding.btnUseDeviceLocation.isEnabled = true

            if (fresh != null) {
                val methodChanged = prefs.applyDetectedLocation(fresh)
                TravelLocationManager.syncTracking(this@MainActivity)
                if (methodChanged) {
                    syncMethodSpinnerSelection()
                }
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
                TravelLocationManager.syncTracking(this)
                onSettingsChanged()
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun requestPinWidget() {
        val appWidgetManager = AppWidgetManager.getInstance(this)
        val provider = ComponentName(this, PrayerTimesWidgetProvider::class.java)
        if (appWidgetManager.isRequestPinAppWidgetSupported) {
            val extras = Bundle().apply {
                putParcelable(
                    AppWidgetManager.EXTRA_APPWIDGET_PREVIEW,
                    PrayerWidgetUpdater.buildPreviewRemoteViews(this@MainActivity)
                )
            }
            appWidgetManager.requestPinAppWidget(provider, extras, null)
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
        PrayerWidgetUpdater.updateWidgetPickerPreview(this)
        PrayerLiveUpdateManager.sync(this)
        PrayerQuickSettingsTileService.requestTileUpdate(this)
        AppShortcutManager.syncShortcuts(this)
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
            bindNextPrayerTime("--:--", theme)
            binding.tvNextCountdown.text = getString(R.string.location_prompt_short)
            binding.scheduleCard.visibility = View.GONE
            return
        }

        val modeTag = getString(
            when {
                location.isManual -> R.string.location_mode_manual
                prefs.autoTravelLocationEnabled && locationProvider.hasBackgroundLocationPermission() ->
                    R.string.location_mode_auto_travel
                else -> R.string.location_mode_gps
            }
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
        if (prefs.notificationsEnabled || prefs.liveUpdateEnabled) {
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
        bindNextPrayerTime(state.nextPrayerTime.format(formatter), theme)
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

    private fun bindNextPrayerTime(timeText: String, theme: WidgetColorTheme) {
        binding.tvNextPrayerTime.text = timeText
        val color = ContextCompat.getColor(this, theme.heroGoldColorRes)
        val artHeightDp = if (resources.configuration.screenWidthDp >= 840) 28f else 24f
        when (theme) {
            WidgetColorTheme.UMAR_PASHA -> {
                binding.ivNextPrayerTimeDots.setImageBitmap(
                    DotMatrixClockRenderer.renderBitmap(this, timeText, color, heightDp = artHeightDp)
                )
                binding.ivNextPrayerTimeDots.contentDescription = timeText
                binding.ivNextPrayerTimeDots.visibility = View.VISIBLE
                binding.tvNextPrayerTime.visibility = View.GONE
            }
            WidgetColorTheme.HTC_SENSE -> {
                binding.ivNextPrayerTimeDots.setImageBitmap(
                    FlipClockRenderer.renderBitmap(this, timeText, color, tileHeightDp = artHeightDp)
                )
                binding.ivNextPrayerTimeDots.contentDescription = timeText
                binding.ivNextPrayerTimeDots.visibility = View.VISIBLE
                binding.tvNextPrayerTime.visibility = View.GONE
            }
            else -> {
                binding.ivNextPrayerTimeDots.setImageDrawable(null)
                binding.ivNextPrayerTimeDots.contentDescription = null
                binding.ivNextPrayerTimeDots.visibility = View.GONE
                binding.tvNextPrayerTime.visibility = View.VISIBLE
            }
        }
    }

    companion object {
        const val ACTION_SHORTCUT_REFRESH_GPS =
            "io.github.wariola.prayertimes.ACTION_SHORTCUT_REFRESH_GPS"
        private const val FOREGROUND_LOCATION_STALE_MS = 15 * 60 * 1000L
        private const val MAX_TABLET_CONTENT_WIDTH_DP = 1080f
    }
}
