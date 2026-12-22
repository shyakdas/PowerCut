package com.shyakdas.powercut.core

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GameTest {

    private class Memory : KeyValue {
        val map = mutableMapOf<String, String>()
        override fun read(key: String) = map[key]
        override fun write(key: String, value: String) { map[key] = value }
    }

    private class Recorder : Sound {
        val heard = mutableListOf<Any>()
        override fun play(effect: Effect) { heard += effect }
        val felt = mutableListOf<Effect>()
        override fun buzz(effect: Effect) { felt += effect }
        override suspend fun speak(voice: Voice): Boolean { heard += voice; return true }
    }

    private class FakeCloud(var online: Map<Int, Int> = emptyMap(), var reachable: Boolean = true) : Cloud {
        override val canSignIn = true
        var loves = 0
        override suspend fun signIn(): SignIn = if (reachable) SignIn.Done(online) else SignIn.Failed
        override suspend fun load() = online.takeIf { reachable }
        override suspend fun save(best: Map<Int, Int>) { if (reachable) online = best }
        override suspend fun sendLove(): Boolean { if (reachable) loves++; return reachable }
    }

    private class FakeAds(val result: AdResult) : RewardAds {
        override val available = true
        override suspend fun show() = result
    }

    private val disk = Memory()
    private val sound = Recorder()

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    private fun game(cloud: Cloud = OfflineCloud, ads: RewardAds = NoAds) =
        Game(CoroutineScope(UnconfinedTestDispatcher()), ProgressStore(disk), sound, cloud, ads, pause = {})

    /** Plays with the planner's moves until the light is back. */
    private fun Game.playWell() {
        start()
        while (state.value.verdict == null) {
            val evening = state.value.evening
            setRooms(Planner(evening.level).best(evening.history)!!.next!!)
            waitTenMinutes()
        }
    }

    private fun Game.setRooms(rooms: Set<Room>) {
        // Turn things off first, so the load never passes the limit on the way.
        state.value.evening.on.minus(rooms).forEach(::tapRoom)
        rooms.minus(state.value.evening.on).forEach(::tapRoom)
        assertEquals(rooms, state.value.evening.on)
    }

    private fun Game.finishLesson() {
        tapLessonRoom()
        lessonNext()
        lessonNext()
    }

    @Test
    fun aNewPlayerCanFinishTheWholeGame() = runTest {
        val game = game(FakeCloud())
        game.openPlay()
        assertEquals(Screen.STORY, game.state.value.screen)
        game.storyNext()
        assertEquals(5, game.state.value.storyPage)
        game.storyNext()
        assertEquals(Screen.LESSON, game.state.value.screen)
        game.finishLesson()
        assertEquals(Screen.MAP, game.state.value.screen)
        game.open(2)
        for (n in 2..Levels.count) {
            assertEquals(n, game.state.value.level.number)
            assertEquals(Screen.BRIEF, game.state.value.screen)
            game.playWell()
            assertEquals(3, assertIs<Verdict.Won>(game.state.value.verdict).rating)
            game.nextLevel()
            assertEquals(if (n == 3) Sheet.SAVE else if (n == 10) Sheet.SOON else null, game.state.value.sheet, "after level $n")
            if (n == 3) game.closeSheet()
        }
        assertEquals(30, game.state.value.progress.total)
        assertEquals(30, game().state.value.progress.total, "it is still there after a restart")
        assertEquals(Voice.entries.toList(), sound.heard.filterIsInstance<Voice>())
    }

    private fun ready(cloud: Cloud = OfflineCloud, ads: RewardAds = NoAds, best: String = "1:3,2:3"): Game {
        disk.map["best"] = best
        return game(cloud, ads)
    }

    @Test
    fun levelsOpenOneByOne() = runTest {
        val game = ready(best = "1:3")
        game.open(3)
        assertEquals(Screen.HOME, game.state.value.screen)
        game.open(2)
        game.playWell()
        assertTrue(game.state.value.progress.isOpen(3))
        assertFalse(game.state.value.progress.isOpen(4))
    }

    @Test
    fun tooMuchLoadIsRefused() = runTest {
        val game = ready()
        game.open(3) // limit 3: fan 2, Wi-Fi 1, bulb 1
        game.start()
        listOf(Room.FAN, Room.WIFI, Room.BULB).forEach(game::tapRoom)
        assertEquals(setOf(Room.FAN, Room.WIFI), game.state.value.evening.on)
        assertEquals("That needs 4. The inverter can run only 3 at once.", game.state.value.message)
        assertEquals(1, game.state.value.trips)
        assertEquals(Effect.NO, sound.heard.last())
    }

    @Test
    fun losingThenRewindingGoesBackTwentyMinutes() = runTest {
        val game = ready(ads = FakeAds(AdResult.REWARDED))
        game.open(3)
        game.start()
        repeat(4) { game.waitTenMinutes() }
        assertIs<Verdict.Angry>(game.state.value.verdict)
        assertEquals(setOf(1, 2), game.state.value.progress.best.keys)
        game.rewind()
        assertNull(game.state.value.verdict)
        assertEquals(2, game.state.value.evening.turn)
    }

    @Test
    fun closingTheAdEarlyGivesNothing() = runTest {
        val game = ready(ads = FakeAds(AdResult.CLOSED_EARLY))
        game.open(3)
        game.start()
        game.openHint()
        game.showMove()
        assertNull(game.state.value.move)
        game.closeSheet()
        repeat(4) { game.waitTenMinutes() }
        game.rewind()
        assertIs<Verdict.Angry>(game.state.value.verdict)
        assertFalse(game.state.value.busy)
    }

    @Test
    fun theMoveHintIsTheBestMoveAndNeverChargesWhenItIsTooLate() = runTest {
        val game = ready(ads = FakeAds(AdResult.REWARDED))
        game.open(3)
        game.start()
        game.openHint()
        game.showMove()
        assertEquals("Run only Dadi’s fan and Didi’s Wi-Fi. Then wait.", game.state.value.move)
        game.closeSheet()
        game.waitTenMinutes() // Didi needed her Wi-Fi
        val closes = ready(ads = FakeAds(AdResult.CLOSED_EARLY))
        closes.open(3)
        closes.start()
        closes.waitTenMinutes()
        closes.openHint()
        closes.showMove()
        assertEquals(Words.TOO_LATE, closes.state.value.move)
    }

    @Test
    fun theInverterCanDie() = runTest {
        val game = ready(best = (1..9).joinToString(",") { "$it:1" })
        game.open(2) // battery 7
        game.start()
        listOf(Room.FAN, Room.WIFI).forEach(game::tapRoom)
        repeat(3) { game.waitTenMinutes() }
        assertEquals(Verdict.InverterDied(2), game.state.value.verdict)
    }

    @Test
    fun undoRestoresTheTurnBefore() = runTest {
        val game = ready()
        game.open(3)
        game.start()
        game.tapRoom(Room.FAN)
        game.waitTenMinutes()
        game.tapRoom(Room.FAN)
        game.undo()
        assertEquals(Evening(Levels.number(3), on = setOf(Room.FAN)), game.state.value.evening)
        game.undo()
        assertEquals(0, game.state.value.evening.turn)
    }

    @Test
    fun signingInMergesThePhoneAndTheCloud() = runTest {
        val cloud = FakeCloud(online = mapOf(1 to 1, 2 to 3))
        val game = ready(cloud, best = "1:3")
        game.signIn()
        assertEquals(mapOf(1 to 3, 2 to 3), game.state.value.progress.best)
        assertEquals(mapOf(1 to 3, 2 to 3), cloud.online)
        assertTrue(game.state.value.progress.signedIn)
    }

    @Test
    fun aFailedSignInChangesNothing() = runTest {
        val game = game(FakeCloud(reachable = false))
        game.signIn()
        assertTrue(game.state.value.signInFailed)
        assertFalse(game.state.value.progress.signedIn)
        assertFalse(game.state.value.busy)
    }

    @Test
    fun loveIsSentOnceAndRetriedAfterBeingOffline() = runTest {
        val cloud = FakeCloud(reachable = false)
        val game = game(cloud)
        game.sendLove()
        assertFalse(game.state.value.progress.loveDelivered)
        cloud.reachable = true
        val later = game(cloud)
        assertTrue(later.state.value.progress.loveDelivered)
        later.sendLove()
        game(cloud)
        assertEquals(1, cloud.loves)
    }

    @Test
    fun soundAndVibrationAreSeparate() = runTest {
        val game = game()
        game.toggleSound()
        game.openPlay()
        game.storyNext()
        assertEquals(5, game.state.value.storyPage, "the story still plays with captions")
        game.finishStory()
        game.finishLesson()
        assertEquals(emptyList(), sound.heard)
        assertTrue(sound.felt.isNotEmpty())
        game.toggleVibration()
        assertTrue(game().state.value.progress.run { muted && still })
    }

    @Test
    fun damagedSaveDoesNotCrash() {
        disk.map["best"] = "1:3,x,2:,99:3,3:9,4:2"
        assertEquals(mapOf(1 to 3, 4 to 2), ProgressStore(disk).load().best)
    }
}
