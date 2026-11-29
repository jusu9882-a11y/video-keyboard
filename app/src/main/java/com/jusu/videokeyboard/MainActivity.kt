package com.jusu.videokeyboard

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.view.Gravity
import android.view.inputmethod.InputMethodManager
import android.content.Context

class MainActivity : Activity() {
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(28, 32, 28, 32)
        }
        status = TextView(this).apply {
            text = "Choose a video for the keyboard background. Your keys will be drawn over the video."
            textSize = 17f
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
                (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager)
                    .showInputMethodPicker()
            }
        }
        root.addView(status)
        root.addView(choose)
        root.addView(enable)
        setContentView(root)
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
    }
}
