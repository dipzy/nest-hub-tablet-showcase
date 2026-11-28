package pt.nesthub.tablet.domain.ports

import kotlinx.coroutines.flow.StateFlow
import pt.nesthub.tablet.domain.model.HomeConnectionState
import pt.nesthub.tablet.domain.model.LightColor
import pt.nesthub.tablet.domain.model.SmartDevice

interface HomeAutomationPort {
    val devices: StateFlow<List<SmartDevice>>
    val connection: StateFlow<HomeConnectionState>
    val statusMessage: StateFlow<String?>

    suspend fun start()
    suspend fun stop()
    suspend fun refresh()

    suspend fun setPower(entityId: String, on: Boolean)
    suspend fun setBrightness(entityId: String, brightness: Int)

    /** Muda a cor de uma luz RGB. Por omissão não faz nada (fontes sem suporte de cor). */
    suspend fun setColor(entityId: String, color: LightColor) {}

    suspend fun setTargetTemp(entityId: String, tempC: Float)
    suspend fun setCoverPosition(entityId: String, position: Int)
    suspend fun openCover(entityId: String)
    suspend fun closeCover(entityId: String)
    suspend fun activateScene(sceneId: String)
}