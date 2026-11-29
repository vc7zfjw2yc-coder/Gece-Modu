package com.alikiyak.gecemodu

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.TextView
import android.widget.Toast

class OverlayService : Service() {

    companion object {
        const val ACTION_APPLY = "com.alikiyak.gecemodu.APPLY"   // kayıtlı modu uygula
        const val ACTION_CYCLE = "com.alikiyak.gecemodu.CYCLE"   // sıradaki profile geç
        const val ACTION_SET = "com.alikiyak.gecemodu.SET"       // belirli moda geç
        const val EXTRA_MODE = "mode"
        const val EXTRA_SILENT = "silent"
        private const val CHANNEL = "overlay"
        private const val NOTIF_ID = 7

        // Arayüz sadece sağlıklı çalışıp çalışmadığını bilmek için okur
        @Volatile var running = false

        fun send(c: Context, action: String, mode: Int = -1, silent: Boolean = false) {
            val i = Intent(c, OverlayService::class.java).setAction(action)
                .putExtra(EXTRA_MODE, mode).putExtra(EXTRA_SILENT, silent)
            try {
                if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(i) else c.startService(i)
            } catch (e: Exception) {
                Toast.makeText(c, "Gece Modu başlatılamadı: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    private val handler = Handler(Looper.getMainLooper())
    private var wm: WindowManager? = null
    private var root: FrameLayout? = null
    private var warmView: View? = null
    private var dimView: View? = null
    private var label: TextView? = null
    private val hideLabel = Runnable {
        label?.animate()?.alpha(0f)?.setDuration(600)?.start()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // startForegroundService sonrası 5 sn içinde zorunlu
        goForeground()

        val silent = intent?.getBooleanExtra(EXTRA_SILENT, false) ?: false
        val current = Prefs.mode(this)
        val target = when (intent?.action) {
            ACTION_CYCLE -> Prefs.next(current)
            ACTION_SET -> intent.getIntExtra(EXTRA_MODE, current)
            else -> current
        }

        if (target != Prefs.OFF && !Settings.canDrawOverlays(this)) {
            Prefs.setMode(this, Prefs.OFF)
            Toast.makeText(this, "Gece Modu: ekran üstü izni yok. Uygulamayı açın.", Toast.LENGTH_LONG).show()
            shutdown()
            return START_NOT_STICKY
        }

        Prefs.setMode(this, target)
        if (target == Prefs.OFF) {
            if (!silent && intent?.action != ACTION_APPLY) {
                Toast.makeText(this, "Gece Modu kapalı", Toast.LENGTH_SHORT).show()
            }
            shutdown()
            return START_NOT_STICKY
        }

        Prefs.setLastOn(this, target)
        running = true
        showOverlay(target, announce = !silent && intent?.action != ACTION_APPLY)
        return START_STICKY
    }

    private fun goForeground() {
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        if (nm.getNotificationChannel(CHANNEL) == null) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL, "Gece Modu katmanı", NotificationManager.IMPORTANCE_MIN)
            )
        }
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val n: Notification = Notification.Builder(this, CHANNEL)
            .setSmallIcon(android.R.drawable.star_on)
            .setContentTitle("Gece Modu açık")
            .setContentText(Prefs.name(Prefs.mode(this)))
            .setContentIntent(open)
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIF_ID, n)
        }
    }

    private fun dp(v: Float) =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, resources.displayMetrics).toInt()

    private fun ensureViews() {
        if (root != null) return
        val r = FrameLayout(this)
        val warm = View(this)
        val dim = View(this)
        val lbl = TextView(this).apply {
            setTextColor(Color.parseColor("#FFE2B8"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
            setPadding(dp(18f), dp(10f), dp(18f), dp(10f))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#CC1A1208"))
                cornerRadius = dp(12f).toFloat()
            }
            alpha = 0f
        }
        val full = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        r.addView(warm, full)
        r.addView(dim, FrameLayout.LayoutParams(full))
        r.addView(lbl, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.TOP or Gravity.END
        ).apply { setMargins(0, dp(28f), dp(36f), 0) })

        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            // Ekranın tamamını (kenar boşlukları dahil) kaplamak için gerçek boyut
            val m = resources.displayMetrics
            val size = maxOf(m.widthPixels, m.heightPixels) + dp(200f)
            width = size; height = size
            x = -dp(100f); y = -dp(100f)
            title = "GeceModuOverlay"
        }
        try {
            wm?.addView(r, lp)
            root = r; warmView = warm; dimView = dim; label = lbl
        } catch (e: Exception) {
            Toast.makeText(this, "Katman eklenemedi: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun showOverlay(profile: Int, announce: Boolean) {
        ensureViews()
        val dim = Prefs.dim(this, profile).coerceIn(0, 90)
        val warm = Prefs.warm(this, profile).coerceIn(0, 100)
        // Sıcak ton: turuncu-amber katman (mavi kanalı 0) -> mavi ışığı keser
        val warmAlpha = (warm / 100f * 0.55f * 255).toInt()
        warmView?.setBackgroundColor(Color.argb(warmAlpha, 255, 120, 0))
        // Karartma: siyah katman
        val dimAlpha = (dim / 100f * 255).toInt()
        dimView?.setBackgroundColor(Color.argb(dimAlpha, 0, 0, 0))

        if (announce) {
            label?.let {
                it.text = "${Prefs.name(profile)}  ·  %$dim"
                it.animate().cancel()
                it.alpha = 1f
                handler.removeCallbacks(hideLabel)
                handler.postDelayed(hideLabel, 1800)
            }
        }
        // Bildirim metnini güncelle
        goForeground()
    }

    private fun removeOverlay() {
        handler.removeCallbacks(hideLabel)
        root?.let { try { wm?.removeView(it) } catch (_: Exception) {} }
        root = null; warmView = null; dimView = null; label = null
    }

    private fun shutdown() {
        running = false
        removeOverlay()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        running = false
        removeOverlay()
        super.onDestroy()
    }
}
