package com.ingram.yardhop.ui.ads

import android.app.Activity
import android.content.Context
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.ingram.yardhop.ads.AdConfig
import com.ingram.yardhop.ads.AdPlacement
import com.ingram.yardhop.ads.AdService

class AndroidAdMobManager(
    private val context: Context,
    private val config: AdConfig = AdConfig.AndroidTestConfig
) : AdService {

    private var interstitialAd: InterstitialAd? = null
    private var rewardedAd: RewardedAd? = null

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

        val activity = context as? Activity
        if (activity != null && interstitialAd != null) {
            interstitialAd?.show(activity)
            interstitialAd = null
            preloadInterstitial()
            onAdDismissed()
        } else {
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
        if (activity != null && rewardedAd != null) {
            rewardedAd?.show(activity) { rewardItem ->
                onRewardEarned(rewardItem.amount, rewardItem.type)
            }
            rewardedAd = null
            preloadRewarded()
            onAdDismissed()
        } else {
            onAdDismissed()
        }
    }
}
