package pt.nesthub.tablet.di

import android.content.Context
import androidx.room.Room
import pt.nesthub.tablet.data.alarms.AlarmsRepository
import pt.nesthub.tablet.data.alarms.RoomAlarmsRepository
import pt.nesthub.tablet.data.alarms.TimerEngine
import pt.nesthub.tablet.data.calendar.CalendarRepository
import pt.nesthub.tablet.data.calendar.DeviceCalendarRepository
import pt.nesthub.tablet.data.db.NestHubDatabase
import pt.nesthub.tablet.data.media.MediaRepository
import pt.nesthub.tablet.data.media.MediaSessionRepository
import pt.nesthub.tablet.data.reminders.ReminderRepository
import pt.nesthub.tablet.data.reminders.RoomReminderRepository
import pt.nesthub.tablet.data.settings.SettingsRepository
import pt.nesthub.tablet.data.settings.UserSettingsRepository
import pt.nesthub.tablet.data.adapters.demo.DemoHomeAutomationAdapter
import pt.nesthub.tablet.data.adapters.googlehome.GoogleHomeAutomationAdapter
import pt.nesthub.tablet.data.adapters.homeassistant.HomeAssistantAdapter
import pt.nesthub.tablet.data.adapters.mqtt.MqttHomeAutomationAdapter
import pt.nesthub.tablet.presentation.home.HomeUiBinder
import pt.nesthub.tablet.data.smarthome.RoutedSmartHomeRepository
import pt.nesthub.tablet.data.smarthome.SmartHomeRepository
import pt.nesthub.tablet.data.weather.CachingWeatherRepository
import pt.nesthub.tablet.data.weather.OpenMeteoWeatherRepository
import pt.nesthub.tablet.data.weather.WeatherRepository

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: NestHubDatabase =
        Room.databaseBuilder(appContext, NestHubDatabase::class.java, "nest_hub.db")
            .fallbackToDestructiveMigration()
            .build()

    val settingsRepository: SettingsRepository = UserSettingsRepository(appContext)
    val weatherRepository: WeatherRepository =
        CachingWeatherRepository(OpenMeteoWeatherRepository(), database.weatherCacheDao())
    val calendarRepository: CalendarRepository = DeviceCalendarRepository(appContext)
    val mediaRepository: MediaRepository = MediaSessionRepository(appContext)
    private val demoHomeAdapter = DemoHomeAutomationAdapter()
    private val homeAssistantAdapter = HomeAssistantAdapter(database.homeDeviceCacheDao())
    /** Público: a Activity regista-se nele para o pedido de autorização da Google. */
    val googleHomeAdapter = GoogleHomeAutomationAdapter(appContext)
    private val mqttHomeAdapter = MqttHomeAutomationAdapter()

    val smartHomeRepository: SmartHomeRepository =
        RoutedSmartHomeRepository(
            settingsRepository,
            demoHomeAdapter,
            homeAssistantAdapter,
            googleHomeAdapter,
            mqttHomeAdapter,
        )
    val homeUiBinder = HomeUiBinder(smartHomeRepository)
    val timerEngine: TimerEngine = TimerEngine(appContext)
    val alarmsRepository: AlarmsRepository =
        RoomAlarmsRepository(database.alarmDao(), database.timerDao(), timerEngine, appContext)
    val reminderRepository: ReminderRepository = RoomReminderRepository(database.reminderDao(), appContext)
}