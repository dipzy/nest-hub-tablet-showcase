package pt.nesthub.tablet.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import pt.nesthub.tablet.data.alarms.AlarmDao
import pt.nesthub.tablet.data.alarms.AlarmEntity
import pt.nesthub.tablet.data.alarms.TimerDao
import pt.nesthub.tablet.data.alarms.TimerEntity
import pt.nesthub.tablet.data.home.CachedHomeDeviceEntity
import pt.nesthub.tablet.data.home.HomeDeviceCacheDao
import pt.nesthub.tablet.data.reminders.ReminderDao
import pt.nesthub.tablet.data.reminders.ReminderEntity
import pt.nesthub.tablet.data.weather.WeatherCacheDao
import pt.nesthub.tablet.data.weather.WeatherCacheEntity

@Database(
    entities =
        [
            AlarmEntity::class,
            TimerEntity::class,
            CachedHomeDeviceEntity::class,
            ReminderEntity::class,
            WeatherCacheEntity::class,
        ],
    version = 4,
    exportSchema = false,
)
abstract class NestHubDatabase : RoomDatabase() {
    abstract fun alarmDao(): AlarmDao
    abstract fun timerDao(): TimerDao
    abstract fun homeDeviceCacheDao(): HomeDeviceCacheDao
    abstract fun reminderDao(): ReminderDao
    abstract fun weatherCacheDao(): WeatherCacheDao
}