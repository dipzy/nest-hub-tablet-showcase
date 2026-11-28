package pt.nesthub.tablet.domain.model

data class WeatherLocation(
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val country: String = "PT",
)

data class CurrentWeather(
    val temperatureC: Double,
    val condition: String,
    val highC: Double,
    val lowC: Double,
    val weatherCode: Int,
)

data class HourlyForecast(
    val timeLabel: String,
    val temperatureC: Double,
    val weatherCode: Int,
)

data class DailyForecast(
    val dayLabel: String,
    val highC: Double,
    val lowC: Double,
    val weatherCode: Int,
)

data class WeatherSnapshot(
    val location: WeatherLocation,
    val current: CurrentWeather,
    val hourly: List<HourlyForecast>,
    val daily: List<DailyForecast>,
)

data class CalendarEvent(
    val id: Long,
    val title: String,
    val startMillis: Long,
    val endMillis: Long,
    val location: String?,
)

data class NowPlaying(
    val title: String,
    val artist: String,
    val isPlaying: Boolean,
    val packageName: String?,
)

data class AlarmItem(
    val id: Long,
    val label: String,
    val hour: Int,
    val minute: Int,
    val enabled: Boolean,
    val daysBitmask: Int,
)

data class TimerItem(
    val id: String,
    val label: String,
    val totalMillis: Long,
    val remainingMillis: Long,
    val isRunning: Boolean,
    val isPaused: Boolean,
    val finished: Boolean,
)

enum class DeviceType { LIGHT, THERMOSTAT, OUTLET, COVER, CAMERA, SCENE }

enum class HomeBackend { DEMO, HOME_ASSISTANT, GOOGLE_HOME, MQTT }

enum class HomeConnectionState {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    RECONNECTING,
    REQUIRES_SETUP,
    ERROR,
}

data class SmartDevice(
    val id: String,
    val room: String,
    val name: String,
    val type: DeviceType,
    val isOn: Boolean,
    val brightness: Int?,
    val targetTempC: Float?,
    val coverPosition: Int? = null,
    val cameraSnapshotPath: String? = null,
    /** Cor atual de uma luz RGB (fita LED, lâmpada de cor). Nula se não se souber ou não tiver cor. */
    val color: LightColor? = null,
    /** A luz aceita mudar de cor (tonalidade e saturação). */
    val supportsColor: Boolean = false,
)

/** Cor de uma luz: tonalidade 0–359 graus e saturação 0–100 % (0 = branco). */
data class LightColor(val hue: Int, val saturation: Int)

data class HomeScene(
    val id: String,
    val titlePt: String,
    val iconKey: String,
)

data class UserSettings(
    val ambientTimeoutSeconds: Int = 120,
    val nightModeDimEnabled: Boolean = false,
    val keepScreenOn: Boolean = true,
    val ambientPhotoUri: String? = null,
    val ambientSlideshowUris: List<String> = emptyList(),
    val ambientWallpaperId: String = AmbientWallpapers.AUTO,
    val ambientSlideSeconds: Int = 60,
    val weatherLocation: WeatherLocation = WeatherLocation("Leiria", 39.7436, -8.8071),
    val homeBackend: HomeBackend = HomeBackend.DEMO,
    val haBaseUrl: String = "",
    val haAccessToken: String = "",
    val allowHaCleartext: Boolean = true,
    val googleHomeLinked: Boolean = false,
    val mqttBrokerUrl: String = "",
    val onboardingCompleted: Boolean = false,
    /** Tipos a esconder na aba Casa (ex. sem estores em casa). */
    val hiddenHomeDeviceTypes: Set<DeviceType> = emptySet(),
)

data class GeocodingResult(
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val country: String,
    val admin1: String?,
)