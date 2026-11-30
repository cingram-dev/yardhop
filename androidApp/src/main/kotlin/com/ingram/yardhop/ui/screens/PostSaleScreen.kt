package com.ingram.yardhop.ui.screens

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ingram.yardhop.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostSaleScreen(
    onDismiss: () -> Unit,
    onSalePublished: () -> Unit
) {
    var title by remember { mutableStateOf("The Henderson Multi-Family Lawn Bonanza") }
    var address by remember { mutableStateOf("742 Evergreen Terrace (Driveway & Lawn)") }
    var earlyBirds by remember { mutableStateOf(true) }
    var venmoHandle by remember { mutableStateOf("@hendersale") }
    var hostNote by remember { mutableStateOf("Free cold lemonade for early birds! Also offering bulk deals on records.") }

    var selectedCategories by remember {
        mutableStateOf(setOf("🪑 Furniture", "🔧 Tools & Hardware", "🧸 Baby & Toys", "👕 Vintage & Clothes", "🏺 Antiques"))
    }

    var cashAccepted by remember { mutableStateOf(true) }
    var venmoAccepted by remember { mutableStateOf(true) }
    var zelleAccepted by remember { mutableStateOf(true) }

    var showSuccessDialog by remember { mutableStateOf(false) }

    if (showSuccessDialog) {
        AlertDialog(
            onDismissRequest = {
                showSuccessDialog = false
                onSalePublished()
            },
            icon = {
                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(48.dp))
            },
            title = {
                Text("Sale Published! 🎉", fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
            },
            text = {
                Text("Your garage sale is now live on the YardHop neighborhood map! Nearby shoppers have been notified.", fontSize = 14.sp)
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSuccessDialog = false
                        onSalePublished()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                ) {
                    Text("View on Map")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Post a Garage Sale", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text("Step 1 of 3: Details & Time", fontSize = 12.sp, color = TextMuted)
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
                        onClick = { showSuccessDialog = true },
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
            // Neighborhood reach banner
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

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Sat, Jun 14", "Sun, Jun 15", "+ Add Friday").forEachIndexed { idx, day ->
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (idx < 2) EmeraldPrimary else CanvasBg,
                                border = if (idx < 2) null else androidx.compose.foundation.BorderStroke(1.dp, BorderStroke)
                            ) {
                                Text(
                                    text = day,
                                    color = if (idx < 2) SurfaceWhite else TextSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Hours: 8:00 AM – 2:00 PM", fontSize = 13.sp, color = TextSecondary)
                        Surface(color = CanvasBg, shape = RoundedCornerShape(8.dp), border = androidx.compose.foundation.BorderStroke(1.dp, BorderStroke)) {
                            Text("Morning Preset", fontSize = 11.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                        }
                    }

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

            // Section 3: Location
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, BorderStroke)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Location *", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        modifier = Modifier.fillMaxWidth(),
                        leadingIcon = { Icon(Icons.Default.Place, contentDescription = null, tint = EmeraldPrimary) },
                        shape = RoundedCornerShape(12.dp)
                    )
                    Text("📍 Exact driveway & lawn entrance shown on map", fontSize = 11.sp, color = TextMuted)
                }
            }

            // Section 4: What are you selling?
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
                    Text("Select all categories that apply:", fontSize = 12.sp, color = TextMuted)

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
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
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
                            label = { Text("Venmo Handle") },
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
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(80.dp),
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
