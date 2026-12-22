package com.example.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Looper
import androidx.core.content.ContextCompat
import com.example.model.GpsSignalState
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationAvailability
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

sealed interface LocationUpdate {
    data class Fix(val location: Location) : LocationUpdate
    data class SignalChanged(val state: GpsSignalState) : LocationUpdate
}

class LocationTracker(private val context: Context) {

    private val client: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(context.applicationContext)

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

    fun isLocationEnabled(): Boolean {
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return false
        return manager.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
            manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
    }

    @SuppressLint("MissingPermission")
    fun observeLocationUpdates(intervalMs: Long = 2000L): Flow<LocationUpdate> = callbackFlow {
        if (!hasLocationPermission()) {
            trySend(LocationUpdate.SignalChanged(GpsSignalState.NO_PERMISSION))
            close()
            return@callbackFlow
        }

        if (!isLocationEnabled()) {
            trySend(LocationUpdate.SignalChanged(GpsSignalState.DISABLED))
        } else {
            trySend(LocationUpdate.SignalChanged(GpsSignalState.SEARCHING))
        }

        client.lastLocation.addOnSuccessListener { location ->
            if (location != null) {
                trySend(LocationUpdate.Fix(location))
            }
        }

        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, intervalMs)
            .setMinUpdateIntervalMillis(1000L)
            .setMinUpdateDistanceMeters(1.5f)
            .setWaitForAccurateLocation(false)
            .build()

        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                result.locations.forEach { location ->
                    trySend(LocationUpdate.Fix(location))
                }
            }

            override fun onLocationAvailability(availability: LocationAvailability) {
                if (!availability.isLocationAvailable) {
                    val state = if (!isLocationEnabled()) GpsSignalState.DISABLED else GpsSignalState.WEAK
                    trySend(LocationUpdate.SignalChanged(state))
                }
            }
        }

        try {
            client.requestLocationUpdates(request, callback, Looper.getMainLooper())
        } catch (_: SecurityException) {
            trySend(LocationUpdate.SignalChanged(GpsSignalState.NO_PERMISSION))
            close()
            return@callbackFlow
        }

        awaitClose {
            client.removeLocationUpdates(callback)
        }
    }
}
