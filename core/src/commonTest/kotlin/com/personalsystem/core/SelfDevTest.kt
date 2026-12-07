package com.personalsystem.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SelfDevTest {
    private val books = SelfDev.defaultTypes.single { it.id == "books" }
    private val habits = SelfDev.defaultTypes.single { it.id == "habits" }

    private val book = SelfDevItem(
        id = "b1", typeId = "books", title = "Atomic Habits",
        fields = mapOf("author" to "James Clear"),
        steps = listOf(Step("The surprising power of tiny habits"), Step("How habits shape identity")),
    )

    @Test fun thereAreFiveStartingTypes() =
        assertEquals(listOf("habits", "goals", "reflection", "books", "courses"), SelfDev.defaultTypes.map { it.id })

    @Test fun aBookNeedsATitleAndChapters() {
        assertTrue(SelfDev.problems(book, books).isEmpty())
        assertEquals(1, SelfDev.problems(book.copy(steps = emptyList()), books).size)
        assertEquals(1, SelfDev.problems(book.copy(title = " "), books).size)
    }

    @Test fun aHabitNeedsAFrequency() {
        val habit = SelfDevItem("h1", "habits", "Read 10 pages")
        assertEquals(1, SelfDev.problems(habit, habits).size)
        assertTrue(SelfDev.problems(habit.copy(frequency = Frequency.Daily), habits).isEmpty())
    }

    @Test fun reachingDoneEarnsTheStepXp() {
        val (inProgress, first) = SelfDev.cycleStep(book, 0)
        assertNull(first)
        val (done, second) = SelfDev.cycleStep(inProgress, 0)
        assertEquals(PartStatus.DONE, done.steps[0].status)
        assertEquals(XpEvent("step:b1:0", 25), second)
    }

    @Test fun stepProgressCountsDoneSteps() {
        val (once, _) = SelfDev.cycleStep(book, 0)
        val (done, _) = SelfDev.cycleStep(once, 0)
        val p = SelfDev.progress(done, books, minutes = 0, today = 0)
        assertEquals(ItemProgress(1, 2), p)
        assertEquals(0.5f, p.fraction)
        assertFalse(SelfDev.isComplete(done, books))
    }

    @Test fun aHourlyHabitShowsTodaysCheckInsAgainstItsHours() {
        val habit = SelfDevItem("h1", "habits", "Water", frequency = Frequency.Hourly(9, 12))
        val p = SelfDev.progress(habit, habits, minutes = 0, today = 5, checkIns = mapOf(5L to setOf(9, 10)))
        assertEquals(ItemProgress(2, 4), p)
    }

    @Test fun aTypeNeedsANameAndUniqueFields() {
        assertTrue(books.problems().isEmpty())
        assertEquals(1, books.copy(name = "").problems().size)
        assertEquals(1, books.copy(fields = listOf(FieldSpec("a", "A"), FieldSpec("a", "B"))).problems().size)
    }
}