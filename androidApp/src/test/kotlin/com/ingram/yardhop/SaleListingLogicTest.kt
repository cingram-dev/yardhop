package com.ingram.yardhop

import com.ingram.yardhop.location.LocationHelper
import com.ingram.yardhop.location.UserCoordinates
import com.ingram.yardhop.ui.state.SaleListing
import com.ingram.yardhop.ui.state.SaleListingLogic
import org.junit.Assert.*
import org.junit.Test

class SaleListingLogicTest {

    private val baseNow = 1_700_000_000_000L

    private fun makeSale(
        id: String,
        title: String,
        lat: Double = 37.3688,
        lon: Double = -122.0363,
        categories: List<String> = listOf("Tools"),
        status: String = "Open Now",
        endDateMillis: Long = baseNow + 3_600_000L,
        boostedUntilMillis: Long = 0L
    ) = SaleListing(
        id = id,
        title = title,
        address = "123 Elm St",
        hours = "Sat 8am - 2pm",
        status = status,
        categories = categories,
        highlights = "Great deals",
        tagPrice = "$10+",
        payments = listOf("Cash"),
        latitude = lat,
        longitude = lon,
        endDateMillis = endDateMillis,
        boostedUntilMillis = boostedUntilMillis
    )

    @Test
    fun distanceMiles_samePointIsZero() {
        val dist = LocationHelper.distanceMiles(37.3688, -122.0363, 37.3688, -122.0363)
        assertEquals(0.0, dist, 0.0001)
    }

    @Test
    fun distanceMiles_computesAccurateNeighborhoodDistance() {
        // ~0.0145 deg latitude is approximately 1.0 mile
        val dist = LocationHelper.distanceMiles(37.3688, -122.0363, 37.3833, -122.0363)
        assertTrue("Expected ~1.0 mile, got $dist", dist in 0.95..1.05)
    }

    @Test
    fun filterSales_excludesExpiredListings() {
        val active = makeSale("1", "Active Sale", endDateMillis = baseNow + 10_000L)
        val expired = makeSale("2", "Expired Sale", endDateMillis = baseNow - 10_000L)

        val result = SaleListingLogic.filterSales(listOf(active, expired), "", "All", baseNow)
        assertEquals(1, result.size)
        assertEquals("1", result.first().id)
    }

    @Test
    fun filterSales_matchesSearchQueryAndCategory() {
        val tools = makeSale("1", "Garage Tool Blowout", categories = listOf("Tools"))
        val vintage = makeSale("2", "Retro Vinyl Records", categories = listOf("Vintage"))

        val byCategory = SaleListingLogic.filterSales(listOf(tools, vintage), "", "Vintage", baseNow)
        assertEquals(listOf("2"), byCategory.map { it.id })

        val byQuery = SaleListingLogic.filterSales(listOf(tools, vintage), "tool", "All", baseNow)
        assertEquals(listOf("1"), byQuery.map { it.id })
    }

    @Test
    fun sortSales_placesBoostedFirstThenNearest() {
        val user = UserCoordinates(37.3688, -122.0363)
        val nearUnboosted = makeSale("near", "Near Sale", lat = 37.3700, lon = -122.0363)
        val farBoosted = makeSale("boosted", "Boosted Sale", lat = 37.4000, lon = -122.0363, boostedUntilMillis = baseNow + 7_200_000L)
        val farUnboosted = makeSale("far", "Far Sale", lat = 37.4200, lon = -122.0363)

        val sorted = SaleListingLogic.sortSales(listOf(farUnboosted, nearUnboosted, farBoosted), user, sortByNearest = true, nowMillis = baseNow)
        assertEquals(listOf("boosted", "near", "far"), sorted.map { it.id })
    }
}
