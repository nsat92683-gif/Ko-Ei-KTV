package com.koeiktv.app

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Layout file name (ဥပမာ activity_main.xml) ရှိရင် setContentView(R.layout.activity_main) လို့ ပြောင်းသုံးနိုင်ပါတယ်
    }

    private fun openPlayer(song: KaraokeSong) {
        val intent = Intent(this, PlayerActivity::class.java).apply {
            putExtra("song_id", song.id)
            putExtra("song_title", song.title)
            putExtra("song_artist", song.artist)
            putExtra("song_uri", song.uri.toString())
            putExtra("song_duration", song.duration)
        }
        startActivity(intent)
    }
}
