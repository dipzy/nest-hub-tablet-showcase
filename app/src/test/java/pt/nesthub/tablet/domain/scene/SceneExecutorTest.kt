package pt.nesthub.tablet.domain.scene

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test
import pt.nesthub.tablet.domain.model.HomeConnectionState
import pt.nesthub.tablet.domain.model.SmartDevice
import pt.nesthub.tablet.domain.ports.HomeAutomationPort

class SceneExecutorTest {
    @Test
    fun dinner_scene_turns_on_kitchen_light() = runBlocking {
        val fake = FakePort()
        SceneExecutor(fake).run("scene_dinner")
        assertTrue(fake.powerEvents.any { it.first == "light_sala" && it.second })
    }
}

private class FakePort : HomeAutomationPort {
    val powerEvents = mutableListOf<Pair<String, Boolean>>()
    private val _devices = MutableStateFlow<List<SmartDevice>>(emptyList())
    override val devices: StateFlow<List<SmartDevice>> = _devices
    private val _connection = MutableStateFlow(HomeConnectionState.CONNECTED)
    override val connection: StateFlow<HomeConnectionState> = _connection
    private val _status = MutableStateFlow<String?>(null)
    override val statusMessage: StateFlow<String?> = _status

    override suspend fun start() {}
    override suspend fun stop() {}
    override suspend fun refresh() {}
    override suspend fun setPower(entityId: String, on: Boolean) {
        powerEvents.add(entityId to on)
    }
    override suspend fun setBrightness(entityId: String, brightness: Int) {}
    override suspend fun setTargetTemp(entityId: String, tempC: Float) {}
    override suspend fun setCoverPosition(entityId: String, position: Int) {}
    override suspend fun openCover(entityId: String) {}
    override suspend fun closeCover(entityId: String) {}
    override suspend fun activateScene(sceneId: String) {}
}