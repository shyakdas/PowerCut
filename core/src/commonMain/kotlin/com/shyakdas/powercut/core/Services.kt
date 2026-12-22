package com.shyakdas.powercut.core

enum class Effect { ON, OFF, NO, TICK, UPSET, CUT, LIGHT }

enum class Voice { STORY_1, STORY_2, STORY_3, STORY_4, STORY_5, STORY_6, LESSON_1, LESSON_2, LESSON_3 }

interface Sound {
    fun play(effect: Effect)

    /** The small vibration that goes with an effect. */
    fun buzz(effect: Effect)

    /** Returns when the line has finished. False if it could not be played. Cancel to stop it early. */
    suspend fun speak(voice: Voice): Boolean
}

sealed interface SignIn {
    /** [best] is what the player already had saved online. */
    data class Done(val best: Map<Int, Int>) : SignIn
    data object Cancelled : SignIn
    data object Failed : SignIn
}

/** Online saving. The game never waits for it: everything also works with no internet. */
interface Cloud {
    /** False when the app has no Firebase setup, or on iOS for now. Hides every sign-in button. */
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
