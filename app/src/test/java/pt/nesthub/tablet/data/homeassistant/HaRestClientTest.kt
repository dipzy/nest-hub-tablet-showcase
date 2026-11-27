package pt.nesthub.tablet.data.adapters.homeassistant

import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HaRestClientTest {
    @Test
    fun fetchStates_parses_light_entity() = runBlocking {
        MockWebServer().use { server ->
            server.enqueue(
                MockResponse()
                    .setBody(
                        """[{"entity_id":"light.sala","state":"on","attributes":{"friendly_name":"Luz","brightness":255}}]""",
                    )
                    .addHeader("Content-Type", "application/json"),
            )
            server.start()
            val client = HaRestClient()
            val states = client.fetchStates(server.url("/").toString().trimEnd('/'), "test-token")
            assertEquals(1, states.size)
            assertEquals("light.sala", states.first().entity_id)
        }
    }

    @Test
    fun checkApi_returns_true_on_200() = runBlocking {
        MockWebServer().use { server ->
            server.enqueue(MockResponse().setResponseCode(200))
            server.start()
            val client = HaRestClient()
            assertTrue(client.checkApi(server.url("/").toString().trimEnd('/'), "token"))
        }
    }
}