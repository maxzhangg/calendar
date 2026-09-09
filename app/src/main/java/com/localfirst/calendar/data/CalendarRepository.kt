package com.localfirst.calendar.data

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.time.Instant
import java.time.ZoneId

class CalendarRepository(
    private val database: AppDatabase,
    private val dao: CalendarDao,
) {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    fun observeEvents(): Flow<List<EventEntity>> = dao.observeActiveEvents()

    fun observeSettings(): Flow<SettingsEntity> = dao.observeSettings().map { settings ->
        settings ?: defaultSettings(nowUtcMillis = System.currentTimeMillis())
    }

    suspend fun ensureDefaultSettings() {
        val existing = dao.getSettingsSnapshot()
        if (existing == null) {
            dao.upsertSettings(defaultSettings(nowUtcMillis = System.currentTimeMillis()))
        }
    }

    suspend fun upsertEvent(event: EventEntity) {
        dao.upsertEvent(event)
    }

    suspend fun softDeleteEvent(eventId: String) {
        val now = System.currentTimeMillis()
        dao.softDeleteEvent(eventId = eventId, deletedAt = now, updatedAt = now)
    }

    suspend fun upsertSettings(settings: SettingsEntity) {
        dao.upsertSettings(settings)
    }

    suspend fun exportBackupJson(): String {
        val settings = dao.getSettingsSnapshot() ?: defaultSettings(System.currentTimeMillis())
        val events = dao.getAllEventsSnapshot()
        val settingsBackup = settings.toBackup()
        val eventBackups = events.map { it.toBackup() }
        val checksum = checksumOf(settingsBackup, eventBackups)

        val payload = BackupPayload(
            schemaVersion = "1.0.0",
            exportedAtUtc = Instant.ofEpochMilli(System.currentTimeMillis()).toString(),
            appDataVersion = 1,
            sourceDeviceTzid = ZoneId.systemDefault().id,
            counts = BackupCounts(events = eventBackups.size, settings = 1),
            settings = settingsBackup,
            events = eventBackups,
            integrity = Integrity(
                checksumAlgo = "SHA-256",
                checksum = checksum,
            ),
        )
        return json.encodeToString(payload)
    }

    suspend fun restoreFromBackupJson(content: String, mode: RestoreMode): RestoreSummary {
        val payload = json.decodeFromString<BackupPayload>(content)
        validateBackup(payload)

        return database.withTransaction {
            when (mode) {
                RestoreMode.OVERWRITE -> overwriteRestore(payload)
                RestoreMode.MERGE -> mergeRestore(payload)
            }
        }
    }

    private suspend fun overwriteRestore(payload: BackupPayload): RestoreSummary {
        dao.clearEvents()
        dao.upsertEvents(payload.events.map { it.toEntity() })
        dao.upsertSettings(payload.settings.toEntity())
        return RestoreSummary(imported = payload.events.size, skipped = 0)
    }

    private suspend fun mergeRestore(payload: BackupPayload): RestoreSummary {
        val existing = dao.getAllEventsSnapshot().associateBy { it.id }.toMutableMap()
        val fingerprints = existing.values.map { fingerprint(it) }.toMutableSet()
        var imported = 0
        var skipped = 0

        payload.events.forEach { event ->
            val incoming = event.toEntity()
            val old = existing[incoming.id]
            if (old == null) {
                val fp = fingerprint(incoming)
                if (fingerprints.contains(fp)) {
                    skipped += 1
                } else {
                    existing[incoming.id] = incoming
                    fingerprints += fp
                    imported += 1
                }
            } else {
                if (incoming.revision > old.revision || incoming.updatedAtUtcMillis > old.updatedAtUtcMillis) {
                    existing[incoming.id] = incoming
                    imported += 1
                } else {
                    skipped += 1
                }
            }
        }

        dao.clearEvents()
        dao.upsertEvents(existing.values.toList())
        dao.upsertSettings(payload.settings.toEntity())
        return RestoreSummary(imported = imported, skipped = skipped)
    }

    private fun validateBackup(payload: BackupPayload) {
        require(payload.schemaVersion.startsWith("1.")) { "Unsupported backup version: ${payload.schemaVersion}" }
        require(payload.integrity.checksumAlgo == "SHA-256") { "Unsupported checksum algorithm" }
        val expected = checksumOf(payload.settings, payload.events)
        require(expected == payload.integrity.checksum) { "Backup checksum mismatch" }

        payload.events.forEach {
            require(it.endUtcMillis > it.startUtcMillis) { "Event ${it.id} has invalid range" }
            ZoneId.of(it.sourceTzid)
        }
    }

    private fun checksumOf(settings: SettingsBackup, events: List<EventBackup>): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val seed = buildString {
            append(settings.themeBgColor)
            append('|')
            append(settings.themeTextColor)
            append('|')
            append(settings.defaultEventTzid)
            append('|')
            append(events.joinToString(";") { "${it.id}:${it.startUtcMillis}:${it.endUtcMillis}:${it.title}" })
        }
        val hash = digest.digest(seed.toByteArray(StandardCharsets.UTF_8))
        return hash.joinToString(separator = "") { "%02x".format(it) }
    }

    private fun fingerprint(event: EventEntity): String =
        "${event.title}|${event.startUtcMillis}|${event.endUtcMillis}|${event.sourceTzid}"
}

data class RestoreSummary(
    val imported: Int,
    val skipped: Int,
)

private fun EventEntity.toBackup(): EventBackup =
    EventBackup(
        id = id,
        title = title,
        description = description,
        color = color,
        isAllDay = isAllDay,
        startUtcMillis = startUtcMillis,
        endUtcMillis = endUtcMillis,
        sourceTzid = sourceTzid,
        sourceLocalStart = sourceLocalStart,
        sourceLocalEnd = sourceLocalEnd,
        sourceOffsetStartMinutes = sourceOffsetStartMinutes,
        sourceOffsetEndMinutes = sourceOffsetEndMinutes,
        dstFoldStart = dstFoldStart,
        dstFoldEnd = dstFoldEnd,
        createdAtUtcMillis = createdAtUtcMillis,
        updatedAtUtcMillis = updatedAtUtcMillis,
        deletedAtUtcMillis = deletedAtUtcMillis,
        revision = revision,
    )

private fun EventBackup.toEntity(): EventEntity =
    EventEntity(
        id = id,
        title = title,
        description = description,
        color = color,
        isAllDay = isAllDay,
        startUtcMillis = startUtcMillis,
        endUtcMillis = endUtcMillis,
        sourceTzid = sourceTzid,
        sourceLocalStart = sourceLocalStart,
        sourceLocalEnd = sourceLocalEnd,
        sourceOffsetStartMinutes = sourceOffsetStartMinutes,
        sourceOffsetEndMinutes = sourceOffsetEndMinutes,
        dstFoldStart = dstFoldStart,
        dstFoldEnd = dstFoldEnd,
        createdAtUtcMillis = createdAtUtcMillis,
        updatedAtUtcMillis = updatedAtUtcMillis,
        deletedAtUtcMillis = deletedAtUtcMillis,
        revision = revision,
    )

private fun SettingsEntity.toBackup(): SettingsBackup =
    SettingsBackup(
        themeBgColor = themeBgColor,
        themeTextColor = themeTextColor,
        autoContrastGuard = autoContrastGuard,
        weekStartDay = weekStartDay,
        defaultEventTzid = defaultEventTzid,
        showDualTimeInDetails = showDualTimeInDetails,
        updatedAtUtcMillis = updatedAtUtcMillis,
    )

private fun SettingsBackup.toEntity(): SettingsEntity =
    SettingsEntity(
        themeBgColor = themeBgColor,
        themeTextColor = themeTextColor,
        autoContrastGuard = autoContrastGuard,
        weekStartDay = weekStartDay,
        defaultEventTzid = defaultEventTzid,
        showDualTimeInDetails = showDualTimeInDetails,
        updatedAtUtcMillis = updatedAtUtcMillis,
    )
