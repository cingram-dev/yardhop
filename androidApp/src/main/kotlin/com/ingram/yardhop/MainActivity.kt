package com.ingram.yardhop

import android.Manifest
import android.graphics.Color as AndroidColor
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.core.view.WindowCompat
import com.google.android.gms.ads.MobileAds
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.ingram.yardhop.ads.AdPlacement
import com.ingram.yardhop.data.AuthManager
import com.ingram.yardhop.data.AuthUser
import com.ingram.yardhop.data.FirestoreSaleRepository
import com.ingram.yardhop.location.LocationHelper
import com.ingram.yardhop.location.UserCoordinates
import com.ingram.yardhop.ui.ads.AndroidAdMobManager
import com.ingram.yardhop.ui.ads.BannerAdView
import com.ingram.yardhop.ui.screens.AccountScreen
import com.ingram.yardhop.ui.screens.ExploreScreen
import com.ingram.yardhop.ui.screens.HopRouteScreen
import com.ingram.yardhop.ui.screens.PostSaleScreen
import com.ingram.yardhop.ui.screens.SavedSalesScreen
import com.ingram.yardhop.ui.state.SaleListing
import com.ingram.yardhop.ui.state.SampleSalesFactory
import com.ingram.yardhop.ui.theme.*
import kotlinx.coroutines.launch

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
    HOP_ROUTE("Route", Icons.Filled.DirectionsCar, Icons.Outlined.DirectionsCar),
    POST_SALE("Post", Icons.Filled.AddCircle, Icons.Outlined.AddCircleOutline),
    SAVED("Saved", Icons.Filled.Bookmark, Icons.Outlined.BookmarkBorder),
    ACCOUNT("Account", Icons.Filled.Person, Icons.Outlined.Person)
}

@Composable
fun YardHopMainApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val authManager = remember { AuthManager() }
    val repository = remember { FirestoreSaleRepository() }
    val adMobManager = remember(context) { AndroidAdMobManager(context) }

    var selectedTab by remember { mutableStateOf(NavigationTab.EXPLORE) }
    var previousNonAuthTab by remember { mutableStateOf(NavigationTab.EXPLORE) }
    var editingSale by remember { mutableStateOf<SaleListing?>(null) }

    LaunchedEffect(selectedTab) {
        if (selectedTab != NavigationTab.ACCOUNT) {
            previousNonAuthTab = selectedTab
        }
    }

    // Auth state observed in real time from Firebase Auth
    val currentUser: AuthUser? by authManager.observeAuthState().collectAsState(initial = authManager.currentUser())

    LaunchedEffect(currentUser) {
        try {
            FirebaseCrashlytics.getInstance().setUserId(currentUser?.uid ?: "guest")
        } catch (_: Exception) {
        }
    }

    // Location & Permission State
    var hasLocationPermission by remember {
        mutableStateOf(LocationHelper.hasLocationPermission(context))
    }
    var userLocation by remember { mutableStateOf<UserCoordinates?>(null) }
    var cameraTarget by remember { mutableStateOf(SampleSalesFactory.DefaultCenter) }
    var hasAnchoredSamplesToGps by remember { mutableStateOf(false) }
    var recenterTrigger by remember { mutableStateOf(0) }

    // Live Firestore sales + sample neighborhood demos
    val liveFirestoreSales by repository.observeLiveSales().collectAsState(initial = emptyList())
    var sampleSales by remember { mutableStateOf(SampleSalesFactory.createAround(SampleSalesFactory.DefaultCenter)) }

    val allSales = remember(liveFirestoreSales, sampleSales) {
        liveFirestoreSales + sampleSales
    }

    var selectedSaleId by remember { mutableStateOf<String?>(null) }
    var localSavedIds by remember { mutableStateOf(setOf("demo-1")) }
    val cloudSavedIds by remember(currentUser?.uid) {
        val uid = currentUser?.uid
        if (uid != null) repository.observeBookmarks(uid) else kotlinx.coroutines.flow.flowOf(emptySet())
    }.collectAsState(initial = emptySet())

    val effectiveSavedIds = if (currentUser != null) cloudSavedIds else localSavedIds

    val refreshUserLocation = {
        LocationHelper.fetchCurrentLocation(
            context = context,
            onLocationReceived = { coords ->
                userLocation = coords
                cameraTarget = coords
                if (!hasAnchoredSamplesToGps) {
                    hasAnchoredSamplesToGps = true
                    sampleSales = SampleSalesFactory.createAround(coords)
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

    LaunchedEffect(Unit) {
        if (hasLocationPermission) {
            refreshUserLocation()
        } else {
            requestLocationPermission()
        }
    }

    val handleToggleSave: (String) -> Unit = { saleId ->
        val uid = currentUser?.uid
        val currentlySaved = effectiveSavedIds.contains(saleId)
        if (uid != null) {
            scope.launch {
                repository.setBookmark(uid, saleId, !currentlySaved)
            }
        } else {
            localSavedIds = if (currentlySaved) localSavedIds - saleId else localSavedIds + saleId
        }
    }

    val isShowingAuthScreen = selectedTab == NavigationTab.ACCOUNT && currentUser == null

    BackHandler(enabled = isShowingAuthScreen) {
        selectedTab = previousNonAuthTab
    }

    Scaffold(
        containerColor = if (isShowingAuthScreen) CanvasBg else SurfaceWhite,
        bottomBar = {
            if (!isShowingAuthScreen) {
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
                                onClick = {
                                    if (tab != NavigationTab.POST_SALE) editingSale = null
                                    if (tab != NavigationTab.ACCOUNT) previousNonAuthTab = tab
                                    selectedTab = tab
                                },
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
                                        fontSize = 10.sp,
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
                        sales = allSales,
                        selectedSaleId = selectedSaleId,
                        savedIds = effectiveSavedIds,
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
                        onToggleSave = handleToggleSave,
                        onReportSale = { sale, reason ->
                            val uid = currentUser?.uid
                            if (uid == null) {
                                Toast.makeText(context, "Sign in on Account tab to report listings.", Toast.LENGTH_SHORT).show()
                                selectedTab = NavigationTab.ACCOUNT
                            } else {
                                scope.launch {
                                    repository.reportSale(sale.id, uid, reason)
                                    Toast.makeText(context, "Report submitted. Thank you for keeping YardHop safe!", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        onNavigateToRoute = { selectedTab = NavigationTab.HOP_ROUTE },
                        onNavigateToPost = {
                            editingSale = null
                            selectedTab = NavigationTab.POST_SALE
                        }
                    )
                }
                NavigationTab.HOP_ROUTE -> {
                    HopRouteScreen(
                        sales = allSales,
                        savedIds = effectiveSavedIds,
                        userLocation = userLocation,
                        onOptimizeClicked = {
                            adMobManager.showInterstitial(AdPlacement.OPTIMIZE_ROUTE_INTERSTITIAL) {}
                        }
                    )
                }
                NavigationTab.POST_SALE -> {
                    PostSaleScreen(
                        currentUser = currentUser,
                        editingSale = editingSale,
                        repository = repository,
                        userLocation = userLocation,
                        hasLocationPermission = hasLocationPermission,
                        onRequestLocationPermission = requestLocationPermission,
                        onRequireSignIn = { selectedTab = NavigationTab.ACCOUNT },
                        onDismiss = {
                            editingSale = null
                            selectedTab = NavigationTab.EXPLORE
                        },
                        onSalePublished = { newSale ->
                            editingSale = null
                            selectedSaleId = newSale.id
                            cameraTarget = UserCoordinates(newSale.latitude, newSale.longitude)
                            recenterTrigger += 1
                            adMobManager.showInterstitial(AdPlacement.POST_SALE_INTERSTITIAL) {
                                selectedTab = NavigationTab.EXPLORE
                            }
                        }
                    )
                }
                NavigationTab.SAVED -> {
                    SavedSalesScreen(
                        sales = allSales,
                        savedIds = effectiveSavedIds,
                        userLocation = userLocation,
                        onToggleSave = handleToggleSave,
                        onSelectOnMap = { sale ->
                            selectedSaleId = sale.id
                            cameraTarget = UserCoordinates(sale.latitude, sale.longitude)
                            recenterTrigger += 1
                            selectedTab = NavigationTab.EXPLORE
                        },
                        onNavigateToRoute = { selectedTab = NavigationTab.HOP_ROUTE }
                    )
                }
                NavigationTab.ACCOUNT -> {
                    val mySales = remember(liveFirestoreSales, currentUser?.uid) {
                        val uid = currentUser?.uid
                        if (uid != null) liveFirestoreSales.filter { it.hostUserId == uid } else emptyList()
                    }
                    AccountScreen(
                        currentUser = currentUser,
                        mySales = mySales,
                        authManager = authManager,
                        repository = repository,
                        onEditSale = { sale ->
                            editingSale = sale
                            selectedTab = NavigationTab.POST_SALE
                        },
                        onDeleteSale = { sale ->
                            scope.launch {
                                repository.deleteSale(sale.id)
                                Toast.makeText(context, "Listing deleted.", Toast.LENGTH_SHORT).show()
                            }
                        },
                        onBoostSale = { sale ->
                            adMobManager.showRewarded(
                                placement = AdPlacement.BOOST_SALE_REWARDED,
                                onRewardEarned = { _, _ ->
                                    scope.launch {
                                        repository.boostSale(sale.id, durationHours = 2)
                                        Toast.makeText(context, "⭐ Pin boosted to the top for 2 hours!", Toast.LENGTH_LONG).show()
                                    }
                                },
                                onAdDismissed = {}
                            )
                        },
                        onNavigateToPost = {
                            editingSale = null
                            selectedTab = NavigationTab.POST_SALE
                        },
                        onDismissAuth = {
                            selectedTab = previousNonAuthTab
                        }
                    )
                }
            }
        }
    }
}
