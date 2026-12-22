package com.shyakdas.powercut.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LevelsTest {

    /** Same numbers as the design's rules board. */
    private val waysToWin = listOf(1, 8, 7, 13, 12, 53, 3, 127, 28, 43) +
        listOf(22, 12, 17, 17, 11, 6, 24, 8, 20, 8) + listOf(35, 33, 24, 6, 3, 14, 9, 12, 5, 6)
    private val waysToGetThreeBulbs = listOf(1, 1, 1, 1, 3, 1, 1, 7, 2, 2) +
        listOf(4, 1, 1, 1, 2, 1, 4, 1, 1, 2) + listOf(2, 1, 4, 2, 1, 1, 2, 1, 1, 1)

    @Test
    fun everyLevelHasTheDesignedNumberOfPlans() {
        val plans = Levels.all.map { Planner(it).plansByCost() }
        assertEquals(waysToWin, Levels.all.mapIndexed { i, level -> plans[i].filterKeys { it <= level.battery }.values.sum().toInt() })
        assertEquals(waysToGetThreeBulbs, Levels.all.mapIndexed { i, level -> plans[i].getValue(level.best).toInt() })
    }

    @Test
    fun bestIsTheLeastBatteryPossible() {
        for (level in Levels.all) {
            assertEquals(level.best, Planner(level).plansByCost().keys.min(), level.title)
            assertEquals(level.best, Planner(level).best()?.cost, level.title)
        }
    }

    @Test
    fun followingTheHintEveryTurnEarnsThreeBulbs() {
        for (level in Levels.all) {
            var evening = Evening(level)
            while (!evening.isLightBack) evening = evening.copy(on = Planner(level).best(evening.history)!!.next!!).wait()!!
            assertEquals(3, (Rules.verdict(level, evening.history) as Verdict.Won).rating, level.title)
        }
    }

    @Test
    fun chaptersCoverEveryLevelAndBringNewPeople() {
        assertEquals((1..Levels.count).toList(), Chapter.all.flatMap { it.levels })
        val known = Person.family.toMutableSet()
        for (chapter in Chapter.all) {
            known += chapter.guests
            assertEquals(chapter.pages.size, chapter.voices.size)
            val people = chapter.levels.flatMap { n -> Levels.number(n).rooms.map { it.person } }.toSet()
            assertTrue(known.containsAll(people), "nobody turns up before they are introduced")
            assertTrue(people.containsAll(chapter.guests), "every guest gets a level")
        }
    }

    @Test
    fun levelsAreInOrderAndFitTheHouse() {
        assertEquals((1..30).toList(), Levels.all.map { it.number })
        assertEquals(Levels.count, Levels.all.map { it.id }.toSet().size)
        for (level in Levels.all) {
            val napping = Room.CRADLE in level.needs
            assertEquals(napping, level.needs[Room.CRADLE] is Need.Nap, level.title)
            assertTrue(level.turns in 1..8 && level.battery >= level.best && level.needs.size in 1..6, level.title)
        }
    }
}
