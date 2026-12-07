package com.ingram.yardhop.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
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
import com.ingram.yardhop.location.LocationHelper
import com.ingram.yardhop.location.UserCoordinates
import com.ingram.yardhop.ui.state.SaleListing
import com.ingram.yardhop.ui.state.SampleSalesFactory
import com.ingram.yardhop.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostSaleScreen(
    userLocation: UserCoordinates?,
    hasLocationPermission: Boolean,
    onRequestLocationPermission: () -> Unit,
    onDismiss: () -> Unit,
    onSalePublished: (SaleListing) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var title by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var hours by remember { mutableStateOf("Sat 8:00 AM – 2:00 PM") }
    var earlyBirds by remember { mutableStateOf(true) }
    var venmoHandle by remember { mutableStateOf("") }
    var hostNote by remember { mutableStateOf("") }
    var isLocatingAddress by remember { mutableStateOf(false) }

    var selectedCategories by remember {
        mutableStateOf(setOf("🪑 Furniture", "🔧 Tools & Hardware"))
    }

    var cashAccepted by remember { mutableStateOf(true) }
    var venmoAccepted by remember { mutableStateOf(true) }
    var zelleAccepted by remember { mutableStateOf(false) }

    var publishedSale by remember { mutableStateOf<SaleListing?>(null) }

    if (publishedSale != null) {
        AlertDialog(
            onDismissRequest = {
                val sale = publishedSale!!
                publishedSale = null
                onSalePublished(sale)
            },
            icon = {
                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(48.dp))
            },
            title = {
                Text("Sale Published! 🎉", fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
            },
            text = {
                Text("Your garage sale pin is now live on the YardHop map! Tap below to view it on the map.", fontSize = 14.sp)
            },
            confirmButton = {
                Button(
                    onClick = {
                        val sale = publishedSale!!
                        publishedSale = null
                        onSalePublished(sale)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                ) {
                    Text("View on Map")
                }
            }
        )
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0.dp),
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(0.dp),
                title = {
                    Column {
                        Text("Post a Garage Sale", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text("Pin your sale live on the map", fontSize = 12.sp, color = TextMuted)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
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
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = {
                            scope.launch {
                                val resolvedCoords = if (address.isNotBlank()) {
                                    withContext(Dispatchers.IO) {
                                        LocationHelper.geocodeAddress(context, address)
                                    }
                                } else {
                                    null
                                } ?: userLocation ?: SampleSalesFactory.DefaultCenter

                                val payments = buildList {
                                    if (cashAccepted) add("Cash")
                                    if (venmoAccepted) add("Venmo")
                                    if (zelleAccepted) add("Zelle")
                                }.ifEmpty { listOf("Cash") }

                                val cleanCategories = selectedCategories.map { it.substringAfter(" ") } + listOf("Today")

                                publishedSale = SaleListing(
                                    id = UUID.randomUUID().toString(),
                                    title = title.ifBlank { "Neighborhood Yard Sale" },
                                    address = address.ifBlank { "Current GPS Location" },
                                    hours = hours,
                                    status = "Open Now",
                                    categories = cleanCategories,
                                    highlights = hostNote.ifBlank {
                                        if (earlyBirds) "Early birds welcome! Great neighborhood deals."
                                        else "Stop by for great weekend finds!"
                                    },
                                    tagPrice = "NEW Sale",
                                    payments = payments,
                                    latitude = resolvedCoords.latitude,
                                    longitude = resolvedCoords.longitude,
                                    isUserPosted = true
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Publish Sale (Free) ✨", fontWeight = FontWeight.Bold, fontSize = 15.sp)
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                color = EmeraldLight,
                shape = RoundedCornerShape(12.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFB4EBD5))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("🏡", fontSize = 16.sp)
                    Text(
                        "Reach 320+ neighborhood shoppers within 2 miles!",
                        color = EmeraldDark,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Section 1: Sale Title
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, BorderStroke)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Sale Title *", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        placeholder = { Text("e.g., Saturday Morning Lawn Sale") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )
                    Text("💡 Catchy titles get 2.4x more visitors!", fontSize = 11.sp, color = AmberDark)
                }
            }

            // Section 2: Dates & Operating Hours
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, BorderStroke)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Dates & Operating Hours", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    OutlinedTextField(
                        value = hours,
                        onValueChange = { hours = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Early birds welcome", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            Text("Allows serious collectors to arrive 30m early", fontSize = 11.sp, color = TextMuted)
                        }
                        Switch(
                            checked = earlyBirds,
                            onCheckedChange = { earlyBirds = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = SurfaceWhite, checkedTrackColor = EmeraldPrimary)
                        )
                    }
                }
            }

            // Section 3: Location with Real GPS Auto-Fill
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, BorderStroke)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Location *", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        TextButton(
                            onClick = {
                                if (!hasLocationPermission) {
                                    onRequestLocationPermission()
                                } else {
                                    isLocatingAddress = true
                                    LocationHelper.fetchCurrentLocation(
                                        context = context,
                                        onLocationReceived = { coords ->
                                            scope.launch {
                                                val resolved = withContext(Dispatchers.IO) {
                                                    LocationHelper.reverseGeocode(context, coords.latitude, coords.longitude)
                                                }
                                                address = resolved ?: "${String.format("%.4f", coords.latitude)}, ${String.format("%.4f", coords.longitude)}"
                                                isLocatingAddress = false
                                            }
                                        },
                                        onLocationUnavailable = {
                                            isLocatingAddress = false
                                        }
                                    )
                                }
                            }
                        ) {
                            Icon(Icons.Default.MyLocation, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                if (isLocatingAddress) "Locating..." else "Use My Location",
                                color = EmeraldDark,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }

                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        placeholder = { Text("Enter street address or tap Use My Location") },
                        modifier = Modifier.fillMaxWidth(),
                        leadingIcon = { Icon(Icons.Default.Place, contentDescription = null, tint = EmeraldPrimary) },
                        shape = RoundedCornerShape(12.dp)
                    )
                    Text("📍 Your pin will drop directly onto the live interactive map", fontSize = 11.sp, color = TextMuted)
                }
            }

            // Section 4: Categories
            val categories = listOf(
                "🪑 Furniture", "🔧 Tools & Hardware", "🧸 Baby & Toys",
                "👕 Vintage & Clothes", "🏺 Antiques", "📚 Books", "🪴 Plants", "🚴 Bikes"
            )
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, BorderStroke)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("What are you selling?", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        categories.chunked(2).forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowItems.forEach { cat ->
                                    val isSelected = selectedCategories.contains(cat)
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(999.dp))
                                            .clickable {
                                                selectedCategories = if (isSelected) selectedCategories - cat else selectedCategories + cat
                                            },
                                        color = if (isSelected) EmeraldLight else CanvasBg,
                                        border = androidx.compose.foundation.BorderStroke(
                                            1.dp,
                                            if (isSelected) EmeraldPrimary else BorderStroke
                                        ),
                                        shape = RoundedCornerShape(999.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                cat,
                                                fontSize = 12.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isSelected) EmeraldDark else TextSecondary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Section 5: Accepted Payment Methods
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, BorderStroke)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Accepted Payment Methods", fontWeight = FontWeight.Bold, fontSize = 14.sp)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PaymentToggleChip("💵 Cash", cashAccepted) { cashAccepted = !cashAccepted }
                        PaymentToggleChip("📱 Venmo", venmoAccepted) { venmoAccepted = !venmoAccepted }
                        PaymentToggleChip("💳 Zelle", zelleAccepted) { zelleAccepted = !zelleAccepted }
                    }

                    if (venmoAccepted) {
                        OutlinedTextField(
                            value = venmoHandle,
                            onValueChange = { venmoHandle = it },
                            label = { Text("Venmo Handle (Optional)") },
                            placeholder = { Text("@yourhandle") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                }
            }

            // Section 6: Host Perks & Notes
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, BorderStroke)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Host Note & Perks", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    OutlinedTextField(
                        value = hostNote,
                        onValueChange = { hostNote = it },
                        placeholder = { Text("Highlight key items, parking tips, or bundle deals...") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(84.dp),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun RowScope.PaymentToggleChip(label: String, checked: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick),
        color = if (checked) EmeraldLight else CanvasBg,
        border = androidx.compose.foundation.BorderStroke(1.5.dp, if (checked) EmeraldPrimary else BorderStroke),
        shape = RoundedCornerShape(999.dp)
    ) {
        Box(
            modifier = Modifier.padding(vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                label,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = if (checked) EmeraldDark else TextSecondary
            )
        }
    }
}
