package com.personalsystem.app.sync

import com.personalsystem.data.SyncRecord
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** The HTTP side: right paths, the token on every call, and errors turned into SyncException. */
class HttpSyncApiTest {
    private val requests = mutableListOf<HttpRequestData>()

    private fun api(handler: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData) =
        HttpSyncApi(
            baseUrl = "http://homeserver:8090/",
            token = "t".repeat(32),
            client = HttpClient(MockEngine { request -> requests += request; handler(request) }),
        )

    private fun MockRequestHandleScope.json(text: String, status: HttpStatusCode = HttpStatusCode.OK) =
        respond(text, status, headersOf(HttpHeaders.ContentType, "application/json"))

    private val record = SyncRecord("badge", "streak-7", 2, JsonObject(emptyMap()), 5, "abcd", false)

    @Test
    fun pushPostsTheRecordsWithTheToken() = runBlocking {
        val result = api { json("""{ "stored": 1, "ignored": 0, "cursor": 7 }""") }.push("abcd", listOf(record))

        assertEquals(PushResult(1, 0, 7), result)
        val request = requests.single()
        assertEquals(HttpMethod.Post, request.method)
        assertEquals("/v1/push", request.url.encodedPath)
        assertEquals("Bearer ${"t".repeat(32)}", request.headers[HttpHeaders.Authorization])
        assertTrue((request.body as TextContent).text.contains("\"streak-7\""))
    }

    @Test
    fun pullAsksForRecordsAfterTheCursor() = runBlocking {
        val page = api { json("""{ "records": [], "cursor": 12, "more": false }""") }.pull(since = 12, limit = 100)

        assertEquals(12, page.cursor)
        val request = requests.single()
        assertEquals("/v1/pull", request.url.encodedPath)
        assertEquals("12", request.url.parameters["since"])
        assertEquals("100", request.url.parameters["limit"])
    }

    @Test
    fun aWrongTokenBecomesASyncException() {
        val error = assertFailsWith<SyncException> {
            runBlocking {
                api { json("""{ "title": "Unauthorized", "status": 401 }""", HttpStatusCode.Unauthorized) }.pull(0)
            }
        }
        assertEquals(401, error.status)
    }
}