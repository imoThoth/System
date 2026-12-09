package com.personalsystem.app.sync

import com.personalsystem.data.SyncRecord
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.content.TextContent
import io.ktor.http.isSuccess

/**
 * Talks to the sync server over HTTP, e.g. baseUrl = "http://homeserver:8090".
 * The token goes in every request as a Bearer token.
 */
class HttpSyncApi(
    baseUrl: String,
    private val token: String,
    private val client: HttpClient = HttpClient(),
) : SyncApi {
    private val base = baseUrl.trimEnd('/')

    override suspend fun push(deviceId: String, records: List<SyncRecord>): PushResult {
        val response = client.post("$base/v1/push") {
            header(HttpHeaders.Authorization, "Bearer $token")
            setBody(TextContent(SyncWire.pushRequest(deviceId, records), ContentType.Application.Json))
        }
        return SyncWire.pushResult(bodyOf(response))
    }

    override suspend fun pull(since: Long, limit: Int): PullPage {
        val response = client.get("$base/v1/pull") {
            header(HttpHeaders.Authorization, "Bearer $token")
            parameter("since", since)
            parameter("limit", limit)
        }
        return SyncWire.pullPage(bodyOf(response))
    }

    /** Is the server there? Doesn't need the token. */
    suspend fun health(): Boolean = runCatching { client.get("$base/v1/health").status.isSuccess() }.getOrDefault(false)

    private suspend fun bodyOf(response: HttpResponse): String {
        val text = response.bodyAsText()
        if (!response.status.isSuccess()) throw SyncWire.problem(response.status.value, text)
        return text
    }
}