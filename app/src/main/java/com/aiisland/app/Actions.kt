package com.aiisland.app

import android.app.NotificationManager
import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.os.Handler
import android.os.Looper

private var torchWatched = false

fun setTorch(c: Context, on: Boolean): Boolean {
    return try {
        val cm = c.getSystemService(CameraManager::class.java)
        val id = cm.cameraIdList.firstOrNull {
            cm.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        }
        if (id == null) {
            false
        } else {
            cm.setTorchMode(id, on)
            true
        }
    } catch (e: Exception) {
        false
    }
}

fun watchTorch(c: Context) {
    if (torchWatched) return
    try {
        val cm = c.getSystemService(CameraManager::class.java)
        cm.registerTorchCallback(
            object : CameraManager.TorchCallback() {
                override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
                    Bus.torch.value = enabled
                }
            },
            Handler(Looper.getMainLooper())
        )
        torchWatched = true
    } catch (e: Exception) {
    }
}

fun cycleRinger(c: Context): Boolean {
    return try {
        val am = c.getSystemService(AudioManager::class.java)
        val nm = c.getSystemService(NotificationManager::class.java)
        val next = when (am.ringerMode) {
            AudioManager.RINGER_MODE_NORMAL -> AudioManager.RINGER_MODE_VIBRATE
            AudioManager.RINGER_MODE_VIBRATE ->
                if (nm.isNotificationPolicyAccessGranted) AudioManager.RINGER_MODE_SILENT
                else AudioManager.RINGER_MODE_NORMAL
            else -> AudioManager.RINGER_MODE_NORMAL
        }
        am.ringerMode = next
        Bus.ringer.value = am.ringerMode
        true
    } catch (e: Exception) {
        false
    }
}
