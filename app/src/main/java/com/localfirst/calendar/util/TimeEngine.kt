package com.localfirst.calendar.util

import com.localfirst.calendar.data.EventEntity
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.UUID

private val localDateTimeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")

sealed class TimeParseResult {
    data class Success(
        val instant: Instant,
        val offsetMinutes: Int,
        val fold: Int,
    ) : TimeParseResult()

    data object InvalidTime : TimeParseResult()
}

fun parseWallTimeToInstant(
    localDateTimeRaw: String,
    zoneIdRaw: String,
    preferLateOffsetInOverlap: Boolean,
): TimeParseResult {
    return try {
        val localDateTime = LocalDateTime.parse(localDateTimeRaw.trim(), localDateTimeFormatter)
        val zoneId = ZoneId.of(zoneIdRaw)
        val offsets = zoneId.rules.getValidOffsets(localDateTime)
        when {
            offsets.isEmpty() -> TimeParseResult.InvalidTime
            offsets.size == 1 -> {
                val offset = offsets.first()
                val zdt = ZonedDateTime.ofLocal(localDateTime, zoneId, offset)
                TimeParseResult.Success(
                    instant = zdt.toInstant(),
                    offsetMinutes = offset.totalSeconds / 60,
                    fold = 0,
                )
            }

            else -> {
                val selected = if (preferLateOffsetInOverlap) offsets.last() else offsets.first()
                val fold = if (preferLateOffsetInOverlap) 1 else 0
                val zdt = ZonedDateTime.ofLocal(localDateTime, zoneId, selected)
                TimeParseResult.Success(
                    instant = zdt.toInstant(),
                    offsetMinutes = selected.totalSeconds / 60,
                    fold = fold,
                )
            }
        }
    } catch (_: Exception) {
        TimeParseResult.InvalidTime
    }
}

fun formatLocalDateTime(dateTime: LocalDateTime): String = dateTime.format(localDateTimeFormatter)

fun currentWeekDays(anchorDate: LocalDate): List<LocalDate> {
    val dayShift = anchorDate.dayOfWeek.value % 7
    val sunday = anchorDate.minusDays(dayShift.toLong())
    return (0..6).map { sunday.plusDays(it.toLong()) }
}

fun nowInUtcMillis(): Long = System.currentTimeMillis()

fun generateId(): String = "evt_${UUID.randomUUID()}"

data class EventDraft(
    val title: String,
    val description: String,
    val color: String,
    val isAllDay: Boolean,
    val startLocalRaw: String,
    val endLocalRaw: String,
    val sourceTzid: String,
    val preferLateStartOffset: Boolean,
    val preferLateEndOffset: Boolean,
)

sealed class DraftValidationResult {
    data class Success(val event: EventEntity) : DraftValidationResult()
    data class Error(val message: String) : DraftValidationResult()
}

fun buildEventFromDraft(
    draft: EventDraft,
    existing: EventEntity? = null,
): DraftValidationResult {
    if (draft.title.isBlank()) {
        return DraftValidationResult.Error("Title is required")
    }

    val startParsed = parseWallTimeToInstant(
        localDateTimeRaw = draft.startLocalRaw,
        zoneIdRaw = draft.sourceTzid,
        preferLateOffsetInOverlap = draft.preferLateStartOffset,
    )
    val endParsed = parseWallTimeToInstant(
        localDateTimeRaw = draft.endLocalRaw,
        zoneIdRaw = draft.sourceTzid,
        preferLateOffsetInOverlap = draft.preferLateEndOffset,
    )

    if (startParsed !is TimeParseResult.Success) {
        return DraftValidationResult.Error("Invalid start time in selected timezone")
    }
    if (endParsed !is TimeParseResult.Success) {
        return DraftValidationResult.Error("Invalid end time in selected timezone")
    }

    if (endParsed.instant <= startParsed.instant) {
        return DraftValidationResult.Error("End time must be after start time")
    }

    val now = nowInUtcMillis()
    val createdAt = existing?.createdAtUtcMillis ?: now

    val entity = EventEntity(
        id = existing?.id ?: generateId(),
        title = draft.title.trim(),
        description = draft.description.trim(),
        color = draft.color,
        isAllDay = draft.isAllDay,
        startUtcMillis = startParsed.instant.toEpochMilli(),
        endUtcMillis = endParsed.instant.toEpochMilli(),
        sourceTzid = draft.sourceTzid,
        sourceLocalStart = draft.startLocalRaw.trim(),
        sourceLocalEnd = draft.endLocalRaw.trim(),
        sourceOffsetStartMinutes = startParsed.offsetMinutes,
        sourceOffsetEndMinutes = endParsed.offsetMinutes,
        dstFoldStart = startParsed.fold,
        dstFoldEnd = endParsed.fold,
        createdAtUtcMillis = createdAt,
        updatedAtUtcMillis = now,
        deletedAtUtcMillis = null,
        revision = (existing?.revision ?: 0) + 1,
    )

    return DraftValidationResult.Success(entity)
}

fun localDateTimeToRaw(dateTime: LocalDateTime): String = dateTime.format(localDateTimeFormatter)

fun eventLocalRangeText(event: EventEntity, viewerZoneId: ZoneId): String {
    val start = Instant.ofEpochMilli(event.startUtcMillis).atZone(viewerZoneId)
    val end = Instant.ofEpochMilli(event.endUtcMillis).atZone(viewerZoneId)
    return "${start.toLocalDateTime().format(localDateTimeFormatter)} - ${end.toLocalDateTime().format(localDateTimeFormatter)}"
}

fun sourceRangeText(event: EventEntity): String =
    "${event.sourceLocalStart} - ${event.sourceLocalEnd} (${event.sourceTzid})"

fun zonedStartOfDay(date: LocalDate, zoneId: ZoneId): ZonedDateTime =
    date.atStartOfDay(zoneId)

fun toUtcMillis(localDateTime: LocalDateTime, zoneId: ZoneId): Long =
    localDateTime.toInstant(ZoneOffset.UTC).toEpochMilli()
