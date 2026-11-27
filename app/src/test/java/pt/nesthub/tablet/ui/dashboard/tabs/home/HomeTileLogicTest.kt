package pt.nesthub.tablet.ui.dashboard.tabs.home

import org.junit.Assert.assertEquals
import org.junit.Test
import pt.nesthub.tablet.domain.model.DeviceType
import pt.nesthub.tablet.domain.model.SmartDevice

class HomeTileLogicTest {
    private fun device(
        id: String,
        room: String = "Sala",
        name: String = "Candeeiro",
        type: DeviceType = DeviceType.LIGHT,
        isOn: Boolean = false,
        brightness: Int? = null,
    ) = SmartDevice(id, room, name, type, isOn, brightness, targetTempC = null)

    @Test
    fun `tipo de cartao`() {
        assertEquals(TileKind.OUTLET, HomeTileLogic.kindOf(device("1", name = "Tomada LED", type = DeviceType.OUTLET)))
        assertEquals(TileKind.LED, HomeTileLogic.kindOf(device("2", name = "Fita do quarto")))
        assertEquals(TileKind.LED, HomeTileLogic.kindOf(device("3", name = "LEDs TV")))
        assertEquals(TileKind.LIGHT, HomeTileLogic.kindOf(device("4", name = "Teto")))
    }

    @Test
    fun `linha de estado`() {
        assertEquals("Desligada", HomeTileLogic.statusLine(device("1", brightness = 40)))
        assertEquals("Ligada · 40 %", HomeTileLogic.statusLine(device("1", isOn = true, brightness = 40)))
        assertEquals("Ligada", HomeTileLogic.statusLine(device("1", isOn = true)))
        assertEquals("Ligada", HomeTileLogic.statusLine(device("1", type = DeviceType.OUTLET, isOn = true, brightness = 40)))
    }

    @Test
    fun `resumo conta so luzes e tomadas`() {
        assertEquals("Sem luzes nem tomadas", HomeTileLogic.summary(listOf(device("t", type = DeviceType.THERMOSTAT))))
        assertEquals("Tudo desligado", HomeTileLogic.summary(listOf(device("1"), device("2"))))
        assertEquals("1 ligado de 2", HomeTileLogic.summary(listOf(device("1", isOn = true), device("2"))))
        assertEquals(
            "2 ligados de 3",
            HomeTileLogic.summary(
                listOf(
                    device("1", isOn = true),
                    device("2", type = DeviceType.OUTLET, isOn = true),
                    device("3"),
                    device("c", type = DeviceType.COVER, isOn = true),
                ),
            ),
        )
    }

    @Test
    fun `divisoes e filtro`() {
        val all = listOf(device("1", room = "Sala"), device("2", room = "Quarto"), device("3", room = "Sala"))
        assertEquals(listOf("Quarto", "Sala"), HomeTileLogic.rooms(all))
        assertEquals(listOf("1", "3"), HomeTileLogic.inRoom(all, "Sala").map { it.id })
        assertEquals(3, HomeTileLogic.inRoom(all, null).size)
    }

    @Test
    fun `apagar tudo so mexe no que esta ligado`() {
        val all =
            listOf(
                device("1", isOn = true),
                device("2"),
                device("3", type = DeviceType.OUTLET, isOn = true),
                device("4", type = DeviceType.COVER, isOn = true),
            )
        assertEquals(listOf("1", "3"), HomeTileLogic.onesToSwitchOff(all).map { it.id })
    }
}
