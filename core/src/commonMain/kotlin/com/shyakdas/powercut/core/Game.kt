package com.shyakdas.powercut.core

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** LESSON is level 1, played with a voice guide. BRIEF shows who wants what before a level starts. */
enum class Screen { HOME, STORY, LESSON, MAP, BRIEF, PLAY }

/** Opens on top of a screen and goes back to it. */
enum class Sheet { HINT, PAUSE, SAVE, SOON }

enum class Lesson { TAP_ROOM, WAIT, DONE }

data class GameState(
    val progress: Progress = Progress(),
    val screen: Screen = Screen.HOME,
    val sheet: Sheet? = null,
    val evening: Evening = Evening(Levels.number(1)),
    val message: String = "",
    val warning: Boolean = false,
    /** Goes up each time the inverter refuses, so the meter can shake again. */
    val trips: Int = 0,
    /** The last 10 minutes are passing, just before the result. */
    val ending: Boolean = false,
    val verdict: Verdict? = null,
    /** -1 is the page before the story starts. */
    val storyPage: Int = -1,
    val lesson: Lesson = Lesson.TAP_ROOM,
    /** The exact move, once the player asked for it. */
    val move: String? = null,
    val busy: Boolean = false,
    val signInFailed: Boolean = false,
    val canSignIn: Boolean = false,
    val hasAds: Boolean = false,
) {
    val level: Level get() = evening.level
    val isLastLevel: Boolean get() = level.number == Levels.count
}

/** The whole game without any drawing. Call it from the main thread. */
class Game(
    private val scope: CoroutineScope,
    private val store: ProgressStore,
    private val sound: Sound,
    private val cloud: Cloud = OfflineCloud,
    private val ads: RewardAds = NoAds,
    private val pause: suspend (Long) -> Unit = { delay(it) },
) {
    private val _state = MutableStateFlow(
        GameState(progress = store.load(), canSignIn = cloud.canSignIn, hasAds = ads.available),
    )
    val state: StateFlow<GameState> = _state.asStateFlow()
    private val now: GameState get() = _state.value

    private var ending: Job? = null
    private var voice: Job? = null

    init {
        if (now.progress.signedIn) scope.launch { cloud.load()?.let { mergeFromCloud(it) } }
        if (now.progress.loveSent && !now.progress.loveDelivered) deliverLove()
    }

    // Getting around

    fun openPlay() {
        if (now.progress.best.isEmpty()) openStory() else openMap()
    }

    fun openStory() {
        halt()
        _state.update { it.fresh(it.level.number).copy(screen = Screen.STORY, sheet = null, storyPage = -1) }
    }

    fun openMap() = leaveTo(Screen.MAP)

    fun openHome() = leaveTo(Screen.HOME)

    fun openPause() = _state.update { it.copy(sheet = Sheet.PAUSE) }

    fun openSave() = _state.update { it.copy(sheet = Sheet.SAVE, signInFailed = false) }

    fun openSoon() = _state.update { it.copy(sheet = Sheet.SOON) }

    fun closeSheet() = _state.update { it.copy(sheet = null) }

    fun back() {
        when {
            now.busy -> Unit
            now.sheet != null -> closeSheet()
            now.screen == Screen.HOME || now.screen == Screen.MAP || now.screen == Screen.STORY -> openHome()
            now.screen == Screen.PLAY && now.verdict == null -> openPause()
            else -> openMap()
        }
    }

    /** The app went to the background. */
    fun quiet() {
        voice?.cancel()
    }

    private fun leaveTo(screen: Screen) {
        halt()
        _state.update { it.fresh(it.level.number).copy(screen = screen, sheet = null) }
    }

    private fun halt() {
        ending?.cancel()
        voice?.cancel()
    }

    // Story and lesson

    fun storyNext() {
        if (now.storyPage >= Words.story.lastIndex) finishStory() else tellFrom(now.storyPage + 1)
    }

    fun finishStory() {
        if (now.progress.best.isEmpty()) openLesson() else openMap()
    }

    private fun tellFrom(first: Int) {
        voice?.cancel()
        _state.update { it.copy(storyPage = first) }
        voice = scope.launch {
            for (page in first..Words.story.lastIndex) {
                _state.update { it.copy(storyPage = page) }
                if (page == 1) play(Effect.CUT)
                if (page == Words.story.lastIndex) play(Effect.LIGHT)
                val spoken = !now.progress.muted && sound.speak(Voice.entries[page])
                // With no voice, leave enough time to read the line.
                pause(if (spoken) 700 else 1500 + Words.story[page].length * 45L)
            }
        }
    }

    private fun openLesson() {
        halt()
        _state.update { it.fresh(1).copy(screen = Screen.LESSON, sheet = null, lesson = Lesson.TAP_ROOM) }
        sayLesson()
    }

    fun tapLessonRoom() {
        if (now.lesson == Lesson.DONE) return
        val on = now.lesson == Lesson.TAP_ROOM
        _state.update { it.copy(lesson = if (on) Lesson.WAIT else Lesson.TAP_ROOM) }
        play(if (on) Effect.ON else Effect.OFF)
        sayLesson()
    }

    fun lessonNext() {
        when (now.lesson) {
            Lesson.TAP_ROOM -> play(Effect.NO)
            Lesson.WAIT -> {
                _state.update { it.copy(lesson = Lesson.DONE) }
                play(Effect.LIGHT)
                win(1, 3)
                sayLesson()
            }
            Lesson.DONE -> openMap()
        }
    }

    fun sayLesson() = say(
        when (now.lesson) {
            Lesson.TAP_ROOM -> Voice.LESSON_1
            Lesson.WAIT -> Voice.LESSON_2
            Lesson.DONE -> Voice.LESSON_3
        },
    )

    // Playing

    /** Shows who wants what. Level 1 is always the lesson. */
    fun open(number: Int) {
        if (!now.progress.isOpen(number)) return
        if (number == 1) {
            openLesson()
            return
        }
        halt()
        _state.update { it.fresh(number).copy(screen = Screen.BRIEF, sheet = null) }
    }

    fun start() {
        play(Effect.CUT)
        _state.update { it.copy(screen = Screen.PLAY) }
    }

    fun tapRoom(room: Room) {
        if (now.ending || now.verdict != null) return
        val evening = now.evening
        val next = evening.toggle(room)
        if (next == null) {
            play(Effect.NO)
            say(Words.tooMuch(evening.load + room.cost, evening.level.limit), warning = true)
            _state.update { it.copy(trips = it.trips + 1) }
            return
        }
        play(if (room in next.on) Effect.ON else Effect.OFF)
        _state.update { it.copy(evening = next) }
        say(Words.using(next.load))
    }

    fun waitTenMinutes() {
        if (now.ending || now.verdict != null) return
        val before = now.evening
        val after = before.wait()
        if (after == null) {
            play(Effect.CUT)
            _state.update { it.copy(verdict = Verdict.InverterDied(before.turn)) }
            return
        }
        val level = after.level
        val newlyUpset = Rules.upset(level, after.history) - Rules.upset(level, before.history).toSet()
        play(if (newlyUpset.isEmpty()) Effect.TICK else Effect.UPSET)
        _state.update { it.copy(evening = after) }
        when {
            newlyUpset.isNotEmpty() -> say(Words.upset(newlyUpset.first()), warning = true)
            !after.isLightBack -> say(Words.itIs(after.turn))
        }
        if (after.isLightBack) end(after)
    }

    /** Lets the last battery slide be seen before the light comes back. */
    private fun end(evening: Evening) {
        _state.update { it.copy(ending = true) }
        ending = scope.launch {
            pause(650)
            val verdict = Rules.verdict(evening.level, evening.history)
            if (verdict is Verdict.Won) {
                play(Effect.LIGHT)
                win(evening.level.number, verdict.rating)
            } else {
                play(Effect.UPSET)
            }
            _state.update { it.copy(ending = false, verdict = verdict) }
        }
    }

    fun undo() {
        if (now.ending || now.evening.turn == 0) return
        play(Effect.OFF)
        goBack(1)
    }

    /** After a loss: watch an ad to go back 20 minutes. Free when there is no ad to show. */
    fun rewind() = withAd { goBack(2) }

    private fun goBack(turns: Int) {
        val evening = now.evening.rewind(turns)
        _state.update { it.copy(evening = evening, verdict = null) }
        say(Words.backTo(evening.turn))
    }

    fun playAgain() {
        halt()
        _state.update { it.fresh(it.level.number) }
    }

    fun nextLevel() {
        if (now.isLastLevel) {
            openMap()
            openSoon()
            return
        }
        val askToSave = now.level.number >= ASK_AFTER_LEVEL && now.canSignIn && !now.progress.signedIn && !now.progress.askedToSave
        open(now.level.number + 1)
        if (askToSave) {
            remember { it.copy(askedToSave = true) }
            openSave()
        }
    }

    private fun win(level: Int, rating: Int) {
        remember { it.won(level, rating) }
        if (now.progress.signedIn) scope.launch { cloud.save(now.progress.best) }
    }

    // Hint

    fun openHint() {
        if (now.ending) return
        _state.update { it.copy(sheet = Sheet.HINT, move = null) }
    }

    fun showMove() {
        val evening = now.evening
        val plan = Planner(evening.level).best(evening.history)
        // Nobody should watch an ad to hear that it is too late.
        if (plan == null || plan.cost > evening.batteryLeft) {
            _state.update { it.copy(move = Words.TOO_LATE) }
        } else {
            withAd { _state.update { it.copy(move = Words.move(plan.next.orEmpty())) } }
        }
    }

    /** If there is no ad to show, the reward is free. Never punish the player for our problem. */
    private fun withAd(reward: () -> Unit) {
        if (now.busy) return
        _state.update { it.copy(busy = true) }
        voice?.cancel()
        scope.launch {
            val result = if (now.hasAds) ads.show() else AdResult.NO_AD
            _state.update { it.copy(busy = false) }
            if (result != AdResult.CLOSED_EARLY) reward()
        }
    }

    // Saving online and love

    fun signIn() {
        if (now.busy) return
        _state.update { it.copy(busy = true, signInFailed = false) }
        scope.launch {
            val result = cloud.signIn()
            if (result is SignIn.Done) {
                remember { it.withBest(result.best).copy(signedIn = true) }
                cloud.save(now.progress.best)
            }
            _state.update { it.copy(busy = false, signInFailed = result is SignIn.Failed) }
        }
    }

    fun sendLove() {
        if (now.progress.loveSent) return
        remember { it.copy(loveSent = true) }
        deliverLove()
    }

    private fun deliverLove() {
        scope.launch { if (cloud.sendLove()) remember { it.copy(loveDelivered = true) } }
    }

    private suspend fun mergeFromCloud(best: Map<Int, Int>) {
        remember { it.withBest(best) }
        if (now.progress.best != best) cloud.save(now.progress.best)
    }

    private fun remember(change: (Progress) -> Progress) {
        _state.update { it.copy(progress = change(it.progress)) }
        store.save(now.progress)
    }

    // Sound

    fun toggleSound() {
        remember { it.copy(muted = !it.muted) }
        when {
            now.screen == Screen.STORY && now.storyPage >= 0 && now.sheet == null -> tellFrom(now.storyPage)
            now.progress.muted -> voice?.cancel()
        }
    }

    fun toggleVibration() {
        remember { it.copy(still = !it.still) }
        if (!now.progress.still) sound.buzz(Effect.ON)
    }

    private fun play(effect: Effect) {
        if (!now.progress.muted) sound.play(effect)
        if (!now.progress.still) sound.buzz(effect)
    }

    private fun say(line: Voice) {
        voice?.cancel()
        if (!now.progress.muted) voice = scope.launch { sound.speak(line) }
    }

    private fun say(message: String, warning: Boolean = false) =
        _state.update { it.copy(message = message, warning = warning) }

    private fun GameState.fresh(number: Int): GameState {
        val level = Levels.number(number)
        return copy(
            evening = Evening(level), message = level.tip, warning = false, trips = 0,
            ending = false, verdict = null, move = null,
        )
    }

    companion object {
        const val ASK_AFTER_LEVEL = 3
    }
}
