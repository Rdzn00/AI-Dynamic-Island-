package com.aiisland.app

import android.app.ActivityOptions
import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import androidx.compose.runtime.mutableStateOf

data class Note(
    val id: Long,
    val key: String,
    val pkg: String,
    val app: String,
    val title: String,
    val text: String,
    val reply: Notification.Action?,
    val content: PendingIntent?
)

data class CallInfo(
    val key: String,
    val name: String,
    val answer: PendingIntent?,
    val decline: PendingIntent?,
    val open: PendingIntent?
)

data class Media(
    val app: String,
    val title: String,
    val artist: String,
    val playing: Boolean,
    val art: Bitmap?,
    val accent: Int,
    val position: Long,
    val duration: Long,
    val posTime: Long,
    val speed: Float
)

data class Flash(val id: Long, val mood: Mood, val title: String, val sub: String, val icon: String = "")

// Panggilan yang sedang berjalan (selepas diangkat). start = masa jam dinding (ms).
data class LiveCall(
    val key: String,
    val name: String,
    val start: Long,
    val hangup: PendingIntent?,
    val open: PendingIntent?
)

// Notifikasi dengan bar progress (muat turun / upload / pasang).
data class Progress(
    val key: String,
    val pkg: String,
    val app: String,
    val title: String,
    val text: String,
    val pct: Int,
    val indeterminate: Boolean,
    val done: Boolean,
    val open: PendingIntent?
)

// Navigasi (Google Maps / Waze): jarak, arahan, masa tiba, gambar anak panah.
data class Nav(
    val key: String,
    val pkg: String,
    val dist: String,
    val instr: String,
    val eta: String,
    val arrow: Bitmap?,
    val open: PendingIntent?,
    val end: PendingIntent?
)

// Kawasan yang menerima sentuhan, dalam dp. dx = jarak pusat kotak dari pusat kapsul.
data class TouchBox(val w: Float, val h: Float, val dx: Float, val open: Boolean)

enum class Voice { IDLE, LISTENING, RESULT, SENT, ERROR }

object Bus {
    val note = mutableStateOf<Note?>(null)
    val replyTo = mutableStateOf<Note?>(null)
    val flash = mutableStateOf<Flash?>(null)
    val call = mutableStateOf<CallInfo?>(null)
    val liveCall = mutableStateOf<LiveCall?>(null)
    val progress = mutableStateOf<Progress?>(null)
    val nav = mutableStateOf<Nav?>(null)

    // Aktiviti hidup yang dimatikan pengguna: call, clock, music, charge, dl, nav.
    val liveOff = mutableStateOf<Set<String>>(emptySet())
    fun liveOn(k: String): Boolean = k !in liveOff.value
    val faceId = mutableStateOf(0L)
    val textActive = mutableStateOf(false)
    val voice = mutableStateOf(Voice.IDLE)
    val voiceText = mutableStateOf("")
    var startVoice: () -> Unit = {}
    var stopVoice: () -> Unit = {}
    var endVoice: () -> Unit = {}
    var dismissNote: (Note) -> Unit = {}
    var sendReply: (Note, String) -> Boolean = { _, _ -> false }

    val media = mutableStateOf<Media?>(null)
    var mediaPrev: () -> Unit = {}
    var mediaToggle: () -> Unit = {}
    var mediaNext: () -> Unit = {}

    val screenOn = mutableStateOf(true)
    val landscape = mutableStateOf(false)

    val blockOn = mutableStateOf(true)
    val blocked = mutableStateOf<Set<String>>(emptySet())
    val pillW = mutableStateOf(132)
    val pillH = mutableStateOf(38)
    val bounce = mutableStateOf(1)
    val cardScale = mutableStateOf(100)
    val haptic = mutableStateOf(1)
    val glow = mutableStateOf(true)
    // Mod Jangan Ganggu: 0 = abaikan DND, 1 = ikut pengecualian sistem, 2 = sorok semua (lalai).
    val dndMode = mutableStateOf(2)
    // DND sedang hidup (dikesan oleh IslandService), untuk dipapar dalam Tetapan.
    val dndNow = mutableStateOf(false)
    val ringer = mutableStateOf(2)
    val level = mutableStateOf(0f)
    val torch = mutableStateOf(false)
    val preview = mutableStateOf(0L)

    // true = tetingkap besar (kad terbuka), false = tetingkap kapsul. Saiz tetap semasa animasi.
    val bigWin = mutableStateOf(false)

    // Hanya kotak ini menerima sentuhan: kapsul (+ buih) bila tertutup, kad bila terbuka.
    // Di luar kotak, sentuhan terus sampai ke status bar atau app di bawah.
    val touchBox = mutableStateOf(TouchBox(132f, 38f, 0f, false))

    // Bertambah setiap kali skrin disentuh di luar kad yang terbuka.
    val outside = mutableStateOf(0)

    // Buka panel telefon: false = notifikasi, true = Quick Settings.
    var openPanel: (Boolean) -> Unit = {}
    val islandOn = mutableStateOf(true)
    val offX = mutableStateOf(0)
    val offY = mutableStateOf(8)

    fun load(c: Context) {
        val p = c.getSharedPreferences("mochi", Context.MODE_PRIVATE)
        islandOn.value = p.getBoolean("on", true)
        offX.value = p.getInt("x", 0)
        offY.value = p.getInt("y", 8)
        pillW.value = p.getInt("pw", 132)
        pillH.value = p.getInt("ph", 38)
        bounce.value = p.getInt("bounce", 1)
        cardScale.value = p.getInt("cardScale", 100)
        haptic.value = p.getInt("haptic", 1)
        glow.value = p.getBoolean("glow", true)
        dndMode.value = p.getInt("dndMode", if (p.getBoolean("dndRespect", true)) 2 else 0)
        liveOff.value = (p.getStringSet("liveOff", emptySet()) ?: emptySet()).toSet()
        blockOn.value = p.getBoolean("block", true)
        blocked.value = (p.getStringSet("blocked", emptySet()) ?: emptySet()).toSet()
        L.lang.value = p.getString("lang", "ms") ?: "ms"
    }

    fun save(c: Context) {
        c.getSharedPreferences("mochi", Context.MODE_PRIVATE).edit()
            .putBoolean("on", islandOn.value)
            .putInt("x", offX.value)
            .putInt("y", offY.value)
            .putInt("pw", pillW.value)
            .putInt("ph", pillH.value)
            .putInt("bounce", bounce.value)
            .putInt("cardScale", cardScale.value)
            .putInt("haptic", haptic.value)
            .putBoolean("glow", glow.value)
            .putInt("dndMode", dndMode.value)
            .putStringSet("liveOff", liveOff.value)
            .putBoolean("block", blockOn.value)
            .putStringSet("blocked", blocked.value)
            .putString("lang", L.lang.value)
            .apply()
    }
}

fun firePending(ctx: Context, pi: PendingIntent?) {
    if (pi == null) return
    try {
        if (Build.VERSION.SDK_INT >= 34) {
            val o = ActivityOptions.makeBasic()
            o.setPendingIntentBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED)
            pi.send(ctx, 0, null, null, null, null, o.toBundle())
        } else {
            pi.send()
        }
    } catch (e: Exception) {
    }
}
