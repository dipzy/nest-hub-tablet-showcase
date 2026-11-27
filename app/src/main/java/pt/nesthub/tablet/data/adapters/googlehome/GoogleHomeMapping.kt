package pt.nesthub.tablet.data.adapters.googlehome

import pt.nesthub.tablet.domain.model.DeviceType

/**
 * Regras puras da ligação à Google Home, sem tipos do SDK, para poderem ser testadas sem o tablet.
 *
 * O Matter (e as Home APIs) usam o nível de brilho de 0 a 254; a app mostra 0 a 100 %.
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
}
