package pt.nesthub.tablet.presentation.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pt.nesthub.tablet.domain.model.HomeBackend
import pt.nesthub.tablet.domain.model.HomeConnectionState
import pt.nesthub.tablet.domain.model.HomeScene
import pt.nesthub.tablet.domain.model.LightColor
import pt.nesthub.tablet.domain.model.SmartDevice

data class HomeUiState(
    val devices: List<SmartDevice> = emptyList(),
    val connection: HomeConnectionState = HomeConnectionState.DISCONNECTED,
    val statusMessage: String? = null,
    val scenes: List<HomeScene> = emptyList(),
    val activeBackend: HomeBackend = HomeBackend.DEMO,
)

class HomeViewModel(private val binder: HomeUiBinder) : ViewModel() {
    private val _state =
        MutableStateFlow(HomeUiState())
    val state: StateFlow<HomeUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            binder.devices.collect { devices ->
                _state.update { it.copy(devices = devices) }
            }
        }
        viewModelScope.launch {
            binder.connection.collect { connection ->
                _state.update { it.copy(connection = connection) }
            }
        }
        viewModelScope.launch {
            binder.statusMessage.collect { statusMessage ->
                _state.update { it.copy(statusMessage = statusMessage) }
            }
        }
        viewModelScope.launch {
            binder.scenes.collect { scenes ->
                _state.update { it.copy(scenes = scenes) }
            }
        }
        viewModelScope.launch {
            binder.activeBackend.collect { backend ->
                _state.update { it.copy(activeBackend = backend) }
            }
        }
    }

    fun refresh() {
        viewModelScope.launch { binder.refresh() }
    }

    fun setPower(id: String, on: Boolean) {
        viewModelScope.launch { binder.setPower(id, on) }
    }

    fun setBrightness(id: String, value: Int) {
        viewModelScope.launch { binder.setBrightness(id, value) }
    }

    fun setColor(id: String, color: LightColor) {
        viewModelScope.launch { binder.setColor(id, color) }
    }

    fun setTemp(id: String, temp: Float) {
        viewModelScope.launch { binder.setTemp(id, temp) }
    }

    fun setCoverPosition(id: String, position: Int) {
        viewModelScope.launch { binder.setCoverPosition(id, position) }
    }

    fun openCover(id: String) {
        viewModelScope.launch { binder.openCover(id) }
    }

    fun closeCover(id: String) {
        viewModelScope.launch { binder.closeCover(id) }
    }

    fun activateScene(id: String) {
        viewModelScope.launch { binder.activateScene(id) }
    }
}