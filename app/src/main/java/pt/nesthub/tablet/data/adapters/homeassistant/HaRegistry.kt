package pt.nesthub.tablet.data.adapters.homeassistant

import java.util.concurrent.ConcurrentHashMap

/**
 * Mapa área/divisão a partir do registo oficial HA (WebSocket
 * `config/area_registry/list` + `config/entity_registry/list`).
 */
class HaRegistry {
    private val areaNames = ConcurrentHashMap<String, String>()
    private val entityArea = ConcurrentHashMap<String, String>()

    fun updateAreas(areas: List<HaAreaDto>) {
        areas.forEach { areaNames[it.area_id] = it.name }
    }

    fun updateEntities(entities: List<HaEntityRegistryDto>) {
        entities.forEach { entry ->
            val areaId = entry.area_id ?: return@forEach
            entityArea[entry.entity_id] = areaId
        }
    }

    fun roomFor(entityId: String): String? {
        val areaId = entityArea[entityId] ?: return null
        return areaNames[areaId] ?: areaId
    }

    fun clear() {
        areaNames.clear()
        entityArea.clear()
    }
}

data class HaAreaDto(val area_id: String, val name: String)

data class HaEntityRegistryDto(
    val entity_id: String,
    val area_id: String?,
)