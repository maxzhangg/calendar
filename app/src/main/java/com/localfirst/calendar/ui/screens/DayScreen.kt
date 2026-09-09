package com.localfirst.calendar.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.localfirst.calendar.util.WeekProjection
import com.localfirst.calendar.util.parseHexColor
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val dayFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd EEEE")

@Composable
fun DayScreen(
    date: LocalDate,
    projection: WeekProjection,
    textColor: Color,
    onEventTap: (String) -> Unit,
) {
    val allDay = projection.allDayByDate[date].orEmpty()
    val timed = projection.timedByDate[date].orEmpty()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Text(text = date.format(dayFormatter), color = textColor)
        }

        if (allDay.isNotEmpty()) {
            item { Text(text = "All day", color = textColor) }
            items(allDay) { segment ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onEventTap(segment.eventId) },
                ) {
                    Text(
                        text = segment.title,
                        color = Color.White,
                        modifier = Modifier
                            .background(parseHexColor(segment.color, Color(0xFF3A7AFE)))
                            .fillMaxWidth()
                            .padding(10.dp),
                    )
                }
            }
        }

        if (timed.isEmpty()) {
            item {
                Text(text = "No timed events", color = textColor)
            }
        } else {
            item { Text(text = "Timed", color = textColor) }
            items(timed) { segment ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onEventTap(segment.eventId) },
                ) {
                    Column(
                        modifier = Modifier
                            .background(parseHexColor(segment.color, Color(0xFF3A7AFE)))
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(text = segment.title, color = Color.White)
                        Text(
                            text = "%02d:%02d - %02d:%02d".format(
                                segment.startMinute / 60,
                                segment.startMinute % 60,
                                segment.endMinute / 60,
                                segment.endMinute % 60,
                            ),
                            color = Color.White,
                        )
                        if (segment.description.isNotBlank()) {
                            Text(
                                text = segment.description,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}
