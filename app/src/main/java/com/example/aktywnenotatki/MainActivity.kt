package com.example.aktywnenotatki

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

class MainActivity : ComponentActivity() {

    private var latitudeState = mutableStateOf("Szukanie sygnału...")
    private var longitudeState = mutableStateOf("Szukanie sygnału...")
    private lateinit var appLocationManager: AppLocationManager

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        if (permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true) {
            appLocationManager.startLocationUpdates()
            initWorkManager()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        GlobalAppData.loadDataFromTxt(this)

        appLocationManager = AppLocationManager(this) { lat, lng ->
            latitudeState.value = String.format("%.6f", lat)
            longitudeState.value = String.format("%.6f", lng)
        }

        checkAndRequestPermissions()

        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    MainNavigationWrapper(liveLat = latitudeState.value, liveLng = longitudeState.value)
                }
            }
        }
    }

    private fun checkAndRequestPermissions() {
        val permissionsToRequest = mutableListOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) { permissionsToRequest.add(Manifest.permission.POST_NOTIFICATIONS) }
        val missingPermissions = permissionsToRequest.filter { ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED }
        if (missingPermissions.isNotEmpty()) {
            requestPermissionLauncher.launch(missingPermissions.toTypedArray())
        } else {
            appLocationManager.startLocationUpdates()
            initWorkManager()
        }
    }

    private fun initWorkManager() {
        val locationWorkRequest = PeriodicWorkRequestBuilder<LocationWorker>(15, TimeUnit.MINUTES).build()
        WorkManager.getInstance(applicationContext).enqueue(locationWorkRequest)
    }

    override fun onResume() {
        super.onResume()
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            appLocationManager.startLocationUpdates()
            stopService(Intent(this, LocationService::class.java))
        }
    }

    override fun onPause() {
        super.onPause()
        appLocationManager.stopLocationUpdates()
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            val serviceIntent = Intent(this, LocationService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(serviceIntent)
            } else {
                startService(serviceIntent)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainNavigationWrapper(liveLat: String, liveLng: String) {
    val context = LocalContext.current
    var currentScreen by remember { mutableStateOf("menu") }
    var selectedNoteIndexForRepeat by remember { mutableStateOf(-1) }

    val samplePoints = GlobalAppData.savedPoints
    val sampleNotes = GlobalAppData.savedNotes

    // USUNĘLIŚMY GÓRNY PASEK TOPAPPBAR - EKRANY SĄ TERAZ CZYSTE I PEŁNOEKRANOWE
    Scaffold { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
            when (currentScreen) {
                "menu" -> {
                    MainMenu(
                        onNavigate = { currentScreen = it },
                        onMinimize = {
                            val homeIntent = Intent(Intent.ACTION_MAIN).apply {
                                addCategory(Intent.CATEGORY_HOME)
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK
                            }
                            context.startActivity(homeIntent)
                        }
                    )
                }
                "todo_list" -> {
                    NotesScreen(
                        notes = sampleNotes,
                        liveLatitude = liveLat,
                        liveLongitude = liveLng,
                        showAddButton = false,
                        screenTitle = "📋 TO DO LIST", // Przekazujemy tytuł podstrony
                        onBackClick = { currentScreen = "menu" }, // Przycisk dolnego powrotu
                        onToggle = { index ->
                            sampleNotes[index] = sampleNotes[index].copy(isActive = !sampleNotes[index].isActive)
                            GlobalAppData.saveDataToTxt(context)
                        },
                        onDeleteNote = { sampleNotes.remove(it); GlobalAppData.saveDataToTxt(context) },
                        onAddClick = {},
                        onConfigureRepeat = { index ->
                            selectedNoteIndexForRepeat = index
                            currentScreen = "repeat_settings"
                        }
                    )
                }
                "location_notes" -> {
                    val locationNotes = sampleNotes.filter { it.pointName != "Brak miejsca (Tylko czas)" }
                    NotesScreen(
                        notes = locationNotes,
                        liveLatitude = liveLat,
                        liveLongitude = liveLng,
                        showAddButton = true,
                        screenTitle = "📍 Notatki do punktu",
                        onBackClick = { currentScreen = "menu" },
                        onToggle = { index ->
                            val realIndex = sampleNotes.indexOf(locationNotes[index])
                            if (realIndex != -1) {
                                sampleNotes[realIndex] = sampleNotes[realIndex].copy(isActive = !sampleNotes[realIndex].isActive)
                                GlobalAppData.saveDataToTxt(context)
                            }
                        },
                        onDeleteNote = { sampleNotes.remove(it); GlobalAppData.saveDataToTxt(context) },
                        onAddClick = { currentScreen = "add_note_location" },
                        onConfigureRepeat = {}
                    )
                }
                "calendar_notes" -> {
                    val calendarNotes = sampleNotes.filter { it.pointName == "Brak miejsca (Tylko czas)" }
                    NotesScreen(
                        notes = calendarNotes,
                        liveLatitude = liveLat,
                        liveLongitude = liveLng,
                        showAddButton = true,
                        screenTitle = "📅 Notatki do kalendarza",
                        onBackClick = { currentScreen = "menu" },
                        onToggle = { index ->
                            val realIndex = sampleNotes.indexOf(calendarNotes[index])
                            if (realIndex != -1) {
                                sampleNotes[realIndex] = sampleNotes[realIndex].copy(isActive = !sampleNotes[realIndex].isActive)
                                GlobalAppData.saveDataToTxt(context)
                            }
                        },
                        onDeleteNote = { sampleNotes.remove(it); GlobalAppData.saveDataToTxt(context) },
                        onAddClick = { currentScreen = "add_note_calendar" },
                        onConfigureRepeat = { index ->
                            val realIndex = sampleNotes.indexOf(calendarNotes[index])
                            if (realIndex != -1) {
                                selectedNoteIndexForRepeat = realIndex
                                currentScreen = "repeat_settings"
                            }
                        }
                    )
                }
                "add_note_location" -> {
                    AddNoteScreen(
                        availablePoints = samplePoints,
                        forceMode = "LOCATION",
                        onNoteAdded = { newNote ->
                            sampleNotes.add(newNote)
                            GlobalAppData.saveDataToTxt(context)
                            currentScreen = "location_notes"
                        },
                        onCancel = { currentScreen = "location_notes" }
                    )
                }
                "add_note_calendar" -> {
                    AddNoteScreen(
                        availablePoints = samplePoints,
                        forceMode = "CALENDAR",
                        onNoteAdded = { newNote ->
                            sampleNotes.add(newNote)
                            NotificationHelper(context).scheduleAlarm(newNote.title, newNote.date, newNote.time)
                            GlobalAppData.saveDataToTxt(context)
                            currentScreen = "calendar_notes"
                        },
                        onCancel = { currentScreen = "calendar_notes" }
                    )
                }
                "repeat_settings" -> {
                    val currentNote = sampleNotes.getOrNull(selectedNoteIndexForRepeat)
                    RepeatSettingsScreen(
                        initialOption = currentNote?.repeatMode ?: "NIE",
                        onBackWithOption = { chosenRepeat ->
                            if (selectedNoteIndexForRepeat != -1) {
                                sampleNotes[selectedNoteIndexForRepeat] = sampleNotes[selectedNoteIndexForRepeat].copy(repeatMode = chosenRepeat)
                                GlobalAppData.saveDataToTxt(context)
                            }
                            currentScreen = "notes"
                        }
                    )
                }
                "file_view" -> {
                    FileViewScreen()
                }
            }
        }
    }
}
@Composable
fun MainMenu(onNavigate: (String) -> Unit, onMinimize: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Spacer(modifier = Modifier.height(16.dp))
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(text = "🏠 Menu Główne", style = MaterialTheme.typography.headlineLarge, modifier = Modifier.padding(bottom = 24.dp))
            Button(onClick = { onNavigate("todo_list") }, modifier = Modifier.fillMaxWidth().height(60.dp), shape = RoundedCornerShape(12.dp)) {
                Text("📋 TO DO LIST", style = MaterialTheme.typography.titleMedium)
            }
            Button(onClick = { onNavigate("location_notes") }, modifier = Modifier.fillMaxWidth().height(60.dp), shape = RoundedCornerShape(12.dp)) {
                Text("📍 Notatki do punktu", style = MaterialTheme.typography.titleMedium)
            }
            Button(onClick = { onNavigate("calendar_notes") }, modifier = Modifier.fillMaxWidth().height(60.dp), shape = RoundedCornerShape(12.dp)) {
                Text("📅 Notatki do kalendarza", style = MaterialTheme.typography.titleMedium)
            }
        }
        Row(modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Button(onClick = onMinimize, modifier = Modifier.size(64.dp), shape = RoundedCornerShape(12.dp), colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("↩️", style = MaterialTheme.typography.headlineMedium) }
            }
            Button(onClick = { onNavigate("file_view") }, modifier = Modifier.size(64.dp), shape = RoundedCornerShape(12.dp), colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("📄", style = MaterialTheme.typography.headlineMedium) }
            }
        }
    }
}