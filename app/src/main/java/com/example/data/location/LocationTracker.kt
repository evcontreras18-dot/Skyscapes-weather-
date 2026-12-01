package com.example.data.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Looper
import androidx.core.content.ContextCompat
import com.example.data.remote.NominatimApi
import com.example.domain.model.GeoLocation
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.coroutines.resume

class LocationTracker(
    private val context: Context,
    private val nominatimApi: NominatimApi
) {
    private val fusedClient = LocationServices.getFusedLocationProviderClient(context)

    fun hasLocationPermission(): Boolean {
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
    fun observeLocationUpdates(): Flow<Location> = callbackFlow {
        if (!hasLocationPermission()) {
            close()
            return@callbackFlow
        }

        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        // Emit best available cached provider location right away if present
        val bestCached = listOfNotNull(
            runCatching { lm?.getLastKnownLocation(LocationManager.GPS_PROVIDER) }.getOrNull(),
            runCatching { lm?.getLastKnownLocation(LocationManager.NETWORK_PROVIDER) }.getOrNull(),
            runCatching { lm?.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER) }.getOrNull()
        ).maxByOrNull { it.time }
        if (bestCached != null) {
            trySend(bestCached)
        }

        val hasFine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val priority = if (hasFine) {
            Priority.PRIORITY_HIGH_ACCURACY
        } else {
            Priority.PRIORITY_BALANCED_POWER_ACCURACY
        }

        fusedClient.lastLocation.addOnSuccessListener { loc ->
            if (loc != null) trySend(loc)
        }

        fusedClient.getCurrentLocation(priority, null).addOnSuccessListener { loc ->
            if (loc != null) trySend(loc)
        }

        val request = LocationRequest.Builder(priority, 15_000L)
            .setMinUpdateIntervalMillis(8_000L)
            .setMinUpdateDistanceMeters(25f)
            .build()

        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                result.lastLocation?.let { trySend(it) }
            }
        }

        val lmListener = LocationListener { loc -> trySend(loc) }

        try {
            fusedClient.requestLocationUpdates(request, callback, Looper.getMainLooper())
        } catch (_: Exception) {
        }

        try {
            if (lm?.isProviderEnabled(LocationManager.GPS_PROVIDER) == true) {
                lm.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER,
                    15_000L,
                    25f,
                    lmListener,
                    Looper.getMainLooper()
                )
            }
            if (lm?.isProviderEnabled(LocationManager.NETWORK_PROVIDER) == true) {
                lm.requestLocationUpdates(
                    LocationManager.NETWORK_PROVIDER,
                    15_000L,
                    25f,
                    lmListener,
                    Looper.getMainLooper()
                )
            }
        } catch (_: Exception) {
        }

        awaitClose {
            fusedClient.removeLocationUpdates(callback)
            try {
                lm?.removeUpdates(lmListener)
            } catch (_: Exception) {
            }
        }
    }

    suspend fun reverseGeocode(lat: Double, lon: Double, isLiveGps: Boolean): GeoLocation {
        val androidResult = tryAndroidGeocoder(lat, lon, isLiveGps)
        if (androidResult != null) return androidResult

        val nominatimResult = runCatching {
            withContext(Dispatchers.IO) {
                val res = nominatimApi.reverseGeocode(latitude = lat, longitude = lon)
                val addr = res.address
                val locality = addr?.neighbourhood
                    ?: addr?.suburb
                    ?: addr?.city
                    ?: addr?.town
                    ?: addr?.village
                    ?: res.name
                    ?: "Current Location"
                val region = addr?.city?.takeIf { it != locality }
                    ?: addr?.state
                    ?: ""
                GeoLocation(
                    name = locality,
                    region = region,
                    country = addr?.country.orEmpty(),
                    latitude = lat,
                    longitude = lon,
                    isLiveGps = isLiveGps,
                    zipCode = addr?.postcode
                )
            }
        }.getOrNull()

        return nominatimResult ?: GeoLocation(
            name = "Current Location",
            region = "%.3f°, %.3f°".format(lat, lon),
            country = "",
            latitude = lat,
            longitude = lon,
            isLiveGps = isLiveGps
        )
    }

    @Suppress("DEPRECATION")
    private suspend fun tryAndroidGeocoder(
        lat: Double,
        lon: Double,
        isLiveGps: Boolean
    ): GeoLocation? {
        if (!Geocoder.isPresent()) return null
        val geocoder = Geocoder(context, Locale.getDefault())
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            suspendCancellableCoroutine { cont ->
                try {
                    geocoder.getFromLocation(lat, lon, 1) { list ->
                        val addr = list.firstOrNull()
                        val geo = addr?.let {
                            GeoLocation(
                                name = it.subLocality ?: it.locality ?: it.featureName ?: "Current Location",
                                region = it.locality?.takeIf { l -> l != it.subLocality } ?: it.adminArea.orEmpty(),
                                country = it.countryName.orEmpty(),
                                latitude = lat,
                                longitude = lon,
                                isLiveGps = isLiveGps,
                                zipCode = it.postalCode
                            )
                        }
                        if (cont.isActive) cont.resume(geo)
                    }
                } catch (_: Exception) {
                    if (cont.isActive) cont.resume(null)
                }
            }
        } else {
            withContext(Dispatchers.IO) {
                runCatching {
                    val addr = geocoder.getFromLocation(lat, lon, 1)?.firstOrNull()
                    addr?.let {
                        GeoLocation(
                            name = it.subLocality ?: it.locality ?: it.featureName ?: "Current Location",
                            region = it.locality?.takeIf { l -> l != it.subLocality } ?: it.adminArea.orEmpty(),
                            country = it.countryName.orEmpty(),
                            latitude = lat,
                            longitude = lon,
                            isLiveGps = isLiveGps,
                            zipCode = it.postalCode
                        )
                    }
                }.getOrNull()
            }
        }
    }
}
