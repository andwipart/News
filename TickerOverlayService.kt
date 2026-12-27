package com.example.ihsgnewsticker

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class TickerOverlayService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var prefs: TickerPreferences
    private var tickerView: MarqueeTextView? = null
    private var currentConfig: TickerConfig = TickerConfig()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var refreshJob: Job? = null
    private var intervalJob: Job? = null
    private val mainHandler = Handler(Looper.getMainLooper())

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        prefs = TickerPreferences(this)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }

        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }

        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIF_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIF_ID, notification)
        }

        currentConfig = prefs.load()
        isRunning = true
        setupOrUpdateOverlay(currentConfig)
        startRefreshLoop(currentConfig)
        startIntervalLoop(currentConfig)

        return START_STICKY
    }

    private fun setupOrUpdateOverlay(config: TickerConfig) {
        removeOverlay()

        val view = MarqueeTextView(this).apply {
            setBackgroundColor(config.resolvedBgColor())
            setTextColorInt(config.resolvedTextColor())
            setTextSizeSp(config.fontSizeSp)
            setSpeedPxPerSec(config.speedPxPerSec)
            setVerticalMode(
                config.position == TickerPosition.EDGE_RIGHT ||
                    config.position == TickerPosition.EDGE_LEFT
            )
            setTickerText(lastLoadedText)
        }

        val layoutParams = buildLayoutParams(config)
        tickerView = view
        try {
            windowManager.addView(view, layoutParams)
        } catch (_: Exception) {
        }
    }

    private fun buildLayoutParams(config: TickerConfig): WindowManager.LayoutParams {
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN

        val thicknessPx = dpToPx(config.fontSizeSp + 16)
        val offsetPx = dpToPx(config.edgeOffsetDp)
        val statusBarHeight = getStatusBarHeight()

        val dm = resources.displayMetrics

        return when (config.position) {
            TickerPosition.TOP_CENTER -> WindowManager.LayoutParams(
                (dm.widthPixels * 0.88f).toInt(),
                thicknessPx,
                type,
                flags,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                y = statusBarHeight + offsetPx
            }

            TickerPosition.BOTTOM -> WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                thicknessPx,
                type,
                flags,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
                y = offsetPx
            }

            TickerPosition.EDGE_RIGHT -> WindowManager.LayoutParams(
                thicknessPx,
                (dm.heightPixels * 0.65f).toInt(),
                type,
                flags,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.END or Gravity.CENTER_VERTICAL
                x = offsetPx
            }

            TickerPosition.EDGE_LEFT -> WindowManager.LayoutParams(
                thicknessPx,
                (dm.heightPixels * 0.65f).toInt(),
                type,
                flags,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.START or Gravity.CENTER_VERTICAL
                x = offsetPx
            }
        }
    }

    private fun startRefreshLoop(config: TickerConfig) {
        refreshJob?.cancel()
        refreshJob = scope.launch {
            while (isActive) {
                val text = withContext(Dispatchers.IO) {
                    DataFetcher.buildTickerLine(config)
                }
                lastLoadedText = text
                tickerView?.setTickerText(text)
                delay(config.refreshIntervalMin.coerceAtLeast(1) * 60_000L)
            }
        }
    }

    private fun startIntervalLoop(config: TickerConfig) {
        intervalJob?.cancel()
        val view = tickerView ?: return

        if (!config.intervalMode) {
            view.visibility = View.VISIBLE
            view.setScrolling(true)
            return
        }

        intervalJob = scope.launch {
            while (isActive) {
                tickerView?.let {
                    it.visibility = View.VISIBLE
                    it.setScrolling(true)
                }
                delay(config.showDurationSec.coerceAtLeast(5) * 1000L)

                tickerView?.let {
                    it.setScrolling(false)
                    it.visibility = View.GONE
                }
                delay(config.hideIntervalMin.coerceAtLeast(1) * 60_000L)
            }
        }
    }

    private fun removeOverlay() {
        tickerView?.let {
            it.setScrolling(false)
            try {
                windowManager.removeView(it)
            } catch (_: Exception) {
            }
        }
        tickerView = null
    }

    private fun buildNotification(): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, TickerOverlayService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("IHSG & Berita Trending Aktif")
            .setContentText("Menampilkan berita populer & IHSG di layar HP")
            .setContentIntent(openIntent)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Hentikan", stopIntent)
            .setOngoing(true)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notif_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notif_channel_desc)
            }
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(channel)
        }
    }

    private fun dpToPx(dp: Int): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            dp.toFloat(),
            resources.displayMetrics
        ).toInt()
    }

    private fun getStatusBarHeight(): Int {
        val resId = resources.getIdentifier("status_bar_height", "dimen", "android")
        return if (resId > 0) resources.getDimensionPixelSize(resId) else dpToPx(24)
    }

    override fun onDestroy() {
        super.onDestroy()
        isRunning = false
        mainHandler.removeCallbacksAndMessages(null)
        refreshJob?.cancel()
        intervalJob?.cancel()
        scope.cancel()
        removeOverlay()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val CHANNEL_ID = "ihsg_ticker_channel"
        const val NOTIF_ID = 1001
        const val ACTION_STOP = "com.example.ihsgnewsticker.ACTION_STOP"

        @Volatile
        var isRunning: Boolean = false

        @Volatile
        var lastLoadedText: String = "Memuat berita trending dari berbagai kanal & harga IHSG...   •   "
    }
}
