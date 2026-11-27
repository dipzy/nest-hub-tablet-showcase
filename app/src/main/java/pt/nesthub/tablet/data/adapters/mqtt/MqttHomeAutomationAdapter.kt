package pt.nesthub.tablet.data.adapters.mqtt

import com.hivemq.client.mqtt.MqttClient
import com.hivemq.client.mqtt.datatypes.MqttQos
import com.hivemq.client.mqtt.mqtt3.Mqtt3AsyncClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import pt.nesthub.tablet.domain.model.HomeConnectionState
import pt.nesthub.tablet.domain.model.SmartDevice
import pt.nesthub.tablet.domain.ports.HomeAutomationPort
import java.nio.charset.StandardCharsets
import java.util.UUID
import java.util.concurrent.atomic.AtomicReference

/** MQTT self-hosted (Mosquitto + Zigbee2MQTT) — sem custos cloud. */
class MqttHomeAutomationAdapter : HomeAutomationPort {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var brokerUrl: String = ""
    private var clientRef = AtomicReference<Mqtt3AsyncClient?>(null)
    private val deviceMutex = Mutex()
    private val deviceMap = linkedMapOf<String, SmartDevice>()

    private val _devices = MutableStateFlow<List<SmartDevice>>(emptyList())
    override val devices: StateFlow<List<SmartDevice>> = _devices.asStateFlow()
    private val _connection = MutableStateFlow(HomeConnectionState.REQUIRES_SETUP)
    override val connection: StateFlow<HomeConnectionState> = _connection.asStateFlow()
    private val _status = MutableStateFlow<String?>(null)
    override val statusMessage: StateFlow<String?> = _status.asStateFlow()

    fun configure(brokerUrl: String) {
        this.brokerUrl = brokerUrl.trim()
    }

    override suspend fun start() {
        stop()
        val endpoint = parseMqttBrokerUrl(brokerUrl)
        if (endpoint == null) {
            _connection.value = HomeConnectionState.REQUIRES_SETUP
            _status.value = "Indica o URL do broker MQTT (ex. tcp://192.168.1.10:1883) nas Definições."
            return
        }
        _connection.value = HomeConnectionState.CONNECTING
        _status.value = "A ligar a ${endpoint.host}:${endpoint.port}…"
        scope.launch { connect(endpoint) }
    }

    private suspend fun connect(endpoint: MqttBrokerEndpoint) {
        runCatching {
            val builder =
                MqttClient.builder()
                    .useMqttVersion3()
                    .identifier("nest-hub-${UUID.randomUUID()}")
                    .serverHost(endpoint.host)
                    .serverPort(endpoint.port)
            if (endpoint.tls) {
                builder.sslWithDefaultConfig()
            }
            val client = builder.buildAsync()
            client.connect().join()
            client.subscribeWith()
                .topicFilter("${Zigbee2MqttParser.TOPIC_PREFIX}#")
                .qos(MqttQos.AT_LEAST_ONCE)
                .callback { publish ->
                    val topic = publish.topic.toString()
                    val friendly = Zigbee2MqttParser.parseStateTopic(topic) ?: return@callback
                    val payload = String(publish.payloadAsBytes, StandardCharsets.UTF_8)
                    scope.launch { mergeDevice(friendly, payload) }
                }
                .send()
                .join()
            clientRef.set(client)
            _connection.value = HomeConnectionState.CONNECTED
            _status.value = "MQTT ligado — à escuta de zigbee2mqtt/#"
        }.onFailure { err ->
            clientRef.getAndSet(null)?.disconnect()?.join()
            _connection.value = HomeConnectionState.ERROR
            _status.value = "MQTT: ${err.message ?: "falha de ligação"}"
        }
    }

    private suspend fun mergeDevice(friendlyName: String, payload: String) {
        deviceMutex.withLock {
            val existing = deviceMap[Zigbee2MqttParser.deviceId(friendlyName)]
            val device = Zigbee2MqttParser.parseDevice(friendlyName, payload, existing) ?: return
            deviceMap[device.id] = device
            _devices.value = deviceMap.values.sortedBy { it.name.lowercase() }
        }
    }

    override suspend fun stop() {
        clientRef.getAndSet(null)?.let { client ->
            runCatching { client.disconnect().join() }
        }
        deviceMutex.withLock {
            deviceMap.clear()
            _devices.value = emptyList()
        }
        _connection.value = HomeConnectionState.DISCONNECTED
    }

    override suspend fun refresh() {
        _status.value = "MQTT: estados chegam automaticamente do broker."
    }

    override suspend fun setPower(entityId: String, on: Boolean) {
        publishSet(entityId, Zigbee2MqttParser.powerPayload(on))
    }

    override suspend fun setBrightness(entityId: String, brightness: Int) {
        publishSet(entityId, Zigbee2MqttParser.brightnessPayload(brightness))
    }

    override suspend fun setTargetTemp(entityId: String, tempC: Float) {
        val json = """{"current_heating_setpoint":$tempC}"""
        publishSet(entityId, json)
    }

    override suspend fun setCoverPosition(entityId: String, position: Int) {
        publishSet(entityId, Zigbee2MqttParser.coverPositionPayload(position))
    }

    override suspend fun openCover(entityId: String) = setCoverPosition(entityId, 100)
    override suspend fun closeCover(entityId: String) = setCoverPosition(entityId, 0)

    override suspend fun activateScene(sceneId: String) {
        error("Cenas MQTT: usa grupos no Zigbee2MQTT ou o backend Home Assistant.")
    }

    private suspend fun publishSet(entityId: String, payload: String) {
        val client = clientRef.get() ?: error(_status.value ?: "MQTT desligado")
        val friendly = Zigbee2MqttParser.friendlyNameFromId(entityId)
        val topic = Zigbee2MqttParser.setTopic(friendly)
        client.publishWith()
            .topic(topic)
            .payload(payload.toByteArray(StandardCharsets.UTF_8))
            .qos(MqttQos.AT_LEAST_ONCE)
            .send()
            .join()
    }
}