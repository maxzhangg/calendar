package com.localfirst.calendar.util

import com.localfirst.calendar.data.EventEntity
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.max

data class EventSegmentUi(
    val eventId: String,
    val title: String,
    val description: String,
    val color: String,
    val day: LocalDate,
    val startMinute: Int,
    val endMinute: Int,
    val isAllDay: Boolean,
    val sourceTzid: String,
    val sourceRangeText: String,
    val localRangeText: String,
    val laneIndex: Int,
    val laneCount: Int,
)

data class WeekProjection(
    val allDayByDate: Map<LocalDate, List<EventSegmentUi>>,
    val timedByDate: Map<LocalDate, List<EventSegmentUi>>,
)

fun projectWeekEvents(
    events: List<EventEntity>,
    weekDays: List<LocalDate>,
    viewerZoneId: ZoneId,
): WeekProjection {
    val allDay = mutableMapOf<LocalDate, MutableList<EventSegmentUi>>()
    val timed = mutableMapOf<LocalDate, MutableList<EventSegmentUi>>()
    val daySet = weekDays.toSet()

    events.forEach { event ->
        val start = Instant.ofEpochMilli(event.startUtcMillis).atZone(viewerZoneId)
        val end = Instant.ofEpochMilli(event.endUtcMillis).atZone(viewerZoneId)

        var cursor = start
        while (cursor.toInstant() < end.toInstant()) {
            val day = cursor.toLocalDate()
            val dayStart = day.atStartOfDay(viewerZoneId)
            val nextDayStart = day.plusDays(1).atStartOfDay(viewerZoneId)
            val segmentStart = maxOf(cursor, dayStart)
            val segmentEnd = minOf(end, nextDayStart)
            if (daySet.contains(day) && segmentEnd > segmentStart) {
                val startMin = if (event.isAllDay) 0 else segmentStart.hour * 60 + segmentStart.minute
                val endMinRaw = if (event.isAllDay) 24 * 60 else segmentEnd.hour * 60 + segmentEnd.minute
                val endMin = max(endMinRaw, startMin + 1)
                val ui = EventSegmentUi(
                    eventId = event.id,
                    title = event.title,
                    description = event.description,
                    color = event.color,
                    day = day,
                    startMinute = startMin,
                    endMinute = endMin,
                    isAllDay = event.isAllDay,
                    sourceTzid = event.sourceTzid,
                    sourceRangeText = sourceRangeText(event),
                    localRangeText = eventLocalRangeText(event, viewerZoneId),
                    laneIndex = 0,
                    laneCount = 1,
                )

                if (event.isAllDay) {
                    allDay.getOrPut(day) { mutableListOf() }.add(ui)
                } else {
                    timed.getOrPut(day) { mutableListOf() }.add(ui)
                }
            }
            cursor = nextDayStart
        }
    }

    val laidOutTimed = timed.mapValues { (_, list) -> layoutTimedSegments(list) }
    return WeekProjection(
        allDayByDate = allDay,
        timedByDate = laidOutTimed,
    )
}

private data class MutableSegment(
    val source: EventSegmentUi,
    var laneIndex: Int = 0,
    var laneCount: Int = 1,
)

private fun layoutTimedSegments(segments: List<EventSegmentUi>): List<EventSegmentUi> {
    if (segments.isEmpty()) return emptyList()

    val sorted = segments.sortedWith(compareBy<EventSegmentUi> { it.startMinute }.thenBy { it.endMinute })
    val groups = mutableListOf<List<EventSegmentUi>>()
    var currentGroup = mutableListOf<EventSegmentUi>()
    var currentGroupEnd = -1

    sorted.forEach { seg ->
        if (currentGroup.isEmpty()) {
            currentGroup += seg
            currentGroupEnd = seg.endMinute
        } else if (seg.startMinute < currentGroupEnd) {
            currentGroup += seg
            currentGroupEnd = max(currentGroupEnd, seg.endMinute)
        } else {
            groups += currentGroup
            currentGroup = mutableListOf(seg)
            currentGroupEnd = seg.endMinute
        }
    }
    if (currentGroup.isNotEmpty()) groups += currentGroup

    return groups.flatMap { group ->
        val mutable = group.map { MutableSegment(it) }
        val laneEndByIndex = mutableMapOf<Int, Int>()

        mutable.forEach { seg ->
            var lane = 0
            while (true) {
                val laneEnd = laneEndByIndex[lane]
                if (laneEnd == null || seg.source.startMinute >= laneEnd) {
                    seg.laneIndex = lane
                    laneEndByIndex[lane] = seg.source.endMinute
                    break
                }
                lane += 1
            }
        }

        val laneCount = (laneEndByIndex.keys.maxOrNull() ?: 0) + 1
        mutable.map {
            it.source.copy(
                laneIndex = it.laneIndex,
                laneCount = laneCount,
            )
        }
    }.sortedBy { it.startMinute }
}
