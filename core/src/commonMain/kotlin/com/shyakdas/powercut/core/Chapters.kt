package com.shyakdas.powercut.core

/** Ten evenings that tell one story. [guests] arrive before the first one, and [pages] introduce them. */
class Chapter(
    val number: Int,
    val title: String,
    val levels: IntRange,
    val guests: List<Person> = emptyList(),
    val pages: List<String> = emptyList(),
    val voices: List<Voice> = emptyList(),
    val start: String = "",
) {
    companion object {
        /** The page that waits until the player has said namaste to every guest. */
        const val MEET_PAGE = 1

        val all = listOf(
            Chapter(1, "The first cuts", 1..10),
            Chapter(
                2,
                "The relatives",
                11..20,
                listOf(Person.PHUPHA, Person.BUA, Person.GOLU, Person.MAMA),
                listOf(
                    "Ding dong! The relatives are here!",
                    "Four guests. Tap each one to say namaste!",
                    "Guests never forgive. Keep every one of them happy!",
                ),
                listOf(Voice.RELATIVES_1, Voice.RELATIVES_2, Voice.RELATIVES_3),
                "Let them in",
            ),
            Chapter(
                3,
                "Wedding week",
                21..30,
                listOf(Person.BUNTY, Person.PANDIT),
                listOf(
                    "Wedding week! Mama ji is getting married!",
                    "Two new guests. Tap them to say namaste!",
                    "Loud music, long evenings, and Golu still needs his nap!",
                ),
                listOf(Voice.WEDDING_1, Voice.WEDDING_2, Voice.WEDDING_3),
                "Start the party",
            ),
        )

        fun of(level: Int): Chapter = all.first { level in it.levels }
    }
}
