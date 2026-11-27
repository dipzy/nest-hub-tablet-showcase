package pt.nesthub.tablet.data.adapters.homeassistant

import com.google.gson.JsonObject
import org.junit.Assert.assertEquals
import org.junit.Test
import pt.nesthub.tablet.domain.model.DeviceType

class HaStateMapperTest {
    @Test
    fun maps_light_entity() {
        val attrs = JsonObject()
        attrs.addProperty("friendly_name", "Luz sala")
        attrs.addProperty("brightness", 128)
        val dto = HaStateDto("light.sala", "on", attrs)
        val mapped = HaStateMapper.mapOne(dto, "http://ha.local:8123") { _ -> "Sala" }
        requireNotNull(mapped)
        assertEquals(DeviceType.LIGHT, mapped.type)
        assertEquals(50, mapped.brightness)
    }
}