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
    onNoteAdded: (Note) -> Unit,
    onCancel: () -> Unit
) {
    var noteTitle by remember { mutableStateOf("") }
    var expanded by remember { mutableStateOf(false) }

    var noteDate by remember { mutableStateOf("") }
    var noteTime by remember { mutableStateOf("") }
    var selectedPointName by remember { mutableStateOf("Brak miejsca (Tylko czas)") }

    val context = LocalContext.current
    val calendar = Calendar.getInstance()

    val isTimeModeActive = noteDate.isNotBlank() || noteTime.isNotBlank()
    val isLocationModeActive = selectedPointName != "Brak miejsca (Tylko czas)"

    // Warunek poprawności zapisu: Musi być tytuł ORAZ (wybrane miejsce LUB kompletna data i godzina)
    val isSaveEnabled = noteTitle.isNotBlank() && (
            isLocationModeActive || (noteDate.isNotBlank() && noteTime.isNotBlank())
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
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "📝 Dodaj Nowe Zadanie",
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
        HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(modifier = Modifier.height(16.dp))

        // SEKCJA CZASOWA - Bezpieczne wywoływanie poprzez Box klikalny
        Box(modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = noteDate,
                onValueChange = {},
                readOnly = true,
                label = { Text(if (isLocationModeActive) "Niedostępne w trybie miejsca" else "Wybierz Datę") },
                enabled = !isLocationModeActive,
                modifier = Modifier.fillMaxWidth()
            )
            if (!isLocationModeActive) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clickable { datePickerDialog.show() }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Box(modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = noteTime,
                onValueChange = {},
                readOnly = true,
                label = { Text(if (isLocationModeActive) "Niedostępne w trybie miejsca" else "Wybierz Godzinę") },
                enabled = !isLocationModeActive,
                modifier = Modifier.fillMaxWidth()
            )
            if (!isLocationModeActive) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clickable { timePickerDialog.show() }
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        Text("LUB", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
        Spacer(modifier = Modifier.height(16.dp))

        // SEKCJA LOKALIZACYJNA
        ExposedDropdownMenuBox(
            expanded = expanded && !isTimeModeActive,
            onExpandedChange = { if (!isTimeModeActive) expanded = !expanded }
        ) {
            OutlinedTextField(
                value = selectedPointName,
                onValueChange = {},
                readOnly = true,
                enabled = !isTimeModeActive,
                label = { Text(if (isTimeModeActive) "Niedostępne w trybie czasu" else "Przypisz do miejsca") },
                trailingIcon = { if (!isTimeModeActive) ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                modifier = Modifier.fillMaxWidth().menuAnchor()
            )
            ExposedDropdownMenu(
                expanded = expanded && !isTimeModeActive,
                onDismissRequest = { expanded = false }
            ) {
                DropdownMenuItem(
                    text = { Text("Brak miejsca (Tylko czas)") },
                    onClick = {
                        selectedPointName = "Brak miejsca (Tylko czas)"
                        expanded = false
                    }
                )
                availablePoints.forEach { point ->
                    DropdownMenuItem(
                        text = { Text(point.name) },
                        onClick = {
                            selectedPointName = point.name
                            noteDate = ""
                            noteTime = ""
                            expanded = false
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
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
                enabled = isSaveEnabled // Blokada przycisku dopóki warunki nie są spełnione
            ) { Text("Zapisz Zadanie") }
        }
    }
}
