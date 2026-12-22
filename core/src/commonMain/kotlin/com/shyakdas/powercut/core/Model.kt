package com.shyakdas.powercut.core

/** Each turn is 10 minutes. The cut always starts at 8:00. */
fun clock(turn: Int): String = if (turn < 6) "8:${turn}0" else "9:00"

enum class Person(val displayName: String) {
    PAPA("Papa"),
    DADI("Dadi"),
    DIDI("Didi"),
    MAA("Maa"),
    CHHOTU("Chhotu"),
}

/** One person and the one thing they want to run. [cost] is both the load now and the battery used each turn. */
enum class Room(val person: Person, val cost: Int, val title: String, val job: String, val want: String, val sad: String) {
    TV(Person.PAPA, 3, "Papa’s match", "Match", "Papa wants the match", "Papa missed the match"),
    FAN(Person.DADI, 2, "Dadi’s fan", "Fan", "Dadi wants her fan", "Dadi got too hot"),
    WIFI(Person.DIDI, 1, "Didi’s Wi-Fi", "Exam form", "Didi has an exam form", "Didi could not send her form"),
    BULB(Person.MAA, 1, "Maa’s kitchen", "Cooking", "Maa is cooking", "Maa had to cook in the dark"),
    FRIDGE(Person.CHHOTU, 4, "Chhotu’s kulfi", "Kulfi", "Chhotu has kulfi", "Chhotu’s kulfi melted"),
}

sealed interface Need {
    /** On for every one of these turns. */
    data class Window(val turns: IntRange) : Need

    /** Never off for two turns in a row. */
    data object NeverOffTwice : Need

    /** On for this many turns, whenever you like. */
    data class AnyTurns(val count: Int) : Need
}

data class Level(
    val id: String,
    val number: Int,
    val title: String,
    val tip: String,
    val hint: String,
    val turns: Int,
    /** The most load the inverter can run at once. */
    val limit: Int,
    val battery: Int,
    /** The least battery that keeps everyone happy. */
    val best: Int,
    /** In the order they appear in the house. */
    val needs: Map<Room, Need>,
) {
    val rooms: List<Room> get() = needs.keys.toList()
}

val Set<Room>.load: Int get() = sumOf { it.cost }
