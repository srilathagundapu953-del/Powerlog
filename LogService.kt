package com.example.powerlog

import android.app.*
import android.content.*
import android.os.*
import android.provider.Settings
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

class LogService : Service() {
    private val prefs by lazy { getSharedPreferences("state", MODE_PRIVATE) }
    private val handler = Handler(Looper.getMainLooper())

    // Saves "last seen" about once a minute while the phone is awake
    private val heartbeat = object : Runnable {
        override fun run() {
            seen()
            handler.postDelayed(this, 60_000)
        }
    }

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            when (i.action) {
                Intent.ACTION_SCREEN_ON -> log("Screen ON")
                Intent.ACTION_SCREEN_OFF -> log("Screen OFF")
                Intent.ACTION_SHUTDOWN -> {
                    log("Power OFF")
                    prefs.edit().putBoolean("clean", true).commit()
                }
            }
            seen()
        }
    }

    override fun onCreate() {
        super.onCreate()
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel("log", "Logging", NotificationManager.IMPORTANCE_LOW))
        startForeground(1, Notification.Builder(this, "log")
            .setContentTitle("Recording power and screen events")
            .setSmallIcon(android.R.drawable.ic_menu_recent_history)
            .build())

        checkBoot()

        registerReceiver(receiver, IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SHUTDOWN)
        })
        heartbeat.run()
    }

    private fun checkBoot() {
        val boot = Settings.Global.getInt(contentResolver, Settings.Global.BOOT_COUNT, 0)
        val old = prefs.getInt("boot", -1)
        if (boot == old) return
        if (old != -1) {
            val last = prefs.getLong("seen", 0)
            if (!prefs.getBoolean("clean", false) && last > 0) log("Power OFF (estimated)", last)
            log("Power ON", System.currentTimeMillis() - SystemClock.elapsedRealtime())
        }
        prefs.edit().putInt("boot", boot).putBoolean("clean", false).apply()
    }

    private fun seen() = prefs.edit().putLong("seen", System.currentTimeMillis()).apply()

    private fun log(event: String, time: Long = System.currentTimeMillis()) {
        val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date(time))
        File(filesDir, "events.txt").appendText("$stamp  $event\n")
    }

    override fun onStartCommand(i: Intent?, flags: Int, id: Int) = START_STICKY
    override fun onBind(i: Intent?): IBinder? = null

    override fun onDestroy() {
        handler.removeCallbacks(heartbeat)
        unregisterReceiver(receiver)
        super.onDestroy()
    }
}
