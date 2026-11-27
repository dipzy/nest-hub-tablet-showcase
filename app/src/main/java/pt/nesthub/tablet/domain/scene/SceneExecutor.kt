package pt.nesthub.tablet.domain.scene

import pt.nesthub.tablet.domain.model.HomeScene
import pt.nesthub.tablet.domain.ports.HomeAutomationPort

data class SceneAction(
    val deviceId: String,
    val powerOn: Boolean? = null,
    val brightness: Int? = null,
    val targetTempC: Float? = null,
    val coverPosition: Int? = null,
)

object BuiltInScenes {
    val all =
        listOf(
            HomeScene("scene_leave_home", "Sair de casa", "leave"),
            HomeScene("scene_dinner", "Jantar", "dinner"),
            HomeScene("scene_cinema", "Cinema", "cinema"),
            HomeScene("scene_good_night", "Boa noite", "night"),
        )

    fun actionsFor(sceneId: String): List<SceneAction> =
        when (sceneId) {
            "scene_leave_home" ->
                listOf(
                    SceneAction("light_sala", powerOn = false),
                    SceneAction("outlet_tv", powerOn = false),
                    SceneAction("thermo_sala", targetTempC = 17f),
                )
            "scene_dinner" ->
                listOf(
                    SceneAction("light_sala", powerOn = true, brightness = 80),
                )
            "scene_cinema" ->
                listOf(
                    SceneAction("light_sala", powerOn = true, brightness = 15),
                    SceneAction("outlet_tv", powerOn = true),
                )
            "scene_good_night" ->
                listOf(
                    SceneAction("light_sala", powerOn = true, brightness = 20),
                    SceneAction("thermo_sala", targetTempC = 18f),
                )
            else -> emptyList()
        }
}

class SceneExecutor(private val port: HomeAutomationPort) {
    suspend fun run(sceneId: String) {
        val builtIn = BuiltInScenes.all.any { it.id == sceneId }
        if (builtIn && BuiltInScenes.actionsFor(sceneId).isNotEmpty()) {
            BuiltInScenes.actionsFor(sceneId).forEach { apply(it) }
            return
        }
        port.activateScene(sceneId)
    }

    private suspend fun apply(action: SceneAction) {
        action.powerOn?.let { port.setPower(action.deviceId, it) }
        action.brightness?.let { port.setBrightness(action.deviceId, it) }
        action.targetTempC?.let { port.setTargetTemp(action.deviceId, it) }
        action.coverPosition?.let { port.setCoverPosition(action.deviceId, it) }
    }
}