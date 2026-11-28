package pt.nesthub.tablet.presentation.home

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import pt.nesthub.tablet.data.smarthome.SmartHomeRepository
import pt.nesthub.tablet.domain.model.HomeConnectionState
import pt.nesthub.tablet.domain.model.HomeScene
import pt.nesthub.tablet.domain.model.LightColor
import pt.nesthub.tablet.domain.model.SmartDevice

/**
 * Camada fina entre [SmartHomeRepository] e ViewModels — preparada para extrair
 * um ViewModel dedicado à Casa sem alterar a UI.
 */
class HomeUiBinder(private val repository: SmartHomeRepository) {
    val devices: Flow<List<SmartDevice>> = repository.devices
    val connection: StateFlow<HomeConnectionState> = repository.connection
    val statusMessage: StateFlow<String?> = repository.statusMessage
    val scenes: Flow<List<HomeScene>> = repository.scenes
    val activeBackend: StateFlow<pt.nesthub.tablet.domain.model.HomeBackend> = repository.activeBackend

    suspend fun refresh() = repository.refresh()
    suspend fun activateScene(id: String) = repository.activateScene(id)
    suspend fun setPower(id: String, on: Boolean) = repository.setPower(id, on)
    suspend fun setBrightness(id: String, value: Int) = repository.setBrightness(id, value)
    suspend fun setColor(id: String, color: LightColor) = repository.setColor(id, color)
    suspend fun setTemp(id: String, temp: Float) = repository.setTargetTemp(id, temp)
    suspend fun setCoverPosition(id: String, position: Int) = repository.setCoverPosition(id, position)
    suspend fun openCover(id: String) = repository.openCover(id)
    suspend fun closeCover(id: String) = repository.closeCover(id)
}