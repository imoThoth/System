package com.personalsystem.app.sync

import com.personalsystem.data.SyncRecord

/** The sync server, as the sync engine sees it. HttpSyncApi is the real one; tests use a fake. */
interface SyncApi {
    suspend fun push(deviceId: String, records: List<SyncRecord>): PushResult

    suspend fun pull(since: Long, limit: Int = 500): PullPage
}