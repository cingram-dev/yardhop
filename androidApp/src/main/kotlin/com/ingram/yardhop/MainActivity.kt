package com.ingram.yardhop

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ingram.yardhop.ui.ads.BannerAdView
import com.ingram.yardhop.ui.screens.ExploreScreen
import com.ingram.yardhop.ui.screens.HopRouteScreen
import com.ingram.yardhop.ui.screens.PostSaleScreen
import com.ingram.yardhop.ui.screens.SavedSalesScreen
import com.ingram.yardhop.ui.theme.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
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
    var selectedTab by remember { mutableStateOf(NavigationTab.EXPLORE) }

    Scaffold(
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceWhite)
            ) {
                // Docked AdMob Banner
                BannerAdView(modifier = Modifier.fillMaxWidth())

                // Navigation Bar
                NavigationBar(
                    containerColor = SurfaceWhite,
                    tonalElevation = 8.dp
                ) {
                    NavigationTab.values().forEach { tab ->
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
                        onNavigateToRoute = { selectedTab = NavigationTab.HOP_ROUTE },
                        onNavigateToPost = { selectedTab = NavigationTab.POST_SALE }
                    )
                }
                NavigationTab.HOP_ROUTE -> {
                    HopRouteScreen()
                }
                NavigationTab.POST_SALE -> {
                    PostSaleScreen(
                        onDismiss = { selectedTab = NavigationTab.EXPLORE },
                        onSalePublished = { selectedTab = NavigationTab.EXPLORE }
                    )
                }
                NavigationTab.SAVED -> {
                    SavedSalesScreen(
                        onNavigateToRoute = { selectedTab = NavigationTab.HOP_ROUTE }
                    )
                }
            }
        }
    }
}
