package com.shyakdas.powercut.core

/** Each turn is 10 minutes. The cut always starts at 8:00. */
fun clock(turn: Int): String = "${8 + turn / 6}:${turn % 6}0"

/** The family lives here. A [guest] only visits, and never forgives. */
enum class Person(val displayName: String, val guest: Boolean = false) {
    PAPA("Papa"),
    DADI("Dadi"),
    DIDI("Didi"),
    MAA("Maa"),
    CHHOTU("Chhotu"),
    PHUPHA("Phupha ji", guest = true),
    BUA("Bua ji", guest = true),
    MAMA("Mama ji", guest = true),
    GOLU("Golu", guest = true),
    BUNTY("DJ Bunty", guest = true),
    PANDIT("Pandit ji", guest = true),
    ;

    companion object {
        val family: List<Person> = entries.filter { !it.guest }
    }
}

/** One person and the one thing they want to run. [cost] is both the load now and the battery used each turn. */
enum class Room(val person: Person, val cost: Int, val title: String, val job: String, val want: String, val sad: String) {
    TV(Person.PAPA, 3, "Papa’s match", "Match", "Papa wants the match", "Papa missed the match"),
    FAN(Person.DADI, 2, "Dadi’s fan", "Fan", "Dadi wants her fan", "Dadi got too hot"),
    WIFI(Person.DIDI, 1, "Didi’s Wi-Fi", "Exam form", "Didi has an exam form", "Didi could not send her form"),
    BULB(Person.MAA, 1, "Maa’s kitchen", "Cooking", "Maa is cooking", "Maa had to cook in the dark"),
    FRIDGE(Person.CHHOTU, 4, "Chhotu’s kulfi", "Kulfi", "Chhotu has kulfi", "Chhotu’s kulfi melted"),
    AC(Person.PHUPHA, 5, "Phupha ji’s AC", "Cooling", "Phupha ji wants the AC", "Phupha ji got angry"),
    MIXER(Person.BUA, 3, "Bua ji’s mixer", "Chutney", "Bua ji makes chutney", "Bua ji got no chutney"),
    PHONE(Person.MAMA, 1, "Mama ji’s phone", "Charging", "Mama ji’s phone is low", "Mama ji missed his call"),
    CRADLE(Person.GOLU, 1, "Golu’s cradle", "Nap", "Golu needs his nap", "Golu woke up crying"),
    DJ(Person.BUNTY, 4, "Bunty’s speakers", "Songs", "DJ Bunty needs speakers", "DJ Bunty packed up"),
    MIC(Person.PANDIT, 1, "Pandit ji’s mic", "Mantras", "Pandit ji needs his mic", "Nobody heard Pandit ji"),
    ;

    /** Loud enough to wake a baby. */
    val noisy: Boolean get() = this == MIXER || this == DJ
}

sealed interface Need {
    /** On for every one of these turns. */
    data class Window(val turns: IntRange) : Need

    /** Never off for two turns in a row. */
    data object NeverOffTwice : Need

    /** On for this many turns, whenever you like. */
    data class AnyTurns(val count: Int) : Need

    /** On for this many turns without a break, whenever you like. */
    data class InARow(val count: Int) : Need

    /** On for every one of these turns, and nothing noisy may run then. */
    data class Nap(val turns: IntRange) : Need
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
