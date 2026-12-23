package com.vandircavalheiro.sudokugatos.ads

import android.app.Activity
import android.content.Context
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.RequestConfiguration
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.vandircavalheiro.sudokugatos.BuildConfig
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Implementação com o Google Mobile Ads SDK. Os IDs vêm do `BuildConfig`: no debug são sempre os de teste;
 * no release são os reais informados no build (ver build.gradle.kts e CHECKLIST_PUBLICACAO.md).
 */
@Singleton
class AdMobProvider @Inject constructor() : AdProvider {
    private var interstitial: InterstitialAd? = null
    private var rewarded: RewardedAd? = null

    override fun configureAudience(childDirected: Boolean) {
        val config = MobileAds.getRequestConfiguration().toBuilder()
            // classificação livre para todos: o jogo pode atrair crianças (público misto)
            .setMaxAdContentRating(RequestConfiguration.MAX_AD_CONTENT_RATING_G)
            .setTagForChildDirectedTreatment(
                if (childDirected) RequestConfiguration.TAG_FOR_CHILD_DIRECTED_TREATMENT_TRUE
                else RequestConfiguration.TAG_FOR_CHILD_DIRECTED_TREATMENT_UNSPECIFIED
            )
            .setTagForUnderAgeOfConsent(
                if (childDirected) RequestConfiguration.TAG_FOR_UNDER_AGE_OF_CONSENT_TRUE
                else RequestConfiguration.TAG_FOR_UNDER_AGE_OF_CONSENT_UNSPECIFIED
            )
            .build()
        MobileAds.setRequestConfiguration(config)
    }

    override fun initialize(context: Context, onDone: () -> Unit) {
        MobileAds.initialize(context) { onDone() }
    }

    override val interstitialReady: Boolean get() = interstitial != null

    override fun loadInterstitial(context: Context, onLoaded: () -> Unit, onFailed: (String) -> Unit) {
        InterstitialAd.load(
            context, BuildConfig.ADMOB_INTERSTITIAL_ID, AdRequest.Builder().build(),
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
            context, BuildConfig.ADMOB_REWARDED_ID, AdRequest.Builder().build(),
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
