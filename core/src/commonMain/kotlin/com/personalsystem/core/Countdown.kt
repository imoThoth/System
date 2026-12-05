package com.personalsystem.core

/** One stretch of running time. [endedAt] is null while it's still running. Times are epoch milliseconds. */
data class Session(val id: String, val startedAt: Long, val endedAt: Long? = null) {
    val isRunning: Boolean get() = endedAt == null
    fun duration(now: Long): Long = ((endedAt ?: now) - startedAt).coerceAtLeast(0)
}

/**
 * A countdown made of sessions. Shared by tasks and the free timer.
 *
 * Rules:
 * - The length is fixed when it's created.
 * - It only finishes when the remaining time reaches 0.
 * - Deleting a session puts its time back on the countdown.
 */
data class Countdown(
    val lengthMillis: Long,
    val sessions: List<Session> = emptyList(),
    val finishedAt: Long? = null,
) {
    init {
        require(lengthMillis > 0) { "A countdown needs a length above zero." }
    }

    val isFinished: Boolean get() = finishedAt != null
    val isRunning: Boolean get() = sessions.any { it.isRunning }

    fun elapsed(now: Long): Long = sessions.sumOf { it.duration(now) }.coerceAtMost(lengthMillis)
    fun remaining(now: Long): Long = lengthMillis - elapsed(now)

    fun start(sessionId: String, now: Long): Countdown {
        check(!isFinished) { "This countdown has already reached 0." }
        check(!isRunning) { "This countdown is already running." }
        return copy(sessions = sessions + Session(sessionId, startedAt = now))
    }

    fun pause(now: Long): Countdown {
        check(isRunning) { "This countdown isn't running." }
        return copy(sessions = sessions.map { if (it.isRunning) it.copy(endedAt = now) else it })
    }

    /**
     * Call regularly while running. When the time is used up, the running session is closed at the
     * exact moment the countdown hit 0 and the countdown is marked finished.
     */
    fun tick(now: Long): Countdown {
        if (!isRunning || isFinished) return this
        val running = sessions.single { it.isRunning }
        val doneBefore = sessions.filter { !it.isRunning }.sumOf { it.duration(now) }
        val zeroAt = running.startedAt + (lengthMillis - doneBefore)
        if (now < zeroAt) return this
        return copy(
            sessions = sessions.map { if (it.isRunning) it.copy(endedAt = zeroAt) else it },
            finishedAt = zeroAt,
        )
    }

    fun deleteSession(sessionId: String): Countdown {
        check(!isFinished) { "Sessions are locked once the countdown has reached 0." }
        val session = sessions.firstOrNull { it.id == sessionId } ?: error("No session with id $sessionId.")
        check(!session.isRunning) { "Pause the timer before deleting this session." }
        return copy(sessions = sessions - session)
    }
}
