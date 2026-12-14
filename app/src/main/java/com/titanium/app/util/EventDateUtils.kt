package com.titanium.app.util

import com.titanium.app.data.firebase.EventEntry
import com.titanium.app.ui.admin.MONTH_ABBREVIATIONS
import java.util.Calendar
import java.util.TimeZone

private const val HALF_YEAR_MS = 183L * 24 * 60 * 60 * 1000

/**
 * Convierte day/month/year a un instante real (medianoche UTC de ese día).
 *
 * Los eventos creados antes de que existiera el campo `year` (year = 0) no
 * tienen año guardado, así que se infiere: se prueba con el año actual y,
 * si esa fecha queda a más de medio año en el futuro respecto a
 * [referenceMillis], se asume que en realidad es del año anterior (es
 * decir, que ya ocurrió). Así los eventos antiguos reales pueden seguir
 * clasificándose e situándose en el mes/año correcto del historial sin
 * que un administrador tenga que reeditarlos uno a uno; en cuanto se
 * edite y se guarde con una fecha completa, el año pasa a ser exacto.
 *
 * Devuelve null solo si day/month no se pueden interpretar en absoluto.
 */
fun EventEntry.dateMillisOrNull(referenceMillis: Long = System.currentTimeMillis()): Long? {
    val monthIndex = MONTH_ABBREVIATIONS.indexOf(month)
    val dayNum = day.toIntOrNull()
    if (monthIndex < 0 || dayNum == null) return null

    val resolvedYear = if (year > 0) year else inferredYear(monthIndex, dayNum, referenceMillis)
    val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
    cal.clear()
    cal.set(resolvedYear, monthIndex, dayNum)
    return cal.timeInMillis
}

private fun inferredYear(monthIndex: Int, dayNum: Int, referenceMillis: Long): Int {
    val reference = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = referenceMillis }
    val currentYear = reference.get(Calendar.YEAR)
    val withCurrentYear = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(currentYear, monthIndex, dayNum)
    }
    val tooFarInFuture = withCurrentYear.timeInMillis - referenceMillis > HALF_YEAR_MS
    return if (tooFarInFuture) currentYear - 1 else currentYear
}

/**
 * Un evento pasa al historial si se ha marcado a mano (botón "Al
 * historial") o si ha pasado más de 1 día desde su fecha, para que el
 * cartel siga visible como "próximo" el día siguiente al evento.
 */
fun EventEntry.isInHistory(nowMillis: Long = System.currentTimeMillis()): Boolean {
    if (movedToHistory) return true
    val eventMillis = dateMillisOrNull(nowMillis) ?: return false
    val oneDayMs = 24L * 60 * 60 * 1000
    return nowMillis >= eventMillis + oneDayMs
}
