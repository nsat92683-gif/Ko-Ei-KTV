package com.koeiktv.app

import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

class PlayerActivity : AppCompatActivity(), SurfaceHolder.Callback {

    private lateinit var surfaceView: SurfaceView
    private lateinit var infoBanner: TextView
    private lateinit var controlPanel: LinearLayout
    private lateinit var playPauseButton: Button
    private lateinit var fillModeButton: Button
    private lateinit var seekBar: SeekBar

    private var fillScreenMode = true
    private var controlsVisible = true
    private val handler = Handler(Looper.getMainLooper())

    private val progressUpdater = object : Runnable {
        override fun run() {
            val dur = PlaybackManager.getDuration()
            val pos = PlaybackManager.getCurrentPosition()
            if (dur > 0) {
                seekBar.max = dur
                seekBar.progress = pos
            }
            handler.postDelayed(this, 500L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        @Suppress("DEPRECATION")
        window.addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN)
        WindowCompat.setDecorFitsSystemWindows(window, false)

        val container = FrameLayout(this).apply {
            setBackgroundColor(Color.BLACK)
        }

        surfaceView = SurfaceView(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
                Gravity.CENTER
            )
            holder.addCallback(this@PlayerActivity)
        }

        infoBanner = TextView(this).apply {
            textSize = 15f
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#B0000000"))
            setPadding(24, 36, 24, 14)
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.TOP
            )
        }

        controlPanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#C8000000"))
            setPadding(20, 12, 20, 24)
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM
            )
        }

        seekBar = SeekBar(this).apply {
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                    if (fromUser) {
                        PlaybackManager.seekTo(progress)
                    }
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        }

        val btnRow1 = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, 8, 0, 6)
        }

        val prevBtn = Button(this).apply {
            text = "◀ ရှေ့"
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#2E2E2E"))
            setOnClickListener { PlaybackManager.previous(this@PlayerActivity) }
        }

        playPauseButton = Button(this).apply {
            text = if (PlaybackManager.isPlaying) "❚❚ ရပ်" else "▶ ဆို"
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#1565C0"))
            val lp = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { marginStart = 12 }
            layoutParams = lp
            setOnClickListener { PlaybackManager.togglePlayPause() }
        }

        val nextBtn = Button(this).apply {
            text = "နောက် ▶"
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#1565C0"))
            val lp = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { marginStart = 12 }
            layoutParams = lp
            setOnClickListener { PlaybackManager.next(this@PlayerActivity) }
        }

        btnRow1.addView(prevBtn)
        btnRow1.addView(playPauseButton)
        btnRow1.addView(nextBtn)

        val btnRow2 = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }

        fillModeButton = Button(this).apply {
            text = "အချိုးကျကြည့်ရန်"
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#37474F"))
            setOnClickListener {
                fillScreenMode = !fillScreenMode
                fillModeButton.text = if (fillScreenMode) "အချိုးကျကြည့်ရန်" else "Screen အပြည့်"
                applySurfaceScaling()
            }
        }

        val hideBtn = Button(this).apply {
            text = "ဖျောက်ရန်"
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#424242"))
            val lp = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { marginStart = 12 }
            layoutParams = lp
            setOnClickListener { setControlsVisibility(false) }
        }

        val stopAndExitBtn = Button(this).apply {
            text = "ပိတ်/ထွက်"
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#C62828"))
            val lp = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { marginStart = 12 }
            layoutParams = lp
            setOnClickListener {
                PlaybackManager.releaseAll()
                finish()
            }
        }

        btnRow2.addView(fillModeButton)
        btnRow2.addView(hideBtn)
        btnRow2.addView(stopAndExitBtn)

        controlPanel.addView(seekBar)
        controlPanel.addView(btnRow1)
        controlPanel.addView(btnRow2)

        container.setOnClickListener {
            setControlsVisibility(!controlsVisible)
        }

        container.addView(surfaceView)
        container.addView(infoBanner)
        container.addView(controlPanel)
        setContentView(container)

        PlaybackManager.onSongChanged = { _, _, _ ->
            refreshSongBanner()
            applySurfaceScaling()
        }
        PlaybackManager.onPlaybackStateChanged = { playing ->
            playPauseButton.text = if (playing) "❚❚ ရပ်" else "▶ ဆို"
        }

        val passedUris = intent.getStringArrayListExtra("queue_uris")
        val passedTitles = intent.getStringArrayListExtra("queue_titles")
        val passedArtists = intent.getStringArrayListExtra("queue_artists")
        val startIdx = intent.getIntExtra("queue_index", 0)

        if (!passedUris.isNullOrEmpty()) {
            val songs = passedUris.indices.map { i ->
                KaraokeSong(
                    id = i.toLong(),
                    title = passedTitles?.getOrElse(i) { "Karaoke" } ?: "Karaoke",
                    artist = passedArtists?.getOrElse(i) { "" } ?: "",
                    uri = android.net.Uri.parse(passedUris[i]),
                    duration = 0L
                )
            }
            PlaybackManager.startQueue(this, songs, startIdx)
        }

        refreshSongBanner()
        setControlsVisibility(true)
        handler.post(progressUpdater)
    }

    private fun refreshSongBanner() {
        val song = PlaybackManager.currentSong()
        val total = PlaybackManager.queue.size
        val posText = if (total > 0) "[${PlaybackManager.currentIndex + 1}/$total] " else ""
        if (song != null) {
            infoBanner.text = if (song.artist.isNotBlank()) {
                "$posText${song.title} - ${song.artist}"
            } else {
                "$posText${song.title}"
            }
        } else {
            infoBanner.text = "Karaoke"
        }
    }

    private fun applySurfaceScaling() {
        val screenW = resources.displayMetrics.widthPixels
        val screenH = resources.displayMetrics.heightPixels
        if (fillScreenMode || PlaybackManager.getVideoWidth() <= 0 || PlaybackManager.getVideoHeight() <= 0) {
            surfaceView.layoutParams = FrameLayout.LayoutParams(
                screenW,
                screenH,
                Gravity.CENTER
            )
        } else {
            val vidW = PlaybackManager.getVideoWidth().toFloat()
            val vidH = PlaybackManager.getVideoHeight().toFloat()
            val videoRatio = vidW / vidH
            val screenRatio = screenW.toFloat() / screenH.toFloat()

            val (targetW, targetH) = if (videoRatio > screenRatio) {
                screenW to (screenW / videoRatio).toInt()
            } else {
                (screenH * videoRatio).toInt() to screenH
            }
            surfaceView.layoutParams = FrameLayout.LayoutParams(targetW, targetH, Gravity.CENTER)
        }
    }

    private fun setControlsVisibility(visible: Boolean) {
        controlsVisible = visible
        val vis = if (visible) View.VISIBLE else View.GONE
        infoBanner.visibility = vis
        controlPanel.visibility = vis

        val controller = WindowInsetsControllerCompat(window, window.decorView)
        if (visible) {
            controller.show(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.hide(WindowInsetsCompat.Type.systemBars())
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        PlaybackManager.attachSurfaceHolder(holder)
        applySurfaceScaling()
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
        PlaybackManager.attachSurfaceHolder(holder)
    }

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        PlaybackManager.detachSurfaceHolder(holder)
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacks(progressUpdater)
        PlaybackManager.onSongChanged = null
        PlaybackManager.onPlaybackStateChanged = null
        // သီချင်းမပိတ်ဘဲ ဆက်ဆိုနေစေရန် releaseAll() မခေါ်ပါ
    }
}
