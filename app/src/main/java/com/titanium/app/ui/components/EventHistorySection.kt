package com.titanium.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.titanium.app.data.firebase.EventEntry
import com.titanium.app.util.dateMillisOrNull
import java.util.Calendar
import java.util.TimeZone

private val MONTH_NAMES_ES = listOf(
    "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
    "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre"
)
private val WEEKDAY_LETTERS_ES = listOf("L", "M", "X", "J", "V", "S", "D")
private val HISTORY_HIGHLIGHT_COLOR = Color(0xFF7A1F2B)

/**
 * Sección de historial: empieza contraída (no es lo primero que se quiere
 * ver al abrir la app) y, al desplegarse, muestra un calendario del mes
 * con los días de evento resaltados. Reutiliza EventCard para la edición
 * de cada evento, así el historial tiene las mismas opciones de admin que
 * "Próximos eventos".
 */
@Composable
fun EventHistorySection(
    events: List<EventEntry>,
    modifier: Modifier = Modifier,
    isAdmin: Boolean = false,
    onSave: (EventEntry) -> Unit = {},
    onDelete: ((String) -> Unit)? = null
) {
    var expanded by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded }
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Text(
                text = "HISTORIAL",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = if (expanded) "Contraer historial" else "Desplegar historial",
                tint = MaterialTheme.colorScheme.secondary
            )
        }

        AnimatedVisibility(visible = expanded, enter = expandVertically(), exit = shrinkVertically()) {
            Column {
                EventHistoryCalendar(
                    events = events,
                    isAdmin = isAdmin,
                    onSave = onSave,
                    onDelete = onDelete
                )

                // Eventos sin fecha reconocible (p. ej. de antes de que el
                // historial existiera): no pueden situarse en el calendario,
                // pero deben seguir siendo visibles y editables por un
                // administrador en vez de desaparecer de la app.
                val undatedEvents = events.filter { it.dateMillisOrNull() == null }
                if (undatedEvents.isNotEmpty()) {
                    Text(
                        text = "Eventos sin fecha",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 16.dp, top = 16.dp)
                    )
                    undatedEvents.forEach { event ->
                        EventCard(
                            event = event,
                            isAdmin = isAdmin,
                            isHistory = true,
                            onSave = onSave,
                            onDelete = onDelete?.let { del -> { del(event.id) } }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EventHistoryCalendar(
    events: List<EventEntry>,
    isAdmin: Boolean,
    onSave: (EventEntry) -> Unit,
    onDelete: ((String) -> Unit)?
) {
    val now = remember { Calendar.getInstance(TimeZone.getTimeZone("UTC")) }
    var viewedYear by remember { mutableStateOf(now.get(Calendar.YEAR)) }
    var viewedMonth by remember { mutableStateOf(now.get(Calendar.MONTH)) }
    var selectedDay by remember { mutableStateOf<Int?>(null) }

    val eventsByDay = remember(events, viewedYear, viewedMonth) {
        events
            .mapNotNull { event ->
                val millis = event.dateMillisOrNull() ?: return@mapNotNull null
                val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = millis }
                if (cal.get(Calendar.YEAR) != viewedYear || cal.get(Calendar.MONTH) != viewedMonth) return@mapNotNull null
                cal.get(Calendar.DAY_OF_MONTH) to event
            }
            .groupBy({ it.first }, { it.second })
    }

    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            IconButton(onClick = {
                selectedDay = null
                if (viewedMonth == Calendar.JANUARY) {
                    viewedMonth = Calendar.DECEMBER
                    viewedYear -= 1
                } else {
                    viewedMonth -= 1
                }
            }) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Mes anterior")
            }
            Text(
                text = "${MONTH_NAMES_ES[viewedMonth]} $viewedYear",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            IconButton(onClick = {
                selectedDay = null
                if (viewedMonth == Calendar.DECEMBER) {
                    viewedMonth = Calendar.JANUARY
                    viewedYear += 1
                } else {
                    viewedMonth += 1
                }
            }) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Mes siguiente")
            }
        }

        Row(modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
            WEEKDAY_LETTERS_ES.forEach { letter ->
                Text(
                    text = letter,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        val totalDays = daysInMonth(viewedYear, viewedMonth)
        val firstWeekday = firstWeekdayOfMonth(viewedYear, viewedMonth)
        val totalCells = firstWeekday + totalDays
        val totalRows = (totalCells + 6) / 7

        // Las celdas del calendario son circulares y de tamaño fijo: se
        // limita el escalado de letra solo en los números de día para que
        // no se desborden con tamaños de fuente de accesibilidad grandes.
        val cappedDensity = LocalDensity.current.let { Density(it.density, it.fontScale.coerceAtMost(1f)) }

        for (row in 0 until totalRows) {
            Row(modifier = Modifier.fillMaxWidth()) {
                for (col in 0 until 7) {
                    val cellIndex = row * 7 + col
                    val dayNum = cellIndex - firstWeekday + 1
                    if (dayNum in 1..totalDays) {
                        val hasEvent = eventsByDay.containsKey(dayNum)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .padding(2.dp)
                                .clip(CircleShape)
                                .then(
                                    if (hasEvent) {
                                        Modifier
                                            .background(
                                                if (selectedDay == dayNum) HISTORY_HIGHLIGHT_COLOR
                                                else HISTORY_HIGHLIGHT_COLOR.copy(alpha = 0.6f)
                                            )
                                            .clickable {
                                                selectedDay = if (selectedDay == dayNum) null else dayNum
                                            }
                                    } else Modifier
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            CompositionLocalProvider(LocalDensity provides cappedDensity) {
                                Text(
                                    text = dayNum.toString(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (hasEvent) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    } else {
                        Box(modifier = Modifier.weight(1f).aspectRatio(1f))
                    }
                }
            }
        }

        val selectedEvents = selectedDay?.let { eventsByDay[it] } ?: emptyList()
        if (selectedEvents.isNotEmpty()) {
            Column(modifier = Modifier.padding(top = 8.dp)) {
                selectedEvents.forEach { event ->
                    EventCard(
                        event = event,
                        isAdmin = isAdmin,
                        isHistory = true,
                        initiallyExpanded = true,
                        onSave = onSave,
                        onDelete = onDelete?.let { del -> { del(event.id) } }
                    )
                }
            }
        }
    }
}

private fun daysInMonth(year: Int, monthIndex: Int): Int {
    val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
    cal.clear()
    cal.set(year, monthIndex, 1)
    return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
}

/** Columna (0 = lunes .. 6 = domingo) en la que cae el día 1 del mes. */
private fun firstWeekdayOfMonth(year: Int, monthIndex: Int): Int {
    val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
    cal.clear()
    cal.set(year, monthIndex, 1)
    val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK) // 1 = domingo .. 7 = sábado
    return (dayOfWeek + 5) % 7
}
