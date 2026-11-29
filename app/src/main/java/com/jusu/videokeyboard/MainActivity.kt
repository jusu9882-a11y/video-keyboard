package com.jusu.videokeyboard

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.inputmethod.InputMethodManager
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Spinner
import android.widget.TextView

class MainActivity : Activity() {
    private lateinit var status: TextView
    private lateinit var lowMessage: EditText
    private lateinit var chargingMessage: EditText
    private lateinit var fullMessage: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences(PREFS, MODE_PRIVATE)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(24, 24, 24, 24)
        }
        status = TextView(this).apply {
            text = "Choose a video for your keyboard background. Customize its 3D keycaps and optional spoken battery alerts below."
            textSize = 16f
            gravity = Gravity.CENTER
        }
        val choose = Button(this).apply {
            text = "Choose offline video"
            setOnClickListener {
                val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = "video/*"
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
                }
                startActivityForResult(intent, REQUEST_VIDEO)
            }
        }
        val enable = Button(this).apply {
            text = "Enable keyboard"
            setOnClickListener {
                (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager).showInputMethodPicker()
            }
        }

        root.addView(status)
        root.addView(choose)
        root.addView(enable)
        root.addView(sectionTitle("3D Floating Keys"))
        root.addView(label("Keycap material"))
        val styles = listOf("Mechanical 3D", "Glass 3D", "Neon 3D", "Soft 3D")
        val styleValues = listOf(
            KeyboardKeysView.STYLE_MECHANICAL,
            KeyboardKeysView.STYLE_GLASS,
            KeyboardKeysView.STYLE_NEON,
            KeyboardKeysView.STYLE_SOFT
        )
        val styleSpinner = Spinner(this).apply {
            adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, styles)
            val selected = styleValues.indexOf(prefs.getString(KEY_3D_STYLE, KeyboardKeysView.STYLE_MECHANICAL))
            setSelection(selected.coerceAtLeast(0))
            onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
                override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = Unit
                override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: android.view.View?, position: Int, id: Long) {
                    prefs.edit().putString(KEY_3D_STYLE, styleValues[position]).apply()
                    status.text = "3D style saved. Reopen the keyboard to apply the new material."
                }
            }
        }
        root.addView(styleSpinner)
        root.addView(label("3D key height"))
        val depthLabel = label("Key depth: ${prefs.getInt(KEY_3D_DEPTH, 9)}")
        root.addView(depthLabel)
        root.addView(SeekBar(this).apply {
            max = 15
            progress = (prefs.getInt(KEY_3D_DEPTH, 9) - 3).coerceIn(0, 15)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    val value = progress + 3
                    depthLabel.text = "Key depth: $value"
                    if (fromUser) prefs.edit().putInt(KEY_3D_DEPTH, value).apply()
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
                override fun onStopTrackingTouch(seekBar: SeekBar?) {
                    status.text = "3D depth saved. Reopen the keyboard to apply the new height."
                }
            })
        })

        root.addView(sectionTitle("Battery Voice Assistant"))
        root.addView(label("Low battery message (default: 20% or lower)"))
        lowMessage = messageField(prefs.getString(KEY_LOW_MESSAGE, DEFAULT_LOW_MESSAGE)!!)
        root.addView(lowMessage)
        root.addView(label("Charger connected message"))
        chargingMessage = messageField(prefs.getString(KEY_CHARGING_MESSAGE, DEFAULT_CHARGING_MESSAGE)!!)
        root.addView(chargingMessage)
        root.addView(label("Fully charged message (repeats every 5 seconds until unplugged)"))
        fullMessage = messageField(prefs.getString(KEY_FULL_MESSAGE, DEFAULT_FULL_MESSAGE)!!)
        root.addView(fullMessage)
        root.addView(Button(this).apply {
            text = "Save battery messages"
            setOnClickListener {
                prefs.edit()
                    .putString(KEY_LOW_MESSAGE, lowMessage.text.toString().trim().ifEmpty { DEFAULT_LOW_MESSAGE })
                    .putString(KEY_CHARGING_MESSAGE, chargingMessage.text.toString().trim().ifEmpty { DEFAULT_CHARGING_MESSAGE })
                    .putString(KEY_FULL_MESSAGE, fullMessage.text.toString().trim().ifEmpty { DEFAULT_FULL_MESSAGE })
                    .apply()
                status.text = "Battery announcement messages saved."
            }
        })
        root.addView(Button(this).apply {
            text = "Start Battery Voice Assistant"
            setOnClickListener {
                saveBatteryMessages()
                val serviceIntent = Intent(this@MainActivity, BatteryVoiceService::class.java)
                if (android.os.Build.VERSION.SDK_INT >= 26) startForegroundService(serviceIntent) else startService(serviceIntent)
                status.text = "Battery Voice Assistant is running. Keep its notification visible while it monitors battery status."
            }
        })
        root.addView(Button(this).apply {
            text = "Stop Battery Voice Assistant"
            setOnClickListener {
                stopService(Intent(this@MainActivity, BatteryVoiceService::class.java))
                status.text = "Battery Voice Assistant stopped."
            }
        })
        setContentView(ScrollView(this).apply { addView(root) })
    }

    private fun saveBatteryMessages() {
        getSharedPreferences(PREFS, MODE_PRIVATE).edit()
            .putString(KEY_LOW_MESSAGE, lowMessage.text.toString().trim().ifEmpty { DEFAULT_LOW_MESSAGE })
            .putString(KEY_CHARGING_MESSAGE, chargingMessage.text.toString().trim().ifEmpty { DEFAULT_CHARGING_MESSAGE })
            .putString(KEY_FULL_MESSAGE, fullMessage.text.toString().trim().ifEmpty { DEFAULT_FULL_MESSAGE })
            .apply()
    }

    private fun sectionTitle(value: String) = TextView(this).apply {
        text = value
        textSize = 20f
        setPadding(0, 28, 0, 8)
    }

    private fun label(value: String) = TextView(this).apply {
        text = value
        textSize = 14f
        setPadding(0, 12, 0, 4)
    }

    private fun messageField(value: String) = EditText(this).apply {
        setText(value)
        textSize = 15f
        minLines = 2
        maxLines = 4
        setSingleLine(false)
        hint = "Enter the message to speak"
    }

    @Deprecated("Deprecated by Android; retained for broad device compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_VIDEO && resultCode == RESULT_OK) {
            val uri: Uri = data?.data ?: return
            try {
                contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: SecurityException) { }
            getSharedPreferences(PREFS, MODE_PRIVATE).edit().putString(KEY_VIDEO_URI, uri.toString()).apply()
            status.text = "Video saved. Enable Video Keyboard in Android Settings, then select it as your current keyboard."
        }
    }

    companion object {
        const val PREFS = "video_keyboard"
        const val KEY_VIDEO_URI = "video_uri"
        const val REQUEST_VIDEO = 41
        const val KEY_3D_STYLE = "3d_key_style"
        const val KEY_3D_DEPTH = "3d_key_depth"
        const val KEY_LOW_MESSAGE = "battery_low_message"
        const val KEY_CHARGING_MESSAGE = "battery_charging_message"
        const val KEY_FULL_MESSAGE = "battery_full_message"
        const val DEFAULT_LOW_MESSAGE = "Hey Mr Jusu, this is the right time to charge now."
        const val DEFAULT_CHARGING_MESSAGE = "I'm charging now. Don't worry, I'll inform you when I'm full."
        const val DEFAULT_FULL_MESSAGE = "Hey Mr Jusu, are you there? I'm full now!"
    }
}
