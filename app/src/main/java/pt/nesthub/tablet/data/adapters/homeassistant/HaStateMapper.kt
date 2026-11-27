package pt.nesthub.tablet.data.adapters.homeassistant

import com.google.gson.JsonObject
import pt.nesthub.tablet.domain.model.DeviceType
import pt.nesthub.tablet.domain.model.SmartDevice

object HaStateMapper {
    private val supportedDomains = setOf("light", "switch", "climate", "cover", "camera", "scene")

    fun mapStates(
        states: List<HaStateDto>,
        baseUrl: String,
        roomResolver: (String) -> String?,
    ): List<SmartDevice> =
        states
            .filter { supportedDomains.contains(it.entity_id.substringBefore('.')) }
            .filter(::isVisibleState)
            .mapNotNull { mapOne(it, baseUrl, roomResolver) }
            .sortedWith(compareBy({ it.room }, { it.name }))

    fun mapOne(
        state: HaStateDto,
        baseUrl: String,
        roomResolver: (String) -> String?,
    ): SmartDevice? {
        if (!isVisibleState(state)) return null
        val domain = state.entity_id.substringBefore('.')
        val attrs = state.attributes
        val friendly = attrs?.get("friendly_name")?.asString ?: state.entity_id
        val room = roomResolver(state.entity_id)?.takeIf { it.isNotBlank() } ?: "Sem divisão"
        return when (domain) {
            "light" -> {
                val on = state.state == "on"
                val bri = attrs?.get("brightness")?.asInt?.let { (it / 255f * 100).toInt() }
                SmartDevice(state.entity_id, room, friendly, DeviceType.LIGHT, on, bri, null)
            }
            "switch" ->
                SmartDevice(state.entity_id, room, friendly, DeviceType.OUTLET, state.state == "on", null, null)
            "climate" -> {
                val temp = attrs?.get("temperature")?.asFloat ?: attrs?.get("current_temperature")?.asFloat
                SmartDevice(
                    state.entity_id,
                    room,
                    friendly,
                    DeviceType.THERMOSTAT,
                    state.state != "off",
                    null,
                    temp,
                )
            }
            "cover" -> {
                val pos = attrs?.get("current_position")?.asInt ?: if (state.state == "open") 100 else 0
                SmartDevice(state.entity_id, room, friendly, DeviceType.COVER, pos > 0, null, null, coverPosition = pos)
            }
            "camera" -> {
                val snap =
                    if (baseUrl.isNotBlank()) {
                        "${baseUrl.trimEnd('/')}/api/camera_proxy/${state.entity_id}"
                    } else {
                        null
                    }
                SmartDevice(state.entity_id, room, friendly, DeviceType.CAMERA, state.state != "unavailable", null, null, cameraSnapshotPath = snap)
            }
            "scene" ->
                SmartDevice(state.entity_id, room, friendly, DeviceType.SCENE, false, null, null)
            else -> null
        }
    }

    private fun isVisibleState(state: HaStateDto): Boolean {
        if (state.state.equals("unavailable", ignoreCase = true)) return false
        val hidden = state.attributes?.get("hidden")?.asBoolean
        return hidden != true
    }
}

data class HaStateDto(
    val entity_id: String,
    val state: String,
    val attributes: JsonObject?,
)