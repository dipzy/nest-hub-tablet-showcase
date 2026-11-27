package pt.nesthub.tablet.data.adapters.mqtt

data class MqttBrokerEndpoint(val host: String, val port: Int, val tls: Boolean)

fun parseMqttBrokerUrl(raw: String): MqttBrokerEndpoint? {
    val trimmed = raw.trim()
    if (trimmed.isBlank()) return null
    val tls =
        trimmed.startsWith("ssl://", ignoreCase = true) ||
            trimmed.startsWith("mqtts://", ignoreCase = true)
    val withoutScheme =
        trimmed
            .removePrefix("tcp://")
            .removePrefix("mqtt://")
            .removePrefix("ssl://")
            .removePrefix("mqtts://")
    val slash = withoutScheme.indexOf('/')
    val hostPort = if (slash >= 0) withoutScheme.substring(0, slash) else withoutScheme
    val parts = hostPort.split(":")
    if (parts.isEmpty() || parts[0].isBlank()) return null
    val host = parts[0]
    val defaultPort = if (tls) 8883 else 1883
    val port = parts.getOrNull(1)?.toIntOrNull() ?: defaultPort
    return MqttBrokerEndpoint(host, port, tls)
}