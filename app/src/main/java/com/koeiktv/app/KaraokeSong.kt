package com.koeiktv.app

import android.net.Uri

data class KaraokeSong(
    val id: Long,
    val title: String,
    val artist: String,
    val uri: Uri,
    val duration: Long
)
