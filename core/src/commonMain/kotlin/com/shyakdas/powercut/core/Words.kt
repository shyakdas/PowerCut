package com.shyakdas.powercut.core

/** All the words the game says. Keep them here so another language is one file away. */
object Words {

    /** Short on purpose: about eight words a page. The pictures tell the rest. */
    val story = listOf(
        "A hot summer evening. The whole city is awake.",
        "Meet your family. Tap them to say hello!",
        "Oh no. Power cut!",
        "Dadi is hot. The match is gone. The kulfi is melting!",
        "You have one small inverter. Only you can save the evening!",
    )

    /** This page waits until the player has said hello to everyone. */
    const val MEET_PAGE = 1

    /** The page where the city goes dark. */
    const val CUT_PAGE = 2

    val lesson = mapOf(
        Lesson.FAN_ON to "Dadi is too hot. Tap her window.",
        Lesson.WAIT to "Ahh! Now wait ten minutes.",
        Lesson.TV_ON to "Papa wants his match. Tap his window.",
        Lesson.FAN_OFF to "Too much! Turn the fan off first.",
        Lesson.TV_AGAIN to "Now there is room. Turn on the TV.",
        Lesson.WAIT_AGAIN to "Papa is happy! Wait once more.",
        Lesson.DONE to "Light aa gayi! You made everyone happy.",
    )

    val hello = mapOf(
        Person.PAPA to "Shh! The match is on!",
        Person.DADI to "My fan is my best friend!",
        Person.DIDI to "My form is due today!",
        Person.MAA to "Dal is almost ready!",
        Person.CHHOTU to "Hands off my kulfi!",
        Person.PHUPHA to "Where is the AC?",
        Person.BUA to "So thin! I will cook!",
        Person.MAMA to "One minute. A call!",
        Person.GOLU to "Goo goo... WAAAH!",
        Person.BUNTY to "Yo! Where is the plug?",
        Person.PANDIT to "Bless you. Is it 8 yet?",
    )
    val ask = mapOf(
        Person.PAPA to "Who is winning? Tell me!",
        Person.DADI to "Hai, this heat!",
        Person.DIDI to "No Wi-Fi! My form!",
        Person.MAA to "Is this salt or sugar?",
        Person.CHHOTU to "My kulfi is melting!",
        Person.PHUPHA to "Is this how you treat guests?",
        Person.BUA to "Chutney by hand? Never!",
        Person.MAMA to "2 percent! Hurry!",
        Person.GOLU to "WAAAH!",
        Person.BUNTY to "No bass, no wedding!",
        Person.PANDIT to "Can you hear me? Hello?",
    )
    val thanks = mapOf(
        Person.PAPA to "Shabash! What a shot!",
        Person.DADI to "Ahh! Bless you, beta!",
        Person.DIDI to "Wi-Fi! You are the best!",
        Person.MAA to "Now I can see the dal!",
        Person.CHHOTU to "My kulfi is saved!",
        Person.PHUPHA to "Hmm. Not bad.",
        Person.BUA to "Taste this. Taste it!",
        Person.MAMA to "Hello? Yes! Yes!",
        Person.GOLU to "Zzz...",
        Person.BUNTY to "Hands in the air!",
        Person.PANDIT to "Om. One two. Om.",
    )

    /** What someone says before a level, and what someone says after it is won. */
    class Beat(val before: Pair<Person, String>, val after: Pair<Person, String>)

    /** One story for each chapter. The first is about Chhotu’s secret, the second about Mama ji’s phone. */
    val beats = listOf(
        Beat(Person.DADI to "Hai, this heat!", Person.DADI to "Ahh! Bless you, beta!"),
        Beat(Person.DIDI to "My scholarship form closes tonight!", Person.DIDI to "Form sent! Fingers crossed."),
        Beat(Person.MAA to "Dinner for five, in the dark? Watch me.", Person.MAA to "Best dal ever. Ask anyone."),
        Beat(Person.PAPA to "One over. That is all I ask!", Person.PAPA to "SIX! Did you see that?"),
        Beat(Person.CHHOTU to "Nobody touches this kulfi. It’s a secret!", Person.CHHOTU to "Safe! No, I can’t tell you why."),
        Beat(Person.PAPA to "It’s the final! Quick, the toss!", Person.PAPA to "We bat first. My poor heart!"),
        Beat(Person.CHHOTU to "Papa, not now! My secret is melting!", Person.PAPA to "What is that boy hiding?"),
        Beat(Person.DIDI to "They want three more pages. Three!", Person.DIDI to "Done! The result comes tomorrow."),
        Beat(Person.DADI to "Why is everyone whispering today?", Person.DIDI to "I got it! I got the scholarship!"),
        Beat(Person.CHHOTU to "Tonight is the night. Keep my kulfi cold!", Person.DADI to "Kulfi, for my birthday? Oh, Chhotu!"),
        Beat(Person.PHUPHA to "No AC? For a guest?", Person.PHUPHA to "Cool enough. I may stay a week."),
        Beat(Person.BUA to "Step aside. I make the chutney now!", Person.MAA to "My kitchen. My own kitchen!"),
        Beat(Person.BUA to "Golu sleeps at 8:40. Not one sound!", Person.DADI to "Asleep! Everyone, on tiptoe."),
        Beat(Person.MAMA to "My phone! I am waiting for a call!", Person.PAPA to "Who calls him so much?"),
        Beat(Person.PHUPHA to "This room is hot. That room is hot. Hot!", Person.CHHOTU to "He ate two kulfis. TWO!"),
        Beat(Person.BUA to "Mixer first, or nap first? You decide!", Person.MAMA to "She called! I mean... my office called."),
        Beat(Person.CHHOTU to "Phupha ji is looking at my kulfi again!", Person.MAA to "Why does Mama ji smile at his phone?"),
        Beat(Person.PAPA to "Nine people, one inverter. God help us!", Person.DADI to "I love a full house."),
        Beat(Person.DIDI to "I saw a photo on Mama ji’s phone!", Person.MAMA to "Fine! I will tell you all. Tomorrow."),
        Beat(Person.MAMA to "Keep my phone alive. Big news tonight!", Person.MAMA to "I am getting married! Here! Next week!"),
        Beat(Person.BUNTY to "DJ Bunty in the house! Where is the plug?", Person.DADI to "My feet are dancing by themselves!"),
        Beat(Person.PANDIT to "Mantras first. Music after, beta.", Person.BUNTY to "Pandit ji, you have a great voice!"),
        Beat(Person.BUA to "Mehndi night! We need green chutney!", Person.MAMA to "She says her mehndi is very dark!"),
        Beat(Person.MAA to "Fifty laddoos to make, and Golu sleeps!", Person.CHHOTU to "I only counted forty-nine, Maa."),
        Beat(Person.PAPA to "A final, in wedding week? Why, God?", Person.PHUPHA to "I came for a wedding. I stay for cricket."),
        Beat(Person.PANDIT to "I am early. The good time is at eight!", Person.PHUPHA to "Now he sits near MY AC."),
        Beat(Person.BUNTY to "Sound test! Oh. The baby. Again.", Person.BUA to "Golu slept! Bunty, you are family."),
        Beat(Person.MAMA to "The bride is on her way! My phone!", Person.PANDIT to "She is at the gate! Bring flowers!"),
        Beat(Person.CHHOTU to "The cake is in my freezer. I am the guard!", Person.DADI to "That boy guards better than a bank."),
        Beat(Person.PANDIT to "One last cut. The wedding is at 9:10!", Person.DADI to "Married by candlelight. Just like me!"),
    )

    const val SIGN_IN_LATER = "Online saving is coming soon. Your levels are safe on this phone."
    const val TOO_LATE = "This plan can’t keep everyone happy any more. Undo a turn and try again."

    fun noise(room: Room) = "Shh! ${room.title} will wake Golu."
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
