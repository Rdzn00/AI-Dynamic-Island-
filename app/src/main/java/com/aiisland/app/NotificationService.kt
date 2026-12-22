package com.aiisland.app

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.RemoteInput
import android.content.ComponentName
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.graphics.drawable.toBitmap

class NotificationService : NotificationListenerService() {
    private var ctrl: MediaController? = null
    private var manager: MediaSessionManager? = null
    private var lastArt: Bitmap? = null
    private var lastAccent = 0xFF7CF0C8.toInt()

    private val answerWords = listOf("answer", "accept", "angkat", "jawab", "terima", "接听")
    private val declineWords = listOf("decline", "reject", "tolak", "dismiss", "拒绝", "拒接")
    private val handler = Handler(Looper.getMainLooper())
    private val navPkgs = setOf("com.google.android.apps.maps", "com.waze", "com.google.android.apps.mapslite")
    private val endWords = listOf("exit", "end", "stop", "tamat", "keluar", "henti", "退出", "结束")
    private val distRx = Regex("""^\s*\d+([.,]\d+)?\s*(m|km|ft|mi|yd|meter|米|公里)\b.*""", RegexOption.IGNORE_CASE)
    private val hangWords = listOf("hang up", "hangup", "end call", "tamat", "letak", "putus", "挂断", "结束")

    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { list ->
        pick(list)
    }

    private val callback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) {
            publish()
        }

        override fun onMetadataChanged(metadata: MediaMetadata?) {
            publish()
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        val m = getSystemService(MediaSessionManager::class.java)
        manager = m
        val me = ComponentName(this, NotificationService::class.java)
        try {
            m.addOnActiveSessionsChangedListener(sessionsListener, me)
            pick(m.getActiveSessions(me))
        } catch (e: SecurityException) {
        }
        Bus.mediaPrev = { ctrl?.transportControls?.skipToPrevious() }
        Bus.mediaNext = { ctrl?.transportControls?.skipToNext() }
        Bus.mediaToggle = {
            val c = ctrl
            if (c != null) {
                if (c.playbackState?.state == PlaybackState.STATE_PLAYING) {
                    c.transportControls.pause()
                } else {
                    c.transportControls.play()
                }
            }
        }
        Bus.dismissNote = { n -> cancelNotification(n.key) }
        Bus.sendReply = { n, t -> sendReplyTo(n, t) }
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        try {
            manager?.removeOnActiveSessionsChangedListener(sessionsListener)
        } catch (e: Exception) {
        }
        ctrl?.unregisterCallback(callback)
        ctrl = null
        Bus.media.value = null
        Bus.call.value = null
        Bus.liveCall.value = null
        Bus.progress.value = null
        Bus.nav.value = null
        Bus.dismissNote = {}
        Bus.sendReply = { _, _ -> false }
    }

    private fun pick(list: List<MediaController>?) {
        val best = list?.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
            ?: list?.firstOrNull()
        ctrl?.unregisterCallback(callback)
        ctrl = best
        best?.registerCallback(callback)
        publish()
    }

    private fun label(pkg: String): String {
        return try {
            packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString()
        } catch (e: Exception) {
            pkg
        }
    }

    private fun accentOf(bmp: Bitmap?): Int {
        val mint = 0xFF7CF0C8.toInt()
        if (bmp == null) return mint
        if (bmp === lastArt) return lastAccent
        var c = mint
        try {
            val px = Bitmap.createScaledBitmap(bmp, 1, 1, true).getPixel(0, 0)
            val hsv = FloatArray(3)
            android.graphics.Color.colorToHSV(px, hsv)
            hsv[1] = maxOf(hsv[1], 0.35f)
            hsv[2] = maxOf(hsv[2], 0.85f)
            c = android.graphics.Color.HSVToColor(hsv)
        } catch (e: Exception) {
        }
        lastArt = bmp
        lastAccent = c
        return c
    }

    private fun publish() {
        val c = ctrl
        if (c == null) {
            Bus.media.value = null
            return
        }
        val md = c.metadata
        val title = md?.getString(MediaMetadata.METADATA_KEY_TITLE).orEmpty()
        val artist = (md?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: md?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)).orEmpty()
        val ps = c.playbackState
        if (ps == null || title.isBlank()) {
            Bus.media.value = null
            return
        }
        val st = ps.state
        if (st == PlaybackState.STATE_NONE || st == PlaybackState.STATE_STOPPED) {
            Bus.media.value = null
            return
        }
        val playing = st == PlaybackState.STATE_PLAYING || st == PlaybackState.STATE_BUFFERING
        val art = md?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: md?.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: md?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
        val dur = md?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L
        Bus.media.value = Media(
            label(c.packageName),
            title,
            artist,
            playing,
            art,
            accentOf(art),
            ps.position,
            dur,
            ps.lastPositionUpdateTime,
            ps.playbackSpeed
        )
    }

    private fun sendReplyTo(note: Note, text: String): Boolean {
        val a = note.reply ?: return false
        val inputs = a.remoteInputs ?: return false
        return try {
            val intent = Intent()
            val bundle = Bundle()
            for (ri in inputs) {
                bundle.putCharSequence(ri.resultKey, text)
            }
            RemoteInput.addResultsToIntent(inputs, intent, bundle)
            a.actionIntent.send(this, 0, intent)
            true
        } catch (e: Exception) {
            false
        }
    }

    @Suppress("DEPRECATION")
    private fun pendingOf(extras: Bundle, key: String): PendingIntent? = extras.getParcelable<PendingIntent>(key)

    private fun handleCall(s: StatusBarNotification, n: Notification, extras: Bundle) {
        var answer: PendingIntent? = null
        var decline: PendingIntent? = null
        var hangup: PendingIntent? = null
        var type = 0
        if (Build.VERSION.SDK_INT >= 31) {
            type = extras.getInt(Notification.EXTRA_CALL_TYPE, 0)
            answer = pendingOf(extras, Notification.EXTRA_ANSWER_INTENT)
            decline = pendingOf(extras, Notification.EXTRA_DECLINE_INTENT)
            hangup = pendingOf(extras, Notification.EXTRA_HANG_UP_INTENT)
        }
        val acts = n.actions
        if (acts != null) {
            for (a in acts) {
                val t = a.title?.toString()?.lowercase().orEmpty()
                if (answer == null && answerWords.any { t.contains(it) }) answer = a.actionIntent
                if (decline == null && declineWords.any { t.contains(it) }) decline = a.actionIntent
                if (hangup == null && hangWords.any { t.contains(it) }) hangup = a.actionIntent
            }
        }
        val name = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val incoming = type == 1 || answer != null
        if (incoming) {
            if (!dndBlocks(s, call = true)) Bus.call.value = CallInfo(s.key, name, answer, decline, n.contentIntent)
            return
        }
        val cur = Bus.call.value
        if (cur != null && cur.key == s.key) Bus.call.value = null
        // Panggilan sedang berjalan: jadi aktiviti hidup (pemasa hijau dalam kapsul).
        val ongoing = type == 2 || (type == 0 && s.isOngoing)
        if (ongoing) {
            val old = Bus.liveCall.value
            val chrono = extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER, false)
            val start = when {
                chrono && n.`when` > 0L -> n.`when`
                old != null && old.key == s.key -> old.start
                else -> System.currentTimeMillis()
            }
            Bus.liveCall.value = LiveCall(s.key, name, start, hangup ?: decline, n.contentIntent)
        } else {
            val lc = Bus.liveCall.value
            if (lc != null && lc.key == s.key) Bus.liveCall.value = null
        }
    }

    // Jangan Ganggu: guna keputusan sistem sendiri (Ranking.matchesInterruptionFilter), jadi
    // pengecualian yang pengguna tetapkan dalam DND (kenalan berbintang, panggilan berulang,
    // app tertentu) tetap dihormati. Notifikasi yang disekat DND tidak dipapar di island.
    // Sesetengah telefon (cth ColorOS/OxygenOS) melaporkan DND berbeza kepada listener, jadi semak
    // kedua-dua sumber: NotificationManager dan listener sendiri.
    private fun dndOn(): Boolean {
        fun on(x: Int): Boolean = x != NotificationManager.INTERRUPTION_FILTER_ALL &&
            x != NotificationManager.INTERRUPTION_FILTER_UNKNOWN
        val a = try {
            getSystemService(NotificationManager::class.java).currentInterruptionFilter
        } catch (e: Exception) {
            NotificationManager.INTERRUPTION_FILTER_UNKNOWN
        }
        val b = try {
            currentInterruptionFilter
        } catch (e: Exception) {
            INTERRUPTION_FILTER_UNKNOWN
        }
        return on(a) || on(b) || Bus.dndNow.value
    }

    // Bit "jangan pop up" dalam Ranking.suppressedVisualEffects (Policy.SUPPRESSED_EFFECT_*).
    @Suppress("DEPRECATION")
    private fun peekBits(): Int {
        return if (Build.VERSION.SDK_INT >= 28) {
            NotificationManager.Policy.SUPPRESSED_EFFECT_PEEK or NotificationManager.Policy.SUPPRESSED_EFFECT_SCREEN_ON
        } else {
            NotificationManager.Policy.SUPPRESSED_EFFECT_SCREEN_ON
        }
    }

    // call = true untuk panggilan masuk: dibenarkan jika sistem benarkan telefon berdering.
    // Mod 2 (sorok semua): tiada notifikasi biasa langsung semasa DND.
    // Mod 1 (ikut pengecualian): hanya yang sistem benarkan DAN sistem sendiri akan pop up.
    private fun dndBlocks(s: StatusBarNotification, call: Boolean = false): Boolean {
        val mode = Bus.dndMode.value
        if (mode == 0 || !dndOn()) return false
        val r = Ranking()
        val known = try {
            currentRanking.getRanking(s.key, r)
        } catch (e: Exception) {
            false
        }
        if (!known || !r.matchesInterruptionFilter()) return true
        if (call) return false
        if (mode == 2) return true
        return (r.suppressedVisualEffects and peekBits()) != 0
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        val s = sbn ?: return
        val c = Bus.call.value
        if (c != null && c.key == s.key) Bus.call.value = null
        val lc = Bus.liveCall.value
        if (lc != null && lc.key == s.key) Bus.liveCall.value = null
        val nv = Bus.nav.value
        if (nv != null && nv.key == s.key) Bus.nav.value = null
        val pr = Bus.progress.value
        if (pr != null && pr.key == s.key && !pr.done) finishProgress(pr)
    }

    // Progress tamat: tunjuk "Siap" sekejap, kemudian buang dari kapsul.
    private fun finishProgress(p: Progress) {
        Bus.progress.value = p.copy(pct = 100, indeterminate = false, done = true)
        handler.postDelayed({
            val cur = Bus.progress.value
            if (cur != null && cur.key == p.key && cur.done) Bus.progress.value = null
        }, 2600L)
    }

    private fun handleNav(s: StatusBarNotification, n: Notification, extras: Bundle) {
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty().trim()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty().trim()
        val sub = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString().orEmpty().trim()
        var dist = ""
        var instr = title
        if (distRx.matches(title)) {
            dist = title
            instr = text
        } else if (distRx.matches(text)) {
            dist = text
        }
        // Jarak kadang-kadang bercampur dengan arahan ("200 m · Belok kanan"): ambil bahagian pertama.
        if (dist.contains("·")) {
            val parts = dist.split("·")
            dist = parts[0].trim()
            if (instr.isEmpty()) instr = parts.drop(1).joinToString("·").trim()
        }
        val eta = if (sub.isNotEmpty()) sub else if (instr != text && dist != text) text else ""
        val arrow = try {
            n.getLargeIcon()?.loadDrawable(this)?.toBitmap(96, 96)
        } catch (e: Exception) {
            null
        }
        var end: PendingIntent? = null
        val acts = n.actions
        if (acts != null) {
            for (a in acts) {
                val t = a.title?.toString()?.lowercase().orEmpty()
                if (end == null && endWords.any { t.contains(it) }) end = a.actionIntent
            }
        }
        Bus.nav.value = Nav(s.key, s.packageName, dist, instr, eta, arrow, n.contentIntent, end)
    }

    // Kembalikan true jika notifikasi ini ialah progress (dan sudah diurus).
    private fun handleProgress(s: StatusBarNotification, n: Notification, extras: Bundle): Boolean {
        val max = extras.getInt(Notification.EXTRA_PROGRESS_MAX, 0)
        val indet = extras.getBoolean(Notification.EXTRA_PROGRESS_INDETERMINATE, false)
        if (max <= 0 && !indet) {
            val cur = Bus.progress.value
            if (cur != null && cur.key == s.key && !cur.done) finishProgress(cur)
            return false
        }
        val prog = extras.getInt(Notification.EXTRA_PROGRESS, 0)
        val pct = if (max > 0) (prog * 100L / max).toInt().coerceIn(0, 100) else 0
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        val p = Progress(s.key, s.packageName, label(s.packageName), title, text, pct, indet && max <= 0, false, n.contentIntent)
        if (!indet && max > 0 && prog >= max) {
            finishProgress(p)
        } else {
            Bus.progress.value = p
        }
        return true
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val s = sbn ?: return
        val n = s.notification ?: return
        if (s.packageName == packageName) return
        val extras = n.extras ?: return
        if (n.category == Notification.CATEGORY_CALL) {
            handleCall(s, n, extras)
            return
        }
        if (Bus.blockOn.value && s.packageName in Bus.blocked.value) return
        if (n.category == Notification.CATEGORY_NAVIGATION || (s.packageName in navPkgs && s.isOngoing)) {
            handleNav(s, n, extras)
            return
        }
        if (n.category != Notification.CATEGORY_TRANSPORT && !extras.containsKey(Notification.EXTRA_MEDIA_SESSION)) {
            if (handleProgress(s, n, extras)) return
        }
        if (s.isOngoing) return
        if ((n.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return
        if (n.category == Notification.CATEGORY_TRANSPORT) return
        if (extras.containsKey(Notification.EXTRA_MEDIA_SESSION)) return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val body = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
            ?: extras.getCharSequence(Notification.EXTRA_TEXT)
        val text = body?.toString().orEmpty()
        if (title.isBlank() && text.isBlank()) return
        val reply = n.actions?.firstOrNull { a ->
            val ri = a.remoteInputs
            ri != null && ri.isNotEmpty()
        }
        if (dndBlocks(s)) return
        Bus.note.value = Note(
            System.nanoTime(),
            s.key,
            s.packageName,
            label(s.packageName),
            title,
            text,
            reply,
            n.contentIntent
        )
    }
}
