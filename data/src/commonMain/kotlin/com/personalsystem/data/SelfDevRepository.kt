package com.personalsystem.data

import com.personalsystem.core.FieldSpec
import com.personalsystem.core.Frequency
import com.personalsystem.core.ItemType
import com.personalsystem.core.Measure
import com.personalsystem.core.PartStatus
import com.personalsystem.core.SelfDev
import com.personalsystem.core.SelfDevItem
import com.personalsystem.core.SelfDevPort
import com.personalsystem.core.Step
import com.personalsystem.data.db.SystemDatabase

/** Adapter: self development in SQLite, handed to core through [SelfDevPort]. */
class SelfDevRepository(private val db: SystemDatabase) : SelfDevPort {
    private val q = db.selfDevQueries

    override fun types(): List<ItemType> = SelfDev.defaultTypes + q.selectTypes().executeAsList().map { t ->
        ItemType(
            id = t.id, name = t.name, measure = Measure.valueOf(t.measure), colorHex = t.color_hex, stepName = t.step_name,
            fields = q.typeFields(t.id).executeAsList().map { FieldSpec(it.field_key, it.label) },
        )
    }

    override fun items(): List<SelfDevItem> = q.selectItems().executeAsList().map { i ->
        SelfDevItem(
            id = i.id,
            typeId = i.type_id,
            title = i.title,
            fields = q.fieldsFor(i.id).executeAsList().associate { it.field_key to it.field_value },
            steps = q.stepsFor(i.id).executeAsList().map { Step(it.title, PartStatus.valueOf(it.status), it.record) },
            frequency = when (i.frequency) {
                "DAILY" -> Frequency.Daily
                "HOURLY" -> Frequency.Hourly(i.from_hour!!.toInt(), i.until_hour!!.toInt())
                else -> null
            },
            targetMinutes = i.target_minutes,
        )
    }

    override fun checkIns(itemId: String): Map<Long, Set<Int>> =
        q.checkInsFor(itemId).executeAsList()
            .groupBy({ it.day }, { it.hour.toInt() })
            .mapValues { (_, hours) -> hours.toSet() }

    override fun saveType(type: ItemType) {
        val problems = type.problems()
        require(problems.isEmpty()) { problems.joinToString(" ") }
        require(SelfDev.defaultTypes.none { it.id == type.id }) { "That's one of the starting types." }
        db.transaction {
            q.insertType(type.id, type.name.trim(), type.measure.name, type.colorHex, type.stepName.trim())
            type.fields.forEachIndexed { i, f -> q.insertTypeField(type.id, i.toLong(), f.key, f.label.trim()) }
        }
    }

    override fun saveItem(item: SelfDevItem) {
        val type = types().firstOrNull { it.id == item.typeId } ?: error("Unknown type ${item.typeId}.")
        val problems = SelfDev.problems(item, type)
        require(problems.isEmpty()) { problems.joinToString(" ") }

        val frequency: Triple<String?, Long?, Long?> = when (val f = item.frequency) {
            null -> Triple(null, null, null)
            Frequency.Daily -> Triple("DAILY", null, null)
            is Frequency.Hourly -> Triple("HOURLY", f.fromHour.toLong(), f.untilHour.toLong())
        }
        val (kind, from, until) = frequency
        val title = item.title.trim()
        db.transaction {
            q.insertItemIfNew(item.id, item.typeId, title, kind, from, until, item.targetMinutes)
            q.updateItem(title, kind, from, until, item.targetMinutes, item.id)
            q.clearFields(item.id)
            item.fields.forEach { (key, value) -> q.insertField(item.id, key, value.trim()) }
            q.clearSteps(item.id)
            item.steps.forEachIndexed { i, s -> q.insertStep(item.id, i.toLong(), s.title.trim(), s.status.name, s.record) }
        }
    }

    override fun setCheckIn(itemId: String, day: Long, hour: Int, done: Boolean) {
        if (done) q.addCheckIn(itemId, day, hour.toLong()) else q.removeCheckIn(itemId, day, hour.toLong())
    }
}