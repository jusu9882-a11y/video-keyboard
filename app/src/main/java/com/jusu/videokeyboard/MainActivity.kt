package com.jusu.videokeyboard

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Spinner
import android.widget.TextView

/**
 * Main control surface for Video Keyboard.
 *
 * A compact three-destination layout keeps keyboard styling, video backgrounds,
 * and battery announcements separate instead of putting every control in one long page.
 */
class MainActivity : Activity() {
    private lateinit var pageHost: FrameLayout
    private lateinit var status: TextView
    private lateinit var videoStatus: TextView
    private lateinit var onlineVideoUrl: EditText
    private lateinit var lowMessage: EditText
    private lateinit var chargingMessage: EditText
    private lateinit var fullMessage: EditText
    private val navItems = mutableMapOf<String, TextView>()
    private var currentTab = TAB_STUDIO

    private val appBackground = Color.rgb(8, 15, 30)
    private val surfaceColor = Color.rgb(17, 28, 49)
    private val raisedSurfaceColor = Color.rgb(24, 39, 65)
    private val accentColor = Color.rgb(0, 190, 255)
    private val textMutedColor = Color.rgb(155, 174, 201)
    private val textPrimaryColor = Color.rgb(239, 246, 255)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = appBackground
        window.navigationBarColor = appBackground
        window.decorView.systemUiVisibility = 0

        val root = FrameLayout(this).apply {
            setBackgroundColor(this@MainActivity.appBackground)
        }
        val shell = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(this@MainActivity.appBackground)
        }
        shell.addView(buildTopBar(), LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(64)
        ))
        pageHost = FrameLayout(this)
        shell.addView(pageHost, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        ))
        shell.addView(buildBottomNavigation(), LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(68)
        ))
        root.addView(shell, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT
        ))
        setContentView(root)
        showTab(TAB_STUDIO)
        showSplashOverlay(root)
    }

    /**
     * Five-second animated brand reveal, kept separate from the approved app shell.
     */
    private fun showSplashOverlay(root: FrameLayout) {
        val splash = FrameLayout(this).apply {
            setBackgroundColor(appBackground)
            isClickable = true
            isFocusable = true
            contentDescription = "Video Keyboard. Powered by JUSU TECH TEAM"
        }
        val brand = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(28), dp(24), dp(28), dp(24))
        }
        val emblem = FrameLayout(this)
        val halo = TextView(this).apply {
            text = "◌"
            textSize = 116f
            gravity = Gravity.CENTER
            setTextColor(accentColor)
            alpha = 0.82f
        }
        emblem.addView(halo, FrameLayout.LayoutParams(dp(142), dp(142), Gravity.CENTER))
        val mark = ImageView(this).apply {
            setImageResource(R.drawable.ic_video_keyboard)
            scaleType = ImageView.ScaleType.FIT_CENTER
            contentDescription = "Video Keyboard app logo"
        }
        emblem.addView(mark, FrameLayout.LayoutParams(dp(104), dp(104), Gravity.CENTER))
        brand.addView(emblem, LinearLayout.LayoutParams(dp(150), dp(150)).apply {
            bottomMargin = dp(18)
        })
        brand.addView(TextView(this).apply {
            text = "Video Keyboard"
            textSize = 27f
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            setTextColor(textPrimaryColor)
            gravity = Gravity.CENTER
        })
        brand.addView(TextView(this).apply {
            text = "POWERED BY"
            textSize = 11f
            letterSpacing = 0.22f
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            setTextColor(textMutedColor)
            gravity = Gravity.CENTER
            setPadding(0, dp(26), 0, dp(7))
        })
        brand.addView(TextView(this).apply {
            text = "JUSU TECH TEAM"
            textSize = 16f
            letterSpacing = 0.12f
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            setTextColor(accentColor)
            gravity = Gravity.CENTER
        })
        splash.addView(brand, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.CENTER
        ))
        root.addView(splash, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT
        ))

        halo.animate().rotation(360f).setDuration(2200L)
            .setInterpolator(android.view.animation.LinearInterpolator()).withEndAction {
                if (halo.parent != null) {
                    halo.rotation = 0f
                    halo.animate().rotation(360f).setDuration(2200L)
                        .setInterpolator(android.view.animation.LinearInterpolator()).start()
                }
            }.start()
        mark.animate().scaleX(1.09f).scaleY(1.09f).setDuration(720L)
            .setInterpolator(android.view.animation.AccelerateDecelerateInterpolator())
            .withEndAction {
                if (mark.parent != null) {
                    mark.animate().scaleX(1f).scaleY(1f).setDuration(720L)
                        .setInterpolator(android.view.animation.AccelerateDecelerateInterpolator()).start()
                }
            }.start()

        splash.postDelayed({
            splash.animate().alpha(0f).setDuration(450L)
                .withEndAction { root.removeView(splash) }.start()
        }, 4550L)
    }

    private fun buildTopBar(): View {
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(20), 0, dp(20), 0)
            setBackgroundColor(appBackground)
        }
        val mark = TextView(this).apply {
            text = "▶"
            textSize = 21f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            background = rounded(accentColor, 16)
        }
        bar.addView(mark, LinearLayout.LayoutParams(dp(40), dp(40)))
        val title = TextView(this).apply {
            text = "Video Keyboard"
            textSize = 19f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setTextColor(textPrimaryColor)
            setPadding(dp(12), 0, 0, 0)
        }
        bar.addView(title, LinearLayout.LayoutParams(0, -2, 1f))
        val settings = TextView(this).apply {
            text = "⚙"
            textSize = 25f
            gravity = Gravity.CENTER
            setTextColor(textPrimaryColor)
            contentDescription = "Open settings"
            setOnClickListener { showTab(TAB_SETTINGS) }
        }
        bar.addView(settings, LinearLayout.LayoutParams(dp(44), dp(48)))
        return bar
    }

    private fun buildBottomNavigation(): View {
        val nav = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(6), dp(8), dp(6))
            background = rounded(surfaceColor, 20)
        }
        listOf(
            TAB_STUDIO to "⌘\nStudio",
            TAB_BACKGROUNDS to "▣\nBackgrounds",
            TAB_SETTINGS to "⚙\nSettings"
        ).forEach { (tab, label) ->
            val item = TextView(this).apply {
                text = label
                textSize = 12f
                gravity = Gravity.CENTER
                setLineSpacing(dp(2).toFloat(), 1f)
                setPadding(dp(4), dp(4), dp(4), dp(4))
                isClickable = true
                isFocusable = true
                contentDescription = tab
                setOnClickListener { showTab(tab) }
            }
            navItems[tab] = item
            nav.addView(item, LinearLayout.LayoutParams(0, -1, 1f))
        }
        return nav
    }

    private fun showTab(tab: String) {
        currentTab = tab
        navItems.forEach { (name, view) ->
            val selected = name == tab
            view.setTextColor(if (selected) accentColor else textMutedColor)
            view.typeface = Typeface.create("sans-serif-medium", if (selected) Typeface.BOLD else Typeface.NORMAL)
            view.background = if (selected) rounded(Color.rgb(21, 54, 82), 14) else null
        }
        pageHost.removeAllViews()
        val page = when (tab) {
            TAB_BACKGROUNDS -> buildBackgroundsPage()
            TAB_SETTINGS -> buildSettingsPage()
            else -> buildStudioPage()
        }
        pageHost.addView(page)
    }

    private fun pageScroll(content: LinearLayout): View {
        return ScrollView(this).apply {
            clipToPadding = false
            isFillViewport = true
            setPadding(dp(18), dp(14), dp(18), dp(22))
            addView(content)
        }
    }

    private fun pageColumn(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
    }

    private fun buildStudioPage(): View {
        val page = pageColumn()
        page.addView(heading("Keyboard Studio", "Design your keyboard experience"))
        page.addView(card {
            addView(label("YOUR KEYBOARD", 11, textMutedColor, true))
            addView(TextView(this@MainActivity).apply {
                text = "3D Floating Keys"
                textSize = 22f
                typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
                setTextColor(textPrimaryColor)
                setPadding(0, dp(5), 0, dp(3))
            })
            addView(label("Raised keycaps • tactile press animation • video beneath", 13, textMutedColor))
            addView(primaryButton("Enable / switch keyboard") {
                (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager).showInputMethodPicker()
            })
        })
        page.addView(sectionHeading("Choose a keycap finish"))
        val styles = listOf(
            "Mechanical" to KeyboardKeysView.STYLE_MECHANICAL,
            "Glass" to KeyboardKeysView.STYLE_GLASS,
            "Neon" to KeyboardKeysView.STYLE_NEON,
            "Soft" to KeyboardKeysView.STYLE_SOFT
        )
        val selected = getSharedPreferences(PREFS, MODE_PRIVATE)
            .getString(KEY_3D_STYLE, KeyboardKeysView.STYLE_MECHANICAL)
        val styleRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        styles.forEach { (name, value) ->
            val tile = TextView(this).apply {
                text = name
                textSize = 12f
                gravity = Gravity.CENTER
                setTextColor(if (selected == value) Color.WHITE else textMutedColor)
                background = rounded(if (selected == value) Color.rgb(0, 91, 142) else raisedSurfaceColor, 14)
                setPadding(dp(5), dp(15), dp(5), dp(15))
                isClickable = true
                isFocusable = true
                setOnClickListener {
                    getSharedPreferences(PREFS, MODE_PRIVATE).edit().putString(KEY_3D_STYLE, value).apply()
                    showTab(TAB_STUDIO)
                    status.text = "$name 3D finish saved. Reopen the keyboard to apply it."
                }
            }
            styleRow.addView(tile, LinearLayout.LayoutParams(0, dp(52), 1f).apply {
                marginEnd = dp(6)
            })
        }
        page.addView(styleRow)
        page.addView(card {
            addView(label("KEY DEPTH", 11, textMutedColor, true))
            val prefs = getSharedPreferences(PREFS, MODE_PRIVATE)
            val depthValue = prefs.getInt(KEY_3D_DEPTH, 9).coerceIn(3, 18)
            val depthText = label("Depth: $depthValue", 15, textPrimaryColor, true)
            addView(depthText)
            addView(SeekBar(this@MainActivity).apply {
                max = 15
                progress = depthValue - 3
                progressTintList = android.content.res.ColorStateList.valueOf(accentColor)
                thumbTintList = android.content.res.ColorStateList.valueOf(accentColor)
                setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                        val value = progress + 3
                        depthText.text = "Depth: $value"
                        if (fromUser) prefs.edit().putInt(KEY_3D_DEPTH, value).apply()
                    }
                    override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
                    override fun onStopTrackingTouch(seekBar: SeekBar?) {
                        status.text = "Key depth saved. Reopen the keyboard to apply it."
                    }
                })
            })
        })
        page.addView(label("Your settings are saved automatically. Reopen the keyboard after changing its finish or depth.", 12, textMutedColor))
        status = label("", 12, accentColor)
        page.addView(status)
        return pageScroll(page)
    }

    private fun buildBackgroundsPage(): View {
        val page = pageColumn()
        page.addView(heading("Backgrounds", "Put your own video behind the keys"))
        page.addView(card {
            addView(label("CURRENT BACKGROUND", 11, textMutedColor, true))
            val prefs = getSharedPreferences(PREFS, MODE_PRIVATE)
            val saved = prefs.getString(KEY_VIDEO_URI, null)
            val online = prefs.getString(KEY_VIDEO_URL, null)
            videoStatus = label(
                when {
                    !online.isNullOrBlank() -> "Online video background selected"
                    !saved.isNullOrBlank() -> "Offline video background selected"
                    else -> "No video selected yet"
                }, 16, textPrimaryColor, true
            )
            addView(videoStatus)
            addView(label("OFFLINE VIDEO", 11, textMutedColor, true))
            addView(label("Choose a video stored on your device. It loops silently beneath the 3D keycaps.", 13, textMutedColor))
            addView(primaryButton("Choose offline video") {
                prefs.edit().remove(KEY_VIDEO_URL).apply()
                openVideoPicker()
            })
            addView(label("ONLINE VIDEO", 11, textMutedColor, true).apply {
                setPadding(0, dp(18), 0, dp(4))
            })
            addView(label("Paste a direct HTTPS video address. MP4 and HLS (.m3u8) streams are supported; ordinary webpage links such as YouTube watch pages are not direct video URLs.", 13, textMutedColor))
            onlineVideoUrl = messageField(prefs.getString(KEY_VIDEO_URL, "") ?: "").apply {
                hint = "https://example.com/video.mp4"
                minLines = 1
                maxLines = 2
                inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_URI
            }
            addView(onlineVideoUrl)
            addView(primaryButton("Use online video") { saveOnlineVideo() })
            addView(secondaryButton("Clear video background") {
                prefs.edit().remove(KEY_VIDEO_URI).remove(KEY_VIDEO_URL).apply()
                videoStatus.text = "No video selected yet"
                status.text = "Video background cleared."
            })
        })
        page.addView(card {
            addView(label("VIDEO GUIDELINES", 11, textMutedColor, true))
            addView(label("• Short looping clips work best\n• Landscape or portrait videos are supported\n• Video audio is muted while typing\n• You can replace the video whenever you like", 13, textPrimaryColor))
        })
        status = label("", 12, accentColor)
        page.addView(status)
        return pageScroll(page)
    }

    private fun buildSettingsPage(): View {
        val page = pageColumn()
        page.addView(heading("Settings", "Keyboard and battery assistant preferences"))
        page.addView(card {
            addView(label("BATTERY VOICE ASSISTANT", 11, textMutedColor, true))
            addView(label("Customize the spoken alerts. Monitoring runs as a foreground service when started.", 13, textMutedColor))
            addView(label("Low battery message · 20% or below", 12, textPrimaryColor, true))
            lowMessage = messageField(getSavedMessage(KEY_LOW_MESSAGE, DEFAULT_LOW_MESSAGE))
            addView(lowMessage)
            addView(label("Charger connected", 12, textPrimaryColor, true))
            chargingMessage = messageField(getSavedMessage(KEY_CHARGING_MESSAGE, DEFAULT_CHARGING_MESSAGE))
            addView(chargingMessage)
            addView(label("Fully charged · repeats every 5 seconds until unplugged", 12, textPrimaryColor, true))
            fullMessage = messageField(getSavedMessage(KEY_FULL_MESSAGE, DEFAULT_FULL_MESSAGE))
            addView(fullMessage)
            addView(secondaryButton("Save voice messages") {
                saveBatteryMessages()
                status.text = "Battery announcement messages saved."
            })
            addView(primaryButton("Start Battery Voice Assistant") {
                saveBatteryMessages()
                val intent = Intent(this@MainActivity, BatteryVoiceService::class.java)
                if (android.os.Build.VERSION.SDK_INT >= 26) startForegroundService(intent) else startService(intent)
                status.text = "Battery Voice Assistant started."
            })
            addView(secondaryButton("Stop Battery Voice Assistant") {
                stopService(Intent(this@MainActivity, BatteryVoiceService::class.java))
                status.text = "Battery Voice Assistant stopped."
            })
        })
        status = label("", 12, accentColor)
        page.addView(status)
        page.addView(card {
            addView(label("ABOUT VIDEO KEYBOARD", 11, textMutedColor, true))
            addView(label("A video-backed Android keyboard with customizable 3D keycaps. No AI writing assistant.", 13, textPrimaryColor))
        })
        return pageScroll(page)
    }

    private fun heading(title: String, subtitle: String): View {
        val group = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(4), 0, dp(16))
        }
        group.addView(TextView(this).apply {
            text = title
            textSize = 25f
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            setTextColor(textPrimaryColor)
        })
        group.addView(label(subtitle, 13, textMutedColor))
        return group
    }

    private fun sectionHeading(value: String): View = TextView(this).apply {
        text = value
        textSize = 16f
        typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
        setTextColor(textPrimaryColor)
        setPadding(0, dp(18), 0, dp(10))
    }

    private fun card(build: LinearLayout.() -> Unit): View {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(15), dp(16), dp(15))
            background = rounded(surfaceColor, 18)
            build()
        }
        return layout.apply {
            val lp = LinearLayout.LayoutParams(-1, -2)
            lp.bottomMargin = dp(14)
            layoutParams = lp
        }
    }

    private fun label(value: String, size: Int = 14, color: Int = textPrimaryColor, bold: Boolean = false): TextView =
        TextView(this).apply {
            text = value
            textSize = size.toFloat()
            setTextColor(color)
            if (bold) typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            setPadding(0, dp(3), 0, dp(7))
        }

    private fun primaryButton(text: String, action: () -> Unit): Button = Button(this).apply {
        this.text = text
        isAllCaps = false
        textSize = 14f
        setTextColor(Color.WHITE)
        background = rounded(accentColor, 14)
        setOnClickListener { action() }
        val lp = LinearLayout.LayoutParams(-1, dp(50))
        lp.topMargin = dp(10)
        layoutParams = lp
    }

    private fun secondaryButton(text: String, action: () -> Unit): Button = Button(this).apply {
        this.text = text
        isAllCaps = false
        textSize = 14f
        setTextColor(textPrimaryColor)
        background = rounded(raisedSurfaceColor, 14)
        setOnClickListener { action() }
        val lp = LinearLayout.LayoutParams(-1, dp(48))
        lp.topMargin = dp(8)
        layoutParams = lp
    }

    private fun messageField(value: String): EditText = EditText(this).apply {
        setText(value)
        textSize = 14f
        setTextColor(textPrimaryColor)
        setHintTextColor(textMutedColor)
        minLines = 2
        maxLines = 4
        setSingleLine(false)
        setPadding(dp(12), dp(8), dp(12), dp(8))
        background = rounded(raisedSurfaceColor, 12)
        val lp = LinearLayout.LayoutParams(-1, -2)
        lp.bottomMargin = dp(8)
        layoutParams = lp
    }

    private fun rounded(color: Int, radius: Int): GradientDrawable =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
        }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density + 0.5f).toInt()

    private fun getSavedMessage(key: String, fallback: String): String =
        getSharedPreferences(PREFS, MODE_PRIVATE).getString(key, fallback) ?: fallback

    private fun saveBatteryMessages() {
        getSharedPreferences(PREFS, MODE_PRIVATE).edit()
            .putString(KEY_LOW_MESSAGE, lowMessage.text.toString().trim().ifEmpty { DEFAULT_LOW_MESSAGE })
            .putString(KEY_CHARGING_MESSAGE, chargingMessage.text.toString().trim().ifEmpty { DEFAULT_CHARGING_MESSAGE })
            .putString(KEY_FULL_MESSAGE, fullMessage.text.toString().trim().ifEmpty { DEFAULT_FULL_MESSAGE })
            .apply()
    }

    private fun saveOnlineVideo() {
        val raw = onlineVideoUrl.text.toString().trim()
        val uri = runCatching { Uri.parse(raw) }.getOrNull()
        if (uri == null || uri.scheme != "https" || uri.host.isNullOrBlank()) {
            status.text = "Enter a valid direct HTTPS video URL."
            return
        }
        getSharedPreferences(PREFS, MODE_PRIVATE).edit()
            .putString(KEY_VIDEO_URL, uri.toString())
            .remove(KEY_VIDEO_URI)
            .apply()
        videoStatus.text = "Online video background selected"
        status.text = "Online video saved. Reopen the keyboard while connected to the internet."
    }

    private fun openVideoPicker() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "video/*"
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        }
        startActivityForResult(intent, REQUEST_VIDEO)
    }

    @Deprecated("Deprecated by Android; retained for broad device compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_VIDEO && resultCode == RESULT_OK) {
            val uri: Uri = data?.data ?: return
            try {
                contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: SecurityException) { }
            getSharedPreferences(PREFS, MODE_PRIVATE).edit().putString(KEY_VIDEO_URI, uri.toString()).remove(KEY_VIDEO_URL).apply()
            showTab(TAB_BACKGROUNDS)
            status.text = "Video background saved."
        }
    }

    companion object {
        const val PREFS = "video_keyboard"
        const val KEY_VIDEO_URI = "video_uri"
        const val KEY_VIDEO_URL = "video_url"
        const val REQUEST_VIDEO = 41
        const val KEY_3D_STYLE = "3d_key_style"
        const val KEY_3D_DEPTH = "3d_key_depth"
        const val KEY_LOW_MESSAGE = "battery_low_message"
        const val KEY_CHARGING_MESSAGE = "battery_charging_message"
        const val KEY_FULL_MESSAGE = "battery_full_message"
        const val DEFAULT_LOW_MESSAGE = "Hey Mr Jusu, this is the right time to charge now."
        const val DEFAULT_CHARGING_MESSAGE = "I'm charging now. Don't worry, I'll inform you when I'm full."
        const val DEFAULT_FULL_MESSAGE = "Hey Mr Jusu, are you there? I'm full now!"
        const val TAB_STUDIO = "Studio"
        const val TAB_BACKGROUNDS = "Backgrounds"
        const val TAB_SETTINGS = "Settings"
    }
}
