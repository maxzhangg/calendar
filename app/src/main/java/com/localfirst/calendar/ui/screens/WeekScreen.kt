package com.localfirst.calendar.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.localfirst.calendar.util.EventSegmentUi
import com.localfirst.calendar.util.WeekProjection
import com.localfirst.calendar.util.parseHexColor
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.max

private val dayHeaderFormatter = DateTimeFormatter.ofPattern("EEE MM-dd")

@Composable
fun WeekScreen(
    weekDays: List<LocalDate>,
    projection: WeekProjection,
    textColor: Color,
    onDateTap: (LocalDate) -> Unit,
    onHourTap: (Int) -> Unit,
    onEventTap: (String) -> Unit,
) {
    val horizontalScroll = rememberScrollState()
    val verticalScroll = rememberScrollState()

    val hourLabelWidth = 60.dp
    val dayWidth = 180.dp
    val hourHeight = 64.dp

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .horizontalScroll(horizontalScroll)
                .padding(horizontal = 8.dp, vertical = 6.dp),
        ) {
            Box(modifier = Modifier.width(hourLabelWidth))
            weekDays.forEach { day ->
                Column(
                    modifier = Modifier
                        .width(dayWidth)
                        .padding(horizontal = 2.dp)
                        .clickable { onDateTap(day) },
                ) {
                    Text(
                        text = day.format(dayHeaderFormatter),
                        color = textColor,
                        modifier = Modifier.padding(bottom = 4.dp),
                    )
                    val allDayEvents = projection.allDayByDate[day].orEmpty()
                    if (allDayEvents.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .height(22.dp)
                                .fillMaxWidth()
                                .border(1.dp, Color(0x22000000), RoundedCornerShape(4.dp)),
                        )
                    } else {
                        allDayEvents.take(2).forEach { event ->
                            Text(
                                text = "[All day] ${event.title}",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = Color.White,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 2.dp)
                                    .background(parseHexColor(event.color, Color(0xFF3A7AFE)), RoundedCornerShape(4.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                    .clickable { onEventTap(event.eventId) },
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .horizontalScroll(horizontalScroll)
                .verticalScroll(verticalScroll)
                .padding(horizontal = 8.dp, vertical = 4.dp),
        ) {
            Column(modifier = Modifier.width(hourLabelWidth)) {
                repeat(24) { hour ->
                    Box(modifier = Modifier.height(hourHeight).padding(top = 2.dp)) {
                        Text(text = "%02d:00".format(hour), color = textColor)
                    }
                }
            }

            weekDays.forEach { day ->
                DayTimelineColumn(
                    day = day,
                    dayWidth = dayWidth,
                    hourHeight = hourHeight,
                    segments = projection.timedByDate[day].orEmpty(),
                    onHourTap = onHourTap,
                    onEventTap = onEventTap,
                )
            }
        }
    }
}

@Composable
private fun DayTimelineColumn(
    day: LocalDate,
    dayWidth: androidx.compose.ui.unit.Dp,
    hourHeight: androidx.compose.ui.unit.Dp,
    segments: List<EventSegmentUi>,
    onHourTap: (Int) -> Unit,
    onEventTap: (String) -> Unit,
) {
    val totalHeight = hourHeight * 24

    Box(
        modifier = Modifier
            .width(dayWidth)
            .height(totalHeight)
            .padding(horizontal = 2.dp)
            .border(1.dp, Color(0x22000000), RoundedCornerShape(6.dp)),
    ) {
        Column(modifier = Modifier.matchParentSize()) {
            repeat(24) { hour ->
                Box(
                    modifier = Modifier
                        .height(hourHeight)
                        .fillMaxWidth()
                        .border(0.5.dp, Color(0x22000000))
                        .clickable { onHourTap(hour) },
                )
            }
        }

        segments.forEach { segment ->
            val duration = max(segment.endMinute - segment.startMinute, 15)
            val top = hourHeight * (segment.startMinute / 60f)
            val cardHeight = maxOf(hourHeight * (duration / 60f), 24.dp)
            val laneWidth = (dayWidth - 8.dp) / segment.laneCount
            val left = laneWidth * segment.laneIndex + 3.dp
            val width = laneWidth - 2.dp

            Card(
                modifier = Modifier
                    .padding(top = top, start = left)
                    .width(width)
                    .height(cardHeight)
                    .clickable { onEventTap(segment.eventId) },
            ) {
                Column(
                    modifier = Modifier
                        .background(parseHexColor(segment.color, Color(0xFF3A7AFE)))
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = segment.title,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "%02d:%02d-%02d:%02d".format(
                            segment.startMinute / 60,
                            segment.startMinute % 60,
                            segment.endMinute / 60,
                            segment.endMinute % 60,
                        ),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
