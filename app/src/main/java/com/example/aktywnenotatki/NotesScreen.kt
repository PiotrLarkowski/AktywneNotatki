package com.example.aktywnenotatki

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
fun NotesScreen(
    notes: List<Note>,
    liveLatitude: String,
    liveLongitude: String,
    showAddButton: Boolean,
    screenTitle: String, // Tytuł aktualnej podstrony
    onBackClick: () -> Unit, // Akcja kliknięcia dolnego powrotu
    onToggle: (Int) -> Unit,
    onDeleteNote: (Note) -> Unit,
    onAddClick: () -> Unit,
    onConfigureRepeat: (Int) -> Unit
) {
    var noteToDeleteByDialog by remember { mutableStateOf<Note?>(null) }
    var activeNoteForMenu by remember { mutableStateOf<Note?>(null) }
    var activeNoteIndexForMenu by remember { mutableStateOf(-1) }
    var showOptionsMenu by remember { mutableStateOf(false) }

    if (showOptionsMenu && activeNoteForMenu != null) {
        AlertDialog(
            onDismissRequest = { showOptionsMenu = false },
            title = { Text("Opcje zadania") },
            text = {
                Column(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Notatka aktywna:")
                        Switch(
                            checked = activeNoteForMenu!!.isActive,
                            onCheckedChange = {
                                onToggle(activeNoteIndexForMenu)
                                activeNoteForMenu = activeNoteForMenu!!.copy(isActive = it)
                            }
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable {
                            showOptionsMenu = false
                            onConfigureRepeat(activeNoteIndexForMenu)
                        }.padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Powtarzalność:")
                        Text(text = activeNoteForMenu!!.repeatMode, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Usuń notatkę",
                        color = Color.Red,
                        modifier = Modifier.fillMaxWidth().clickable {
                            showOptionsMenu = false
                            noteToDeleteByDialog = activeNoteForMenu
                        }.padding(vertical = 8.dp)
                    )
                }
            },
            confirmButton = { TextButton(onClick = { showOptionsMenu = false }) { Text("Zamknij") } }
        )
    }

    if (noteToDeleteByDialog != null) {
        AlertDialog(
            onDismissRequest = { noteToDeleteByDialog = null },
            title = { Text("Potwierdzenie") },
            text = { Text("Czy na pewno chcesz usunąć tę notatkę?") },
            confirmButton = {
                TextButton(onClick = {
                    noteToDeleteByDialog?.let { onDeleteNote(it) }
                    noteToDeleteByDialog = null
                }) { Text("TAK", color = Color.Red) }
            },
            dismissButton = { TextButton(onClick = { noteToDeleteByDialog = null }) { Text("NIE") } }
        )
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        // DUŻY TYTUŁ PODSTRONY NA SAMEJ GÓRZE EKRANU
        Text(
            text = screenTitle,
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(bottom = 12.dp, start = 8.dp)
        )

        Card(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(text = "Aktualna pozycja GPS urządzenia:", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = "GPS X: $liveLatitude", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSecondaryContainer)
                Text(text = "GPS Y: $liveLongitude", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSecondaryContainer)
            }
        }

        HorizontalDivider(modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp), thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)

        // PRZEWIJANA LISTA NOTATEK
        LazyColumn(modifier = Modifier.weight(1f)) {
            if (notes.isEmpty()) {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp), contentAlignment = Alignment.Center) {
                        Text("Brak notatek.")
                    }
                }
            } else {
                itemsIndexed(notes) { index, note ->
                    val isLocationMode = note.pointName != "Brak miejsca (Tylko czas)"
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (note.repeatMode != "NIE") {
                                        Text("🔄 ", style = MaterialTheme.typography.bodyLarge)
                                    }
                                    Text(text = note.title, style = MaterialTheme.typography.bodyLarge)
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                if (isLocationMode) {
                                    Text(text = "Miejsce: ${note.pointName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                                }
                                if (note.date.isNotBlank() || note.time.isNotBlank()) {
                                    Text(text = "Data: ${note.date}  Godzina: ${note.time}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary)
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = if (isLocationMode) "📍" else "📅",
                                    modifier = Modifier.padding(end = 12.dp),
                                    style = MaterialTheme.typography.titleMedium
                                )
                                if (isLocationMode) {
                                    Text(text = "🗑️", modifier = Modifier.padding(end = 12.dp).clickable { noteToDeleteByDialog = note })
                                    Checkbox(checked = note.isActive, onCheckedChange = { onToggle(index) })
                                } else {
                                    Text(
                                        text = "⋮",
                                        style = MaterialTheme.typography.titleLarge,
                                        modifier = Modifier.padding(horizontal = 8.dp).clickable {
                                            activeNoteForMenu = note
                                            activeNoteIndexForMenu = index
                                            showOptionsMenu = true
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // DOLNA SEKCJA NAWIGACYJNA PODSTRONY
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp), thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
// Przycisk powrotu do Menu Głównego (Po lewej stronie na dole)
                Button(
                    onClick = onBackClick,
                    modifier = Modifier.size(64.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("↩️", style = MaterialTheme.typography.headlineMedium)
                    }
                }
// Warunkowy zielony przycisk plusa (Po prawej stronie na dole)
                if (showAddButton) {
                    Card(
                        modifier = Modifier.size(64.dp).clickable { onAddClick() },
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Canvas(modifier = Modifier.size(24.dp)) {
                                val strokeWidth = 3.dp.toPx()
                                drawLine(color = Color(0xFF4CAF50), start = Offset(0f, size.height / 2), end = Offset(size.width, size.height / 2), strokeWidth = strokeWidth)
                                drawLine(color = Color(0xFF4CAF50), start = Offset(size.width / 2, 0f), end = Offset(size.width / 2, size.height), strokeWidth = strokeWidth)
                            }
                        }
                    }
                } else {
// Puste miejsce zachowujące symetrię, gdy plus jest ukryty
                    Spacer(modifier = Modifier.size(64.dp))
                }
            }
        }
    }
}