package pl.xadix0wy.gfnqueue

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.ImageButton
import android.widget.Spinner
import android.widget.Switch
import android.widget.TextView
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private val handler = Handler(Looper.getMainLooper())
    private val executor = Executors.newSingleThreadExecutor()
    private val countryExecutor = Executors.newSingleThreadExecutor()
    private val countryDetector = CountryDetector()
    private val repository = QueueRepository()
    private lateinit var preferences: android.content.SharedPreferences
    private lateinit var regionSpinner: Spinner
    private lateinit var languageSpinner: Spinner
    private lateinit var refreshButton: ImageButton
    private lateinit var queueServer: TextView
    private lateinit var queuePosition: TextView
    private lateinit var queueEta: TextView
    private lateinit var queueDetails: TextView
    private lateinit var batteryButton: Button
    private lateinit var permissionStatus: TextView
    private lateinit var overlayPermissionButton: Button
    private lateinit var accessibilityButton: Button
    private lateinit var overlaySwitch: Switch
    private var selectedRegion = OverlayPreferences.DEFAULT_REGION
    private var currentRegion = OverlayPreferences.DEFAULT_REGION
    private var currentLanguage = OverlayPreferences.DEFAULT_LANGUAGE
    private var loading = false
    private var refreshPending = false
    private var countryDetectionLoading = false

    private val regionOptions = ServerRegions.options
    private val languageValues = listOf(
        OverlayPreferences.DEFAULT_LANGUAGE,
        OverlayPreferences.LANGUAGE_POLISH,
        OverlayPreferences.LANGUAGE_ENGLISH,
    )

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.attachBaseContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        preferences = getSharedPreferences(OverlayPreferences.NAME, MODE_PRIVATE)

        permissionStatus = findViewById(R.id.permission_status)
        overlayPermissionButton = findViewById(R.id.overlay_permission)
        accessibilityButton = findViewById(R.id.accessibility)
        refreshButton = findViewById(R.id.refresh)
        queueServer = findViewById(R.id.queue_server)
        queuePosition = findViewById(R.id.queue_position)
        queueEta = findViewById(R.id.queue_eta)
        queueDetails = findViewById(R.id.queue_details)
        batteryButton = findViewById(R.id.battery)
        overlaySwitch = findViewById(R.id.toggle_overlay)
        regionSpinner = findViewById(R.id.region_spinner)
        languageSpinner = findViewById(R.id.language_spinner)

        val regionNames = regionOptions.map { option ->
            val name = getString(option.nameRes)
            val distance = formatDistanceRange(ServerGeo.regionDistanceRange(option.id))
            if (distance.isEmpty()) name else "$name · $distance"
        }
        regionSpinner.adapter = ArrayAdapter(
            this,
            R.layout.spinner_value,
            regionNames,
        ).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        val savedRegion = preferences.getString(OverlayPreferences.REGION, OverlayPreferences.DEFAULT_REGION)
        selectedRegion = regionOptions.firstOrNull { it.id == savedRegion }?.id
            ?: OverlayPreferences.DEFAULT_REGION
        currentRegion = selectedRegion
        regionSpinner.setSelection(
            regionOptions.indexOfFirst { it.id == selectedRegion }.coerceAtLeast(0),
        )
        regionSpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: android.view.View?, position: Int, id: Long) {
                val newRegion = regionOptions[position].id
                if (newRegion != currentRegion) {
                    currentRegion = newRegion
                    selectedRegion = newRegion
                    preferences.edit()
                        .putString(OverlayPreferences.REGION, newRegion)
                        .putBoolean(OverlayPreferences.COUNTRY_AUTO, false)
                        .apply()
                    OverlayAccessibilityService.requestUpdate()
                    refresh()
                }
            }

            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = Unit
        }

        val languageNames = languageValues.map { value ->
            getString(
                when (value) {
                    OverlayPreferences.LANGUAGE_POLISH -> R.string.language_polish
                    OverlayPreferences.LANGUAGE_ENGLISH -> R.string.language_english
                    else -> R.string.language_system
                },
            )
        }
        languageSpinner.adapter = ArrayAdapter(
            this,
            R.layout.spinner_value,
            languageNames,
        ).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        val savedLanguage = preferences.getString(
            OverlayPreferences.LANGUAGE,
            OverlayPreferences.DEFAULT_LANGUAGE,
        ) ?: OverlayPreferences.DEFAULT_LANGUAGE
        currentLanguage = savedLanguage
        languageSpinner.setSelection(languageValues.indexOf(savedLanguage).coerceAtLeast(0))
        languageSpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: android.view.View?, position: Int, id: Long) {
                val selectedLanguage = languageValues[position]
                if (selectedLanguage != currentLanguage) {
                    currentLanguage = selectedLanguage
                    preferences.edit().putString(OverlayPreferences.LANGUAGE, selectedLanguage).commit()
                    LocaleHelper.applyLanguage(this@MainActivity)
                    OverlayAccessibilityService.updateLanguage()
                    recreate()
                }
            }

            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = Unit
        }

        overlayPermissionButton.setOnClickListener { openOverlaySettings() }
        accessibilityButton.setOnClickListener { openAccessibilitySettings() }
        refreshButton.setOnClickListener { refresh() }
        overlaySwitch.setOnClickListener {
            toggleOverlay()
            updateControls()
        }
        batteryButton.setOnClickListener { requestBackgroundRun() }
        updateControls()
        refresh()
        detectCountry()
    }

    override fun onResume() {
        super.onResume()
        updateControls()
    }

    override fun onDestroy() {
        executor.shutdownNow()
        countryExecutor.shutdownNow()
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    private fun detectCountry() {
        if (countryDetectionLoading ||
            !preferences.getBoolean(OverlayPreferences.COUNTRY_AUTO, true)
        ) return
        countryDetectionLoading = true
        val requestedRegion = currentRegion
        countryExecutor.execute {
            val countries = countryDetector.detect()
            handler.post {
                countryDetectionLoading = false
                if (currentRegion == requestedRegion &&
                    preferences.getBoolean(OverlayPreferences.COUNTRY_AUTO, true)
                ) {
                    val option = countries.firstNotNullOfOrNull {
                        ServerRegions.findByCountryCode(it)
                    }
                    if (option != null) {
                        currentRegion = option.id
                        selectedRegion = option.id
                        preferences.edit().putString(OverlayPreferences.REGION, option.id).apply()
                        regionSpinner.setSelection(
                            regionOptions.indexOfFirst { it.id == option.id }.coerceAtLeast(0),
                        )
                        OverlayAccessibilityService.requestUpdate()
                        refresh()
                    }
                }
            }
        }
    }

    private fun openOverlaySettings() {
        val uri = Uri.parse("package:$packageName")
        try {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, uri))
        } catch (error: ActivityNotFoundException) {
            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, uri))
        }
    }

    private fun openAccessibilitySettings() {
        try {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        } catch (error: ActivityNotFoundException) {
            startActivity(Intent(Settings.ACTION_SETTINGS))
        }
    }

    // A direct request is fine for a sideloaded APK; without it some phones kill the service.
    @android.annotation.SuppressLint("BatteryLife")
    private fun requestBackgroundRun() {
        try {
            startActivity(
                Intent(
                    Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    Uri.parse("package:$packageName"),
                ),
            )
        } catch (error: ActivityNotFoundException) {
            startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
        }
    }

    private fun toggleOverlay() {
        if (!Settings.canDrawOverlays(this)) {
            openOverlaySettings()
            return
        }
        if (!OverlayAccessibilityService.isRunning()) {
            preferences.edit()
                .putBoolean(OverlayPreferences.ENABLED, true)
                .putBoolean(OverlayPreferences.AUTO_ENABLE, true)
                .apply()
            openAccessibilitySettings()
            return
        }
        val enabled = preferences.getBoolean(OverlayPreferences.ENABLED, false)
        val newEnabled = !enabled
        preferences.edit()
            .putBoolean(OverlayPreferences.ENABLED, newEnabled)
            .putBoolean(OverlayPreferences.AUTO_ENABLE, newEnabled)
            .apply()
        OverlayAccessibilityService.requestUpdate()
        updateControls()
    }

    private fun updateControls() {
        val canDraw = Settings.canDrawOverlays(this)
        val serviceRunning = OverlayAccessibilityService.isRunning()
        var enabled = preferences.getBoolean(OverlayPreferences.ENABLED, false)
        val ready = canDraw && serviceRunning
        if (ready && preferences.getBoolean(OverlayPreferences.AUTO_ENABLE, true) && !enabled) {
            preferences.edit().putBoolean(OverlayPreferences.ENABLED, true).apply()
            enabled = true
            OverlayAccessibilityService.requestUpdate()
        }
        overlayPermissionButton.visibility = if (canDraw) View.GONE else View.VISIBLE
        accessibilityButton.visibility = if (serviceRunning) View.GONE else View.VISIBLE
        val power = getSystemService(PowerManager::class.java)
        batteryButton.visibility =
            if (ready && !power.isIgnoringBatteryOptimizations(packageName)) View.VISIBLE else View.GONE
        overlaySwitch.isChecked = ready && enabled
        permissionStatus.setTextColor(
            getColor(
                when {
                    !ready -> R.color.warning
                    enabled -> R.color.accent
                    else -> R.color.text_secondary
                },
            ),
        )
        permissionStatus.text = getString(
            when {
                !canDraw -> R.string.permission_overlay_step
                !serviceRunning -> R.string.permission_accessibility_step
                enabled -> R.string.running_in_background
                else -> R.string.overlay_off
            },
        )
    }

    private fun refresh() {
        if (loading) {
            refreshPending = true
            return
        }
        refreshPending = false
        loading = true
        refreshButton.isEnabled = false
        showQueueMessage(R.string.loading_data, R.color.text_secondary)
        val region = selectedRegion
        executor.execute {
            try {
                val snapshot = repository.fetch(region)
                handler.post {
                    queueServer.setTextColor(getColor(R.color.text_secondary))
                    queueServer.text = ServerGeo.locationFromServer(this@MainActivity, snapshot.serverId)
                    queuePosition.text = snapshot.queuePosition.toString()
                    queueEta.text = "ETA ${formatEta(snapshot.etaSeconds)}"
                    queueDetails.text = getString(
                        R.string.overlay_updated_format,
                        formatDistance(snapshot.distanceKm),
                        formatUpdated(snapshot.updatedAt),
                    )
                    finishRefresh()
                }
            } catch (error: Exception) {
                handler.post {
                    showQueueMessage(R.string.load_failed, R.color.error)
                    finishRefresh()
                }
            }
        }
    }

    private fun showQueueMessage(message: Int, color: Int) {
        queueServer.setTextColor(getColor(color))
        queueServer.setText(message)
        queuePosition.text = "—"
        queueEta.text = ""
        queueDetails.text = ""
    }

    private fun finishRefresh() {
        loading = false
        refreshButton.isEnabled = true
        if (refreshPending) {
            refreshPending = false
            refresh()
        }
    }
}
