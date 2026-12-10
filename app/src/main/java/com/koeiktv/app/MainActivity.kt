package com.koeiktv.app

import android.Manifest
import android.content.ContentUris
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.text.Editable
import android.text.TextUtils
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    private enum class ScreenMode {
        HOME_CARDS,
        MALE_SONGS,
        FEMALE_SONGS,
        ALL_SONGS
    }

    private val allSongs = mutableListOf<KaraokeSong>()
    private val displayedSongs = mutableListOf<KaraokeSong>()
    private val preQueuedSongs = mutableListOf<KaraokeSong>()

    private var currentMode = ScreenMode.HOME_CARDS
    private lateinit var listAdapter: ArrayAdapter<String>
    private lateinit var statusText: TextView
    private lateinit var searchInput: EditText
    private lateinit var cardsContainer: LinearLayout
    private lateinit var listSection: LinearLayout
    private lateinit var sectionTitleText: TextView
    private lateinit var maleCountText: TextView
    private lateinit var femaleCountText: TextView
    private lateinit var allCountText: TextView
    private lateinit var marqueeQueueBar: TextView
    private lateinit var nowPlayingBar: Button

    private val femaleArtists = setOf(
        "ထွန်းအိန္ဒြာဗို", "ဖြိုးပြည့်စုံ", "ပိုပို", "ဆုန်သင်းပါရ်",
        "မေခလာ", "ကော်နီ", "နီနီခင်ဇော်", "အိမ့်ချစ်", "ချမ်းချမ်း",
        "ဝိုင်းစုခိုင်သိန်း", "မီးနို", "ရတနာမိုင်", "အေသင်ချိုဆွေ",
        "လိမ္မော်သီး", "ခင်စုကလျာ", "စိုးပြည့်သဇင်", "မေသဲနုခိုင်",
        "မိစန္ဒီ", "ယွန်းဝတီလွင်မိုး", "သဇင်", "ခင်ဘုဏ်း"
    )

    private val maleArtists = setOf(
        "ဇော်ပိုင်", "Rဇာနည်", "ခင်မောင်တိုး", "ဂျိုးလေး", "ထူးအယ်လင်း",
        "လေးဖြူ", "မျိုးကြီး", "အငဲ", "ဝိုင်ဝိုင်း", "ဟဲလေး",
        "ရွှေထူး", "နောနော်", "G Fatt", "Big Bag", "Iron Cross",
        "မာရဇ္ဇ", "တွတ်ပီ", "စိုင်းထီးဆိုင်", "ခุนသောင်း", "ကိုင်ဇာ",
        "ပန်စီ_လွမ်းမိုး", "ဖိုးကာ", "ဖြူသိမ့်လိုက်", "မင်းကြောင့်",
        "မင်းနင်းသွားတဲ့အကြင်နာပန်း"
    )

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        loadMp4Songs()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val rootLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#101218"))
            setPadding(24, 24, 24, 24)
        }

        val headerText = TextView(this).apply {
            text = "Ko-Ei KTV"
            textSize = 26f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 10)
        }

        // အပေါ်ဘားမှာ ကြိုရွေးထားတဲ့ သီချင်းစာရင်း ရွေ့ပြေးနေမယ့် Ticker Bar
        marqueeQueueBar = TextView(this).apply {
            textSize = 14f
            setTextColor(Color.parseColor("#E0F2F1"))
            background = makeCardBackground("#004D40", "#26A69A")
            setPadding(20, 14, 20, 14)
            singleLine = true
            ellipsize = TextUtils.TruncateAt.MARQUEE
            marqueeRepeatLimit = -1
            isSelected = true
            visibility = View.GONE
            val lp = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = 10 }
            layoutParams = lp
            setOnClickListener {
                if (preQueuedSongs.isNotEmpty()) {
                    openPlayerWithQueue(preQueuedSongs.toList(), 0)
                }
            }
        }

        // ထွက်လိုက်ပေမဲ့ သီချင်းမပိတ်ဘဲ ဆက်ဆိုနေတဲ့အခါ ပြန်ဝင်ဖို့ Bar
        nowPlayingBar = Button(this).apply {
            setTextColor(Color.WHITE)
            background = makeCardBackground("#1B5E20", "#66BB6A")
            setPadding(18, 10, 18, 10)
            visibility = View.GONE
            val lp = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = 10 }
            layoutParams = lp
            setOnClickListener {
                startActivity(Intent(this@MainActivity, PlayerActivity::class.java))
            }
        }

        searchInput = EditText(this).apply {
            hint = "သီချင်း သို့မဟုတ် အဆိုတော် ရှာရန်..."
            setHintTextColor(Color.parseColor("#9E9E9E"))
            setTextColor(Color.WHITE)
            background = makeCardBackground("#1E222D", "#333A4D")
            setPadding(24, 18, 24, 18)
        }

        statusText = TextView(this).apply {
            text = "MP4 သီချင်းများ ရှာဖွေနေပါသည်..."
            textSize = 13f
            setTextColor(Color.parseColor("#B0BEC5"))
            setPadding(6, 12, 6, 12)
        }

        cardsContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }

        val row1 = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }

        val malePair = createTileCard(
            title = "အမျိုးသား\nအဆိုတော်",
            bgColor = "#1565C0",
            borderColor = "#42A5F5"
        ) {
            openMode(ScreenMode.MALE_SONGS)
        }
        val maleCard = malePair.first
        maleCountText = malePair.second

        val femalePair = createTileCard(
            title = "အမျိုးသမီး\nအဆိုတော်",
            bgColor = "#AD1457",
            borderColor = "#F06292"
        ) {
            openMode(ScreenMode.FEMALE_SONGS)
        }
        val femaleCard = femalePair.first
        femaleCountText = femalePair.second

        val maleParams = LinearLayout.LayoutParams(0, 290, 1f).apply {
            marginEnd = 10
        }
        val femaleParams = LinearLayout.LayoutParams(0, 290, 1f).apply {
            marginStart = 10
        }
        row1.addView(maleCard, maleParams)
        row1.addView(femaleCard, femaleParams)

        val allPair = createTileCard(
            title = "သီချင်းအားလုံး (All Songs)",
            bgColor = "#1E2433",
            borderColor = "#455A64"
        ) {
            openMode(ScreenMode.ALL_SONGS)
        }
        val allCard = allPair.first
        allCountText = allPair.second
        val allParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            210
        ).apply {
            topMargin = 20
        }

        cardsContainer.addView(row1)
        cardsContainer.addView(allCard, allParams)

        listSection = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, 12)
        }

        val backButton = Button(this).apply {
            text = "◀ ကွက်များသို့"
            setTextColor(Color.WHITE)
            background = makeCardBackground("#263238", "#455A64")
            setPadding(24, 10, 24, 10)
            setOnClickListener {
                currentMode = ScreenMode.HOME_CARDS
                updateScreenVisibility()
            }
        }

        sectionTitleText = TextView(this).apply {
            textSize = 18f
            setTextColor(Color.WHITE)
            setPadding(20, 0, 0, 0)
        }

        topBar.addView(backButton)
        topBar.addView(sectionTitleText)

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
                val song = displayedSongs[position]
                val line1 = view.findViewById<TextView>(android.R.id.text1)
                val line2 = view.findViewById<TextView>(android.R.id.text2)
                line1.text = song.title
                line1.setTextColor(Color.WHITE)
                line1.textSize = 16f
                line2.text = "${song.artist}  •  ကြာကြာဖိပြီး ကြိုရွေးရန်"
                line2.setTextColor(Color.parseColor("#90CAF9"))
                line2.textSize = 12f
                view.background = makeCardBackground("#1A1F2C", "#2A3246")
                return view
            }
        }
        songListView.adapter = listAdapter

        songListView.onItemClickListener = AdapterView.OnItemClickListener { _, _, position, _ ->
            if (position in displayedSongs.indices) {
                val combinedQueue = buildPlaybackQueue(displayedSongs[position], displayedSongs, position)
                openPlayerWithQueue(combinedQueue, 0)
            }
        }

        songListView.onItemLongClickListener = AdapterView.OnItemLongClickListener { _, _, position, _ ->
            if (position in displayedSongs.indices) {
                val song = displayedSongs[position]
                if (PlaybackManager.currentSong() != null) {
                    // သီချင်းဖွင့်နေဆဲဆိုရင် လက်ရှိ queue နောက်မှာ ချက်ချင်းထည့်ပေးမယ်
                    val insertPos = (PlaybackManager.currentIndex + 1).coerceAtMost(PlaybackManager.queue.size)
                    PlaybackManager.queue.add(insertPos, song)
                    preQueuedSongs.add(song)
                    updateTopBars()
                    Toast.makeText(
                        this,
                        "ဆိုနေဆဲစာရင်းနောက်သို့ ထည့်ပြီးပါပြီ: ${song.title}",
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    preQueuedSongs.add(song)
                    updateTopBars()
                    Toast.makeText(
                        this,
                        "ကြိုရွေးစာရင်းထဲ ထည့်ပြီးပါပြီ: ${song.title}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
            true
        }

        listSection.addView(topBar)
        listSection.addView(songListView)

        searchInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val typed = s?.toString()?.trim().orEmpty()
                if (currentMode == ScreenMode.HOME_CARDS && typed.isNotEmpty()) {
                    currentMode = ScreenMode.ALL_SONGS
                    updateScreenVisibility()
                }
                refreshDisplayedList()
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        rootLayout.addView(headerText)
        rootLayout.addView(marqueeQueueBar)
        rootLayout.addView(nowPlayingBar)
        rootLayout.addView(searchInput)
        rootLayout.addView(statusText)
        rootLayout.addView(cardsContainer)
        rootLayout.addView(listSection)
        setContentView(rootLayout)

        checkPermissionAndLoad()
    }

    override fun onResume() {
        super.onResume()
        updateTopBars()
    }

    private fun updateTopBars() {
        val activeSong = PlaybackManager.currentSong()
        if (activeSong != null) {
            nowPlayingBar.visibility = View.VISIBLE
            nowPlayingBar.text = "♫ ဆိုနေဆဲ: ${activeSong.title}  (Player ပြန်သွားရန်)"
        } else {
            nowPlayingBar.visibility = View.GONE
        }

        if (preQueuedSongs.isEmpty()) {
            marqueeQueueBar.visibility = View.GONE
        } else {
            marqueeQueueBar.visibility = View.VISIBLE
            val itemsText = preQueuedSongs.mapIndexed { idx, s -> "${idx + 1}. ${s.title}" }
                .joinToString("   •   ")
            marqueeQueueBar.text = "▶ ကြိုရွေးထားသော သီချင်း (${preQueuedSongs.size} ပုဒ်):  $itemsText   •   "
            marqueeQueueBar.isSelected = false
            marqueeQueueBar.isSelected = true
        }
    }

    private fun buildPlaybackQueue(
        selectedSong: KaraokeSong,
        sourceList: List<KaraokeSong>,
        startIndex: Int
    ): List<KaraokeSong> {
        val result = mutableListOf<KaraokeSong>()
        result.add(selectedSong)
        if (preQueuedSongs.isNotEmpty()) {
            result.addAll(preQueuedSongs)
            preQueuedSongs.clear()
            updateTopBars()
        } else {
            for (i in (startIndex + 1) until sourceList.size) {
                result.add(sourceList[i])
            }
        }
        return result
    }

    private fun createTileCard(
        title: String,
        bgColor: String,
        borderColor: String,
        onClick: () -> Unit
    ): Pair<LinearLayout, TextView> {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = makeCardBackground(bgColor, borderColor)
            setPadding(20, 20, 20, 20)
            isClickable = true
            isFocusable = true
            setOnClickListener { onClick() }
        }

        val titleView = TextView(this).apply {
            text = title
            textSize = 18f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }

        val countView = TextView(this).apply {
            text = "0 ပုဒ်"
            textSize = 14f
            setTextColor(Color.parseColor("#E0F7FA"))
            gravity = Gravity.CENTER
            setPadding(0, 12, 0, 0)
        }

        card.addView(titleView)
        card.addView(countView)
        return card to countView
    }

    private fun makeCardBackground(fillHex: String, strokeHex: String): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 24f
            setColor(Color.parseColor(fillHex))
            setStroke(3, Color.parseColor(strokeHex))
        }
    }

    private fun openMode(mode: ScreenMode) {
        currentMode = mode
        updateScreenVisibility()
        refreshDisplayedList()
    }

    private fun updateScreenVisibility() {
        when (currentMode) {
            ScreenMode.HOME_CARDS -> {
                cardsContainer.visibility = View.VISIBLE
                listSection.visibility = View.GONE
            }
            ScreenMode.MALE_SONGS -> {
                cardsContainer.visibility = View.GONE
                listSection.visibility = View.VISIBLE
                sectionTitleText.text = "အမျိုးသားအဆိုတော် သီချင်းများ"
            }
            ScreenMode.FEMALE_SONGS -> {
                cardsContainer.visibility = View.GONE
                listSection.visibility = View.VISIBLE
                sectionTitleText.text = "အမျိုးသမီးအဆိုတော် သီချင်းများ"
            }
            ScreenMode.ALL_SONGS -> {
                cardsContainer.visibility = View.GONE
                listSection.visibility = View.VISIBLE
                sectionTitleText.text = "သီချင်းအားလုံး"
            }
        }
    }

    private fun isFemaleArtist(artist: String, rawTitle: String): Boolean {
        val combined = "$artist $rawTitle"
        return femaleArtists.any { combined.contains(it, ignoreCase = true) }
    }

    private fun isMaleArtist(artist: String, rawTitle: String): Boolean {
        if (isFemaleArtist(artist, rawTitle)) return false
        val combined = "$artist $rawTitle"
        return maleArtists.any { combined.contains(it, ignoreCase = true) }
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

        updateCardCounts()
        refreshDisplayedList()
    }

    private fun updateCardCounts() {
        val maleCount = allSongs.count { isMaleArtist(it.artist, it.title) }
        val femaleCount = allSongs.count { isFemaleArtist(it.artist, it.title) }
        maleCountText.text = "$maleCount ပုဒ်"
        femaleCountText.text = "$femaleCount ပုဒ်"
        allCountText.text = "${allSongs.size} ပုဒ်"

        statusText.text = if (allSongs.isEmpty()) {
            "ဖုန်းထဲမှာ .mp4 သီချင်းဖိုင် မတွေ့သေးပါ။"
        } else {
            "စုစုပေါင်း ${allSongs.size} ပုဒ် — ကြာကြာဖိပြီး နောက်ဆိုမယ့်သီချင်း ကြိုရွေးနိုင်ပါသည်"
        }
    }

    private fun refreshDisplayedList() {
        val query = searchInput.text?.toString()?.trim()?.lowercase().orEmpty()

        val baseList = when (currentMode) {
            ScreenMode.HOME_CARDS -> emptyList()
            ScreenMode.MALE_SONGS -> allSongs.filter { isMaleArtist(it.artist, it.title) }
            ScreenMode.FEMALE_SONGS -> allSongs.filter { isFemaleArtist(it.artist, it.title) }
            ScreenMode.ALL_SONGS -> allSongs
        }

        displayedSongs.clear()
        displayedSongs.addAll(
            baseList.filter { song ->
                query.isEmpty() ||
                    song.title.lowercase().contains(query) ||
                    song.artist.lowercase().contains(query)
            }
        )

        listAdapter.clear()
        listAdapter.addAll(displayedSongs.map { "${it.title} - ${it.artist}" })
        listAdapter.notifyDataSetChanged()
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
