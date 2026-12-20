package com.aiisland.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Bus.load(this)
        Updater.load(this)
        Updater.maybeAuto(this)
        setContent { App() }
    }

    private fun toggleIsland(v: Boolean) {
        if (!IslandService.running) {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        } else {
            Bus.islandOn.value = v
            Bus.save(this)
        }
    }

    @Composable
    private fun App() {
        var tab by remember { mutableStateOf(0) }
        var picker by remember { mutableStateOf(0) }
        var svc by remember { mutableStateOf(IslandService.running) }
        var notif by remember { mutableStateOf(false) }
        var mic by remember { mutableStateOf(false) }
        val blocked by Bus.blocked
        val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
            mic = ok
        }
        LaunchedEffect(Unit) {
            while (true) {
                svc = IslandService.running
                notif = NotificationManagerCompat.getEnabledListenerPackages(this@MainActivity)
                    .contains(packageName)
                mic = checkSelfPermission(Manifest.permission.RECORD_AUDIO) ==
                    PackageManager.PERMISSION_GRANTED
                delay(1000L)
            }
        }
        MaterialTheme(colorScheme = darkColorScheme(primary = C.Mint, onPrimary = Color.Black)) {
            Box(Modifier.fillMaxSize().background(K.Bg)) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .systemBarsPadding()
                ) {
                    Box(Modifier.fillMaxSize()) {
                        AnimatedContent(
                            targetState = tab,
                            transitionSpec = {
                                val dir = if (targetState > initialState) 1 else -1
                                (fadeIn(tween(260, delayMillis = 60)) + slideInHorizontally(tween(320)) { it / 12 * dir })
                                    .togetherWith(fadeOut(tween(140)) + slideOutHorizontally(tween(200)) { -it / 16 * dir })
                            },
                            label = "tab"
                        ) { t ->
                            when (t) {
                                0 -> HomeScreen(svc) { v -> toggleIsland(v) }
                                1 -> ChatScreen()
                                2 -> ToolsScreen({ picker = 1 })
                                else -> SettingScreen(
                                    svc,
                                    notif,
                                    mic,
                                    { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) },
                                    { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) },
                                    { ask.launch(Manifest.permission.RECORD_AUDIO) },
                                    {
                                        startActivity(
                                            Intent(
                                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                                Uri.parse("package:$packageName")
                                            )
                                        )
                                    }
                                )
                            }
                        }
                    }
                    Box(Modifier.align(Alignment.BottomCenter)) {
                        TabBar(tab) { tab = it }
                    }
                }
                if (picker == 1) {
                    AppPicker(
                        L.t("picker_block"),
                        blocked,
                        { s ->
                            Bus.blocked.value = s
                            Bus.save(this@MainActivity)
                        },
                        { picker = 0 }
                    )
                }
            }
        }
    }
}
