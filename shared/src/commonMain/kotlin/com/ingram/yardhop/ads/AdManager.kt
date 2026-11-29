package com.ingram.yardhop.ads

enum class AdPlacement {
    EXPLORE_MAP_BANNER,
    HOP_ROUTE_BANNER,
    POST_SALE_INTERSTITIAL,
    OPTIMIZE_ROUTE_INTERSTITIAL,
    BOOST_SALE_REWARDED
}

data class AdConfig(
    val adsEnabled: Boolean = true,
    val isPremiumUser: Boolean = false,
    val bannerAdUnitId: String,
    val interstitialAdUnitId: String,
    val rewardedAdUnitId: String
) {
    companion object {
        // Official Google AdMob Test Ad Unit IDs
        val AndroidTestConfig = AdConfig(
            bannerAdUnitId = "ca-app-pub-3940256099942544/6300978111",
            interstitialAdUnitId = "ca-app-pub-3940256099942544/1033173712",
            rewardedAdUnitId = "ca-app-pub-3940256099942544/5224354917"
        )

        val IosTestConfig = AdConfig(
            bannerAdUnitId = "ca-app-pub-3940256099942544/2934735716",
            interstitialAdUnitId = "ca-app-pub-3940256099942544/4411468910",
            rewardedAdUnitId = "ca-app-pub-3940256099942544/1712485313"
        )
    }
}

interface AdService {
    fun isAdEligible(placement: AdPlacement): Boolean
    fun showInterstitial(placement: AdPlacement, onAdDismissed: () -> Unit)
    fun showRewarded(placement: AdPlacement, onRewardEarned: (amount: Int, type: String) -> Unit, onAdDismissed: () -> Unit)
}
