package com.example.aktywnenotatki

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.util.*
import kotlin.random.Random

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddNoteScreen(
    availablePoints: List<Point>,
    forceMode: String, // "LOCATION" lub "CALENDAR"
    onNoteAdded: (Note) -> Unit,
    onCancel: () -> Unit
) {
    var noteTitle by remember { mutableStateOf("") }
    var expanded by remember { mutableStateOf(false) }

    var noteDate by remember { mutableStateOf("") }
    var noteTime by remember { mutableStateOf("") }
    var selectedPointName by remember {
        mutableStateOf(if (forceMode == "LOCATION") "Wybierz miejsce" else "Brak miejsca (Tylko czas)")
    }

    val context = LocalContext.current
    val calendar = Calendar.getInstance()

    val isSaveEnabled = noteTitle.isNotBlank() && (
            (forceMode == "LOCATION" && selectedPointName != "Wybierz miejsce") ||
                    (forceMode == "CALENDAR" && noteDate.isNotBlank() && noteTime.isNotBlank())
            )

    val datePickerDialog = DatePickerDialog(
        context,
        { _, year, month, dayOfMonth ->
            noteDate = String.format("%02d.%02d.%04d", dayOfMonth, month + 1, year)
        },
        calendar.get(Calendar.YEAR),
        calendar.get(Calendar.MONTH),
        calendar.get(Calendar.DAY_OF_MONTH)
    )

    val timePickerDialog = TimePickerDialog(
        context,
        { _, hourOfDay, minute ->
            noteTime = String.format("%02d:%02d", hourOfDay, minute)
        },
        calendar.get(Calendar.HOUR_OF_DAY),
        calendar.get(Calendar.MINUTE),
        true
    )

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = if (forceMode == "LOCATION") "📍 Nowa notatka do punktu" else "📅 Nowe zadanie kalendarzowe",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(bottom = 24.dp)
        )

        OutlinedTextField(
            value = noteTitle,
            onValueChange = { noteTitle = it },
            label = { Text("Treść zadania / notatki") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(16.dp))

        if (forceMode == "CALENDAR") {
            // EKRAN CZASOWY: Pokazuje tylko pola kalendarza i zegarka
            Box(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = noteDate,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Wybierz Datę") },
                    modifier = Modifier.fillMaxWidth()
                )
                Box(modifier = Modifier.matchParentSize().clickable { datePickerDialog.show() })
            }

            Spacer(modifier = Modifier.height(12.dp))

            Box(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = noteTime,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Wybierz Godzinę") },
                    modifier = Modifier.fillMaxWidth()
                )
                Box(modifier = Modifier.matchParentSize().clickable { timePickerDialog.show() })
            }
        } else {
            // EKRAN LOKALIZACYJNY: Pokazuje wyłącznie listę wyboru punktu GPS
            ExposedDropdownMenuBox(
                expanded = expanded,
                onExpandedChange = { expanded = !expanded }
            ) {
                OutlinedTextField(
                    value = selectedPointName,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Przypisz do miejsca") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                    modifier = Modifier.fillMaxWidth().menuAnchor()
                )
                ExposedDropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false }
                ) {
                    availablePoints.forEach { point ->
                        DropdownMenuItem(
                            text = { Text(point.name) },
                            onClick = {
                                selectedPointName = point.name
                                expanded = false
                            }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            TextButton(onClick = onCancel) { Text("Anuluj") }
            Button(
                onClick = {
                    if (isSaveEnabled) {
                        onNoteAdded(
                            Note(
                                id = Random.nextInt(100, 1000),
                                title = noteTitle,
                                pointName = selectedPointName,
                                isActive = true,
                                date = noteDate,
                                time = noteTime
                            )
                        )
                    }
                },
                enabled = isSaveEnabled
            ) { Text("Zapisz Zadanie") }
        }
    }
}