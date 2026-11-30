package com.jusu.videokeyboard

import android.inputmethodservice.InputMethodService
import android.net.Uri
import android.view.Gravity
import android.view.TextureView
import android.view.View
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

    /**
     * An IME must remain an input panel, including on devices/orientations where
     * Android would otherwise offer the fullscreen extract editor.
     */
    override fun onEvaluateFullscreenMode(): Boolean = false

    override fun onCreateInputView(): View {
        val container = FrameLayout(this)
        container.setBackgroundColor(0xFF111827.toInt())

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

        // Keep the IME window bottom-docked and content-sized like a normal
        // Android keyboard. The input view fills this window; it must not size
        // the window itself to the full display.
        window?.window?.let { imeWindow ->
            imeWindow.setLayout(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.WRAP_CONTENT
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
        val raw = getSharedPreferences(MainActivity.PREFS, MODE_PRIVATE)
            .getString(MainActivity.KEY_VIDEO_URI, null) ?: return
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
