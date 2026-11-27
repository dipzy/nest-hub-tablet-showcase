package pt.nesthub.tablet.ui.theme

import androidx.compose.ui.graphics.Color
import java.time.LocalTime

fun ambientGradientColors(weatherCode: Int?, nightDim: Boolean): List<Color> {
    if (nightDim) {
        return listOf(Color(0xFF050505), Color(0xFF101018), Color(0xFF0A0A12))
    }
    val hour = LocalTime.now().hour
    val rainy = weatherCode in listOf(61, 63, 65, 80, 81, 82, 95)
    return when {
        hour in 6..8 -> listOf(Color(0xFFFFB75E), Color(0xFFED8F03), Color(0xFF3A1C71))
        hour in 18..21 -> listOf(Color(0xFF2C3E50), Color(0xFF4CA1AF), Color(0xFF1A1A2E))
        rainy -> listOf(Color(0xFF232526), Color(0xFF414345), Color(0xFF1B262C))
        else -> listOf(Color(0xFF0F2027), Color(0xFF203A43), Color(0xFF2C5364))
    }
}