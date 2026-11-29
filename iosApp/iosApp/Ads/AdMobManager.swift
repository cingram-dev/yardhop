import SwiftUI
import GoogleMobileAds

final class IosAdMobManager: NSObject, ObservableObject {
    static let shared = IosAdMobManager()

    @Published var isAdEligible: Boolean = true
    private var interstitial: GADInterstitialAd?
    private var rewarded: GADRewardedAd?

    // Sample Test Ad Units
    private let interstitialID = "ca-app-pub-3940256099942544/4411468910"
    private let rewardedID = "ca-app-pub-3940256099942544/1712485313"

    override init() {
        super.init()
        loadInterstitial()
        loadRewarded()
    }

    func loadInterstitial() {
        GADInterstitialAd.load(withAdUnitID: interstitialID, request: GADRequest()) { [weak self] ad, error in
            if error == nil {
                self?.interstitial = ad
            }
        }
    }

    func loadRewarded() {
        GADRewardedAd.load(withAdUnitID: rewardedID, request: GADRequest()) { [weak self] ad, error in
            if error == nil {
                self?.rewarded = ad
            }
        }
    }

    func showInterstitial(from rootVC: UIViewController, onDismiss: @escaping () -> Void) {
        guard let interstitial = interstitial else {
            onDismiss()
            return
        }
        interstitial.present(fromRootViewController: rootVC)
        self.interstitial = nil
        loadInterstitial()
        onDismiss()
    }

    func showRewarded(from rootVC: UIViewController, onReward: @escaping (Int) -> Void, onDismiss: @escaping () -> Void) {
        guard let rewarded = rewarded else {
            onDismiss()
            return
        }
        rewarded.present(fromRootViewController: rootVC) {
            let reward = rewarded.adReward
            onReward(reward.amount.intValue)
        }
        self.rewarded = nil
        loadRewarded()
        onDismiss()
    }
}
