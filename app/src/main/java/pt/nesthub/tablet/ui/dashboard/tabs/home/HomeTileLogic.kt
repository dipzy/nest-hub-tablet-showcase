package pt.nesthub.tablet.ui.dashboard.tabs.home

import pt.nesthub.tablet.domain.model.DeviceType
import pt.nesthub.tablet.domain.model.LightColor
import pt.nesthub.tablet.domain.model.SmartDevice

/** Ícone a usar num cartão da aba Casa. */
enum class TileKind { LIGHT, LED, OUTLET }

/** Uma das cores rápidas do cartão de uma luz RGB. */
data class ColorChoice(val name: String, val color: LightColor)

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

    /** Cores rápidas para fitas LED e lâmpadas de cor. */
    val palette: List<ColorChoice> =
        listOf(
            ColorChoice("Branco quente", LightColor(35, 30)),
            ColorChoice("Branco", LightColor(0, 0)),
            ColorChoice("Vermelho", LightColor(0, 100)),
            ColorChoice("Laranja", LightColor(25, 100)),
            ColorChoice("Amarelo", LightColor(50, 100)),
            ColorChoice("Verde", LightColor(120, 100)),
            ColorChoice("Ciano", LightColor(185, 100)),
            ColorChoice("Azul", LightColor(230, 100)),
            ColorChoice("Roxo", LightColor(275, 100)),
            ColorChoice("Rosa", LightColor(320, 100)),
        )

    /** A paleta só aparece numa luz de cor que esteja ligada. */
    fun showsPalette(device: SmartDevice): Boolean =
        device.type == DeviceType.LIGHT && device.supportsColor && device.isOn

    /**
     * Cor da paleta que corresponde à cor atual (para a marcar), ou nula se a luz estiver
     * numa cor que não é da paleta. A conversão para o Matter arredonda, daí a margem.
     */
    fun selectedChoice(color: LightColor?): ColorChoice? {
        if (color == null) return null
        return palette.firstOrNull { choice ->
            val target = choice.color
            val saturationClose = kotlin.math.abs(target.saturation - color.saturation) <= 10
            // Sem saturação (branco) a tonalidade não conta.
            val hueClose = target.saturation == 0 || hueDistance(target.hue, color.hue) <= 8
            saturationClose && hueClose
        }
    }

    private fun hueDistance(a: Int, b: Int): Int {
        val d = kotlin.math.abs(a - b) % 360
        return if (d > 180) 360 - d else d
    }
}
