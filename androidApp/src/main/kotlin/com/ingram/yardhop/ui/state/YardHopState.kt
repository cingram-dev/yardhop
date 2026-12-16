package com.ingram.yardhop.ui.state

import com.ingram.yardhop.location.LocationHelper
import com.ingram.yardhop.location.UserCoordinates

data class SaleListing(
    val id: String,
    val title: String,
    val address: String,
    val hours: String,
    val status: String,
    val categories: List<String>,
    val highlights: String,
    val tagPrice: String,
    val payments: List<String>,
    val latitude: Double,
    val longitude: Double,
    val hostUserId: String = "",
    val hostName: String = "",
    val photoUrls: List<String> = emptyList(),
    val startDateMillis: Long = 0L,
    val endDateMillis: Long = 0L,
    val boostedUntilMillis: Long = 0L,
    val isUserPosted: Boolean = false,
    val isSampleDemo: Boolean = false
) {
    fun isExpired(nowMillis: Long = System.currentTimeMillis()): Boolean {
        return endDateMillis > 0L && endDateMillis < nowMillis
    }

    fun isBoosted(nowMillis: Long = System.currentTimeMillis()): Boolean {
        return boostedUntilMillis > nowMillis
    }
}

object SaleListingLogic {
    fun filterSales(
        sales: List<SaleListing>,
        searchQuery: String,
        selectedFilter: String,
        nowMillis: Long = System.currentTimeMillis()
    ): List<SaleListing> {
        return sales.filter { sale ->
            if (sale.isExpired(nowMillis)) return@filter false

            val matchesQuery = searchQuery.isBlank() ||
                sale.title.contains(searchQuery, ignoreCase = true) ||
                sale.address.contains(searchQuery, ignoreCase = true) ||
                sale.highlights.contains(searchQuery, ignoreCase = true) ||
                sale.categories.any { it.contains(searchQuery, ignoreCase = true) }

            val matchesFilter = selectedFilter == "All" ||
                sale.categories.any { it.contains(selectedFilter, ignoreCase = true) } ||
                (selectedFilter == "Today" && sale.status.contains("Open", ignoreCase = true))

            matchesQuery && matchesFilter
        }
    }

    fun sortSales(
        sales: List<SaleListing>,
        userLocation: UserCoordinates?,
        sortByNearest: Boolean,
        nowMillis: Long = System.currentTimeMillis()
    ): List<SaleListing> {
        return sales.sortedWith(
            compareByDescending<SaleListing> { it.isBoosted(nowMillis) }
                .thenBy { sale ->
                    if (sortByNearest && userLocation != null) {
                        LocationHelper.distanceMiles(
                            userLocation.latitude,
                            userLocation.longitude,
                            sale.latitude,
                            sale.longitude
                        )
                    } else {
                        0.0
                    }
                }
        )
    }
}

object SampleSalesFactory {
    val DefaultCenter = UserCoordinates(37.3688, -122.0363)

    fun createAround(center: UserCoordinates): List<SaleListing> {
        val lat = center.latitude
        val lon = center.longitude
        val now = System.currentTimeMillis()
        val endOfWeekend = now + 72L * 60L * 60L * 1000L
        return listOf(
            SaleListing(
                id = "demo-1",
                title = "The Henderson Multi-Family Lawn Bonanza",
                address = "742 Evergreen Terrace (Driveway & Garage)",
                hours = "Sat 8:00 AM – 2:00 PM",
                status = "Open Now",
                categories = listOf("Today", "Multi-Family", "Vintage", "Tools"),
                highlights = "Free lemonade for early birds! Huge vinyl record collection, retro bikes & lawn gear.",
                tagPrice = "$40+ Items",
                payments = listOf("Cash", "Venmo", "Zelle"),
                latitude = lat + 0.0042,
                longitude = lon + 0.0035,
                hostName = "Henderson Family",
                startDateMillis = now,
                endDateMillis = endOfWeekend,
                isSampleDemo = true
            ),
            SaleListing(
                id = "demo-2",
                title = "Neighborhood Multi-Family Garage Sale",
                address = "104 Oak Ridge Way",
                hours = "Sat 9:00 AM – 3:00 PM",
                status = "Opens in 25m",
                categories = listOf("Today", "This Weekend", "Tools", "Multi-Family", "Under $10"),
                highlights = "3 neighboring households participating. Baby gear, board games, power drills.",
                tagPrice = "$1–$10 Toys",
                payments = listOf("Cash", "Venmo"),
                latitude = lat - 0.0051,
                longitude = lon + 0.0068,
                hostName = "Oak Ridge Neighbors",
                startDateMillis = now,
                endDateMillis = endOfWeekend,
                isSampleDemo = true
            ),
            SaleListing(
                id = "demo-3",
                title = "Antique Estate Liquidation",
                address = "88 Willow Creek Rd",
                hours = "Sat 10:00 AM – 4:00 PM",
                status = "Upcoming",
                categories = listOf("This Weekend", "Vintage", "Furniture"),
                highlights = "Early bird queue. Vintage mid-century lamps, solid oak desk, rare books.",
                tagPrice = "Estate Deals",
                payments = listOf("Cash Only"),
                latitude = lat + 0.0075,
                longitude = lon - 0.0062,
                hostName = "Willow Creek Estate",
                startDateMillis = now,
                endDateMillis = endOfWeekend,
                isSampleDemo = true
            ),
            SaleListing(
                id = "demo-4",
                title = "Curb Alert & Moving Clearance",
                address = "12 Maple Ave",
                hours = "Today until 1:00 PM",
                status = "Open Now",
                categories = listOf("Today", "Furniture", "Under $10"),
                highlights = "Free item bin on lawn! Potted succulents, kitchenware, bookshelves.",
                tagPrice = "FREE Items",
                payments = listOf("Cash", "Zelle"),
                latitude = lat - 0.0068,
                longitude = lon - 0.0045,
                hostName = "Maple Ave Moving Sale",
                startDateMillis = now,
                endDateMillis = endOfWeekend,
                isSampleDemo = true
            )
        )
    }
}
