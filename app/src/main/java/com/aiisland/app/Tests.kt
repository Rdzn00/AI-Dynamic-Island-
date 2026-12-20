package com.aiisland.app

import android.content.Context
import android.os.Handler
import android.os.Looper

// Butang "Cuba kad" dalam Tetapan: isi Bus dengan data contoh supaya setiap kad boleh dilihat
// tanpa tunggu panggilan, muat turun atau navigasi sebenar. Data contoh berkunci "mochi:test".
object Tests {
    const val KEY = "mochi:test"
    private val handler = Handler(Looper.getMainLooper())
    private var dlPct = 0

    private val dlTick = object : Runnable {
        override fun run() {
            dlPct += 3
            if (dlPct >= 100) {
                Bus.progress.value = sample(100, true)
                handler.postDelayed({
                    val cur = Bus.progress.value
                    if (cur != null && cur.key == KEY) Bus.progress.value = null
                }, 2600L)
            } else {
                Bus.progress.value = sample(dlPct, false)
                handler.postDelayed(this, 180L)
            }
        }
    }

    private fun sample(pct: Int, done: Boolean): Progress {
        val mb = 48.6f * pct / 100f
        return Progress(
            KEY,
            "com.aiisland.app",
            "Mochi",
            "Mochi-APK.zip",
            String.format(java.util.Locale.US, "%.1f / 48.6 MB", mb),
            pct,
            false,
            done,
            null
        )
    }

    fun run(ctx: Context, kind: String) {
        when (kind) {
            "call" -> {
                Bus.call.value = CallInfo(KEY, L.t("test_caller"), null, null, null)
                handler.postDelayed({
                    val c = Bus.call.value
                    if (c != null && c.key == KEY) Bus.call.value = null
                }, 5000L)
            }
            "timer" -> Clock.startTimer(10_000L)
            "note" -> {
                Bus.note.value = Note(
                    System.nanoTime(),
                    KEY,
                    ctx.packageName,
                    "Mochi",
                    L.t("test_caller"),
                    L.t("test_msg"),
                    null,
                    null
                )
            }
            "flash" -> {
                Bus.flash.value = Flash(System.nanoTime(), Mood.MUTE, L.t("ringer_title"), L.t("ringer_silent"), "mute")
            }
            "dl" -> {
                handler.removeCallbacks(dlTick)
                dlPct = 0
                Bus.progress.value = sample(0, false)
                handler.postDelayed(dlTick, 300L)
            }
            "nav" -> {
                Bus.nav.value = Nav(KEY, "com.google.android.apps.maps", "200 m", L.t("test_nav_instr"), "21:24 · 12 min", null, null, null)
                handler.postDelayed({
                    val n = Bus.nav.value
                    if (n != null && n.key == KEY) Bus.nav.value = null
                }, 9000L)
            }
        }
    }
}
