package com.example.powerlog

import android.app.Activity
import android.content.*
import android.os.*
import android.widget.*
import java.io.File

class MainActivity : Activity() {
    private lateinit var text: TextView

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        text = TextView(this).apply { textSize = 16f; setPadding(32, 32, 32, 32) }
        setContentView(ScrollView(this).apply { fitsSystemWindows = true; addView(text) })
        if (Build.VERSION.SDK_INT >= 33)
            requestPermissions(arrayOf("android.permission.POST_NOTIFICATIONS"), 1)
        startForegroundService(Intent(this, LogService::class.java))
    }

    override fun onResume() {
        super.onResume()
        val f = File(filesDir, "events.txt")
        text.text = if (f.exists()) f.readLines().reversed().joinToString("\n")
                    else "No events yet. Turn the screen off and on, then come back."
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        if (i.action == Intent.ACTION_BOOT_COMPLETED)
            c.startForegroundService(Intent(c, LogService::class.java))
    }
}
