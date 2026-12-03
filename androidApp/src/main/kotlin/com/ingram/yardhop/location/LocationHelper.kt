package com.ingram.yardhop.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import java.util.Locale
import kotlin.math.*

data class UserCoordinates(
    val latitude: Double,
    val longitude: Double
)

object LocationHelper {

    fun hasLocationPermission(context: Context): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    @SuppressLint("MissingPermission")
    fun fetchCurrentLocation(
        context: Context,
        onLocationReceived: (UserCoordinates) -> Unit,
        onLocationUnavailable: () -> Unit = {}
    ) {
        if (!hasLocationPermission(context)) {
            onLocationUnavailable()
            return
        }

        val fusedClient = LocationServices.getFusedLocationProviderClient(context)

        // Try immediate last known location first for instant responsiveness, then refresh with active GPS fix
        var deliveredAny = false
        fusedClient.lastLocation
            .addOnSuccessListener { lastLoc: Location? ->
                if (lastLoc != null) {
                    deliveredAny = true
                    onLocationReceived(UserCoordinates(lastLoc.latitude, lastLoc.longitude))
                }
            }

        val cancellationTokenSource = CancellationTokenSource()
        fusedClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cancellationTokenSource.token)
            .addOnSuccessListener { currentLoc: Location? ->
                if (currentLoc != null) {
                    deliveredAny = true
                    onLocationReceived(UserCoordinates(currentLoc.latitude, currentLoc.longitude))
                } else if (!deliveredAny) {
                    val fallback = getLocationManagerFallback(context)
                    if (fallback != null) {
                        onLocationReceived(fallback)
                    } else {
                        onLocationUnavailable()
                    }
                }
            }
            .addOnFailureListener {
                if (!deliveredAny) {
                    val fallback = getLocationManagerFallback(context)
                    if (fallback != null) {
                        onLocationReceived(fallback)
                    } else {
                        onLocationUnavailable()
                    }
                }
            }
    }

    @SuppressLint("MissingPermission")
    private fun getLocationManagerFallback(context: Context): UserCoordinates? {
        return try {
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
            val providers = listOf(
                LocationManager.GPS_PROVIDER,
                LocationManager.NETWORK_PROVIDER,
                LocationManager.PASSIVE_PROVIDER
            )
            for (provider in providers) {
                val loc = lm.getLastKnownLocation(provider)
                if (loc != null) {
                    return UserCoordinates(loc.latitude, loc.longitude)
                }
            }
            null
        } catch (_: Exception) {
            null
        }
    }

    @Suppress("DEPRECATION")
    fun reverseGeocode(context: Context, lat: Double, lon: Double): String? {
        return try {
            val geocoder = Geocoder(context, Locale.getDefault())
            val addresses = geocoder.getFromLocation(lat, lon, 1)
            val addr = addresses?.firstOrNull() ?: return null
            addr.getAddressLine(0) ?: listOfNotNull(
                addr.subThoroughfare,
                addr.thoroughfare,
                addr.locality,
                addr.adminArea
            ).joinToString(" ").ifBlank { null }
        } catch (_: Exception) {
            null
        }
    }

    @Suppress("DEPRECATION")
    fun geocodeAddress(context: Context, query: String): UserCoordinates? {
        return try {
            val geocoder = Geocoder(context, Locale.getDefault())
            val results = geocoder.getFromLocationName(query, 1)
            val addr = results?.firstOrNull() ?: return null
            UserCoordinates(addr.latitude, addr.longitude)
        } catch (_: Exception) {
            null
        }
    }

    fun distanceMiles(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 3958.8 // Earth radius in miles
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2).pow(2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return r * c
    }

    fun formatDistance(userLocation: UserCoordinates?, targetLat: Double, targetLon: Double): String {
        if (userLocation == null) return "Nearby"
        val miles = distanceMiles(userLocation.latitude, userLocation.longitude, targetLat, targetLon)
        return if (miles < 0.1) {
            "0.1 mi away"
        } else {
            String.format(Locale.US, "%.1f mi away", miles)
        }
    }
}
