package pt.nesthub.tablet.data.home

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import pt.nesthub.tablet.domain.model.DeviceType
import pt.nesthub.tablet.domain.model.SmartDevice

@Entity(tableName = "home_device_cache")
data class CachedHomeDeviceEntity(
    @PrimaryKey val id: String,
    val room: String,
    val name: String,
    val type: String,
    val isOn: Boolean,
    val brightness: Int?,
    val targetTempC: Float?,
    val coverPosition: Int?,
    val cameraSnapshotPath: String?,
    val cachedAtMillis: Long,
)

@Dao
interface HomeDeviceCacheDao {
    @Query("SELECT * FROM home_device_cache ORDER BY room, name")
    suspend fun getAll(): List<CachedHomeDeviceEntity>

    @Query("SELECT MAX(cachedAtMillis) FROM home_device_cache")
    suspend fun latestCacheMillis(): Long?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(devices: List<CachedHomeDeviceEntity>)

    @Query("DELETE FROM home_device_cache")
    suspend fun clear()
}

fun SmartDevice.toCacheEntity(cachedAt: Long) =
    CachedHomeDeviceEntity(
        id = id,
        room = room,
        name = name,
        type = type.name,
        isOn = isOn,
        brightness = brightness,
        targetTempC = targetTempC,
        coverPosition = coverPosition,
        cameraSnapshotPath = cameraSnapshotPath,
        cachedAtMillis = cachedAt,
    )

fun CachedHomeDeviceEntity.toDomain() =
    SmartDevice(
        id = id,
        room = room,
        name = name,
        type = DeviceType.valueOf(type),
        isOn = isOn,
        brightness = brightness,
        targetTempC = targetTempC,
        coverPosition = coverPosition,
        cameraSnapshotPath = cameraSnapshotPath,
    )