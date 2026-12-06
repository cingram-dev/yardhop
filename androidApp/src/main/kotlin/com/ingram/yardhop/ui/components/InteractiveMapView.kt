package com.ingram.yardhop.ui.components

import android.content.Context
import android.graphics.*
import android.graphics.drawable.BitmapDrawable
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.widget.FrameLayout
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.ingram.yardhop.location.UserCoordinates
import com.ingram.yardhop.ui.state.SaleListing
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay
import java.io.File

@Composable
fun InteractiveMapView(
    sales: List<SaleListing>,
    selectedSaleId: String?,
    cameraTarget: UserCoordinates,
    recenterTrigger: Int,
    zoomDeltaTrigger: Pair<Int, Double>,
    hasLocationPermission: Boolean,
    onSaleSelected: (SaleListing) -> Unit,
    onMapBackgroundTapped: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val mapViewRef = remember { mutableStateOf<MapView?>(null) }
    val myLocationOverlayRef = remember { mutableStateOf<MyLocationNewOverlay?>(null) }
    val lastRecenterTrigger = remember { mutableStateOf(0) }
    val lastZoomTrigger = remember { mutableStateOf(0) }
    val lastOverlaySignature = remember { mutableStateOf<Triple<List<SaleListing>, String?, Boolean>?>(null) }

    val latestOnSaleSelected by rememberUpdatedState(onSaleSelected)
    val latestOnMapBackgroundTapped by rememberUpdatedState(onMapBackgroundTapped)

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    mapViewRef.value?.onResume()
                    if (hasLocationPermission) {
                        myLocationOverlayRef.value?.enableMyLocation()
                    }
                }
                Lifecycle.Event.ON_PAUSE -> {
                    myLocationOverlayRef.value?.disableMyLocation()
                    mapViewRef.value?.onPause()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            myLocationOverlayRef.value?.disableMyLocation()
            mapViewRef.value?.onDetach()
        }
    }

    AndroidView(
        modifier = modifier.clipToBounds(),
        factory = { ctx ->
            val cfg = Configuration.getInstance()
            cfg.userAgentValue = "YardHop/${ctx.packageName}"
            val basePath = File(ctx.cacheDir, "osmdroid")
            val tileCache = File(basePath, "tiles")
            if (!tileCache.exists()) tileCache.mkdirs()
            cfg.osmdroidBasePath = basePath
            cfg.osmdroidTileCache = tileCache

            // Wrap MapView in a strictly clipped FrameLayout so panned tiles NEVER bleed over top/bottom Compose bars
            FrameLayout(ctx).apply {
                clipChildren = true
                clipToPadding = true
                outlineProvider = ViewOutlineProvider.BOUNDS
                clipToOutline = true

                val map = MapView(ctx).apply {
                    layoutParams = FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    clipChildren = true
                    clipToPadding = true
                    setTileSource(TileSourceFactory.MAPNIK)
                    setMultiTouchControls(true)
                    isTilesScaledToDpi = true
                    zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
                    minZoomLevel = 4.0
                    maxZoomLevel = 20.0
                    controller.setZoom(14.5)
                    controller.setCenter(GeoPoint(cameraTarget.latitude, cameraTarget.longitude))
                }
                addView(map)
                mapViewRef.value = map
            }
        },
        update = { container ->
            val mapView = mapViewRef.value ?: return@AndroidView

            // 1. Handle recenter requests (GPS fix arrived or "Near Me" button tapped)
            if (recenterTrigger != lastRecenterTrigger.value) {
                lastRecenterTrigger.value = recenterTrigger
                mapView.controller.animateTo(
                    GeoPoint(cameraTarget.latitude, cameraTarget.longitude),
                    15.0,
                    500L
                )
            }

            // 2. Handle explicit zoom +/- button taps
            if (zoomDeltaTrigger.first != lastZoomTrigger.value) {
                lastZoomTrigger.value = zoomDeltaTrigger.first
                val nextZoom = (mapView.zoomLevelDouble + zoomDeltaTrigger.second).coerceIn(4.0, 20.0)
                mapView.controller.zoomTo(nextZoom, 250L)
            }

            // 3. Only rebuild overlays when sales, selected pin, or location permission actually changes
            //    (prevents map flicker/popping during sheet drags or unrelated UI recompositions)
            val currentSignature = Triple(sales, selectedSaleId, hasLocationPermission)
            if (lastOverlaySignature.value != currentSignature) {
                lastOverlaySignature.value = currentSignature

                if (hasLocationPermission && myLocationOverlayRef.value == null) {
                    val blueDot = createBlueLocationDotBitmap(context)
                    val locationOverlay = MyLocationNewOverlay(GpsMyLocationProvider(context), mapView).apply {
                        setPersonIcon(blueDot)
                        setDirectionIcon(blueDot)
                        setPersonAnchor(0.5f, 0.5f)
                        setDirectionAnchor(0.5f, 0.5f)
                        enableMyLocation()
                        isDrawAccuracyEnabled = true
                    }
                    myLocationOverlayRef.value = locationOverlay
                } else if (!hasLocationPermission && myLocationOverlayRef.value != null) {
                    myLocationOverlayRef.value?.disableMyLocation()
                    myLocationOverlayRef.value = null
                }

                mapView.overlays.clear()

                mapView.overlays.add(
                    MapEventsOverlay(object : MapEventsReceiver {
                        override fun singleTapConfirmedHelper(p: GeoPoint?): Boolean {
                            latestOnMapBackgroundTapped()
                            return false
                        }

                        override fun longPressHelper(p: GeoPoint?): Boolean = false
                    })
                )

                myLocationOverlayRef.value?.let { overlay ->
                    mapView.overlays.add(overlay)
                }

                sales.forEach { sale ->
                    val isSelected = sale.id == selectedSaleId
                    val marker = Marker(mapView).apply {
                        position = GeoPoint(sale.latitude, sale.longitude)
                        title = sale.title
                        snippet = sale.tagPrice
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                        icon = createPriceTagDrawable(context, sale.tagPrice, isSelected)
                        setOnMarkerClickListener { _, _ ->
                            latestOnSaleSelected(sale)
                            mapView.controller.animateTo(
                                GeoPoint(sale.latitude, sale.longitude),
                                mapView.zoomLevelDouble.coerceAtLeast(15.0),
                                400L
                            )
                            true
                        }
                    }
                    mapView.overlays.add(marker)
                }

                mapView.invalidate()
            }
        }
    )
}

private fun createPriceTagDrawable(
    context: Context,
    label: String,
    isSelected: Boolean
): BitmapDrawable {
    val density = context.resources.displayMetrics.density
    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = (if (isSelected) 13f else 11.5f) * density
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    val textBounds = Rect()
    textPaint.getTextBounds(label, 0, label.length, textBounds)

    val horizPad = 12f * density
    val vertPad = 7f * density
    val pointerHeight = 7f * density
    val shadowPad = 4f * density

    val pillWidth = textBounds.width() + horizPad * 2
    val pillHeight = textBounds.height() + vertPad * 2

    val totalWidth = (pillWidth + shadowPad * 2).toInt().coerceAtLeast(1)
    val totalHeight = (pillHeight + pointerHeight + shadowPad * 2).toInt().coerceAtLeast(1)

    val bitmap = Bitmap.createBitmap(totalWidth, totalHeight, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (isSelected) Color.parseColor("#10B981") else Color.parseColor("#F59E0B")
        style = Paint.Style.FILL
        setShadowLayer(3f * density, 0f, 2f * density, Color.argb(90, 15, 23, 42))
    }

    val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = (if (isSelected) 2.5f else 1.5f) * density
    }

    val rect = RectF(shadowPad, shadowPad, shadowPad + pillWidth, shadowPad + pillHeight)
    val radius = pillHeight / 2f

    canvas.drawRoundRect(rect, radius, radius, fillPaint)
    canvas.drawRoundRect(rect, radius, radius, strokePaint)

    val centerX = totalWidth / 2f
    val pointerPath = Path().apply {
        moveTo(centerX - 6f * density, rect.bottom - 1f * density)
        lineTo(centerX + 6f * density, rect.bottom - 1f * density)
        lineTo(centerX, rect.bottom + pointerHeight)
        close()
    }
    canvas.drawPath(pointerPath, fillPaint)

    val textX = rect.left + (rect.width() - textBounds.width()) / 2f - textBounds.left
    val textY = rect.top + (rect.height() + textBounds.height()) / 2f - textBounds.bottom
    canvas.drawText(label, textX, textY, textPaint)

    return BitmapDrawable(context.resources, bitmap)
}

private fun createBlueLocationDotBitmap(context: Context): Bitmap {
    val density = context.resources.displayMetrics.density
    val sizePx = (36f * density).toInt().coerceAtLeast(36)
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val center = sizePx / 2f

    val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(60, 37, 99, 235)
        style = Paint.Style.FILL
    }
    canvas.drawCircle(center, center, 16f * density, haloPaint)

    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.FILL
        setShadowLayer(2.5f * density, 0f, 1f * density, Color.argb(95, 15, 23, 42))
    }
    canvas.drawCircle(center, center, 9.5f * density, borderPaint)

    val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#2563EB")
        style = Paint.Style.FILL
    }
    canvas.drawCircle(center, center, 6.8f * density, dotPaint)

    return bitmap
}
