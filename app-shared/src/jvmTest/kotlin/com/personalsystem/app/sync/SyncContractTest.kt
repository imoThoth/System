package com.personalsystem.app.sync

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

/** The app reads and writes exactly the JSON in sync-contract/samples, the same files the server is tested against. */
class SyncContractTest {
    private fun sample(name: String) = File("../sync-contract/samples/$name").readText()

    @Test
    fun aPushRequestIsWrittenExactlyAsTheContractShowsIt() {
        val expected = Json.parseToJsonElement(sample("push-request.json")).jsonObject
        val records = expected.getValue("records").jsonArray.map { SyncWire.record(it.jsonObject) }

        val written = SyncWire.pushRequest(expected.getValue("deviceId").jsonPrimitive.content, records)

        assertEquals(expected, Json.parseToJsonElement(written))
    }

    @Test
    fun aPushResponseIsRead() {
        assertEquals(PushResult(stored = 2, ignored = 0, cursor = 2), SyncWire.pushResult(sample("push-response.json")))
    }

    @Test
    fun aPullResponseIsReadAndUnknownPayloadFieldsAreKept() {
        val page = SyncWire.pullPage(sample("pull-response.json"))

        assertEquals(1, page.cursor)
        assertFalse(page.more)
        val record = page.records.single()
        assertEquals("quest", record.type)
        assertEquals(1797000000000, record.updatedAt)
        assertEquals("kept", record.payload.getValue("futureField").jsonPrimitive.content)
    }

    @Test
    fun aProblemIsRead() {
        val text = sample("problem-unauthorized.json")
        val expected = Json.parseToJsonElement(text).jsonObject

        val error = SyncWire.problem(401, text)

        assertEquals(401, error.status)
        assertEquals(expected.getValue("title").jsonPrimitive.content, error.title)
        assertEquals(expected["detail"]?.jsonPrimitive?.content, error.detail)
    }
}