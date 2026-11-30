package com.ingram.yardhop.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ingram.yardhop.ui.theme.*

data class HopStop(
    val step: Int,
    val title: String,
    val address: String,
    val eta: String,
    val distance: String,
    val highlights: List<String>,
    val status: String,
    val isNext: Boolean = false,
    val isVisited: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HopRouteScreen() {
    val context = LocalContext.current
    var isOptimized by remember { mutableStateOf(false) }

    var stops by remember {
        mutableStateOf(
            listOf(
                HopStop(
                    step = 1,
                    title = "The Henderson Lawn Bonanza",
                    address = "742 Evergreen Terrace",
                    eta = "Now (8:00 AM)",
                    distance = "0.4 mi away",
                    highlights = listOf("Vinyl & Audio ($15-$40)", "MCM Furniture", "Free Lemonade"),
                    status = "Open Now",
                    isNext = true
                ),
                HopStop(
                    step = 2,
                    title = "Sunnyvale Multi-Family Garage Sale",
                    address = "104 Sunnyvale Way",
                    eta = "9:15 AM ETA",
                    distance = "0.8 mi from Stop 1",
                    highlights = listOf("Kids Toys ($1-$10)", "Power Tools", "Bikes"),
                    status = "Opens in 25m"
                ),
                HopStop(
                    step = 3,
                    title = "Antique Estate Liquidation",
                    address = "88 Willow Creek Rd",
                    eta = "10:00 AM ETA",
                    distance = "0.9 mi from Stop 2",
                    highlights = listOf("Vintage Porcelain", "Estate Jewelry", "Rare Books"),
                    status = "Early Bird Queue"
                ),
                HopStop(
                    step = 4,
                    title = "Curb Alert & Moving Clearance",
                    address = "12 Maple Ave",
                    eta = "11:00 AM ETA",
                    distance = "0.4 mi from Stop 3",
                    highlights = listOf("Free Items Bin on Lawn", "Potted Plants", "Kitchenware"),
                    status = "Closes 1:00 PM"
                )
            )
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("My Weekend Hop Route", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                        Text(
                            if (isOptimized) "⚡ Optimized Order • 4 Stops • 2.6 mi • 1h 25m" else "Saturday Route • 4 Stops • 3.2 mi • Est. 1h 45m",
                            fontSize = 11.sp,
                            color = if (isOptimized) EmeraldDark else TextSecondary,
                            fontWeight = if (isOptimized) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                },
                actions = {
                    IconButton(onClick = {
                        val shareIntent = Intent().apply {
                            action = Intent.ACTION_SEND
                            putExtra(Intent.EXTRA_TEXT, "Check out our Saturday garage sale Hop Route on YardHop! 4 stops planned in Sunnyvale: https://garage-sales-3202d.web.app")
                            type = "text/plain"
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Share Hop Route"))
                    }) {
                        Icon(Icons.Default.Share, contentDescription = "Share", tint = EmeraldPrimary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceWhite)
            )
        },
        bottomBar = {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = SurfaceWhite,
                shadowElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            isOptimized = true
                            stops = stops.reversed() // simulate route re-order
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isOptimized) AmberSecondary else EmeraldPrimary
                        )
                    ) {
                        Icon(Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            if (isOptimized) "Route Optimized ✓" else "Optimize Route Order ⚡",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(CanvasBg)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Stepper progress indicator
            Surface(
                color = SurfaceWhite,
                shape = RoundedCornerShape(12.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, BorderStroke)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(EmeraldPrimary),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("1", color = SurfaceWhite, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Text("Stop 1 of 4 • On Schedule (+2m)", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                    Surface(color = EmeraldLight, shape = RoundedCornerShape(999.dp)) {
                        Text("Live Hop", color = EmeraldDark, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                    }
                }
            }

            // Route Stop Cards
            stops.forEachIndexed { index, stop ->
                RouteStopCard(
                    stop = stop,
                    index = index + 1,
                    onNavigate = {
                        val gmmIntentUri = Uri.parse("geo:0,0?q=${Uri.encode(stop.address)}")
                        val mapIntent = Intent(Intent.ACTION_VIEW, gmmIntentUri)
                        context.startActivity(mapIntent)
                    }
                )
            }
        }
    }
}

@Composable
fun RouteStopCard(
    stop: HopStop,
    index: Int,
    onNavigate: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(
            if (stop.isNext) 2.dp else 1.dp,
            if (stop.isNext) EmeraldPrimary else BorderStroke
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Header badge row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = if (stop.isNext) EmeraldPrimary else AmberSecondary,
                        modifier = Modifier.size(26.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "$index",
                                color = SurfaceWhite,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                    if (stop.isNext) {
                        Surface(color = EmeraldLight, shape = RoundedCornerShape(999.dp)) {
                            Text(
                                "NEXT STOP • ${stop.distance}",
                                color = EmeraldDark,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    } else {
                        Text(stop.eta, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextSecondary)
                    }
                }

                Surface(color = CanvasBg, shape = RoundedCornerShape(999.dp)) {
                    Text(
                        stop.status,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextSecondary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Title & Address
            Text(
                text = stop.title,
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(Icons.Default.Place, contentDescription = null, tint = EmeraldDark, modifier = Modifier.size(14.dp))
                Text(stop.address, fontSize = 13.sp, color = TextSecondary)
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Highlights
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                stop.highlights.take(2).forEach { item ->
                    Surface(
                        color = CanvasBg,
                        shape = RoundedCornerShape(6.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, BorderStroke)
                    ) {
                        Text(
                            item,
                            fontSize = 11.sp,
                            color = TextSecondary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            if (stop.isNext) {
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = onNavigate,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp),
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                ) {
                    Icon(Icons.Default.Navigation, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Navigate Turn-by-Turn", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }
    }
}
