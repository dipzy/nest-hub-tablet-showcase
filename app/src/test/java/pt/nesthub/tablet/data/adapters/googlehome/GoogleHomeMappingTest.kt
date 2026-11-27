package pt.nesthub.tablet.data.adapters.googlehome

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import pt.nesthub.tablet.domain.model.DeviceType

class GoogleHomeMappingTest {
    @Test
    fun `nivel Matter passa a percentagem`() {
        assertEquals(0, GoogleHomeMapping.levelToPercent(0))
        assertEquals(50, GoogleHomeMapping.levelToPercent(127))
        assertEquals(100, GoogleHomeMapping.levelToPercent(254))
        assertEquals(100, GoogleHomeMapping.levelToPercent(300))
        assertNull(GoogleHomeMapping.levelToPercent(null))
    }

    @Test
    fun `percentagem passa a nivel Matter sem chegar a zero`() {
        assertEquals(1, GoogleHomeMapping.percentToLevel(0))
        assertEquals(127, GoogleHomeMapping.percentToLevel(50))
        assertEquals(254, GoogleHomeMapping.percentToLevel(100))
        assertEquals(254, GoogleHomeMapping.percentToLevel(150))
    }

    @Test
    fun `ida e volta mantem a percentagem`() {
        for (percent in 1..100) {
            assertEquals(percent, GoogleHomeMapping.levelToPercent(GoogleHomeMapping.percentToLevel(percent)))
        }
    }

    @Test
    fun `tomada ganha a luz e o resto fica de fora`() {
        assertEquals(DeviceType.OUTLET, GoogleHomeMapping.deviceType(isPlug = true, isLight = true))
        assertEquals(DeviceType.LIGHT, GoogleHomeMapping.deviceType(isPlug = false, isLight = true))
        assertNull(GoogleHomeMapping.deviceType(isPlug = false, isLight = false))
    }

    @Test
    fun `divisao vazia tem nome por omissao`() {
        assertEquals("Sala", GoogleHomeMapping.roomName(" Sala "))
        assertEquals(GoogleHomeMapping.NO_ROOM, GoogleHomeMapping.roomName(null))
        assertEquals(GoogleHomeMapping.NO_ROOM, GoogleHomeMapping.roomName("  "))
    }
}
