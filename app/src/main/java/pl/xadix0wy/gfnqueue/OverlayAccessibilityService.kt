package pl.xadix0wy.gfnqueue

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.SharedPreferences
import android.graphics.PixelFormat
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.Log
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.TextView
import java.util.concurrent.Executors

class OverlayAccessibilityService : AccessibilityService() {
    private lateinit var windowManager: WindowManager
    private lateinit var preferences: SharedPreferences
    private val handler = Handler(Looper.getMainLooper())
    private val executor = Executors.newSingleThreadExecutor()
    private val repository = QueueRepository()
    private var overlayView: View? = null
    private var foregroundPackage: String? = null
    private var loading = false
    private var stateRefreshPending = false

    private val refreshRunnable = object : Runnable {
        override fun run() {
            refreshState()
            handler.postDelayed(this, REFRESH_DELAY_MS)
        }
    }

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.attachBaseContext(newBase))
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        preferences = getSharedPreferences(OverlayPreferences.NAME, MODE_PRIVATE)
        instance = this
        foregroundPackage = runCatching { rootInActiveWindow?.packageName?.toString() }.getOrNull()
        refreshState()
        handler.post(refreshRunnable)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val relevantType = event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED ||
            event.eventType == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED ||
            event.eventType == AccessibilityEvent.TYPE_WINDOWS_CHANGED
        if (!relevantType) return
        val eventPackage = event.packageName?.toString()
        val activePackage = runCatching { rootInActiveWindow?.packageName?.toString() }.getOrNull()
        val candidatePackage = activePackage ?: if (eventPackage == GFN_PACKAGE) GFN_PACKAGE else null
        if (candidatePackage == null) return
        if (candidatePackage == packageName && foregroundPackage != GFN_PACKAGE) return
        if (candidatePackage != foregroundPackage) {
            foregroundPackage = candidatePackage
            scheduleStateRefresh()
        } else if (candidatePackage == GFN_PACKAGE) {
            scheduleStateRefresh()
        }
    }

    override fun onInterrupt() {
        hideOverlay()
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        executor.shutdownNow()
        hideOverlay()
        if (instance === this) instance = null
        super.onDestroy()
    }

    private fun scheduleStateRefresh() {
        if (stateRefreshPending) return
        stateRefreshPending = true
        handler.postDelayed({
            stateRefreshPending = false
            refreshState(refreshQueueData = false)
        }, STATE_REFRESH_DEBOUNCE_MS)
    }

    fun refreshState(refreshQueueData: Boolean = true) {
        if (!::preferences.isInitialized) return
        var enabled = preferences.getBoolean(OverlayPreferences.ENABLED, false)
        val canDraw = Settings.canDrawOverlays(this)
        if (canDraw && preferences.getBoolean(OverlayPreferences.AUTO_ENABLE, true) && !enabled) {
            preferences.edit().putBoolean(OverlayPreferences.ENABLED, true).apply()
            enabled = true
        }
        if (!enabled || !canDraw) {
            if (overlayView != null) hideOverlay()
            return
        }

        val activeNode = runCatching { rootInActiveWindow }.getOrNull()
        val activePackage = activeNode?.packageName?.toString()
        activeNode?.recycle()
        if (activePackage != null) foregroundPackage = activePackage
        if (foregroundPackage != GFN_PACKAGE) {
            if (overlayView != null) hideOverlay()
            return
        }

        if (isGfnBusy()) {
            if (overlayView != null) hideOverlay()
            return
        }
        val overlayWasHidden = overlayView == null
        if (overlayWasHidden) showOverlay()
        if (overlayView != null && (refreshQueueData || overlayWasHidden)) refreshQueue()
    }

    internal fun onLanguageChanged() {
        LocaleHelper.applyLanguage(this)
        hideOverlay()
        refreshState()
    }

    private fun isGfnBusy(): Boolean {
        val root = runCatching { rootInActiveWindow }.getOrNull() ?: return true
        return try {
            containsBusyState(root)
        } finally {
            root.recycle()
        }
    }

    private fun containsBusyState(node: AccessibilityNodeInfo): Boolean {
        val text = buildString {
            append(node.text)
            append(' ')
            append(node.contentDescription)
        }.lowercase(java.util.Locale.ROOT)
        val resourceId = node.viewIdResourceName.orEmpty().lowercase(java.util.Locale.ROOT)
        val className = node.className?.toString().orEmpty().lowercase(java.util.Locale.ROOT)
        if (BUSY_TEXT_KEYWORDS.any { text.contains(it) }) return true
        if (GAME_VIEW_KEYWORDS.any {
                resourceId.contains(it) || text.contains(it) || className.contains(it)
            }) return true
        for (index in 0 until node.childCount) {
            val child = node.getChild(index) ?: continue
            try {
                if (containsBusyState(child)) return true
            } finally {
                child.recycle()
            }
        }
        return false
    }

    private fun showOverlay() {
        val view = LayoutInflater.from(this).inflate(R.layout.overlay_queue, null)
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        )
        params.gravity = Gravity.TOP or Gravity.END
        params.x = dp(16)
        params.y = dp(96)
        view.findViewById<View>(R.id.overlay_hide).setOnClickListener {
            preferences.edit()
                .putBoolean(OverlayPreferences.ENABLED, false)
                .putBoolean(OverlayPreferences.AUTO_ENABLE, false)
                .apply()
            hideOverlay()
        }
        try {
            windowManager.addView(view, params)
            overlayView = view
            renderLoading()
        } catch (error: SecurityException) {
            overlayView = null
            Log.w(TAG, "overlayPermissionFailed", error)
        } catch (error: RuntimeException) {
            overlayView = null
            Log.w(TAG, "overlayAddFailed", error)
        }
    }

    private fun hideOverlay() {
        val view = overlayView ?: return
        try {
            if (::windowManager.isInitialized) windowManager.removeView(view)
        } catch (error: IllegalArgumentException) {
            // The window may already have been removed by the system.
        }
        overlayView = null
    }

    private fun renderLoading() {
        val view = overlayView ?: return
        val region = preferences.getString(OverlayPreferences.REGION, OverlayPreferences.DEFAULT_REGION)
            ?: OverlayPreferences.DEFAULT_REGION
        val regionName = getString(ServerRegions.find(region).nameRes)
        view.findViewById<TextView>(R.id.overlay_title).text = "GFN"
        view.findViewById<TextView>(R.id.overlay_queue).text = "—"
        view.findViewById<TextView>(R.id.overlay_eta).setText(R.string.overlay_loading)
        view.findViewById<TextView>(R.id.overlay_server).text = "$regionName · PrintedWaste API"
        view.findViewById<TextView>(R.id.overlay_updated).text = ""
    }

    private fun renderSnapshot(snapshot: QueueSnapshot) {
        val view = overlayView ?: return
        view.findViewById<TextView>(R.id.overlay_title).text = "GFN"
        view.findViewById<TextView>(R.id.overlay_queue).text = snapshot.queuePosition.toString()
        view.findViewById<TextView>(R.id.overlay_eta).text = "ETA ${formatEta(snapshot.etaSeconds)}"
        view.findViewById<TextView>(R.id.overlay_server).text =
            ServerGeo.locationFromServer(this, snapshot.serverId)
        view.findViewById<TextView>(R.id.overlay_updated).text = getString(
            R.string.overlay_updated_format,
            formatDistance(snapshot.distanceKm),
            formatUpdated(snapshot.updatedAt),
        )
    }

    private fun renderError() {
        val view = overlayView ?: return
        view.findViewById<TextView>(R.id.overlay_queue).text = "—"
        view.findViewById<TextView>(R.id.overlay_eta).setText(R.string.overlay_no_data)
        view.findViewById<TextView>(R.id.overlay_server).setText(R.string.overlay_check_connection)
        view.findViewById<TextView>(R.id.overlay_updated).text = ""
    }

    private fun refreshQueue() {
        if (loading || overlayView == null) return
        loading = true
        val region = preferences.getString(OverlayPreferences.REGION, OverlayPreferences.DEFAULT_REGION)
            ?: OverlayPreferences.DEFAULT_REGION
        executor.execute {
            try {
                val snapshot = repository.fetch(region)
                handler.post {
                    loading = false
                    if (instance === this) renderSnapshot(snapshot)
                }
            } catch (error: Exception) {
                Log.w(TAG, "queueFetchFailed", error)
                handler.post {
                    loading = false
                    if (instance === this) renderError()
                }
            }
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    companion object {
        private const val TAG = "GFNQueueDebug"
        private const val GFN_PACKAGE = "com.nvidia.geforcenow"
        private const val REFRESH_DELAY_MS = 90_000L
        private const val STATE_REFRESH_DEBOUNCE_MS = 250L
        private val BUSY_TEXT_KEYWORDS = listOf(
            "szukam następnego",
            "liczba graczy przed",
            "kolej",
            "ładow",
            "oczekiwan",
            "queue",
            "loading",
            "waiting",
            "connecting",
            "finding next",
            "players ahead",
            "please wait",
        )
        private val GAME_VIEW_KEYWORDS = listOf(
            "remotevideo",
            "streamclientview",
            "videosurfaceview",
            "surfaceviewcontentdesc",
            "surfaceview",
            "textureview",
            "videoview",
        )

        @Volatile
        private var instance: OverlayAccessibilityService? = null

        fun requestUpdate() {
            instance?.refreshState()
        }

        fun updateLanguage() {
            instance?.onLanguageChanged()
        }

        fun isRunning(): Boolean = instance != null
    }
}
