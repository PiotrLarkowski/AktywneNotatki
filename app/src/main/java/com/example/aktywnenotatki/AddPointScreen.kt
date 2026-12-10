package com.example.aktywnenotatki

import android.content.Context
import android.location.LocationManager
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlin.random.Random

@Composable
fun AddPointScreen(
    onPointAdded: (Point) -> Unit,
    onCancel: () -> Unit
) {
    var pointName by remember { mutableStateOf("") }
    val context = LocalContext.current

    // Domyślne współrzędne (np. środek Polski)
    var latitude by remember { mutableStateOf(52.0) }
    var longitude by remember { mutableStateOf(19.0) }

    // Pobieramy prawdziwą pozycję GPS przy starcie tego ekranu
    LaunchedEffect(Unit) {
        try {
            val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
            val location = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                ?: locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)

            location?.let {
                latitude = it.latitude
                longitude = it.longitude
            }
        } catch (e: SecurityException) {
            // Brak uprawnień - obsłużymy to w kolejnym etapie
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("📍 Dodaj Nowy Punkt", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(bottom = 24.dp))

        OutlinedTextField(
            value = pointName,
            onValueChange = { pointName = it },
            label = { Text("Nazwa miejsca (np. Dom, Praca)") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(16.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Twoja aktualna pozycja GPS:", style = MaterialTheme.typography.titleSmall)
                Text("Szerokość: $latitude", style = MaterialTheme.typography.bodyMedium)
                Text("Długość: $longitude", style = MaterialTheme.typography.bodyMedium)
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            TextButton(onClick = onCancel) { Text("Anuluj") }
            Button(
                onClick = {
                    if (pointName.isNotBlank()) {
                        val newId = Random.nextInt(100, 1000)
                        onPointAdded(Point(newId, pointName, latitude, longitude))
                    }
                },
                enabled = pointName.isNotBlank()
            ) { Text("Zapisz Punkt") }
        }
    }
}
