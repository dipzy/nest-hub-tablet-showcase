package pt.nesthub.tablet.ui.dashboard.tabs.home

import pt.nesthub.tablet.domain.model.DeviceType
import pt.nesthub.tablet.domain.model.SmartDevice

/** Ícone a usar num cartão da aba Casa. */
enum class TileKind { LIGHT, LED, OUTLET }

/** Contas e textos da aba Casa, sem Compose, para serem testados. */
object HomeTileLogic {
    private val ledWords = listOf("led", "fita", "strip")

    fun isToggleable(device: SmartDevice): Boolean =
        device.type == DeviceType.LIGHT || device.type == DeviceType.OUTLET

    fun kindOf(device: SmartDevice): TileKind =
        when {
            device.type == DeviceType.OUTLET -> TileKind.OUTLET
            ledWords.any { device.name.contains(it, ignoreCase = true) } -> TileKind.LED
            else -> TileKind.LIGHT
        }

    /** «Ligada · 70 %», «Ligada» ou «Desligada» (luz, fita e tomada são femininas). */
    fun statusLine(device: SmartDevice): String =
        when {
            !device.isOn -> "Desligada"
            device.type == DeviceType.LIGHT && device.brightness != null -> "Ligada · ${device.brightness} %"
            else -> "Ligada"
        }

    /** «Tudo desligado», «1 ligado de 5» ou «3 ligados de 5». */
    fun summary(devices: List<SmartDevice>): String {
        val toggleable = devices.filter(::isToggleable)
        if (toggleable.isEmpty()) return "Sem luzes nem tomadas"
        val on = toggleable.count { it.isOn }
        return when (on) {
            0 -> "Tudo desligado"
            1 -> "1 ligado de ${toggleable.size}"
            else -> "$on ligados de ${toggleable.size}"
        }
    }

    fun rooms(devices: List<SmartDevice>): List<String> = devices.map { it.room }.distinct().sorted()

    /** `null` = todas as divisões. */
    fun inRoom(devices: List<SmartDevice>, room: String?): List<SmartDevice> =
        if (room == null) devices else devices.filter { it.room == room }

    fun onesToSwitchOff(devices: List<SmartDevice>): List<SmartDevice> =
        devices.filter { isToggleable(it) && it.isOn }
}
