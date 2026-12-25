package com.aiisland.app

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.graphics.drawable.toBitmap
import java.util.Calendar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// Palet reka bentuk v1.0: grafit gelap, kad lembut, aksen mint.
object K {
    val Bg = Color(0xFF08090C)
    val Card = Color(0xFF121419)
    val Card2 = Color(0xFF1B1E25)
    val Line = Color(0x0FFFFFFF)
    val Text = Color(0xFFF4F5F7)
    val Sub = Color(0xFF9097A3)
    val Mint = Color(0xFF7CF0C8)
    val Lilac = Color(0xFFB9A7FF)
    val Sky = Color(0xFF6CCBFF)
    val Amber = Color(0xFFFFB547)
    val Orange = Color(0xFFFF9F0A)
    val Coral = Color(0xFFFF7A6B)
    val Green = Color(0xFF34C77B)
    val Red = Color(0xFFFF453A)
}

private val Title = TextStyle(fontSize = 30.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp, color = K.Text)
private val Tnum = TextStyle(fontFeatureSettings = "tnum")

// Kad muncul naik satu-satu bila skrin dibuka.
@Composable
private fun Modifier.rise(i: Int): Modifier {
    val a = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(i * 60L)
        a.animateTo(1f, tween(560, easing = FastOutSlowInEasing))
    }
    return this.graphicsLayer {
        alpha = a.value
        translationY = (1f - a.value) * 36f
        scaleX = 0.98f + 0.02f * a.value
        scaleY = 0.98f + 0.02f * a.value
    }
}

@Composable
private fun Card(modifier: Modifier = Modifier, edge: Color = K.Line, pad: Dp = 16.dp, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(K.Card)
            .border(1.dp, edge, RoundedCornerShape(26.dp))
            .padding(pad),
        content = content
    )
}

@Composable
private fun Label(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(),
        color = K.Sub,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.8.sp,
        modifier = modifier.padding(start = 4.dp, top = 18.dp, bottom = 8.dp)
    )
}

// Suis gaya iOS dengan tombol melantun.
@Composable
fun Toggle(checked: Boolean, onChange: (Boolean) -> Unit) {
    val x by animateDpAsState(if (checked) 20.dp else 0.dp, spring(0.55f, 420f), label = "kx")
    val bg by animateColorAsState(if (checked) K.Green else Color(0xFF2A2D35), tween(220), label = "kb")
    Box(
        Modifier
            .size(52.dp, 32.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .clickable { onChange(!checked) }
    ) {
        Box(
            Modifier
                .offset(x = 3.dp + x, y = 3.dp)
                .size(26.dp)
                .clip(CircleShape)
                .background(Color.White)
        )
    }
}

@Composable
private fun IconTile(kind: String, tint: Color, size: Dp = 40.dp) {
    Box(
        Modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(tint.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center
    ) {
        Ico(kind, tint, size * 0.5f)
    }
}

@Composable
private fun ListRow(
    kind: String,
    tint: Color,
    title: String,
    sub: String,
    subColor: Color = K.Sub,
    top: Boolean = true,
    onClick: (() -> Unit)? = null,
    trailing: @Composable () -> Unit = {}
) {
    Column {
        if (top) Box(Modifier.fillMaxWidth().height(1.dp).background(K.Line))
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 68.dp)
                .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconTile(kind, tint)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = K.Text, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                if (sub.isNotEmpty()) {
                    Text(sub, color = subColor, fontSize = 12.sp, lineHeight = 16.sp, modifier = Modifier.padding(top = 2.dp))
                }
            }
            Spacer(Modifier.width(10.dp))
            trailing()
        }
    }
}

@Composable
private fun Chevron() {
    Canvas(Modifier.size(18.dp)) {
        val s = size.minDimension / 24f
        drawLine(K.Sub, Offset(9f * s, 6f * s), Offset(15f * s, 12f * s), 2.2f * s, StrokeCap.Round)
        drawLine(K.Sub, Offset(15f * s, 12f * s), Offset(9f * s, 18f * s), 2.2f * s, StrokeCap.Round)
    }
}

@Composable
private fun Seg(items: List<String>, sel: Int, light: Boolean = false, onPick: (Int) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (light) K.Card else Color(0xFF0B0C10))
            .padding(4.dp)
    ) {
        items.forEachIndexed { i, label ->
            val on = i == sel
            val bg by animateColorAsState(if (on) (if (light) K.Text else K.Mint) else Color.Transparent, tween(220), label = "seg")
            Box(
                Modifier
                    .weight(1f)
                    .height(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(bg)
                    .clickable { onPick(i) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    label,
                    color = if (on) Color(0xFF08090C) else Color(0xFFC9CDD4),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
        }
    }
}

// Cahaya lembut di sudut skrin (berdenyut perlahan).
@Composable
private fun BoxScope.Glow(color: Color, right: Boolean) {
    val p by rememberInfiniteTransition(label = "glow").animateFloat(
        initialValue = 0.10f,
        targetValue = 0.18f,
        animationSpec = infiniteRepeatable(tween(3000), RepeatMode.Reverse),
        label = "glowA"
    )
    Canvas(
        Modifier
            .align(if (right) Alignment.TopEnd else Alignment.TopStart)
            .offset(x = if (right) 90.dp else (-90).dp, y = (-120).dp)
            .size(320.dp)
    ) {
        drawCircle(Brush.radialGradient(listOf(color.copy(alpha = p), Color.Transparent)), size.minDimension / 2f)
    }
}

@Composable
private fun Screen(glow: Color, right: Boolean, content: @Composable ColumnScope.() -> Unit) {
    Box(Modifier.fillMaxSize()) {
        Glow(glow, right)
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 110.dp),
            content = content
        )
    }
}

private fun greet(): String {
    val h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    return when {
        h < 12 -> L.t("greet_morning")
        h < 15 -> L.t("greet_noon")
        h < 19 -> L.t("greet_evening")
        else -> L.t("greet_night")
    }
}

// ---------------- MENU ----------------

@Composable
fun HomeScreen(svcOn: Boolean, onToggle: (Boolean) -> Unit) {
    val ctx = LocalContext.current
    var s by remember { mutableStateOf(Stats()) }
    LaunchedEffect(Unit) {
        while (true) {
            s = withContext(Dispatchers.IO) { readStats(ctx) }
            delay(2000L)
        }
    }
    val islandOn by Bus.islandOn
    val upd by Updater.state
    val active = svcOn && islandOn
    val ramPct = if (s.ramTotal > 0f) s.ramUsed / s.ramTotal else 0f
    val float by rememberInfiniteTransition(label = "float").animateFloat(
        initialValue = 0f,
        targetValue = -6f,
        animationSpec = infiniteRepeatable(tween(1800), RepeatMode.Reverse),
        label = "floatY"
    )
    Screen(K.Mint, true) {
        Row(Modifier.fillMaxWidth().rise(0), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(greet(), color = K.Sub, fontSize = 13.sp)
                Text("Mochi", style = Title)
            }
            val newV = upd == Updater.St.AVAILABLE
            Text(
                if (newV) L.t("upd_chip") else "v" + Updater.installed(ctx),
                color = if (newV) Color(0xFF05140F) else K.Sub,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(if (newV) K.Mint else K.Card)
                    .border(1.dp, K.Line, RoundedCornerShape(20.dp))
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            )
        }
        Spacer(Modifier.height(16.dp))
        Column(
            Modifier
                .fillMaxWidth()
                .rise(1)
                .clip(RoundedCornerShape(28.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF16231F), K.Card)))
                .border(1.dp, K.Mint.copy(alpha = 0.14f), RoundedCornerShape(28.dp))
                .padding(18.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    val chip = if (!svcOn) L.t("island_disc_chip") else if (islandOn) L.t("island_on_chip") else L.t("island_off_chip")
                    Row(
                        Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background((if (active) K.Mint else K.Amber).copy(alpha = 0.12f))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.size(6.dp).clip(CircleShape).background(if (active) K.Mint else K.Amber))
                        Spacer(Modifier.width(6.dp))
                        Text(chip, color = if (active) K.Mint else K.Amber, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        if (!svcOn) L.t("sub_enable") else if (islandOn) L.t("hero_on") else L.t("hero_off"),
                        color = K.Text,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 26.sp
                    )
                    Text(L.t("mood_now", L.mood(if (active) Mood.RELAXED else Mood.SLEEPY)), color = K.Sub, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
                }
                Box(Modifier.graphicsLayer { translationY = float * density }) {
                    Robot(if (active) Mood.HAPPY else Mood.SLEEPY, 84.dp)
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0x47000000))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(L.t("show_island"), color = K.Text, fontSize = 14.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                Toggle(active, onToggle)
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            RingCard(Modifier.weight(1f).rise(2), L.t("battery"), s.battery / 100f, "${s.battery}", K.Mint, "${s.tempC.toInt()}°C")
            RingCard(Modifier.weight(1f).rise(3), L.t("ram"), ramPct, "${(ramPct * 100f).toInt()}", K.Sky, "${fmt(s.ramUsed)} / ${fmt(s.ramTotal)} GB")
            RingCard(
                Modifier.weight(1f).rise(4),
                "CPU",
                if (s.cpu >= 0) s.cpu / 100f else 0f,
                if (s.cpu >= 0) "${s.cpu}" else "--",
                K.Lilac,
                if (s.cpu >= 0) "${fmt(s.ghz)} GHz" else L.t("cpu_blocked_short")
            )
        }
        Spacer(Modifier.height(12.dp))
        LiveCard(Modifier.rise(5))
    }
}

@Composable
private fun RingCard(modifier: Modifier, label: String, frac: Float, value: String, color: Color, sub: String) {
    val f by animateFloatAsState(frac.coerceIn(0f, 1f), tween(1200, easing = FastOutSlowInEasing), label = "ring")
    Column(
        modifier
            .clip(RoundedCornerShape(22.dp))
            .background(K.Card)
            .border(1.dp, K.Line, RoundedCornerShape(22.dp))
            .padding(vertical = 14.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.size(70.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val sw = 6.dp.toPx()
                val inset = sw / 2f
                val box = Size(size.width - sw, size.height - sw)
                drawArc(color.copy(alpha = 0.14f), 0f, 360f, false, Offset(inset, inset), box, style = Stroke(sw))
                drawArc(color, -90f, 360f * f, false, Offset(inset, inset), box, style = Stroke(sw, cap = StrokeCap.Round))
            }
            Row(verticalAlignment = Alignment.Bottom) {
                Text(value, color = K.Text, fontSize = 19.sp, fontWeight = FontWeight.Bold, style = Tnum)
                Text("%", color = K.Sub, fontSize = 11.sp, modifier = Modifier.padding(bottom = 3.dp))
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(label, color = K.Text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        Text(sub, color = K.Sub, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

// Aktiviti yang sedang duduk dalam kapsul, dengan kawalan terus.
@Composable
private fun LiveCard(modifier: Modifier) {
    val md by Bus.media
    val ck by Clock.state
    val pr by Bus.progress
    val nv by Bus.nav
    var tick by remember { mutableStateOf(0) }
    LaunchedEffect(ck != null) {
        while (ck != null) {
            tick++
            delay(500L)
        }
    }
    Card(modifier, pad = 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(L.t("live_now").uppercase(), color = K.Sub, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp, modifier = Modifier.weight(1f))
            Text(L.t("in_capsule"), color = K.Sub, fontSize = 12.sp)
        }
        var rows = 0
        val m = md
        if (m != null) {
            rows++
            LiveRow(false, {
                val art = remember(m.art) { m.art?.asImageBitmap() }
                if (art != null) {
                    Image(art, null, Modifier.size(40.dp).clip(RoundedCornerShape(11.dp)))
                } else {
                    IconTile("play", K.Coral)
                }
            }, m.title, m.artist.ifEmpty { m.app }) {
                RoundAction(if (m.playing) "pause" else "play", K.Text, Color(0xFF08090C)) { Bus.mediaToggle() }
            }
        }
        val c = ck
        if (c != null) {
            rows++
            val t = tick
            LiveRow(rows > 1, { IconTile(if (c.kind == 0) "timer" else "stopwatch", K.Orange) }, L.t(if (c.kind == 0) "timer" else "stopwatch"), clockText(c.shown(), c.kind == 1) + if (t < 0) "" else "", K.Orange) {
                PillAction(L.t("stop")) { Clock.cancel() }
            }
        }
        val p = pr
        if (p != null) {
            rows++
            LiveRow(rows > 1, { IconTile(if (p.done) "check" else "down", K.Sky) }, p.title.ifEmpty { p.app }, if (p.done) L.t("dl_done") else "${p.pct}%", K.Sky) {}
        }
        val n = nv
        if (n != null) {
            rows++
            LiveRow(rows > 1, { IconTile("turn", K.Green) }, n.dist.ifEmpty { L.t("live_nav") }, n.instr, K.Green) {}
        }
        if (rows == 0) {
            Text(L.t("live_empty"), color = K.Sub, fontSize = 13.sp, lineHeight = 18.sp, modifier = Modifier.padding(top = 10.dp, bottom = 4.dp))
        }
    }
}

@Composable
private fun LiveRow(
    top: Boolean,
    icon: @Composable () -> Unit,
    title: String,
    sub: String,
    subColor: Color = K.Sub,
    action: @Composable () -> Unit
) {
    if (top) Box(Modifier.fillMaxWidth().height(1.dp).background(K.Line))
    Row(Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        icon()
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = K.Text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(sub, color = subColor, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, style = Tnum)
        }
        Spacer(Modifier.width(8.dp))
        action()
    }
}

@Composable
private fun RoundAction(kind: String, bg: Color, fg: Color, onClick: () -> Unit) {
    Box(
        Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(bg)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Ico(kind, fg, 18.dp)
    }
}

@Composable
private fun PillAction(label: String, primary: Boolean = false, onClick: () -> Unit) {
    Text(
        label,
        color = if (primary) Color(0xFF05140F) else K.Text,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(if (primary) K.Mint else K.Card2)
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 10.dp)
    )
}

// ---------------- SEMBANG AI ----------------

private data class Msg(val me: Boolean, val text: String)

// Arahan tempatan (tanpa internet) sementara jawapan AI sebenar belum siap.
private fun reply(ctx: Context, q: String): String {
    val t = q.lowercase()
    val num = Regex("(\\d+)").find(t)?.value?.toIntOrNull()
    return when {
        (t.contains("pemasa") || t.contains("timer") || t.contains("计时")) && num != null -> {
            Clock.startTimer(num * 60_000L)
            L.t("ai_timer", num.toString())
        }
        t.contains("jam randik") || t.contains("stopwatch") || t.contains("秒表") -> {
            Clock.startStopwatch()
            L.t("ai_stopwatch")
        }
        t.contains("lampu") || t.contains("torch") || t.contains("flash") || t.contains("手电") -> {
            val on = !Bus.torch.value
            setTorch(ctx, on)
            if (on) L.t("ai_torch_on") else L.t("ai_torch_off")
        }
        t.contains("bateri") || t.contains("battery") || t.contains("电") -> {
            L.t("ai_battery", readStats(ctx).battery.toString())
        }
        else -> L.t("ai_soon")
    }
}

@Composable
fun ChatScreen() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val msgs = remember { mutableStateListOf(Msg(false, L.t("ai_hello"))) }
    var typing by remember { mutableStateOf(false) }
    var input by remember { mutableStateOf("") }
    val voice by Bus.voice
    val said by Bus.voiceText

    fun ask(q: String) {
        val text = q.trim()
        if (text.isEmpty() || typing) return
        msgs.add(Msg(true, text))
        typing = true
        scope.launch {
            delay(900L)
            msgs.add(Msg(false, reply(ctx, text)))
            typing = false
        }
    }
    LaunchedEffect(voice) {
        if (voice == Voice.RESULT && said.isNotBlank()) ask(said)
    }

    Box(Modifier.fillMaxSize()) {
        Glow(K.Lilac, false)
        Column(Modifier.fillMaxSize().padding(bottom = 96.dp)) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .rise(0),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(K.Card)
                        .border(1.dp, K.Line, RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) { Robot(Mood.HAPPY, 34.dp) }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Mochi AI", color = K.Text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(7.dp).clip(CircleShape).background(K.Green))
                        Spacer(Modifier.width(6.dp))
                        Text(if (typing) L.t("ai_typing") else L.t("ai_online"), color = K.Sub, fontSize = 12.sp)
                    }
                }
                Text(
                    L.t("preview"),
                    color = Color(0xFFC9BCFF),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(K.Lilac.copy(alpha = 0.14f))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState(), reverseScrolling = true)
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    for (m in msgs) Bubble(m)
                    if (typing) TypingDots()
                }
            }
            LazyRow(
                Modifier.padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp)
            ) {
                items(listOf(L.t("ai_s1"), L.t("ai_s2"), L.t("ai_s3"), L.t("ai_s4"))) { q ->
                    Text(
                        q,
                        color = Color(0xFFE3E6EB),
                        fontSize = 13.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(K.Card)
                            .border(1.dp, Color(0x1AFFFFFF), RoundedCornerShape(20.dp))
                            .clickable { ask(q) }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }
            Row(
                Modifier
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth()
                    .height(56.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(K.Card)
                    .border(1.dp, Color(0x14FFFFFF), RoundedCornerShape(28.dp))
                    .padding(start = 18.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.weight(1f)) {
                    if (input.isEmpty()) Text(L.t("ai_hint"), color = K.Sub, fontSize = 15.sp)
                    BasicTextField(
                        value = input,
                        onValueChange = { input = it },
                        singleLine = true,
                        textStyle = TextStyle(color = K.Text, fontSize = 15.sp),
                        cursorBrush = SolidColor(K.Mint),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = {
                            ask(input)
                            input = ""
                        }),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                val pulse by rememberInfiniteTransition(label = "mic").animateFloat(
                    initialValue = 0f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(tween(2000, easing = LinearEasing)),
                    label = "micP"
                )
                Box(
                    Modifier
                        .size(44.dp)
                        .clickable {
                            if (input.isNotBlank()) {
                                ask(input)
                                input = ""
                            } else {
                                Bus.replyTo.value = null
                                Bus.startVoice()
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        Modifier
                            .size(44.dp)
                            .graphicsLayer {
                                scaleX = 1f + pulse * 0.6f
                                scaleY = 1f + pulse * 0.6f
                                alpha = 0.5f * (1f - pulse)
                            }
                            .clip(CircleShape)
                            .background(K.Mint)
                    )
                    Box(Modifier.size(44.dp).clip(CircleShape).background(K.Mint), contentAlignment = Alignment.Center) {
                        Ico(if (input.isNotBlank()) "next" else "mic", Color(0xFF05140F), 20.dp)
                    }
                }
            }
        }
    }
}

@Composable
private fun Bubble(m: Msg) {
    val a = remember { Animatable(0f) }
    LaunchedEffect(Unit) { a.animateTo(1f, spring(0.8f, 300f)) }
    Box(Modifier.fillMaxWidth(), contentAlignment = if (m.me) Alignment.CenterEnd else Alignment.CenterStart) {
        Text(
            m.text,
            color = if (m.me) Color(0xFF05140F) else K.Text,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            modifier = Modifier
                .widthIn(max = 290.dp)
                .graphicsLayer {
                    alpha = a.value
                    translationY = (1f - a.value) * 30f
                }
                .clip(if (m.me) RoundedCornerShape(20.dp, 20.dp, 6.dp, 20.dp) else RoundedCornerShape(20.dp, 20.dp, 20.dp, 6.dp))
                .background(if (m.me) K.Mint else K.Card)
                .padding(horizontal = 14.dp, vertical = 11.dp)
        )
    }
}

@Composable
private fun TypingDots() {
    val t = rememberInfiniteTransition(label = "typing")
    Row(
        Modifier
            .clip(RoundedCornerShape(20.dp, 20.dp, 20.dp, 6.dp))
            .background(K.Card)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        for (i in 0 until 3) {
            val y by t.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(500, delayMillis = i * 150), RepeatMode.Reverse),
                label = "dot$i"
            )
            Box(
                Modifier
                    .size(7.dp)
                    .graphicsLayer {
                        translationY = -y * 3f * density
                        alpha = 1f - y * 0.7f
                    }
                    .clip(CircleShape)
                    .background(K.Mint)
            )
        }
    }
}

// ---------------- ALAT ----------------

@Composable
fun ToolsScreen(onBlock: () -> Unit) {
    val ctx = LocalContext.current
    val blockOn by Bus.blockOn
    val blocked by Bus.blocked
    val torch by Bus.torch
    val ringer by Bus.ringer
    val ck by Clock.state
    var pick by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { watchTorch(ctx) }
    Screen(K.Coral, true) {
        Column(Modifier.rise(0)) {
            Text(L.t("tab_tools"), style = Title)
            Text(L.t("tools_tag"), color = K.Sub, fontSize = 13.sp)
        }
        Spacer(Modifier.height(16.dp))
        Card(Modifier.rise(1), edge = K.Coral.copy(alpha = 0.18f), pad = 18.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconTile("block", K.Coral, 42.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(L.t("block_title"), color = K.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        if (blockOn) L.t("block_count", blocked.size.toString()) else L.t("block_off"),
                        color = K.Sub,
                        fontSize = 12.sp
                    )
                }
                Toggle(blockOn) {
                    Bus.blockOn.value = it
                    Bus.save(ctx)
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f)) {
                    blocked.take(3).forEachIndexed { i, pkg ->
                        val img = remember(pkg) {
                            try {
                                ctx.packageManager.getApplicationIcon(pkg).toBitmap(72, 72).asImageBitmap()
                            } catch (e: Exception) {
                                null
                            }
                        }
                        Box(
                            Modifier
                                .offset(x = (-10 * i).dp)
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(K.Card)
                                .border(3.dp, K.Card, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (img != null) Image(img, null, Modifier.size(30.dp).clip(CircleShape))
                        }
                    }
                    if (blocked.size > 3) {
                        Box(
                            Modifier
                                .offset(x = (-30).dp)
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF2C2F37))
                                .border(3.dp, K.Card, CircleShape),
                            contentAlignment = Alignment.Center
                        ) { Text("+${blocked.size - 3}", color = Color(0xFFC9CDD4), fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                    }
                }
                PillAction(L.t("block_manage")) { onBlock() }
            }
        }
        Spacer(Modifier.height(12.dp))
        val ringName = when (ringer) {
            2 -> L.t("ringer_normal")
            1 -> L.t("ringer_vibrate")
            else -> L.t("ringer_silent")
        }
        val c = ck
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Tile(Modifier.weight(1f).rise(2), "timer", K.Orange, L.t("timer"), if (c != null && c.kind == 0) L.t("running") else "1 · 3 · 5 · 10 min", c != null && c.kind == 0) {
                if (c != null && c.kind == 0) Clock.cancel() else pick = !pick
            }
            Tile(Modifier.weight(1f).rise(3), "torch", K.Amber, L.t("torch"), if (torch) L.t("on_word") else L.t("off_word"), torch) {
                setTorch(ctx, !torch)
            }
        }
        AnimatedVisibility(pick, enter = fadeIn() + scaleIn(initialScale = 0.95f), exit = fadeOut()) {
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (mins in listOf(1, 3, 5, 10, 15)) {
                    Box(
                        Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(K.Orange.copy(alpha = 0.16f))
                            .clickable {
                                Clock.startTimer(mins * 60_000L)
                                pick = false
                            },
                        contentAlignment = Alignment.Center
                    ) { Text(L.t("min_short", mins.toString()), color = K.Orange, fontSize = 13.sp, fontWeight = FontWeight.SemiBold) }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Tile(Modifier.weight(1f).rise(4), if (ringer == 2) "bell" else if (ringer == 1) "vib" else "mute", K.Mint, L.t("ringer_title"), ringName, ringer != 2) {
                cycleRinger(ctx)
            }
            Tile(Modifier.weight(1f).rise(5), "stopwatch", K.Sky, L.t("stopwatch"), if (c != null && c.kind == 1) L.t("running") else L.t("tap_start"), c != null && c.kind == 1) {
                if (c != null && c.kind == 1) Clock.cancel() else Clock.startStopwatch()
            }
        }
        Spacer(Modifier.height(12.dp))
        Column(
            Modifier
                .fillMaxWidth()
                .rise(6)
                .clip(RoundedCornerShape(24.dp))
                .background(Color(0xFF0E1014))
                .border(1.dp, Color(0x1FFFFFFF), RoundedCornerShape(24.dp))
                .padding(16.dp)
        ) {
            Text(L.t("soon").uppercase(), color = K.Sub, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (x in listOf("\"Hey Mochi\"", L.t("soon_rec"), L.t("soon_hotspot"))) {
                    Text(
                        x,
                        color = Color(0xFFC9CDD4),
                        fontSize = 13.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF15171C))
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun Tile(modifier: Modifier, kind: String, color: Color, name: String, sub: String, on: Boolean, onClick: () -> Unit) {
    val bg by animateColorAsState(if (on) color.copy(alpha = 0.12f) else K.Card, tween(250), label = "tb")
    val edge by animateColorAsState(if (on) color.copy(alpha = 0.4f) else K.Line, tween(250), label = "te")
    val press = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    Column(
        modifier
            .height(124.dp)
            .graphicsLayer {
                scaleX = press.value
                scaleY = press.value
            }
            .clip(RoundedCornerShape(24.dp))
            .background(bg)
            .border(1.dp, edge, RoundedCornerShape(24.dp))
            .clickable {
                scope.launch {
                    press.animateTo(0.95f, tween(80))
                    press.animateTo(1f, spring(0.5f, 500f))
                }
                onClick()
            }
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        IconTile(kind, color, 38.dp)
        Column {
            Text(name, color = K.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            Text(sub, color = if (on) color else K.Sub, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

// ---------------- TETAPAN ----------------

private fun prevDamping(style: Int): Float = when (style) {
    0 -> 1f
    2 -> 0.55f
    else -> 0.82f
}

private fun prevStiffness(style: Int): Float = when (style) {
    0 -> 200f
    2 -> 260f
    else -> 224f
}

@Composable
fun SettingScreen(
    svcOn: Boolean,
    notifOn: Boolean,
    micOn: Boolean,
    onAccess: () -> Unit,
    onNotif: () -> Unit,
    onMic: () -> Unit,
    onInfo: () -> Unit
) {
    val ctx = LocalContext.current
    val st by Updater.state
    val latest by Updater.latest
    val auto by Updater.auto
    var showNew by remember { mutableStateOf(false) }
    var showAbout by remember { mutableStateOf(false) }
    var showReport by remember { mutableStateOf(false) }
    val ver = Updater.installed(ctx)

    Screen(K.Sky, false) {
        Text(L.t("tab_settings"), style = Title, modifier = Modifier.rise(0))

        Label(L.t("upd_section"), Modifier.rise(1))
        Card(Modifier.rise(1), pad = 16.dp) {
            ListRow("down", K.Green, L.t("upd_auto"), L.t("upd_auto_sub"), top = false) {
                Toggle(auto) { Updater.setAuto(ctx, it) }
            }
            val (chkText, chkColor) = when (st) {
                Updater.St.CHECKING -> L.t("upd_checking") to K.Sub
                Updater.St.LATEST -> L.t("upd_latest", ver) to K.Mint
                Updater.St.AVAILABLE -> L.t("upd_avail", latest) to K.Mint
                Updater.St.DOWNLOADING -> L.t("upd_downloading") to K.Sky
                Updater.St.READY -> L.t("upd_ready") to K.Mint
                Updater.St.ERROR -> L.t("upd_error") to K.Coral
                else -> L.t("upd_installed", ver) to K.Sub
            }
            val spin by rememberInfiniteTransition(label = "spin").animateFloat(
                initialValue = 0f,
                targetValue = 360f,
                animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing)),
                label = "spinA"
            )
            Column {
                Box(Modifier.fillMaxWidth().height(1.dp).background(K.Line))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 68.dp)
                        .clickable {
                            if (st == Updater.St.AVAILABLE || st == Updater.St.READY) Updater.download(ctx) else Updater.check(ctx)
                        }
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(K.Sky.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(Modifier.graphicsLayer { rotationZ = if (st == Updater.St.CHECKING) spin else 0f }) {
                            Ico("refresh", K.Sky, 20.dp)
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(L.t("upd_now"), color = K.Text, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                        Text(chkText, color = chkColor, fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp))
                    }
                    if (st == Updater.St.AVAILABLE || st == Updater.St.READY) {
                        PillAction(L.t("upd_install"), primary = true) { Updater.download(ctx) }
                    }
                }
            }
            ListRow("star", K.Lilac, L.t("upd_new"), L.t("upd_new_sub", ver), onClick = { showNew = true }) { Chevron() }
        }

        Label(L.t("card_title"), Modifier.rise(2))
        CapsuleSettings(Modifier.rise(2))

        Label(L.t("live_title"), Modifier.rise(3))
        LiveSwitches(Modifier.rise(3))

        Label(L.t("test_title"), Modifier.rise(4))
        TestGrid(Modifier.rise(4))

        Label(L.t("lang_short"), Modifier.rise(5))
        val lang by L.lang
        Box(
            Modifier
                .rise(5)
                .border(1.dp, K.Line, RoundedCornerShape(18.dp))
        ) {
            Seg(listOf("Melayu", "English", "中文"), listOf("ms", "en", "zh").indexOf(lang).coerceAtLeast(0), light = true) {
                L.lang.value = listOf("ms", "en", "zh")[it]
                Bus.save(ctx)
            }
        }

        Label(L.t("perms"), Modifier.rise(6))
        Card(Modifier.rise(6), pad = 16.dp) {
            PermRow(L.t("perm_island"), svcOn, L.t("btn_enable"), false, onAccess)
            PermRow(L.t("perm_notif"), notifOn, L.t("btn_give"), true, onNotif)
            PermRow(L.t("perm_mic"), micOn, L.t("btn_give"), true, onMic)
            ListRow("app", K.Sub, L.t("open_info"), L.t("restricted"), onClick = onInfo) { Chevron() }
        }

        Label(L.t("project"), Modifier.rise(7))
        Card(Modifier.rise(7), pad = 16.dp) {
            ListRow("github", K.Lilac, L.t("gh_page"), L.t("gh_page_sub"), top = false, onClick = { Updater.openPage(ctx) }) { Chevron() }
            ListRow("chat", K.Coral, L.t("report"), L.t("report_sub"), onClick = { showReport = true }) { Chevron() }
            ListRow("info", Color(0xFF8B7CFF), L.t("about"), L.t("about_sub"), onClick = { showAbout = true }) { Chevron() }
        }
        Text(
            "Mochi Dynamic Island v$ver",
            color = Color(0xFF6E7480),
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 22.dp)
        )
    }

    if (showNew) {
        val notes by Updater.notes
        InfoDialog(
            L.t("upd_new_title", if (latest.isNotEmpty() && st != Updater.St.IDLE) latest else ver),
            if (notes.isNotBlank()) notes.replace("\r", "") else L.t("whats_new_local"),
            true
        ) { showNew = false }
    }
    if (showAbout) {
        InfoDialog(L.t("about"), L.t("about_body"), false) { showAbout = false }
    }
    if (showReport) {
        val text = remember { bugReport(ctx, svcOn, notifOn, micOn) }
        var copied by remember { mutableStateOf(false) }
        InfoDialog(
            L.t("report"),
            L.t("report_hint") + "\n\n" + text,
            false,
            if (copied) L.t("copied") else L.t("copy"),
            {
                ctx.getSystemService(ClipboardManager::class.java)
                    .setPrimaryClip(ClipData.newPlainText("Mochi", text))
                copied = true
            }
        ) { showReport = false }
    }
}

// Maklumat telefon untuk laporan bug. Hanya disalin bila pengguna tekan Salin; tiada kandungan
// notifikasi, nama atau akaun di dalamnya.
private fun bugReport(ctx: Context, svc: Boolean, notif: Boolean, mic: Boolean): String {
    val m = ctx.resources.displayMetrics
    fun on(b: Boolean) = if (b) "on" else "off"
    return listOf(
        "Mochi ${Updater.installed(ctx)}",
        "Phone: ${Build.MANUFACTURER} ${Build.MODEL}",
        "Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
        "ROM: ${Build.DISPLAY}",
        "Screen: ${m.widthPixels}x${m.heightPixels} px, ${(m.widthPixels / m.density).toInt()} dp, density ${m.density}",
        "Capsule: ${Bus.pillW.value}x${Bus.pillH.value} dp, x ${Bus.offX.value}, y ${Bus.offY.value}, card ${Bus.cardScale.value}%",
        "DND: mode ${Bus.dndMode.value}, now ${on(Bus.dndNow.value)}",
        "Permissions: island ${on(svc)}, notifications ${on(notif)}, mic ${on(mic)}",
        "Live off: ${Bus.liveOff.value.sorted().joinToString().ifEmpty { "-" }}",
        "Language: ${L.lang.value}"
    ).joinToString("\n")
}

@Composable
private fun PermRow(title: String, ok: Boolean, btn: String, top: Boolean, onClick: () -> Unit) {
    Column {
        if (top) Box(Modifier.fillMaxWidth().height(1.dp).background(K.Line))
        Row(Modifier.fillMaxWidth().heightIn(min = 58.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(title, color = K.Text, fontSize = 15.sp, modifier = Modifier.weight(1f))
            if (ok) {
                Ico("check", K.Mint, 16.dp)
                Spacer(Modifier.width(6.dp))
                Text(L.t("active_short"), color = K.Mint, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            } else {
                PillAction(btn, primary = true, onClick = onClick)
            }
        }
    }
}

@Composable
private fun InfoDialog(
    title: String,
    body: String,
    preview: Boolean,
    action: String? = null,
    onAction: () -> Unit = {},
    onClose: () -> Unit
) {
    Dialog(onDismissRequest = onClose) {
        val a = remember { Animatable(0f) }
        LaunchedEffect(Unit) { a.animateTo(1f, spring(0.75f, 320f)) }
        Column(
            Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    alpha = a.value
                    scaleX = 0.94f + 0.06f * a.value
                    scaleY = 0.94f + 0.06f * a.value
                    translationY = (1f - a.value) * 40f
                }
                .clip(RoundedCornerShape(30.dp))
                .background(Color(0xFF1A1C22))
                .border(1.dp, Color(0x14FFFFFF), RoundedCornerShape(30.dp))
                .padding(22.dp)
        ) {
            Text(title, color = K.Text, fontSize = 23.sp, fontWeight = FontWeight.Bold)
            if (preview) {
                Spacer(Modifier.height(14.dp))
                MorphPreview()
            }
            Spacer(Modifier.height(14.dp))
            Column(
                Modifier
                    .heightIn(max = 300.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(body, color = Color(0xFFD6D9DF), fontSize = 14.sp, lineHeight = 21.sp)
            }
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (action != null) PillAction(action, primary = true, onClick = onAction)
                Text(
                    L.t("got_it"),
                    color = K.Lilac,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(22.dp))
                        .clickable { onClose() }
                        .padding(horizontal = 18.dp, vertical = 12.dp)
                )
            }
        }
    }
}

// Kapsul kecil yang kembang dan kecut berulang (untuk dialog Apa yang baru).
@Composable
private fun MorphPreview() {
    var big by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1400L)
            big = !big
        }
    }
    val w by animateDpAsState(if (big) 230.dp else 110.dp, spring(0.82f, 224f), label = "mw")
    val h by animateDpAsState(if (big) 62.dp else 34.dp, spring(0.82f, 224f), label = "mh")
    Box(
        Modifier
            .fillMaxWidth()
            .height(112.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF2B2350), Color(0xFF16324A)))),
        contentAlignment = Alignment.TopCenter
    ) {
        Box(
            Modifier
                .padding(top = 20.dp)
                .size(w, h)
                .clip(RoundedCornerShape(minOf(h / 2, 30.dp)))
                .background(Color.Black)
        ) {
            Box(Modifier.align(Alignment.CenterStart).padding(start = 12.dp)) {
                Eyes(12.dp)
            }
        }
    }
}

@Composable
private fun Eyes(h: Dp) {
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(Modifier.size(h * 0.42f, h).clip(RoundedCornerShape(3.dp)).background(K.Mint))
        Box(Modifier.size(h * 0.42f, h).clip(RoundedCornerShape(3.dp)).background(K.Mint))
    }
}

@Composable
private fun CapsuleSettings(modifier: Modifier) {
    val ctx = LocalContext.current
    val pw by Bus.pillW
    val ph by Bus.pillH
    val ox by Bus.offX
    val oy by Bus.offY
    val cs by Bus.cardScale
    val bounce by Bus.bounce
    val glow by Bus.glow
    val hap by Bus.haptic
    var poke by remember { mutableStateOf(false) }
    LaunchedEffect(poke) {
        if (poke) {
            delay(900L)
            poke = false
        }
    }
    val spec = spring<Dp>(prevDamping(bounce), prevStiffness(bounce))
    val w by animateDpAsState(if (poke) 250.dp else pw.dp, spec, label = "pvw")
    val h by animateDpAsState(if (poke) 70.dp else ph.dp, spec, label = "pvh")
    Card(modifier, pad = 16.dp) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(116.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFFC9D3E3), Color(0xFF8C9BB3))))
                .clickable { poke = true },
            contentAlignment = Alignment.TopCenter
        ) {
            Box(
                Modifier
                    .offset(x = (ox / 2).dp, y = (oy / 2).dp + 6.dp)
                    .size(w, h)
                    .clip(RoundedCornerShape(minOf(h / 2, 30.dp)))
                    .background(Color.Black)
            ) {
                Box(Modifier.align(Alignment.CenterStart).padding(start = 13.dp)) { Eyes(h * 0.34f) }
            }
            Text(
                L.t("live_preview"),
                color = Color(0xFF1B2333),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp)
            )
        }
        Spacer(Modifier.height(12.dp))
        SliderRow(L.t("width"), "$pw dp", pw, 80, 200, { Bus.pillW.value = it }) { Bus.save(ctx) }
        SliderRow(L.t("height"), "$ph dp", ph, 30, 60, { Bus.pillH.value = it }) { Bus.save(ctx) }
        SliderRow(L.t("xoff"), "$ox dp", ox, -100, 100, { Bus.offX.value = it }) { Bus.save(ctx) }
        SliderRow(L.t("yoff"), "$oy dp", oy, 0, 60, { Bus.offY.value = it }) { Bus.save(ctx) }
        SliderRow(L.t("card_size"), "$cs %", cs, 70, 130, { Bus.cardScale.value = it }) { Bus.save(ctx) }
        Text(L.t("bounce"), color = K.Text, fontSize = 14.sp, modifier = Modifier.padding(top = 8.dp, bottom = 8.dp))
        Seg(listOf(L.t("bounce_soft"), L.t("bounce_spring"), L.t("bounce_jelly")), bounce) {
            Bus.bounce.value = it
            Bus.save(ctx)
            poke = true
        }
        Text(L.t("haptic"), color = K.Text, fontSize = 14.sp, modifier = Modifier.padding(top = 14.dp, bottom = 8.dp))
        Seg(listOf(L.t("haptic_off"), L.t("haptic_soft"), L.t("haptic_mid")), hap) {
            Bus.haptic.value = it
            Bus.save(ctx)
        }
        Row(Modifier.fillMaxWidth().padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(L.t("glow"), color = K.Text, fontSize = 14.sp)
                Text(L.t("glow_sub"), color = K.Sub, fontSize = 12.sp)
            }
            Toggle(glow) {
                Bus.glow.value = it
                Bus.save(ctx)
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.weight(1f)) {
                PillAction(L.t("card_test"), primary = true) { Bus.preview.value = System.nanoTime() }
            }
            PillAction(L.t("reset")) {
                Bus.pillW.value = 132
                Bus.pillH.value = 38
                Bus.offX.value = 0
                Bus.offY.value = 8
                Bus.cardScale.value = 100
                Bus.bounce.value = 1
                Bus.haptic.value = 1
                Bus.glow.value = true
                Bus.save(ctx)
            }
        }
    }
}

@Composable
private fun SliderRow(label: String, value: String, v: Int, lo: Int, hi: Int, onChange: (Int) -> Unit, done: () -> Unit) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, color = K.Text, fontSize = 13.sp, modifier = Modifier.weight(1f))
            Text(value, color = K.Sub, fontSize = 13.sp, style = Tnum)
        }
        Slider(
            value = v.toFloat(),
            onValueChange = { onChange(it.toInt()) },
            onValueChangeFinished = done,
            valueRange = lo.toFloat()..hi.toFloat(),
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = K.Mint,
                inactiveTrackColor = Color(0xFF262932)
            )
        )
    }
}

@Composable
private fun LiveSwitches(modifier: Modifier) {
    val ctx = LocalContext.current
    val off by Bus.liveOff
    val rows = listOf(
        Triple("call", L.t("live_call"), Color(0xFF30D158)),
        Triple("nav", L.t("live_nav"), Color(0xFF34C759)),
        Triple("clock", L.t("live_clock"), K.Orange),
        Triple("dl", L.t("live_dl"), K.Sky),
        Triple("music", L.t("live_music"), K.Coral),
        Triple("charge", L.t("live_charge"), K.Mint)
    )
    Card(modifier, pad = 16.dp) {
        rows.forEachIndexed { i, r ->
            if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(K.Line))
            Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(r.third.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) { Box(Modifier.size(11.dp).clip(RoundedCornerShape(4.dp)).background(r.third)) }
                Spacer(Modifier.width(12.dp))
                Text(r.second, color = K.Text, fontSize = 15.sp, modifier = Modifier.weight(1f))
                Toggle(r.first !in off) { v ->
                    Bus.liveOff.value = if (v) off - r.first else off + r.first
                    Bus.save(ctx)
                }
            }
        }
        val dndMode by Bus.dndMode
        val dndNow by Bus.dndNow
        Box(Modifier.fillMaxWidth().height(1.dp).background(K.Line))
        Row(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(K.Lilac.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) { Ico("moon", K.Lilac, 18.dp) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(L.t("dnd_respect"), color = K.Text, fontSize = 15.sp)
                Text(
                    if (dndNow) L.t("dnd_now_on") else L.t("dnd_now_off"),
                    color = if (dndNow) K.Lilac else K.Sub,
                    fontSize = 12.sp
                )
            }
        }
        Seg(listOf(L.t("dnd_mode_off"), L.t("dnd_mode_sys"), L.t("dnd_mode_all")), dndMode) {
            Bus.dndMode.value = it
            Bus.save(ctx)
        }
        Text(
            when (dndMode) {
                0 -> L.t("dnd_mode_off_sub")
                1 -> L.t("dnd_mode_sys_sub")
                else -> L.t("dnd_mode_all_sub")
            },
            color = K.Sub,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            modifier = Modifier.padding(top = 8.dp, bottom = 6.dp)
        )
    }
}

@Composable
private fun TestGrid(modifier: Modifier) {
    val ctx = LocalContext.current
    val items = listOf(
        Triple("call", L.t("test_call"), Color(0xFF30D158)),
        Triple("timer", L.t("test_timer"), K.Orange),
        Triple("note", L.t("test_note"), Color(0xFF25D366)),
        Triple("flash", L.t("test_flash"), K.Red),
        Triple("dl", L.t("test_dl"), K.Sky),
        Triple("nav", L.t("test_nav"), Color(0xFF34C759))
    )
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(L.t("test_desc"), color = K.Sub, fontSize = 12.sp, modifier = Modifier.padding(start = 4.dp, bottom = 4.dp))
        for (row in items.chunked(3)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (t in row) {
                    var hot by remember { mutableStateOf(false) }
                    LaunchedEffect(hot) {
                        if (hot) {
                            delay(1200L)
                            hot = false
                        }
                    }
                    val bg by animateColorAsState(if (hot) t.third.copy(alpha = 0.16f) else K.Card, tween(200), label = "tg")
                    Column(
                        Modifier
                            .weight(1f)
                            .height(72.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(bg)
                            .border(1.dp, if (hot) t.third else K.Line, RoundedCornerShape(20.dp))
                            .clickable {
                                hot = true
                                Tests.run(ctx, t.first)
                            }
                            .animateContentSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(Modifier.size(10.dp).clip(CircleShape).background(t.third))
                        Spacer(Modifier.height(8.dp))
                        Text(t.second, color = K.Text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, maxLines = 2)
                    }
                }
            }
        }
    }
}
