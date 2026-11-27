package pt.nesthub.tablet.data.adapters.googlehome

import android.content.Context
import androidx.activity.ComponentActivity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import pt.nesthub.tablet.domain.model.HomeConnectionState
import pt.nesthub.tablet.domain.model.SmartDevice
import pt.nesthub.tablet.domain.ports.HomeAutomationPort

/**
 * Versão do APK sem o SDK Google Home (17.x) em tempo de compilação — típico em CI.
 * A aba Casa, Demo e Home Assistant funcionam na mesma. Para ligação Google directa,
 * instala o SDK local (ver docs/GOOGLE_HOME.md) e volta a compilar.
 */
class GoogleHomeAutomationAdapter(private val appContext: Context) : HomeAutomationPort {
    private val _devices = MutableStateFlow<List<SmartDevice>>(emptyList())
    override val devices: StateFlow<List<SmartDevice>> = _devices.asStateFlow()
    private val _connection = MutableStateFlow(HomeConnectionState.REQUIRES_SETUP)
    override val connection: StateFlow<HomeConnectionState> = _connection.asStateFlow()
    private val _status =
        MutableStateFlow(
            "Este APK foi compilado sem o SDK Google Home. Segue docs/GOOGLE_HOME.md no teu PC para gerar um APK com ligação directa.",
        )
    override val statusMessage: StateFlow<String?> = _status.asStateFlow()

    fun registerActivity(@Suppress("UNUSED_PARAMETER") activity: ComponentActivity) = Unit

    suspend fun requestAccess(): String =
        "Precisas de compilar a app no teu PC com o SDK Google Home (ZIP das Home APIs). " +
            "Até lá usa Fonte da casa → Modo exemplo ou Home Assistant."

    override suspend fun start() {
        _connection.value = HomeConnectionState.REQUIRES_SETUP
    }

    override suspend fun stop() {
        _connection.value = HomeConnectionState.DISCONNECTED
    }

    override suspend fun refresh() {}

    override suspend fun setPower(entityId: String, on: Boolean) = unsupported()
    override suspend fun setBrightness(entityId: String, brightness: Int) = unsupported()
    override suspend fun setTargetTemp(entityId: String, tempC: Float) = unsupported()
    override suspend fun setCoverPosition(entityId: String, position: Int) = unsupported()
    override suspend fun openCover(entityId: String) = unsupported()
    override suspend fun closeCover(entityId: String) = unsupported()
    override suspend fun activateScene(sceneId: String) = unsupported()

    private fun unsupported(): Nothing {
        error(_status.value ?: "Google Home não disponível neste APK")
    }
}