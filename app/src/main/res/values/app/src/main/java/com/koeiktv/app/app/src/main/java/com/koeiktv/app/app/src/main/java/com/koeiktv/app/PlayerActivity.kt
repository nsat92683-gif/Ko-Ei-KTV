package com.koeiktv.app

import android.net.Uri
import android.os.Bundle
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.appcompat.app.AppCompatActivity
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView

class PlayerActivity : AppCompatActivity() {

    private var player: ExoPlayer? = null
    private lateinit var playerView: PlayerView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = FrameLayout(this).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setBackgroundColor(android.graphics.Color.BLACK)
        }

        playerView = PlayerView(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            useController = true
        }

        root.addView(playerView)
        setContentView(root)

        val uriString = intent.getStringExtra(EXTRA_VIDEO_URI)
        val songTitle = intent.getStringExtra(EXTRA_SONG_TITLE).orEmpty()
        if (songTitle.isNotEmpty()) {
            title = songTitle
        }

        if (!uriString.isNullOrEmpty()) {
            initializePlayer(Uri.parse(uriString))
        }
    }

    private fun initializePlayer(videoUri: Uri) {
        val exoPlayer = ExoPlayer.Builder(this).build().also {
            player = it
            playerView.player = it
            val mediaItem = MediaItem.fromUri(videoUri)
            it.setMediaItem(mediaItem)
            it.prepare()
            it.playWhenReady = true
        }
    }

    override fun onStop() {
        super.onStop()
        releasePlayer()
    }

    override fun onDestroy() {
        super.onDestroy()
        releasePlayer()
    }

    private fun releasePlayer() {
        player?.release()
        player = null
    }

    companion object {
        const val EXTRA_VIDEO_URI = "extra_video_uri"
        const val EXTRA_SONG_TITLE = "extra_song_title"
    }
}
