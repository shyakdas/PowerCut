package com.shyakdas.powercut.core

/** Finds the cheapest way to keep everyone happy. The paid hint uses it, and the tests check every level with it. */
class Planner(private val level: Level) {

    /** [cost] is the battery still needed. [next] is what to run now, or null when the light is back. */
    data class Plan(val cost: Int, val next: Set<Room>?)

    private data class Key(val turn: Int, val last: Set<Room>, val used: List<Int>)

    private val counted = level.rooms.filter { level.needs[it] is Need.AnyTurns }
    private val memo = mutableMapOf<Key, Plan?>()

    /** Everything the inverter can run at once, smallest load first. */
    private val choices: List<Set<Room>> = (0 until (1 shl level.rooms.size))
        .map { mask -> level.rooms.filterIndexed { i, _ -> mask and (1 shl i) != 0 }.toSet() }
        .filter { it.load <= level.limit }
        .sortedBy { it.load }

    /** Null when someone will be upset whatever you do. Does not look at the battery that is left. */
    fun best(history: History = emptyList()): Plan? {
        if (Rules.upset(level, history).isNotEmpty()) return null
        return search(history)
    }

    private fun search(history: History): Plan? {
        if (history.size == level.turns) return Plan(0, null)
        val key = Key(history.size, history.lastOrNull().orEmpty(), counted.map { room -> history.count { room in it } })
        if (key in memo) return memo[key]
        var best: Plan? = null
        for (choice in choices) {
            val next = history + listOf(choice)
            if (Rules.upset(level, next).isNotEmpty()) continue
            val rest = search(next) ?: continue
            val cost = choice.load + rest.cost
            if (best == null || cost < best.cost) best = Plan(cost, choice)
        }
        memo[key] = best
        return best
    }

    /** Battery used by every plan that keeps everyone happy. Used by the tests. */
    fun allCosts(): List<Int> {
        val costs = mutableListOf<Int>()
        fun go(history: History, spent: Int) {
            if (spent > level.battery || Rules.upset(level, history).isNotEmpty()) return
            if (history.size == level.turns) {
                costs += spent
                return
            }
            for (choice in choices) go(history + listOf(choice), spent + choice.load)
        }
        go(emptyList(), 0)
        return costs
    }
}
