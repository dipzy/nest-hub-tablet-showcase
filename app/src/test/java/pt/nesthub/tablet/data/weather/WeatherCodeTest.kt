package pt.nesthub.tablet.data.weather

import org.junit.Assert.assertEquals
import org.junit.Test

class WeatherCodeTest {
    @Test
    fun weatherCode_mapsClearSky() {
        assertEquals("Céu limpo", weatherCodeToPt(0))
    }

    @Test
    fun weatherCode_mapsRain() {
        assertEquals("Chuva", weatherCodeToPt(63))
    }

    @Test
    fun weatherCode_unknownFallsBack() {
        assertEquals("Tempo variável", weatherCodeToPt(1234))
    }
}