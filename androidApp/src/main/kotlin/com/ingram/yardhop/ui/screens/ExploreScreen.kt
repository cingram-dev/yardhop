package com.ingram.yardhop.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ingram.yardhop.ui.theme.*

data class MockSale(
    val id: String,
    val title: String,
    val address: String,
    val distance: String,
    val hours: String,
    val status: String,
    val categories: List<String>,
    val highlights: String,
    val tagPrice: String,
    val payments: List<String>,
    val isSaved: Boolean = false,
    val posX: Float, // 0.0 to 1.0 on map canvas
    val posY: Float
)

val SampleSales = listOf(
    MockSale(
        id = "1",
        title = "The Henderson Multi-Family Lawn Bonanza",
        address = "742 Evergreen Terrace (Driveway & Garage)",
        distance = "0.4 mi away",
        hours = "Sat 8:00 AM – 2:00 PM",
        status = "Open Now",
        categories = listOf("Multi-Family", "Vintage", "Tools"),
        highlights = "Free lemonade for early birds! Huge vinyl record collection, retro bikes & lawn gear.",
        tagPrice = "$40+ Items",
        payments = listOf("Cash", "Venmo", "Zelle"),
        posX = 0.5f,
        posY = 0.45f
    ),
    MockSale(
        id = "2",
        title = "Sunnyvale Multi-Family Garage Sale",
        address = "104 Sunnyvale Way",
        distance = "0.8 mi away",
        hours = "Sat 9:00 AM – 3:00 PM",
        status = "Opens in 25m",
        categories = listOf("Kids Toys", "Power Tools", "Bikes"),
        highlights = "3 neighboring households participating. Baby gear, board games, power drills.",
        tagPrice = "$1–$10 Toys",
        payments = listOf("Cash", "Venmo"),
        posX = 0.25f,
        posY = 0.3f
    ),
    MockSale(
        id = "3",
        title = "Antique Estate Liquidation",
        address = "88 Willow Creek Rd",
        distance = "1.2 mi away",
        hours = "Sat 10:00 AM – 4:00 PM",
        status = "Upcoming",
        categories = listOf("Antiques", "Jewelry", "Porcelain"),
        highlights = "Early bird queue. Vintage mid-century lamps, solid oak desk, rare books.",
        tagPrice = "Estate Deals",
        payments = listOf("Cash Only"),
        posX = 0.75f,
        posY = 0.25f
    ),
    MockSale(
        id = "4",
        title = "Curb Alert & Moving Clearance",
        address = "12 Maple Ave",
        distance = "1.5 mi away",
        hours = "Today until 1:00 PM",
        status = "Open Now",
        categories = listOf("Moving Sale", "Free Bin", "Plants"),
        highlights = "Free item bin on lawn! Potted succulents, kitchenware, bookshelves.",
        tagPrice = "FREE Items",
        payments = listOf("Cash", "Zelle"),
        posX = 0.4f,
        posY = 0.7f
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExploreScreen(
    onNavigateToRoute: () -> Unit,
    onNavigateToPost: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("Today") }
    var selectedSale by remember { mutableStateOf(SampleSales[0]) }
    var savedIds by remember { mutableStateOf(setOf<String>()) }

    val filterOptions = listOf(
        "Today (14 nearby)",
        "This Weekend",
        "Tools & Hardware",
        "Vintage & Antiques",
        "Furniture",
        "Multi-Family",
        "Under $10"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CanvasBg)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 1. Search Bar & Header
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = SurfaceWhite,
                shadowElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    // Search Bar
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        placeholder = {
                            Text(
                                "Search items, streets, or estates...",
                                fontSize = 14.sp,
                                color = TextMuted
                            )
                        },
                        leadingIcon = {
                            Icon(
                                Icons.Default.Search,
                                contentDescription = "Search",
                                tint = EmeraldPrimary
                            )
                        },
                        trailingIcon = {
                            IconButton(onClick = {}) {
                                Icon(
                                    Icons.Default.Tune,
                                    contentDescription = "Filters",
                                    tint = TextSecondary
                                )
                            }
                        },
                        shape = RoundedCornerShape(26.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = CanvasBg,
                            unfocusedContainerColor = CanvasBg,
                            unfocusedBorderColor = BorderStroke,
                            focusedBorderColor = EmeraldPrimary
                        ),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Horizontal Filter Chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        filterOptions.forEach { filter ->
                            val isSelected = (filter.startsWith(selectedFilter) || filter == selectedFilter)
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable { selectedFilter = filter.split(" ")[0] },
                                color = if (isSelected) EmeraldPrimary else SurfaceWhite,
                                border = if (isSelected) null else androidx.compose.foundation.BorderStroke(1.dp, BorderStroke),
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = filter,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) SurfaceWhite else TextSecondary
                                )
                            }
                        }
                    }
                }
            }

            // 2. Interactive Map Canvas Simulation
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(Color(0xFFE9F3EE))
            ) {
                // Map Graphic Roads and Blocks
                CanvasRoads()

                // Map Control Chips
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = SurfaceWhite.copy(alpha = 0.95f),
                        shadowElevation = 4.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Default.MyLocation, contentDescription = null, tint = EmeraldDark, modifier = Modifier.size(16.dp))
                            Text("Near Me", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                        }
                    }
                }

                // Dropped Price-Tag Pins on Map
                SampleSales.forEach { sale ->
                    val isCurrent = sale.id == selectedSale.id
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 24.dp, vertical = 24.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .align(
                                    androidx.compose.ui.BiasAlignment(
                                        (sale.posX * 2) - 1f,
                                        (sale.posY * 2) - 1f
                                    )
                                )
                                .clickable { selectedSale = sale }
                        ) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (isCurrent) EmeraldPrimary else AmberSecondary,
                                shadowElevation = if (isCurrent) 10.dp else 4.dp,
                                border = if (isCurrent) androidx.compose.foundation.BorderStroke(2.dp, SurfaceWhite) else null
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Sell,
                                        contentDescription = null,
                                        tint = SurfaceWhite,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = sale.tagPrice,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = SurfaceWhite
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Elevated Bottom Sheet Preview for Selected Sale
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(16.dp, shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)),
                color = SurfaceWhite,
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp)
                ) {
                    // Drag Handle Bar
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .width(36.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(BorderStroke)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Title & Status
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = selectedSale.title,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    color = EmeraldLight,
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Text(
                                        text = selectedSale.status,
                                        color = EmeraldDark,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                                Text("•", color = TextMuted)
                                Text(
                                    text = selectedSale.distance,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = TextSecondary
                                )
                            }
                        }

                        // Bookmark Button
                        val isBookmarked = savedIds.contains(selectedSale.id)
                        IconButton(
                            onClick = {
                                savedIds = if (isBookmarked) savedIds - selectedSale.id else savedIds + selectedSale.id
                            }
                        ) {
                            Icon(
                                if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                contentDescription = "Bookmark",
                                tint = if (isBookmarked) AmberSecondary else TextSecondary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Address & Hours
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.Place, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(16.dp))
                        Text(selectedSale.address, fontSize = 13.sp, color = TextSecondary)
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.Schedule, contentDescription = null, tint = AmberSecondary, modifier = Modifier.size(16.dp))
                        Text(selectedSale.hours, fontSize = 13.sp, color = TextSecondary)
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Payment Method Badges
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Payments:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextMuted)
                        selectedSale.payments.forEach { method ->
                            val (bg, txt) = when (method) {
                                "Cash" -> CashBadgeBg to CashBadgeText
                                "Venmo" -> VenmoBadgeBg to VenmoBadgeText
                                "Zelle" -> ZelleBadgeBg to ZelleBadgeText
                                else -> CanvasBg to TextSecondary
                            }
                            Surface(
                                color = bg,
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = method,
                                    color = txt,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Host Note Highlights
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = CanvasBg,
                        shape = RoundedCornerShape(12.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, BorderStroke)
                    ) {
                        Text(
                            text = selectedSale.highlights,
                            fontSize = 12.sp,
                            color = TextSecondary,
                            modifier = Modifier.padding(10.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Action Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onNavigateToRoute,
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp),
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                        ) {
                            Icon(Icons.Default.DirectionsCar, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Start Hop Route", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }

                        OutlinedButton(
                            onClick = onNavigateToPost,
                            modifier = Modifier.height(46.dp),
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
                            border = androidx.compose.foundation.BorderStroke(1.5.dp, BorderStroke)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, tint = EmeraldDark, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Post Sale", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CanvasRoads() {
    androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
        val roadColor = Color(0xFFFFFFFF)
        val roadOutline = Color(0xFFD6E4DC)

        // Road 1: Horizontal Main Ave
        drawRect(
            color = roadColor,
            topLeft = androidx.compose.ui.geometry.Offset(0f, size.height * 0.45f),
            size = androidx.compose.ui.geometry.Size(size.width, 42.dp.toPx())
        )
        // Road 2: Vertical Blvd
        drawRect(
            color = roadColor,
            topLeft = androidx.compose.ui.geometry.Offset(size.width * 0.5f - 20.dp.toPx(), 0f),
            size = androidx.compose.ui.geometry.Size(40.dp.toPx(), size.height)
        )
        // Road 3: Diagonal Crossing
        drawLine(
            color = roadColor,
            start = androidx.compose.ui.geometry.Offset(0f, size.height * 0.2f),
            end = androidx.compose.ui.geometry.Offset(size.width, size.height * 0.8f),
            strokeWidth = 28.dp.toPx()
        )
    }
}
