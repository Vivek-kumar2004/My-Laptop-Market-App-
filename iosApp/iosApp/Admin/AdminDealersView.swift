import SwiftUI

struct AdminDealersView: View {
    @EnvironmentObject private var model: AdminAppModel
    @State private var query = ""
    @State private var dealers: [AdminDealer] = []
    @State private var total = 0
    @State private var page = 1
    @State private var pages = 1
    @State private var loading = true
    @State private var error = ""
    @State private var tab = "all"
    @State private var sort = "newest"
    @State private var city = ""
    @State private var state = ""
    @State private var showFilters = false
    @State private var searchTask: Task<Void, Never>?

    var body: some View {
        List {
            if loading && dealers.isEmpty {
                AdminLoadingState(title: "Loading dealers")
                    .frame(height: 140)
                    .listRowBackground(Color.clear)
            } else if !error.isEmpty && dealers.isEmpty {
                AdminErrorState(message: error, retry: { Task { await load(reset: true) } })
                    .listRowBackground(Color.clear)
            } else if dealers.isEmpty {
                AdminEmptyState(title: "No dealers", systemImage: "person.2", detail: "Try a different search or filter.")
                    .listRowBackground(Color.clear)
            } else {
                Section {
                    ForEach(dealers) { dealer in
                        NavigationLink(value: AdminRoute.dealer(dealer.id)) {
                            AdminDealerRow(dealer: dealer)
                        }
                    }
                    if page < pages {
                        Button("Load more") {
                            Task { await load(reset: false) }
                        }
                    }
                } header: {
                    Text(total == 0 ? "Dealers" : "Showing \(dealers.count) of \(total)")
                }
            }
        }
        .listStyle(.insetGrouped)
        .navigationTitle("Dealers")
        .searchable(text: $query, placement: .navigationBarDrawer(displayMode: .always), prompt: "Name, business, mobile, city or state")
        .scrollDismissesKeyboard(.interactively)
        .toolbar {
            ToolbarItem(placement: .topBarTrailing) {
                Button("Filters", systemImage: "line.3.horizontal.decrease.circle") {
                    showFilters = true
                }
            }
            ToolbarItem(placement: .topBarLeading) {
                NavigationLink("Approvals", value: AdminRoute.approvals)
            }
        }
        .refreshable { await load(reset: true) }
        .task { await load(reset: true) }
        .onChange(of: query) { _, _ in
            searchTask?.cancel()
            searchTask = Task {
                try? await Task.sleep(nanoseconds: 350_000_000)
                guard !Task.isCancelled else { return }
                await load(reset: true)
            }
        }
        .sheet(isPresented: $showFilters) {
            AdminDealerFilterSheet(tab: $tab, sort: $sort, city: $city, state: $state) {
                showFilters = false
                Task { await load(reset: true) }
            }
        }
    }

    private func load(reset: Bool) async {
        if reset {
            page = 1
            if dealers.isEmpty { loading = true }
        } else {
            page += 1
        }
        error = ""
        do {
            let result = try await AdminAPI.shared.dealers(
                tab: tab,
                query: query,
                page: page,
                city: city,
                state: state,
                sort: sort
            )
            dealers = reset ? result.dealers : dealers + result.dealers
            total = result.total
            pages = result.pages
        } catch AdminAPIError.unauthorized {
            model.handleUnauthorized()
        } catch {
            self.error = error.localizedDescription
        }
        loading = false
    }
}

struct AdminDealerFilterSheet: View {
    @Binding var tab: String
    @Binding var sort: String
    @Binding var city: String
    @Binding var state: String
    var onApply: () -> Void
    @State private var places: [(state: String, cities: [String])] = []

    var body: some View {
        NavigationStack {
            Form {
                Picker("Status", selection: $tab) {
                    Text("All dealers").tag("all")
                    Text("Pending approval").tag("pending")
                    Text("Approved").tag("approved")
                    Text("Suspended").tag("suspended")
                    Text("GST verified").tag("gst_verified")
                    Text("Recently active").tag("recently_active")
                    Text("Inactive").tag("inactive")
                }
                Picker("Sort", selection: $sort) {
                    Text("Newest").tag("newest")
                    Text("Oldest").tag("oldest")
                    Text("Name").tag("name")
                }
                Picker("State", selection: $state) {
                    Text("Any state").tag("")
                    ForEach(places, id: \.state) { place in
                        Text(place.state).tag(place.state)
                    }
                }
                Picker("City", selection: $city) {
                    Text("Any city").tag("")
                    ForEach(cities, id: \.self) { item in
                        Text(item).tag(item)
                    }
                }
            }
            .navigationTitle("Filters")
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button("Apply", action: onApply)
                }
            }
            .task {
                places = (try? await AdminAPI.shared.dealerPlaces()) ?? []
            }
        }
        .presentationDetents([.medium, .large])
    }

    private var cities: [String] {
        if state.isEmpty { return places.flatMap(\.cities) }
        return places.first(where: { $0.state == state })?.cities ?? []
    }
}
