package com.shyakdas.powercut.core

/** One power cut being played. Immutable: every action returns the next state. */
data class Evening(
    val level: Level,
    val on: Set<Room> = emptySet(),
    val history: History = emptyList(),
) {
    val turn: Int get() = history.size
    val load: Int get() = on.load
    val batteryLeft: Int get() = Rules.batteryLeft(level, history)
    val isLightBack: Boolean get() = turn >= level.turns

    /** Null when the inverter cannot run that much at once. */
    fun toggle(room: Room): Evening? {
        val next = if (room in on) on - room else on + room
        return if (next.load > level.limit) null else copy(on = next)
    }

    /** Lets 10 minutes pass. Null when the battery cannot last that long. */
    fun wait(): Evening? = if (load > batteryLeft) null else copy(history = history + listOf(on))

    fun rewind(turns: Int): Evening {
        val keep = (turn - turns).coerceAtLeast(0)
        return if (keep == turn) this else copy(on = history[keep], history = history.take(keep))
    }
}
