package com.akira.island.island

import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.media.AudioRecordingConfiguration
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

/** System state only. Camera availability is not evidence that a specific app is filming. */
@Composable
internal fun SensorStatus(left: Boolean, gap: Int, visible: Boolean, sensors: Boolean = true, gps: Boolean = false, bounds: () -> Rect) {
    val context = LocalContext.current
    var cameraBusy by remember { mutableStateOf(false) }
    var recording by remember { mutableStateOf(false) }
    if (sensors) DisposableEffect(context) {
        val audio = context.getSystemService(AudioManager::class.java)
        val cameras = context.getSystemService(CameraManager::class.java)
        val main = Handler(Looper.getMainLooper())
        val unavailable = mutableSetOf<String>()
        val available = mutableSetOf<String>()
        val camera = object : CameraManager.AvailabilityCallback() {
            override fun onCameraAvailable(id: String) {
                available.add(id)
                unavailable.remove(id)
                cameraBusy = unavailable.isNotEmpty()
            }
            override fun onCameraUnavailable(id: String) {
                // Ignore devices already inaccessible when the observer started.
                if (id in available) unavailable.add(id)
                cameraBusy = unavailable.isNotEmpty()
            }
        }
        val sound = object : AudioManager.AudioRecordingCallback() {
            override fun onRecordingConfigChanged(configs: List<AudioRecordingConfiguration>) {
                recording = configs.any { Build.VERSION.SDK_INT < 29 || !it.isClientSilenced }
            }
        }
        runCatching { cameras?.registerAvailabilityCallback(camera, main) }
        runCatching {
            audio?.registerAudioRecordingCallback(sound, main)
            sound.onRecordingConfigChanged(audio?.activeRecordingConfigurations.orEmpty())
        }
        onDispose {
            runCatching { cameras?.unregisterAvailabilityCallback(camera) }
            runCatching { audio?.unregisterAudioRecordingCallback(sound) }
        }
    }
    val sensorActive = sensors && (cameraBusy || recording)
    if (visible && (sensorActive || gps)) Canvas(Modifier.fillMaxSize()) {
        val rect = bounds()
        if (rect.isEmpty) return@Canvas
        val offset = (gap / 2f - 4f).coerceIn(9f, 22f).dp.toPx()
        val point = rect.center + Offset(if (left) -offset else offset, 0f)
        if (sensorActive) {
            drawCircle(Color.Black, 4.dp.toPx(), point)
            drawCircle(if (cameraBusy) Color(0xFF34C759) else Color(0xFFFF9500), 2.8.dp.toPx(), point)
        }
        if (gps) {
            val position = if (sensorActive) rect.center * 2f - point else point
            drawCircle(Color.Black, 4.dp.toPx(), position)
            drawCircle(Color(0xFF409CFF), 2.8.dp.toPx(), position)
        }
    }
}
