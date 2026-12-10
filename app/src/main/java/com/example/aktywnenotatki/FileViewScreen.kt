package com.example.aktywnenotatki

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStream

@Composable
fun FileViewScreen() {
    val context = LocalContext.current
    var fileContent by remember { mutableStateOf("Wczytywanie pliku...") }

    // Funkcja pobierająca aktualny stan pliku do wyświetlenia
    fun refreshDisplay() {
        fileContent = try {
            context.openFileInput(GlobalAppData.FILE_NAME).bufferedReader().use { it.readText() }
        } catch (e: Exception) {
            "Plik jest aktualnie pusty. Dodaj najpierw punkty lub notatki!"
        }
    }

    LaunchedEffect(Unit) { refreshDisplay() }

    // Launcher przeglądarki plików systemowych do IMPORTU (.txt)
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            try {
                context.contentResolver.openInputStream(it)?.use { inputStream ->
                    context.openFileOutput(GlobalAppData.FILE_NAME, Context.MODE_PRIVATE).use { outputStream ->
                        inputStream.copyTo(outputStream)
                    }
                }
                GlobalAppData.loadDataFromTxt(context)
                refreshDisplay()
                Toast.makeText(context, "Zaimportowano pomyślnie!", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(context, "Błąd importu pliku!", Toast.LENGTH_SHORT).show()
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("📄 Podgląd bazy danych (dane_aplikacji.txt):", style = MaterialTheme.typography.titleMedium)

        Card(
            modifier = Modifier.weight(1f).fillMaxWidth().padding(vertical = 12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Box(modifier = Modifier.fillMaxSize().padding(12.dp).verticalScroll(rememberScrollState())) {
                Text(text = fileContent, style = MaterialTheme.typography.bodySmall)
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            Button(onClick = { importLauncher.launch("text/plain") }) {
                Text("📥 Importuj TXT")
            }
            Button(onClick = {
                exportFileToDownloads(context)
            }) {
                Text("📤 Exportuj do Pobranych")
            }
        }
    }
}

// Funkcja eksportująca plik do systemowego folderu Pobrane (Downloads) za pomocą MediaStore
fun exportFileToDownloads(context: Context) {
    try {
        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, "AktywneNotatki_Backup.txt")
            put(MediaStore.MediaColumns.MIME_TYPE, "text/plain")
            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)

        uri?.let {
            val outputStream: OutputStream? = resolver.openOutputStream(it)
            val fileInputStream = context.openFileInput(GlobalAppData.FILE_NAME)
            outputStream?.use { out ->
                fileInputStream.use { input ->
                    input.copyTo(out)
                }
            }
            Toast.makeText(context, "Plik wyeksportowany do folderu Pobrane!", Toast.LENGTH_LONG).show()
        }
    } catch (e: Exception) {
        Toast.makeText(context, "Błąd zapisu pliku w Pobranych!", Toast.LENGTH_SHORT).show()
    }
}
