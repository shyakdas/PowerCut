package com.shyakdas.powercut.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RulesTest {

    private fun level(vararg needs: Pair<Room, Need>, turns: Int = 4, limit: Int = 6, battery: Int = 20, best: Int = 5) =
        Level("t", 1, "t", "", "", turns, limit, battery, best, linkedMapOf(*needs))

    private val fan = setOf(Room.FAN)
    private val off = emptySet<Room>()

    @Test
    fun aWindowNeedsEveryTurn() {
        val l = level(Room.TV to Need.Window(1..2))
        val tv = setOf(Room.TV)
        assertFalse(Rules.isUpset(l, Room.TV, listOf(off, tv)))
        assertFalse(Rules.isDone(l, Room.TV, listOf(off, tv)))
        assertTrue(Rules.isDone(l, Room.TV, listOf(off, tv, tv)))
        assertTrue(Rules.isUpset(l, Room.TV, listOf(off, off)))
    }

    @Test
    fun dadiManagesOneTurnButNotTwo() {
        val l = level(Room.FAN to Need.NeverOffTwice)
        assertFalse(Rules.isUpset(l, Room.FAN, listOf(off, fan, off)))
        assertTrue(Rules.isUpset(l, Room.FAN, listOf(off, off)))
    }

    @Test
    fun kulfiMeltsAsSoonAsThereAreTooFewTurnsLeft() {
        val l = level(Room.FRIDGE to Need.AnyTurns(2))
        assertFalse(Rules.isUpset(l, Room.FRIDGE, listOf(off, off)))
        assertTrue(Rules.isUpset(l, Room.FRIDGE, listOf(off, off, off)))
    }

    @Test
    fun aRowHasNoBreaks() {
        val l = level(Room.AC to Need.InARow(2))
        val ac = setOf(Room.AC)
        assertFalse(Rules.isDone(l, Room.AC, listOf(ac, off, ac)))
        assertFalse(Rules.isUpset(l, Room.AC, listOf(ac, off, ac)), "the last turn can still make two")
        assertTrue(Rules.isUpset(l, Room.AC, listOf(ac, off, off)), "one turn is not enough for two")
        assertTrue(Rules.isDone(l, Room.AC, listOf(ac, ac, off)))
        assertFalse(Rules.isUpset(l, Room.AC, listOf(ac, ac, off, off)))
    }

    @Test
    fun noiseWakesGoluOnlyDuringHisNap() {
        val l = level(Room.CRADLE to Need.Nap(1..2), Room.MIXER to Need.AnyTurns(1))
        val cradle = setOf(Room.CRADLE)
        val mixer = setOf(Room.MIXER)
        assertFalse(Rules.isUpset(l, Room.CRADLE, listOf(mixer, cradle, cradle, mixer)))
        assertTrue(Rules.isUpset(l, Room.CRADLE, listOf(off, cradle + mixer)))
        assertTrue(Rules.isUpset(l, Room.CRADLE, listOf(off, off)))
    }

    @Test
    fun guestsNeverForgive() {
        val l = level(Room.FAN to Need.NeverOffTwice, Room.PHONE to Need.Window(0..0), Room.WIFI to Need.Window(0..0), turns = 1)
        assertEquals(Verdict.Angry(listOf(Room.PHONE)), Rules.verdict(l, listOf(setOf(Room.WIFI))))
        assertEquals(Room.WIFI, (Rules.verdict(l, listOf(setOf(Room.PHONE))) as Verdict.Won).upset)
    }

    @Test
    fun theClockGoesPastNine() = assertEquals(listOf("8:00", "8:50", "9:00", "9:20"), listOf(0, 5, 6, 8).map(::clock))

    @Test
    fun needsReadLikeTheDesign() {
        val l = level(Room.TV to Need.Window(3..5), Room.FAN to Need.NeverOffTwice, Room.FRIDGE to Need.AnyTurns(2), turns = 6)
        assertEquals(
            listOf("Match, 8:30 to 9:00", "Not off twice in a row", "On for any 2 turns"),
            l.rooms.map { Rules.needText(l, it) },
        )
    }

    @Test
    fun theInverterHasALimitAndABattery() {
        val l = level(Room.TV to Need.Window(0..0), Room.FRIDGE to Need.AnyTurns(1), limit = 6, battery = 5)
        val tv = Evening(l).toggle(Room.TV)!!
        assertNull(tv.toggle(Room.FRIDGE), "3 + 4 is more than 6")
        val later = tv.wait()!!
        assertEquals(2, later.batteryLeft)
        assertNull(later.wait(), "the TV needs 3 and only 2 is left")
    }

    @Test
    fun rewindPutsTheSwitchesBack() {
        val l = level(Room.FAN to Need.NeverOffTwice)
        val evening = Evening(l, on = fan).wait()!!.copy(on = off).wait()!!
        assertEquals(Evening(l, on = fan), evening.rewind(2))
        assertEquals(off, evening.rewind(1).on)
        assertEquals(Evening(l, on = fan), evening.rewind(5))
    }

    @Test
    fun ratings() {
        val three = arrayOf(Room.FAN to Need.NeverOffTwice, Room.WIFI to Need.Window(0..0), Room.BULB to Need.Window(0..0))
        val l = level(*three, turns = 2, best = 4)
        val all = setOf(Room.FAN, Room.WIFI, Room.BULB)
        assertEquals(Verdict.Won(3, 16, null), Rules.verdict(l, listOf(all, off)))
        assertEquals(Verdict.Won(2, 14, null), Rules.verdict(l, listOf(all, fan)))
        assertEquals(Verdict.Won(1, 17, Room.BULB), Rules.verdict(l, listOf(all - Room.BULB, off)))
        assertEquals(Verdict.Angry(listOf(Room.WIFI, Room.BULB)), Rules.verdict(l, listOf(fan, off)))
        val two = level(Room.FAN to Need.NeverOffTwice, Room.WIFI to Need.Window(0..0), turns = 2)
        assertEquals(Verdict.Angry(listOf(Room.WIFI)), Rules.verdict(two, listOf(fan, off)), "small homes forgive nobody")
    }
}
