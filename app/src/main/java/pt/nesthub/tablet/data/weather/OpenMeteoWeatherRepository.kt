package pt.nesthub.tablet.data.weather

import pt.nesthub.tablet.domain.model.CurrentWeather
import pt.nesthub.tablet.domain.model.DailyForecast
import pt.nesthub.tablet.domain.model.GeocodingResult
import pt.nesthub.tablet.domain.model.HourlyForecast
import pt.nesthub.tablet.domain.model.WeatherLocation
import pt.nesthub.tablet.domain.model.WeatherSnapshot
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

class OpenMeteoWeatherRepository : WeatherRepository {
    private val forecastApi: OpenMeteoApi =
        Retrofit.Builder()
            .baseUrl("https://api.open-meteo.com/")
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(OpenMeteoApi::class.java)

    private val geocodeApi: OpenMeteoApi =
        Retrofit.Builder()
            .baseUrl("https://geocoding-api.open-meteo.com/")
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(OpenMeteoApi::class.java)

    override suspend fun fetchWeather(location: WeatherLocation): Result<WeatherSnapshot> =
        runCatching {
            val response = forecastApi.forecast(location.latitude, location.longitude)
            val hourly = response.hourly
            val daily = response.daily
            val nowHour = LocalDateTime.now().hour
            val hourlyItems =
                hourly?.let {
                    it.time.indices
                        .filter { index -> parseHour(it.time[index]) >= nowHour }
                        .take(6)
                        .map { index ->
                            HourlyForecast(
                                timeLabel = formatHourLabel(it.time[index]),
                                temperatureC = it.temperature_2m[index],
                                weatherCode = it.weather_code[index],
                            )
                        }
                }.orEmpty()
            val dailyItems =
                daily?.let {
                    it.time.indices.take(5).map { index ->
                        DailyForecast(
                            dayLabel = formatDayLabel(it.time[index]),
                            highC = it.temperature_2m_max[index],
                            lowC = it.temperature_2m_min[index],
                            weatherCode = it.weather_code[index],
                        )
                    }
                }.orEmpty()
            val high = daily?.temperature_2m_max?.firstOrNull() ?: response.current.temperature_2m
            val low = daily?.temperature_2m_min?.firstOrNull() ?: response.current.temperature_2m
            WeatherSnapshot(
                location = location,
                current =
                    CurrentWeather(
                        temperatureC = response.current.temperature_2m,
                        condition = weatherCodeToPt(response.current.weather_code),
                        highC = high,
                        lowC = low,
                        weatherCode = response.current.weather_code,
                    ),
                hourly = hourlyItems,
                daily = dailyItems,
            )
        }

    override suspend fun searchCities(query: String): Result<List<GeocodingResult>> =
        runCatching {
            geocodeApi.geocode(query).results.orEmpty().map {
                GeocodingResult(
                    name = it.name,
                    latitude = it.latitude,
                    longitude = it.longitude,
                    country = it.country_code,
                    admin1 = it.admin1,
                )
            }
        }

    private fun parseHour(iso: String): Int =
        runCatching {
            LocalDateTime.parse(iso, DateTimeFormatter.ISO_DATE_TIME).hour
        }.getOrDefault(0)

    private fun formatHourLabel(iso: String): String =
        runCatching {
            val dt = LocalDateTime.parse(iso, DateTimeFormatter.ISO_DATE_TIME)
            dt.format(DateTimeFormatter.ofPattern("HH:mm", Locale("pt", "PT")))
        }.getOrDefault(iso)

    private fun formatDayLabel(iso: String): String =
        runCatching {
            val dt = java.time.LocalDate.parse(iso)
            dt.format(DateTimeFormatter.ofPattern("EEE", Locale("pt", "PT")))
        }.getOrDefault(iso)
}

fun weatherCodeToPt(code: Int): String =
    when (code) {
        0 -> "Céu limpo"
        1, 2 -> "Parcialmente nublado"
        3 -> "Nublado"
        45, 48 -> "Neblina"
        51, 53, 55 -> "Chuvisco"
        61, 63, 65 -> "Chuva"
        71, 73, 75 -> "Neve"
        80, 81, 82 -> "Aguaceiros"
        95, 96, 99 -> "Trovoada"
        else -> "Tempo variável"
    }