package com.titanium.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import kotlinx.coroutines.launch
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

// Nº de meses que se pueden recorrer deslizando hacia cada lado desde el
// mes actual (unos 80 años): de sobra para cualquier evento pasado o
// futuro, y de paso evita tener que dar "saltos infinitos" en el pager.
private const val PAGER_MONTH_RANGE = 1000
private const val PAGER_PAGE_COUNT = PAGER_MONTH_RANGE * 2 + 1
private const val PAGER_CENTER_PAGE = PAGER_MONTH_RANGE

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun EventHistoryCalendar(
    events: List<EventEntry>,
    isAdmin: Boolean,
    onSave: (EventEntry) -> Unit,
    onDelete: ((String) -> Unit)?
) {
    val baseCalendar = remember {
        Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { set(Calendar.DAY_OF_MONTH, 1) }
    }
    fun yearMonthForPage(page: Int): Pair<Int, Int> {
        val cal = baseCalendar.clone() as Calendar
        cal.add(Calendar.MONTH, page - PAGER_CENTER_PAGE)
        return cal.get(Calendar.YEAR) to cal.get(Calendar.MONTH)
    }

    val pagerState = rememberPagerState(initialPage = PAGER_CENTER_PAGE) { PAGER_PAGE_COUNT }
    val scope = rememberCoroutineScope()
    var selectedDay by remember { mutableStateOf<Int?>(null) }

    // Al deslizar (o pulsar las flechas) a otro mes se olvida el día
    // seleccionado del mes anterior, igual que antes al cambiar de mes.
    LaunchedEffect(pagerState.currentPage) {
        selectedDay = null
    }

    val (viewedYear, viewedMonth) = yearMonthForPage(pagerState.currentPage)

    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            IconButton(onClick = {
                scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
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
                scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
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

        // Las celdas del calendario son circulares y de tamaño fijo: se
        // limita el escalado de letra solo en los números de día para que
        // no se desborden con tamaños de fuente de accesibilidad grandes.
        val cappedDensity = LocalDensity.current.let { Density(it.density, it.fontScale.coerceAtMost(1f)) }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
        ) { page ->
            val (pageYear, pageMonth) = yearMonthForPage(page)
            val isCurrentPage = page == pagerState.currentPage

            val pageEventsByDay = remember(events, pageYear, pageMonth) {
                groupEventsByDay(events, pageYear, pageMonth)
            }

            val totalDays = daysInMonth(pageYear, pageMonth)
            val firstWeekday = firstWeekdayOfMonth(pageYear, pageMonth)
            // Siempre 6 filas (42 celdas): así todos los meses miden lo
            // mismo y deslizar entre ellos no da saltos de altura.
            Column(modifier = Modifier.fillMaxWidth()) {
                for (row in 0 until 6) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        for (col in 0 until 7) {
                            val cellIndex = row * 7 + col
                            val dayNum = cellIndex - firstWeekday + 1
                            if (dayNum in 1..totalDays) {
                                val hasEvent = pageEventsByDay.containsKey(dayNum)
                                val isSelected = isCurrentPage && selectedDay == dayNum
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
                                                        if (isSelected) HISTORY_HIGHLIGHT_COLOR
                                                        else HISTORY_HIGHLIGHT_COLOR.copy(alpha = 0.6f)
                                                    )
                                                    .clickable {
                                                        selectedDay = if (isCurrentPage && selectedDay == dayNum) null else dayNum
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
            }
        }

        val eventsByDay = remember(events, viewedYear, viewedMonth) {
            groupEventsByDay(events, viewedYear, viewedMonth)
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

private fun groupEventsByDay(events: List<EventEntry>, year: Int, monthIndex: Int): Map<Int, List<EventEntry>> =
    events
        .mapNotNull { event ->
            val millis = event.dateMillisOrNull() ?: return@mapNotNull null
            val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = millis }
            if (cal.get(Calendar.YEAR) != year || cal.get(Calendar.MONTH) != monthIndex) return@mapNotNull null
            cal.get(Calendar.DAY_OF_MONTH) to event
        }
        .groupBy({ it.first }, { it.second })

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
