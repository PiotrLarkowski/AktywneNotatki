package com.example.aktywnenotatki

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
fun PointsScreen(
    points: List<Point>,
    notes: List<Note>,
    onDeletePoint: (Point) -> Unit,
    onAddClick: () -> Unit
) {
    var pointToDeleteByDialog by remember { mutableStateOf<Point?>(null) }
    var showWarningDialog by remember { mutableStateOf(false) }

    if (showWarningDialog) {
        AlertDialog(
            onDismissRequest = { showWarningDialog = false },
            title = { Text("Nie można usunąć") },
            text = { Text("Do tego punktu są przypisane notatki. Najpierw skasuj notatki przypisane do tego punktu.") },
            confirmButton = {
                TextButton(onClick = { showWarningDialog = false }) { Text("OK") }
            }
        )
    }

    if (pointToDeleteByDialog != null) {
        AlertDialog(
            onDismissRequest = { pointToDeleteByDialog = null },
            title = { Text("Potwierdzenie") },
            text = { Text("Czy na pewno chcesz usunąć ten punkt?") },
            confirmButton = {
                TextButton(onClick = {
                    pointToDeleteByDialog?.let { onDeletePoint(it) }
                    pointToDeleteByDialog = null
                }) { Text("TAK", color = Color.Red) }
            },
            dismissButton = {
                TextButton(onClick = { pointToDeleteByDialog = null }) { Text("NIE") }
            }
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // PANEL TYTUŁOWY / EMULACJA GÓRNEGO ODSTĘPU DLA SPÓJNOŚCI Z EKRANEM NOTATEK
        Spacer(modifier = Modifier.height(8.dp))

        // KRESKA ODGREDNICZAJĄCA GÓRĘ OD PUNKTÓW (z bocznymi marginesami)
        HorizontalDivider(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
            thickness = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant
        )

        // LISTA PUNKTÓW
        LazyColumn(modifier = Modifier.weight(1f).padding(horizontal = 8.dp)) {
            if (points.isEmpty()) {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp), contentAlignment = Alignment.Center) {
                        Text("Brak zapisanych punktów.")
                    }
                }
            } else {
                itemsIndexed(points) { _, point ->
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = point.name, style = MaterialTheme.typography.titleMedium)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(text = "GPS: ${point.latitude}, ${point.longitude}", style = MaterialTheme.typography.bodySmall)
                            }
                            Text(
                                text = "🗑️",
                                modifier = Modifier
                                    .padding(start = 8.dp)
                                    .clickable {
                                        val hasNotes = notes.any { it.pointName == point.name }
                                        if (hasNotes) {
                                            showWarningDialog = true
                                        } else {
                                            pointToDeleteByDialog = point
                                        }
                                    }
                            )
                        }
                    }
                }
            }

            // KRESKA ODGRANICZAJĄCA PUNKTY OD PRZYCISKU DODAWANIA
            item {
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
                    thickness = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant
                )
            }

            // ZIELONY PRZYCISK PLUS
            item {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Card(
                        modifier = Modifier.size(64.dp).clickable { onAddClick() },
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Canvas(modifier = Modifier.size(24.dp)) {
                                val strokeWidth = 3.dp.toPx()
                                drawLine(
                                    color = Color(0xFF4CAF50),
                                    start = Offset(0f, size.height / 2),
                                    end = Offset(size.width, size.height / 2),
                                    strokeWidth = strokeWidth
                                )
                                drawLine(
                                    color = Color(0xFF4CAF50),
                                    start = Offset(size.width / 2, 0f),
                                    end = Offset(size.width / 2, size.height),
                                    strokeWidth = strokeWidth
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
