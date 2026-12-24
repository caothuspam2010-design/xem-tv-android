package com.muse.tvapp

import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.content.SharedPreferences
import android.content.pm.ActivityInfo
import android.graphics.Color
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.widget.Button
import android.widget.ProgressBar
import android.widget.EditText
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.PrintWriter
import java.io.StringWriter
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.concurrent.thread

data class Channel(val name: String, val url: String, val category: String, val custom: Boolean = false, val web: Boolean = false)

class MainActivity : AppCompatActivity() {

    private lateinit var prefs: SharedPreferences
    private var player: ExoPlayer? = null
    private lateinit var playerView: PlayerView
    private lateinit var channelList: LinearLayout
    private lateinit var statusText: TextView
    private lateinit var nowPlayingText: TextView
    private lateinit var controlsLayout: LinearLayout
    private lateinit var searchInput: EditText
    private lateinit var categoryRow: LinearLayout

    // Kênh Việt Nam: nhà đài chưa công bố link HLS trực tiếp công khai không cần đăng nhập,
    // nên các mục này mở trang xem trực tuyến chính thức của nhà đài bằng trình duyệt.
    // Kênh quốc tế bên dưới là stream HLS chính thức/công khai, phát ngay trong app.
    private val builtInChannels = listOf(
        Channel("VTV1", "https://vtv.vn/truyen-hinh-truc-tuyen/vtv1.htm", "Việt Nam — trang chính thức", web = true),
        Channel("VTV2", "https://vtv.vn/truyen-hinh-truc-tuyen/vtv2.htm", "Việt Nam — trang chính thức", web = true),
        Channel("VTV3", "https://vtv.vn/truyen-hinh-truc-tuyen/vtv3.htm", "Việt Nam — trang chính thức", web = true),
        Channel("VTV4", "https://vtv.vn/truyen-hinh-truc-tuyen/vtv4.htm", "Việt Nam — trang chính thức", web = true),
        Channel("VTV5", "https://vtv.vn/truyen-hinh-truc-tuyen/vtv5.htm", "Việt Nam — trang chính thức", web = true),
        Channel("VTV7", "https://vtv.vn/truyen-hinh-truc-tuyen/vtv7.htm", "Việt Nam — trang chính thức", web = true),
        Channel("VTV8", "https://vtv.vn/truyen-hinh-truc-tuyen/vtv8.htm", "Việt Nam — trang chính thức", web = true),
        Channel("VTV9", "https://vtv.vn/truyen-hinh-truc-tuyen/vtv9.htm", "Việt Nam — trang chính thức", web = true),
        Channel("VTVgo — truyền hình số quốc gia", "https://vtvgo.vn", "Việt Nam — trang chính thức", web = true),
        Channel("HTV — Đài TP.HCM", "https://htv.vn", "Việt Nam — trang chính thức", web = true),
        Channel("THVL — Đài Vĩnh Long", "https://thvl.vn", "Việt Nam — trang chính thức", web = true),
        Channel("QPVN — Truyền hình Quốc phòng", "https://qpvn.vn", "Việt Nam — trang chính thức", web = true),
        Channel("VNews — Truyền hình Thông tấn", "https://vnews.gov.vn", "Việt Nam — trang chính thức", web = true),
        Channel("Đài Hà Nội", "https://hanoionline.vn", "Việt Nam — trang chính thức", web = true),
        Channel("Đài Đà Nẵng", "https://dnrt.vn", "Việt Nam — trang chính thức", web = true),
        Channel("Đài Cần Thơ", "https://canthotv.vn", "Việt Nam — trang chính thức", web = true),
        Channel("DW English", "https://dwamdstream102.akamaized.net/hls/live/2015525/dwstream102/index.m3u8", "Tin tức"),
        Channel("France 24 English", "https://france24.lls.pbs.org/index.m3u8", "Tin tức"),
        Channel("Al Jazeera English", "https://live-hls-apps-aje-fa.getaj.net/AJE/index.m3u8", "Tin tức"),
        Channel("NHK World-Japan", "https://masterpl.hls.nhkworld.jp/hls/w/live/smarttv.m3u8", "Tin tức"),
        Channel("Red Bull TV", "https://rbmn-live.akamaized.net/hls/live/590964/BoRB-AT/master.m3u8", "Thể thao"),
        Channel("Kênh thử nghiệm Mux", "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8", "Thử nghiệm"),
        Channel("Kênh thử nghiệm Apple", "https://devstreaming-cdn.apple.com/videos/streaming/examples/bipbop_4x3/bipbop_4x3_variant.m3u8", "Thử nghiệm")
    )

    private var customChannels: MutableList<Channel> = mutableListOf()
    private var favorites: MutableSet<String> = mutableSetOf()
    private var selectedCategory = "Tất cả"
    private var currentChannel: Channel? = null
    private var isFullscreen = false

    companion object {
        // Kiểm tra bản mới: đọc versionCode trong app/build.gradle trên nhánh main,
        // APK tải từ Releases (tag latest) do GitHub Actions build tự động.
        private const val UPDATE_GRADLE_URL =
            "https://raw.githubusercontent.com/caothuspam2010-design/xem-tv-android/main/app/build.gradle"
        private const val UPDATE_APK_URL =
            "https://github.com/caothuspam2010-design/xem-tv-android/releases/download/latest/XemTV.apk"
        private const val ERROR_LOG_MAX_BYTES = 256 * 1024
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        installCrashLogger()
        prefs = getSharedPreferences("xem_tv", Context.MODE_PRIVATE)
        loadSavedData()
        buildUi()
        initPlayer()
        refreshCategories()
        refreshChannelList()
        // Tự kiểm tra cập nhật khi mở app; chỉ hiện thông báo khi có bản mới hơn.
        checkForUpdate(manual = false)
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#111318"))
        }

        val title = TextView(this).apply {
            text = "📺 Xem TV"
            textSize = 24f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(16), dp(14), dp(16), dp(4))
        }
        root.addView(title)

        nowPlayingText = TextView(this).apply {
            text = "Chọn một kênh bên dưới để xem"
            textSize = 15f
            setTextColor(Color.parseColor("#B8BDC9"))
            setPadding(dp(16), 0, dp(16), dp(10))
        }
        root.addView(nowPlayingText)

        playerView = PlayerView(this).apply {
            setBackgroundColor(Color.BLACK)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(220)
            )
            useController = true
            controllerShowTimeoutMs = 3000
        }
        root.addView(playerView)

        statusText = TextView(this).apply {
            text = ""
            textSize = 13f
            setTextColor(Color.parseColor("#FFB74D"))
            setPadding(dp(16), dp(6), dp(16), 0)
            visibility = View.GONE
        }
        root.addView(statusText)

        controlsLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        root.addView(
            controlsLayout,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
        )

        val actionRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(12), dp(8), dp(12), dp(4))
        }
        actionRow.addView(makeButton("⛶ Toàn màn hình") { toggleFullscreen() })
        actionRow.addView(makeButton("➕ Thêm kênh") { showAddChannelDialog() })
        actionRow.addView(makeButton("📥 Nhập M3U") { showImportM3uDialog() })
        controlsLayout.addView(actionRow)

        val actionRow2 = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(12), dp(2), dp(12), dp(4))
        }
        actionRow2.addView(makeButton("🐞 Xem lỗi") { showErrorLogDialog() })
        actionRow2.addView(makeButton("🔄 Cập nhật") { checkForUpdate(manual = true) })
        controlsLayout.addView(actionRow2)

        searchInput = EditText(this).apply {
            hint = "Tìm kênh…"
            setHintTextColor(Color.parseColor("#8A90A2"))
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#1D2028"))
            setPadding(dp(14), dp(10), dp(14), dp(10))
            addTextChangedListener(object : TextWatcher {
                override fun afterTextChanged(s: Editable?) { refreshChannelList() }
                override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            })
        }
        controlsLayout.addView(
            searchInput,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                .apply { setMargins(dp(12), dp(6), dp(12), dp(6)) }
        )

        categoryRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val categoryScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(categoryRow)
        }
        controlsLayout.addView(categoryScroll)

        channelList = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val scroll = ScrollView(this).apply { addView(channelList) }
        controlsLayout.addView(
            scroll,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
        )

        val hint = TextView(this).apply {
            text = "Kênh Việt Nam mở trang chính thức của nhà đài ↗. Nhấn ⭐ để lưu yêu thích, nhấn giữ kênh tự thêm để xoá."
            textSize = 12f
            setTextColor(Color.parseColor("#8A90A2"))
            setPadding(dp(16), dp(8), dp(16), dp(12))
        }
        controlsLayout.addView(hint)

        setContentView(root)
    }

    private fun makeButton(label: String, onClick: () -> Unit): Button {
        return Button(this).apply {
            text = label
            textSize = 13f
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#262A35"))
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                .apply { setMargins(dp(4), 0, dp(4), 0) }
            setOnClickListener { onClick() }
        }
    }

    private fun initPlayer() {
        player = ExoPlayer.Builder(this).build().also { exo ->
            playerView.player = exo
            exo.addListener(object : Player.Listener {
                override fun onPlayerError(error: PlaybackException) {
                    logError(
                        "Phát kênh",
                        "Kênh: ${currentChannel?.name ?: "(không rõ)"} • URL: ${currentChannel?.url ?: ""} • ${error.errorCodeName}: ${error.message}",
                        error
                    )
                    statusText.text = "Không phát được kênh này. Link có thể đã đổi, bị chặn theo khu vực, hoặc mất mạng. Hãy thử kênh khác, thêm link M3U của bạn, hoặc bấm 🐞 Xem lỗi để xem chi tiết."
                    statusText.visibility = View.VISIBLE
                }
                override fun onPlaybackStateChanged(state: Int) {
                    if (state == Player.STATE_READY) {
                        statusText.visibility = View.GONE
                    } else if (state == Player.STATE_BUFFERING) {
                        statusText.text = "Đang tải kênh…"
                        statusText.visibility = View.VISIBLE
                    }
                }
            })
        }
    }

    private fun allChannels(): List<Channel> = builtInChannels + customChannels

    private fun refreshCategories() {
        val cats = mutableListOf("Tất cả", "Yêu thích")
        allChannels().map { it.category }.distinct().forEach { if (!cats.contains(it)) cats.add(it) }
        categoryRow.removeAllViews()
        for (cat in cats) {
            val chip = Button(this).apply {
                text = cat
                textSize = 13f
                setTextColor(Color.WHITE)
                setBackgroundColor(
                    Color.parseColor(if (cat == selectedCategory) "#E50914" else "#262A35")
                )
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(dp(6), dp(4), dp(2), dp(4)) }
                setOnClickListener {
                    selectedCategory = cat
                    refreshCategories()
                    refreshChannelList()
                }
            }
            categoryRow.addView(chip)
        }
    }

    private fun refreshChannelList() {
        if (!::channelList.isInitialized) return
        val query = if (::searchInput.isInitialized) searchInput.text.toString().trim().lowercase() else ""
        val filtered = allChannels().filter { ch ->
            val inCategory = when (selectedCategory) {
                "Tất cả" -> true
                "Yêu thích" -> favorites.contains(ch.url)
                else -> ch.category == selectedCategory
            }
            inCategory && (query.isEmpty() || ch.name.lowercase().contains(query) || ch.category.lowercase().contains(query))
        }
        channelList.removeAllViews()
        if (filtered.isEmpty()) {
            channelList.addView(TextView(this).apply {
                text = if (selectedCategory == "Yêu thích")
                    "Chưa có kênh yêu thích. Nhấn ⭐ ở một kênh để lưu vào đây."
                else "Không tìm thấy kênh nào."
                setTextColor(Color.parseColor("#B8BDC9"))
                textSize = 15f
                setPadding(dp(16), dp(20), dp(16), dp(20))
            })
            return
        }
        for (ch in filtered) {
            channelList.addView(makeChannelRow(ch))
        }
    }

    private fun makeChannelRow(ch: Channel): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(
                Color.parseColor(if (currentChannel?.url == ch.url) "#2A1A1E" else "#1A1D25")
            )
            setPadding(dp(16), dp(12), dp(8), dp(12))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(dp(12), dp(4), dp(12), dp(4)) }
            setOnClickListener { playChannel(ch) }
            setOnLongClickListener {
                if (ch.custom) {
                    AlertDialog.Builder(this@MainActivity)
                        .setTitle("Xoá kênh")
                        .setMessage("Xoá kênh \"${ch.name}\" khỏi danh sách?")
                        .setPositiveButton("Xoá") { _, _ ->
                            customChannels.removeAll { it.url == ch.url }
                            favorites.remove(ch.url)
                            saveData()
                            refreshCategories()
                            refreshChannelList()
                            Toast.makeText(this@MainActivity, "Đã xoá kênh", Toast.LENGTH_SHORT).show()
                        }
                        .setNegativeButton("Huỷ", null)
                        .show()
                    true
                } else false
            }
        }
        val texts = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        texts.addView(TextView(this).apply {
            text = (if (currentChannel?.url == ch.url) "▶ " else "") + ch.name
            textSize = 17f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
        })
        texts.addView(TextView(this).apply {
            text = ch.category + when {
                ch.web -> " • Mở trang chính thức ↗"
                ch.custom -> " • Kênh của bạn"
                else -> " • Phát trong app"
            }
            textSize = 13f
            setTextColor(Color.parseColor("#8A90A2"))
        })
        row.addView(texts)
        val star = Button(this).apply {
            text = if (favorites.contains(ch.url)) "⭐" else "☆"
            textSize = 18f
            setBackgroundColor(Color.TRANSPARENT)
            setOnClickListener {
                if (favorites.contains(ch.url)) favorites.remove(ch.url) else favorites.add(ch.url)
                saveData()
                refreshChannelList()
            }
        }
        row.addView(star)
        return row
    }

    private fun playChannel(ch: Channel) {
        if (ch.web) {
            // Kênh Việt Nam mở trang xem trực tuyến chính thức của nhà đài.
            player?.pause()
            nowPlayingText.text = "Mở trang chính thức: ${ch.name}"
            try {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(ch.url)))
            } catch (e: Exception) {
                logError("Mở trang nhà đài", "Kênh: ${ch.name} • URL: ${ch.url}", e)
                Toast.makeText(this, "Không mở được trang của nhà đài. Hãy kiểm tra trình duyệt và kết nối mạng.", Toast.LENGTH_LONG).show()
            }
            return
        }
        currentChannel = ch
        nowPlayingText.text = "Đang xem: ${ch.name}"
        statusText.text = "Đang tải kênh…"
        statusText.visibility = View.VISIBLE
        player?.apply {
            setMediaItem(MediaItem.fromUri(ch.url))
            prepare()
            playWhenReady = true
        }
        refreshChannelList()
    }

    private fun toggleFullscreen() {
        isFullscreen = !isFullscreen
        if (isFullscreen) {
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            controlsLayout.visibility = View.GONE
            playerView.layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
            )
            hideSystemBars()
            Toast.makeText(this, "Nhấn nút quay lại để thoát toàn màn hình", Toast.LENGTH_SHORT).show()
        } else {
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            controlsLayout.visibility = View.VISIBLE
            playerView.layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(220)
            )
            showSystemBars()
        }
        playerView.requestLayout()
    }

    private fun hideSystemBars() {
        if (android.os.Build.VERSION.SDK_INT >= 30) {
            window.insetsController?.let {
                it.hide(WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars())
                it.systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        } else {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility =
                View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
        }
    }

    private fun showSystemBars() {
        if (android.os.Build.VERSION.SDK_INT >= 30) {
            window.insetsController?.show(WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars())
        } else {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_VISIBLE
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (isFullscreen) toggleFullscreen() else super.onBackPressed()
    }

    private fun dialogInput(hint: String, inputType: Int = InputType.TYPE_CLASS_TEXT): EditText {
        return EditText(this).apply {
            this.hint = hint
            this.inputType = inputType
            setPadding(dp(16), dp(12), dp(16), dp(12))
        }
    }

    private fun showAddChannelDialog() {
        val layout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val nameInput = dialogInput("Tên kênh (ví dụ: Kênh của tôi)")
        val urlInput = dialogInput("Link stream HLS (.m3u8)", InputType.TYPE_TEXT_VARIATION_URI)
        val catInput = dialogInput("Danh mục (không bắt buộc)")
        layout.addView(nameInput); layout.addView(urlInput); layout.addView(catInput)
        AlertDialog.Builder(this)
            .setTitle("Thêm kênh")
            .setView(layout)
            .setPositiveButton("Thêm") { _, _ ->
                val name = nameInput.text.toString().trim()
                val url = urlInput.text.toString().trim()
                val cat = catInput.text.toString().trim().ifEmpty { "Của tôi" }
                if (name.isEmpty() || !(url.startsWith("http://") || url.startsWith("https://"))) {
                    logError("Thêm kênh", "Tên/link kênh không hợp lệ (tên trống hoặc link không bắt đầu bằng http://, https://): $url")
                    Toast.makeText(this, "Hãy nhập tên kênh và link bắt đầu bằng http:// hoặc https://", Toast.LENGTH_LONG).show()
                } else {
                    val ch = Channel(name, url, cat, custom = true)
                    customChannels.removeAll { it.url == url }
                    customChannels.add(ch)
                    saveData(); refreshCategories(); refreshChannelList()
                    Toast.makeText(this, "Đã thêm kênh \"$name\"", Toast.LENGTH_SHORT).show()
                    playChannel(ch)
                }
            }
            .setNegativeButton("Huỷ", null)
            .show()
    }

    private fun showImportM3uDialog() {
        val urlInput = dialogInput("Link playlist M3U (https://…/playlist.m3u)", InputType.TYPE_TEXT_VARIATION_URI)
        AlertDialog.Builder(this)
            .setTitle("Nhập playlist M3U")
            .setMessage("Dán link file .m3u/.m3u8 chứa danh sách kênh. App sẽ đọc các dòng #EXTINF và thêm kênh vào danh sách của bạn.")
            .setView(urlInput)
            .setPositiveButton("Nhập") { _, _ ->
                val url = urlInput.text.toString().trim()
                if (!(url.startsWith("http://") || url.startsWith("https://"))) {
                    logError("Nhập M3U", "Link playlist không hợp lệ: $url")
                    Toast.makeText(this, "Link playlist chưa hợp lệ", Toast.LENGTH_LONG).show()
                } else {
                    importM3u(url)
                }
            }
            .setNegativeButton("Huỷ", null)
            .show()
    }

    private fun importM3u(playlistUrl: String) {
        statusText.text = "Đang tải playlist…"
        statusText.visibility = View.VISIBLE
        thread {
            try {
                val conn = URL(playlistUrl).openConnection() as HttpURLConnection
                conn.connectTimeout = 15000
                conn.readTimeout = 20000
                conn.setRequestProperty("User-Agent", "XemTV/1.2 Android")
                val text = conn.inputStream.bufferedReader().use { it.readText() }
                val parsed = parseM3u(text)
                runOnUiThread {
                    statusText.visibility = View.GONE
                    if (parsed.isEmpty()) {
                        logError("Nhập M3U", "Playlist không có kênh nào đọc được: $playlistUrl")
                        Toast.makeText(this, "Không tìm thấy kênh nào trong playlist này", Toast.LENGTH_LONG).show()
                    } else {
                        for (ch in parsed) {
                            customChannels.removeAll { it.url == ch.url }
                            customChannels.add(ch)
                        }
                        saveData(); refreshCategories(); refreshChannelList()
                        Toast.makeText(this, "Đã nhập ${parsed.size} kênh từ playlist", Toast.LENGTH_LONG).show()
                    }
                }
            } catch (e: Exception) {
                logError("Nhập M3U", "Không tải được playlist: $playlistUrl", e)
                runOnUiThread {
                    statusText.visibility = View.GONE
                    Toast.makeText(this, "Không tải được playlist. Kiểm tra lại link và kết nối mạng. Chi tiết ở 🐞 Xem lỗi.", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun parseM3u(text: String): List<Channel> {
        val result = mutableListOf<Channel>()
        var pendingName: String? = null
        var pendingCategory = "Của tôi"
        for (raw in text.lines()) {
            val line = raw.trim()
            if (line.startsWith("#EXTINF")) {
                pendingCategory = Regex("""group-title="([^"]*)"""").find(line)?.groupValues?.get(1)
                    ?.ifEmpty { "Của tôi" } ?: "Của tôi"
                pendingName = line.substringAfterLast(",").trim().ifEmpty { "Kênh không tên" }
            } else if (line.isNotEmpty() && !line.startsWith("#")) {
                if (line.startsWith("http://") || line.startsWith("https://")) {
                    result.add(Channel(pendingName ?: "Kênh ${result.size + 1}", line, pendingCategory, custom = true))
                }
                pendingName = null
                pendingCategory = "Của tôi"
            }
        }
        return result
    }

    private fun loadSavedData() {
        favorites = prefs.getStringSet("favorites", emptySet())?.toMutableSet() ?: mutableSetOf()
        customChannels = mutableListOf()
        try {
            val arr = JSONArray(prefs.getString("custom_channels", "[]"))
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                customChannels.add(
                    Channel(o.getString("name"), o.getString("url"), o.optString("category", "Của tôi"), custom = true)
                )
            }
        } catch (e: Exception) {
            logError("Dữ liệu đã lưu", "Không đọc được danh sách kênh tự thêm đã lưu", e)
            customChannels = mutableListOf()
        }
    }

    private fun saveData() {
        val arr = JSONArray()
        for (ch in customChannels) {
            arr.put(JSONObject().apply {
                put("name", ch.name); put("url", ch.url); put("category", ch.category)
            })
        }
        prefs.edit()
            .putStringSet("favorites", favorites)
            .putString("custom_channels", arr.toString())
            .apply()
    }


    // ---------- Ghi lỗi (chỉ lưu trên máy, không gửi đi đâu) ----------

    private fun errorLogFile(): File = File(filesDir, "error_log.txt")

    /** Bỏ query string và thông tin đăng nhập khỏi URL để log không bao giờ chứa mật khẩu/token. */
    private fun sanitizeForLog(text: String): String {
        var out = text
        out = Regex("""(?i)([a-z][a-z0-9+.-]*://)[^/@\s]+@""").replace(out, "\$1")
        out = Regex("""(https?://[^\s?#]+)\?[^\s#]*""").replace(out, "\$1?…")
        out = Regex("""(?i)\b(password|passwd|pwd|token|secret|api[_-]?key|u|p)=[^\s&]*""")
            .replace(out, "\$1=***")
        return out
    }

    @Synchronized
    private fun logError(tag: String, message: String, throwable: Throwable? = null) {
        try {
            val time = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
            val sb = StringBuilder()
            sb.append("[").append(time).append("] [").append(tag).append("] ")
                .append(sanitizeForLog(message)).append("\n")
            if (throwable != null) {
                val sw = StringWriter()
                throwable.printStackTrace(PrintWriter(sw))
                sb.append(sanitizeForLog(sw.toString().trim())).append("\n")
            }
            sb.append("---\n")
            val file = errorLogFile()
            file.appendText(sb.toString())
            // Giới hạn kích thước: giữ lại phần mới nhất khi log quá lớn.
            if (file.length() > ERROR_LOG_MAX_BYTES) {
                val content = file.readText()
                val keepFrom = content.length - ERROR_LOG_MAX_BYTES / 2
                val cut = content.indexOf("\n---\n", keepFrom)
                file.writeText(if (cut >= 0) content.substring(cut + 5) else content.takeLast(ERROR_LOG_MAX_BYTES / 2))
            }
        } catch (e: Exception) {
            // Ghi log không được làm app crash thêm.
        }
    }

    private fun installCrashLogger() {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            logError("Crash", "Luồng ${thread.name} bị lỗi không xử lý được", throwable)
            if (previous != null) previous.uncaughtException(thread, throwable)
            else {
                android.os.Process.killProcess(android.os.Process.myPid())
                kotlin.system.exitProcess(10)
            }
        }
    }

    private fun readErrorLogNewestFirst(): String {
        val file = errorLogFile()
        if (!file.exists()) return ""
        val content = try { file.readText() } catch (e: Exception) { "" }
        if (content.isBlank()) return ""
        return content.split("\n---\n")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .reversed()
            .joinToString("\n---\n")
    }

    private fun showErrorLogDialog() {
        val logText = readErrorLogNewestFirst()
        val textView = TextView(this).apply {
            text = if (logText.isEmpty())
                "Chưa ghi nhận lỗi nào. Khi kênh không phát được, nhập M3U thất bại, kiểm tra cập nhật lỗi hoặc app bị crash, chi tiết sẽ xuất hiện ở đây.\n\nLog chỉ lưu trên điện thoại này, không tự gửi đi đâu; link trong log đã được ẩn phần chứa mật khẩu/token."
            else logText
            textSize = 12f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.parseColor("#E8EAF0"))
            setPadding(dp(16), dp(12), dp(16), dp(12))
            setTextIsSelectable(true)
        }
        val scroll = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#15171E"))
            addView(textView)
        }
        AlertDialog.Builder(this)
            .setTitle("🐞 Lỗi đã ghi (mới nhất trước)")
            .setView(scroll)
            .setPositiveButton("Sao chép") { _, _ ->
                if (logText.isEmpty()) {
                    Toast.makeText(this, "Chưa có lỗi nào để sao chép", Toast.LENGTH_SHORT).show()
                } else {
                    val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("Xem TV - log lỗi", logText))
                    Toast.makeText(this, "Đã sao chép log lỗi. Bạn có thể dán gửi để được hỗ trợ sửa.", Toast.LENGTH_LONG).show()
                }
            }
            .setNeutralButton("Xoá log") { _, _ ->
                try { errorLogFile().delete() } catch (e: Exception) { }
                Toast.makeText(this, "Đã xoá log lỗi", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Đóng", null)
            .show()
    }

    // ---------- Cập nhật từ GitHub Releases ----------

    private fun currentVersionCode(): Long {
        return try {
            val info = packageManager.getPackageInfo(packageName, 0)
            if (Build.VERSION.SDK_INT >= 28) info.longVersionCode
            else {
                @Suppress("DEPRECATION")
                info.versionCode.toLong()
            }
        } catch (e: Exception) {
            logError("Cập nhật", "Không đọc được phiên bản hiện tại của app", e)
            0L
        }
    }

    private fun currentVersionName(): String {
        return try {
            packageManager.getPackageInfo(packageName, 0).versionName ?: "?"
        } catch (e: Exception) {
            "?"
        }
    }

    private fun checkForUpdate(manual: Boolean) {
        if (manual) Toast.makeText(this, "Đang kiểm tra bản mới…", Toast.LENGTH_SHORT).show()
        thread {
            try {
                val conn = URL(UPDATE_GRADLE_URL).openConnection() as HttpURLConnection
                conn.connectTimeout = 12000
                conn.readTimeout = 15000
                conn.setRequestProperty("User-Agent", "XemTV/1.2 Android")
                if (conn.responseCode !in 200..299) {
                    throw IllegalStateException("GitHub trả HTTP ${conn.responseCode}")
                }
                val gradleText = conn.inputStream.bufferedReader().use { it.readText() }
                val remoteCode = Regex("""versionCode\s+(\d+)""").find(gradleText)
                    ?.groupValues?.get(1)?.toLongOrNull()
                    ?: throw IllegalStateException("Không đọc được versionCode trên GitHub")
                val remoteName = Regex("""versionName\s+"([^"]+)"""").find(gradleText)
                    ?.groupValues?.get(1) ?: remoteCode.toString()
                val localCode = currentVersionCode()
                runOnUiThread {
                    if (isFinishing || isDestroyed) return@runOnUiThread
                    if (remoteCode > localCode) {
                        showUpdateAvailableDialog(remoteName, remoteCode)
                    } else if (manual) {
                        Toast.makeText(
                            this,
                            "Bạn đang dùng bản mới nhất (v${currentVersionName()}).",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            } catch (e: Exception) {
                logError("Cập nhật", "Kiểm tra bản mới thất bại: $UPDATE_GRADLE_URL", e)
                if (manual) runOnUiThread {
                    if (!isFinishing && !isDestroyed) {
                        Toast.makeText(
                            this,
                            "Không kiểm tra được bản mới. Kiểm tra mạng rồi thử lại; chi tiết ở 🐞 Xem lỗi.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
        }
    }

    private fun showUpdateAvailableDialog(remoteName: String, remoteCode: Long) {
        AlertDialog.Builder(this)
            .setTitle("🔄 Có bản mới v$remoteName")
            .setMessage(
                "Bạn đang dùng v${currentVersionName()} (bản ${currentVersionCode()}), " +
                    "trên GitHub đã có v$remoteName (bản $remoteCode).\n\n" +
                    "App sẽ tự tải APK mới từ GitHub Releases và mở trình cài đặt của Android. " +
                    "Android vẫn yêu cầu bạn bấm xác nhận cài đặt (không cài ngầm được). " +
                    "Lưu ý: ngay sau khi code mới được đẩy lên, GitHub có thể cần khoảng một phút để build xong APK."
            )
            .setPositiveButton("Tải & cài đặt") { _, _ -> downloadAndInstallUpdate() }
            .setNegativeButton("Để sau", null)
            .show()
    }

    private fun downloadAndInstallUpdate() {
        if (Build.VERSION.SDK_INT >= 26 && !packageManager.canRequestPackageInstalls()) {
            AlertDialog.Builder(this)
                .setTitle("Cho phép cài đặt ứng dụng")
                .setMessage(
                    "Để tự cập nhật, Android cần bạn cho phép Xem TV cài đặt ứng dụng. " +
                        "Bấm \"Mở cài đặt\", bật cho phép cho Xem TV, quay lại app rồi bấm 🔄 Cập nhật lần nữa."
                )
                .setPositiveButton("Mở cài đặt") { _, _ ->
                    try {
                        startActivity(
                            Intent(
                                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                Uri.parse("package:$packageName")
                            )
                        )
                    } catch (e: Exception) {
                        logError("Cập nhật", "Không mở được màn hình cài đặt nguồn không xác định", e)
                        Toast.makeText(this, "Không mở được cài đặt. Hãy vào Cài đặt → Ứng dụng → Xem TV để cấp quyền cài đặt.", Toast.LENGTH_LONG).show()
                    }
                }
                .setNegativeButton("Huỷ", null)
                .show()
            return
        }

        val progressBar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            progress = 0
        }
        val progressText = TextView(this).apply {
            text = "Đang tải bản mới từ GitHub… 0%"
            setPadding(dp(16), dp(12), dp(16), dp(4))
        }
        val progressLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(8))
            addView(progressText)
            addView(progressBar)
        }
        val progressDialog = AlertDialog.Builder(this)
            .setTitle("🔄 Đang cập nhật")
            .setView(progressLayout)
            .setCancelable(false)
            .create()
        progressDialog.show()

        thread {
            try {
                val dir = File(getExternalFilesDir(null), "updates").apply { mkdirs() }
                val apkFile = File(dir, "XemTV.apk")
                val conn = URL(UPDATE_APK_URL).openConnection() as HttpURLConnection
                conn.connectTimeout = 15000
                conn.readTimeout = 30000
                conn.instanceFollowRedirects = true
                conn.setRequestProperty("User-Agent", "XemTV/1.2 Android")
                if (conn.responseCode !in 200..299) {
                    throw IllegalStateException("Tải APK: GitHub trả HTTP ${conn.responseCode}")
                }
                val total = conn.contentLengthLong
                var downloaded = 0L
                var lastPercent = -1
                conn.inputStream.use { input ->
                    FileOutputStream(apkFile).use { output ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            if (total > 0) {
                                val percent = (downloaded * 100 / total).toInt()
                                if (percent != lastPercent) {
                                    lastPercent = percent
                                    runOnUiThread {
                                        progressBar.progress = percent
                                        progressText.text = "Đang tải bản mới từ GitHub… $percent%"
                                    }
                                }
                            }
                        }
                    }
                }
                if (apkFile.length() == 0L) throw IllegalStateException("File APK tải về trống")
                runOnUiThread {
                    progressDialog.dismiss()
                    launchInstaller(apkFile)
                }
            } catch (e: Exception) {
                logError("Cập nhật", "Tải bản mới thất bại: $UPDATE_APK_URL", e)
                runOnUiThread {
                    progressDialog.dismiss()
                    if (!isFinishing && !isDestroyed) {
                        Toast.makeText(
                            this,
                            "Tải bản mới thất bại. Kiểm tra mạng rồi thử lại; chi tiết ở 🐞 Xem lỗi.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
        }
    }

    private fun launchInstaller(apkFile: File) {
        try {
            val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", apkFile)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            Toast.makeText(this, "Đã tải xong. Bấm Cài đặt/Cập nhật để hoàn tất.", Toast.LENGTH_LONG).show()
            startActivity(intent)
        } catch (e: Exception) {
            logError("Cập nhật", "Không mở được trình cài đặt cho file APK đã tải", e)
            Toast.makeText(this, "Không mở được trình cài đặt. Chi tiết ở 🐞 Xem lỗi.", Toast.LENGTH_LONG).show()
        }
    }

    override fun onStop() {
        super.onStop()
        player?.pause()
    }

    override fun onDestroy() {
        player?.release()
        player = null
        super.onDestroy()
    }
}
