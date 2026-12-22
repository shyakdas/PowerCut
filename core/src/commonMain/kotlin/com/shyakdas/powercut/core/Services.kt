package com.shyakdas.powercut.core

enum class Effect { ON, OFF, NO, TICK, UPSET, CUT, LIGHT }

enum class Voice {
    STORY_1, STORY_2, STORY_3, STORY_4, STORY_5,
    LESSON_1, LESSON_2, LESSON_3, LESSON_4, LESSON_5, LESSON_6, LESSON_7,
    RELATIVES_1, RELATIVES_2, RELATIVES_3, WEDDING_1, WEDDING_2, WEDDING_3,
}

/** Loops behind the game. HOME is a warm evening, PLAY keeps you moving, DARK is only the crickets. */
enum class Track { HOME, PLAY, DARK }

interface Sound {
    fun play(effect: Effect)

    /** The small vibration that goes with an effect. */
    fun buzz(effect: Effect)

    /** Returns when the line has finished. False if it could not be played. Cancel to stop it early. */
    suspend fun speak(voice: Voice): Boolean

    /** Loops [track] until the next call. Null stops the music. */
    fun music(track: Track?)
}

sealed interface SignIn {
    /** [best] is what the player already had saved online. */
    data class Done(val best: Map<Int, Int>) : SignIn
    data object Cancelled : SignIn
    data object Failed : SignIn

    /** This build has no Firebase or Play Games setup yet. */
    data object NotConnected : SignIn
}

/** Online saving. The game never waits for it: everything also works with no internet. */
interface Cloud {
    /** False hides every sign-in button: on iOS for now, and in a release build with no Firebase setup. */
    val canSignIn: Boolean
    suspend fun signIn(): SignIn
    suspend fun load(): Map<Int, Int>?
    suspend fun save(best: Map<Int, Int>)
    suspend fun sendLove(): Boolean
}

object OfflineCloud : Cloud {
    override val canSignIn = false
    override suspend fun signIn(): SignIn = SignIn.Failed
    override suspend fun load(): Map<Int, Int>? = null
    override suspend fun save(best: Map<Int, Int>) = Unit
    override suspend fun sendLove() = false
}

enum class AdResult { REWARDED, CLOSED_EARLY, NO_AD }

interface RewardAds {
    val available: Boolean
    suspend fun show(): AdResult
}

object NoAds : RewardAds {
    override val available = false
    override suspend fun show() = AdResult.NO_AD
}
