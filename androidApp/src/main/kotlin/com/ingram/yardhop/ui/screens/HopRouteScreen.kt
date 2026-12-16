package com.ingram.yardhop.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ingram.yardhop.location.LocationHelper
import com.ingram.yardhop.location.UserCoordinates
import com.ingram.yardhop.ui.state.SaleListing
import com.ingram.yardhop.ui.theme.*
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HopRouteScreen(
    sales: List<SaleListing>,
    savedIds: Set<String>,
    userLocation: UserCoordinates?,
    onOptimizeClicked: () -> Unit
) {
    val context = LocalContext.current
    var isOptimized by remember { mutableStateOf(false) }
    var savedOnlyMode by remember { mutableStateOf(false) }
    var visitedIds by remember { mutableStateOf(setOf<String>()) }

    val baseSales = remember(sales, savedIds, savedOnlyMode) {
        if (savedOnlyMode) sales.filter { savedIds.contains(it.id) } else sales
    }

    val orderedSales = remember(baseSales, userLocation, isOptimized) {
        if (isOptimized && userLocation != null) {
            baseSales.sortedBy {
                LocationHelper.distanceMiles(userLocation.latitude, userLocation.longitude, it.latitude, it.longitude)
            }
        } else {
            baseSales
        }
    }

    val totalMiles = remember(orderedSales, userLocation) {
        if (orderedSales.isEmpty()) 0.0
        else if (userLocation != null) {
            var dist = LocationHelper.distanceMiles(
                userLocation.latitude, userLocation.longitude,
                orderedSales.first().latitude, orderedSales.first().longitude
            )
            for (i in 0 until orderedSales.size - 1) {
                dist += LocationHelper.distanceMiles(
                    orderedSales[i].latitude, orderedSales[i].longitude,
                    orderedSales[i + 1].latitude, orderedSales[i + 1].longitude
                )
            }
            dist
        } else {
            3.2
        }
    }

    val visitedCount = orderedSales.count { visitedIds.contains(it.id) }

    Scaffold(
        contentWindowInsets = WindowInsets(0.dp),
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(0.dp),
                title = {
                    Column {
                        Text("My Weekend Hop Route", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                        Text(
                            String.format(
                                Locale.US,
                                "%s • %d Stops • %.1f mi total",
                                if (isOptimized) "⚡ Nearest-First" else "Custom Route",
                                orderedSales.size,
                                totalMiles
                            ),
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
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "Check out our garage sale Hop Route on YardHop! ${orderedSales.size} stops planned: https://garage-sales-3202d.web.app"
                            )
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
                            isOptimized = !isOptimized
                            if (isOptimized) onOptimizeClicked()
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
                            if (isOptimized) "Route Optimized by Distance ✓" else "Optimize Route Order ⚡",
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
            // Route source toggle: All Nearby vs Saved Only
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { savedOnlyMode = false },
                    color = if (!savedOnlyMode) EmeraldPrimary else SurfaceWhite,
                    border = if (!savedOnlyMode) null else androidx.compose.foundation.BorderStroke(1.dp, BorderStroke),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        "All Nearby (${sales.size})",
                        color = if (!savedOnlyMode) SurfaceWhite else TextSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { savedOnlyMode = true },
                    color = if (savedOnlyMode) EmeraldPrimary else SurfaceWhite,
                    border = if (savedOnlyMode) null else androidx.compose.foundation.BorderStroke(1.dp, BorderStroke),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        "Saved Only (${sales.count { savedIds.contains(it.id) }})",
                        color = if (savedOnlyMode) SurfaceWhite else TextSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }
            }

            // Progress Bar Card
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
                            Text("$visitedCount", color = SurfaceWhite, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Text("$visitedCount of ${orderedSales.size} stops visited", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                    Surface(color = EmeraldLight, shape = RoundedCornerShape(999.dp)) {
                        Text(
                            if (visitedCount == orderedSales.size && orderedSales.isNotEmpty()) "Tour Done!" else "Live Hop",
                            color = EmeraldDark,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            if (orderedSales.isEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                    shape = RoundedCornerShape(16.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, BorderStroke)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.BookmarkBorder, contentDescription = null, tint = TextMuted, modifier = Modifier.size(36.dp))
                        Text("No Saved Stops Yet", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text("Bookmark sales on the Explore map or switch to All Nearby.", fontSize = 12.sp, color = TextSecondary)
                    }
                }
            } else {
                val firstUnvisitedIdx = orderedSales.indexOfFirst { !visitedIds.contains(it.id) }
                orderedSales.forEachIndexed { index, sale ->
                    val isVisited = visitedIds.contains(sale.id)
                    val isNext = index == firstUnvisitedIdx
                    val distText = LocationHelper.formatDistance(userLocation, sale.latitude, sale.longitude)
                    RouteStopCard(
                        sale = sale,
                        index = index + 1,
                        isNext = isNext,
                        isVisited = isVisited,
                        distanceText = distText,
                        onToggleVisited = {
                            visitedIds = if (isVisited) visitedIds - sale.id else visitedIds + sale.id
                        },
                        onNavigate = {
                            val uri = Uri.parse("geo:${sale.latitude},${sale.longitude}?q=${sale.latitude},${sale.longitude}(${Uri.encode(sale.title)})")
                            context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun RouteStopCard(
    sale: SaleListing,
    index: Int,
    isNext: Boolean,
    isVisited: Boolean,
    distanceText: String,
    onToggleVisited: () -> Unit,
    onNavigate: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = if (isVisited) CanvasBg else SurfaceWhite),
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(
            if (isNext) 2.dp else 1.dp,
            if (isNext) EmeraldPrimary else BorderStroke
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = when {
                            isVisited -> TextMuted
                            isNext -> EmeraldPrimary
                            else -> AmberSecondary
                        },
                        modifier = Modifier.size(26.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isVisited) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = SurfaceWhite, modifier = Modifier.size(16.dp))
                            } else {
                                Text("$index", color = SurfaceWhite, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                    if (isNext) {
                        Surface(color = EmeraldLight, shape = RoundedCornerShape(999.dp)) {
                            Text(
                                "NEXT STOP • $distanceText",
                                color = EmeraldDark,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    } else {
                        Text(distanceText, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextSecondary)
                    }
                }

                TextButton(
                    onClick = onToggleVisited,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        if (isVisited) "Visited ✓" else "Mark Visited",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isVisited) EmeraldDark else TextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = sale.title,
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (isVisited) TextMuted else TextPrimary,
                textDecoration = if (isVisited) TextDecoration.LineThrough else TextDecoration.None
            )
            Spacer(modifier = Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(Icons.Default.Place, contentDescription = null, tint = EmeraldDark, modifier = Modifier.size(14.dp))
                Text(sale.address, fontSize = 13.sp, color = TextSecondary)
            }

            Spacer(modifier = Modifier.height(10.dp))

            Button(
                onClick = onNavigate,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp),
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isNext) EmeraldPrimary else CanvasBg,
                    contentColor = if (isNext) SurfaceWhite else TextPrimary
                )
            ) {
                Icon(Icons.Default.Navigation, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    if (isNext) "Navigate Turn-by-Turn" else "Open in Maps",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }
        }
    }
}
