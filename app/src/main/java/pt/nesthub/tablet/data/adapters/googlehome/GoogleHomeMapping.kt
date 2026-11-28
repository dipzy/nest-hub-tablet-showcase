package pt.nesthub.tablet.data.adapters.googlehome

import pt.nesthub.tablet.domain.model.DeviceType
import pt.nesthub.tablet.domain.model.LightColor

/**
 * Regras puras da ligação à Google Home, sem tipos do SDK, para poderem ser testadas sem o tablet.
 *
 * O Matter (e as Home APIs) usam o nível de brilho de 0 a 254; a app mostra 0 a 100 %.
 * A cor também vem de 0 a 254 (tonalidade e saturação); a app usa graus (0–359) e percentagem.
 */
object GoogleHomeMapping {
    const val MATTER_MAX_LEVEL = 254
    const val NO_ROOM = "Sem divisão"

    /** Nível Matter (0–254) → percentagem (0–100). Nulo quando o dispositivo não tem brilho. */
    fun levelToPercent(level: Int?): Int? {
        if (level == null) return null
        val clamped = level.coerceIn(0, MATTER_MAX_LEVEL)
        return Math.round(clamped * 100f / MATTER_MAX_LEVEL)
    }

    /** Percentagem (0–100) → nível Matter (1–254). Nunca 0: com «with on/off», 0 apagaria a luz. */
    fun percentToLevel(percent: Int): Int {
        val clamped = percent.coerceIn(0, 100)
        return Math.round(clamped * MATTER_MAX_LEVEL / 100f).coerceIn(1, MATTER_MAX_LEVEL)
    }

    /**
     * Que tipo de cartão mostrar. Uma tomada é tomada mesmo que o nome tenha «luz»;
     * fitas LED aparecem nas Home APIs como luzes, por isso ficam LIGHT.
     */
    fun deviceType(isPlug: Boolean, isLight: Boolean): DeviceType? =
        when {
            isPlug -> DeviceType.OUTLET
            isLight -> DeviceType.LIGHT
            else -> null
        }

    fun roomName(name: String?): String = name?.trim()?.takeIf { it.isNotEmpty() } ?: NO_ROOM

    /** Graus (0–359) → tonalidade Matter (0–254). */
    fun hueToMatter(degrees: Int): Int {
        val normalized = ((degrees % 360) + 360) % 360
        return Math.round(normalized * MATTER_MAX_LEVEL / 360f).coerceIn(0, MATTER_MAX_LEVEL)
    }

    /** Tonalidade Matter (0–254) → graus (0–359). */
    fun matterToHue(value: Int): Int = Math.round(value.coerceIn(0, MATTER_MAX_LEVEL) * 360f / MATTER_MAX_LEVEL) % 360

    /** Percentagem (0–100) → saturação Matter (0–254). */
    fun saturationToMatter(percent: Int): Int = Math.round(percent.coerceIn(0, 100) * MATTER_MAX_LEVEL / 100f)

    /** Saturação Matter (0–254) → percentagem (0–100). */
    fun matterToSaturation(value: Int): Int = Math.round(value.coerceIn(0, MATTER_MAX_LEVEL) * 100f / MATTER_MAX_LEVEL)

    /** Cor a mostrar a partir dos atributos do dispositivo; nula se faltar algum. */
    fun colorOf(hue: Int?, saturation: Int?): LightColor? {
        if (hue == null || saturation == null) return null
        return LightColor(matterToHue(hue), matterToSaturation(saturation))
    }
}
