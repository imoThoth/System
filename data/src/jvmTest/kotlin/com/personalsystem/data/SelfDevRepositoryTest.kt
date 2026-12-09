package com.personalsystem.data

import com.personalsystem.core.FieldSpec
import com.personalsystem.core.Frequency
import com.personalsystem.core.ItemType
import com.personalsystem.core.Measure
import com.personalsystem.core.PartStatus
import com.personalsystem.core.SelfDev
import com.personalsystem.core.SelfDevItem
import com.personalsystem.core.Step
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class SelfDevRepositoryTest {
    private val repo = SelfDevRepository(DesktopDatabase.inMemory())

    private val book = SelfDevItem(
        id = "b1", typeId = "books", title = "Atomic Habits",
        fields = mapOf("author" to "James Clear"),
        steps = listOf(Step("Tiny habits", PartStatus.DONE, "1% better"), Step("Identity")),
    )

    @Test
    fun theStartingTypesAreAlwaysThere() =
        assertEquals(SelfDev.defaultTypes, repo.types())

    @Test
    fun aTypeYouAddComesBackWithItsFields() {
        val podcasts = ItemType("podcasts", "Podcasts", Measure.STEPS, 0xFF00838F, "Episode", listOf(FieldSpec("host", "Host")))
        repo.saveType(podcasts)
        assertEquals(podcasts, repo.types().last())
    }

    @Test
    fun aStartingTypeCannotBeOverwritten() {
        assertFailsWith<IllegalArgumentException> { repo.saveType(SelfDev.defaultTypes.first()) }
    }

    @Test
    fun anItemComesBackExactlyAsSaved() {
        repo.saveItem(book)
        assertEquals(listOf(book), repo.items())
    }

    @Test
    fun updatingAnItemKeepsItsCheckIns() {
        val habit = SelfDevItem("h1", "habits", "Water", frequency = Frequency.Hourly(9, 11))
        repo.saveItem(habit)
        repo.setCheckIn("h1", day = 5, hour = 9, done = true)
        repo.setCheckIn("h1", day = 5, hour = 10, done = true)
        repo.setCheckIn("h1", day = 5, hour = 10, done = false)

        repo.saveItem(habit.copy(title = "Drink water"))
        assertEquals("Drink water", repo.items().single().title)
        assertEquals(mapOf(5L to setOf(9)), repo.checkIns("h1"))
    }

    @Test
    fun aBadItemSavesNothing() {
        assertFailsWith<IllegalArgumentException> { repo.saveItem(book.copy(steps = emptyList())) }
        assertTrue(repo.items().isEmpty())
    }
}