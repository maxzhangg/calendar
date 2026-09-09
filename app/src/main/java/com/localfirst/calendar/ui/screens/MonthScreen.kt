package com.localfirst.calendar.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.localfirst.calendar.data.EventEntity
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val monthHeaderFormatter = DateTimeFormatter.ofPattern("yyyy-MM")

@Composable
fun MonthScreen(
    anchorDate: LocalDate,
    events: List<EventEntity>,
    viewerZoneId: ZoneId,
    textColor: Color,
    onDateTap: (LocalDate) -> Unit,
) {
    val month = YearMonth.of(anchorDate.year, anchorDate.month)
    val firstDay = month.atDay(1)
    val leading = firstDay.dayOfWeek.value % 7
    val gridStart = firstDay.minusDays(leading.toLong())
    val days = (0..41).map { gridStart.plusDays(it.toLong()) }

    LazyColumn(
        modifier = Modifier.padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        item {
            Text(text = month.format(monthHeaderFormatter), color = textColor)
        }

        items(days.chunked(7)) { week ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                week.forEach { day ->
                    val count = events.count { overlapsDay(it, day, viewerZoneId) }
                    Column(
                        modifier = Modifier
                            .width(48.dp)
                            .height(58.dp)
                            .border(1.dp, Color(0x22000000), RoundedCornerShape(6.dp))
                            .clickable { onDateTap(day) }
                            .padding(4.dp),
                    ) {
                        Text(
                            text = day.dayOfMonth.toString(),
                            color = if (day.month == month.month) textColor else Color.Gray,
                        )
                        if (count > 0) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 4.dp)
                                    .border(1.dp, Color(0x443A7AFE), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 4.dp, vertical = 1.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(text = count.toString(), color = textColor)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun overlapsDay(event: EventEntity, day: LocalDate, zone: ZoneId): Boolean {
    val start = Instant.ofEpochMilli(event.startUtcMillis).atZone(zone)
    val end = Instant.ofEpochMilli(event.endUtcMillis).atZone(zone)
    val dayStart = day.atStartOfDay(zone)
    val nextDayStart = day.plusDays(1).atStartOfDay(zone)
    return start < nextDayStart && end > dayStart
}
