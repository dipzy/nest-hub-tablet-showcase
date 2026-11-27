package pt.nesthub.tablet.data.alarms

import android.content.Context
import android.media.RingtoneManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import pt.nesthub.tablet.domain.model.TimerItem
import java.util.UUID

class TimerEngine(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val jobs = mutableMapOf<String, Job>()
    private val _timers = MutableStateFlow<List<TimerItem>>(emptyList())
    val timers: StateFlow<List<TimerItem>> = _timers.asStateFlow()

    fun syncFromPersisted(entities: List<TimerEntity>) {
        _timers.value = entities.map { it.toDomain() }
        entities.filter { it.isRunning && !it.finished }.forEach { startTicker(it.id) }
    }

    fun startTimer(millis: Long, label: String = "Temporizador"): String {
        val id = UUID.randomUUID().toString()
        val item = TimerItem(id, label, millis, millis, isRunning = true, isPaused = false, finished = false)
        _timers.value = _timers.value + item
        startTicker(id)
        return id
    }

    fun pause(id: String) {
        jobs[id]?.cancel()
        update(id) { it.copy(isRunning = false, isPaused = true) }
    }

    fun resume(id: String) {
        update(id) { it.copy(isRunning = true, isPaused = false) }
        startTicker(id)
    }

    fun cancel(id: String) {
        jobs[id]?.cancel()
        _timers.value = _timers.value.filterNot { it.id == id }
    }

    fun snapshot(): List<TimerEntity> = _timers.value.map { it.toEntity() }

    private fun startTicker(id: String) {
        jobs[id]?.cancel()
        jobs[id] =
            scope.launch {
                while (true) {
                    val timer = _timers.value.find { it.id == id } ?: return@launch
                    if (!timer.isRunning || timer.finished) return@launch
                    delay(1000)
                    val next = (timer.remainingMillis - 1000).coerceAtLeast(0)
                    if (next == 0L) {
                        update(id) { it.copy(remainingMillis = 0, isRunning = false, finished = true) }
                        notifyFinished()
                        return@launch
                    }
                    update(id) { it.copy(remainingMillis = next) }
                }
            }
    }

    private fun update(id: String, transform: (TimerItem) -> TimerItem) {
        _timers.value = _timers.value.map { if (it.id == id) transform(it) else it }
    }

    private fun notifyFinished() {
        val vibrator =
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vm.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createOneShot(600, VibrationEffect.DEFAULT_AMPLITUDE))
        }
        runCatching {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            RingtoneManager.getRingtone(context, uri)?.play()
        }
    }
}

private fun TimerEntity.toDomain() =
    TimerItem(id, label, totalMillis, remainingMillis, isRunning, isPaused, finished)

private fun TimerItem.toEntity() =
    TimerEntity(id, label, totalMillis, remainingMillis, isRunning, isPaused, finished)