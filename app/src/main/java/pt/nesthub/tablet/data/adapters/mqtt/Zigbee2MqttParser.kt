package pt.nesthub.tablet.data.adapters.mqtt

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import pt.nesthub.tablet.domain.model.DeviceType
import pt.nesthub.tablet.domain.model.SmartDevice

object Zigbee2MqttParser {
    const val TOPIC_PREFIX = "zigbee2mqtt/"

    fun deviceId(friendlyName: String): String = "z2m:$friendlyName"

    fun friendlyNameFromId(entityId: String): String =
        entityId.removePrefix("z2m:")

    fun setTopic(friendlyName: String): String = "${TOPIC_PREFIX}${friendlyName}/set"

    fun parseStateTopic(topic: String): String? {
        if (!topic.startsWith(TOPIC_PREFIX)) return null
        val remainder = topic.removePrefix(TOPIC_PREFIX)
        if (remainder.contains('/')) return null
        return remainder
    }

    fun parseDevice(friendlyName: String, payload: String, existing: SmartDevice?): SmartDevice? {
        val json =
            runCatching { JsonParser.parseString(payload).asJsonObject }.getOrNull() ?: return null
        if (json.has("configure")) return null
        var type = existing?.type ?: DeviceType.OUTLET
        var isOn = existing?.isOn ?: false
        var brightness = existing?.brightness
        var coverPosition = existing?.coverPosition
        var targetTemp = existing?.targetTempC

        readState(json)?.let { state ->
            isOn = state == "ON" || state == "OPEN"
            type =
                when (state) {
                    "OPEN", "CLOSE" -> DeviceType.COVER
                    else -> if (json.has("brightness")) DeviceType.LIGHT else type
                }
        }
        if (json.has("brightness")) {
            type = DeviceType.LIGHT
            brightness = json.get("brightness").asInt.coerceIn(0, 254)
            isOn = brightness > 0
        }
        if (json.has("position")) {
            type = DeviceType.COVER
            coverPosition = json.get("position").asInt.coerceIn(0, 100)
            isOn = coverPosition > 0
        }
        if (json.has("current_heating_setpoint")) {
            type = DeviceType.THERMOSTAT
            targetTemp = json.get("current_heating_setpoint").asFloat
        }
        return SmartDevice(
            id = deviceId(friendlyName),
            room = "Dispositivos Zigbee",
            name = friendlyName,
            type = type,
            isOn = isOn,
            brightness = brightness,
            targetTempC = targetTemp,
            coverPosition = coverPosition,
        )
    }

    fun powerPayload(on: Boolean): String =
        JsonObject().apply { addProperty("state", if (on) "ON" else "OFF") }.toString()

    fun brightnessPayload(brightness: Int): String {
        val clamped = brightness.coerceIn(0, 254)
        return JsonObject().apply {
            addProperty("state", if (clamped > 0) "ON" else "OFF")
            addProperty("brightness", clamped)
        }.toString()
    }

    fun coverPositionPayload(position: Int): String =
        JsonObject().apply { addProperty("position", position.coerceIn(0, 100)) }.toString()

    private fun readState(json: JsonObject): String? {
        if (!json.has("state")) return null
        return json.get("state").asString
    }
}