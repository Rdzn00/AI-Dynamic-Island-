package com.aiisland.app

import android.content.Intent
import android.os.SystemClock
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import kotlin.math.abs
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class Mode { SMALL, INFO, NOTE, VOICE, MUSIC, CHARGE, FLASH, CALL, FACE }

private val Soft = Color(0xFF9AA3B2)
private val Mint = Color(0xFF7CF0C8)

// Gaya bounce: 0 = lembut, 1 = kenyal, 2 = jelly
private fun bounceDamping(style: Int): Float = when (style) {
    0 -> 0.82f
    2 -> 0.5f
    else -> 0.62f
}

private fun bounceStiffness(style: Int): Float = when (style) {
    0 -> 380f
    2 -> 260f
    else -> 400f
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
    val view = LocalView.current
    val ctx = LocalContext.current
    val screenW = LocalConfiguration.current.screenWidthDp.toFloat()
    val scope = rememberCoroutineScope()
    val dragX = remember { Animatable(0f) }
    val dragY = remember { Animatable(0f) }
    val note by Bus.note
    val replyTo by Bus.replyTo
    val flash by Bus.flash
    val call by Bus.call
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

    fun close() {
        open = false
        chargeShow = false
        faceShow = false
        forceInfo = false
        Bus.note.value = null
        Bus.replyTo.value = null
        Bus.flash.value = null
        Bus.stopVoice()
        Bus.voice.value = Voice.IDLE
    }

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
    LaunchedEffect(note?.id) {
        if (note != null) {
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
        if (mseen && md != null && md.playing && md.title.isNotEmpty()) {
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
        } else if (seen) {
            chargeShow = true
            open = true
            activity += 1
            delay(4500L)
            chargeShow = false
            if (idle() && Bus.flash.value == null) close()
        }
        seen = true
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
    val md = media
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
        md != null && !forceInfo -> Mode.MUSIC
        else -> Mode.INFO
    }

    // Saiz asas (dp) kandungan setiap mod. Kad sebenar = saiz asas x skala kad.
    val bw = when (mode) {
        Mode.SMALL -> pw.toFloat()
        Mode.INFO -> 340f
        Mode.NOTE -> 340f
        Mode.VOICE -> 340f
        Mode.MUSIC -> 340f
        Mode.CHARGE -> 300f
        Mode.FLASH -> 300f
        Mode.CALL -> 340f
        Mode.FACE -> 240f
    }
    val bh = when (mode) {
        Mode.SMALL -> ph.toFloat()
        Mode.INFO -> 152f
        Mode.NOTE -> 116f
        Mode.VOICE -> if (voice == Voice.LISTENING) 156f else 104f
        Mode.MUSIC -> 184f
        Mode.CHARGE -> 96f
        Mode.FLASH -> 82f
        Mode.CALL -> 146f
        Mode.FACE -> 92f
    }
    val k = if (mode == Mode.SMALL) 1f else minOf(cardPct / 100f, (screenW - 16f) / bw)
    val tw = if (mode == Mode.SMALL) bw else maxOf(bw * k, pw + 50f)
    val th = bh * k
    val tr = if (mode == Mode.SMALL) ph / 2f else 30f * k

    val dpSpec = spring<Dp>(bounceDamping(bounce), bounceStiffness(bounce))
    val wA by animateDpAsState(tw.dp, dpSpec, label = "w")
    val hA by animateDpAsState(th.dp, dpSpec, label = "h")
    val rA by animateDpAsState(tr.dp, dpSpec, label = "r")
    val wd = maxOf(wA.value, 24f)
    val hd = maxOf(hA.value, 16f)
    val rd = maxOf(rA.value, 0f)

    // Seberapa "terbuka" kad (0 = kapsul, 1 = kad penuh). Kandungan ikut saiz kad.
    val ref = remember { floatArrayOf(300f) }
    if (mode != Mode.SMALL) ref[0] = maxOf(tw, pw + 60f)
    val e = ((wd - pw) / maxOf(ref[0] - pw, 40f)).coerceIn(0f, 1f)
    val pillAlpha = (1f - e / 0.28f).coerceIn(0f, 1f)
    val bigAlpha = ((e - 0.18f) / 0.4f).coerceIn(0f, 1f)
    val fit = minOf(wd / bw, hd / bh).coerceIn(0.3f, 1.5f)

    var boxMod = Modifier
        .size(wd.dp, hd.dp)
        .graphicsLayer {
            translationX = dragX.value
            translationY = dragY.value
            alpha = 1f - (abs(dragX.value) / 700f + abs(dragY.value) / 400f).coerceIn(0f, 0.7f)
        }
        .clip(RoundedCornerShape(rd.dp))
        .background(Color.Black)
    if (mode == Mode.MUSIC && md != null) {
        boxMod = boxMod.background(
            Brush.horizontalGradient(listOf(Color(md.accent).copy(alpha = 0.35f), Color.Black))
        )
    }

    Box(
        boxMod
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
                            open = true
                            activity += 1
                            poke()
                        }
                    },
                    onLongPress = {
                        if (Bus.call.value == null) {
                            buzz(view, Bus.haptic.value, true)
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
                    onDragEnd = {
                        scope.launch {
                            val far = abs(dragX.value) > 140f || dragY.value < -90f
                            if (far && open && Bus.call.value == null) {
                                val n = Bus.note.value
                                if (n != null) Bus.dismissNote(n)
                                close()
                                dragX.snapTo(0f)
                                dragY.snapTo(0f)
                            } else {
                                dragX.animateTo(0f, spring())
                                dragY.animateTo(0f, spring())
                            }
                        }
                    },
                    onDragCancel = {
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
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        // Kapsul kecil: pudar bila kad mengembang.
        if (pillAlpha > 0f) {
            Box(
                Modifier
                    .requiredSize(pw.dp, ph.dp)
                    .graphicsLayer { alpha = pillAlpha }
            ) {
                Box(
                    Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 8.dp)
                ) {
                    Robot(mood, (ph * 0.74f).dp, tilt = phone.tilt)
                }
                if (md != null && md.playing) {
                    Box(
                        Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 18.dp)
                    ) {
                        Equalizer(true, 14.dp, Color(md.accent))
                    }
                } else if (phone.charging) {
                    Box(
                        Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 14.dp)
                    ) {
                        ChargeRing(phone.battery, 20.dp)
                    }
                } else if (mood == Mood.SLEEP) {
                    val za by rememberInfiniteTransition(label = "z").animateFloat(
                        initialValue = 0.3f,
                        targetValue = 1f,
                        animationSpec = infiniteRepeatable(tween(1200), RepeatMode.Reverse),
                        label = "za"
                    )
                    Text(
                        "zZz",
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 14.dp),
                        color = Soft.copy(alpha = za),
                        fontSize = 13.sp,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
        // Kad besar: dilukis pada saiz asas, kemudian diskalakan seiring kad (liquid).
        if (mode != Mode.SMALL) {
            Box(
                Modifier
                    .requiredSize(bw.dp, bh.dp)
                    .graphicsLayer {
                        scaleX = fit
                        scaleY = fit
                        alpha = bigAlpha
                    }
            ) {
                if (mode == Mode.MUSIC && md != null) {
                    MusicLayout(md, mood, phone.tilt) { activity += 1 }
                } else if (mode == Mode.CHARGE) {
                    ChargeLayout(phone.battery, mood)
                } else if (mode == Mode.CALL && cl != null) {
                    CallLayout(cl, mood, phone.tilt)
                } else if (mode == Mode.FACE) {
                    FaceIdLayout()
                } else if (mode == Mode.INFO) {
                    InfoCard(
                        phone,
                        mood,
                        ringer,
                        torch,
                        { poke() },
                        { activity += 1 },
                        {
                            Bus.note.value = null
                            Bus.replyTo.value = null
                            Bus.startVoice()
                            activity += 1
                        }
                    )
                } else {
                    Row(
                        Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ListenRobot(mood, 54.dp, phone.tilt)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            if (mode == Mode.NOTE && cur != null) {
                                NoteInfo(cur)
                            } else if (mode == Mode.VOICE) {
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
                            } else if (mode == Mode.FLASH && fl != null) {
                                FlashInfo(fl)
                            } else {
                                InfoText(phone, mood)
                            }
                        }
                        if (mode == Mode.NOTE && cur != null && cur.reply != null) {
                            Spacer(Modifier.width(10.dp))
                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                MiniBtn(L.t("reply_voice"), true) {
                                    Bus.replyTo.value = cur
                                    Bus.startVoice()
                                    activity += 1
                                }
                                MiniBtn(L.t("reply_text"), false) {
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
                            }
                        }
                    }
                }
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

@Composable
private fun InfoCard(
    phone: Phone,
    mood: Mood,
    ringer: Int,
    torch: Boolean,
    onPoke: () -> Unit,
    onActivity: () -> Unit,
    onMic: () -> Unit
) {
    val ctx = LocalContext.current
    var st by remember { mutableStateOf(Stats()) }
    LaunchedEffect(Unit) {
        while (true) {
            st = withContext(Dispatchers.IO) { readStats(ctx) }
            delay(3000L)
        }
    }
    val ramF = if (st.ramTotal > 0f) st.ramUsed / st.ramTotal else 0f
    val low = phone.battery <= 15 && !phone.charging
    Row(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            Modifier.width(86.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color.White.copy(alpha = 0.07f))
                    .pointerInput(Unit) {
                        detectTapGestures(onTap = { onPoke() })
                    },
                contentAlignment = Alignment.Center
            ) {
                Robot(mood, 60.dp, tilt = phone.tilt)
            }
            Spacer(Modifier.height(6.dp))
            Text(L.t("mode_active"), color = Soft, fontSize = 10.sp, maxLines = 1)
            Text(
                L.mood(mood),
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(
            Modifier
                .weight(1f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            StatRow(
                L.t("battery"),
                "${phone.battery}%" + if (phone.charging) " ⚡" else "",
                phone.battery / 100f,
                if (low) Color(0xFFFF5A5F) else Mint
            )
            StatRow(
                L.t("ram"),
                if (st.ramTotal > 0f) "${(ramF * 100f).toInt()}%" else "--",
                ramF,
                Color(0xFFA78BFA)
            )
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                QuickBtn("torch", torch) {
                    setTorch(ctx, !torch)
                    onActivity()
                }
                QuickBtn(if (ringer == 2) "bell" else if (ringer == 1) "vib" else "mute", ringer != 2) {
                    cycleRinger(ctx)
                    onActivity()
                }
                QuickBtn("mic", false) {
                    onMic()
                }
                QuickBtn("app", false) {
                    try {
                        ctx.startActivity(
                            Intent(ctx, MainActivity::class.java)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    } catch (e: Exception) {
                    }
                    onActivity()
                }
            }
        }
    }
}

@Composable
private fun StatRow(label: String, value: String, frac: Float, color: Color) {
    val f by animateFloatAsState(frac.coerceIn(0f, 1f), tween(500), label = "stat")
    Column {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(label, color = Soft, fontSize = 12.sp, maxLines = 1, modifier = Modifier.weight(1f))
            Text(value, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
        Spacer(Modifier.height(4.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Color.White.copy(alpha = 0.1f))
        ) {
            Box(
                Modifier
                    .fillMaxWidth(f)
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(color)
            )
        }
    }
}

@Composable
private fun QuickBtn(kind: String, on: Boolean, onClick: () -> Unit) {
    val bg by animateColorAsState(if (on) Mint else Color(0xFF2A303B), tween(200), label = "qb")
    Box(
        Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(bg)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Ico(kind, if (on) Color.Black else Color.White, 22.dp)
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
            .padding(horizontal = 16.dp, vertical = 12.dp),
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
                Text(md.app, color = Soft, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(md.title, color = Color.White, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(md.artist, color = Color(0xFFC9D1DB), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(10.dp))
            Equalizer(md.playing, 22.dp, accent)
        }
        if (md.duration > 0L) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(mmss(pos), color = Soft, fontSize = 11.sp)
                Spacer(Modifier.width(8.dp))
                Box(
                    Modifier
                        .weight(1f)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color.White.copy(alpha = 0.15f))
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(frac)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(accent)
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(mmss(md.duration), color = Soft, fontSize = 11.sp)
            }
        }
        Box(Modifier.fillMaxWidth()) {
            if (art != null) {
                Robot(mood, 36.dp, Modifier.align(Alignment.CenterStart), tilt)
            }
            Row(
                Modifier.align(Alignment.Center),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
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
            .size(if (big) 50.dp else 44.dp)
            .clip(CircleShape)
            .background(if (big) Color.White else Color.Transparent)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Ico(kind, if (big) Color.Black else Color.White, if (big) 26.dp else 24.dp)
    }
}

@Composable
private fun PillBtn(label: String, primary: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(18.dp))
            .background(if (primary) Mint else Color(0xFF2A303B))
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
private fun MiniBtn(label: String, primary: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .widthIn(min = 68.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (primary) Mint else Color(0xFF2A303B))
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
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
            .clip(RoundedCornerShape(24.dp))
            .background(bg)
            .clickable { onClick() }
            .padding(vertical = 12.dp),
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
        verticalAlignment = Alignment.Bottom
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
        Robot(mood, 52.dp)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(if (battery >= 100) L.t("full") else L.t("charging"), color = Soft, fontSize = 13.sp)
            Text("$battery%", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.SemiBold)
        }
        ChargeRing(battery, 58.dp)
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
                Mint,
                -90f,
                sweep,
                false,
                Offset(inset, inset),
                box,
                style = Stroke(sw, cap = StrokeCap.Round)
            )
        }
        Ico("bolt", Color(0xFFFFB454).copy(alpha = glow), d * 0.42f)
    }
}

@Composable
private fun FlashInfo(f: Flash) {
    Column {
        Text(f.sub, color = Soft, fontSize = 12.sp, maxLines = 1)
        Text(f.title, color = Color.White, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun InfoText(phone: Phone, mood: Mood) {
    Column {
        Text(
            "${phone.battery}%" + if (phone.charging) " · " + L.t("charge_suffix") else "",
            color = Soft,
            fontSize = 12.sp,
            maxLines = 1,
            softWrap = false
        )
        Text(L.mood(mood), color = Color.White, fontSize = 16.sp, maxLines = 1, softWrap = false)
    }
}

@Composable
private fun NoteInfo(n: Note) {
    Column {
        Text(n.app, color = Soft, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(n.title, color = Color.White, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(n.text, color = Color(0xFFC9D1DB), fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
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
        Text(head, color = Soft, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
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

@Composable
private fun CallLayout(c: CallInfo, mood: Mood, tilt: Float) {
    val ctx = LocalContext.current
    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Robot(mood, 48.dp, tilt = tilt)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(L.t("call_incoming"), color = Soft, fontSize = 12.sp, maxLines = 1)
                Text(
                    c.name,
                    color = Color.White,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (c.decline != null) {
                ColorBtn(L.t("call_reject"), Color(0xFFFF5A5F), Color.White, Modifier.weight(1f)) {
                    firePending(ctx, c.decline)
                }
            }
            if (c.answer != null) {
                ColorBtn(L.t("call_accept"), Color(0xFF34D399), Color.Black, Modifier.weight(1f)) {
                    firePending(ctx, c.answer)
                }
            } else {
                ColorBtn(L.t("call_open"), Color(0xFF34D399), Color.Black, Modifier.weight(1f)) {
                    firePending(ctx, c.open)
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
    Row(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(62.dp), contentAlignment = Alignment.Center) {
            Robot(if (ok) Mood.HAPPY else Mood.NEUTRAL, 44.dp)
            Canvas(Modifier.fillMaxSize()) {
                val w = this.size.width
                val h = this.size.height
                val m = w * 0.04f
                val len = w * 0.26f
                val sw = w * 0.055f
                val col = if (ok) Mint else Color.White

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
                    drawCircle(Mint, w * 0.17f * k, Offset(cx, cy))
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
        Spacer(Modifier.width(14.dp))
        Column {
            Text(L.t("faceid_title"), color = Soft, fontSize = 12.sp, maxLines = 1)
            Text(
                if (ok) L.t("faceid_ok") else L.t("faceid_scan"),
                color = Color.White,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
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
