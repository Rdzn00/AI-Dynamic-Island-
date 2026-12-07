package com.aiisland.app

import android.app.AlarmManager
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.compose.runtime.mutableStateOf
import java.util.Locale

// kind: 0 = pemasa (kira turun), 1 = jam randik (kira naik).
// acc = ms terkumpul sebelum anchor; anchor = elapsedRealtime bila mula/sambung.
data class ClockState(
    val kind: Int,
    val total: Long,
    val acc: Long,
    val anchor: Long,
    val running: Boolean
) {
    fun elapsed(now: Long = SystemClock.elapsedRealtime()): Long {
        return acc + if (running) now - anchor else 0L
    }

    fun remaining(now: Long = SystemClock.elapsedRealtime()): Long {
        return (total - elapsed(now)).coerceAtLeast(0L)
    }

    // Masa untuk dipaparkan: baki bagi pemasa, masa berlalu bagi jam randik.
    fun shown(now: Long = SystemClock.elapsedRealtime()): Long {
        return if (kind == 0) remaining(now) else elapsed(now)
    }

    // Pecahan kemajuan 0..1 (pemasa: baki, jam randik: pusingan setiap 60 saat).
    fun frac(now: Long = SystemClock.elapsedRealtime()): Float {
        return if (kind == 0) {
            if (total > 0L) remaining(now).toFloat() / total.toFloat() else 0f
        } else {
            (elapsed(now) % 60_000L) / 60_000f
        }
    }
}

fun clockText(ms: Long, up: Boolean = false): String {
    // Pemasa dibundar ke atas supaya 0:00 hanya muncul bila benar-benar tamat.
    val s = if (up) (ms / 1000L) else ((ms + 999L) / 1000L)
    val h = s / 3600L
    val m = (s % 3600L) / 60L
    val sec = s % 60L
    return if (h > 0L) {
        String.format(Locale.US, "%d:%02d:%02d", h, m, sec)
    } else {
        String.format(Locale.US, "%d:%02d", m, sec)
    }
}

object Clock {
    val state = mutableStateOf<ClockState?>(null)
    var onDone: () -> Unit = {}

    private val handler = Handler(Looper.getMainLooper())
    private var alarms: AlarmManager? = null
    private val finish = Runnable { check() }
    private val alarmListener = AlarmManager.OnAlarmListener { check() }

    fun init(c: Context) {
        if (alarms == null) {
            alarms = c.applicationContext.getSystemService(AlarmManager::class.java)
        }
    }

    private fun check() {
        val s = state.value ?: return
        if (s.kind != 0 || !s.running) return
        if (s.remaining() <= 150L) {
            state.value = null
            unschedule()
            onDone()
        } else {
            schedule()
        }
    }

    private fun unschedule() {
        handler.removeCallbacks(finish)
        try {
            alarms?.cancel(alarmListener)
        } catch (e: Exception) {
        }
    }

    private fun schedule() {
        unschedule()
        val s = state.value ?: return
        if (s.kind != 0 || !s.running) return
        val left = s.remaining()
        handler.postDelayed(finish, left + 40L)
        // AlarmManager tetap berjalan walaupun CPU tidur bila skrin mati.
        val a = alarms ?: return
        val at = SystemClock.elapsedRealtime() + left
        try {
            if (Build.VERSION.SDK_INT < 31 || a.canScheduleExactAlarms()) {
                a.setExact(AlarmManager.ELAPSED_REALTIME_WAKEUP, at, "mochi:timer", alarmListener, handler)
            } else {
                a.set(AlarmManager.ELAPSED_REALTIME_WAKEUP, at, "mochi:timer", alarmListener, handler)
            }
        } catch (e: Exception) {
        }
    }

    fun startTimer(ms: Long) {
        state.value = ClockState(0, ms, 0L, SystemClock.elapsedRealtime(), true)
        schedule()
    }

    fun startStopwatch() {
        state.value = ClockState(1, 0L, 0L, SystemClock.elapsedRealtime(), true)
        schedule()
    }

    fun toggle() {
        val s = state.value ?: return
        val now = SystemClock.elapsedRealtime()
        state.value = if (s.running) {
            s.copy(acc = s.elapsed(now), anchor = 0L, running = false)
        } else {
            s.copy(anchor = now, running = true)
        }
        schedule()
    }

    fun addMinute() {
        val s = state.value ?: return
        if (s.kind != 0) return
        state.value = s.copy(total = s.total + 60_000L)
        schedule()
    }

    fun cancel() {
        unschedule()
        state.value = null
    }
}
