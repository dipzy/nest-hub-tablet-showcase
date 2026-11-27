package pt.nesthub.tablet.data.weather

import retrofit2.http.GET
import retrofit2.http.Query

interface OpenMeteoApi {
    @GET("v1/forecast")
    suspend fun forecast(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("current") current: String = "temperature_2m,weather_code",
        @Query("daily") daily: String = "weather_code,temperature_2m_max,temperature_2m_min",
        @Query("hourly") hourly: String = "temperature_2m,weather_code",
        @Query("timezone") timezone: String = "auto",
        @Query("forecast_days") forecastDays: Int = 5,
    ): ForecastResponse

    @GET("v1/search")
    suspend fun geocode(
        @Query("name") name: String,
        @Query("count") count: Int = 8,
        @Query("language") language: String = "pt",
        @Query("format") format: String = "json",
    ): GeocodingResponse
}

data class ForecastResponse(
    val latitude: Double,
    val longitude: Double,
    val current: CurrentDto,
    val hourly: HourlyDto?,
    val daily: DailyDto?,
)

data class CurrentDto(
    val temperature_2m: Double,
    val weather_code: Int,
)

data class HourlyDto(
    val time: List<String>,
    val temperature_2m: List<Double>,
    val weather_code: List<Int>,
)

data class DailyDto(
    val time: List<String>,
    val temperature_2m_max: List<Double>,
    val temperature_2m_min: List<Double>,
    val weather_code: List<Int>,
)

data class GeocodingResponse(val results: List<GeocodeDto>?)

data class GeocodeDto(
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val country_code: String,
    val admin1: String?,
)