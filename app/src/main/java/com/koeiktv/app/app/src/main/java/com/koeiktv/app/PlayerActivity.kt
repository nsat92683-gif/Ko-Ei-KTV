package com.koeiktv.app

import android.content.Context
import android.graphics.Color
import android.media.MediaPlayer
import android.net.Uri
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

object PlaybackManager {

    private var mediaPlayer: MediaPlayer? = null
    private var attachedHolder: SurfaceHolder? = null

    val queue = mutableListOf<KaraokeSong>()
    var currentIndex: Int = -1
        private set

    var isPlaying: Boolean = false
        private set

    var onSongChanged: ((KaraokeSong?, Int, Int) -> Unit)? = null
    var onPlaybackStateChanged: ((Boolean) -> Unit)? = null

    fun currentSong(): KaraokeSong? {
        return if (currentIndex in queue.indices) queue[currentIndex] else null
    }

    fun startQueue(context: Context, songs: List<KaraokeSong>, startIndex: Int = 0) {
        if (songs.isEmpty()) return
        queue.clear()
        queue.addAll(songs)
        playAt(context, startIndex.coerceIn(0, queue.lastIndex))
    }

    fun playAt(context: Context, index: Int) {
        if (index !in queue.indices) return
        currentIndex = index
        val song = queue[currentIndex]

        ensureMediaPlayer(context).apply {
            try {
                reset()
                setDataSource(context.applicationContext, song.uri)
                attachedHolder?.let { holder ->
                    if (holder.surface.isValid) {
                        setDisplay(holder)
                    }
                }
                setOnPreparedListener { mp ->
                    mp.isLooping = false
                    mp.start()
                    isPlaying = true
                    onPlaybackStateChanged?.invoke(true)
                }
                setOnCompletionListener {
                    if (currentIndex + 1 < queue.size) {
                        playAt(context, currentIndex + 1)
                    } else {
                        isPlaying = false
                        onPlaybackStateChanged?.invoke(false)
                    }
                }
                prepareAsync()
            } catch (_: Exception) {
                isPlaying = false
                onPlaybackStateChanged?.invoke(false)
            }
        }

        onSongChanged?.invoke(song, currentIndex, queue.size)
    }

    fun attachSurfaceHolder(holder: SurfaceHolder) {
        attachedHolder = holder
        mediaPlayer?.let { mp ->
            try {
                if (holder.surface.isValid) {
                    mp.setDisplay(holder)
                }
            } catch (_: Exception) {
            }
        }
    }

    fun detachSurfaceHolder(holder: SurfaceHolder) {
        if (attachedHolder == holder) {
            attachedHolder = null
        }
        try {
            mediaPlayer?.setDisplay(null)
        } catch (_: Exception) {
        }
    }

    fun togglePlayPause() {
        val mp = mediaPlayer ?: return
        try {
            if (mp.isPlaying) {
                mp.pause()
                isPlaying = false
                onPlaybackStateChanged?.invoke(false)
            } else {
                mp.start()
                isPlaying = true
                onPlaybackStateChanged?.invoke(true)
            }
        } catch (_: Exception) {
        }
    }

    fun next(context: Context) {
        if (currentIndex + 1 < queue.size) {
            playAt(context, currentIndex + 1)
        }
    }

    fun previous(context: Context) {
        if (currentIndex - 1 >= 0) {
            playAt(context, currentIndex - 1)
        }
    }

    fun seekTo(msec: Int) {
        try {
            mediaPlayer?.seekTo(msec)
        } catch (_: Exception) {
        }
    }

    fun getCurrentPosition(): Int {
        return try {
            mediaPlayer?.currentPosition ?: 0
        } catch (_: Exception) {
            0
        }
    }

    fun getDuration(): Int {
        return try {
            mediaPlayer?.duration ?: 0
        } catch (_: Exception) {
            0
        }
    }

    fun getVideoWidth(): Int = try { mediaPlayer?.videoWidth ?: 0 } catch (_: Exception) { 0 }
    fun getVideoHeight(): Int = try { mediaPlayer?.videoHeight ?: 0 } catch (_: Exception) { 0 }

    private fun ensureMediaPlayer(context: Context): MediaPlayer {
        return mediaPlayer ?: MediaPlayer().apply {
            mediaPlayer = this
        }
    }

    fun releaseAll() {
        try {
            mediaPlayer?.stop()
        } catch (_: Exception) {
        }
        try {
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = null
        attachedHolder = null
        isPlaying = false
    }
}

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
                    uri = Uri.parse(passedUris[i]),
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
        val vidW = PlaybackManager.getVideoWidth()
        val vidH = PlaybackManager.getVideoHeight()

        if (fillScreenMode || vidW <= 0 || vidH <= 0) {
            surfaceView.layoutParams = FrameLayout.LayoutParams(
                screenW,
                screenH,
                Gravity.CENTER
            )
        } else {
            val videoRatio = vidW.toFloat() / vidH.toFloat()
            val screenRatio = screenW.toFloat() / screenH.toFloat()

            val (targetW, targetH) = if (videoRatio > screenRatio) {
                screenW to (screenW.toFloat() / videoRatio).toInt()
            } else {
                (screenH.toFloat() * videoRatio).toInt() to screenH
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
    }
}
