package com.ingram.yardhop

import android.Manifest
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.WindowCompat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.android.gms.ads.MobileAds
import com.ingram.yardhop.location.LocationHelper
import com.ingram.yardhop.location.UserCoordinates
import com.ingram.yardhop.ui.ads.BannerAdView
import com.ingram.yardhop.ui.screens.ExploreScreen
import com.ingram.yardhop.ui.screens.HopRouteScreen
import com.ingram.yardhop.ui.screens.PostSaleScreen
import com.ingram.yardhop.ui.screens.SavedSalesScreen
import com.ingram.yardhop.ui.state.SaleListing
import com.ingram.yardhop.ui.state.SampleSalesFactory
import com.ingram.yardhop.ui.theme.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                scrim = AndroidColor.WHITE,
                darkScrim = AndroidColor.WHITE
            ),
            navigationBarStyle = SystemBarStyle.light(
                scrim = AndroidColor.WHITE,
                darkScrim = AndroidColor.WHITE
            )
        )
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = true
            isAppearanceLightNavigationBars = true
        }
        MobileAds.initialize(this) {}
        setContent {
            YardHopTheme {
                YardHopMainApp()
            }
        }
    }
}

enum class NavigationTab(
    val title: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    EXPLORE("Explore", Icons.Filled.Map, Icons.Outlined.Map),
    HOP_ROUTE("Hop Route", Icons.Filled.DirectionsCar, Icons.Outlined.DirectionsCar),
    POST_SALE("Post Sale", Icons.Filled.AddCircle, Icons.Outlined.AddCircleOutline),
    SAVED("Saved", Icons.Filled.Bookmark, Icons.Outlined.BookmarkBorder)
}

@Composable
fun YardHopMainApp() {
    val context = LocalContext.current
    var selectedTab by remember { mutableStateOf(NavigationTab.EXPLORE) }

    // Location & Permission State
    var hasLocationPermission by remember {
        mutableStateOf(LocationHelper.hasLocationPermission(context))
    }
    var userLocation by remember { mutableStateOf<UserCoordinates?>(null) }
    var cameraTarget by remember { mutableStateOf(SampleSalesFactory.DefaultCenter) }
    var hasAnchoredSamplesToGps by remember { mutableStateOf(false) }
    var recenterTrigger by remember { mutableStateOf(0) }

    // Shared Sales & Bookmarks State
    var sales by remember { mutableStateOf(SampleSalesFactory.createAround(SampleSalesFactory.DefaultCenter)) }
    var selectedSaleId by remember { mutableStateOf<String?>(sales.firstOrNull()?.id) }
    var savedIds by remember { mutableStateOf(setOf("1", "2")) }

    val refreshUserLocation = {
        LocationHelper.fetchCurrentLocation(
            context = context,
            onLocationReceived = { coords ->
                userLocation = coords
                cameraTarget = coords
                if (!hasAnchoredSamplesToGps) {
                    hasAnchoredSamplesToGps = true
                    val userPosted = sales.filter { it.isUserPosted }
                    sales = userPosted + SampleSalesFactory.createAround(coords)
                    if (selectedSaleId == null) {
                        selectedSaleId = sales.firstOrNull()?.id
                    }
                }
                recenterTrigger += 1
            }
        )
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        hasLocationPermission = granted
        if (granted) {
            refreshUserLocation()
        }
    }

    val requestLocationPermission = {
        locationPermissionLauncher.launch(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
        )
    }

    // Automatically request location permission on first launch, or fetch GPS immediately if already granted
    LaunchedEffect(Unit) {
        if (hasLocationPermission) {
            refreshUserLocation()
        } else {
            requestLocationPermission()
        }
    }

    Scaffold(
        containerColor = SurfaceWhite,
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceWhite)
            ) {
                BannerAdView(modifier = Modifier.fillMaxWidth())

                NavigationBar(
                    containerColor = SurfaceWhite,
                    tonalElevation = 8.dp
                ) {
                    NavigationTab.entries.forEach { tab ->
                        val isSelected = selectedTab == tab
                        NavigationBarItem(
                            selected = isSelected,
                            onClick = { selectedTab = tab },
                            icon = {
                                Icon(
                                    if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.title,
                                    tint = if (isSelected) EmeraldPrimary else TextSecondary
                                )
                            },
                            label = {
                                Text(
                                    tab.title,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) EmeraldPrimary else TextSecondary
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                indicatorColor = EmeraldLight
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                NavigationTab.EXPLORE -> {
                    ExploreScreen(
                        sales = sales,
                        selectedSaleId = selectedSaleId,
                        savedIds = savedIds,
                        userLocation = userLocation,
                        cameraTarget = cameraTarget,
                        hasLocationPermission = hasLocationPermission,
                        recenterTrigger = recenterTrigger,
                        onRequestLocationPermission = requestLocationPermission,
                        onRecenterOnUser = refreshUserLocation,
                        onSaleSelected = { sale -> selectedSaleId = sale.id },
                        onFocusSaleOnMap = { sale ->
                            selectedSaleId = sale.id
                            cameraTarget = UserCoordinates(sale.latitude, sale.longitude)
                            recenterTrigger += 1
                        },
                        onToggleSave = { id ->
                            savedIds = if (savedIds.contains(id)) savedIds - id else savedIds + id
                        },
                        onNavigateToRoute = { selectedTab = NavigationTab.HOP_ROUTE },
                        onNavigateToPost = { selectedTab = NavigationTab.POST_SALE }
                    )
                }
                NavigationTab.HOP_ROUTE -> {
                    HopRouteScreen(
                        sales = sales,
                        userLocation = userLocation
                    )
                }
                NavigationTab.POST_SALE -> {
                    PostSaleScreen(
                        userLocation = userLocation,
                        hasLocationPermission = hasLocationPermission,
                        onRequestLocationPermission = requestLocationPermission,
                        onDismiss = { selectedTab = NavigationTab.EXPLORE },
                        onSalePublished = { newSale: SaleListing ->
                            sales = listOf(newSale) + sales
                            selectedSaleId = newSale.id
                            cameraTarget = UserCoordinates(newSale.latitude, newSale.longitude)
                            recenterTrigger += 1
                            selectedTab = NavigationTab.EXPLORE
                        }
                    )
                }
                NavigationTab.SAVED -> {
                    SavedSalesScreen(
                        sales = sales,
                        savedIds = savedIds,
                        userLocation = userLocation,
                        onToggleSave = { id ->
                            savedIds = if (savedIds.contains(id)) savedIds - id else savedIds + id
                        },
                        onSelectOnMap = { sale ->
                            selectedSaleId = sale.id
                            cameraTarget = UserCoordinates(sale.latitude, sale.longitude)
                            recenterTrigger += 1
                            selectedTab = NavigationTab.EXPLORE
                        },
                        onNavigateToRoute = { selectedTab = NavigationTab.HOP_ROUTE }
                    )
                }
            }
        }
    }
}
