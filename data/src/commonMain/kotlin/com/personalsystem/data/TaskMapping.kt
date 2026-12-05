package com.personalsystem.data

import com.personalsystem.core.Countdown
import com.personalsystem.core.Part
import com.personalsystem.core.Priority
import com.personalsystem.core.Repeat
import com.personalsystem.core.Session
import com.personalsystem.core.Task
import com.personalsystem.core.TaskLink
import com.personalsystem.data.db.Session as SessionRow
import com.personalsystem.data.db.Task as TaskRow

/** The three link columns: type, target and part. */
internal data class LinkColumns(val type: String, val target: String?, val part: String?)

internal fun TaskLink.toColumns(): LinkColumns = when (this) {
    TaskLink.Standalone -> LinkColumns("STANDALONE", null, null)
    is TaskLink.Timetable -> LinkColumns("TIMETABLE", timetableId, part.name)
    is TaskLink.SelfDevelopment -> LinkColumns("SELF_DEVELOPMENT", itemId, null)
}

internal fun linkFrom(c: LinkColumns): TaskLink = when (c.type) {
    "STANDALONE" -> TaskLink.Standalone
    "TIMETABLE" -> TaskLink.Timetable(requireNotNull(c.target), Part.valueOf(requireNotNull(c.part)))
    "SELF_DEVELOPMENT" -> TaskLink.SelfDevelopment(requireNotNull(c.target))
    else -> error("Unknown link type ${c.type}")
}

internal fun TaskRow.linkColumns() = LinkColumns(link_type, link_target, link_part)

internal fun Task.toRow(createdAt: Long): TaskRow {
    val link = link.toColumns()
    return TaskRow(
        id = id, name = name,
        link_type = link.type, link_target = link.target, link_part = link.part,
        length_millis = countdown.lengthMillis, finished_at = countdown.finishedAt,
        due_epoch_day = dueEpochDay, priority = priority.name, repeat_rule = repeat.name,
        notes = notes, created_at = createdAt,
    )
}

internal fun Session.toRow(taskId: String) = SessionRow(id, taskId, startedAt, endedAt)

internal fun TaskRow.toTask(sessions: List<SessionRow>) = Task(
    id = id,
    name = name,
    link = linkFrom(linkColumns()),
    countdown = Countdown(length_millis, sessions.map { Session(it.id, it.started_at, it.ended_at) }, finished_at),
    dueEpochDay = due_epoch_day,
    priority = Priority.valueOf(priority),
    repeat = Repeat.valueOf(repeat_rule),
    notes = notes,
)