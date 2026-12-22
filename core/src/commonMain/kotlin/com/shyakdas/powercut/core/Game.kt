package com.shyakdas.powercut.core

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** LESSON is level 1, played with a voice guide. BRIEF shows who wants what before a level starts.
 * CHAPTER is when new guests arrive. */
enum class Screen { HOME, STORY, LESSON, MAP, CHAPTER, BRIEF, PLAY }

/** Opens on top of a screen and goes back to it. */
enum class Sheet { HINT, PAUSE, SAVE, SOON }

/**
 * The demo, one step at a time. The inverter gives 3, the fan needs 2 and the TV needs 3, so the player
 * learns to tap, to wait, and to switch one thing off before the next.
 */
enum class Lesson(val on: Set<Room>, val tap: Room?, val voice: Voice) {
    FAN_ON(emptySet(), Room.FAN, Voice.LESSON_1),
    WAIT(setOf(Room.FAN), null, Voice.LESSON_2),
    TV_ON(setOf(Room.FAN), Room.TV, Voice.LESSON_3),
    FAN_OFF(setOf(Room.FAN), Room.FAN, Voice.LESSON_4),
    TV_AGAIN(emptySet(), Room.TV, Voice.LESSON_5),
    WAIT_AGAIN(setOf(Room.TV), null, Voice.LESSON_6),
    DONE(setOf(Room.TV, Room.FAN), null, Voice.LESSON_7),
    ;

    companion object {
        const val LIMIT = 3
    }
}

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
    /** -1 is the title, just before the story starts. */
    val storyPage: Int = -1,
    /** Who the player said hello to, in order. */
    val met: List<Person> = emptyList(),
    val lesson: Lesson = Lesson.FAN_ON,
    /** The chapter whose guests are at the door. Its page is in [storyPage]. */
    val chapter: Chapter = Chapter.all.first(),
    /** The exact move, once the player asked for it. */
    val move: String? = null,
    val busy: Boolean = false,
    val signInFailed: Boolean = false,
    /** A short line at the bottom that goes away by itself. */
    val notice: String? = null,
    val canSignIn: Boolean = false,
    val hasAds: Boolean = false,
) {
    val level: Level get() = evening.level
    val isLastLevel: Boolean get() = level.number == Levels.count

    /** The music that fits this moment. */
    val track: Track?
        get() = when {
            progress.musicOff -> null
            screen == Screen.STORY -> if (storyPage < Words.CUT_PAGE) Track.HOME else Track.DARK
            screen == Screen.LESSON -> if (lesson == Lesson.DONE) Track.HOME else Track.DARK
            screen != Screen.PLAY || verdict is Verdict.Won -> Track.HOME
            verdict != null -> Track.DARK
            else -> Track.PLAY
        }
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
    private var notice: Job? = null
    private val inFront = MutableStateFlow(true)

    init {
        if (now.progress.signedIn) scope.launch { cloud.load()?.let { mergeFromCloud(it) } }
        if (now.progress.loveSent && !now.progress.loveDelivered) deliverLove()
        scope.launch {
            combine(_state, inFront) { state, front -> if (front) state.track else null }.distinctUntilChanged().collect(sound::music)
        }
        // The very first launch begins with the story, not with a menu.
        if (now.progress.best.isEmpty() && !now.progress.storySeen) openStory()
    }

    // Getting around

    fun openPlay() {
        if (now.progress.best.isEmpty()) openLesson() else openMap()
    }

    fun openStory() {
        halt()
        _state.update { it.fresh(it.level.number).copy(screen = Screen.STORY, sheet = null, storyPage = -1, met = emptyList()) }
        tellFrom(-1)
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
        inFront.value = false
    }

    /** The app is back on the screen. */
    fun resume() {
        inFront.value = true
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
        remember { it.copy(storySeen = true) }
        if (now.progress.best.isEmpty()) openLesson() else openHome()
    }

    /** Someone in the family was tapped in the story. After the last one, the light goes out. */
    fun meet(person: Person) {
        val story = now.screen == Screen.STORY && now.storyPage == Words.MEET_PAGE
        val door = now.screen == Screen.CHAPTER && now.storyPage == Chapter.MEET_PAGE
        if (!story && !door) return
        play(Effect.ON)
        val everyone = if (story) Person.family.size else now.chapter.guests.size
        val before = now.met.size
        _state.update { it.copy(met = it.met - person + person) }
        if (before == everyone || now.met.size < everyone) return
        if (story) tellFrom(Words.CUT_PAGE, after = HELLO_TIME) else tellChapter(Chapter.MEET_PAGE + 1, after = HELLO_TIME)
    }

    /** A room was tapped on the home screen, just for fun. */
    fun cheer() = play(Effect.ON)

    private fun tellFrom(first: Int, after: Long = 0) {
        voice?.cancel()
        if (after == 0L) _state.update { it.copy(storyPage = first) }
        voice = scope.launch {
            pause(after)
            for (page in first..Words.story.lastIndex) {
                _state.update { it.copy(storyPage = page) }
                if (page < 0) {
                    pause(TITLE_TIME)
                    continue
                }
                if (page == Words.CUT_PAGE) play(Effect.CUT)
                val spoken = !now.progress.muted && sound.speak(Voice.entries[page])
                if (page == Words.MEET_PAGE) return@launch
                // With no voice, leave enough time to read the line.
                pause(if (spoken) 700 else 1500 + Words.story[page].length * 45L)
            }
        }
    }

    fun openLesson() {
        halt()
        _state.update { it.fresh(1).copy(screen = Screen.LESSON, sheet = null, lesson = Lesson.FAN_ON) }
        sayLesson()
    }

    fun tapLessonRoom(room: Room) {
        val step = now.lesson
        val next = when {
            step == Lesson.DONE -> return
            room == Room.FAN -> when (step) {
                Lesson.FAN_ON -> Lesson.WAIT
                Lesson.WAIT -> Lesson.FAN_ON
                Lesson.TV_ON, Lesson.FAN_OFF -> Lesson.TV_AGAIN
                else -> step
            }
            room == Room.TV -> when (step) {
                Lesson.TV_ON -> Lesson.FAN_OFF
                Lesson.TV_AGAIN -> Lesson.WAIT_AGAIN
                Lesson.WAIT_AGAIN -> Lesson.TV_AGAIN
                else -> step
            }
            else -> return
        }
        when {
            // The first try with the TV is meant to fail: that is how the limit is learned.
            next == step || next == Lesson.FAN_OFF -> {
                play(Effect.NO)
                _state.update { it.copy(trips = it.trips + 1) }
            }
            room in next.on -> play(Effect.ON)
            else -> play(Effect.OFF)
        }
        lessonStep(next)
    }

    fun lessonNext() = when (now.lesson) {
        Lesson.WAIT -> {
            play(Effect.TICK)
            lessonStep(Lesson.TV_ON)
        }
        Lesson.WAIT_AGAIN -> {
            play(Effect.LIGHT)
            win(1, 3)
            lessonStep(Lesson.DONE)
        }
        Lesson.DONE -> finishLesson()
        else -> play(Effect.NO)
    }

    private fun lessonStep(step: Lesson) {
        _state.update { it.copy(lesson = step) }
        sayLesson()
    }

    /** After the demo comes the offer to save online, and then the menu with the Play button. */
    fun finishLesson() {
        val firstTime = now.progress.total <= 3 && now.canSignIn && !now.progress.signedIn
        openHome()
        if (firstTime) openSave()
    }

    fun sayLesson() = say(now.lesson.voice)

    // New guests

    private fun openChapter(chapter: Chapter) {
        halt()
        _state.update { it.copy(screen = Screen.CHAPTER, sheet = null, chapter = chapter, met = emptyList()) }
        tellChapter(0)
    }

    fun chapterNext() {
        if (now.storyPage >= now.chapter.pages.lastIndex) finishChapter() else tellChapter(now.storyPage + 1)
    }

    fun finishChapter() {
        val chapter = now.chapter
        remember { it.copy(chapterSeen = maxOf(it.chapterSeen, chapter.number)) }
        open(chapter.levels.first)
    }

    private fun tellChapter(first: Int, after: Long = 0) {
        voice?.cancel()
        if (after == 0L) _state.update { it.copy(storyPage = first) }
        voice = scope.launch {
            pause(after)
            for (page in first..now.chapter.pages.lastIndex) {
                _state.update { it.copy(storyPage = page) }
                val spoken = !now.progress.muted && sound.speak(now.chapter.voices[page])
                if (page == Chapter.MEET_PAGE) return@launch
                pause(if (spoken) 700 else 1500 + now.chapter.pages[page].length * 45L)
            }
        }
    }

    // Playing

    /** Shows who wants what. Level 1 is always the lesson. */
    fun open(number: Int) {
        if (!now.progress.isOpen(number)) return
        if (number == 1) {
            openLesson()
            return
        }
        val chapter = Chapter.of(number)
        if (chapter.number > now.progress.chapterSeen && number !in now.progress.best) {
            openChapter(chapter)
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
        val napping = evening.level.needs.values.any { it is Need.Nap && evening.turn in it.turns }
        val loud = next.on.firstOrNull(Room::noisy)
        if (napping && loud != null) say(Words.noise(loud), warning = true) else say(Words.using(next.load))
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
        open(now.level.number + 1)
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
            if (result is SignIn.NotConnected) {
                closeSheet()
                notify(Words.SIGN_IN_LATER)
            }
        }
    }

    private fun notify(words: String) {
        notice?.cancel()
        _state.update { it.copy(notice = words) }
        notice = scope.launch {
            pause(NOTICE_TIME)
            _state.update { it.copy(notice = null) }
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

    fun toggleMusic() = remember { it.copy(musicOff = !it.musicOff) }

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

    private companion object {
        const val TITLE_TIME = 2600L
        const val HELLO_TIME = 1600L
        const val NOTICE_TIME = 4500L
    }
}
