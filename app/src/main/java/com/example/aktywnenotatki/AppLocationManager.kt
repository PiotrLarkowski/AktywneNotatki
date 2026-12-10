package com.example.aktywnenotatki

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.os.Looper
import com.google.android.gms.location.*

class AppLocationManager(
    private val context: Context,
    private val onLocationUpdated: (Double, Double) -> Unit
) {
    private val fusedLocationClient: FusedLocationProviderClient = LocationServices.getFusedLocationProviderClient(context)
    private val notificationHelper = NotificationHelper(context)
    private lateinit var locationCallback: LocationCallback

    init {
        setupLocationCallback()
    }

    private fun setupLocationCallback() {
        locationCallback = object : LocationCallback() {
            override fun onLocationResult(locationResult: LocationResult) {
                for (location in locationResult.locations) {
                    onLocationUpdated(location.latitude, location.longitude)
                    checkGeofences(location.latitude, location.longitude)
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun startLocationUpdates() {
        val locationRequest = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 1000L).apply {
            setMinUpdateIntervalMillis(500L)
            setMinUpdateDistanceMeters(0.0f)
        }.build()

        try {
            fusedLocationClient.requestLocationUpdates(locationRequest, locationCallback, Looper.getMainLooper())
        } catch (e: SecurityException) { }
    }

    fun stopLocationUpdates() {
        fusedLocationClient.removeLocationUpdates(locationCallback)
    }

    private fun checkGeofences(deviceLat: Double, deviceLng: Double) {
        val pointsToCheck = GlobalAppData.savedPoints
        val notesToCheck = GlobalAppData.savedNotes

        for (point in pointsToCheck) {
            val activeNoteIndex = notesToCheck.indexOfFirst { it.pointName == point.name && it.isActive }

            if (activeNoteIndex != -1) {
                val results = FloatArray(1)
                Location.distanceBetween(deviceLat, deviceLng, point.latitude, point.longitude, results)
                val distanceInMeters = results[0]

                if (distanceInMeters < 15) {
                    val note = notesToCheck[activeNoteIndex]
                    notesToCheck[activeNoteIndex] = note.copy(isActive = false)
                    notificationHelper.sendNotification(point.name, note.title)
                    break
                }
            }
        }
    }
}
