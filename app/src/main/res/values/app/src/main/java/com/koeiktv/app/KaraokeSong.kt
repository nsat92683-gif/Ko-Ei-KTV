package com.koeiktv.app

import android.net.Uri

data class KaraokeSong(
    val id: Long,
    val title: String,
    val artist: String,
    val fileName: String,
    val uri: Uri,
    val durationMs: Long
) {
    companion object {
        fun fromFileName(
            id: Long,
            rawFileName: String,
            uri: Uri,
            durationMs: Long
        ): KaraokeSong {
            val cleanName = rawFileName.substringBeforeLast(".")
            val parts = cleanName.split(" - ", limit = 2)
            return if (parts.size == 2) {
                val artistName = parts[0].trim().ifEmpty { "အခြား" }
                val songTitle = parts[1].trim().ifEmpty { cleanName }
                KaraokeSong(
                    id = id,
                    title = songTitle,
                    artist = artistName,
                    fileName = rawFileName,
                    uri = uri,
                    durationMs = durationMs
                )
            } else {
                KaraokeSong(
                    id = id,
                    title = cleanName.ifEmpty { rawFileName },
                    artist = "အခြား",
                    fileName = rawFileName,
                    uri = uri,
                    durationMs = durationMs
                )
            }
        }
    }
}
