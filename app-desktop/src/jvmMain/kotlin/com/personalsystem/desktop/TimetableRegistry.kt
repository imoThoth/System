package com.personalsystem.desktop

import com.personalsystem.core.CampaignSource
import com.personalsystem.timetables.courier.CourierSource

/**
 * The campaign adapters shipped in this build. Each shipped campaign lives in its own module under timetables/.
 * Add a line to ship one; remove the line and the module to retire it. Campaigns made in the app come from the database.
 */
object TimetableRegistry {
    val sources: List<CampaignSource> = listOf(
        CourierSource,
    )
}