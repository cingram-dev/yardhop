package com.ingram.yardhop.model

import kotlinx.serialization.Serializable

@Serializable
enum class SaleCategory {
    ALL,
    FURNITURE,
    TOOLS,
    CLOTHING,
    ELECTRONICS,
    TOYS_AND_BABY,
    ANTIQUES_COLLECTIBLES,
    SPORTING_GOODS,
    BOOKS_MEDIA,
    MULTIFAMILY
}

@Serializable
enum class PaymentMethod {
    CASH,
    VENMO,
    ZELLE,
    CASH_APP,
    PAYPAL,
    CARD
}

@Serializable
data class GeoLocation(
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val address: String = "",
    val city: String = "",
    val state: String = "",
    val postalCode: String = ""
)

@Serializable
data class SaleItem(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val price: Double? = null,
    val category: SaleCategory = SaleCategory.ALL,
    val imageUrl: String? = null
)

@Serializable
data class GarageSale(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val hostUserId: String = "",
    val hostName: String = "",
    val location: GeoLocation = GeoLocation(),
    val categories: List<SaleCategory> = emptyList(),
    val paymentMethods: List<PaymentMethod> = listOf(PaymentMethod.CASH),
    val startDateTimestamp: Long = 0L,
    val endDateTimestamp: Long = 0L,
    val openingTime: String = "08:00 AM",
    val closingTime: String = "02:00 PM",
    val photoUrls: List<String> = emptyList(),
    val featuredItems: List<SaleItem> = emptyList(),
    val isMultiFamily: Boolean = false,
    val isRainOrShine: Boolean = true,
    val savedCount: Int = 0,
    val status: String = "ACTIVE", // ACTIVE, UPCOMING, ENDED
    val createdAtTimestamp: Long = 0L
)
