package com.bobtv.player

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView

class SplashActivity : AppCompatActivity() {
    private var player: ExoPlayer? = null
    private var navigated = false
    private val handler = Handler(Looper.getMainLooper())
    private val fallback = Runnable { navigate() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        val root = findViewById<View>(R.id.splashRoot)
        root.setOnClickListener { navigate() }
        root.requestFocus()

        val exo = ExoPlayer.Builder(this).build()
        val view = findViewById<PlayerView>(R.id.splashPlayer)
        view.player = exo
        view.useController = false

        exo.setPlaybackSpeed(1.75f)
        val uri = Uri.parse("android.resource://$packageName/${R.raw.bob_intro}")
        exo.setMediaItem(MediaItem.fromUri(uri))
        exo.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) navigate()
            }
        })
        exo.prepare()
        exo.playWhenReady = true
        player = exo

        // Segurança: se o vídeo travar, abre o app em até 7s.
        handler.postDelayed(fallback, 7000)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_BACK ||
            keyCode == KeyEvent.KEYCODE_DPAD_CENTER ||
            keyCode == KeyEvent.KEYCODE_ENTER
        ) {
            navigate()
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    private fun navigate() {
        if (navigated) return
        navigated = true
        handler.removeCallbacks(fallback)
        player?.release()
        player = null
        val next = if (SessionStore.load(this) != null) {
            Intent(this, BrowseActivity::class.java)
        } else {
            Intent(this, LoginActivity::class.java)
        }
        startActivity(next)
        finish()
    }

    override fun onDestroy() {
        handler.removeCallbacks(fallback)
        player?.release()
        player = null
        super.onDestroy()
    }
}
