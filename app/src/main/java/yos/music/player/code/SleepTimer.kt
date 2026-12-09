package yos.music.player.code

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Coroutine-backed sleep timer adapted from BitChord's SleepTimer.
 * Supports fixed minute durations as well as "stop after current track".
 */
object SleepTimer {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var timerJob: Job? = null

    private val _remainingSeconds = MutableStateFlow<Long?>(null)
    val remainingSeconds: StateFlow<Long?> = _remainingSeconds.asStateFlow()

    private val _stopAfterCurrentTrack = MutableStateFlow(false)
    val stopAfterCurrentTrack: StateFlow<Boolean> = _stopAfterCurrentTrack.asStateFlow()

    fun start(minutes: Int, onExpire: () -> Unit) {
        cancel()
        if (minutes <= 0) return
        val totalSeconds = minutes * 60L
        _remainingSeconds.value = totalSeconds
        timerJob = scope.launch {
            var remaining = totalSeconds
            while (remaining > 0) {
                delay(1000L)
                remaining -= 1L
                _remainingSeconds.value = remaining
            }
            _remainingSeconds.value = null
            onExpire()
        }
    }

    fun setStopAfterCurrentTrack(enabled: Boolean) {
        if (enabled) {
            timerJob?.cancel()
            timerJob = null
            _remainingSeconds.value = null
        }
        _stopAfterCurrentTrack.value = enabled
    }

    fun cancel() {
        timerJob?.cancel()
        timerJob = null
        _remainingSeconds.value = null
        _stopAfterCurrentTrack.value = false
    }
}
