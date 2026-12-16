import SwiftUI
import MapKit
import CoreLocation

struct IosSaleListing: Identifiable, Hashable {
    let id: String
    let title: String
    let address: String
    let hours: String
    let status: String
    let tagPrice: String
    let highlights: String
    let payments: [String]
    let coordinate: CLLocationCoordinate2D
    var isBoosted: Bool = false

    static func == (lhs: IosSaleListing, rhs: IosSaleListing) -> Bool { lhs.id == rhs.id }
    func hash(into hasher: inout Hasher) { hasher.combine(id) }
}

final class YardHopStore: NSObject, ObservableObject, CLLocationManagerDelegate {
    @Published var sales: [IosSaleListing] = [
        IosSaleListing(
            id: "1",
            title: "The Henderson Multi-Family Lawn Bonanza",
            address: "742 Evergreen Terrace",
            hours: "Sat 8:00 AM – 2:00 PM",
            status: "Open Now",
            tagPrice: "$40+ Items",
            highlights: "Free lemonade for early birds! Vinyl records, retro bikes & lawn gear.",
            payments: ["Cash", "Venmo", "Zelle"],
            coordinate: CLLocationCoordinate2D(latitude: 37.3730, longitude: -122.0328)
        ),
        IosSaleListing(
            id: "2",
            title: "Neighborhood Multi-Family Garage Sale",
            address: "104 Oak Ridge Way",
            hours: "Sat 9:00 AM – 3:00 PM",
            status: "Opens in 25m",
            tagPrice: "$1–$10 Toys",
            highlights: "3 households participating. Kids toys, board games, power drills.",
            payments: ["Cash", "Venmo"],
            coordinate: CLLocationCoordinate2D(latitude: 37.3637, longitude: -122.0295)
        )
    ]
    @Published var savedIds: Set<String> = ["1"]
    @Published var visitedIds: Set<String> = []
    @Published var userCoordinate: CLLocationCoordinate2D?

    private let locationManager = CLLocationManager()

    override init() {
        super.init()
        locationManager.delegate = self
        locationManager.desiredAccuracy = kCLLocationAccuracyBest
        locationManager.requestWhenInUseAuthorization()
        locationManager.startUpdatingLocation()
    }

    func locationManager(_ manager: CLLocationManager, didUpdateLocations locations: [CLLocation]) {
        userCoordinate = locations.last?.coordinate
    }

    func toggleSave(_ id: String) {
        if savedIds.contains(id) { savedIds.remove(id) } else { savedIds.insert(id) }
    }

    func toggleVisited(_ id: String) {
        if visitedIds.contains(id) { visitedIds.remove(id) } else { visitedIds.insert(id) }
    }

    func addSale(_ sale: IosSaleListing) {
        sales.insert(sale, at: 0)
    }
}

@main
struct YardHopApp: App {
    @StateObject private var store = YardHopStore()

    var body: some Scene {
        WindowGroup {
            VStack(spacing: 0) {
                TabView {
                    ExploreView()
                        .tabItem { Label("Explore", systemImage: "map.fill") }
                    HopRouteView()
                        .tabItem { Label("Route", systemImage: "car.fill") }
                    PostSaleView()
                        .tabItem { Label("Post", systemImage: "plus.circle.fill") }
                    SavedSalesView()
                        .tabItem { Label("Saved", systemImage: "bookmark.fill") }
                    AccountView()
                        .tabItem { Label("Account", systemImage: "person.fill") }
                }
                .tint(Color(red: 0.06, green: 0.72, blue: 0.51))
                .environmentObject(store)

                BannerView(adUnitID: "ca-app-pub-3940256099942544/2934735716")
                    .frame(height: 50)
            }
        }
    }
}
