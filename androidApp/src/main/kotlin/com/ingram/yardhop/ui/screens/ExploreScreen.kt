package com.ingram.yardhop.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import androidx.compose.ui.layout.ContentScale
import com.ingram.yardhop.location.LocationHelper
import com.ingram.yardhop.location.UserCoordinates
import com.ingram.yardhop.ui.components.InteractiveMapView
import com.ingram.yardhop.ui.state.SaleListing
import com.ingram.yardhop.ui.state.SaleListingLogic
import com.ingram.yardhop.ui.theme.*
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private enum class SheetState {
    EXPANDED,
    COLLAPSED,
    HIDDEN
}

private enum class ExploreViewMode {
    MAP,
    LIST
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
    onFocusSaleOnMap: (SaleListing) -> Unit,
    onToggleSave: (String) -> Unit,
    onReportSale: (SaleListing, String) -> Unit,
    onNavigateToRoute: () -> Unit,
    onNavigateToPost: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("All") }
    var viewMode by remember { mutableStateOf(ExploreViewMode.MAP) }
    var sortByNearest by remember { mutableStateOf(true) }
    var sheetState by remember { mutableStateOf(SheetState.EXPANDED) }
    var zoomDeltaTrigger by remember { mutableStateOf(0 to 0.0) }
    var salePendingReport by remember { mutableStateOf<SaleListing?>(null) }

    if (salePendingReport != null) {
        val target = salePendingReport!!
        val reasons = listOf("Wrong address or fake sale", "Sale already ended", "Prohibited items", "Spam or inappropriate")
        AlertDialog(
            onDismissRequest = { salePendingReport = null },
            icon = { Icon(Icons.Default.Flag, contentDescription = null, tint = AmberDark) },
            title = { Text("Report Listing", fontWeight = FontWeight.ExtraBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Why are you reporting \"${target.title}\"?", fontSize = 13.sp, color = TextSecondary)
                    reasons.forEach { reason ->
                        OutlinedButton(
                            onClick = {
                                salePendingReport = null
                                onReportSale(target, reason)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(reason, fontSize = 12.sp, color = TextPrimary)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { salePendingReport = null }) { Text("Cancel") }
            }
        )
    }

    // Continuous single-source-of-truth Y translation for the bottom sheet (0f = fully expanded)
    val sheetOffsetY = remember { Animatable(0f) }
    var fullSheetHeightPx by remember { mutableFloatStateOf(0f) }
    var peekHeaderHeightPx by remember { mutableFloatStateOf(0f) }
    var isDraggingSheet by remember { mutableStateOf(false) }

    val collapsedY = (fullSheetHeightPx - peekHeaderHeightPx).coerceAtLeast(0f)
    val hiddenY = (fullSheetHeightPx + with(density) { 24.dp.toPx() }).coerceAtLeast(collapsedY)

    fun targetYFor(state: SheetState): Float = when (state) {
        SheetState.EXPANDED -> 0f
        SheetState.COLLAPSED -> collapsedY
        SheetState.HIDDEN -> hiddenY
    }

    val sheetSpring = spring<Float>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow
    )

    fun animateSheetTo(target: SheetState) {
        sheetState = target
        scope.launch {
            sheetOffsetY.animateTo(targetYFor(target), animationSpec = sheetSpring)
        }
    }

    LaunchedEffect(fullSheetHeightPx, peekHeaderHeightPx) {
        if (!isDraggingSheet && fullSheetHeightPx > 0f && sheetState != SheetState.EXPANDED) {
            sheetOffsetY.snapTo(targetYFor(sheetState))
        }
    }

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

    val filteredSales = remember(sales, searchQuery, selectedFilter, sortByNearest, userLocation) {
        val filtered = SaleListingLogic.filterSales(sales, searchQuery, selectedFilter)
        SaleListingLogic.sortSales(filtered, userLocation, sortByNearest)
    }

    val selectedSale = filteredSales.firstOrNull { it.id == selectedSaleId }
        ?: filteredSales.firstOrNull()
        ?: sales.firstOrNull()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CanvasBg)
    ) {
        // 1. Top Search Bar, Map/List Switcher & Filter Chips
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
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        placeholder = {
                            Text(
                                "Search sales or items...",
                                fontSize = 13.sp,
                                color = TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = {
                            Icon(
                                Icons.Default.Search,
                                contentDescription = "Search",
                                tint = EmeraldPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(
                                        Icons.Default.Clear,
                                        contentDescription = "Clear search",
                                        tint = TextSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        },
                        shape = RoundedCornerShape(24.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = CanvasBg,
                            unfocusedContainerColor = CanvasBg,
                            unfocusedBorderColor = BorderStroke,
                            focusedBorderColor = EmeraldPrimary
                        ),
                        singleLine = true
                    )

                    // Segmented Map / List Toggle Pill
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = CanvasBg,
                        border = androidx.compose.foundation.BorderStroke(1.dp, BorderStroke)
                    ) {
                        Row(
                            modifier = Modifier.padding(3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ViewModePill(
                                label = "Map",
                                icon = Icons.Default.Map,
                                selected = viewMode == ExploreViewMode.MAP,
                                onClick = { viewMode = ExploreViewMode.MAP }
                            )
                            ViewModePill(
                                label = "List",
                                icon = Icons.Default.ViewList,
                                selected = viewMode == ExploreViewMode.LIST,
                                onClick = { viewMode = ExploreViewMode.LIST }
                            )
                        }
                    }
                }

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

        // 2. Content Area: Either Interactive Map View OR Rich List View
        if (viewMode == ExploreViewMode.LIST) {
            ExploreListView(
                sales = filteredSales,
                savedIds = savedIds,
                userLocation = userLocation,
                hasLocationPermission = hasLocationPermission,
                sortByNearest = sortByNearest,
                onToggleSort = { sortByNearest = !sortByNearest },
                onRequestLocationPermission = onRequestLocationPermission,
                onToggleSave = onToggleSave,
                onViewOnMap = { sale ->
                    onFocusSaleOnMap(sale)
                    viewMode = ExploreViewMode.MAP
                    animateSheetTo(SheetState.EXPANDED)
                },
                onDirections = { sale ->
                    val uri = Uri.parse(
                        "geo:${sale.latitude},${sale.longitude}?q=${sale.latitude},${sale.longitude}(${Uri.encode(sale.title)})"
                    )
                    context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                },
                onClearFilters = {
                    searchQuery = ""
                    selectedFilter = "All"
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )
        } else {
            // Map View with Floating Controls & Continuous Draggable Bottom Sheet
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
                        animateSheetTo(SheetState.EXPANDED)
                    },
                    onMapBackgroundTapped = {
                        if (sheetState == SheetState.EXPANDED) {
                            animateSheetTo(SheetState.COLLAPSED)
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
                androidx.compose.animation.AnimatedVisibility(
                    visible = selectedSale != null && sheetState == SheetState.HIDDEN && !isDraggingSheet,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 14.dp)
                        .zIndex(4f)
                ) {
                    if (selectedSale != null) {
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { animateSheetTo(SheetState.EXPANDED) },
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
                                Icon(
                                    Icons.Default.KeyboardArrowUp,
                                    contentDescription = "Show property",
                                    tint = EmeraldPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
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
                }

                // 3B. Continuous Zero-Flash Draggable Bottom Sheet
                if (selectedSale != null) {
                    val formattedDistance = LocationHelper.formatDistance(
                        userLocation,
                        selectedSale.latitude,
                        selectedSale.longitude
                    )
                    val dragThresholdPx = with(density) { 44.dp.toPx() }
                    val flickThresholdPx = with(density) { 10.dp.toPx() }

                    var lastDragDelta by remember { mutableFloatStateOf(0f) }
                    var dragStartOffset by remember { mutableFloatStateOf(0f) }

                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .zIndex(5f)
                            .fillMaxWidth()
                            .onSizeChanged { size ->
                                fullSheetHeightPx = size.height.toFloat()
                            }
                            .offset { IntOffset(0, sheetOffsetY.value.roundToInt()) }
                            .pointerInput(collapsedY, hiddenY) {
                                detectVerticalDragGestures(
                                    onDragStart = {
                                        isDraggingSheet = true
                                        lastDragDelta = 0f
                                        dragStartOffset = sheetOffsetY.value
                                        scope.launch { sheetOffsetY.stop() }
                                    },
                                    onVerticalDrag = { change, dragAmount ->
                                        change.consume()
                                        lastDragDelta = dragAmount
                                        val clamped = (sheetOffsetY.value + dragAmount).coerceIn(0f, hiddenY)
                                        scope.launch { sheetOffsetY.snapTo(clamped) }
                                    },
                                    onDragEnd = {
                                        isDraggingSheet = false
                                        val currentY = sheetOffsetY.value
                                        val totalMoved = currentY - dragStartOffset

                                        val nextState = when {
                                            lastDragDelta > flickThresholdPx -> {
                                                if (currentY > collapsedY + dragThresholdPx * 0.5f || sheetState == SheetState.COLLAPSED) {
                                                    SheetState.HIDDEN
                                                } else {
                                                    SheetState.COLLAPSED
                                                }
                                            }
                                            lastDragDelta < -flickThresholdPx -> {
                                                SheetState.EXPANDED
                                            }
                                            totalMoved > dragThresholdPx -> {
                                                val midCollapseHide = (collapsedY + hiddenY) / 2f
                                                if (currentY >= midCollapseHide) SheetState.HIDDEN else SheetState.COLLAPSED
                                            }
                                            totalMoved < -dragThresholdPx -> {
                                                SheetState.EXPANDED
                                            }
                                            else -> sheetState
                                        }

                                        animateSheetTo(nextState)
                                    },
                                    onDragCancel = {
                                        isDraggingSheet = false
                                        animateSheetTo(sheetState)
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
                                .padding(horizontal = 20.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onSizeChanged { size ->
                                        peekHeaderHeightPx = size.height.toFloat()
                                    }
                                    .padding(top = 10.dp, bottom = 10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            animateSheetTo(
                                                if (sheetState == SheetState.EXPANDED) SheetState.COLLAPSED else SheetState.EXPANDED
                                            )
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

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            animateSheetTo(
                                                if (sheetState == SheetState.EXPANDED) SheetState.COLLAPSED else SheetState.EXPANDED
                                            )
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
                                            animateSheetTo(
                                                if (sheetState == SheetState.EXPANDED) SheetState.COLLAPSED else SheetState.EXPANDED
                                            )
                                        }) {
                                            Icon(
                                                if (sheetState == SheetState.EXPANDED) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowUp,
                                                contentDescription = if (sheetState == SheetState.EXPANDED) "Collapse details" else "Expand details",
                                                tint = TextSecondary
                                            )
                                        }
                                    }
                                }
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 16.dp)
                            ) {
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
                                    Text(selectedSale.hours, fontSize = 13.sp, color = TextSecondary, modifier = Modifier.weight(1f))
                                    IconButton(
                                        onClick = { salePendingReport = selectedSale },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(Icons.Default.OutlinedFlag, contentDescription = "Report listing", tint = TextMuted, modifier = Modifier.size(16.dp))
                                    }
                                }

                                if (selectedSale.photoUrls.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        selectedSale.photoUrls.forEach { url ->
                                            AsyncImage(
                                                model = url,
                                                contentDescription = "Sale item photo",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(72.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(CanvasBg)
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                PaymentBadgesRow(selectedSale.payments)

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
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ViewModePill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        color = if (selected) EmeraldPrimary else CanvasBg,
        shape = RoundedCornerShape(20.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                icon,
                contentDescription = label,
                tint = if (selected) SurfaceWhite else TextSecondary,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = if (selected) SurfaceWhite else TextSecondary
            )
        }
    }
}

@Composable
private fun PaymentBadgesRow(payments: List<String>) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Payments:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextMuted)
        payments.forEach { method ->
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
}

@Composable
private fun ExploreListView(
    sales: List<SaleListing>,
    savedIds: Set<String>,
    userLocation: UserCoordinates?,
    hasLocationPermission: Boolean,
    sortByNearest: Boolean,
    onToggleSort: () -> Unit,
    onRequestLocationPermission: () -> Unit,
    onToggleSave: (String) -> Unit,
    onViewOnMap: (SaleListing) -> Unit,
    onDirections: (SaleListing) -> Unit,
    onClearFilters: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.background(CanvasBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${sales.size} Garage Sale${if (sales.size == 1) "" else "s"} Nearby",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = TextPrimary
                )

                if (!hasLocationPermission) {
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable(onClick = onRequestLocationPermission),
                        color = AmberLight,
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Default.MyLocation, contentDescription = null, tint = AmberDark, modifier = Modifier.size(14.dp))
                            Text("Enable GPS", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = AmberDark)
                        }
                    }
                } else {
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable(onClick = onToggleSort),
                        color = SurfaceWhite,
                        border = androidx.compose.foundation.BorderStroke(1.dp, BorderStroke),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Default.SwapVert, contentDescription = null, tint = EmeraldDark, modifier = Modifier.size(14.dp))
                            Text(
                                if (sortByNearest) "Sort: Nearest" else "Sort: Featured",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }
        }

        if (sales.isEmpty()) {
            item {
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
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.SearchOff, contentDescription = null, tint = TextMuted, modifier = Modifier.size(38.dp))
                        Text("No matching garage sales", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextPrimary)
                        Text("Try clearing your search or selecting a different category.", fontSize = 13.sp, color = TextSecondary)
                        Button(
                            onClick = onClearFilters,
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                        ) {
                            Text("Clear Filters", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else {
            items(sales, key = { it.id }) { sale ->
                val isBookmarked = savedIds.contains(sale.id)
                val formattedDistance = LocationHelper.formatDistance(userLocation, sale.latitude, sale.longitude)

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                    shape = RoundedCornerShape(16.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, BorderStroke)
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(color = EmeraldLight, shape = RoundedCornerShape(999.dp)) {
                                    Text(
                                        text = sale.status,
                                        color = EmeraldDark,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                Surface(color = AmberLight, shape = RoundedCornerShape(999.dp)) {
                                    Text(
                                        text = sale.tagPrice,
                                        color = AmberDark,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(formattedDistance, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = TextSecondary)
                                IconButton(
                                    onClick = { onToggleSave(sale.id) },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                        contentDescription = "Bookmark",
                                        tint = if (isBookmarked) AmberSecondary else TextSecondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = sale.title,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = TextPrimary
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.Place, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(15.dp))
                            Text(sale.address, fontSize = 13.sp, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.Schedule, contentDescription = null, tint = AmberSecondary, modifier = Modifier.size(15.dp))
                            Text(sale.hours, fontSize = 13.sp, color = TextSecondary)
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        PaymentBadgesRow(sale.payments)

                        Spacer(modifier = Modifier.height(8.dp))

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = CanvasBg,
                            shape = RoundedCornerShape(10.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, BorderStroke)
                        ) {
                            Text(
                                text = sale.highlights,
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
                            OutlinedButton(
                                onClick = { onViewOnMap(sale) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp),
                                shape = RoundedCornerShape(999.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
                                border = androidx.compose.foundation.BorderStroke(1.dp, BorderStroke)
                            ) {
                                Icon(Icons.Default.Map, contentDescription = null, tint = EmeraldDark, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Show on Map", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }

                            Button(
                                onClick = { onDirections(sale) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp),
                                shape = RoundedCornerShape(999.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                            ) {
                                Icon(Icons.Default.Navigation, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Directions", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}
