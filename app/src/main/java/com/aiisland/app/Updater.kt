package com.aiisland.app

import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.runtime.mutableStateOf
import androidx.core.content.ContextCompat
import java.net.HttpURLConnection
import java.net.URL
import org.json.JSONObject

// Kemas kini dalam app: baca release terbaru repo GitHub (public), muat turun APK dan buka skrin pasang.
// APK ditandatangan dengan keystore tetap, jadi ia terus dipasang atas versi lama.
object Updater {
    const val REPO = "Rdzn00/AI-Dynamic-Island-"
    const val PAGE = "https://github.com/Rdzn00/AI-Dynamic-Island-"
    private const val APK_MIME = "application/vnd.android.package-archive"
    private const val EVERY = 3L * 60L * 60L * 1000L

    enum class St { IDLE, CHECKING, LATEST, AVAILABLE, ERROR, DOWNLOADING, READY }

    val state = mutableStateOf(St.IDLE)
    val latest = mutableStateOf("")
    val notes = mutableStateOf("")
    val auto = mutableStateOf(true)
    val whatsNew = mutableStateOf(false)

    private val main = Handler(Looper.getMainLooper())
    private var apkUrl = ""
    private var dlId = -1L
    private var readyUri: Uri? = null
    private var listening = false

    fun load(c: Context) {
        auto.value = c.getSharedPreferences("mochi", Context.MODE_PRIVATE).getBoolean("autoUpd", true)
    }

    fun setAuto(c: Context, v: Boolean) {
        auto.value = v
        c.getSharedPreferences("mochi", Context.MODE_PRIVATE).edit().putBoolean("autoUpd", v).apply()
    }

    fun installed(c: Context): String {
        return try {
            c.packageManager.getPackageInfo(c.packageName, 0).versionName ?: "?"
        } catch (e: Exception) {
            "?"
        }
    }

    private fun nums(v: String): List<Int> = Regex("\\d+").findAll(v).map { it.value.toIntOrNull() ?: 0 }.toList()

    fun newer(remote: String, local: String): Boolean {
        val a = nums(remote)
        val b = nums(local)
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }

    // Semakan automatik: dipanggil oleh IslandService. Hanya semak jika sudah 3 jam.
    fun maybeAuto(c: Context) {
        if (!auto.value) return
        val p = c.getSharedPreferences("mochi", Context.MODE_PRIVATE)
        val last = p.getLong("lastChk", 0L)
        if (System.currentTimeMillis() - last < EVERY) return
        check(c, quiet = true)
    }

    fun check(c: Context, quiet: Boolean = false) {
        val app = c.applicationContext
        if (state.value == St.CHECKING || state.value == St.DOWNLOADING) return
        if (!quiet) state.value = St.CHECKING
        Thread {
            var tag = ""
            var body = ""
            var url = ""
            var ok = false
            try {
                val conn = URL("https://api.github.com/repos/$REPO/releases/latest").openConnection() as HttpURLConnection
                conn.setRequestProperty("Accept", "application/vnd.github+json")
                conn.setRequestProperty("User-Agent", "Mochi-Island-App")
                conn.connectTimeout = 10_000
                conn.readTimeout = 10_000
                if (conn.responseCode == 200) {
                    val j = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
                    tag = j.optString("tag_name")
                    body = j.optString("body")
                    val assets = j.optJSONArray("assets")
                    if (assets != null) {
                        for (i in 0 until assets.length()) {
                            val a = assets.getJSONObject(i)
                            if (a.optString("name").endsWith(".apk", ignoreCase = true)) {
                                url = a.optString("browser_download_url")
                                break
                            }
                        }
                    }
                    ok = tag.isNotEmpty()
                }
                conn.disconnect()
            } catch (e: Exception) {
                ok = false
            }
            main.post {
                app.getSharedPreferences("mochi", Context.MODE_PRIVATE).edit()
                    .putLong("lastChk", System.currentTimeMillis()).apply()
                if (!ok) {
                    if (!quiet) state.value = St.ERROR
                    return@post
                }
                val ver = tag.trimStart('v', 'V')
                latest.value = ver
                notes.value = body
                apkUrl = url
                val isNew = newer(ver, installed(app)) && url.isNotEmpty()
                if (isNew) {
                    val was = state.value == St.AVAILABLE
                    state.value = St.AVAILABLE
                    val p = app.getSharedPreferences("mochi", Context.MODE_PRIVATE)
                    if (!was && p.getString("toldVer", "") != ver) {
                        p.edit().putString("toldVer", ver).apply()
                        Bus.flash.value = Flash(System.nanoTime(), Mood.PARTY, L.t("upd_title"), "v$ver", "down")
                    }
                } else if (!quiet || state.value == St.CHECKING) {
                    state.value = St.LATEST
                }
            }
        }.start()
    }

    fun download(c: Context) {
        val app = c.applicationContext
        val uri = readyUri
        if (state.value == St.READY && uri != null) {
            install(app, uri)
            return
        }
        if (apkUrl.isEmpty()) return
        if (Build.VERSION.SDK_INT >= 26 && !app.packageManager.canRequestPackageInstalls()) {
            try {
                app.startActivity(
                    Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + app.packageName))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            } catch (e: Exception) {
            }
            return
        }
        try {
            val dm = app.getSystemService(DownloadManager::class.java)
            val req = DownloadManager.Request(Uri.parse(apkUrl))
                .setTitle("Mochi Dynamic Island v" + latest.value)
                .setMimeType(APK_MIME)
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setDestinationInExternalFilesDir(app, Environment.DIRECTORY_DOWNLOADS, "Mochi-" + latest.value + ".apk")
            dlId = dm.enqueue(req)
            state.value = St.DOWNLOADING
            listen(app)
        } catch (e: Exception) {
            state.value = St.ERROR
        }
    }

    private fun listen(app: Context) {
        if (listening) return
        listening = true
        val rx = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                val id = intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L)
                if (id != dlId) return
                val dm = app.getSystemService(DownloadManager::class.java)
                val u = try {
                    dm.getUriForDownloadedFile(id)
                } catch (e: Exception) {
                    null
                }
                if (u == null) {
                    state.value = St.ERROR
                } else {
                    readyUri = u
                    state.value = St.READY
                    install(app, u)
                }
            }
        }
        ContextCompat.registerReceiver(
            app,
            rx,
            IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE),
            ContextCompat.RECEIVER_EXPORTED
        )
    }

    private fun install(app: Context, uri: Uri) {
        try {
            app.startActivity(
                Intent(Intent.ACTION_VIEW)
                    .setDataAndType(uri, APK_MIME)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            )
        } catch (e: Exception) {
        }
    }

    fun openPage(c: Context) {
        try {
            c.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(PAGE)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: Exception) {
        }
    }
}
