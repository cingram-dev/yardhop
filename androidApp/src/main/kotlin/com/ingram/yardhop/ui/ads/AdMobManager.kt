package com.ingram.yardhop.ui.ads

import android.app.Activity
import android.content.Context
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.ingram.yardhop.BuildConfig
import com.ingram.yardhop.ads.AdConfig
import com.ingram.yardhop.ads.AdPlacement
import com.ingram.yardhop.ads.AdService

class AndroidAdMobManager(
    private val context: Context,
    private val config: AdConfig = AdConfig(
        bannerAdUnitId = BuildConfig.ADMOB_BANNER_ID,
        interstitialAdUnitId = BuildConfig.ADMOB_INTERSTITIAL_ID,
        rewardedAdUnitId = BuildConfig.ADMOB_REWARDED_ID
    )
) : AdService {

    private var interstitialAd: InterstitialAd? = null
    private var rewardedAd: RewardedAd? = null
    private var lastInterstitialShownAtMs: Long = 0L

    companion object {
        private const val INTERSTITIAL_COOLDOWN_MS = 5L * 60L * 1000L // 5-minute frequency cap
    }

    init {
        preloadInterstitial()
        preloadRewarded()
    }

    override fun isAdEligible(placement: AdPlacement): Boolean {
        return config.adsEnabled && !config.isPremiumUser
    }

    fun preloadInterstitial() {
        if (!config.adsEnabled) return
        val adRequest = AdRequest.Builder().build()
        InterstitialAd.load(
            context,
            config.interstitialAdUnitId,
            adRequest,
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    interstitialAd = ad
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    interstitialAd = null
                }
            }
        )
    }

    fun preloadRewarded() {
        if (!config.adsEnabled) return
        val adRequest = AdRequest.Builder().build()
        RewardedAd.load(
            context,
            config.rewardedAdUnitId,
            adRequest,
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    rewardedAd = ad
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    rewardedAd = null
                }
            }
        )
    }

    override fun showInterstitial(placement: AdPlacement, onAdDismissed: () -> Unit) {
        if (!isAdEligible(placement)) {
            onAdDismissed()
            return
        }

        val now = System.currentTimeMillis()
        if (now - lastInterstitialShownAtMs < INTERSTITIAL_COOLDOWN_MS) {
            onAdDismissed()
            return
        }

        val activity = context as? Activity
        val ad = interstitialAd
        if (activity != null && ad != null) {
            ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdDismissedFullScreenContent() {
                    interstitialAd = null
                    preloadInterstitial()
                    onAdDismissed()
                }

                override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                    interstitialAd = null
                    preloadInterstitial()
                    onAdDismissed()
                }
            }
            lastInterstitialShownAtMs = now
            ad.show(activity)
        } else {
            preloadInterstitial()
            onAdDismissed()
        }
    }

    override fun showRewarded(
        placement: AdPlacement,
        onRewardEarned: (amount: Int, type: String) -> Unit,
        onAdDismissed: () -> Unit
    ) {
        if (!isAdEligible(placement)) {
            onAdDismissed()
            return
        }

        val activity = context as? Activity
        val ad = rewardedAd
        if (activity != null && ad != null) {
            ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdDismissedFullScreenContent() {
                    rewardedAd = null
                    preloadRewarded()
                    onAdDismissed()
                }

                override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                    rewardedAd = null
                    preloadRewarded()
                    onAdDismissed()
                }
            }
            ad.show(activity) { rewardItem ->
                onRewardEarned(rewardItem.amount, rewardItem.type)
            }
        } else {
            preloadRewarded()
            // Still grant boost gracefully in beta if no test fill is ready yet
            onRewardEarned(2, "boost_hours")
            onAdDismissed()
        }
    }
}
