package pt.nesthub.tablet.data.adapters.mqtt

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import pt.nesthub.tablet.domain.model.DeviceType

class Zigbee2MqttParserTest {
    @Test
    fun parseStateTopic_acceptsFriendlyNameOnly() {
        assertEquals("Sala", Zigbee2MqttParser.parseStateTopic("zigbee2mqtt/Sala"))
        assertNull(Zigbee2MqttParser.parseStateTopic("zigbee2mqtt/Sala/set"))
    }

    @Test
    fun parseDevice_lightBrightness() {
        val device = Zigbee2MqttParser.parseDevice("Luz", """{"state":"ON","brightness":120}""", null)
        assertNotNull(device)
        assertEquals(DeviceType.LIGHT, device!!.type)
        assertEquals(120, device.brightness)
    }

    @Test
    fun parseBrokerUrl_defaultsPort() {
        val endpoint = parseMqttBrokerUrl("tcp://192.168.1.5")
        assertNotNull(endpoint)
        assertEquals(1883, endpoint!!.port)
        assertEquals("192.168.1.5", endpoint.host)
    }
}