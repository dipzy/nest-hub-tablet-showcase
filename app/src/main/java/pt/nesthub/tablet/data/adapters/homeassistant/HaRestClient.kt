package pt.nesthub.tablet.data.adapters.homeassistant

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

enum class HaApiCheck { Ok, Unauthorized, Unreachable }

class HaRestClient(private val gson: Gson = Gson()) {
    private val client =
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()

    suspend fun checkApi(baseUrl: String, token: String): Boolean =
        checkApiDetailed(baseUrl, token) == HaApiCheck.Ok

    suspend fun checkApiDetailed(baseUrl: String, token: String): HaApiCheck = withContext(Dispatchers.IO) {
        runCatching {
            val req =
                Request.Builder()
                    .url("${baseUrl.trimEnd('/')}/api/")
                    .header("Authorization", "Bearer $token")
                    .get()
                    .build()
            client.newCall(req).execute().use { response ->
                when {
                    response.isSuccessful -> HaApiCheck.Ok
                    response.code == 401 || response.code == 403 -> HaApiCheck.Unauthorized
                    else -> HaApiCheck.Unreachable
                }
            }
        }.getOrDefault(HaApiCheck.Unreachable)
    }

    suspend fun fetchStates(baseUrl: String, token: String): List<HaStateDto> = withContext(Dispatchers.IO) {
        val req =
            Request.Builder()
                .url("${baseUrl.trimEnd('/')}/api/states")
                .header("Authorization", "Bearer $token")
                .get()
                .build()
        client.newCall(req).execute().use { response ->
            if (!response.isSuccessful) return@withContext emptyList()
            val body = response.body?.string().orEmpty()
            val type = object : TypeToken<List<HaStateDto>>() {}.type
            gson.fromJson<List<HaStateDto>>(body, type).orEmpty()
        }
    }

    suspend fun callService(
        baseUrl: String,
        token: String,
        domain: String,
        service: String,
        entityId: String,
        data: Map<String, Any> = emptyMap(),
    ): Boolean = withContext(Dispatchers.IO) {
        val payload = gson.toJson(data + mapOf("entity_id" to entityId))
        val body = payload.toRequestBody("application/json".toMediaType())
        val req =
            Request.Builder()
                .url("${baseUrl.trimEnd('/')}/api/services/$domain/$service")
                .header("Authorization", "Bearer $token")
                .post(body)
                .build()
        runCatching { client.newCall(req).execute().use { it.isSuccessful } }.getOrDefault(false)
    }
}