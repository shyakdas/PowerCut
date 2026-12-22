package com.shyakdas.powercut.core

/** What was on in each turn so far. */
typealias History = List<Set<Room>>

object Rules {

    /** True once nothing can make this person happy again. */
    fun isUpset(level: Level, room: Room, history: History): Boolean = when (val need = level.needs.getValue(room)) {
        is Need.Window -> need.turns.any { it < history.size && room !in history[it] }
        Need.NeverOffTwice -> history.zipWithNext().any { (before, after) -> room !in before && room !in after }
        is Need.AnyTurns -> history.count { room in it } + (level.turns - history.size) < need.count
        is Need.InARow -> !hadRow(need, room, history) && lastRow(room, history) + (level.turns - history.size) < need.count
        is Need.Nap -> need.turns.any { it < history.size && (room !in history[it] || history[it].any(Room::noisy)) }
    }

    /** How many turns it has been on without a break, up to now. */
    internal fun lastRow(room: Room, history: History): Int = history.takeLastWhile { room in it }.size

    internal fun hadRow(need: Need.InARow, room: Room, history: History): Boolean {
        var row = 0
        return history.any { on ->
            row = if (room in on) row + 1 else 0
            row >= need.count
        }
    }

    /** True once this person has all they asked for. Dadi is only sure of her fan when the light is back. */
    fun isDone(level: Level, room: Room, history: History): Boolean = !isUpset(level, room, history) &&
        when (val need = level.needs.getValue(room)) {
            is Need.Window -> history.size > need.turns.last
            Need.NeverOffTwice -> history.size == level.turns
            is Need.AnyTurns -> history.count { room in it } >= need.count
            is Need.InARow -> hadRow(need, room, history)
            is Need.Nap -> history.size > need.turns.last
        }

    fun upset(level: Level, history: History): List<Room> = level.rooms.filter { isUpset(level, it, history) }

    fun batteryLeft(level: Level, history: History): Int = level.battery - history.sumOf { it.load }

    /** One upset person is forgiven, but only in homes with 3 or more people, and never a guest. */
    private fun isForgiven(level: Level, upset: List<Room>): Boolean =
        upset.isEmpty() || (upset.size == 1 && level.needs.size > 2 && !upset.first().person.guest)

    /** Call when the light is back. */
    fun verdict(level: Level, history: History): Verdict {
        val upset = upset(level, history)
        val left = batteryLeft(level, history)
        return when {
            !isForgiven(level, upset) -> Verdict.Angry(upset)
            upset.isNotEmpty() -> Verdict.Won(1, left, upset.first())
            left >= level.battery - level.best -> Verdict.Won(3, left, null)
            else -> Verdict.Won(2, left, null)
        }
    }

    fun needText(level: Level, room: Room): String = when (val need = level.needs.getValue(room)) {
        is Need.Window -> "${room.job}, ${clock(need.turns.first)} to ${clock(need.turns.last + 1)}"
        Need.NeverOffTwice -> "Not off twice in a row"
        is Need.AnyTurns -> "On for any ${need.count} turns"
        is Need.InARow -> "On ${need.count} turns in a row"
        is Need.Nap -> "No noise ${clock(need.turns.first)} to ${clock(need.turns.last + 1)}"
    }
}

sealed interface Verdict {
    data class Won(val rating: Int, val batteryLeft: Int, val upset: Room?) : Verdict
    data class Angry(val upset: List<Room>) : Verdict

    /** The battery ran out before [turn]. */
    data class InverterDied(val turn: Int) : Verdict
}
