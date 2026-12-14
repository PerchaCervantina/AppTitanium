package com.titanium.app.util

import com.titanium.app.data.firebase.EventEntry
import com.titanium.app.ui.admin.MONTH_ABBREVIATIONS
import java.util.Calendar
import java.util.TimeZone

/**
 * Convierte day/month/year a un instante real (medianoche UTC de ese día).
 * Devuelve null si el evento no tiene año (eventos antiguos, year = 0) o si
 * day/month no se pueden interpretar: en ese caso se trata como "sin fecha
 * conocida" y nunca pasa al historial automáticamente.
 */
fun EventEntry.dateMillisOrNull(): Long? {
    val monthIndex = MONTH_ABBREVIATIONS.indexOf(month)
    val dayNum = day.toIntOrNull()
    if (year <= 0 || monthIndex < 0 || dayNum == null) return null
    val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
    cal.clear()
    cal.set(year, monthIndex, dayNum)
    return cal.timeInMillis
}

/**
 * Un evento pasa al historial si se ha marcado a mano (botón "Al
 * historial") o si ha pasado más de 1 día desde su fecha, para que el
 * cartel siga visible como "próximo" el día siguiente al evento.
 */
fun EventEntry.isInHistory(nowMillis: Long = System.currentTimeMillis()): Boolean {
    if (movedToHistory) return true
    val eventMillis = dateMillisOrNull() ?: return false
    val oneDayMs = 24L * 60 * 60 * 1000
    return nowMillis >= eventMillis + oneDayMs
}
