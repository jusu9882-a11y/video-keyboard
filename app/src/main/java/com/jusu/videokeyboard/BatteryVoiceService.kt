package com.jusu.videokeyboard

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.speech.tts.TextToSpeech
import java.util.Locale

class BatteryVoiceService : Service(), TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var pluggedIn = false
    private var full = false
    private var lowAlertSent = false
    private var initializedBatteryState = false
    private var pendingSpeech: String? = null
    private var receiverRegistered = false
    private val handler = Handler(Looper.getMainLooper())

    private val fullAnnouncement = object : Runnable {
        override fun run() {
            if (pluggedIn && full) {
                speakSavedMessage(MainActivity.KEY_FULL_MESSAGE, MainActivity.DEFAULT_FULL_MESSAGE)
                handler.postDelayed(this, FULL_REPEAT_MS)
            }
        }
    }

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent == null) return
            when (intent.action) {
                Intent.ACTION_POWER_CONNECTED -> {
                    if (!pluggedIn) {
                        pluggedIn = true
                        lowAlertSent = false
                        speakSavedMessage(MainActivity.KEY_CHARGING_MESSAGE, MainActivity.DEFAULT_CHARGING_MESSAGE)
                    }
                }
                Intent.ACTION_POWER_DISCONNECTED -> {
                    pluggedIn = false
                    full = false
                    handler.removeCallbacks(fullAnnouncement)
                }
                Intent.ACTION_BATTERY_CHANGED -> handleBatteryChanged(intent)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        tts = TextToSpeech(this, this)
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
        }
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(batteryReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            registerReceiver(batteryReceiver, filter)
        }
        receiverRegistered = true
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(NOTIFICATION_ID, buildNotification())
        return START_STICKY
    }

    private fun handleBatteryChanged(intent: Intent) {
        val level = intent.getIntExtra("level", -1)
        val scale = intent.getIntExtra("scale", 100).coerceAtLeast(1)
        val percent = if (level >= 0) (level * 100 / scale) else -1
        val status = intent.getIntExtra("status", -1)
        val isPlugged = intent.getIntExtra("plugged", 0) != 0
        val isFull = status == android.os.BatteryManager.BATTERY_STATUS_FULL || percent >= 100

        if (!initializedBatteryState) {
            initializedBatteryState = true
            pluggedIn = isPlugged
            if (pluggedIn) {
                speakSavedMessage(MainActivity.KEY_CHARGING_MESSAGE, MainActivity.DEFAULT_CHARGING_MESSAGE)
            }
        } else if (isPlugged && !pluggedIn) {
            pluggedIn = true
            lowAlertSent = false
            speakSavedMessage(MainActivity.KEY_CHARGING_MESSAGE, MainActivity.DEFAULT_CHARGING_MESSAGE)
        } else if (!isPlugged && pluggedIn) {
            pluggedIn = false
            full = false
            handler.removeCallbacks(fullAnnouncement)
        }

        if (!pluggedIn && percent in 0..LOW_BATTERY_THRESHOLD && !lowAlertSent) {
            lowAlertSent = true
            speakSavedMessage(MainActivity.KEY_LOW_MESSAGE, MainActivity.DEFAULT_LOW_MESSAGE)
        } else if (percent > LOW_BATTERY_THRESHOLD) {
            lowAlertSent = false
        }

        if (pluggedIn && isFull && !full) {
            full = true
            handler.removeCallbacks(fullAnnouncement)
            speakSavedMessage(MainActivity.KEY_FULL_MESSAGE, MainActivity.DEFAULT_FULL_MESSAGE)
            handler.postDelayed(fullAnnouncement, FULL_REPEAT_MS)
        } else if ((!pluggedIn || !isFull) && full) {
            full = false
            handler.removeCallbacks(fullAnnouncement)
        }
    }

    private fun speakSavedMessage(key: String, fallback: String) {
        val message = getSharedPreferences(MainActivity.PREFS, MODE_PRIVATE)
            .getString(key, fallback)?.trim().orEmpty().ifEmpty { fallback }
        if (ttsReady) {
            tts?.speak(message, TextToSpeech.QUEUE_FLUSH, null, "battery_voice_$key")
        } else {
            pendingSpeech = message
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val languageResult = tts?.setLanguage(Locale.getDefault())
            ttsReady = languageResult != TextToSpeech.LANG_MISSING_DATA &&
                languageResult != TextToSpeech.LANG_NOT_SUPPORTED
            if (ttsReady) {
                pendingSpeech?.let { tts?.speak(it, TextToSpeech.QUEUE_FLUSH, null, "battery_voice_pending") }
                pendingSpeech = null
            }
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(
                CHANNEL_ID, "Battery Voice Assistant", NotificationManager.IMPORTANCE_LOW
            ).apply { description = "Shows when spoken battery monitoring is active" }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val builder = if (Build.VERSION.SDK_INT >= 26) {
            Notification.Builder(this, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }
        return builder
            .setSmallIcon(android.R.drawable.ic_lock_idle_charging)
            .setContentTitle("Battery Voice Assistant is active")
            .setContentText("Battery alerts are enabled; full charge repeats every 5 seconds.")
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        handler.removeCallbacks(fullAnnouncement)
        if (receiverRegistered) {
            try { unregisterReceiver(batteryReceiver) } catch (_: IllegalArgumentException) { }
        }
        tts?.stop()
        tts?.shutdown()
        tts = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val CHANNEL_ID = "battery_voice_assistant"
        private const val NOTIFICATION_ID = 7021
        private const val LOW_BATTERY_THRESHOLD = 20
        private const val FULL_REPEAT_MS = 5_000L
    }
}
