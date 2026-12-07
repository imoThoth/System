package com.personalsystem.timetables.courier

import com.personalsystem.core.CampaignBuilder
import com.personalsystem.core.CampaignDraft
import com.personalsystem.core.CampaignSource
import com.personalsystem.core.Part
import com.personalsystem.core.Timetable
import com.personalsystem.core.WeekPlan

/**
 * Courier: 5 weeks to the GXBiQ spec, on the standard campaign template.
 * Shipped as its own module (an adapter), and used to test the campaign rules.
 */
object Courier {
    private fun plan(theory: Int, practical: Int, research: Int, notes: String) =
        WeekPlan(mapOf(Part.THEORY to theory, Part.PRACTICAL to practical, Part.RESEARCH to research), notes)

    /** Monday 30 November 2026, as an epoch day. */
    private const val START = 20_787L

    val timetable: Timetable = CampaignBuilder.build(
        id = "courier-gxbiq",
        draft = CampaignDraft(
            title = "Courier: 5 weeks to the GXBiQ spec",
            subtitle = "One real project, a small version of GXBiQ's shipments, payments and tracking platform, built the way the Senior Java Engineer spec describes.",
            startDay = START,
            weeks = listOf(
                plan(3, 2, 2, "Plan the build: Java 25, hexagonal and DDD with ArchUnit, glossary and ADRs."),
                plan(5, 3, 2, "Postgres, JDBI with no ORM, Flyway, optimistic locking; RabbitMQ, transactional outbox, idempotent consumers."),
                plan(2, 8, 2, "Build shipments, payment routing and tracking; spec-first APIs, RFC 9457, contract tests."),
                plan(3, 4, 2, "Spaced reviews; Docker, OpenTelemetry, Prometheus, Grafana; GitHub Actions and k3s."),
                plan(2, 4, 2, "Load test, code review including AI-written code, and the talk: work in the open."),
            ),
        ),
    )
}

/** Adapter: hands Courier to core through the CampaignSource port. */
object CourierSource : CampaignSource {
    override fun campaigns(): List<Timetable> = listOf(Courier.timetable)
}