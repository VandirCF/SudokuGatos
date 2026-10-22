package com.kaajjo.libresudoku.ads

import android.app.Activity
import android.content.Context
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.kaajjo.libresudoku.config.GameConfig
import javax.inject.Inject
import javax.inject.Singleton

/** Implementação com o Google Mobile Ads SDK. Usa apenas IDs de teste (GameConfig). */
@Singleton
class AdMobProvider @Inject constructor() : AdProvider {
    private var interstitial: InterstitialAd? = null
    private var rewarded: RewardedAd? = null

    override fun initialize(context: Context, onDone: () -> Unit) {
        MobileAds.initialize(context) { onDone() }
    }

    override val interstitialReady: Boolean get() = interstitial != null

    override fun loadInterstitial(context: Context, onLoaded: () -> Unit, onFailed: (String) -> Unit) {
        InterstitialAd.load(
            context, GameConfig.ADMOB_TEST_INTERSTITIAL_ID, AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    interstitial = ad
                    onLoaded()
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    interstitial = null
                    onFailed(error.message)
                }
            }
        )
    }

    override fun showInterstitial(activity: Activity, onClosed: (shown: Boolean) -> Unit) {
        val ad = interstitial
        if (ad == null) {
            onClosed(false)
            return
        }
        interstitial = null
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() = onClosed(true)
            override fun onAdFailedToShowFullScreenContent(error: AdError) = onClosed(false)
        }
        ad.show(activity)
    }

    override val rewardedReady: Boolean get() = rewarded != null

    override fun loadRewarded(context: Context, onLoaded: () -> Unit, onFailed: (String) -> Unit) {
        RewardedAd.load(
            context, GameConfig.ADMOB_TEST_REWARDED_ID, AdRequest.Builder().build(),
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    rewarded = ad
                    onLoaded()
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    rewarded = null
                    onFailed(error.message)
                }
            }
        )
    }

    override fun showRewarded(activity: Activity, onEarned: () -> Unit, onClosed: (shown: Boolean) -> Unit) {
        val ad = rewarded
        if (ad == null) {
            onClosed(false)
            return
        }
        rewarded = null
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() = onClosed(true)
            override fun onAdFailedToShowFullScreenContent(error: AdError) = onClosed(false)
        }
        ad.show(activity) { onEarned() }
    }
}
