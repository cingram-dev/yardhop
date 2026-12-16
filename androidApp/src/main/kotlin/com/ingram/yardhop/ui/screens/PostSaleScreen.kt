package com.ingram.yardhop.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.ingram.yardhop.data.AuthUser
import com.ingram.yardhop.data.FirestoreSaleRepository
import com.ingram.yardhop.location.LocationHelper
import com.ingram.yardhop.location.UserCoordinates
import com.ingram.yardhop.ui.state.SaleListing
import com.ingram.yardhop.ui.state.SampleSalesFactory
import com.ingram.yardhop.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostSaleScreen(
    currentUser: AuthUser?,
    editingSale: SaleListing?,
    repository: FirestoreSaleRepository,
    userLocation: UserCoordinates?,
    hasLocationPermission: Boolean,
    onRequestLocationPermission: () -> Unit,
    onRequireSignIn: () -> Unit,
    onDismiss: () -> Unit,
    onSalePublished: (SaleListing) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var title by remember(editingSale) { mutableStateOf(editingSale?.title ?: "") }
    var address by remember(editingSale) { mutableStateOf(editingSale?.address ?: "") }
    var selectedDayOption by remember(editingSale) { mutableStateOf("This Saturday") }
    var selectedTimePreset by remember(editingSale) { mutableStateOf("8:00 AM – 2:00 PM") }
    var earlyBirds by remember(editingSale) { mutableStateOf(true) }
    var venmoHandle by remember(editingSale) { mutableStateOf("") }
    var hostNote by remember(editingSale) { mutableStateOf(editingSale?.highlights ?: "") }
    var tagPrice by remember(editingSale) { mutableStateOf(editingSale?.tagPrice ?: "Yard Sale") }
    var isLocatingAddress by remember { mutableStateOf(false) }
    var isPublishing by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    var selectedPhotoUris by remember(editingSale) { mutableStateOf<List<Uri>>(emptyList()) }
    var existingPhotoUrls by remember(editingSale) { mutableStateOf(editingSale?.photoUrls ?: emptyList()) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 4)
    ) { uris ->
        if (uris.isNotEmpty()) {
            selectedPhotoUris = (selectedPhotoUris + uris).distinct().take(4)
        }
    }

    var selectedCategories by remember(editingSale) {
        mutableStateOf(
            if (editingSale != null && editingSale.categories.isNotEmpty()) {
                editingSale.categories.toSet()
            } else {
                setOf("Furniture", "Tools & Hardware")
            }
        )
    }

    var cashAccepted by remember(editingSale) { mutableStateOf(editingSale?.payments?.contains("Cash") ?: true) }
    var venmoAccepted by remember(editingSale) { mutableStateOf(editingSale?.payments?.contains("Venmo") ?: true) }
    var zelleAccepted by remember(editingSale) { mutableStateOf(editingSale?.payments?.contains("Zelle") ?: false) }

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
                Text(
                    if (editingSale != null) "Listing Updated! ✓" else "Sale Published! 🎉",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 20.sp
                )
            },
            text = {
                Text(
                    "Your garage sale is live in the cloud and visible on the YardHop map for nearby neighbors.",
                    fontSize = 14.sp
                )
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

    val dayOptions = listOf("Today", "Tomorrow", "This Saturday", "This Sunday")
    val timePresets = listOf("8:00 AM – 2:00 PM", "8:00 AM – 5:00 PM", "9:00 AM – 3:00 PM", "12:00 PM – 5:00 PM")

    fun computeExpirationMillis(dayChoice: String): Pair<Long, Long> {
        val cal = Calendar.getInstance()
        when (dayChoice) {
            "Today" -> Unit
            "Tomorrow" -> cal.add(Calendar.DAY_OF_YEAR, 1)
            "This Saturday" -> {
                val diff = (Calendar.SATURDAY - cal.get(Calendar.DAY_OF_WEEK) + 7) % 7
                cal.add(Calendar.DAY_OF_YEAR, diff)
            }
            "This Sunday" -> {
                val diff = (Calendar.SUNDAY - cal.get(Calendar.DAY_OF_WEEK) + 7) % 7
                cal.add(Calendar.DAY_OF_YEAR, if (diff == 0) 0 else diff)
            }
        }
        cal.set(Calendar.HOUR_OF_DAY, 8)
        cal.set(Calendar.MINUTE, 0)
        val startMs = cal.timeInMillis
        cal.set(Calendar.HOUR_OF_DAY, 20)
        val endMs = cal.timeInMillis
        return startMs to endMs
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0.dp),
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(0.dp),
                title = {
                    Column {
                        Text(
                            if (editingSale != null) "Edit Garage Sale" else "Post a Garage Sale",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                        Text("Live cloud sync • Auto-expires when done", fontSize = 12.sp, color = TextMuted)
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
                        enabled = !isPublishing,
                        onClick = {
                            if (currentUser == null) {
                                onRequireSignIn()
                                return@Button
                            }
                            if (title.isBlank()) {
                                errorMsg = "Please enter a catchy title for your garage sale."
                                return@Button
                            }
                            errorMsg = null
                            isPublishing = true
                            scope.launch {
                                val saleId = editingSale?.id ?: UUID.randomUUID().toString()
                                val resolvedCoords = if (address.isNotBlank()) {
                                    withContext(Dispatchers.IO) {
                                        LocationHelper.geocodeAddress(context, address)
                                    }
                                } else {
                                    null
                                } ?: userLocation ?: SampleSalesFactory.DefaultCenter

                                val uploadedUrls = withContext(Dispatchers.IO) {
                                    repository.uploadSalePhotos(context, saleId, selectedPhotoUris)
                                }

                                val payments = buildList {
                                    if (cashAccepted) add("Cash")
                                    if (venmoAccepted) add("Venmo")
                                    if (zelleAccepted) add("Zelle")
                                }.ifEmpty { listOf("Cash") }

                                val (startMs, endMs) = computeExpirationMillis(selectedDayOption)
                                val hoursDisplay = "$selectedDayOption • $selectedTimePreset"
                                val dayTag = if (selectedDayOption == "Today") "Today" else "This Weekend"

                                val newListing = SaleListing(
                                    id = saleId,
                                    title = title.trim(),
                                    address = address.ifBlank { "Current GPS Location" },
                                    hours = hoursDisplay,
                                    status = if (selectedDayOption == "Today") "Open Now" else selectedDayOption,
                                    categories = (selectedCategories + dayTag).toList(),
                                    highlights = hostNote.ifBlank {
                                        if (earlyBirds) "Early birds welcome! Great neighborhood deals."
                                        else "Stop by for great weekend finds!"
                                    },
                                    tagPrice = tagPrice.ifBlank { "Yard Sale" },
                                    payments = payments,
                                    latitude = resolvedCoords.latitude,
                                    longitude = resolvedCoords.longitude,
                                    hostUserId = currentUser.uid,
                                    hostName = currentUser.displayName,
                                    photoUrls = existingPhotoUrls + uploadedUrls,
                                    startDateMillis = startMs,
                                    endDateMillis = endMs,
                                    boostedUntilMillis = editingSale?.boostedUntilMillis ?: 0L,
                                    isUserPosted = true,
                                    isSampleDemo = false
                                )

                                val saveRes = repository.saveSale(newListing)
                                isPublishing = false
                                saveRes.onSuccess {
                                    publishedSale = newListing
                                }.onFailure { err ->
                                    errorMsg = err.localizedMessage ?: "Failed to save sale. Check your connection."
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                    ) {
                        if (isPublishing) {
                            CircularProgressIndicator(color = SurfaceWhite, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                        } else {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                when {
                                    currentUser == null -> "Sign In to Publish (Free)"
                                    editingSale != null -> "Save Changes ✓"
                                    else -> "Publish Sale (Free) ✨"
                                },
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        }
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (currentUser == null) {
                Surface(
                    color = AmberLight,
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, AmberSecondary)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onRequireSignIn() }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "Sign in required to publish live listings",
                            color = AmberDark,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text("Sign In →", color = AmberDark, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            } else {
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
                            "Posting as ${currentUser.displayName} • Reaches local shoppers instantly!",
                            color = EmeraldDark,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            errorMsg?.let { err ->
                Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(12.dp)) {
                    Text(err, color = MaterialTheme.colorScheme.onErrorContainer, fontSize = 12.sp, modifier = Modifier.padding(12.dp))
                }
            }

            // Section 1: Sale Title & Map Pin Tag
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, BorderStroke)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Sale Title *", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        placeholder = { Text("e.g., Saturday Morning Multi-Family Sale") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )
                    OutlinedTextField(
                        value = tagPrice,
                        onValueChange = { tagPrice = it.take(16) },
                        label = { Text("Map Pin Label (short)") },
                        placeholder = { Text("e.g., $1–$20 Deals, Tools, FREE Bin") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }

            // Section 2: Real Date & Hours Selector (with auto-expiration)
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, BorderStroke)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Sale Day & Hours (Auto-Expires)", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        dayOptions.forEach { day ->
                            val selected = selectedDayOption == day
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable { selectedDayOption = day },
                                color = if (selected) EmeraldPrimary else CanvasBg,
                                border = if (selected) null else androidx.compose.foundation.BorderStroke(1.dp, BorderStroke),
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    day,
                                    color = if (selected) SurfaceWhite else TextSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        timePresets.forEach { preset ->
                            val selected = selectedTimePreset == preset
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable { selectedTimePreset = preset },
                                color = if (selected) EmeraldLight else CanvasBg,
                                border = androidx.compose.foundation.BorderStroke(1.dp, if (selected) EmeraldPrimary else BorderStroke),
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    preset,
                                    color = if (selected) EmeraldDark else TextSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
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
                                        onLocationUnavailable = { isLocatingAddress = false }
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
                }
            }

            // Section 4: Photo Uploads
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, BorderStroke)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Item Photos (Optional)", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        TextButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        ) {
                            Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add Photos", color = EmeraldDark, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }

                    if (existingPhotoUrls.isEmpty() && selectedPhotoUris.isEmpty()) {
                        Text(
                            "Sales with photos of furniture, tools, or vintage finds get 3x more stops!",
                            fontSize = 12.sp,
                            color = TextMuted
                        )
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            existingPhotoUrls.forEach { url ->
                                PhotoPreviewThumb(model = url) {
                                    existingPhotoUrls = existingPhotoUrls - url
                                }
                            }
                            selectedPhotoUris.forEach { uri ->
                                PhotoPreviewThumb(model = uri) {
                                    selectedPhotoUris = selectedPhotoUris - uri
                                }
                            }
                        }
                    }
                }
            }

            // Section 5: Categories
            val categories = listOf(
                "Furniture", "Tools & Hardware", "Baby & Toys",
                "Vintage & Clothes", "Antiques", "Books", "Plants", "Multi-Family"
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
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                        border = androidx.compose.foundation.BorderStroke(1.dp, if (isSelected) EmeraldPrimary else BorderStroke),
                                        shape = RoundedCornerShape(999.dp)
                                    ) {
                                        Box(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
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

            // Section 6: Accepted Payment Methods
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, BorderStroke)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Accepted Payment Methods", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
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

            // Section 7: Host Note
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
private fun PhotoPreviewThumb(model: Any, onRemove: () -> Unit) {
    Box(modifier = Modifier.size(84.dp)) {
        AsyncImage(
            model = model,
            contentDescription = "Sale photo",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(12.dp))
                .background(CanvasBg)
        )
        Surface(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(4.dp)
                .size(22.dp)
                .clip(CircleShape)
                .clickable(onClick = onRemove),
            color = TextPrimary.copy(alpha = 0.75f),
            shape = CircleShape
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Close, contentDescription = "Remove", tint = SurfaceWhite, modifier = Modifier.size(14.dp))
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
