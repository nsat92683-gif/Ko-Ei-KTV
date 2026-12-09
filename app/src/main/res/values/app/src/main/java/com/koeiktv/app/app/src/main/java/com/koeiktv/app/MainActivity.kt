package com.koeiktv.app

import android.Manifest
import android.content.ContentUris
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class MainActivity : AppCompatActivity() {

    private var allSongs: List<KaraokeSong> = emptyList()
    private var selectedArtist: String? = null
    private var currentQuery: String = ""

    private lateinit var tvStatus: TextView
    private lateinit var tvCurrentArtist: TextView
    private lateinit var btnBackToArtists: Button
    private lateinit var etSearch: EditText
    private lateinit var rvList: RecyclerView

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            loadVideoSongs()
        } else {
            tvStatus.text = "MP4 သီချင်းများ ဖတ်ရန် Storage/Video permission လိုအပ်ပါသည်။"
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(buildUi())

        checkPermissionAndLoad()
    }

    override fun onResume() {
        super.onResume()
        if (hasVideoPermission()) {
            loadVideoSongs()
        }
    }

    private fun buildUi(): View {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 24, 24, 24)
        }

        val tvTitle = TextView(this).apply {
            text = getString(R.string.app_name)
            textSize = 22f
            setPadding(0, 0, 0, 12)
        }

        tvStatus = TextView(this).apply {
            text = "သီချင်းများ ရှာဖွေနေပါသည်..."
            textSize = 14f
            setPadding(0, 0, 0, 12)
        }

        etSearch = EditText(this).apply {
            hint = "အဆိုတော် သို့မဟုတ် သီချင်း ရှာရန်..."
            singleLine = true
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    currentQuery = s?.toString()?.trim().orEmpty()
                    refreshList()
                }
                override fun afterTextChanged(s: Editable?) {}
            })
        }

        tvCurrentArtist = TextView(this).apply {
            textSize = 16f
            visibility = View.GONE
            setPadding(0, 12, 0, 8)
        }

        btnBackToArtists = Button(this).apply {
            text = "← အဆိုတော်စာရင်းသို့ ပြန်သွားရန်"
            visibility = View.GONE
            setOnClickListener {
                selectedArtist = null
                refreshList()
            }
        }

        rvList = RecyclerView(this).apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        }

        root.addView(tvTitle)
        root.addView(tvStatus)
        root.addView(etSearch)
        root.addView(tvCurrentArtist)
        root.addView(btnBackToArtists)
        root.addView(rvList)
        return root
    }

    private fun hasVideoPermission(): Boolean {
        val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_VIDEO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        return ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED
    }

    private fun checkPermissionAndLoad() {
        if (hasVideoPermission()) {
            loadVideoSongs()
        } else {
            val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                Manifest.permission.READ_MEDIA_VIDEO
            } else {
                Manifest.permission.READ_EXTERNAL_STORAGE
            }
            permissionLauncher.launch(permission)
        }
    }

    private fun loadVideoSongs() {
        val songs = mutableListOf<KaraokeSong>()
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        }

        val projection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.DURATION
        )

        val selection = "${MediaStore.Video.Media.DISPLAY_NAME} LIKE ?"
        val selectionArgs = arrayOf("%.mp4")
        val sortOrder = "${MediaStore.Video.Media.DISPLAY_NAME} ASC"

        contentResolver.query(
            collection,
            projection,
            selection,
            selectionArgs,
            sortOrder
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
            val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
            val durCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val displayName = cursor.getString(nameCol) ?: continue
                val duration = cursor.getLong(durCol)
                val contentUri = ContentUris.withAppendedId(collection, id)
                songs.add(KaraokeSong.fromFileName(id, displayName, contentUri, duration))
            }
        }

        allSongs = songs
        refreshList()
    }

    private fun refreshList() {
        val queryLower = currentQuery.lowercase()

        if (currentQuery.isNotEmpty() && selectedArtist == null) {
            val filteredSongs = allSongs.filter {
                it.title.lowercase().contains(queryLower) ||
                    it.artist.lowercase().contains(queryLower) ||
                    it.fileName.lowercase().contains(queryLower)
            }
            tvCurrentArtist.visibility = View.VISIBLE
            tvCurrentArtist.text = "ရှာဖွေမှုရလဒ် (${filteredSongs.size} ပုဒ်)"
            btnBackToArtists.visibility = View.GONE
            tvStatus.text = "စုစုပေါင်း MP4 သီချင်း: ${allSongs.size} ပုဒ်"
            rvList.adapter = SongAdapter(filteredSongs) { openPlayer(it) }
            return
        }

        val currentArtist = selectedArtist
        if (currentArtist != null) {
            val artistSongs = allSongs.filter { song ->
                song.artist == currentArtist && (
                    queryLower.isEmpty() ||
                        song.title.lowercase().contains(queryLower) ||
                        song.fileName.lowercase().contains(queryLower)
                    )
            }
            tvCurrentArtist.visibility = View.VISIBLE
            tvCurrentArtist.text = "အဆိုတော်: $currentArtist (${artistSongs.size} ပုဒ်)"
            btnBackToArtists.visibility = View.VISIBLE
            tvStatus.text = "စုစုပေါင်း MP4 သီချင်း: ${allSongs.size} ပုဒ်"
            rvList.adapter = SongAdapter(artistSongs) { openPlayer(it) }
            return
        }

        val artists = allSongs
            .groupBy { it.artist }
            .map { (artistName, list) -> ArtistItem(artistName, list.size) }
            .sortedBy { it.name.lowercase() }

        tvCurrentArtist.visibility = View.GONE
        btnBackToArtists.visibility = View.GONE
        tvStatus.text = if (allSongs.isEmpty()) {
            "MP4 ဖိုင် မတွေ့ပါ။ (အဆိုတော် - သီချင်း.mp4 ပုံစံဖြင့် ထည့်သွင်းပါ)"
        } else {
            "အဆိုတော် ${artists.size} ဦး | စုစုပေါင်း MP4 ${allSongs.size} ပုဒ်"
        }

        rvList.adapter = ArtistAdapter(artists) { artistItem ->
            selectedArtist = artistItem.name
            refreshList()
        }
    }

    private fun openPlayer(song: KaraokeSong) {
        val intent = Intent(this, PlayerActivity::class.java).apply {
            putExtra(PlayerActivity.EXTRA_VIDEO_URI, song.uri.toString())
            putExtra(PlayerActivity.EXTRA_SONG_TITLE, "${song.artist} - ${song.title}")
        }
        startActivity(intent)
    }

    private data class ArtistItem(val name: String, val songCount: Int)

    private class ArtistAdapter(
        private val items: List<ArtistItem>,
        private val onClick: (ArtistItem) -> Unit
    ) : RecyclerView.Adapter<ArtistAdapter.VH>() {

        class VH(val view: TextView) : RecyclerView.ViewHolder(view)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val tv = TextView(parent.context).apply {
                layoutParams = RecyclerView.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
                textSize = 18f
                setPadding(16, 28, 16, 28)
            }
            return VH(tv)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val item = items[position]
            holder.view.text = "🎤 ${item.name}  (${item.songCount} ပုဒ်)"
            holder.view.setOnClickListener { onClick(item) }
        }

        override fun getItemCount(): Int = items.size
    }

    private class SongAdapter(
        private val items: List<KaraokeSong>,
        private val onClick: (KaraokeSong) -> Unit
    ) : RecyclerView.Adapter<SongAdapter.VH>() {

        class VH(val view: TextView) : RecyclerView.ViewHolder(view)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val tv = TextView(parent.context).apply {
                layoutParams = RecyclerView.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
                textSize = 16f
                setPadding(16, 26, 16, 26)
            }
            return VH(tv)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val item = items[position]
            holder.view.text = "🎬 ${item.title}  [${item.artist}]"
            holder.view.setOnClickListener { onClick(item) }
        }

        override fun getItemCount(): Int = items.size
    }
}
