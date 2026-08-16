package com.example.upishieldkeyboard

import android.content.Context
import android.util.Log
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ShieldLogger {

    private const val FILE_NAME = "upi_shield_events.log"

    // Call this whenever you want to save an event
    fun logEvent(
        context: Context,
        level: ThreatDetectorEngine.RiskLevel,   // was UPIShieldIME.RiskLevel
        reasons: List<String>,
        fullText: String
    ) {
        try {
            val ts = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())

            // Keep log safe: store only a short snippet (not the full message)
            val snippet = fullText.take(120).replace("\n", " ")

            val line = buildString {
                append(ts)
                append(" | ")
                append(level.name)
                append(" | ")
                append(reasons.joinToString(", "))
                append(" | ")
                append(snippet)
                append("\n")
            }

            val file = File(context.filesDir, FILE_NAME)
            file.appendText(line)

            Log.d("UPIShieldLogger", "Saved event: $line")
        } catch (e: Exception) {
            Log.e("UPIShieldLogger", "Failed to log event", e)
        }
    }

    fun readAll(context: Context): String {
        val file = File(context.filesDir, FILE_NAME)
        return if (file.exists()) file.readText() else ""
    }

    fun clear(context: Context) {
        val file = File(context.filesDir, FILE_NAME)
        if (file.exists()) file.delete()
    }
}