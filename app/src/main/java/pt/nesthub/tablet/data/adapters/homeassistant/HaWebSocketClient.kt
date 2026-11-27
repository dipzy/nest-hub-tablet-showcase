package pt.nesthub.tablet.data.adapters.homeassistant

import com.google.gson.Gson
import com.google.gson.JsonObject
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import pt.nesthub.tablet.domain.model.HomeConnectionState
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

enum class HaSocketPhase { DISCONNECTED, CONNECTING, AUTHENTICATED, RECONNECTING, AUTH_FAILED }

class HaWebSocketClient(
    private val gson: Gson = Gson(),
    private val registry: HaRegistry,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val client = OkHttpClient.Builder().pingInterval(30, TimeUnit.SECONDS).build()
    private val idGen = AtomicInteger(1)
    private val pending = mutableMapOf<Int, CompletableDeferred<JsonObject>>()
    private var socket: WebSocket? = null
    private val writeMutex = Mutex()

    private val _stateEvents = MutableSharedFlow<HaStateDto>(extraBufferCapacity = 64)
    val stateEvents: SharedFlow<HaStateDto> = _stateEvents.asSharedFlow()

    private val _phase = MutableStateFlow(HaSocketPhase.DISCONNECTED)
    val phase: StateFlow<HaSocketPhase> = _phase.asStateFlow()

    private var running = false
    private var baseUrl: String = ""
    private var token: String = ""
    private var connectedDeferred: CompletableDeferred<Unit>? = null

    fun start(url: String, accessToken: String) {
        running = true
        baseUrl = url
        token = accessToken
        scope.launch { connectLoop() }
    }

    fun stop() {
        running = false
        socket?.close(1000, "stop")
        socket = null
        _phase.value = HaSocketPhase.DISCONNECTED
    }

    private suspend fun connectLoop() {
        var backoffMs = 1_000L
        while (running) {
            _phase.value = if (backoffMs > 1_000) HaSocketPhase.RECONNECTING else HaSocketPhase.CONNECTING
            try {
                connectOnce()
                backoffMs = 1_000L
            } catch (e: Exception) {
                if (e.message == "auth_invalid") {
                    _phase.value = HaSocketPhase.AUTH_FAILED
                    running = false
                    return
                }
                delay(backoffMs.coerceAtMost(30_000))
                backoffMs = (backoffMs * 2).coerceAtMost(30_000)
            }
        }
    }

    private suspend fun connectOnce() {
        registry.clear()
        val wsUrl = baseUrl.trimEnd('/').replace("https://", "wss://").replace("http://", "ws://") + "/api/websocket"
        connectedDeferred = CompletableDeferred()
        val latch = connectedDeferred!!
        socket =
            client.newWebSocket(
                Request.Builder().url(wsUrl).build(),
                object : WebSocketListener() {
                    override fun onMessage(webSocket: WebSocket, text: String) {
                        scope.launch { handleMessage(webSocket, text, latch) }
                    }

                    override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                        if (!latch.isCompleted) latch.completeExceptionally(t)
                    }

                    override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                        if (!latch.isCompleted) latch.completeExceptionally(IllegalStateException("closed"))
                        _phase.value = HaSocketPhase.DISCONNECTED
                    }
                },
            )
        latch.await()
        while (running && socket != null && _phase.value == HaSocketPhase.AUTHENTICATED) {
            delay(5_000)
        }
        if (running) throw IllegalStateException("socket_lost")
    }

    private suspend fun handleMessage(webSocket: WebSocket, text: String, latch: CompletableDeferred<Unit>) {
        val json = gson.fromJson(text, JsonObject::class.java)
        when (json.get("type")?.asString) {
            "auth_required" -> sendRaw(webSocket, """{"type":"auth","access_token":"$token"}""")
            "auth_ok" -> {
                _phase.value = HaSocketPhase.AUTHENTICATED
                subscribeEvents(webSocket)
                loadRegistry(webSocket)
                latch.complete(Unit)
            }
            "auth_invalid" -> latch.completeExceptionally(IllegalStateException("auth_invalid"))
            "event" -> {
                val data = json.getAsJsonObject("event")?.getAsJsonObject("data") ?: return
                val newState = data.getAsJsonObject("new_state") ?: return
                val dto = gson.fromJson(newState, HaStateDto::class.java)
                _stateEvents.emit(dto)
            }
            "result" -> handleResult(json)
        }
    }

    private fun handleResult(json: JsonObject) {
        val id = json.get("id")?.asInt ?: return
        pending.remove(id)?.complete(json)
        if (json.get("success")?.asBoolean != true) return
        val result = json.get("result") ?: return
        when {
            result.isJsonArray && result.asJsonArray.size() > 0 -> {
                val first = result.asJsonArray[0].asJsonObject
                when {
                    first.has("area_id") && first.has("name") && !first.has("entity_id") -> {
                        val areas =
                            gson.fromJson(
                                result,
                                Array<HaAreaDto>::class.java,
                            ).toList()
                        registry.updateAreas(areas)
                    }
                    first.has("entity_id") -> {
                        val entities =
                            gson.fromJson(
                                result,
                                Array<HaEntityRegistryDto>::class.java,
                            ).toList()
                        registry.updateEntities(entities)
                    }
                }
            }
        }
    }

    private suspend fun loadRegistry(webSocket: WebSocket) {
        sendCommand(webSocket, "config/area_registry/list")
        sendCommand(webSocket, "config/entity_registry/list")
    }

    private suspend fun sendCommand(webSocket: WebSocket, type: String) {
        val id = idGen.getAndIncrement()
        val deferred = CompletableDeferred<JsonObject>()
        pending[id] = deferred
        sendRaw(webSocket, """{"id":$id,"type":"$type"}""")
        runCatching { kotlinx.coroutines.withTimeout(15_000) { deferred.await() } }
    }

    private suspend fun subscribeEvents(webSocket: WebSocket) {
        val id = idGen.getAndIncrement()
        sendRaw(webSocket, """{"id":$id,"type":"subscribe_events","event_type":"state_changed"}""")
    }

    private suspend fun sendRaw(webSocket: WebSocket, payload: String) {
        writeMutex.withLock { webSocket.send(payload) }
    }
}