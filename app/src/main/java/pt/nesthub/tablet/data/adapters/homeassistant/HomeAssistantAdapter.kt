package pt.nesthub.tablet.data.adapters.homeassistant

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import pt.nesthub.tablet.data.home.HomeDeviceCacheDao
import pt.nesthub.tablet.data.home.toCacheEntity
import pt.nesthub.tablet.data.home.toDomain
import pt.nesthub.tablet.domain.model.HomeConnectionState
import pt.nesthub.tablet.domain.model.SmartDevice
import pt.nesthub.tablet.domain.ports.HomeAutomationPort

class HomeAssistantAdapter(
    private val cacheDao: HomeDeviceCacheDao,
) : HomeAutomationPort {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val rest = HaRestClient()
    private val registry = HaRegistry()
    private val ws = HaWebSocketClient(registry = registry)

    private var baseUrl: String = ""
    private var token: String = ""

    private val _devices = MutableStateFlow<List<SmartDevice>>(emptyList())
    override val devices: StateFlow<List<SmartDevice>> = _devices.asStateFlow()
    private val _connection = MutableStateFlow(HomeConnectionState.DISCONNECTED)
    override val connection: StateFlow<HomeConnectionState> = _connection.asStateFlow()
    private val _status = MutableStateFlow<String?>(null)
    override val statusMessage: StateFlow<String?> = _status.asStateFlow()

    fun configure(baseUrl: String, accessToken: String) {
        this.baseUrl = baseUrl.trim()
        this.token = accessToken.trim()
    }

    override suspend fun start() {
        if (baseUrl.isBlank() || token.isBlank()) {
            _connection.value = HomeConnectionState.REQUIRES_SETUP
            _status.value = "Nas Definições, preenche o endereço e o código de acesso do Home Assistant."
            return
        }
        loadCache()
        _connection.value = HomeConnectionState.CONNECTING
        when (rest.checkApiDetailed(baseUrl, token)) {
            HaApiCheck.Unreachable -> {
                _connection.value = HomeConnectionState.ERROR
                _status.value = "Não conseguimos chegar ao Home Assistant. Confirma o endereço e a rede Wi‑Fi."
                return
            }
            HaApiCheck.Unauthorized -> {
                _connection.value = HomeConnectionState.ERROR
                _status.value = "Código de acesso inválido. Cria um novo no Home Assistant."
                return
            }
            HaApiCheck.Ok -> Unit
        }
        refresh()
        scope.launch {
            ws.phase.collect { phase ->
                when (phase) {
                    HaSocketPhase.AUTHENTICATED -> {
                        _connection.value = HomeConnectionState.CONNECTED
                        _status.value = connectionStatusMessage()
                    }
                    HaSocketPhase.RECONNECTING -> {
                        _connection.value = HomeConnectionState.RECONNECTING
                        _status.value = "A reconectar ao Home Assistant…"
                    }
                    HaSocketPhase.AUTH_FAILED -> {
                        _connection.value = HomeConnectionState.ERROR
                        _status.value = "Autenticação WebSocket falhou."
                    }
                    HaSocketPhase.CONNECTING -> _connection.value = HomeConnectionState.CONNECTING
                    HaSocketPhase.DISCONNECTED -> {
                        if (_connection.value != HomeConnectionState.ERROR) {
                            _connection.value = HomeConnectionState.DISCONNECTED
                        }
                    }
                }
            }
        }
        scope.launch {
            ws.stateEvents.collect { event ->
                val mapped = HaStateMapper.mapOne(event, baseUrl, registry::roomFor) ?: return@collect
                applyDevices(_devices.value.filterNot { it.id == mapped.id }.plus(mapped))
            }
        }
        ws.start(baseUrl, token)
        _connection.value = HomeConnectionState.CONNECTED
        _status.value = connectionStatusMessage()
    }

    override suspend fun stop() {
        ws.stop()
        _connection.value = HomeConnectionState.DISCONNECTED
    }

    suspend fun clearCacheAndDevices() {
        cacheDao.clear()
        _devices.value = emptyList()
    }

    override suspend fun refresh() {
        val states = rest.fetchStates(baseUrl, token)
        val mapped = HaStateMapper.mapStates(states, baseUrl, registry::roomFor)
        applyDevices(mapped)
    }

    private suspend fun loadCache() {
        val cached = cacheDao.getAll()
        if (cached.isNotEmpty()) {
            _devices.value = cached.map { it.toDomain() }
            val age = cacheDao.latestCacheMillis()
            if (age != null) {
                val mins = (System.currentTimeMillis() - age) / 60_000
                if (mins > 0) _status.value = "Lista guardada há $mins min — a aguardar ligação ao servidor."
            }
        }
    }

    private suspend fun applyDevices(list: List<SmartDevice>) {
        val sorted = list.sortedWith(compareBy({ it.room }, { it.name }))
        _devices.value = sorted
        val now = System.currentTimeMillis()
        cacheDao.upsertAll(sorted.map { it.toCacheEntity(now) })
    }

    private fun connectionStatusMessage(): String {
        val count = _devices.value.size
        return if (count > 0) "Ligado ao Home Assistant ($count dispositivos)" else "Ligado ao Home Assistant (LAN)"
    }

    override suspend fun setPower(entityId: String, on: Boolean) {
        val domain = entityId.substringBefore('.')
        val service = if (on) "turn_on" else "turn_off"
        rest.callService(baseUrl, token, domain, service, entityId)
        refresh()
    }

    override suspend fun setBrightness(entityId: String, brightness: Int) {
        val bri = (brightness.coerceIn(0, 100) / 100f * 255).toInt()
        rest.callService(baseUrl, token, "light", "turn_on", entityId, mapOf("brightness" to bri))
        refresh()
    }

    override suspend fun setTargetTemp(entityId: String, tempC: Float) {
        rest.callService(baseUrl, token, "climate", "set_temperature", entityId, mapOf("temperature" to tempC))
        refresh()
    }

    override suspend fun setCoverPosition(entityId: String, position: Int) {
        rest.callService(baseUrl, token, "cover", "set_cover_position", entityId, mapOf("position" to position))
        refresh()
    }

    override suspend fun openCover(entityId: String) {
        rest.callService(baseUrl, token, "cover", "open_cover", entityId)
        refresh()
    }

    override suspend fun closeCover(entityId: String) {
        rest.callService(baseUrl, token, "cover", "close_cover", entityId)
        refresh()
    }

    override suspend fun activateScene(sceneId: String) {
        rest.callService(baseUrl, token, "scene", "turn_on", sceneId)
        refresh()
    }
}