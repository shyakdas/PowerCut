package com.shyakdas.powercut.core

/** What was on in each turn so far. */
typealias History = List<Set<Room>>

object Rules {

    /** True once nothing can make this person happy again. */
    fun isUpset(level: Level, room: Room, history: History): Boolean = when (val need = level.needs.getValue(room)) {
        is Need.Window -> need.turns.any { it < history.size && room !in history[it] }
        Need.NeverOffTwice -> history.zipWithNext().any { (before, after) -> room !in before && room !in after }
        is Need.AnyTurns -> history.count { room in it } + (level.turns - history.size) < need.count
    }

    /** True once this person has all they asked for. Dadi is only sure of her fan when the light is back. */
    fun isDone(level: Level, room: Room, history: History): Boolean = !isUpset(level, room, history) &&
        when (val need = level.needs.getValue(room)) {
            is Need.Window -> history.size > need.turns.last
            Need.NeverOffTwice -> history.size == level.turns
            is Need.AnyTurns -> history.count { room in it } >= need.count
        }

    fun upset(level: Level, history: History): List<Room> = level.rooms.filter { isUpset(level, it, history) }

    fun batteryLeft(level: Level, history: History): Int = level.battery - history.sumOf { it.load }

    /** One upset person is forgiven, but only in homes with 3 or more people. */
    fun upsetAllowed(level: Level): Int = if (level.needs.size > 2) 1 else 0

    /** Call when the light is back. */
    fun verdict(level: Level, history: History): Verdict {
        val upset = upset(level, history)
        val left = batteryLeft(level, history)
        return when {
            upset.size > upsetAllowed(level) -> Verdict.Angry(upset)
            upset.isNotEmpty() -> Verdict.Won(1, left, upset.first())
            left >= level.battery - level.best -> Verdict.Won(3, left, null)
            else -> Verdict.Won(2, left, null)
        }
    }

    fun needText(level: Level, room: Room): String = when (val need = level.needs.getValue(room)) {
        is Need.Window -> "${room.job}, ${clock(need.turns.first)} to ${clock(need.turns.last + 1)}"
        Need.NeverOffTwice -> "Not off twice in a row"
        is Need.AnyTurns -> "On for any ${need.count} turns"
    }
}

sealed interface Verdict {
    data class Won(val rating: Int, val batteryLeft: Int, val upset: Room?) : Verdict
    data class Angry(val upset: List<Room>) : Verdict

    /** The battery ran out before [turn]. */
    data class InverterDied(val turn: Int) : Verdict
}
