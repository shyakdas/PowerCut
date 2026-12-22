package com.shyakdas.powercut.core

/** All the words the game says. Keep them here so another language is one file away. */
object Words {

    val story = listOf(
        "It is eight o’clock on a hot evening. The whole family is at home.",
        "Suddenly, the whole street goes dark. Power cut!",
        "You have one small inverter. It cannot run everything together.",
        "Dadi wants her fan. Papa wants the match. And Chhotu’s kulfi is melting!",
        "Tap a room to give it power. Then wait ten minutes, and choose again.",
        "Keep everyone happy until the light is back. Then the whole street shouts: Light aa gayi!",
    )

    const val STORY_INTRO = "Hear the story of one evening, one family and one small inverter."
    const val TOO_LATE = "This plan can’t keep everyone happy any more. Undo a turn and try again."

    fun using(load: Int) = if (load == 0) "Everything is off." else "This turn will use $load battery."
    fun tooMuch(load: Int, limit: Int) = "That needs $load. The inverter can run only $limit at once."
    fun itIs(turn: Int) = "It is ${clock(turn)}. What should stay on?"
    fun backTo(turn: Int) = "Back to ${clock(turn)}."
    fun upset(room: Room) = "${room.sad}. Undo to try again."

    fun move(rooms: Set<Room>): String {
        val names = rooms.map { it.title }
        return when (names.size) {
            0 -> "Turn everything off and wait."
            1 -> "Run only ${names[0]}. Then wait."
            else -> "Run only ${names.dropLast(1).joinToString(", ")} and ${names.last()}. Then wait."
        }
    }
}
