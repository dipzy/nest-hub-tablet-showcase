package pt.nesthub.tablet.data.weather

import com.google.gson.Gson
import pt.nesthub.tablet.domain.model.GeocodingResult
import pt.nesthub.tablet.domain.model.WeatherLocation
import pt.nesthub.tablet.domain.model.WeatherSnapshot

class CachingWeatherRepository(
    private val remote: OpenMeteoWeatherRepository,
    private val dao: WeatherCacheDao,
    private val gson: Gson = Gson(),
) : WeatherRepository {
    override suspend fun fetchWeather(location: WeatherLocation): Result<WeatherSnapshot> {
        val key = weatherCacheKey(location.latitude, location.longitude)
        val network = remote.fetchWeather(location)
        network.onSuccess { snap ->
            dao.upsert(
                WeatherCacheEntity(
                    cacheKey = key,
                    json = gson.toJson(snap),
                    updatedAtMillis = System.currentTimeMillis(),
                ),
            )
        }
        return network
    }

    override suspend fun cachedWeather(location: WeatherLocation): WeatherSnapshot? {
        val entity = dao.get(weatherCacheKey(location.latitude, location.longitude)) ?: return null
        return runCatching { gson.fromJson(entity.json, WeatherSnapshot::class.java) }.getOrNull()
    }

    override suspend fun searchCities(query: String): Result<List<GeocodingResult>> = remote.searchCities(query)
}