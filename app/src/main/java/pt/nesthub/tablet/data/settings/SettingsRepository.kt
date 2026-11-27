package pt.nesthub.tablet.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import pt.nesthub.tablet.domain.model.AmbientWallpapers
import pt.nesthub.tablet.domain.model.DeviceType
import pt.nesthub.tablet.domain.model.HomeBackend
import pt.nesthub.tablet.domain.model.UserSettings
import pt.nesthub.tablet.domain.model.WeatherLocation

interface SettingsRepository {
    val settings: Flow<UserSettings>
    suspend fun setAmbientTimeout(seconds: Int)
    suspend fun setNightModeDim(enabled: Boolean)
    suspend fun setKeepScreenOn(enabled: Boolean)
    suspend fun setAmbientPhotoUri(uri: String?)
    suspend fun setAmbientWallpaperId(id: String)
    suspend fun setAmbientSlideSeconds(seconds: Int)
    suspend fun setAmbientSlideshowUris(uris: List<String>)
    suspend fun setWeatherLocation(location: WeatherLocation)
    suspend fun setHomeBackend(backend: HomeBackend)
    suspend fun setHaConfig(baseUrl: String, accessToken: String, allowCleartext: Boolean)
    suspend fun setMqttBrokerUrl(url: String)
    suspend fun setOnboardingCompleted(completed: Boolean)
    suspend fun setHiddenHomeDeviceTypes(types: Set<DeviceType>)
}

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore("nest_hub_settings")

class UserSettingsRepository(private val context: Context) : SettingsRepository {
    private val secureTokens = SecureTokenStore(context)

    override val settings: Flow<UserSettings> =
        context.dataStore.data.map { prefs ->
            val slideshow =
                prefs[Keys.AMBIENT_SLIDESHOW]
                    ?.split('|')
                    ?.filter { it.isNotBlank() }
                    .orEmpty()
            UserSettings(
                ambientTimeoutSeconds = prefs[Keys.AMBIENT_TIMEOUT] ?: 120,
                nightModeDimEnabled = prefs[Keys.NIGHT_DIM] ?: false,
                keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: true,
                ambientPhotoUri = prefs[Keys.AMBIENT_PHOTO],
                ambientSlideshowUris = slideshow,
                ambientWallpaperId = prefs[Keys.AMBIENT_WALLPAPER] ?: AmbientWallpapers.AUTO,
                ambientSlideSeconds = prefs[Keys.AMBIENT_SLIDE_SEC] ?: 60,
                weatherLocation =
                    WeatherLocation(
                        name = prefs[Keys.WEATHER_NAME] ?: "Leiria",
                        latitude = prefs[Keys.WEATHER_LAT]?.toDoubleOrNull() ?: 39.7436,
                        longitude = prefs[Keys.WEATHER_LON]?.toDoubleOrNull() ?: -8.8071,
                        country = prefs[Keys.WEATHER_COUNTRY] ?: "PT",
                    ),
                homeBackend = HomeBackend.valueOf(prefs[Keys.HOME_BACKEND] ?: HomeBackend.DEMO.name),
                haBaseUrl = prefs[Keys.HA_BASE_URL] ?: "",
                haAccessToken = secureTokens.getHaToken(),
                allowHaCleartext = prefs[Keys.HA_CLEARTEXT] ?: true,
                googleHomeLinked = prefs[Keys.GOOGLE_HOME_LINKED] ?: false,
                mqttBrokerUrl = prefs[Keys.MQTT_BROKER] ?: "",
                onboardingCompleted =
                    prefs[Keys.ONBOARDING_DONE]
                        ?: (prefs[Keys.HA_BASE_URL]?.isNotBlank() == true && prefs[Keys.HOME_BACKEND] != HomeBackend.DEMO.name),
                hiddenHomeDeviceTypes = decodeHiddenTypes(prefs[Keys.HOME_HIDDEN_TYPES]),
            )
        }

    override suspend fun setAmbientTimeout(seconds: Int) {
        context.dataStore.edit { it[Keys.AMBIENT_TIMEOUT] = seconds }
    }

    override suspend fun setNightModeDim(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NIGHT_DIM] = enabled }
    }

    override suspend fun setKeepScreenOn(enabled: Boolean) {
        context.dataStore.edit { it[Keys.KEEP_SCREEN_ON] = enabled }
    }

    override suspend fun setAmbientPhotoUri(uri: String?) {
        context.dataStore.edit {
            if (uri == null) it.remove(Keys.AMBIENT_PHOTO) else it[Keys.AMBIENT_PHOTO] = uri
        }
    }

    override suspend fun setAmbientWallpaperId(id: String) {
        context.dataStore.edit { it[Keys.AMBIENT_WALLPAPER] = id }
    }

    override suspend fun setAmbientSlideSeconds(seconds: Int) {
        context.dataStore.edit { it[Keys.AMBIENT_SLIDE_SEC] = seconds.coerceIn(15, 600) }
    }

    override suspend fun setAmbientSlideshowUris(uris: List<String>) {
        context.dataStore.edit {
            if (uris.isEmpty()) it.remove(Keys.AMBIENT_SLIDESHOW) else it[Keys.AMBIENT_SLIDESHOW] = uris.joinToString("|")
        }
    }

    override suspend fun setWeatherLocation(location: WeatherLocation) {
        context.dataStore.edit {
            it[Keys.WEATHER_NAME] = location.name
            it[Keys.WEATHER_LAT] = location.latitude.toString()
            it[Keys.WEATHER_LON] = location.longitude.toString()
            it[Keys.WEATHER_COUNTRY] = location.country
        }
    }

    override suspend fun setHomeBackend(backend: HomeBackend) {
        context.dataStore.edit { it[Keys.HOME_BACKEND] = backend.name }
    }

    override suspend fun setMqttBrokerUrl(url: String) {
        context.dataStore.edit { it[Keys.MQTT_BROKER] = url.trim() }
    }

    override suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { it[Keys.ONBOARDING_DONE] = completed }
    }

    override suspend fun setHiddenHomeDeviceTypes(types: Set<DeviceType>) {
        val encoded = types.joinToString(",") { it.name }
        context.dataStore.edit {
            if (encoded.isBlank()) it.remove(Keys.HOME_HIDDEN_TYPES) else it[Keys.HOME_HIDDEN_TYPES] = encoded
        }
    }

    private fun decodeHiddenTypes(raw: String?): Set<DeviceType> {
        if (raw.isNullOrBlank()) return emptySet()
        return raw.split(',').mapNotNull { runCatching { DeviceType.valueOf(it) }.getOrNull() }.toSet()
    }

    override suspend fun setHaConfig(baseUrl: String, accessToken: String, allowCleartext: Boolean) {
        if (accessToken.isNotBlank()) {
            secureTokens.setHaToken(accessToken.trim())
        }
        context.dataStore.edit {
            it[Keys.HA_BASE_URL] = baseUrl.trim()
            it.remove(Keys.HA_TOKEN)
            it[Keys.HA_CLEARTEXT] = allowCleartext
        }
    }

    private object Keys {
        val AMBIENT_TIMEOUT = intPreferencesKey("ambient_timeout")
        val NIGHT_DIM = booleanPreferencesKey("night_dim")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val AMBIENT_PHOTO = stringPreferencesKey("ambient_photo")
        val AMBIENT_SLIDESHOW = stringPreferencesKey("ambient_slideshow")
        val AMBIENT_WALLPAPER = stringPreferencesKey("ambient_wallpaper")
        val AMBIENT_SLIDE_SEC = intPreferencesKey("ambient_slide_sec")
        val WEATHER_NAME = stringPreferencesKey("weather_name")
        val WEATHER_LAT = stringPreferencesKey("weather_lat")
        val WEATHER_LON = stringPreferencesKey("weather_lon")
        val WEATHER_COUNTRY = stringPreferencesKey("weather_country")
        val HOME_BACKEND = stringPreferencesKey("home_backend")
        val HA_BASE_URL = stringPreferencesKey("ha_base_url")
        val HA_TOKEN = stringPreferencesKey("ha_token")
        val HA_CLEARTEXT = booleanPreferencesKey("ha_cleartext")
        val GOOGLE_HOME_LINKED = booleanPreferencesKey("google_home_linked")
        val MQTT_BROKER = stringPreferencesKey("mqtt_broker")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val HOME_HIDDEN_TYPES = stringPreferencesKey("home_hidden_types")
    }
}