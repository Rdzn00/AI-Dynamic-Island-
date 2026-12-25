package com.aiisland.app

import android.content.Intent
import android.os.SystemClock
import android.text.format.DateFormat
import android.view.HapticFeedbackConstants
import android.view.View
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.snap
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class Mode { SMALL, INFO, NOTE, VOICE, MUSIC, CHARGE, FLASH, CALL, FACE, CLOCK, PICK, LIVECALL, PROGRESS, NAV }

// Aktiviti hidup yang duduk dalam kapsul (macam Live Activities iOS).
private enum class Live { CALL, NAV, CLOCK, PROGRESS, MUSIC, CHARGE }

private val Soft = Color(0xFF9AA3B2)
private val Sub = Color(0xFF8E8E93)
private val Mint = Color(0xFF7CF0C8)
private val Green = Color(0xFF30D158)
private val Red = Color(0xFFFF453A)
private val Orange = Color(0xFFFF9F0A)
private val Sky = Color(0xFF64D2FF)
private val Violet = Color(0xFFBF5AF2)
private val Btn = Color(0xFF2C2C2E)
private val Tnum = TextStyle(fontFeatureSettings = "tnum")

// Gaya bounce: 0 = lembut, 1 = kenyal, 2 = jelly
// 1 = spring ala iOS: respon ~0.42 s, redaman 0.82 (satu lantunan halus, terus diam).
private fun bounceDamping(style: Int): Float = when (style) {
    0 -> 1f
    2 -> 0.55f
    else -> 0.82f
}

private fun bounceStiffness(style: Int): Float = when (style) {
    0 -> 200f
    2 -> 260f
    else -> 224f
}

private data class BodyKey(val mode: Mode, val sub: Any?)

// Kesan cecair (goo) untuk buih kedua: kabur + ambang alfa. Android 12+ sahaja.
@RequiresApi(31)
private fun gooEffect(dens: Float): RenderEffect {
    val blur = android.graphics.RenderEffect.createBlurEffect(6f * dens, 6f * dens, Shader.TileMode.DECAL)
    val cm = android.graphics.ColorMatrix(
        floatArrayOf(
            1f, 0f, 0f, 0f, 0f,
            0f, 1f, 0f, 0f, 0f,
            0f, 0f, 1f, 0f, 0f,
            0f, 0f, 0f, 24f, -2304f
        )
    )
    return android.graphics.RenderEffect
        .createColorFilterEffect(android.graphics.ColorMatrixColorFilter(cm), blur)
        .asComposeRenderEffect()
}

// Getaran sentuhan: 0 = mati, 1 = lembut, 2 = sederhana
private fun buzz(view: View, level: Int, firm: Boolean) {
    if (level <= 0) return
    val kind = if (firm) {
        if (level >= 2) HapticFeedbackConstants.LONG_PRESS else HapticFeedbackConstants.CONTEXT_CLICK
    } else {
        if (level >= 2) HapticFeedbackConstants.CONTEXT_CLICK else HapticFeedbackConstants.CLOCK_TICK
    }
    view.performHapticFeedback(kind)
}

private fun flashColor(m: Mood): Color = when (m) {
    Mood.MUTE -> Red
    Mood.VIBRATE -> Orange
    Mood.RING -> Green
    Mood.HEADPHONES -> Sky
    Mood.SLEEP -> Violet
    Mood.SLEEPY -> Red
    Mood.SURPRISED -> Orange
    else -> Mint
}

// Jam kecil: recompose pemanggil setiap `period` ms.
@Composable
private fun rememberTick(period: Long): Long {
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(period) {
        while (true) {
            now = System.currentTimeMillis()
            delay(period)
        }
    }
    return now
}

@Composable
fun Island(phone: Phone) {
    var open by remember { mutableStateOf(false) }
    var activity by remember { mutableStateOf(0) }
    var micro by remember { mutableStateOf<Mood?>(null) }
    var react by remember { mutableStateOf<Mood?>(null) }
    var reactKey by remember { mutableStateOf(0) }
    var chargeShow by remember { mutableStateOf(false) }
    var faceShow by remember { mutableStateOf(false) }
    var forceInfo by remember { mutableStateOf(false) }
    var wasCall by remember { mutableStateOf(false) }
    var seen by remember { mutableStateOf(false) }
    var mseen by remember { mutableStateOf(false) }
    var focus by remember { mutableStateOf<Live?>(null) }
    var picking by remember { mutableStateOf(false) }
    var swap by remember { mutableStateOf(false) }
    var lastBat by remember { mutableStateOf(-1) }
    val view = LocalView.current
    val ctx = LocalContext.current
    val screenW = LocalConfiguration.current.screenWidthDp.toFloat()
    val scope = rememberCoroutineScope()
    val dragX = remember { Animatable(0f) }
    val dragY = remember { Animatable(0f) }
    // Leretan atas kapsul tertutup: x, y, 1 = cukup jauh untuk buka panel, 1 = bermula di separuh kanan.
    // Panel dibuka bila jari diangkat. Pada Android 14 sistem mengambil alih tarikan ini sendiri (kita
    // terima CANCEL), jadi jangan buka semasa jari masih meleret: ia berebut dengan sistem.
    val swipe = remember { floatArrayOf(0f, 0f, 0f, 0f) }
    // Kad dibuka oleh jari pengguna (bukan kembang sendiri): sentuhan di luar akan menutupnya.
    var byHand by remember { mutableStateOf(false) }
    val note by Bus.note
    val replyTo by Bus.replyTo
    val flash by Bus.flash
    val call by Bus.call
    val liveCall by Bus.liveCall
    val clock by Clock.state
    val progress by Bus.progress
    val nav by Bus.nav
    val liveOff by Bus.liveOff
    val faceId by Bus.faceId
    val textActive by Bus.textActive
    val voice by Bus.voice
    val voiceText by Bus.voiceText
    val media by Bus.media
    val pw by Bus.pillW
    val ph by Bus.pillH
    val cardPct by Bus.cardScale
    val bounce by Bus.bounce
    val ringer by Bus.ringer
    val torch by Bus.torch
    val preview by Bus.preview
    val glowOn by Bus.glow

    fun close() {
        open = false
        chargeShow = false
        faceShow = false
        forceInfo = false
        picking = false
        focus = null
        byHand = false
        Bus.note.value = null
        Bus.replyTo.value = null
        Bus.flash.value = null
        Bus.stopVoice()
        Bus.voice.value = Voice.IDLE
    }

    // Mod Jangan Ganggu aktif: aktiviti hidup kekal dalam kapsul, tapi kad tidak kembang sendiri.
    fun quiet(): Boolean = phone.dnd && Bus.dndMode.value != 0

    fun idle(): Boolean {
        return Bus.note.value == null && Bus.voice.value == Voice.IDLE && Bus.call.value == null
    }

    fun poke() {
        buzz(view, Bus.haptic.value, false)
        react = Mood.GIGGLE
        reactKey += 1
    }

    LaunchedEffect(Unit) {
        watchTorch(ctx)
    }
    LaunchedEffect(reactKey) {
        if (reactKey > 0) {
            delay(1100L)
            react = null
        }
    }
    var seenPreview by remember { mutableStateOf(Bus.preview.value) }
    LaunchedEffect(preview) {
        if (preview != seenPreview) {
            seenPreview = preview
            if (open) {
                close()
                delay(450L)
            }
            forceInfo = true
            open = true
            activity += 1
            poke()
        }
    }
    // Sentuhan di luar kad (app di bawah tetap menerimanya). Kad yang kembang sendiri dibiarkan,
    // supaya notifikasi tak hilang semasa menaip atau menatal.
    var seenOutside by remember { mutableStateOf(Bus.outside.value) }
    val outside by Bus.outside
    LaunchedEffect(outside) {
        if (outside != seenOutside) {
            seenOutside = outside
            if (open && byHand && Bus.call.value == null && voice != Voice.LISTENING && !Bus.textActive.value) {
                close()
                buzz(view, Bus.haptic.value, false)
            }
        }
    }
    LaunchedEffect(note?.id) {
        if (note != null) {
            byHand = false
            open = true
            activity += 1
        }
    }
    LaunchedEffect(voice) {
        if (voice != Voice.IDLE) {
            activity += 1
        }
        if (voice == Voice.SENT) {
            delay(1600L)
            close()
        }
    }
    LaunchedEffect(media?.title) {
        val md = media
        if (mseen && md != null && md.playing && md.title.isNotEmpty() && Bus.liveOn("music") && !quiet()) {
            focus = Live.MUSIC
            open = true
            activity += 1
        }
        mseen = true
    }
    LaunchedEffect(flash?.id) {
        val f = flash
        if (f != null) {
            open = true
            activity += 1
            delay(3000L)
            if (Bus.flash.value?.id == f.id) {
                Bus.flash.value = null
                if (idle()) close()
            }
        }
    }
    val chargeKey = if (!phone.charging) 0 else if (phone.battery >= 100) 2 else 1
    LaunchedEffect(chargeKey) {
        if (chargeKey == 0) {
            chargeShow = false
        } else if (seen && Bus.liveOn("charge") && !quiet()) {
            chargeShow = true
            open = true
            activity += 1
            delay(4500L)
            chargeShow = false
            if (idle() && Bus.flash.value == null) close()
        }
        seen = true
    }
    // Amaran bateri lemah (macam iOS) bila turun melepasi 20% dan 10%.
    LaunchedEffect(phone.battery, phone.charging) {
        val b = phone.battery
        val prev = lastBat
        if (!phone.charging && prev > 0 && ((prev > 20 && b <= 20) || (prev > 10 && b <= 10))) {
            Bus.flash.value = Flash(System.nanoTime(), Mood.SLEEPY, L.t("low_battery"), "$b%", "battery")
        }
        lastBat = b
    }
    LaunchedEffect(faceId) {
        if (faceId != 0L) {
            faceShow = true
            open = true
            activity += 1
            delay(2400L)
            faceShow = false
            if (idle() && Bus.flash.value == null) close()
        }
    }
    LaunchedEffect(call?.key) {
        if (call != null) {
            wasCall = true
            open = true
            activity += 1
        } else if (wasCall) {
            wasCall = false
            close()
        }
    }
    // Navigasi baru bermula: kembang sekejap macam iOS.
    LaunchedEffect(nav?.key) {
        if (nav != null && Bus.liveOn("nav") && !open && !quiet()) {
            focus = Live.NAV
            open = true
            activity += 1
        }
    }
    // Aktiviti yang sedang dibuka sudah tamat: kecutkan semula tanpa padam flash.
    LaunchedEffect(clock == null, liveCall?.key, nav?.key, progress == null) {
        if ((focus == Live.CLOCK && clock == null) || (focus == Live.CALL && liveCall == null) ||
            (focus == Live.NAV && nav == null) || (focus == Live.PROGRESS && progress == null)
        ) {
            focus = null
            if (Bus.flash.value == null && idle() && !chargeShow && !faceShow) open = false
        }
    }
    LaunchedEffect(open, activity, textActive) {
        if (open) {
            delay(10_000L)
            if (voice != Voice.LISTENING && !Bus.textActive.value && Bus.call.value == null) close()
        }
    }
    LaunchedEffect(Unit) {
        while (true) {
            delay(Random.nextLong(4000L, 9000L))
            micro = listOf(Mood.HAPPY, Mood.SURPRISED, Mood.RELAXED).random()
            delay(1800L)
            micro = null
        }
    }

    val base = moodOf(phone)
    val m = micro
    val rc = react
    val fl = flash
    val cur = note
    val cl = call
    val lc = liveCall
    val ck = clock
    val md = media
    val pr = progress
    val nv = nav
    val off = liveOff

    // Senarai aktiviti hidup ikut keutamaan. Leret kapsul untuk tukar yang pertama & kedua.
    val acts = ArrayList<Live>(6)
    if (lc != null && "call" !in off) acts.add(Live.CALL)
    if (nv != null && "nav" !in off) acts.add(Live.NAV)
    if (ck != null && "clock" !in off) acts.add(Live.CLOCK)
    if (pr != null && "dl" !in off) acts.add(Live.PROGRESS)
    if (md != null && md.playing && "music" !in off) acts.add(Live.MUSIC)
    if (phone.charging && "charge" !in off) acts.add(Live.CHARGE)
    if (swap && acts.size >= 2) {
        val t = acts[0]
        acts[0] = acts[1]
        acts[1] = t
    }
    val primary = acts.getOrNull(0)
    val secondary = acts.getOrNull(1)
    val primaryNow = rememberUpdatedState(primary)
    val countNow = rememberUpdatedState(acts.size)

    val dancing = md?.playing == true && !phone.dizzy && !phone.faceDown
    val calm = open && cl == null && voice == Voice.IDLE && cur == null && fl == null && !faceShow && !chargeShow
    val mood = when {
        cl != null -> Mood.RING
        voice == Voice.LISTENING -> Mood.LISTENING
        voice == Voice.RESULT || voice == Voice.SENT -> Mood.HAPPY
        voice == Voice.ERROR -> Mood.SURPRISED
        rc != null -> rc
        cur != null && open -> Mood.HAPPY
        fl != null && open -> fl.mood
        faceShow && open -> Mood.HAPPY
        chargeShow && open -> if (phone.battery >= 100) Mood.PARTY else Mood.ENERGY
        dancing -> Mood.DANCE
        calm && base == Mood.NEUTRAL -> Mood.FOCUS
        m != null && base == Mood.NEUTRAL -> m
        else -> base
    }
    val mode = when {
        !open -> Mode.SMALL
        cl != null -> Mode.CALL
        voice != Voice.IDLE -> Mode.VOICE
        cur != null -> Mode.NOTE
        faceShow -> Mode.FACE
        fl != null -> Mode.FLASH
        chargeShow -> Mode.CHARGE
        picking -> Mode.PICK
        focus == Live.CALL && lc != null -> Mode.LIVECALL
        focus == Live.CLOCK && ck != null -> Mode.CLOCK
        focus == Live.NAV && nv != null -> Mode.NAV
        focus == Live.PROGRESS && pr != null -> Mode.PROGRESS
        focus == Live.CHARGE && phone.charging -> Mode.CHARGE
        focus == Live.MUSIC && md != null && !forceInfo -> Mode.MUSIC
        else -> Mode.INFO
    }

    // Lebar kapsul: lebih lebar bila ada aktiviti hidup (kiri ikon, kanan nilai), macam iOS.
    val cw = if (primary != null && primary != Live.CHARGE) pw + 88f else pw.toFloat()

    // Saiz asas (dp) kandungan setiap mod. Kad sebenar = saiz asas x skala kad.
    // Saiz asas (dp) + skala bagi setiap mod.
    fun sz(m: Mode): Triple<Float, Float, Float> {
    val bw = when (m) {
        Mode.SMALL -> cw
        Mode.FLASH -> pw + 170f
        Mode.FACE -> 170f
        else -> 360f
    }
    val bh = when (m) {
        Mode.SMALL -> ph.toFloat()
        Mode.FLASH -> maxOf(ph.toFloat(), 36f)
        Mode.INFO -> 206f
        Mode.NOTE -> if (cur?.reply != null) 156f else 104f
        Mode.VOICE -> if (voice == Voice.LISTENING) 160f else 104f
        Mode.MUSIC -> 188f
        Mode.CHARGE -> 76f
        Mode.CALL -> 88f
        Mode.FACE -> 170f
        Mode.CLOCK -> 92f
        Mode.PICK -> 128f
        Mode.LIVECALL -> 88f
        Mode.PROGRESS -> 132f
        Mode.NAV -> 156f
    }
    val k = when (m) {
        Mode.SMALL -> 1f
        Mode.FLASH -> minOf(1f, (screenW - 16f) / bw)
        else -> minOf(cardPct / 100f, (screenW - 16f) / bw)
    }
    return Triple(bw, bh, k)
    }
    val s0 = sz(mode)
    val bw = s0.first
    val bh = s0.second
    val k = s0.third
    val slim = mode == Mode.SMALL || mode == Mode.FLASH
    val tw = if (slim) bw * k else maxOf(bw * k, cw + 50f)
    val th = bh * k

    val dpSpec = spring<Dp>(bounceDamping(bounce), bounceStiffness(bounce))
    val wA by animateDpAsState(tw.dp, dpSpec, label = "w")
    val hA by animateDpAsState(th.dp, dpSpec, label = "h")
    val wd = maxOf(wA.value, 24f)
    val hd = maxOf(hA.value, 16f)
    // Sudut ikut tinggi semasa (bukan animasi berasingan) supaya bentuk sentiasa padan.
    val rd = minOf(hd / 2f, 42f * (cardPct / 100f))

    // Kelainan Mochi: cahaya tepi berdenyut ikut warna aktiviti.
    val accent = when (mode) {
        Mode.SMALL -> when (primary) {
            Live.CALL -> Green
            Live.CLOCK -> Orange
            Live.NAV -> Green
            Live.PROGRESS -> if (pr != null && pr.done) Green else Sky
            Live.MUSIC -> if (md != null) Color(md.accent) else Mint
            else -> Mint
        }
        Mode.FLASH -> if (fl != null) flashColor(fl.mood) else Mint
        Mode.MUSIC -> if (md != null) Color(md.accent) else Mint
        Mode.CALL, Mode.LIVECALL -> Green
        Mode.CLOCK, Mode.PICK -> Orange
        Mode.NAV -> Green
        Mode.PROGRESS -> if (pr != null && pr.done) Green else Sky
        else -> Mint
    }
    val glowTarget = if (!glowOn) 0f else when (mode) {
        Mode.SMALL -> if (primary != null) 0.85f else 0f
        Mode.FLASH -> 0.85f
        else -> 0.35f
    }
    val gA by animateFloatAsState(glowTarget, tween(400), label = "glowA")
    val gC by animateColorAsState(accent, tween(400), label = "glowC")
    val pulse = remember { Animatable(1f) }
    LaunchedEffect(glowTarget > 0f) {
        if (glowTarget > 0f) {
            while (true) {
                pulse.animateTo(0.4f, tween(1400))
                pulse.animateTo(1f, tween(1400))
            }
        } else {
            pulse.snapTo(1f)
        }
    }

    // Buih kecil di kanan untuk aktiviti kedua (macam iOS bila dua aktiviti serentak).
    val bubbleOn = !open && secondary != null
    val bv by animateFloatAsState(if (bubbleOn) 1f else 0f, spring(0.7f, 260f), label = "bubble")
    val lastSec = remember { arrayOf<Live?>(null) }
    if (secondary != null) lastSec[0] = secondary

    // Tetingkap besar sebelum kad kembang; kecil semula selepas kad habis kecut.
    LaunchedEffect(open) {
        if (open) {
            Bus.bigWin.value = true
        } else {
            byHand = false
            delay(720L)
            if (!open) Bus.bigWin.value = false
        }
    }

    // Kawasan sentuh = saiz akhir apa yang kelihatan, jadi ia bertukar sekali sahaja setiap keadaan.
    val beside = if (bubbleOn) ph + 6f else 0f
    val box = if (open) TouchBox(tw, th, 0f, true) else TouchBox(cw + beside, ph.toFloat(), beside / 2f, false)
    LaunchedEffect(box) { Bus.touchBox.value = box }

    val dens = LocalDensity.current.density
    val goo = remember { if (Build.VERSION.SDK_INT >= 31) gooEffect(dens) else null }
    val gooOn = goo != null && !open && bv > 0.01f
    val bx = (wd / 2f - ph / 2f) + (6f + ph) * bv
    val bs = 0.5f + 0.5f * bv
    val shape = RoundedCornerShape(rd.dp)
    val key = BodyKey(
        mode,
        when (mode) {
            Mode.SMALL -> primary
            Mode.NOTE -> cur?.id
            Mode.FLASH -> fl?.id
            else -> null
        }
    )

    @Composable
    fun Body(m: Mode, sub: Any?) {
                    when (m) {
                        Mode.MUSIC -> if (md != null) MusicLayout(md, mood, phone.tilt) { activity += 1 }
                        Mode.CHARGE -> ChargeLayout(phone.battery, mood)
                        Mode.CALL -> if (cl != null) CallLayout(cl, mood, phone.tilt)
                        Mode.FACE -> FaceIdLayout()
                        Mode.FLASH -> if (fl != null) FlashLayout(fl, mood, bh)
                        Mode.LIVECALL -> if (lc != null) LiveCallLayout(lc, mood, phone.tilt)
                        Mode.PROGRESS -> if (pr != null) ProgressLayout(pr)
                        Mode.NAV -> if (nv != null) NavLayout(nv)
                        Mode.CLOCK -> if (ck != null) {
                            ClockLayout(ck, { activity += 1 }) {
                                Clock.cancel()
                                buzz(view, Bus.haptic.value, false)
                                close()
                            }
                        }
                        Mode.PICK -> PickLayout(
                            { ms ->
                                Clock.startTimer(ms)
                                buzz(view, Bus.haptic.value, true)
                                close()
                            },
                            {
                                Clock.startStopwatch()
                                buzz(view, Bus.haptic.value, true)
                                close()
                            }
                        )
                        Mode.NOTE -> if (cur != null) {
                            NoteLayout(
                                cur,
                                mood,
                                phone.tilt,
                                {
                                    Bus.replyTo.value = cur
                                    Bus.startVoice()
                                    activity += 1
                                },
                                {
                                    Bus.replyTo.value = cur
                                    try {
                                        ctx.startActivity(
                                            Intent(ctx, ReplyActivity::class.java)
                                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        )
                                    } catch (e: Exception) {
                                    }
                                    activity += 1
                                }
                            )
                        }
                        Mode.INFO -> InfoCard(
                            phone,
                            mood,
                            ringer,
                            torch,
                            ck != null,
                            { poke() },
                            { activity += 1 },
                            {
                                Bus.note.value = null
                                Bus.replyTo.value = null
                                Bus.startVoice()
                                activity += 1
                            },
                            {
                                if (Clock.state.value != null) focus = Live.CLOCK else picking = true
                                activity += 1
                            }
                        )
                        Mode.VOICE -> Row(
                            Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ListenRobot(mood, 54.dp, phone.tilt)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                VoiceInfo(
                                    voice,
                                    voiceText,
                                    replyTo,
                                    {
                                        val target = Bus.replyTo.value
                                        val txt = Bus.voiceText.value.trim()
                                        if (target != null) {
                                            if (txt.isNotEmpty()) {
                                                Bus.endVoice()
                                                val ok = Bus.sendReply(target, txt)
                                                Bus.voiceText.value = if (ok) txt else L.t("send_failed")
                                                Bus.voice.value = if (ok) Voice.SENT else Voice.ERROR
                                            }
                                        } else {
                                            Bus.endVoice()
                                            Bus.voice.value = Voice.RESULT
                                        }
                                        activity += 1
                                    },
                                    { close() }
                                )
                            }
                        }
                        Mode.SMALL -> Compact(sub as Live?, mood, phone, md, ck, lc, pr, nv, ph)
                    }
    }

    var cardMod = Modifier
        .padding(top = ISLAND_PAD.dp)
        .size(wd.dp, hd.dp)
        .graphicsLayer {
            translationX = dragX.value
            translationY = dragY.value
            alpha = 1f - (abs(dragX.value) / 700f + abs(dragY.value) / 400f).coerceIn(0f, 0.7f)
        }
        .clip(shape)
        .background(if (gooOn) Color.Transparent else Color.Black)
    if (mode == Mode.MUSIC && md != null) {
        cardMod = cardMod.background(
            Brush.horizontalGradient(listOf(Color(md.accent).copy(alpha = 0.35f), Color.Black))
        )
    }
    cardMod = cardMod.drawWithContent {
        drawContent()
        val a = gA * pulse.value
        if (a > 0.02f) {
            val sw = 1.5.dp.toPx()
            val cr = (rd.dp.toPx() - sw / 2f).coerceAtLeast(0f)
            drawRoundRect(
                Brush.horizontalGradient(listOf(gC.copy(alpha = a), gC.copy(alpha = a * 0.2f), gC.copy(alpha = a))),
                topLeft = Offset(sw / 2f, sw / 2f),
                size = Size(size.width - sw, size.height - sw),
                cornerRadius = CornerRadius(cr, cr),
                style = Stroke(sw)
            )
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                // Buih dan celah di kanan kapsul: leret turun juga buka panel. Kapsul/kad ada pengendali sendiri.
                var sum = 0f
                detectVerticalDragGestures(
                    onDragStart = { sum = 0f },
                    onDragEnd = {
                        if (!open && sum > 18.dp.toPx()) {
                            buzz(view, Bus.haptic.value, true)
                            Bus.openPanel(true)
                        }
                    }
                ) { _, dy -> sum += dy }
            },
        contentAlignment = Alignment.TopCenter
    ) {
        // Lapisan bentuk dengan kesan goo, hanya bila buih kedua ada.
        if (gooOn) {
            Box(
                Modifier
                    .size((wd + 2f * (ph + 6f) + 40f).dp, (hd + 2f * ISLAND_PAD).dp)
                    .graphicsLayer { renderEffect = goo },
                contentAlignment = Alignment.TopCenter
            ) {
                Box(
                    Modifier
                        .padding(top = ISLAND_PAD.dp)
                        .size(wd.dp, hd.dp)
                        .clip(shape)
                        .background(Color.Black)
                )
                Box(
                    Modifier
                        .padding(top = ISLAND_PAD.dp)
                        .offset { IntOffset((bx * dens).roundToInt(), 0) }
                        .size(ph.dp)
                        .graphicsLayer {
                            scaleX = bs
                            scaleY = bs
                        }
                        .clip(CircleShape)
                        .background(Color.Black)
                )
            }
        }

        Box(
            cardMod
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = {
                            val c = Bus.call.value
                            val n = Bus.note.value
                            if (c != null) {
                                firePending(ctx, c.open)
                                buzz(view, Bus.haptic.value, false)
                            } else if (open && n != null && Bus.voice.value == Voice.IDLE && n.content != null) {
                                firePending(ctx, n.content)
                                close()
                                buzz(view, Bus.haptic.value, false)
                            } else if (open) {
                                close()
                                buzz(view, Bus.haptic.value, false)
                            } else {
                                val p = primaryNow.value
                                focus = when (p) {
                                    Live.CALL, Live.CLOCK, Live.MUSIC, Live.NAV, Live.PROGRESS -> p
                                    else -> if (Bus.media.value != null) Live.MUSIC else null
                                }
                                byHand = true
                                open = true
                                activity += 1
                                poke()
                            }
                        },
                        onLongPress = {
                            if (Bus.call.value == null) {
                                buzz(view, Bus.haptic.value, true)
                                byHand = true
                                open = true
                                activity += 1
                                Bus.note.value = null
                                Bus.replyTo.value = null
                                Bus.startVoice()
                            }
                        }
                    )
                }
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { at ->
                            swipe.fill(0f)
                            if (at.x > size.width / 2f) swipe[3] = 1f
                        },
                        onDragEnd = {
                            if (!open) {
                                if (swipe[2] == 1f) {
                                    Bus.openPanel(swipe[3] == 1f)
                                } else if (abs(swipe[0]) > 80f && countNow.value >= 2) {
                                    swap = !swap
                                    buzz(view, Bus.haptic.value, false)
                                }
                                swipe.fill(0f)
                            } else {
                                scope.launch {
                                    val far = abs(dragX.value) > 140f || dragY.value < -90f
                                    if (far && open && Bus.call.value == null) {
                                        val n = Bus.note.value
                                        if (n != null && n.key != Tests.KEY) Bus.dismissNote(n)
                                        close()
                                        dragX.snapTo(0f)
                                        dragY.snapTo(0f)
                                    } else {
                                        dragX.animateTo(0f, spring())
                                        dragY.animateTo(0f, spring())
                                    }
                                }
                            }
                        },
                        onDragCancel = {
                            swipe.fill(0f)
                            scope.launch {
                                dragX.snapTo(0f)
                                dragY.snapTo(0f)
                            }
                        }
                    ) { change, amount ->
                        change.consume()
                        if (open) {
                            scope.launch {
                                dragX.snapTo(dragX.value + amount.x)
                                dragY.snapTo((dragY.value + amount.y).coerceAtMost(0f))
                            }
                        } else {
                            swipe[0] += amount.x
                            swipe[1] += amount.y
                            // Leret turun: kapsul menutup status bar, jadi buka panel telefon untuk pengguna.
                            if (swipe[2] == 0f && swipe[1] > 18.dp.toPx() && swipe[1] > abs(swipe[0])) {
                                swipe[2] = 1f
                                buzz(view, Bus.haptic.value, true)
                            }
                        }
                    }
                }
        ) {
            // Isi lama pudar cepat; isi baru masuk dengan kabur -> jelas + skala, serentak dengan bentuk.
            AnimatedContent(
                targetState = key,
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter,
                transitionSpec = {
                    (
                        fadeIn(tween(260, delayMillis = 80)) +
                            scaleIn(spring(0.82f, 300f), initialScale = 0.9f, transformOrigin = TransformOrigin(0.5f, 0f))
                        ).togetherWith(
                        fadeOut(tween(120)) +
                            scaleOut(tween(180), targetScale = 0.96f, transformOrigin = TransformOrigin(0.5f, 0f))
                    ).using(SizeTransform(clip = false) { _, _ -> snap() })
                },
                label = "body"
            ) { kk ->
                val blurDp by transition.animateDp(transitionSpec = { tween(300) }, label = "blur") { st ->
                    if (st == EnterExitState.Visible) 0.dp else 8.dp
                }
                val s3 = sz(kk.mode)
                Box(
                    Modifier
                        .wrapContentSize(Alignment.TopCenter, unbounded = true)
                        .requiredSize(s3.first.dp, s3.second.dp)
                        .graphicsLayer {
                            scaleX = s3.third
                            scaleY = s3.third
                            transformOrigin = TransformOrigin(0.5f, 0f)
                        }
                        .blur(blurDp, BlurredEdgeTreatment.Unbounded)
                ) {
                    Body(kk.mode, kk.sub)
                }
            }
        }

        // Buih aktiviti kedua.
        if (bv > 0.01f) {
            val sec = lastSec[0]
            Box(
                Modifier
                    .padding(top = ISLAND_PAD.dp)
                    .offset { IntOffset((bx * dens).roundToInt(), 0) }
                    .size(ph.dp)
                    .graphicsLayer {
                        scaleX = bs
                        scaleY = bs
                        alpha = bv.coerceIn(0f, 1f)
                    }
                    .clip(CircleShape)
                    .background(if (gooOn) Color.Transparent else Color.Black)
                    .clickable {
                        focus = sec
                        byHand = true
                        open = true
                        activity += 1
                        buzz(view, Bus.haptic.value, false)
                    },
                contentAlignment = Alignment.Center
            ) {
                BubbleContent(sec, md, ck, pr, nv, phone, ph)
            }
        }
    }
}

// Wajah Mochi dalam kapsul: dua mata bercahaya yang berkelip dan menjeling.
// Gembira = lengkung ^ ^, tidur = garis, mendengar = tinggi ikut kuat suara.
@Composable
private fun MochiEyes(mood: Mood, ph: Int, tilt: Float) {
    // Animasi hanya hidup semasa berkelip/menjeling. Di antaranya tiada bingkai dilukis (jimat bateri).
    val blink = remember { Animatable(1f) }
    val look = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(4200L)
            blink.animateTo(0.1f, tween(110))
            blink.animateTo(1f, tween(140))
        }
    }
    LaunchedEffect(Unit) {
        while (true) {
            delay(2600L)
            look.animateTo(2.5f, tween(450))
            delay(1200L)
            look.animateTo(-2f, tween(450))
            delay(1200L)
            look.animateTo(0f, tween(500))
        }
    }
    val lv by Bus.level
    val eh = (ph * 0.36f).coerceIn(9f, 20f)
    val ew = eh * 0.4f
    val gap = ew * 1.3f
    Canvas(Modifier.size((ew * 2f + gap + 8f).dp, (eh + 6f).dp)) {
        val d = this.density
        val w = ew * d
        val g = gap * d
        val cy = size.height / 2f
        val dx = (look.value + tilt * 2f) * d
        val happy = mood == Mood.HAPPY || mood == Mood.GIGGLE || mood == Mood.PARTY || mood == Mood.DANCE
        val sleepy = mood == Mood.SLEEP || mood == Mood.SLEEPY
        val listen = mood == Mood.LISTENING
        for (i in 0 until 2) {
            val x = 4f * d + i * (w + g) + dx
            if (happy) {
                drawArc(
                    Mint,
                    200f,
                    140f,
                    false,
                    Offset(x - w * 0.3f, cy - w * 0.4f),
                    Size(w * 1.6f, w * 1.6f),
                    style = Stroke(w * 0.55f, cap = StrokeCap.Round)
                )
            } else {
                val h = when {
                    sleepy -> w * 0.5f
                    listen -> eh * d * (0.45f + 0.55f * lv)
                    else -> eh * d * blink.value
                }.coerceAtLeast(w * 0.4f)
                val a = if (sleepy) 0.6f else 1f
                drawRoundRect(
                    Mint.copy(alpha = 0.22f * a),
                    Offset(x - w * 0.35f, cy - h / 2f - w * 0.35f),
                    Size(w * 1.7f, h + w * 0.7f),
                    CornerRadius(w, w)
                )
                drawRoundRect(Mint.copy(alpha = a), Offset(x, cy - h / 2f), Size(w, h), CornerRadius(w / 2f, w / 2f))
            }
        }
    }
}

// Isi kapsul kecil: kiri = ikon aktiviti (atau robot), kanan = nilai (masa, gelombang, cas).
@Composable
private fun Compact(
    kind: Live?,
    mood: Mood,
    phone: Phone,
    md: Media?,
    ck: ClockState?,
    lc: LiveCall?,
    pr: Progress?,
    nv: Nav?,
    ph: Int
) {
    val lead = (ph - 12).coerceAtLeast(16)
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .padding(start = 8.dp)
        ) {
            if (kind == Live.CALL) {
                Box(
                    Modifier
                        .size(lead.dp)
                        .clip(CircleShape)
                        .background(Green),
                    contentAlignment = Alignment.Center
                ) {
                    Ico("phone", Color.White, (lead * 0.6f).dp)
                }
            } else if (kind == Live.CLOCK && ck != null) {
                ClockGlyph(ck, lead.dp)
            } else if (kind == Live.PROGRESS && pr != null) {
                ProgressGlyph(pr, lead.dp)
            } else if (kind == Live.NAV && nv != null) {
                NavArrow(nv, lead.dp, 8.dp)
            } else if (kind == Live.MUSIC && md != null && md.art != null) {
                ArtThumb(md, lead.dp, 7.dp)
            } else {
                MochiEyes(mood, ph, phone.tilt)
            }
        }
        Box(
            Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 12.dp)
        ) {
            if (kind == Live.CALL && lc != null) {
                CallTime(lc, 14.sp)
            } else if (kind == Live.CLOCK && ck != null) {
                ClockTime(ck, 14.sp)
            } else if (kind == Live.PROGRESS && pr != null) {
                Text(
                    progressText(pr),
                    color = if (pr.done) Green else Sky,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false,
                    style = Tnum
                )
            } else if (kind == Live.NAV && nv != null) {
                Text(
                    nv.dist.ifEmpty { nv.instr },
                    color = Green,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = Tnum,
                    modifier = Modifier.widthIn(max = 76.dp)
                )
            } else if (kind == Live.MUSIC && md != null) {
                Equalizer(md.playing, 14.dp, Color(md.accent))
            } else if (kind == Live.CHARGE) {
                ChargeRing(phone.battery, 20.dp)
            } else if (mood == Mood.SLEEP) {
                val za by rememberInfiniteTransition(label = "z").animateFloat(
                    initialValue = 0.3f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(tween(1200), RepeatMode.Reverse),
                    label = "za"
                )
                Text("zZz", color = Soft.copy(alpha = za), fontSize = 13.sp, maxLines = 1, softWrap = false)
            }
        }
    }
}

@Composable
private fun BubbleContent(kind: Live?, md: Media?, ck: ClockState?, pr: Progress?, nv: Nav?, phone: Phone, d: Int) {
    val inner = (d - 10).coerceAtLeast(14)
    if (kind == Live.CALL) {
        Ico("phone", Green, (d * 0.5f).dp)
    } else if (kind == Live.CLOCK && ck != null) {
        ClockGlyph(ck, inner.dp)
    } else if (kind == Live.PROGRESS && pr != null) {
        ProgressGlyph(pr, inner.dp)
    } else if (kind == Live.NAV && nv != null) {
        NavArrow(nv, inner.dp, (inner / 2).dp)
    } else if (kind == Live.MUSIC && md != null) {
        if (md.art != null) {
            ArtThumb(md, inner.dp, (inner / 2).dp)
        } else {
            Equalizer(md.playing, (d * 0.4f).dp, Color(md.accent))
        }
    } else if (kind == Live.CHARGE) {
        ChargeRing(phone.battery, inner.dp)
    }
}

@Composable
private fun ArtThumb(md: Media, d: Dp, r: Dp) {
    val art = remember(md.art) { md.art?.asImageBitmap() }
    if (art != null) {
        Image(
            art,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(d)
                .clip(RoundedCornerShape(r))
        )
    }
}

@Composable
private fun Ring(frac: Float, color: Color, d: Dp) {
    Canvas(Modifier.size(d)) {
        val sw = this.size.minDimension * 0.11f
        val inset = sw / 2f
        val box = Size(this.size.width - sw, this.size.height - sw)
        drawArc(color.copy(alpha = 0.22f), 0f, 360f, false, Offset(inset, inset), box, style = Stroke(sw))
        drawArc(
            color,
            -90f,
            360f * frac.coerceIn(0f, 1f),
            false,
            Offset(inset, inset),
            box,
            style = Stroke(sw, cap = StrokeCap.Round)
        )
    }
}

@Composable
private fun ClockGlyph(ck: ClockState, d: Dp) {
    rememberTick(if (ck.running) 250L else 1000L)
    Box(Modifier.size(d), contentAlignment = Alignment.Center) {
        Ring(ck.frac(), Orange, d)
        Ico(if (ck.kind == 0) "timer" else "stopwatch", Orange, d * 0.5f)
    }
}

@Composable
private fun ClockTime(ck: ClockState, size: TextUnit) {
    rememberTick(if (ck.running) 250L else 1000L)
    Text(
        clockText(ck.shown(), up = ck.kind == 1),
        color = if (ck.running) Orange else Orange.copy(alpha = 0.55f),
        fontSize = size,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        softWrap = false,
        style = Tnum
    )
}

@Composable
private fun CallTime(lc: LiveCall, size: TextUnit) {
    val now = rememberTick(1000L)
    Text(
        clockText((now - lc.start).coerceAtLeast(0L), up = true),
        color = Green,
        fontSize = size,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        softWrap = false,
        style = Tnum
    )
}

private fun progressText(pr: Progress): String {
    return if (pr.done) L.t("dl_done") else if (pr.indeterminate) "…" else "${pr.pct}%"
}

@Composable
private fun Spinner(color: Color, d: Dp) {
    val a by rememberInfiniteTransition(label = "spin").animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(1000, easing = LinearEasing)),
        label = "spinA"
    )
    Canvas(
        Modifier
            .size(d)
            .graphicsLayer { rotationZ = a }
    ) {
        val sw = this.size.minDimension * 0.11f
        val inset = sw / 2f
        val box = Size(this.size.width - sw, this.size.height - sw)
        drawArc(color.copy(alpha = 0.22f), 0f, 360f, false, Offset(inset, inset), box, style = Stroke(sw))
        drawArc(color, 0f, 100f, false, Offset(inset, inset), box, style = Stroke(sw, cap = StrokeCap.Round))
    }
}

// Cincin progress (muat turun) dengan anak panah, atau tanda betul bila siap.
@Composable
private fun ProgressGlyph(pr: Progress, d: Dp) {
    val col = if (pr.done) Green else Sky
    val f by animateFloatAsState(pr.pct / 100f, tween(400), label = "pring")
    Box(Modifier.size(d), contentAlignment = Alignment.Center) {
        if (pr.indeterminate) Spinner(col, d) else Ring(f, col, d)
        Ico(if (pr.done) "check" else "down", col, d * 0.5f)
    }
}

// Anak panah navigasi: gambar dari Maps (diwarnakan hitam) atas petak hijau.
@Composable
private fun NavArrow(nv: Nav, d: Dp, r: Dp) {
    val img = remember(nv.arrow) { nv.arrow?.asImageBitmap() }
    Box(
        Modifier
            .size(d)
            .clip(RoundedCornerShape(r))
            .background(Green),
        contentAlignment = Alignment.Center
    ) {
        if (img != null) {
            Image(
                img,
                contentDescription = null,
                modifier = Modifier.size(d * 0.78f),
                colorFilter = ColorFilter.tint(Color.Black)
            )
        } else {
            Ico("turn", Color.Black, d * 0.66f)
        }
    }
}

@Composable
private fun PillAction(label: String, bg: Color, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(18.dp))
            .background(bg)
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Text(label, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

// Kad muat turun: ikon app, nama fail, peratus besar, bar progress, butiran.
@Composable
private fun ProgressLayout(pr: Progress) {
    val col = if (pr.done) Green else Sky
    val f by animateFloatAsState(if (pr.indeterminate) 1f else pr.pct / 100f, tween(400), label = "pbar")
    val pulse by rememberInfiniteTransition(label = "pp").animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
        label = "ppA"
    )
    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppIcon(pr.pkg, 44.dp) {
                Box(
                    Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Btn),
                    contentAlignment = Alignment.Center
                ) {
                    Ico("down", Sky, 24.dp)
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    if (pr.done) L.t("dl_finished") else pr.app,
                    color = Sub,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    pr.title.ifEmpty { pr.app },
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(10.dp))
            Text(progressText(pr), color = col, fontSize = 26.sp, fontWeight = FontWeight.SemiBold, style = Tnum)
        }
        Column {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color.White.copy(alpha = 0.14f))
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(f)
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(if (pr.indeterminate) col.copy(alpha = pulse) else col)
                )
            }
            if (pr.text.isNotEmpty()) {
                Spacer(Modifier.height(7.dp))
                Text(pr.text, color = Sub, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, style = Tnum)
            }
        }
    }
}

// Kad navigasi: anak panah besar, jarak, arahan, masa tiba, butang Tamat / Buka.
@Composable
private fun NavLayout(nv: Nav) {
    val ctx = LocalContext.current
    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            NavArrow(nv, 58.dp, 16.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                if (nv.dist.isNotEmpty()) {
                    Text(
                        nv.dist,
                        color = Color.White,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false,
                        style = Tnum
                    )
                }
                Text(
                    nv.instr,
                    color = Color(0xFFD1D1D6),
                    fontSize = 14.sp,
                    maxLines = if (nv.dist.isEmpty()) 3 else 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                nv.eta,
                color = Sub,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(10.dp))
            if (nv.end != null) {
                PillAction(L.t("nav_end"), Red) { firePending(ctx, nv.end) }
            } else {
                PillAction(L.t("nav_open"), Btn) { firePending(ctx, nv.open) }
            }
        }
    }
}

// Robot yang bijak ikut paras suara semasa mendengar. Bacaan paras dibaca di sini
// supaya hanya robot ini yang dilukis semula, bukan seluruh island.
@Composable
private fun ListenRobot(mood: Mood, size: Dp, tilt: Float) {
    val lv by Bus.level
    Robot(mood, size, tilt = tilt, level = if (mood == Mood.LISTENING) lv else 0f)
}

// Apa yang Mochi kata dalam kad besar, ikut keadaan sebenar telefon.
private fun mochiSays(phone: Phone, mood: Mood, ringer: Int, torch: Boolean, ck: ClockState?, md: Media?): String {
    val b = phone.battery
    return when {
        mood == Mood.GIGGLE -> L.t("say_giggle")
        ck != null && ck.kind == 0 -> L.t("say_timer", clockText(ck.shown()))
        ck != null -> L.t("say_stopwatch", clockText(ck.shown(), true))
        torch -> L.t("say_torch")
        phone.charging && b >= 100 -> L.t("say_full")
        phone.charging -> L.t("say_charging", b.toString())
        b <= 20 -> L.t("say_low", b.toString())
        md != null && md.playing -> L.t("say_music", md.title)
        ringer == 0 -> L.t("say_silent")
        phone.hour >= 23 || phone.hour < 5 -> L.t("say_late")
        phone.hour < 12 -> L.t("say_morning", b.toString())
        phone.hour < 19 -> L.t("say_afternoon", b.toString())
        else -> L.t("say_evening", b.toString())
    }
}

private fun moodColor(m: Mood): Color = when (m) {
    Mood.HAPPY, Mood.GIGGLE, Mood.PARTY, Mood.DANCE, Mood.FOCUS -> Mint
    Mood.LISTENING -> Color(0xFFC9BCFF)
    Mood.SLEEPY, Mood.SLEEP -> Color(0xFFFFB547)
    Mood.DIZZY, Mood.SURPRISED -> Orange
    else -> Color(0xFFC9CDD4)
}

// Kad besar v1.0.1 "Robot besar": Mochi di kiri (tekan = ketawa, tekan lama = buka app),
// jam + bar Bateri/RAM + komen Mochi di kanan, 4 butang berlabel di bawah.
@Composable
private fun InfoCard(
    phone: Phone,
    mood: Mood,
    ringer: Int,
    torch: Boolean,
    clockOn: Boolean,
    onPoke: () -> Unit,
    onActivity: () -> Unit,
    onMic: () -> Unit,
    onTimer: () -> Unit
) {
    val ctx = LocalContext.current
    val view = LocalView.current
    var st by remember { mutableStateOf(Stats()) }
    LaunchedEffect(Unit) {
        while (true) {
            st = withContext(Dispatchers.IO) { readStats(ctx) }
            delay(3000L)
        }
    }
    val ck by Clock.state
    val md by Bus.media
    rememberTick(if (ck != null) 1000L else 30_000L)
    val now = System.currentTimeMillis()
    val time = DateFormat.format(if (DateFormat.is24HourFormat(ctx)) "HH:mm" else "h:mm", now).toString()
    val date = DateFormat.format("EEE, d MMM", now).toString()
    val ramF = if (st.ramTotal > 0f) st.ramUsed / st.ramTotal else 0f
    val say = mochiSays(phone, mood, ringer, torch, ck, md)
    val mc = moodColor(mood)
    val jump = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    val glowA by rememberInfiniteTransition(label = "rg").animateFloat(
        initialValue = 0.16f,
        targetValue = 0.3f,
        animationSpec = infiniteRepeatable(tween(1600), RepeatMode.Reverse),
        label = "rgA"
    )
    Column(
        Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row {
            Column(Modifier.width(100.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier
                        .size(100.dp)
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onTap = {
                                    onPoke()
                                    scope.launch {
                                        jump.animateTo(1.14f, spring(0.5f, 900f))
                                        jump.animateTo(1f, spring(0.45f, 300f))
                                    }
                                },
                                onLongPress = {
                                    buzz(view, Bus.haptic.value, true)
                                    try {
                                        ctx.startActivity(
                                            Intent(ctx, MainActivity::class.java)
                                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        )
                                    } catch (e: Exception) {
                                    }
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(Modifier.size(100.dp)) {
                        drawCircle(Brush.radialGradient(listOf(mc.copy(alpha = glowA), Color.Transparent)), size.minDimension / 2f)
                    }
                    Box(
                        Modifier.graphicsLayer {
                            scaleX = jump.value
                            scaleY = jump.value
                            rotationZ = (jump.value - 1f) * 40f
                        }
                    ) {
                        ListenRobot(mood, 88.dp, phone.tilt)
                    }
                }
                Text(
                    L.mood(mood),
                    color = mc,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(time, color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, style = Tnum)
                        Text(date, color = Sub, fontSize = 11.sp, maxLines = 1)
                    }
                    Column(Modifier.width(96.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        MiniBar(L.t("bat_short"), phone.battery / 100f, "${phone.battery}", if (phone.battery <= 15 && !phone.charging) Red else Mint)
                        MiniBar(L.t("ram"), ramF, if (st.ramTotal > 0f) "${(ramF * 100f).toInt()}" else "--", Color(0xFFB9A7FF))
                    }
                }
                Spacer(Modifier.height(10.dp))
                AnimatedContent(
                    targetState = say,
                    transitionSpec = {
                        (fadeIn(tween(220)) + scaleIn(spring(0.8f, 400f), initialScale = 0.96f, transformOrigin = TransformOrigin(0f, 0f)))
                            .togetherWith(fadeOut(tween(120)))
                    },
                    label = "say"
                ) { text ->
                    Text(
                        text,
                        color = Color.White,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(4.dp, 16.dp, 16.dp, 16.dp))
                            .background(if (mood == Mood.GIGGLE || mood == Mood.HAPPY) Mint.copy(alpha = 0.16f) else Color(0xFF1A1D24))
                            .padding(horizontal = 12.dp, vertical = 9.dp)
                    )
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PillTile(Modifier.weight(1f), "torch", L.t("tile_torch"), torch, Color(0xFFFFB547)) {
                setTorch(ctx, !torch)
                onActivity()
            }
            PillTile(
                Modifier.weight(1f),
                if (ringer == 2) "bell" else if (ringer == 1) "vib" else "mute",
                if (ringer == 2) L.t("ringer_normal") else if (ringer == 1) L.t("ringer_vibrate") else L.t("ringer_silent"),
                ringer != 2,
                Mint
            ) {
                cycleRinger(ctx)
                onActivity()
            }
            val c = ck
            PillTile(
                Modifier.weight(1f),
                "timer",
                if (c != null) clockText(c.shown(), c.kind == 1) else L.t("timer"),
                clockOn,
                Orange
            ) { onTimer() }
            PillTile(Modifier.weight(1f), "mic", L.t("reply_voice"), false, Color(0xFFB9A7FF)) { onMic() }
        }
    }
}

@Composable
private fun MiniBar(label: String, frac: Float, value: String, color: Color) {
    val f by animateFloatAsState(frac.coerceIn(0f, 1f), tween(700), label = "mb")
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Sub, fontSize = 10.sp, maxLines = 1, modifier = Modifier.width(26.dp))
        Box(
            Modifier
                .weight(1f)
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(color.copy(alpha = 0.18f))
        ) {
            Box(
                Modifier
                    .fillMaxWidth(f)
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(color)
            )
        }
        Spacer(Modifier.width(6.dp))
        Text(value, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, style = Tnum)
    }
}

// Butang pil berlabel: bertukar warna bila hidup.
@Composable
private fun PillTile(modifier: Modifier, kind: String, label: String, on: Boolean, color: Color, onClick: () -> Unit) {
    val bg by animateColorAsState(if (on) color else Color(0xFF1C1E24), tween(220), label = "ptb")
    val fg by animateColorAsState(if (on) Color(0xFF0A0B0E) else Color(0xFFE6E8EC), tween(220), label = "ptf")
    val press = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    Row(
        modifier
            .height(44.dp)
            .graphicsLayer {
                scaleX = press.value
                scaleY = press.value
            }
            .clip(RoundedCornerShape(22.dp))
            .background(bg)
            .clickable {
                scope.launch {
                    press.animateTo(0.93f, tween(70))
                    press.animateTo(1f, spring(0.5f, 500f))
                }
                onClick()
            }
            .padding(horizontal = 6.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Ico(kind, fg, 16.dp)
        Spacer(Modifier.width(5.dp))
        Text(label, color = fg, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, style = Tnum)
    }
}

@Composable
private fun StatRow(label: String, value: String, frac: Float, color: Color) {
    val f by animateFloatAsState(frac.coerceIn(0f, 1f), tween(500), label = "stat")
    Column {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(label, color = Sub, fontSize = 11.sp, maxLines = 1, modifier = Modifier.weight(1f))
            Text(value, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
        Spacer(Modifier.height(4.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Color.White.copy(alpha = 0.1f))
        ) {
            Box(
                Modifier
                    .fillMaxWidth(f)
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(color)
            )
        }
    }
}

@Composable
private fun QuickBtn(kind: String, on: Boolean, onClick: () -> Unit) {
    val bg by animateColorAsState(if (on) Mint else Btn, tween(200), label = "qb")
    Box(
        Modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(bg)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Ico(kind, if (on) Color.Black else Color.White, 21.dp)
    }
}

@Composable
private fun RoundBtn(kind: String, bg: Color, fg: Color, d: Dp, onClick: () -> Unit) {
    Box(
        Modifier
            .size(d)
            .clip(CircleShape)
            .background(bg)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Ico(kind, fg, d * 0.48f)
    }
}

private fun mmss(ms: Long): String {
    val s = (ms / 1000L).coerceAtLeast(0L)
    return String.format(Locale.US, "%d:%02d", s / 60L, s % 60L)
}

@Composable
private fun MusicLayout(md: Media, mood: Mood, tilt: Float, onActivity: () -> Unit) {
    val accent = Color(md.accent)
    val art = remember(md.art) { md.art?.asImageBitmap() }
    var now by remember { mutableStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(md.playing) {
        while (md.playing) {
            now = SystemClock.elapsedRealtime()
            delay(500L)
        }
    }
    val pos = if (md.playing) md.position + ((now - md.posTime) * md.speed).toLong() else md.position
    val frac = if (md.duration > 0L) (pos.toFloat() / md.duration.toFloat()).coerceIn(0f, 1f) else 0f
    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (art != null) {
                Image(
                    art,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(58.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
            } else {
                Robot(mood, 48.dp, tilt = tilt)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    md.title,
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(md.artist, color = Sub, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(md.app, color = Sub.copy(alpha = 0.7f), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(10.dp))
            Equalizer(md.playing, 24.dp, accent)
        }
        if (md.duration > 0L) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(mmss(pos), color = Sub, fontSize = 11.sp, style = Tnum)
                Spacer(Modifier.width(8.dp))
                Box(
                    Modifier
                        .weight(1f)
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color.White.copy(alpha = 0.18f))
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(frac)
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color.White)
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text("-" + mmss(md.duration - pos), color = Sub, fontSize = 11.sp, style = Tnum)
            }
        }
        Box(Modifier.fillMaxWidth()) {
            if (art != null) {
                Robot(mood, 36.dp, Modifier.align(Alignment.CenterStart), tilt)
            }
            Row(
                Modifier.align(Alignment.Center),
                horizontalArrangement = Arrangement.spacedBy(22.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MediaBtn("prev", false) {
                    Bus.mediaPrev()
                    onActivity()
                }
                MediaBtn(if (md.playing) "pause" else "play", true) {
                    Bus.mediaToggle()
                    onActivity()
                }
                MediaBtn("next", false) {
                    Bus.mediaNext()
                    onActivity()
                }
            }
        }
    }
}

@Composable
private fun MediaBtn(kind: String, big: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(if (big) 48.dp else 42.dp)
            .clip(CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Ico(kind, Color.White, if (big) 32.dp else 26.dp)
    }
}

@Composable
private fun PillBtn(label: String, primary: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(18.dp))
            .background(if (primary) Mint else Btn)
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Text(
            label,
            color = if (primary) Color.Black else Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
private fun ColorBtn(label: String, bg: Color, fg: Color, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .clip(RoundedCornerShape(22.dp))
            .background(bg)
            .clickable { onClick() }
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = fg, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
private fun Equalizer(playing: Boolean, hh: Dp, color: Color) {
    val t = rememberInfiniteTransition(label = "eq")
    Row(
        Modifier.height(hh),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 0 until 4) {
            val f by t.animateFloat(
                initialValue = 0.25f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(300 + i * 90), RepeatMode.Reverse),
                label = "eq$i"
            )
            Box(
                Modifier
                    .width(3.dp)
                    .height(hh * (if (playing) f else 0.25f))
                    .clip(RoundedCornerShape(2.dp))
                    .background(color)
            )
        }
    }
}

@Composable
private fun ChargeLayout(battery: Int, mood: Mood) {
    Row(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Robot(mood, 46.dp)
        Spacer(Modifier.width(12.dp))
        Text(
            if (battery >= 100) L.t("full") else L.t("charging"),
            color = Color.White,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            modifier = Modifier.weight(1f)
        )
        Text("$battery%", color = Green, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, style = Tnum)
        Spacer(Modifier.width(10.dp))
        BatteryGlyph(battery, Green)
    }
}

@Composable
private fun BatteryGlyph(pct: Int, color: Color) {
    val f by animateFloatAsState(pct.coerceIn(0, 100) / 100f, tween(800), label = "bat")
    Canvas(Modifier.size(46.dp, 22.dp)) {
        val nub = this.size.width * 0.07f
        val bodyW = this.size.width - nub - 2f
        val sw = 1.6.dp.toPx()
        val edge = Color.White.copy(alpha = 0.45f)
        drawRoundRect(
            edge,
            Offset(sw / 2f, sw / 2f),
            Size(bodyW - sw, this.size.height - sw),
            CornerRadius(6.dp.toPx()),
            style = Stroke(sw)
        )
        val pad = 3.dp.toPx()
        drawRoundRect(
            color,
            Offset(pad, pad),
            Size((bodyW - 2f * pad) * f, this.size.height - 2f * pad),
            CornerRadius(3.5.dp.toPx())
        )
        drawRoundRect(
            edge,
            Offset(bodyW + 1f, this.size.height * 0.32f),
            Size(nub, this.size.height * 0.36f),
            CornerRadius(2.dp.toPx())
        )
    }
}

@Composable
private fun ChargeRing(pct: Int, d: Dp) {
    val sweep by animateFloatAsState(pct.coerceIn(0, 100) * 3.6f, tween(800), label = "ring")
    val glow by rememberInfiniteTransition(label = "glow").animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
        label = "glowValue"
    )
    Box(Modifier.size(d), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val sw = this.size.minDimension * 0.12f
            val inset = sw / 2f
            val box = Size(this.size.width - sw, this.size.height - sw)
            drawArc(
                Color.White.copy(alpha = 0.12f),
                0f,
                360f,
                false,
                Offset(inset, inset),
                box,
                style = Stroke(sw)
            )
            drawArc(
                Green,
                -90f,
                sweep,
                false,
                Offset(inset, inset),
                box,
                style = Stroke(sw, cap = StrokeCap.Round)
            )
        }
        Ico("bolt", Color(0xFFFFD60A).copy(alpha = glow), d * 0.42f)
    }
}

// Flash ringkas gaya iOS (mod senyap, fon kepala, Jangan Ganggu, bateri lemah, pemasa tamat).
@Composable
private fun FlashLayout(f: Flash, mood: Mood, hgt: Float) {
    val col = flashColor(f.mood)
    Row(
        Modifier
            .fillMaxSize()
            .padding(start = 8.dp, end = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MochiEyes(mood, hgt.toInt(), 0f)
        Spacer(Modifier.width(8.dp))
        if (f.icon.isNotEmpty()) {
            Ico(f.icon, col, 18.dp)
            Spacer(Modifier.width(6.dp))
        }
        Text(
            f.title,
            color = Color.White,
            fontSize = 13.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(6.dp))
        Text(f.sub, color = col, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
    }
}

@Composable
private fun AppIcon(pkg: String, d: Dp, fallback: @Composable () -> Unit) {
    val ctx = LocalContext.current
    val img = remember(pkg) {
        try {
            ctx.packageManager.getApplicationIcon(pkg).toBitmap(96, 96).asImageBitmap()
        } catch (e: Exception) {
            null
        }
    }
    if (img != null) {
        Image(
            img,
            contentDescription = null,
            modifier = Modifier
                .size(d)
                .clip(RoundedCornerShape(d * 0.27f))
        )
    } else {
        fallback()
    }
}

// Banner notifikasi gaya iOS: ikon app, nama app, tajuk tebal, teks, robot kecil mengintai.
@Composable
private fun NoteLayout(n: Note, mood: Mood, tilt: Float, onVoice: () -> Unit, onText: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.Top) {
            AppIcon(n.pkg, 44.dp) {
                Box(
                    Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Btn),
                    contentAlignment = Alignment.Center
                ) {
                    Ico("chat", Color.White, 24.dp)
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        n.app,
                        color = Sub,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(L.t("now"), color = Sub, fontSize = 12.sp, maxLines = 1)
                }
                Text(
                    n.title,
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    n.text,
                    color = Color(0xFFD1D1D6),
                    fontSize = 14.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            ListenRobot(mood, 30.dp, tilt)
        }
        if (n.reply != null) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ColorBtn(L.t("reply_voice"), Mint, Color.Black, Modifier.weight(1f)) { onVoice() }
                ColorBtn(L.t("reply_text"), Btn, Color.White, Modifier.weight(1f)) { onText() }
            }
        }
    }
}

private fun tail(s: String, n: Int = 90): String {
    return if (s.length <= n) s else "…" + s.takeLast(n)
}

@Composable
private fun VoiceInfo(voice: Voice, text: String, reply: Note?, onSend: () -> Unit, onCancel: () -> Unit) {
    val head = if (voice == Voice.LISTENING) {
        if (reply != null) L.t("reply_to", reply.title) else L.t("listening")
    } else if (voice == Voice.RESULT) {
        L.t("said")
    } else if (voice == Voice.SENT) {
        L.t("sent")
    } else {
        L.t("failed")
    }
    Column {
        Text(head, color = Sub, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (voice == Voice.LISTENING && text.isEmpty()) {
            Bars()
        } else {
            Text(tail(text), color = Color.White, fontSize = 15.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
        }
        if (voice == Voice.LISTENING) {
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PillBtn(L.t("cancel"), false) { onCancel() }
                PillBtn(if (reply != null) L.t("send") else L.t("done"), true) { onSend() }
            }
        }
    }
}

// Panggilan masuk gaya iOS: avatar robot, nama, butang bulat merah (tolak) & hijau (angkat).
@Composable
private fun CallLayout(c: CallInfo, mood: Mood, tilt: Float) {
    val ctx = LocalContext.current
    Row(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(Color(0xFF1C1C1E)),
            contentAlignment = Alignment.Center
        ) {
            Robot(mood, 42.dp, tilt = tilt)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(L.t("call_incoming"), color = Sub, fontSize = 12.sp, maxLines = 1)
            Text(
                c.name,
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (c.decline != null) {
            RoundBtn("hangup", Red, Color.White, 50.dp) { firePending(ctx, c.decline) }
            Spacer(Modifier.width(12.dp))
        }
        RoundBtn("phone", Green, Color.White, 50.dp) { firePending(ctx, c.answer ?: c.open) }
    }
}

// Panggilan sedang berjalan: masa hijau + butang tamat.
@Composable
private fun LiveCallLayout(lc: LiveCall, mood: Mood, tilt: Float) {
    val ctx = LocalContext.current
    Row(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(Green.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Robot(mood, 42.dp, tilt = tilt)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(L.t("call_ongoing"), color = Green, fontSize = 12.sp, maxLines = 1)
            Text(
                lc.name,
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        CallTime(lc, 17.sp)
        Spacer(Modifier.width(12.dp))
        if (lc.hangup != null) {
            RoundBtn("hangup", Red, Color.White, 46.dp) { firePending(ctx, lc.hangup) }
        } else {
            RoundBtn("phone", Btn, Color.White, 46.dp) { firePending(ctx, lc.open) }
        }
    }
}

// Pemasa / jam randik yang sedang berjalan.
@Composable
private fun ClockLayout(ck: ClockState, onActivity: () -> Unit, onStop: () -> Unit) {
    Row(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ClockGlyph(ck, 52.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(L.t(if (ck.kind == 0) "timer" else "stopwatch"), color = Sub, fontSize = 12.sp, maxLines = 1)
            ClockTime(ck, 28.sp)
        }
        if (ck.kind == 0) {
            RoundBtn("plus", Btn, Color.White, 44.dp) {
                Clock.addMinute()
                onActivity()
            }
            Spacer(Modifier.width(10.dp))
        }
        RoundBtn(if (ck.running) "pause" else "play", Orange.copy(alpha = 0.22f), Orange, 44.dp) {
            Clock.toggle()
            onActivity()
        }
        Spacer(Modifier.width(10.dp))
        RoundBtn("close", Btn, Color.White, 44.dp) { onStop() }
    }
}

// Pilih tempoh pemasa (atau mula jam randik).
@Composable
private fun PickLayout(onPick: (Long) -> Unit, onStopwatch: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Ico("timer", Orange, 22.dp)
            Spacer(Modifier.width(8.dp))
            Text(
                L.t("pick_timer"),
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                modifier = Modifier.weight(1f)
            )
            Row(
                Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(Btn)
                    .clickable { onStopwatch() }
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Ico("stopwatch", Color.White, 16.dp)
                Spacer(Modifier.width(6.dp))
                Text(L.t("stopwatch"), color = Color.White, fontSize = 13.sp, maxLines = 1)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (mins in listOf(1, 3, 5, 10, 15, 30)) {
                Box(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Orange.copy(alpha = 0.18f))
                        .clickable { onPick(mins * 60_000L) }
                        .padding(vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        L.t("min_short", mins.toString()),
                        color = Orange,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Composable
private fun FaceIdLayout() {
    val p = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        p.animateTo(1f, tween(1500, easing = LinearEasing))
    }
    val ok = p.value > 0.62f
    Column(
        Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(Modifier.size(92.dp), contentAlignment = Alignment.Center) {
            Robot(if (ok) Mood.HAPPY else Mood.NEUTRAL, 62.dp)
            Canvas(Modifier.fillMaxSize()) {
                val w = this.size.width
                val h = this.size.height
                val m = w * 0.04f
                val len = w * 0.26f
                val sw = w * 0.05f
                val col = if (ok) Green else Color.White

                fun corner(x: Float, y: Float, dx: Float, dy: Float) {
                    drawLine(col, Offset(x, y), Offset(x + dx * len, y), strokeWidth = sw, cap = StrokeCap.Round)
                    drawLine(col, Offset(x, y), Offset(x, y + dy * len), strokeWidth = sw, cap = StrokeCap.Round)
                }

                corner(m, m, 1f, 1f)
                corner(w - m, m, -1f, 1f)
                corner(m, h - m, 1f, -1f)
                corner(w - m, h - m, -1f, -1f)
                if (!ok) {
                    val t = p.value / 0.62f
                    val tri = abs((t * 2f) % 2f - 1f)
                    val y = m * 2f + (h - 4f * m) * tri
                    drawLine(
                        Mint.copy(alpha = 0.9f),
                        Offset(m * 3f, y),
                        Offset(w - m * 3f, y),
                        strokeWidth = sw * 0.7f,
                        cap = StrokeCap.Round
                    )
                } else {
                    val k = ((p.value - 0.62f) / 0.38f).coerceIn(0f, 1f)
                    val cx = w * 0.8f
                    val cy = h * 0.8f
                    drawCircle(Green, w * 0.17f * k, Offset(cx, cy))
                    val f1 = (k * 2f).coerceIn(0f, 1f)
                    val f2 = (k * 2f - 1f).coerceIn(0f, 1f)
                    val ax = cx - w * 0.08f
                    val ay = cy
                    val bx = cx - w * 0.02f
                    val byy = cy + w * 0.06f
                    val ex = cx + w * 0.09f
                    val ey = cy - w * 0.06f
                    drawLine(
                        Color.Black,
                        Offset(ax, ay),
                        Offset(ax + (bx - ax) * f1, ay + (byy - ay) * f1),
                        strokeWidth = sw * 0.8f,
                        cap = StrokeCap.Round
                    )
                    if (f2 > 0f) {
                        drawLine(
                            Color.Black,
                            Offset(bx, byy),
                            Offset(bx + (ex - bx) * f2, byy + (ey - byy) * f2),
                            strokeWidth = sw * 0.8f,
                            cap = StrokeCap.Round
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            if (ok) L.t("faceid_ok") else L.t("faceid_scan"),
            color = Color.White,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
private fun Bars() {
    val lvl by Bus.level
    val t = rememberInfiniteTransition(label = "bars")
    Row(
        Modifier.height(24.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 0 until 9) {
            val f by t.animateFloat(
                initialValue = 0.2f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(360 + i * 55), RepeatMode.Reverse),
                label = "bar$i"
            )
            Box(
                Modifier
                    .width(3.dp)
                    .height((22 * f * (0.35f + 0.65f * lvl)).dp)
                    .background(Mint, RoundedCornerShape(2.dp))
            )
        }
    }
}
