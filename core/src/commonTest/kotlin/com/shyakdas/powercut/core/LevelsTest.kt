package com.shyakdas.powercut.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LevelsTest {

    /** Same numbers as the design's rules board. */
    private val waysToWin = listOf(1, 8, 7, 13, 12, 53, 3, 127, 28, 43)
    private val waysToGetThreeBulbs = listOf(1, 1, 1, 1, 3, 1, 1, 7, 2, 2)

    @Test
    fun everyLevelHasTheDesignedNumberOfPlans() {
        val costs = Levels.all.map { Planner(it).allCosts() }
        assertEquals(waysToWin, costs.map { it.size })
        assertEquals(waysToGetThreeBulbs, Levels.all.mapIndexed { i, level -> costs[i].count { it == level.best } })
    }

    @Test
    fun bestIsTheLeastBatteryPossible() {
        for (level in Levels.all) {
            assertEquals(level.best, Planner(level).allCosts().min(), level.title)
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
    fun levelsAreInOrderAndFitTheHouse() {
        assertEquals((1..10).toList(), Levels.all.map { it.number })
        assertEquals(Levels.count, Levels.all.map { it.id }.toSet().size)
        for (level in Levels.all) {
            assertTrue(level.turns in 1..6 && level.battery >= level.best && level.needs.size in 1..5, level.title)
        }
    }
}
