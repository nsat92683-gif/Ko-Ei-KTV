package com.koeiktv.app

import android.Manifest
import android.content.ContentUris
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.Spinner
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    private val allSongs = mutableListOf<KaraokeSong>()
    private val filteredSongs = mutableListOf<KaraokeSong>()
    private val artistOptions = mutableListOf<String>()

    private lateinit var listAdapter: ArrayAdapter<String>
    private lateinit var artistAdapter: ArrayAdapter<String>
    private lateinit var statusText: TextView
    private lateinit var searchInput: EditText
    private lateinit var artistSpinner: Spinner

    private var isUpdatingSpinner = false

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        loadMp4Songs()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val rootLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#121212"))
            setPadding(24, 24, 24, 24)
        }

        val headerText = TextView(this).apply {
            text = "Ko-Ei KTV"
            textSize = 24f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 14)
        }

        searchInput = EditText(this).apply {
            hint = "အဆိုတော် သို့မဟုတ် သီချင်းနာမည် ရှာရန်..."
            setHintTextColor(Color.parseColor("#9E9E9E"))
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#242424"))
            setPadding(24, 18, 24, 18)
        }

        val artistLabel = TextView(this).apply {
            text = "အဆိုတော်အလိုက် ရွေးရန်:"
            textSize = 13f
            setTextColor(Color.parseColor("#90CAF9"))
            setPadding(4, 14, 4, 6)
        }

        artistSpinner = Spinner(this).apply {
            setBackgroundColor(Color.parseColor("#242424"))
            setPadding(16, 12, 16, 12)
        }

        artistAdapter = object : ArrayAdapter<String>(
            this,
            android.R.layout.simple_spinner_item,
            artistOptions
        ) {
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val v = super.getView(position, convertView, parent) as TextView
                v.setTextColor(Color.WHITE)
                v.textSize = 15f
                return v
            }

            override fun getDropDownView(position: Int, convertView: View?, parent: ViewGroup): View {
                val v = super.getDropDownView(position, convertView, parent) as TextView
                v.setBackgroundColor(Color.parseColor("#1E1E1E"))
                v.setTextColor(Color.WHITE)
                v.setPadding(24, 20, 24, 20)
                v.textSize = 15f
                return v
            }
        }.apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        artistSpinner.adapter = artistAdapter

        statusText = TextView(this).apply {
            text = "MP4 သီချင်းများ ရှာဖွေနေပါသည်..."
            textSize = 14f
            setTextColor(Color.parseColor("#CCCCCC"))
            setPadding(4, 14, 4, 10)
        }

        val songListView = ListView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            dividerHeight = 8
        }

        listAdapter = object : ArrayAdapter<String>(
            this,
            android.R.layout.simple_list_item_2,
            android.R.id.text1,
            mutableListOf()
        ) {
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val view = super.getView(position, convertView, parent)
                val song = filteredSongs[position]
                val line1 = view.findViewById<TextView>(android.R.id.text1)
                val line2 = view.findViewById<TextView>(android.R.id.text2)
                line1.text = song.title
                line1.setTextColor(Color.WHITE)
                line1.textSize = 16f
                line2.text = song.artist
                line2.setTextColor(Color.parseColor("#90CAF9"))
                line2.textSize = 13f
                view.setBackgroundColor(Color.parseColor("#1E1E1E"))
                return view
            }
        }

        songListView.adapter = listAdapter

        searchInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                applyFilters()
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        artistSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(
                parent: AdapterView<*>?,
                view: View?,
                position: Int,
                id: Long
            ) {
                if (!isUpdatingSpinner) {
                    applyFilters()
                }
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        songListView.onItemClickListener = AdapterView.OnItemClickListener { _, _, position, _ ->
            if (position in filteredSongs.indices) {
                openPlayerWithQueue(filteredSongs, position)
            }
        }

        rootLayout.addView(headerText)
        rootLayout.addView(searchInput)
        rootLayout.addView(artistLabel)
        rootLayout.addView(artistSpinner)
        rootLayout.addView(statusText)
        rootLayout.addView(songListView)
        setContentView(rootLayout)

        checkPermissionAndLoad()
    }

    private fun checkPermissionAndLoad() {
        val neededPermissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            arrayOf(Manifest.permission.READ_MEDIA_VIDEO)
        } else {
            arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }

        val allGranted = neededPermissions.all {
            ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
        }

        if (allGranted) {
            loadMp4Songs()
        } else {
            permissionLauncher.launch(neededPermissions)
        }
    }

    private fun loadMp4Songs() {
        allSongs.clear()
        val projection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.DURATION
        )
        val selection = "${MediaStore.Video.Media.DISPLAY_NAME} LIKE ?"
        val selectionArgs = arrayOf("%.mp4")
        val sortOrder = "${MediaStore.Video.Media.DISPLAY_NAME} ASC"

        contentResolver.query(
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
            projection,
            selection,
            selectionArgs,
            sortOrder
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
            val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
            val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val rawName = cursor.getString(nameCol) ?: "Unknown.mp4"
                val duration = cursor.getLong(durationCol)
                val cleanName = rawName.removeSuffix(".mp4").removeSuffix(".MP4").trim()

                val (artist, title) = if (" - " in cleanName) {
                    val parts = cleanName.split(" - ", limit = 2)
                    parts[0].trim().ifEmpty { "အခြား / Unknown" } to parts[1].trim().ifEmpty { cleanName }
                } else if ("-" in cleanName) {
                    val parts = cleanName.split("-", limit = 2)
                    parts[0].trim().ifEmpty { "အခြား / Unknown" } to parts[1].trim().ifEmpty { cleanName }
                } else {
                    "အခြား / Unknown" to cleanName
                }

                val uri = ContentUris.withAppendedId(
                    MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                    id
                )

                allSongs.add(
                    KaraokeSong(
                        id = id,
                        title = title,
                        artist = artist,
                        uri = uri,
                        duration = duration
                    )
                )
            }
        }

        refreshArtistSpinner()
        applyFilters()
    }

    private fun refreshArtistSpinner() {
        val currentSelection = artistSpinner.selectedItem as? String
        val distinctArtists = allSongs.map { it.artist }
            .distinct()
            .sortedWith(compareBy({ it == "အခြား / Unknown" }, { it.lowercase() }))

        artistOptions.clear()
        artistOptions.add("အဆိုတော်အားလုံး (All Artists)")
        artistOptions.addAll(distinctArtists)

        isUpdatingSpinner = true
        artistAdapter.notifyDataSetChanged()
        val restoreIndex = if (currentSelection != null) artistOptions.indexOf(currentSelection) else 0
        artistSpinner.setSelection(if (restoreIndex >= 0) restoreIndex else 0, false)
        isUpdatingSpinner = false
    }

    private fun applyFilters() {
        val query = searchInput.text?.toString()?.trim()?.lowercase().orEmpty()
        val selectedArtist = artistSpinner.selectedItem as? String
        val filterByArtist = selectedArtist != null && selectedArtist != "အဆိုတော်အားလုံး (All Artists)"

        filteredSongs.clear()
        filteredSongs.addAll(
            allSongs.filter { song ->
                val matchesArtist = !filterByArtist || song.artist == selectedArtist
                val matchesQuery = query.isEmpty() ||
                    song.title.lowercase().contains(query) ||
                    song.artist.lowercase().contains(query)
                matchesArtist && matchesQuery
            }
        )

        listAdapter.clear()
        listAdapter.addAll(filteredSongs.map { "${it.title} - ${it.artist}" })
        listAdapter.notifyDataSetChanged()

        val artistsCount = filteredSongs.map { it.artist }.distinct().size
        statusText.text = if (allSongs.isEmpty()) {
            "ဖုန်းထဲမှာ .mp4 သီချင်းဖိုင် မတွေ့သေးပါ။ (ဥပမာ: ဇော်ပိုင် - မိုး.mp4)"
        } else {
            "သီချင်း ${filteredSongs.size} ပုဒ် | အဆိုတော် $artistsCount ဦး"
        }
    }

    private fun openPlayerWithQueue(queue: List<KaraokeSong>, startIndex: Int) {
        val selectedSong = queue[startIndex]
        val intent = Intent(this, PlayerActivity::class.java).apply {
            putExtra("song_id", selectedSong.id)
            putExtra("song_title", selectedSong.title)
            putExtra("song_artist", selectedSong.artist)
            putExtra("song_uri", selectedSong.uri.toString())
            putExtra("song_duration", selectedSong.duration)
            putStringArrayListExtra("queue_uris", ArrayList(queue.map { it.uri.toString() }))
            putStringArrayListExtra("queue_titles", ArrayList(queue.map { it.title }))
            putStringArrayListExtra("queue_artists", ArrayList(queue.map { it.artist }))
            putExtra("queue_index", startIndex)
        }
        startActivity(intent)
    }
}
