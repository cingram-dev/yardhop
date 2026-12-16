import SwiftUI
import MapKit

struct ExploreView: View {
    @EnvironmentObject var store: YardHopStore
    @State private var searchText = ""
    @State private var showList = false
    @State private var selectedSale: IosSaleListing?
    @State private var cameraPosition: MapCameraPosition = .userLocation(fallback: .automatic)

    var filteredSales: [IosSaleListing] {
        if searchText.isEmpty { return store.sales }
        return store.sales.filter {
            $0.title.localizedCaseInsensitiveContains(searchText) ||
            $0.address.localizedCaseInsensitiveContains(searchText) ||
            $0.highlights.localizedCaseInsensitiveContains(searchText)
        }
    }

    var body: some View {
        NavigationStack {
            VStack(spacing: 0) {
                HStack(spacing: 8) {
                    HStack {
                        Image(systemName: "magnifyingglass").foregroundColor(.green)
                        TextField("Search sales or items...", text: $searchText)
                    }
                    .padding(10)
                    .background(Color(.systemGray6))
                    .clipShape(Capsule())

                    Picker("View", selection: $showList) {
                        Text("Map").tag(false)
                        Text("List").tag(true)
                    }
                    .pickerStyle(.segmented)
                    .frame(width: 115)
                }
                .padding(.horizontal)
                .padding(.vertical, 8)

                if showList {
                    List(filteredSales) { sale in
                        VStack(alignment: .leading, spacing: 6) {
                            HStack {
                                Text(sale.status)
                                    .font(.caption2.bold())
                                    .padding(.horizontal, 8).padding(.vertical, 3)
                                    .background(Color.green.opacity(0.15))
                                    .foregroundColor(.green)
                                    .clipShape(Capsule())
                                Text(sale.tagPrice)
                                    .font(.caption2.bold())
                                    .padding(.horizontal, 8).padding(.vertical, 3)
                                    .background(Color.orange.opacity(0.15))
                                    .foregroundColor(.orange)
                                    .clipShape(Capsule())
                                Spacer()
                                Button { store.toggleSave(sale.id) } label: {
                                    Image(systemName: store.savedIds.contains(sale.id) ? "bookmark.fill" : "bookmark")
                                        .foregroundColor(.orange)
                                }
                            }
                            Text(sale.title).font(.headline)
                            Text(sale.address).font(.subheadline).foregroundColor(.secondary)
                            Text(sale.hours).font(.caption).foregroundColor(.secondary)
                        }
                        .padding(.vertical, 4)
                    }
                    .listStyle(.plain)
                } else {
                    Map(position: $cameraPosition) {
                        UserAnnotation()
                        ForEach(filteredSales) { sale in
                            Annotation(sale.tagPrice, coordinate: sale.coordinate) {
                                Button {
                                    selectedSale = sale
                                } label: {
                                    Text(sale.tagPrice)
                                        .font(.caption.bold())
                                        .foregroundColor(.white)
                                        .padding(.horizontal, 10)
                                        .padding(.vertical, 6)
                                        .background(selectedSale?.id == sale.id ? Color.green : Color.orange)
                                        .clipShape(Capsule())
                                        .shadow(radius: 4)
                                }
                            }
                        }
                    }
                    .mapControls {
                        MapUserLocationButton()
                        MapCompass()
                    }
                    .sheet(item: $selectedSale) { sale in
                        VStack(alignment: .leading, spacing: 10) {
                            Text(sale.title).font(.title3.bold())
                            Label(sale.address, systemImage: "mappin.and.ellipse").font(.subheadline)
                            Label(sale.hours, systemImage: "clock").font(.subheadline)
                            Text(sale.highlights).font(.footnote).foregroundColor(.secondary)
                            Spacer()
                        }
                        .padding()
                        .presentationDetents([.fraction(0.32), .medium])
                    }
                }
            }
            .navigationBarHidden(true)
        }
    }
}
