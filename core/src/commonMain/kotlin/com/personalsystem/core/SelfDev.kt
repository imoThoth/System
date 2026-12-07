package com.personalsystem.core

/** How an item's progress is measured. */
enum class Measure {
    /** Steps Done out of all steps: books, courses, goals. */
    STEPS,
    /** Check-ins, daily or hourly, with a streak: habits, reflection. */
    CHECK_INS,
    /** Minutes from finished linked quests against a target. */
    MINUTES,
}

/** An extra field every item of a type has, like a book's Author. */
data class FieldSpec(val key: String, val label: String)

/** A type is a template: its fields, how progress is measured, and what its steps are called. */
data class ItemType(
    val id: String,
    val name: String,
    val measure: Measure,
    val colorHex: Long,
    val stepName: String = "Step",
    val fields: List<FieldSpec> = emptyList(),
) {
    fun problems(): List<String> = buildList {
        if (name.isBlank()) add("Give the type a name.")
        if (measure == Measure.STEPS && stepName.isBlank()) add("Name the steps, like Chapter or Module.")
        if (fields.any { it.label.isBlank() }) add("Every field needs a name.")
        if (fields.map { it.key }.toSet().size != fields.size) add("Each field needs its own name.")
    }
}

/** One step of an item, like a chapter. [record] is what you wrote about it. */
data class Step(val title: String, val status: PartStatus = PartStatus.TODO, val record: String = "")

/** One thing you're developing. [frequency] is for check-in types; [targetMinutes] for minute types. */
data class SelfDevItem(
    val id: String,
    val typeId: String,
    val title: String,
    val fields: Map<String, String> = emptyMap(),
    val steps: List<Step> = emptyList(),
    val frequency: Frequency? = null,
    val targetMinutes: Long? = null,
)

data class ItemProgress(val done: Long, val total: Long) {
    val fraction: Float get() = if (total <= 0) 0f else (done.toFloat() / total).coerceIn(0f, 1f)
}

object SelfDev {
    /** The types every install starts with. You can add your own in the app. */
    val defaultTypes = listOf(
        ItemType("habits", "Habits", Measure.CHECK_INS, 0xFF2E9E5B),
        ItemType("goals", "Goals", Measure.STEPS, 0xFFE4572E, stepName = "Milestone"),
        ItemType("reflection", "Reflection", Measure.CHECK_INS, 0xFF7B3FE4),
        ItemType("books", "Books", Measure.STEPS, 0xFF1240E0, stepName = "Chapter", fields = listOf(FieldSpec("author", "Author"))),
        ItemType("courses", "Courses", Measure.STEPS, 0xFFD62F7F, stepName = "Module",
            fields = listOf(FieldSpec("provider", "Provider"), FieldSpec("link", "Link"))),
    )

    /** What stops an item being saved; empty when it's fine. */
    fun problems(item: SelfDevItem, type: ItemType): List<String> = buildList {
        if (item.title.isBlank()) add("Give it a title.")
        when (type.measure) {
            Measure.STEPS ->
                if (item.steps.isEmpty() || item.steps.any { it.title.isBlank() })
                    add("Add at least one ${type.stepName.lowercase()}, each with a title.")
            Measure.CHECK_INS -> if (item.frequency == null) add("Choose every day or every hour.")
            Measure.MINUTES -> if ((item.targetMinutes ?: 0) <= 0) add("Set a target time.")
        }
    }

    /** The item as a Habit, so check-ins and streaks use the rules that already exist. */
    fun habitOf(item: SelfDevItem, checkIns: Map<Long, Set<Int>>): Habit? =
        item.frequency?.let { Habit(item.id, item.title, it, checkIns) }

    /** Progress for the title strip and the sidebar bar. [minutes] comes from finished linked quests. */
    fun progress(
        item: SelfDevItem,
        type: ItemType,
        minutes: Long,
        today: Long,
        checkIns: Map<Long, Set<Int>> = emptyMap(),
    ): ItemProgress = when (type.measure) {
        Measure.STEPS -> ItemProgress(item.steps.count { it.status == PartStatus.DONE }.toLong(), item.steps.size.toLong())
        Measure.MINUTES -> ItemProgress(minutes, item.targetMinutes ?: 0)
        Measure.CHECK_INS -> {
            val habit = habitOf(item, checkIns)
            ItemProgress(habit?.checkInsOn(today)?.toLong() ?: 0, habit?.requiredPerDay?.toLong() ?: 0)
        }
    }

    /** The step button: To do → In progress → Done → To do. Reaching Done earns the step's XP. */
    fun cycleStep(item: SelfDevItem, index: Int): Pair<SelfDevItem, XpEvent?> {
        val step = item.steps[index]
        val next = step.status.next()
        val updated = item.copy(steps = item.steps.toMutableList().also { it[index] = step.copy(status = next) })
        return updated to if (next == PartStatus.DONE) XpRules.stepDone(item.id, index) else null
    }

    fun isComplete(item: SelfDevItem, type: ItemType): Boolean =
        type.measure == Measure.STEPS && item.steps.isNotEmpty() && item.steps.all { it.status == PartStatus.DONE }
}