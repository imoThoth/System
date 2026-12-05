package com.personalsystem.timetables.courier

import com.personalsystem.core.Part
import com.personalsystem.core.Phase
import com.personalsystem.core.Timetable
import com.personalsystem.core.Week

/**
 * Courier: 12 weeks to the GXBiQ spec. Shipped as its own module so it can be removed
 * from the app when you're done with it.
 */
object Courier {
    private fun hours(theory: Int, practical: Int, research: Int) =
        mapOf(Part.THEORY to theory, Part.PRACTICAL to practical, Part.RESEARCH to research)

    val timetable = Timetable(
        id = "courier-gxbiq",
        title = "Courier: 12 weeks to the GXBiQ spec",
        subtitle = "One real project, a small version of GXBiQ's shipments, payments and tracking platform, built the way the Senior Java Engineer spec describes.",
        phases = listOf(
            Phase("core", "Interview core", 0xFF1240E0),
            Phase("msg", "Messaging", 0xFF00838F),
            Phase("test", "Contracts and testing", 0xFF7B3FD1),
            Phase("pay", "Payments and framework", 0xFFD9480F),
            Phase("ops", "Operations", 0xFF2A7A46),
            Phase("lead", "Leadership and beyond", 0xFFC2185B),
        ),
        weeks = listOf(
            Week("2026-12-07", "core", "Scaffold the hexagon", "Java 25; hexagonal and DDD with ArchUnit; glossary and ADRs", hours(3, 5, 2)),
            Week("2026-12-14", "core", "Postgres, JDBI and locking", "Postgres, JDBI with no ORM, Flyway, optimistic locking", hours(3, 5, 2)),
            Week("2026-12-21", "core", "Change a live schema", "Changing the schema of a live system", hours(2, 3, 1)),
            Week("2026-12-28", "msg", "Transactional outbox", "RabbitMQ, transactional outbox, publisher confirms, domain events", hours(2, 4, 2)),
            Week("2027-01-04", "msg", "Idempotent consumer", "Idempotent consumers; keeping the database and broker consistent", hours(3, 5, 2)),
            Week("2027-01-11", "test", "Contracts and test layers", "Spec-first APIs, RFC 9457, contract tests; a real testing practice", hours(3, 5, 2)),
            Week("2027-01-18", "pay", "Payment routing", "Their payment-routing service", hours(3, 5, 2)),
            Week("2027-01-25", "pay", "Micronaut vs Spring", "Micronaut, or Spring with a clear view of the trade-offs", hours(3, 5, 2)),
            Week("2027-02-01", "ops", "Observability", "Docker, OpenTelemetry, Prometheus, Grafana", hours(3, 5, 2)),
            Week("2027-02-08", "ops", "CI and k3s", "GitHub Actions; the move to Kubernetes (k3s)", hours(3, 5, 2)),
            Week("2027-02-15", "lead", "Review and mentoring", "Code review including AI-written code; helping .NET engineers move to Java", hours(3, 5, 2)),
            Week("2027-02-22", "lead", "Load test and the talk", "Interview stage 2; working in the open", hours(3, 5, 2)),
        ),
    )
}
