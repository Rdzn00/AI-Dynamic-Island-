package com.aiisland.app

import android.Manifest
import android.accessibilityservice.AccessibilityService
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.RingtoneManager
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import android.view.Display
import android.view.Gravity
import android.view.MotionEvent
import android.view.Surface
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.ComposeView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import java.util.Calendar
import kotlin.math.roundToInt
import kotlin.math.sqrt

private class Owner : LifecycleOwner, SavedStateRegistryOwner {
    private val reg = LifecycleRegistry(this)
    private val ctl = SavedStateRegistryController.create(this)
    override val lifecycle: Lifecycle get() = reg
    override val savedStateRegistry: SavedStateRegistry get() = ctl.savedStateRegistry

    fun start() {
        ctl.performAttach()
        ctl.performRestore(null)
        reg.currentState = Lifecycle.State.RESUMED
    }

    fun stop() {
        reg.currentState = Lifecycle.State.DESTROYED
    }
}

// Ruang di atas kapsul dalam tetingkap (dp) supaya kesan goo tidak terpotong.
const val ISLAND_PAD = 8
// Tinggi tetingkap bila kad terbuka (dp): muat kad terbesar pada skala 130%.
const val BIG_WIN_H = 330

class IslandService : AccessibilityService(), SensorEventListener {
    companion object {
        @Volatile
        var running = false
    }

    private val phone = mutableStateOf(Phone())
    private val owner = Owner()
    private val handler = Handler(Looper.getMainLooper())
    private var view: ComposeView? = null
    private var touch: View? = null
    private var shakeAt = 0L
    private var recognizer: SpeechRecognizer? = null
    private var sensors: SensorManager? = null
    private var audio: AudioManager? = null
    private var listening = false
    private var committed = ""
    private var lastRinger = -1
    private var dm: DisplayManager? = null
    private var wm: WindowManager? = null
    private var shown = false
    private var connected = false

    private val restart = Runnable { beginListen() }

    private val displayCb = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) {}
        override fun onDisplayRemoved(displayId: Int) {}
        override fun onDisplayChanged(displayId: Int) {
            if (displayId == Display.DEFAULT_DISPLAY) readDisplay()
        }
    }

    private val updTick = object : Runnable {
        override fun run() {
            Updater.maybeAuto(this@IslandService)
            handler.postDelayed(this, 30L * 60L * 1000L)
        }
    }

    private val poll = object : Runnable {
        override fun run() {
            applyVisibility()
            handler.postDelayed(this, 700L)
        }
    }

    private val audioCb = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
            refreshAudio(true)
        }

        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
            refreshAudio(false)
        }
    }

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {}
        override fun onBeginningOfSpeech() {}
        override fun onRmsChanged(rmsdB: Float) {
            Bus.level.value = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
        }
        override fun onBufferReceived(buffer: ByteArray?) {}
        override fun onEndOfSpeech() {}
        override fun onEvent(eventType: Int, params: Bundle?) {}

        override fun onError(error: Int) {
            if (!listening) return
            when (error) {
                SpeechRecognizer.ERROR_NO_MATCH,
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> again(300L)
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> again(700L)
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> fail(L.t("need_mic"))
                SpeechRecognizer.ERROR_NETWORK,
                SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> fail(L.t("need_net"))
                else -> fail(L.t("voice_err", error.toString()))
            }
        }

        override fun onResults(results: Bundle?) {
            if (!listening) return
            val t = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
            if (t.isNotEmpty()) committed = joinText(committed, t)
            Bus.voiceText.value = committed
            again(250L)
        }

        override fun onPartialResults(partialResults: Bundle?) {
            if (!listening) return
            val t = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
            if (t.isNotEmpty()) Bus.voiceText.value = joinText(committed, t)
        }
    }

    private val rx = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_SCREEN_OFF -> readDisplay()
                Intent.ACTION_SCREEN_ON -> readDisplay()
                NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED -> refreshDnd(true)
                AudioManager.RINGER_MODE_CHANGED_ACTION -> refreshRinger(true)
                Intent.ACTION_USER_PRESENT -> Bus.faceId.value = System.nanoTime()
                else -> refresh()
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}

    override fun onInterrupt() {}

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        readDisplay()
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        if (connected) return
        connected = true
        Bus.load(this)
        Updater.load(this)
        running = true
        owner.start()
        refresh()
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED)
            addAction(AudioManager.RINGER_MODE_CHANGED_ACTION)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        ContextCompat.registerReceiver(this, rx, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        sensors = getSystemService(SensorManager::class.java)
        val am = getSystemService(AudioManager::class.java)
        audio = am
        am.registerAudioDeviceCallback(audioCb, handler)
        refreshAudio(false)
        refreshDnd(false)
        refreshRinger(false)
        Bus.startVoice = { startVoice() }
        Bus.stopVoice = { stopVoice() }
        Bus.endVoice = { endVoice() }
        Bus.openPanel = { quick ->
            val ok = performGlobalAction(if (quick) GLOBAL_ACTION_QUICK_SETTINGS else GLOBAL_ACTION_NOTIFICATIONS)
            Log.i("Mochi", "openPanel quick=$quick ok=$ok")
        }
        Clock.init(this)
        Clock.onDone = { timerDone() }
        val d = getSystemService(DisplayManager::class.java)
        dm = d
        d.registerDisplayListener(displayCb, handler)
        readDisplay()
        handler.postDelayed(poll, 700L)
        handler.postDelayed(updTick, 20_000L)
    }

    override fun onDestroy() {
        running = false
        stopVoice()
        Bus.startVoice = {}
        Bus.stopVoice = {}
        Bus.endVoice = {}
        Bus.openPanel = {}
        Clock.onDone = {}
        handler.removeCallbacksAndMessages(null)
        try {
            unregisterReceiver(rx)
        } catch (e: Exception) {
        }
        dm?.unregisterDisplayListener(displayCb)
        audio?.unregisterAudioDeviceCallback(audioCb)
        detachIsland()
        connected = false
        owner.stop()
        super.onDestroy()
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    override fun onSensorChanged(event: SensorEvent?) {
        val v = event?.values ?: return
        val x = v[0]
        val y = v[1]
        val z = v[2]
        val now = SystemClock.elapsedRealtime()
        if (sqrt(x * x + y * y + z * z) / 9.81f > 2.4f && now - shakeAt > 3000) {
            shakeAt = now
            phone.value = phone.value.copy(dizzy = true)
            handler.postDelayed({ phone.value = phone.value.copy(dizzy = false) }, 2200)
        }
        val p = phone.value
        val tilt = ((-x / 4.5f).coerceIn(-1f, 1f) * 20).roundToInt() / 20f
        val down = if (p.faceDown) z < -6f else z < -8f
        if (tilt != p.tilt || down != p.faceDown) {
            phone.value = p.copy(tilt = tilt, faceDown = down)
        }
    }

    private fun refreshAudio(announce: Boolean) {
        val am = audio ?: return
        var has = false
        for (d in am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)) {
            val t = d.type
            if (t == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                t == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                t == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                t == AudioDeviceInfo.TYPE_USB_HEADSET ||
                t == AudioDeviceInfo.TYPE_BLE_HEADSET
            ) {
                has = true
            }
        }
        if (has != phone.value.headphones) {
            phone.value = phone.value.copy(headphones = has)
            if (announce && has) {
                Bus.flash.value = Flash(System.nanoTime(), Mood.HEADPHONES, L.t("headphones"), L.t("connected"), "headphones")
            }
        }
    }

    private fun refreshDnd(announce: Boolean) {
        val nm = getSystemService(NotificationManager::class.java)
        val f = nm.currentInterruptionFilter
        val on = f != NotificationManager.INTERRUPTION_FILTER_ALL &&
            f != NotificationManager.INTERRUPTION_FILTER_UNKNOWN
        Bus.dndNow.value = on
        if (on != phone.value.dnd) {
            phone.value = phone.value.copy(dnd = on)
            if (announce) {
                Bus.flash.value = Flash(
                    System.nanoTime(),
                    if (on) Mood.SLEEP else Mood.HAPPY,
                    L.t("dnd"),
                    if (on) L.t("turned_on") else L.t("turned_off"),
                    "moon"
                )
            }
        }
    }

    private fun refreshRinger(announce: Boolean) {
        val am = audio ?: return
        val m = am.ringerMode
        Bus.ringer.value = m
        if (m == lastRinger) return
        val first = lastRinger == -1
        lastRinger = m
        if (announce && !first) {
            val mood = when (m) {
                AudioManager.RINGER_MODE_NORMAL -> Mood.RING
                AudioManager.RINGER_MODE_VIBRATE -> Mood.VIBRATE
                else -> Mood.MUTE
            }
            val sub = when (m) {
                AudioManager.RINGER_MODE_NORMAL -> L.t("ringer_normal")
                AudioManager.RINGER_MODE_VIBRATE -> L.t("ringer_vibrate")
                else -> L.t("ringer_silent")
            }
            val icon = when (m) {
                AudioManager.RINGER_MODE_NORMAL -> "bell"
                AudioManager.RINGER_MODE_VIBRATE -> "vib"
                else -> "mute"
            }
            Bus.flash.value = Flash(System.nanoTime(), mood, L.t("ringer_title"), sub, icon)
        }
    }

    // Pemasa tamat: kad flash, getaran dan bunyi penggera ringkas (5 saat).
    private fun timerDone() {
        Bus.flash.value = Flash(System.nanoTime(), Mood.SURPRISED, L.t("timer"), L.t("timer_done"), "timer")
        try {
            val v: Vibrator? = if (Build.VERSION.SDK_INT >= 31) {
                getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                getSystemService(Vibrator::class.java)
            }
            v?.vibrate(VibrationEffect.createWaveform(longArrayOf(0L, 400L, 200L, 400L, 200L, 700L), -1))
        } catch (e: Exception) {
        }
        try {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val r = RingtoneManager.getRingtone(this, uri)
            if (r != null) {
                r.play()
                handler.postDelayed({
                    try {
                        r.stop()
                    } catch (e: Exception) {
                    }
                }, 5000L)
            }
        } catch (e: Exception) {
        }
    }

    private fun joinText(a: String, b: String): String {
        if (a.isEmpty()) return b
        if (b.isEmpty()) return a
        return "$a $b"
    }

    private fun langTag(): String = when (L.lang.value) {
        "en" -> "en-US"
        "zh" -> "zh-CN"
        else -> "ms-MY"
    }

    private fun again(ms: Long) {
        handler.removeCallbacks(restart)
        handler.postDelayed(restart, ms)
    }

    private fun fail(msg: String) {
        listening = false
        handler.removeCallbacks(restart)
        recognizer?.destroy()
        recognizer = null
        Bus.voiceText.value = msg
        Bus.voice.value = Voice.ERROR
    }

    private fun beginListen() {
        if (!listening) return
        recognizer?.destroy()
        val r = SpeechRecognizer.createSpeechRecognizer(this)
        r.setRecognitionListener(listener)
        val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        i.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, langTag())
        i.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 5000L)
        i.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 4000L)
        r.startListening(i)
        recognizer = r
    }

    private fun startVoice() {
        stopVoice()
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            fail(L.t("need_mic"))
            return
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            fail(L.t("no_recog"))
            return
        }
        committed = ""
        Bus.voiceText.value = ""
        Bus.voice.value = Voice.LISTENING
        listening = true
        beginListen()
    }

    private fun endVoice() {
        listening = false
        Bus.level.value = 0f
        handler.removeCallbacks(restart)
        recognizer?.destroy()
        recognizer = null
    }

    private fun stopVoice() {
        endVoice()
        Bus.voice.value = Voice.IDLE
    }

    private fun refresh() {
        val b = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = b?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = b?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val status = b?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        phone.value = phone.value.copy(
            battery = if (level >= 0 && scale > 0) level * 100 / scale else 80,
            charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL,
            hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        )
    }

    private fun readDisplay() {
        val d = dm?.getDisplay(Display.DEFAULT_DISPLAY) ?: return
        val st = d.state
        Bus.screenOn.value = st == Display.STATE_ON || st == Display.STATE_ON_SUSPEND
        val r = d.rotation
        Bus.landscape.value = r == Surface.ROTATION_90 || r == Surface.ROTATION_270
        applyVisibility()
    }

    private fun wantShow(): Boolean {
        return Bus.islandOn.value && Bus.screenOn.value && !Bus.landscape.value
    }

    private fun applyVisibility() {
        if (!connected) return
        val want = wantShow()
        if (want == shown) return
        if (want) attachIsland() else detachIsland()
    }

    private fun detachIsland() {
        sensors?.unregisterListener(this)
        for (v in listOf(touch, view)) {
            if (v == null) continue
            try {
                wm?.removeView(v)
            } catch (e: Exception) {
            }
        }
        touch = null
        view = null
        shown = false
        Bus.stopVoice()
        Bus.note.value = null
        Bus.replyTo.value = null
        Bus.flash.value = null
        Bus.bigWin.value = false
        Bus.touchBox.value = TouchBox(Bus.pillW.value.toFloat(), Bus.pillH.value.toFloat(), 0f, false)
    }

    // Tetingkap lut sinar yang menerima sentuhan bagi pihak lukisan pulau, lalu menghantarnya
    // ke ComposeView `target` dengan koordinat yang dibetulkan.
    private class TouchView(c: Context, private val target: View) : View(c) {
        private val at = IntArray(2)

        override fun dispatchTouchEvent(e: MotionEvent): Boolean {
            if (e.actionMasked != MotionEvent.ACTION_MOVE) {
                Log.i("Mochi", "sentuh ${MotionEvent.actionToString(e.actionMasked)} y=${e.rawY.toInt()} dt=${e.eventTime - e.downTime} flags=${e.flags}")
            }
            if (e.actionMasked == MotionEvent.ACTION_OUTSIDE) {
                Bus.outside.value += 1
                return true
            }
            target.getLocationOnScreen(at)
            val c = MotionEvent.obtain(e)
            c.offsetLocation(e.rawX - e.x - at[0], e.rawY - e.y - at[1])
            target.dispatchTouchEvent(c)
            c.recycle()
            return true
        }
    }

    // Dua tetingkap: (1) lukisan, tembus sentuhan dan saiznya tetap semasa animasi supaya kapsul
    // tak melompat; (2) TouchView lut sinar sebesar apa yang kelihatan sahaja (Bus.touchBox).
    // Jangan jadikan tetingkap lukisan boleh disentuh: kawasan kosongnya akan menyekat status bar.
    private fun attachIsland() {
        val w = getSystemService(WindowManager::class.java)
        wm = w
        val density = resources.displayMetrics.density
        // Saiz tetap: tetingkap tidak diubah setiap frame, jadi kapsul tak melompat.
        // Ia hanya bertukar besar sebelum kad kembang dan kecil semula selepas kad habis kecut.
        fun compactW(): Int = ((Bus.pillW.value + 88 + 2 * (Bus.pillH.value + 6) + 40) * density).toInt()
        fun compactH(): Int = ((Bus.pillH.value + ISLAND_PAD * 2 + 8) * density).toInt()
        val lp = WindowManager.LayoutParams(
            compactW(),
            compactH(),
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        )
        lp.title = "MochiLukisan"
        lp.gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
        lp.x = (Bus.offX.value * density).toInt()
        lp.y = ((Bus.offY.value - ISLAND_PAD) * density).toInt()
        if (Build.VERSION.SDK_INT >= 30) {
            lp.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        } else if (Build.VERSION.SDK_INT >= 28) {
            lp.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }

        val tp = WindowManager.LayoutParams()
        tp.copyFrom(lp)
        tp.title = "MochiSentuh"
        val tapFlags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
        fun fitTouch(b: TouchBox) {
            tp.width = (b.w * density).roundToInt()
            tp.height = (b.h * density).roundToInt()
            tp.x = ((Bus.offX.value + b.dx) * density).roundToInt()
            tp.y = (Bus.offY.value * density).roundToInt()
            // Sentuhan di luar hanya perlu diketahui bila ada kad untuk ditutup.
            tp.flags = if (b.open) tapFlags or WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH else tapFlags
        }

        Bus.note.value = null
        Bus.replyTo.value = null
        Bus.flash.value = null
        Bus.faceId.value = 0L
        refresh()

        val v = ComposeView(this)
        v.setViewTreeLifecycleOwner(owner)
        v.setViewTreeSavedStateRegistryOwner(owner)
        val t = TouchView(this, v)
        v.setContent {
            val ox by Bus.offX
            val oy by Bus.offY
            val big by Bus.bigWin
            val pw by Bus.pillW
            val ph by Bus.pillH
            val box by Bus.touchBox
            LaunchedEffect(ox, oy, box) {
                fitTouch(box)
                try {
                    w.updateViewLayout(t, tp)
                } catch (e: Exception) {
                }
            }
            LaunchedEffect(ox, oy, big, pw, ph) {
                lp.x = (ox * density).toInt()
                lp.y = ((oy - ISLAND_PAD) * density).toInt()
                lp.width = if (big) WindowManager.LayoutParams.MATCH_PARENT else compactW()
                lp.height = if (big) (BIG_WIN_H * density).toInt() else compactH()
                try {
                    w.updateViewLayout(v, lp)
                } catch (e: Exception) {
                }
            }
            Island(phone.value)
        }
        try {
            w.addView(v, lp)
        } catch (e: Exception) {
            return
        }
        fitTouch(Bus.touchBox.value)
        try {
            w.addView(t, tp)
        } catch (e: Exception) {
            w.removeView(v)
            return
        }
        view = v
        touch = t
        shown = true
        val sm = sensors
        if (sm != null) {
            sm.registerListener(this, sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER), SensorManager.SENSOR_DELAY_UI)
        }
    }
}
