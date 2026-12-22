package com.shyakdas.powercut.android

import android.app.Activity
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import com.shyakdas.powercut.core.AdResult
import com.shyakdas.powercut.core.RewardAds
import com.shyakdas.powercut.core.NoAds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/** The player chooses to watch an ad for a move hint or to go back 20 minutes. Nothing loads before that. */
class AdMobRewardAds private constructor(private val activity: Activity) : RewardAds {

    private var started = false

    override val available = true

    override suspend fun show(): AdResult {
        if (!mayRequestAds()) return AdResult.NO_AD
        if (!started) {
            withContext(Dispatchers.IO) { MobileAds.initialize(activity) }
            started = true
        }
        val ad = withTimeoutOrNull(LOAD_TIMEOUT) { load() } ?: return AdResult.NO_AD
        return present(ad)
    }

    /** Shows Google's privacy message where the law asks for one, such as in Europe. */
    private suspend fun mayRequestAds(): Boolean {
        val consent = UserMessagingPlatform.getConsentInformation(activity)
        withTimeoutOrNull(LOAD_TIMEOUT) {
            suspendCancellableCoroutine { waiting ->
                consent.requestConsentInfoUpdate(
                    activity,
                    ConsentRequestParameters.Builder().build(),
                    { if (waiting.isActive) waiting.resume(Unit) },
                    { if (waiting.isActive) waiting.resume(Unit) },
                )
            }
        }
        suspendCancellableCoroutine { waiting ->
            UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { if (waiting.isActive) waiting.resume(Unit) }
        }
        // The test ids have no privacy message set up, so debug builds may always ask for a test ad.
        return consent.canRequestAds() || BuildConfig.DEBUG
    }

    private suspend fun load(): RewardedAd? = suspendCancellableCoroutine { waiting ->
        RewardedAd.load(
            activity,
            BuildConfig.REWARD_AD_UNIT,
            AdRequest.Builder().build(),
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    if (waiting.isActive) waiting.resume(ad)
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    if (waiting.isActive) waiting.resume(null)
                }
            },
        )
    }

    private suspend fun present(ad: RewardedAd): AdResult = suspendCancellableCoroutine { waiting ->
        var earned = false
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                if (waiting.isActive) waiting.resume(if (earned) AdResult.REWARDED else AdResult.CLOSED_EARLY)
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                if (waiting.isActive) waiting.resume(AdResult.NO_AD)
            }
        }
        ad.show(activity) { earned = true }
    }

    companion object {
        private const val LOAD_TIMEOUT = 8_000L
        private const val GOOGLE_TEST_ACCOUNT = "ca-app-pub-3940256099942544"

        /** A release build with test ids would show test ads to real players, so it gives the reward for free instead. */
        fun create(activity: Activity): RewardAds =
            if (!BuildConfig.DEBUG && BuildConfig.REWARD_AD_UNIT.startsWith(GOOGLE_TEST_ACCOUNT)) NoAds else AdMobRewardAds(activity)
    }
}
