package com.koeiktv.app

import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.MediaController
import android.widget.TextView
import android.widget.VideoView
import androidx.appcompat.app.AppCompatActivity

class PlayerActivity : AppCompatActivity() {

    private lateinit var videoView: VideoView
    private lateinit var infoBanner: TextView

    private val queueUris = mutableListOf<String>()
    private val queueTitles = mutableListOf<String>()
    private val queueArtists = mutableListOf<String>()
    private var currentIndex = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val passedUris = intent.getStringArrayListExtra("queue_uris")
        val passedTitles = intent.getStringArrayListExtra("queue_titles")
        val passedArtists = intent.getStringArrayListExtra("queue_artists")
        currentIndex = intent.getIntExtra("queue_index", 0)

        if (!passedUris.isNullOrEmpty()) {
            queueUris.addAll(passedUris)
            queueTitles.addAll(passedTitles.orEmpty())
            queueArtists.addAll(passedArtists.orEmpty())
        } else {
            val singleUri = intent.getStringExtra("song_uri")
            if (!singleUri.isNullOrBlank()) {
                queueUris.add(singleUri)
                queueTitles.add(intent.getStringExtra("song_title") ?: "Karaoke")
                queueArtists.add(intent.getStringExtra("song_artist") ?: "")
                currentIndex = 0
            }
        }

        val container = FrameLayout(this).apply {
            setBackgroundColor(Color.BLACK)
        }

        videoView = VideoView(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
                Gravity.CENTER
            )
        }

        infoBanner = TextView(this).apply {
            textSize = 15f
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#88000000"))
            setPadding(24, 16, 24, 16)
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.TOP
            )
        }

        val navBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#AA000000"))
            setPadding(16, 12, 16, 20)
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM
            )
        }

        val prevButton = Button(this).apply {
            text = "◀ ရှေ့သီချင်း"
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#2E2E2E"))
            setOnClickListener { playAtIndex(currentIndex - 1) }
        }

        val nextButton = Button(this).apply {
            text = "နောက်သီချင်း ▶"
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#1565C0"))
            val lp = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                marginStart = 24
            }
            layoutParams = lp
            setOnClickListener { playAtIndex(currentIndex + 1) }
        }

        navBar.addView(prevButton)
        navBar.addView(nextButton)

        val mediaController = MediaController(this).apply {
            setAnchorView(videoView)
        }
        videoView.setMediaController(mediaController)

        videoView.setOnCompletionListener {
            if (currentIndex + 1 < queueUris.size) {
                playAtIndex(currentIndex + 1)
            }
        }

        container.addView(videoView)
        container.addView(infoBanner)
        container.addView(navBar)
        setContentView(container)

        if (queueUris.isNotEmpty()) {
            playAtIndex(currentIndex)
        }
    }

    private fun playAtIndex(index: Int) {
        if (index !in queueUris.indices) return
        currentIndex = index

        val title = queueTitles.getOrElse(currentIndex) { "Karaoke" }
        val artist = queueArtists.getOrElse(currentIndex) { "" }
        val queuePosition = "${currentIndex + 1}/${queueUris.size}"

        infoBanner.text = if (artist.isNotBlank()) {
            "[$queuePosition] $title - $artist"
        } else {
            "[$queuePosition] $title"
        }

        videoView.setVideoURI(Uri.parse(queueUris[currentIndex]))
        videoView.setOnPreparedListener { mp ->
            mp.isLooping = false
            videoView.start()
        }
    }

    override fun onPause() {
        super.onPause()
        if (::videoView.isInitialized && videoView.isPlaying) {
            videoView.pause()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::videoView.isInitialized) {
            videoView.stopPlayback()
        }
    }
}
