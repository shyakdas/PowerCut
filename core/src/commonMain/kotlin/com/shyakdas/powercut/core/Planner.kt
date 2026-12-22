package com.shyakdas.powercut.core

/** Finds the cheapest way to keep everyone happy. The paid hint uses it, and the tests check every level with it. */
class Planner(private val level: Level) {

    /** [cost] is the battery still needed. [next] is what to run now, or null when the light is back. */
    data class Plan(val cost: Int, val next: Set<Room>?)

    /** All that matters about the past. Two evenings with the same key have the same future. */
    private data class Key(val turn: Int, val rooms: List<Int>)

    private val memo = mutableMapOf<Key, Plan?>()
    private val costs = mutableMapOf<Key, Map<Int, Long>>()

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
        val key = key(history)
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

    private fun key(history: History) = Key(
        history.size,
        level.rooms.map { room ->
            when (val need = level.needs.getValue(room)) {
                is Need.Window, is Need.Nap -> 0
                Need.NeverOffTwice -> if (history.isNotEmpty() && room !in history.last()) 1 else 0
                is Need.AnyTurns -> minOf(need.count, history.count { room in it })
                is Need.InARow -> if (Rules.hadRow(need, room, history)) need.count else Rules.lastRow(room, history)
            }
        },
    )

    /** How many plans keep everyone happy, for each amount of battery they use. The tests use it. */
    fun plansByCost(history: History = emptyList()): Map<Int, Long> {
        if (history.size == level.turns) return mapOf(0 to 1L)
        return costs.getOrPut(key(history)) {
            val sum = mutableMapOf<Int, Long>()
            for (choice in choices) {
                val next = history + listOf(choice)
                if (Rules.upset(level, next).isNotEmpty()) continue
                for ((cost, plans) in plansByCost(next)) sum[cost + choice.load] = (sum[cost + choice.load] ?: 0L) + plans
            }
            sum
        }
    }
}
