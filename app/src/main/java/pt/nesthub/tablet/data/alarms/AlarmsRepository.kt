package pt.nesthub.tablet.data.alarms

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import pt.nesthub.tablet.domain.model.AlarmItem
import pt.nesthub.tablet.domain.model.TimerItem

interface AlarmsRepository {
    val alarms: Flow<List<AlarmItem>>
    val timers: Flow<List<TimerItem>>
    suspend fun addAlarm(label: String, hour: Int, minute: Int, daysBitmask: Int)
    suspend fun toggleAlarm(id: Long, enabled: Boolean)
    suspend fun deleteAlarm(id: Long)
    fun startTimer(millis: Long, label: String): String
    fun pauseTimer(id: String)
    fun resumeTimer(id: String)
    fun cancelTimer(id: String)
    fun persistTimers()
    suspend fun rescheduleAllEnabled()
}

class RoomAlarmsRepository(
    private val alarmDao: AlarmDao,
    private val timerDao: TimerDao,
    private val timerEngine: TimerEngine,
    private val appContext: android.content.Context,
) : AlarmsRepository {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    init {
        scope.launch {
            timerEngine.syncFromPersisted(timerDao.getAll())
        }
        scope.launch {
            while (true) {
                kotlinx.coroutines.delay(5000)
                persistTimers()
            }
        }
    }

    override val alarms: Flow<List<AlarmItem>> =
        alarmDao.observeAll().map { list -> list.map { it.toDomain() } }

    override val timers: Flow<List<TimerItem>> = timerEngine.timers

    override suspend fun addAlarm(label: String, hour: Int, minute: Int, daysBitmask: Int) {
        val id = alarmDao.upsert(AlarmEntity(0, label, hour, minute, enabled = true, daysBitmask))
        SystemAlarmScheduler.schedule(appContext, id, hour, minute)
    }

    override suspend fun toggleAlarm(id: Long, enabled: Boolean) {
        alarmDao.setEnabled(id, enabled)
        if (enabled) {
            alarmDao.getById(id)?.let { SystemAlarmScheduler.schedule(appContext, it.id, it.hour, it.minute) }
        } else {
            SystemAlarmScheduler.cancel(appContext, id)
        }
    }

    override suspend fun rescheduleAllEnabled() {
        alarmDao.getEnabled().forEach { SystemAlarmScheduler.schedule(appContext, it.id, it.hour, it.minute) }
    }

    override suspend fun deleteAlarm(id: Long) {
        SystemAlarmScheduler.cancel(appContext, id)
        alarmDao.delete(id)
    }

    override fun startTimer(millis: Long, label: String): String = timerEngine.startTimer(millis, label)

    override fun pauseTimer(id: String) = timerEngine.pause(id)

    override fun resumeTimer(id: String) = timerEngine.resume(id)

    override fun cancelTimer(id: String) {
        timerEngine.cancel(id)
        scope.launch { timerDao.delete(id) }
    }

    override fun persistTimers() {
        scope.launch {
            timerEngine.snapshot().forEach { timerDao.upsert(it) }
        }
    }
}

private fun AlarmEntity.toDomain() = AlarmItem(id, label, hour, minute, enabled, daysBitmask)