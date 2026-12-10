package com.example.aktywnenotatki

import android.content.Context
import androidx.compose.runtime.mutableStateListOf
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter

data class Point(val id: Int, val name: String, val latitude: Double, val longitude: Double)

data class Note(
    val id: Int,
    val title: String,
    val pointName: String,
    val isActive: Boolean,
    val date: String = "",
    val time: String = "",
    val repeatMode: String = "NIE" // Nowe pole pamiętające tryb powtarzalności
)

object GlobalAppData {
    val savedPoints = mutableStateListOf<Point>()
    val savedNotes = mutableStateListOf<Note>()

    const val FILE_NAME = "dane_aplikacji.txt"

    fun saveDataToTxt(context: Context) {
        try {
            val fileOutputStream = context.openFileOutput(FILE_NAME, Context.MODE_PRIVATE)
            val writer = OutputStreamWriter(fileOutputStream)

            for (p in savedPoints) {
                writer.write("PUNKT;${p.id};${p.name};${p.latitude};${p.longitude}\n")
            }
            for (n in savedNotes) {
                // Dodajemy tryb powtórzeń na końcu linii
                writer.write("NOTATKA;${n.id};${n.title};${n.pointName};${n.isActive};${n.date};${n.time};${n.repeatMode}\n")
            }
            writer.close()
        } catch (e: Exception) { e.printStackTrace() }
    }

    fun loadDataFromTxt(context: Context) {
        try {
            savedPoints.clear()
            savedNotes.clear()
            val fileInputStream = context.openFileInput(FILE_NAME)
            val bufferedReader = BufferedReader(InputStreamReader(fileInputStream))

            var line: String? = bufferedReader.readLine()
            while (line != null) {
                val parts = line.split(";")
                if (parts.isNotEmpty()) {
                    when (parts[0]) {
                        "PUNKT" -> savedPoints.add(Point(parts[1].toInt(), parts[2], parts[3].toDouble(), parts[4].toDouble()))
                        "NOTATKA" -> {
                            savedNotes.add(
                                Note(
                                    id = parts[1].toInt(),
                                    title = parts[2],
                                    pointName = parts[3],
                                    isActive = parts[4].toBoolean(),
                                    date = parts[5],
                                    time = parts[6],
                                    repeatMode = if (parts.size > 7) parts[7] else "NIE"
                                )
                            )
                        }
                    }
                }
                line = bufferedReader.readLine()
            }
            bufferedReader.close()
        } catch (e: java.io.FileNotFoundException) {
            // Pierwszy start - brak błędu
        } catch (e: Exception) { e.printStackTrace() }
    }
}
