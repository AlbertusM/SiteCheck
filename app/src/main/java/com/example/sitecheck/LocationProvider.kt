package com.sitecheck.app.data.location

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class GpsCoordinates(
    val latitude: Double,
    val longitude: Double
) {
    fun formatted(): String =
        String.format(java.util.Locale.US, "%.5f, %.5f", latitude, longitude)
}

class LocationProvider(
    private val context: Context
) {
    @SuppressLint("MissingPermission")
    suspend fun getCurrentCoordinates(): GpsCoordinates? = withContext(Dispatchers.IO) {
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return@withContext null

        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER
        )

        var bestLocation: Location? = null
        for (provider in providers) {
            val loc = runCatching { manager.getLastKnownLocation(provider) }.getOrNull() ?: continue
            if (bestLocation == null || loc.time > bestLocation!!.time) {
                bestLocation = loc
            }
        }

        bestLocation?.let {
            GpsCoordinates(latitude = it.latitude, longitude = it.longitude)
        }
    }
}