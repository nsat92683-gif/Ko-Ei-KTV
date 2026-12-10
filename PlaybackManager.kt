package com.koeiktv.app

import android.content.Context
import android.media.MediaPlayer
import android.net.Uri
import android.view.SurfaceHolder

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
