package com.shyakdas.powercut.android

import android.annotation.SuppressLint
import android.app.Activity
import android.util.Log
import com.google.android.gms.games.PlayGames
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.AuthCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.PlayGamesAuthProvider
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.shyakdas.powercut.core.Cloud
import com.shyakdas.powercut.core.OfflineCloud
import com.shyakdas.powercut.core.SignIn
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Shows the sign-in button in debug builds before Firebase is set up. A tap only moves on, and saves nothing online.
 * Release builds use [OfflineCloud], so real players never see a button that does nothing.
 */
private object SoonCloud : Cloud by OfflineCloud {
    override val canSignIn = true
    override suspend fun signIn(): SignIn = SignIn.NotConnected
}

/**
 * players/{uid} holds the best rating of each level. loves/{uid} is one heart per player.
 * The rules for both are in firebase/firestore.rules.
 */
class FirebaseCloud private constructor(
    private val activity: Activity,
    /** The "Web client" id that Firebase makes. Play Games needs it to sign in to Firebase. */
    private val webClientId: String?,
) : Cloud {

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    override val canSignIn: Boolean = BuildConfig.HAS_PLAY_GAMES && webClientId != null

    override suspend fun signIn(): SignIn {
        val signedIn = attempt("sign in", SIGN_IN_TIMEOUT) {
            val games = PlayGames.getGamesSignInClient(activity)
            val player = games.isAuthenticated().await().isAuthenticated || games.signIn().await().isAuthenticated
            if (!player) return@attempt false
            // Each code from Play Games works only once, so ask for a new one every time.
            suspend fun credential(): AuthCredential =
                PlayGamesAuthProvider.getCredential(games.requestServerSideAccess(webClientId!!, false).await())

            val guest = auth.currentUser
            when {
                guest == null -> auth.signInWithCredential(credential()).await()
                guest.isAnonymous -> try {
                    guest.linkWithCredential(credential()).await()
                } catch (_: FirebaseAuthUserCollisionException) {
                    // This player already saved from another phone. Switch to that account.
                    auth.signInWithCredential(credential()).await()
                }
            }
            true
        }
        return when (signedIn) {
            null -> SignIn.Failed
            false -> SignIn.Cancelled
            true -> load()?.let { SignIn.Done(it) } ?: SignIn.Failed
        }
    }

    override suspend fun load(): Map<Int, Int>? {
        val player = player() ?: return null
        return attempt("load") { db.document("players/${player.uid}").get().await().best() }
    }

    /** Reads and writes together, so an old phone can never lower a rating. */
    override suspend fun save(best: Map<Int, Int>) {
        val player = player() ?: return
        attempt("save") {
            val doc = db.document("players/${player.uid}")
            db.runTransaction { change ->
                val online = change.get(doc).best()
                val merged = (online.keys + best.keys).associate { "$it" to maxOf(online[it] ?: 0, best[it] ?: 0) }
                change.set(doc, mapOf("best" to merged, "updatedAt" to FieldValue.serverTimestamp()), SetOptions.merge())
                null
            }.await()
            true
        }
    }

    override suspend fun sendLove(): Boolean = attempt("send love") {
        val user = auth.currentUser ?: auth.signInAnonymously().await().user ?: return@attempt false
        val doc = db.document("loves/${user.uid}")
        if (!doc.get().await().exists()) doc.set(mapOf("sentAt" to FieldValue.serverTimestamp())).await()
        true
    } ?: false

    private fun player(): FirebaseUser? = auth.currentUser?.takeIf { !it.isAnonymous }

    private fun DocumentSnapshot.best(): Map<Int, Int> =
        (get("best") as? Map<*, *>).orEmpty().entries.mapNotNull { (level, rating) ->
            val number = (level as? String)?.toIntOrNull() ?: return@mapNotNull null
            val stars = (rating as? Number)?.toInt() ?: return@mapNotNull null
            (number to stars).takeIf { stars in 1..3 }
        }.toMap()

    /** Null when it failed or took too long. Being offline is normal, so it is only a log line. */
    private suspend fun <T : Any> attempt(what: String, timeout: Long = TIMEOUT, block: suspend () -> T): T? = try {
        withTimeoutOrNull(timeout) { block() }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w("PowerCut", "Could not $what", e)
        null
    }

    companion object {
        private const val TIMEOUT = 10_000L
        /** Longer, because the player may have to pick an account. */
        private const val SIGN_IN_TIMEOUT = 120_000L

        /** Without google-services.json there is no Firebase, and the game stays offline. */
        fun create(activity: Activity): Cloud {
            if (FirebaseApp.getApps(activity).isEmpty()) return if (BuildConfig.DEBUG) SoonCloud else OfflineCloud
            return FirebaseCloud(activity, webClientId(activity))
        }

        /** This text only exists after google-services.json is added, so it cannot be used as R.string. */
        @SuppressLint("DiscouragedApi")
        private fun webClientId(activity: Activity): String? {
            val id = activity.resources.getIdentifier("default_web_client_id", "string", activity.packageName)
            return if (id == 0) null else activity.getString(id)
        }
    }
}
