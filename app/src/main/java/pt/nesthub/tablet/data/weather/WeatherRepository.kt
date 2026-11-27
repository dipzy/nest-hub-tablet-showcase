package pt.nesthub.tablet.data.weather

import pt.nesthub.tablet.domain.model.GeocodingResult
import pt.nesthub.tablet.domain.model.WeatherLocation
import pt.nesthub.tablet.domain.model.WeatherSnapshot

interface WeatherRepository {
    suspend fun fetchWeather(location: WeatherLocation): Result<WeatherSnapshot>
    suspend fun cachedWeather(location: WeatherLocation): WeatherSnapshot? = null
    suspend fun searchCities(query: String): Result<List<GeocodingResult>>
}