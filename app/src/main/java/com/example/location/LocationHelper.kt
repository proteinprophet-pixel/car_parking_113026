package com.example.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

sealed interface LocationFetchResult {
    data class Success(
        val latitude: Double,
        val longitude: Double,
        val accuracyMeters: Float?
    ) : LocationFetchResult

    data class Failure(val reason: String) : LocationFetchResult
}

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
    suspend fun fetchCurrentLocation(context: Context): LocationFetchResult {
        if (!hasLocationPermission(context)) {
            return LocationFetchResult.Failure("위치 권한이 허용되지 않았습니다.")
        }

        // 1. Try high-accuracy current location via FusedLocationProviderClient with 10s timeout
        val fusedLocation = withTimeoutOrNull(10_000L) {
            fetchFusedCurrentLocation(context)
        } ?: fetchFusedLastLocation(context)

        if (fusedLocation != null) {
            return LocationFetchResult.Success(
                latitude = fusedLocation.latitude,
                longitude = fusedLocation.longitude,
                accuracyMeters = if (fusedLocation.hasAccuracy()) fusedLocation.accuracy else null
            )
        }

        // 2. Fallback to Android framework LocationManager (works on devices/emulators without Play Services)
        val fallbackLocation = withContext(Dispatchers.IO) {
            fetchBestLastKnownLocation(context)
        }
        return if (fallbackLocation != null) {
            LocationFetchResult.Success(
                latitude = fallbackLocation.latitude,
                longitude = fallbackLocation.longitude,
                accuracyMeters = if (fallbackLocation.hasAccuracy()) fallbackLocation.accuracy else null
            )
        } else {
            LocationFetchResult.Failure(
                "현재 GPS 좌표를 가져오지 못했습니다. 위치 서비스(GPS)가 켜져 있는지 확인해 주세요."
            )
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun fetchFusedCurrentLocation(context: Context): Location? =
        suspendCancellableCoroutine { continuation ->
            val client = LocationServices.getFusedLocationProviderClient(context)
            val cts = CancellationTokenSource()
            continuation.invokeOnCancellation { cts.cancel() }

            runCatching {
                client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.token)
                    .addOnSuccessListener { location ->
                        if (continuation.isActive) continuation.resume(location)
                    }
                    .addOnFailureListener {
                        if (continuation.isActive) continuation.resume(null)
                    }
            }.onFailure {
                if (continuation.isActive) continuation.resume(null)
            }
        }

    @SuppressLint("MissingPermission")
    private suspend fun fetchFusedLastLocation(context: Context): Location? =
        suspendCancellableCoroutine { continuation ->
            val client = LocationServices.getFusedLocationProviderClient(context)
            runCatching {
                client.lastLocation
                    .addOnSuccessListener { location ->
                        if (continuation.isActive) continuation.resume(location)
                    }
                    .addOnFailureListener {
                        if (continuation.isActive) continuation.resume(null)
                    }
            }.onFailure {
                if (continuation.isActive) continuation.resume(null)
            }
        }

    @SuppressLint("MissingPermission")
    private fun fetchBestLastKnownLocation(context: Context): Location? {
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return null
        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        )
        return providers
            .mapNotNull { provider ->
                runCatching { manager.getLastKnownLocation(provider) }.getOrNull()
            }
            .maxByOrNull { it.time }
    }
}
