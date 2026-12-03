package com.ingram.yardhop.ui.state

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
    val isUserPosted: Boolean = false
)

object SampleSalesFactory {
    // Fallback center (Sunnyvale, CA) used only until user's real GPS location is obtained
    val DefaultCenter = UserCoordinates(37.3688, -122.0363)

    fun createAround(center: UserCoordinates): List<SaleListing> {
        val lat = center.latitude
        val lon = center.longitude
        return listOf(
            SaleListing(
                id = "1",
                title = "The Henderson Multi-Family Lawn Bonanza",
                address = "742 Evergreen Terrace (Driveway & Garage)",
                hours = "Sat 8:00 AM – 2:00 PM",
                status = "Open Now",
                categories = listOf("Today", "Multi-Family", "Vintage", "Tools"),
                highlights = "Free lemonade for early birds! Huge vinyl record collection, retro bikes & lawn gear.",
                tagPrice = "$40+ Items",
                payments = listOf("Cash", "Venmo", "Zelle"),
                latitude = lat + 0.0042,
                longitude = lon + 0.0035
            ),
            SaleListing(
                id = "2",
                title = "Neighborhood Multi-Family Garage Sale",
                address = "104 Oak Ridge Way",
                hours = "Sat 9:00 AM – 3:00 PM",
                status = "Opens in 25m",
                categories = listOf("Today", "This Weekend", "Tools", "Multi-Family", "Under $10"),
                highlights = "3 neighboring households participating. Baby gear, board games, power drills.",
                tagPrice = "$1–$10 Toys",
                payments = listOf("Cash", "Venmo"),
                latitude = lat - 0.0051,
                longitude = lon + 0.0068
            ),
            SaleListing(
                id = "3",
                title = "Antique Estate Liquidation",
                address = "88 Willow Creek Rd",
                hours = "Sat 10:00 AM – 4:00 PM",
                status = "Upcoming",
                categories = listOf("This Weekend", "Vintage", "Furniture"),
                highlights = "Early bird queue. Vintage mid-century lamps, solid oak desk, rare books.",
                tagPrice = "Estate Deals",
                payments = listOf("Cash Only"),
                latitude = lat + 0.0075,
                longitude = lon - 0.0062
            ),
            SaleListing(
                id = "4",
                title = "Curb Alert & Moving Clearance",
                address = "12 Maple Ave",
                hours = "Today until 1:00 PM",
                status = "Open Now",
                categories = listOf("Today", "Furniture", "Under $10"),
                highlights = "Free item bin on lawn! Potted succulents, kitchenware, bookshelves.",
                tagPrice = "FREE Items",
                payments = listOf("Cash", "Zelle"),
                latitude = lat - 0.0068,
                longitude = lon - 0.0045
            )
        )
    }
}
