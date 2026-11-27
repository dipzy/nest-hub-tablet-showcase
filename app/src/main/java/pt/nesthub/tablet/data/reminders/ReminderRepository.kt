package pt.nesthub.tablet.data.reminders

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Entity(tableName = "reminders")
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val dueAtMillis: Long,
    val done: Boolean,
)

@Dao
interface ReminderDao {
    @Query("SELECT * FROM reminders WHERE done = 0 ORDER BY dueAtMillis ASC LIMIT 20")
    fun observeActive(): Flow<List<ReminderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(reminder: ReminderEntity)

    @Insert
    suspend fun insert(reminder: ReminderEntity): Long

    @Query("SELECT * FROM reminders WHERE done = 0 ORDER BY dueAtMillis ASC")
    suspend fun getAllActive(): List<ReminderEntity>

    @Query("UPDATE reminders SET done = 1 WHERE id = :id")
    suspend fun markDone(id: Long)

    @Query("UPDATE reminders SET done = 1 WHERE id = :id AND done = 0")
    suspend fun markDoneIfActive(id: Long): Int
}

data class Reminder(val id: Long, val title: String, val dueAtMillis: Long)

interface ReminderRepository {
    val active: Flow<List<Reminder>>
    suspend fun add(title: String, dueAtMillis: Long)
    suspend fun complete(id: Long)
    suspend fun markNotified(id: Long)
    suspend fun rescheduleAllPending()
}

class RoomReminderRepository(
    private val dao: ReminderDao,
    private val appContext: android.content.Context,
) : ReminderRepository {
    override val active: Flow<List<Reminder>> =
        dao.observeActive().map { list ->
            list.map { Reminder(it.id, it.title, it.dueAtMillis) }
        }

    override suspend fun add(title: String, dueAtMillis: Long) {
        val id = dao.insert(ReminderEntity(title = title, dueAtMillis = dueAtMillis, done = false))
        ReminderScheduler.schedule(appContext, id, title, dueAtMillis)
    }

    override suspend fun complete(id: Long) {
        dao.markDone(id)
        ReminderScheduler.cancel(appContext, id)
    }

    override suspend fun markNotified(id: Long) {
        dao.markDoneIfActive(id)
        ReminderScheduler.cancel(appContext, id)
    }

    override suspend fun rescheduleAllPending() {
        val now = System.currentTimeMillis()
        dao.getAllActive().forEach { entity ->
            if (entity.dueAtMillis > now) {
                ReminderScheduler.schedule(appContext, entity.id, entity.title, entity.dueAtMillis)
            }
        }
    }
}