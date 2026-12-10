package com.example.aktywnenotatki

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

class MainActivity : ComponentActivity() {

    private var latitudeState = mutableStateOf("Szukanie sygnału...")
    private var longitudeState = mutableStateOf("Szukanie sygnału...")
    private lateinit var appLocationManager: AppLocationManager

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        if (permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true) {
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

        // Sprawdzamy i inteligentnie uruchamiamy uprawnienia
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
        val permissionsToRequest = mutableListOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissionsToRequest.add(Manifest.permission.POST_NOTIFICATIONS)
        }

        // Sprawdzamy, które uprawnienia NIE zostały jeszcze przyznane
        val missingPermissions = permissionsToRequest.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }

        if (missingPermissions.isNotEmpty()) {
            // Jeśli czegoś brakuje (np. pierwszy start), pokazujemy okienko systemowe
            requestPermissionLauncher.launch(missingPermissions.toTypedArray())
        } else {
            // INTELIGENTNY START: Jeśli użytkownik już kiedyś kliknął "Zezwól",
            // aplikacja bezgłośnie i natychmiast uruchamia GPS oraz tło!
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
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            appLocationManager.startLocationUpdates()
        }
    }

    override fun onPause() {
        super.onPause()
        appLocationManager.stopLocationUpdates()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainNavigationWrapper(liveLat: String, liveLng: String) {
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var currentScreen by remember { mutableStateOf("notes") }
    var selectedNoteIndexForRepeat by remember { mutableStateOf(-1) }

    val samplePoints = GlobalAppData.savedPoints
    val sampleNotes = GlobalAppData.savedNotes

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                Text(text = "Aktywne Notatki", modifier = Modifier.padding(16.dp), style = MaterialTheme.typography.titleLarge)
                HorizontalDivider()
                NavigationDrawerItem(
                    label = { Text("📝 Notatki") },
                    selected = currentScreen == "notes" || currentScreen == "add_note" || currentScreen == "repeat_settings",
                    onClick = { currentScreen = "notes"; scope.launch { drawerState.close() } }
                )
                NavigationDrawerItem(
                    label = { Text("📍 Punkty") },
                    selected = currentScreen == "points" || currentScreen == "add_point",
                    onClick = { currentScreen = "points"; scope.launch { drawerState.close() } }
                )
                NavigationDrawerItem(
                    label = { Text("📄 Plik bazy (.txt)") },
                    selected = currentScreen == "file_view",
                    onClick = { currentScreen = "file_view"; scope.launch { drawerState.close() } }
                )
            }
        }
    ) {
        Scaffold(
            topBar = {
                if (currentScreen == "notes" || currentScreen == "points" || currentScreen == "file_view") {
                    Row(
                        modifier = Modifier.fillMaxWidth().statusBarsPadding().height(56.dp).background(MaterialTheme.colorScheme.surface).padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) { Text("☰", style = MaterialTheme.typography.titleLarge) }
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(
                            text = when(currentScreen) {
                                "notes" -> "Moje Notatki"
                                "points" -> "Zapisane Punkty"
                                else -> "Baza danych TXT"
                            },
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
                when (currentScreen) {
                    "notes" -> {
                        NotesScreen(
                            notes = sampleNotes,
                            liveLatitude = liveLat,
                            liveLongitude = liveLng,
                            onToggle = { index ->
                                sampleNotes[index] = sampleNotes[index].copy(isActive = !sampleNotes[index].isActive)
                                GlobalAppData.saveDataToTxt(context)
                            },
                            onDeleteNote = { sampleNotes.remove(it); GlobalAppData.saveDataToTxt(context) },
                            onAddClick = { currentScreen = "add_note" },
                            onConfigureRepeat = { index ->
                                selectedNoteIndexForRepeat = index
                                currentScreen = "repeat_settings"
                            }
                        )
                    }
                    "points" -> {
                        PointsScreen(
                            points = samplePoints,
                            notes = sampleNotes,
                            onDeletePoint = { samplePoints.remove(it); GlobalAppData.saveDataToTxt(context) },
                            onAddClick = { currentScreen = "add_point" }
                        )
                    }
                    "add_note" -> {
                        AddNoteScreen(
                            availablePoints = samplePoints,
                            onNoteAdded = { newNote ->
                                sampleNotes.add(newNote)
                                if (newNote.date.isNotBlank() && newNote.time.isNotBlank()) {
                                    NotificationHelper(context).scheduleAlarm(newNote.title, newNote.date, newNote.time)
                                }
                                GlobalAppData.saveDataToTxt(context)
                                currentScreen = "notes"
                            },
                            onCancel = { currentScreen = "notes" }
                        )
                    }
                    "add_point" -> {
                        AddPointScreen(onPointAdded = { samplePoints.add(it); GlobalAppData.saveDataToTxt(context); currentScreen = "points" }, onCancel = { currentScreen = "points" })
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
}