import SwiftUI
import MapKit

struct PostSaleView: View {
    @EnvironmentObject var store: YardHopStore
    @State private var title = ""
    @State private var address = ""
    @State private var hours = "Sat 8:00 AM – 2:00 PM"
    @State private var tagPrice = "Yard Sale"
    @State private var highlights = ""
    @State private var showSuccess = false

    var body: some View {
        NavigationStack {
            Form {
                Section("Sale Details") {
                    TextField("Sale Title", text: $title)
                    TextField("Short Map Pin Label", text: $tagPrice)
                    TextField("Address", text: $address)
                    TextField("Hours", text: $hours)
                }
                Section("Highlights") {
                    TextEditor(text: $highlights).frame(height: 80)
                }
                Section {
                    Button {
                        let coord = store.userCoordinate ?? CLLocationCoordinate2D(latitude: 37.3688, longitude: -122.0363)
                        store.addSale(
                            IosSaleListing(
                                id: UUID().uuidString,
                                title: title.isEmpty ? "Neighborhood Yard Sale" : title,
                                address: address.isEmpty ? "Current GPS Location" : address,
                                hours: hours,
                                status: "Open Now",
                                tagPrice: tagPrice,
                                highlights: highlights.isEmpty ? "Stop by for great weekend deals!" : highlights,
                                payments: ["Cash", "Venmo"],
                                coordinate: coord
                            )
                        )
                        showSuccess = true
                        title = ""
                        address = ""
                        highlights = ""
                    } label: {
                        Text("Publish Sale (Free)")
                            .frame(maxWidth: .infinity)
                            .fontWeight(.bold)
                    }
                    .tint(.green)
                }
            }
            .navigationTitle("Post a Garage Sale")
            .alert("Sale Published!", isPresented: $showSuccess) {
                Button("OK", role: .cancel) {}
            } message: {
                Text("Your garage sale is now live on the YardHop map.")
            }
        }
    }
}

struct HopRouteView: View {
    @EnvironmentObject var store: YardHopStore
    @State private var savedOnly = false

    var stops: [IosSaleListing] {
        savedOnly ? store.sales.filter { store.savedIds.contains($0.id) } : store.sales
    }

    var body: some View {
        NavigationStack {
            VStack {
                Picker("Stops", selection: $savedOnly) {
                    Text("All Nearby").tag(false)
                    Text("Saved Only").tag(true)
                }
                .pickerStyle(.segmented)
                .padding(.horizontal)

                List(stops) { sale in
                    HStack {
                        VStack(alignment: .leading, spacing: 4) {
                            Text(sale.title)
                                .font(.headline)
                                .strikethrough(store.visitedIds.contains(sale.id))
                            Text(sale.address).font(.subheadline).foregroundColor(.secondary)
                        }
                        Spacer()
                        Button {
                            store.toggleVisited(sale.id)
                        } label: {
                            Image(systemName: store.visitedIds.contains(sale.id) ? "checkmark.circle.fill" : "circle")
                                .foregroundColor(.green)
                        }
                    }
                }
            }
            .navigationTitle("Hop Route")
        }
    }
}

struct SavedSalesView: View {
    @EnvironmentObject var store: YardHopStore

    var saved: [IosSaleListing] {
        store.sales.filter { store.savedIds.contains($0.id) }
    }

    var body: some View {
        NavigationStack {
            List(saved) { sale in
                VStack(alignment: .leading, spacing: 4) {
                    Text(sale.title).font(.headline)
                    Text(sale.address).font(.subheadline).foregroundColor(.secondary)
                    Text(sale.hours).font(.caption).foregroundColor(.orange)
                }
            }
            .navigationTitle("Saved Sales (\(saved.count))")
        }
    }
}

struct AccountView: View {
    @State private var showDeleteConfirm = false

    var body: some View {
        NavigationStack {
            List {
                Section("Legal & Privacy") {
                    Link("Privacy Policy", destination: URL(string: "https://garage-sales-3202d.web.app/privacy")!)
                    Link("Terms of Service", destination: URL(string: "https://garage-sales-3202d.web.app/terms")!)
                }
                Section("Account Management") {
                    Button(role: .destructive) {
                        showDeleteConfirm = true
                    } label: {
                        Label("Delete Account & All Listings", systemImage: "trash")
                    }
                }
            }
            .navigationTitle("Account")
            .alert("Delete Account?", isPresented: $showDeleteConfirm) {
                Button("Delete", role: .destructive) {}
                Button("Cancel", role: .cancel) {}
            } message: {
                Text("This permanently deletes your YardHop account and all posted listings.")
            }
        }
    }
}
