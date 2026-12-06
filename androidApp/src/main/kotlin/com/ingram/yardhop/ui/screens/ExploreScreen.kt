package com.ingram.yardhop.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.ingram.yardhop.location.LocationHelper
import com.ingram.yardhop.location.UserCoordinates
import com.ingram.yardhop.ui.components.InteractiveMapView
import com.ingram.yardhop.ui.state.SaleListing
import com.ingram.yardhop.ui.theme.*
import kotlin.math.roundToInt

private enum class SheetState {
    EXPANDED,
    COLLAPSED,
    HIDDEN
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExploreScreen(
    sales: List<SaleListing>,
    selectedSaleId: String?,
    savedIds: Set<String>,
    userLocation: UserCoordinates?,
    cameraTarget: UserCoordinates,
    hasLocationPermission: Boolean,
    recenterTrigger: Int,
    onRequestLocationPermission: () -> Unit,
    onRecenterOnUser: () -> Unit,
    onSaleSelected: (SaleListing) -> Unit,
    onToggleSave: (String) -> Unit,
    onNavigateToRoute: () -> Unit,
    onNavigateToPost: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("All") }
    var sheetState by remember { mutableStateOf(SheetState.EXPANDED) }
    var dragOffsetPx by remember { mutableFloatStateOf(0f) }
    var zoomDeltaTrigger by remember { mutableStateOf(0 to 0.0) }

    val density = LocalDensity.current
    val collapseThresholdPx = with(density) { 56.dp.toPx() }
    val dismissThresholdPx = with(density) { 150.dp.toPx() }
    val expandThresholdPx = with(density) { -40.dp.toPx() }

    val filterOptions = listOf(
        "All",
        "Today",
        "This Weekend",
        "Tools",
        "Vintage",
        "Furniture",
        "Multi-Family",
        "Under $10"
    )

    val filteredSales = remember(sales, searchQuery, selectedFilter) {
        sales.filter { sale ->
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

    val selectedSale = filteredSales.firstOrNull { it.id == selectedSaleId }
        ?: filteredSales.firstOrNull()
        ?: sales.firstOrNull()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CanvasBg)
    ) {
        // 1. Top Search Bar & Filter Chips — strictly layered above the map with zIndex(10f)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .zIndex(10f),
            color = SurfaceWhite,
            shadowElevation = 4.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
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
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(
                                    Icons.Default.Clear,
                                    contentDescription = "Clear search",
                                    tint = TextSecondary
                                )
                            }
                        }
                    },
                    shape = RoundedCornerShape(25.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = CanvasBg,
                        unfocusedContainerColor = CanvasBg,
                        unfocusedBorderColor = BorderStroke,
                        focusedBorderColor = EmeraldPrimary
                    ),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    filterOptions.forEach { filter ->
                        val isSelected = selectedFilter == filter
                        val label = if (filter == "All") "All (${sales.size})" else filter
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { selectedFilter = filter },
                            color = if (isSelected) EmeraldPrimary else SurfaceWhite,
                            border = if (isSelected) null else androidx.compose.foundation.BorderStroke(1.dp, BorderStroke),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = label,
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

        // 2. Clipped Map Area with Floating Controls & Draggable Bottom Sheet Overlay
        //    Because the sheet floats over the map Box, the MapView NEVER resizes or flickers!
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clipToBounds()
                .zIndex(0f)
        ) {
            InteractiveMapView(
                sales = filteredSales,
                selectedSaleId = selectedSale?.id,
                cameraTarget = cameraTarget,
                recenterTrigger = recenterTrigger,
                zoomDeltaTrigger = zoomDeltaTrigger,
                hasLocationPermission = hasLocationPermission,
                onSaleSelected = { sale ->
                    onSaleSelected(sale)
                    dragOffsetPx = 0f
                    sheetState = SheetState.EXPANDED
                },
                onMapBackgroundTapped = {
                    if (sheetState == SheetState.EXPANDED) {
                        sheetState = SheetState.COLLAPSED
                    }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .clipToBounds()
            )

            // Location Permission Prompt Banner (shown whenever location isn't granted yet)
            if (!hasLocationPermission) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                        .zIndex(4f)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { onRequestLocationPermission() },
                    color = AmberSecondary,
                    shadowElevation = 6.dp,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Default.LocationOff,
                            contentDescription = "Enable Location",
                            tint = SurfaceWhite,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            "Enable Location",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = SurfaceWhite
                        )
                    }
                }
            }

            // Floating Map Controls: Near Me + Zoom In / Out
            Column(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
                    .zIndex(4f),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .clickable {
                            if (hasLocationPermission) {
                                onRecenterOnUser()
                            } else {
                                onRequestLocationPermission()
                            }
                        },
                    shape = RoundedCornerShape(20.dp),
                    color = SurfaceWhite.copy(alpha = 0.96f),
                    shadowElevation = 6.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            Icons.Default.MyLocation,
                            contentDescription = "Center on my location",
                            tint = EmeraldDark,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            if (hasLocationPermission) "Near Me" else "Locate Me",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SurfaceWhite.copy(alpha = 0.96f),
                    shadowElevation = 6.dp
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        IconButton(
                            onClick = { zoomDeltaTrigger = (zoomDeltaTrigger.first + 1) to 1.0 },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Zoom in", tint = TextPrimary)
                        }
                        HorizontalDivider(modifier = Modifier.width(24.dp), color = BorderStroke)
                        IconButton(
                            onClick = { zoomDeltaTrigger = (zoomDeltaTrigger.first + 1) to -1.0 },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(Icons.Default.Remove, contentDescription = "Zoom out", tint = TextPrimary)
                        }
                    }
                }
            }

            // 3A. Floating "Show Sale" Pill when the Bottom Sheet is swiped completely away
            if (selectedSale != null && sheetState == SheetState.HIDDEN) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 14.dp)
                        .zIndex(5f)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable {
                            dragOffsetPx = 0f
                            sheetState = SheetState.EXPANDED
                        },
                    color = SurfaceWhite,
                    shadowElevation = 8.dp,
                    border = androidx.compose.foundation.BorderStroke(1.dp, BorderStroke),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Show property", tint = EmeraldPrimary, modifier = Modifier.size(18.dp))
                        Text(
                            selectedSale.title,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 220.dp)
                        )
                    }
                }
            }

            // 3B. Draggable Floating Bottom Sheet for Selected Property
            androidx.compose.animation.AnimatedVisibility(
                visible = selectedSale != null && sheetState != SheetState.HIDDEN,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .zIndex(5f)
            ) {
                if (selectedSale != null) {
                    val formattedDistance = LocationHelper.formatDistance(
                        userLocation,
                        selectedSale.latitude,
                        selectedSale.longitude
                    )

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .offset { IntOffset(0, dragOffsetPx.roundToInt().coerceAtLeast(0)) }
                            .pointerInput(sheetState) {
                                detectVerticalDragGestures(
                                    onDragEnd = {
                                        when (sheetState) {
                                            SheetState.EXPANDED -> {
                                                if (dragOffsetPx > dismissThresholdPx) {
                                                    sheetState = SheetState.HIDDEN
                                                } else if (dragOffsetPx > collapseThresholdPx) {
                                                    sheetState = SheetState.COLLAPSED
                                                }
                                            }
                                            SheetState.COLLAPSED -> {
                                                if (dragOffsetPx > collapseThresholdPx) {
                                                    sheetState = SheetState.HIDDEN
                                                } else if (dragOffsetPx < expandThresholdPx) {
                                                    sheetState = SheetState.EXPANDED
                                                }
                                            }
                                            SheetState.HIDDEN -> Unit
                                        }
                                        dragOffsetPx = 0f
                                    },
                                    onDragCancel = {
                                        dragOffsetPx = 0f
                                    },
                                    onVerticalDrag = { change, dragAmount ->
                                        change.consume()
                                        val nextOffset = dragOffsetPx + dragAmount
                                        dragOffsetPx = if (sheetState == SheetState.EXPANDED) {
                                            nextOffset.coerceAtLeast(0f)
                                        } else {
                                            nextOffset.coerceIn(-120f, 260f)
                                        }
                                    }
                                )
                            }
                            .shadow(16.dp, shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)),
                        color = SurfaceWhite,
                        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 10.dp)
                        ) {
                            // Wide Tappable & Draggable Handle Area
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        sheetState = if (sheetState == SheetState.EXPANDED) {
                                            SheetState.COLLAPSED
                                        } else {
                                            SheetState.EXPANDED
                                        }
                                    }
                                    .padding(vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(44.dp)
                                        .height(5.dp)
                                        .clip(CircleShape)
                                        .background(TextMuted.copy(alpha = 0.55f))
                                )
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            // Compact Title & Status Row
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        sheetState = if (sheetState == SheetState.EXPANDED) {
                                            SheetState.COLLAPSED
                                        } else {
                                            SheetState.EXPANDED
                                        }
                                    },
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = selectedSale.title,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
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
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                        Text("•", color = TextMuted)
                                        Text(
                                            text = formattedDistance,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = TextSecondary
                                        )
                                    }
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    val isBookmarked = savedIds.contains(selectedSale.id)
                                    IconButton(onClick = { onToggleSave(selectedSale.id) }) {
                                        Icon(
                                            if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                            contentDescription = "Bookmark",
                                            tint = if (isBookmarked) AmberSecondary else TextSecondary
                                        )
                                    }
                                    IconButton(onClick = {
                                        sheetState = if (sheetState == SheetState.EXPANDED) {
                                            SheetState.COLLAPSED
                                        } else {
                                            SheetState.EXPANDED
                                        }
                                    }) {
                                        Icon(
                                            if (sheetState == SheetState.EXPANDED) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowUp,
                                            contentDescription = if (sheetState == SheetState.EXPANDED) "Collapse details" else "Expand details",
                                            tint = TextSecondary
                                        )
                                    }
                                }
                            }

                            // Expandable Details Body
                            AnimatedVisibility(
                                visible = sheetState == SheetState.EXPANDED,
                                enter = expandVertically() + fadeIn(),
                                exit = shrinkVertically() + fadeOut()
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Spacer(modifier = Modifier.height(8.dp))

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Default.Place, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(16.dp))
                                        Text(selectedSale.address, fontSize = 13.sp, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }

                                    Spacer(modifier = Modifier.height(4.dp))

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Default.Schedule, contentDescription = null, tint = AmberSecondary, modifier = Modifier.size(16.dp))
                                        Text(selectedSale.hours, fontSize = 13.sp, color = TextSecondary)
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))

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

                                    Spacer(modifier = Modifier.height(10.dp))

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

                                    Spacer(modifier = Modifier.height(12.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Button(
                                            onClick = onNavigateToRoute,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(44.dp),
                                            shape = RoundedCornerShape(999.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                                        ) {
                                            Icon(Icons.Default.DirectionsCar, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Start Hop Route", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        }

                                        OutlinedButton(
                                            onClick = onNavigateToPost,
                                            modifier = Modifier.height(44.dp),
                                            shape = RoundedCornerShape(999.dp),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
                                            border = androidx.compose.foundation.BorderStroke(1.5.dp, BorderStroke)
                                        ) {
                                            Icon(Icons.Default.Add, contentDescription = null, tint = EmeraldDark, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Post Sale", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(6.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
