package com.koeiktv.app

import android.net.Uri

data class KaraokeSong(
    val id: Long,
    val title: String,
    val artist: String,
    val fileName: String,
    val uri: Uri,
    val duration: Long
) {
    companion object {
        fun fromFileName(id: Long, displayName: String, uri: Uri, duration: Long): KaraokeSong {
            val cleanName = displayName.substringBeforeLast(".")
            val parts = cleanName.split(" - ", limit = 2)
            val artist = if (parts.size == 2) parts[0].trim() else "Unknown Artist"
            val title = if (parts.size == 2) parts[1].trim() else cleanName.trim()
            return KaraokeSong(
                id = id,
                title = title.ifEmpty { cleanName },
                artist = artist.ifEmpty { "Unknown Artist" },
                fileName = displayName,
                uri = uri,
                duration = duration
            )
        }
    }
}
