package com.example.stackeandotfg.util

import com.google.firebase.Timestamp
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale

// 🔹 Timestamp (Firebase) -> LocalDate (java.time)
fun Timestamp.toLocalDate(): LocalDate =
    Instant.ofEpochSecond(seconds)
        .atZone(ZoneId.systemDefault())
        .toLocalDate()

// 🔹 LocalDate -> Timestamp (Firebase)
fun LocalDate.toTimestamp(): Timestamp {
    val instant = atStartOfDay(ZoneId.systemDefault()).toInstant()
    return Timestamp(Date.from(instant))
}

// 🔹 Formateadores reutilizables (forzando ES para evitar meses en inglés)
private val ES_LOCALE = Locale("es", "ES")

val DayMonthFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("dd MMM", ES_LOCALE)

val FullDateFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("dd/MM/yyyy", ES_LOCALE)
