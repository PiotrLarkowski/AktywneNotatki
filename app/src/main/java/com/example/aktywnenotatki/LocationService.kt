package com.example.aktywnenotatki

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.google.android.gms.location.*

class LocationService : Service() {

    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var locationCallback: LocationCallback
    private lateinit var appLocationManager: AppLocationManager

    override fun onCreate() {
        super.onCreate() // <--- USUNIĘTO savedInstanceState ZE ŚRODKA NAWIASU

        // Wykorzystujemy nasz stworzony wcześniej menedżer, ale podajemy mu akcję dla tła
        appLocationManager = AppLocationManager(this) { _, _ ->
            // Współrzędne są sprawdzane automatycznie wewnątrz menedżera!
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val channelId = "location_service_channel"
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(channelId, "Monitorowanie Lokalizacji", NotificationManager.IMPORTANCE_LOW)
            notificationManager.createNotificationChannel(channel)
        }

        // Intencja otwierająca aplikację po kliknięciu w stały pasek
        val openAppIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, openAppIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // TĘ IKONKĘ ZOBACZYSZ NA GÓRZE EKRANU - dowód, że aplikacja czuwa w tle!
        val notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle("🌍 Aktywne Notatki czuwają")
            .setContentText("Aplikacja sprawdza Twoją pozycję GPS w tle.")
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .setContentIntent(pendingIntent)
            .setOngoing(true) // Trwałe powiadomienie
            .setNotificationSilent()
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()

        // Poprawny zapis wymuszenia systemowego dla niemodyfikowalnego 'val'
        notification.flags = notification.flags or android.app.Notification.FLAG_ONGOING_EVENT or android.app.Notification.FLAG_NO_CLEAR


        // Uruchamiamy proces jako niezatapialny Foreground!
        startForeground(1, notification)

        // Włączamy agresywny nasłuch GPS Google
        appLocationManager.startLocationUpdates()

        return START_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        appLocationManager.stopLocationUpdates()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
