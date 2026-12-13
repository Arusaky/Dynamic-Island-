package com.akira.island.island

import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.runtime.*
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.akira.island.core.IslandBus
import com.akira.island.data.SettingsRepo
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.collectLatest

/** Stop delayed UI work as well as vsync when the window is stopped. Time is sampled again on resume. */
internal suspend fun Lifecycle.whileDrawing(block: suspend () -> Unit) {
    repeatOnLifecycle(Lifecycle.State.STARTED) {
        IslandBus.screenOn.collectLatest { on -> if (on) block() }
    }
}

/** Deadlines in milliseconds times fps. Keep the fractional remainder on 90/120 Hz displays. */
internal class FrameCadence {
    private var rate = -1
    private var next = 0L
    fun due(timeMs: Long, fps: Int): Boolean {
        val now = timeMs * fps
        if (rate != fps) {
            rate = fps
            next = now
        }
        if (fps == 0) return true
        if (now + fps < next) return false // frame timestamp rounded to milliseconds
        next = if (now - next >= 1000) now + 1000 else next + 1000
        return true
    }

    fun sleepMs(timeMs: Long): Long =
        if (rate <= 0) 0 else ((next - timeMs * rate) / rate - 7).coerceAtLeast(0)
}

/** One producer per island window, regardless of how many effects are on screen. */
private class EffectFrames(private val scope: CoroutineScope, private val lifecycle: Lifecycle) {
    private var readers = 0
    private var job: Job? = null
    val frame = mutableLongStateOf(0L)

    fun attach() {
        if (++readers != 1) return
        job = scope.launch {
            lifecycle.whileDrawing {
                val cadence = FrameCadence()
                while (currentCoroutineContext().isActive) {
                    withInfiniteAnimationFrameMillis { t ->
                        if (cadence.due(t, SettingsRepo.current.fxRate.fps)) frame.longValue = t
                    }
                    // Choreographer frame times use the nanoTime time base. Work already spent
                    // in this frame must not be added again to the next frame deadline.
                    val wait = cadence.sleepMs(System.nanoTime() / 1_000_000L)
                    if (wait > 0) delay(wait)
                }
            }
        }
    }

    fun detach() {
        if (--readers == 0) {
            job?.cancel()
            job = null
        }
    }
}

private val LocalFrames = staticCompositionLocalOf<EffectFrames?> { null }

@Composable
private fun frameSource(): EffectFrames {
    val scope = rememberCoroutineScope()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    return remember(scope, lifecycle) { EffectFrames(scope, lifecycle) }
}

@Composable
internal fun WithEffectFrames(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalFrames provides frameSource(), content = content)
}

/** Inactive effects retain their last phase without subscribing to any other active effect. */
@Composable
fun rememberFxClock(active: Boolean): State<Long> {
    val source = LocalFrames.current ?: frameSource()
    if (active) {
        DisposableEffect(source) {
            source.attach()
            onDispose { source.detach() }
        }
        return source.frame
    }
    return remember(source) {
        mutableLongStateOf(androidx.compose.runtime.snapshots.Snapshot.withoutReadObservation { source.frame.longValue })
    }
}
