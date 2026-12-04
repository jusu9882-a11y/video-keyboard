package com.jusu.videokeyboard

import android.content.res.Configuration
import android.inputmethodservice.InputMethodService
import android.net.Uri
import android.view.Gravity
import android.view.TextureView
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.widget.FrameLayout
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer

class VideoKeyboardService : InputMethodService() {
    private var player: ExoPlayer? = null
    private var videoSurface: TextureView? = null
    private var keyboard: KeyboardKeysView? = null

    override fun onEvaluateFullscreenMode(): Boolean = false

    /**
     * Keep the IME panel at a normal keyboard height instead of allowing
     * MATCH_PARENT children to expand a WRAP_CONTENT input window to the
     * available display height.
     */
    private fun keyboardWindowHeightPx(): Int {
        val density = resources.displayMetrics.density
        val isLandscape = resources.configuration.orientation ==
            Configuration.ORIENTATION_LANDSCAPE
        val heightDp = if (isLandscape) {
            220
        } else {
            (resources.configuration.screenHeightDp * 0.28f)
                .toInt()
                .coerceIn(250, 300)
        }
        return (heightDp * density).toInt()
    }

    override fun onCreateInputView(): View {
        val height = keyboardWindowHeightPx()
        val container = FrameLayout(this).apply {
            setBackgroundColor(0xFF111827.toInt())
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                height
            )
        }

        val texture = TextureView(this)
        videoSurface = texture
        container.addView(texture, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT
        ))

        val keys = KeyboardKeysView(this) { key ->
            val connection = currentInputConnection ?: return@KeyboardKeysView
            when (key) {
                "⌫" -> connection.deleteSurroundingText(1, 0)
                "↵" -> connection.commitText("\\n", 1)
                "⇧" -> keyboard?.let { it.shifted = !it.shifted; it.invalidate() }
                "🌐" -> switchToNextInputMethod(false)
                " " -> connection.commitText(" ", 1)
                else -> {
                    val shifted = keyboard?.shifted == true
                    connection.commitText(if (shifted) key.uppercase() else key, 1)
                    if (shifted) keyboard?.let { it.shifted = false; it.invalidate() }
                }
            }
        }
        keyboard = keys
        container.addView(keys, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT
        ))
        player?.setVideoTextureView(texture)
        return container
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)

        val height = keyboardWindowHeightPx()
        window?.window?.let { imeWindow ->
            imeWindow.setLayout(
                WindowManager.LayoutParams.MATCH_PARENT,
                height
            )
            imeWindow.setGravity(Gravity.BOTTOM)
        }

        startBackgroundVideo()
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        super.onFinishInputView(finishingInput)
        player?.pause()
    }

    private fun startBackgroundVideo() {
        val prefs = getSharedPreferences(MainActivity.PREFS, MODE_PRIVATE)
        val raw = prefs.getString(MainActivity.KEY_VIDEO_URL, null)
            ?: prefs.getString(MainActivity.KEY_VIDEO_URI, null)
            ?: return
        val uri = Uri.parse(raw)
        if (player == null) {
            player = ExoPlayer.Builder(this).build().also { exo ->
                exo.repeatMode = Player.REPEAT_MODE_ONE
                exo.volume = 0f
                videoSurface?.let(exo::setVideoTextureView)
                exo.setMediaItem(MediaItem.fromUri(uri))
                exo.prepare()
            }
        } else {
            val current = player?.currentMediaItem?.localConfiguration?.uri
            if (current != uri) {
                player?.setMediaItem(MediaItem.fromUri(uri))
                player?.prepare()
            }
            videoSurface?.let { surface ->
                player?.setVideoTextureView(surface)
            }
        }
        player?.playWhenReady = true
    }

    override fun onWindowHidden() {
        player?.pause()
        super.onWindowHidden()
    }

    override fun onDestroy() {
        player?.clearVideoTextureView(videoSurface)
        player?.release()
        player = null
        videoSurface = null
        super.onDestroy()
    }
}
