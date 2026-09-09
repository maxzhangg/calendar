package com.localfirst.calendar.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class BackupPayload(
    @SerialName("schema_version")
    val schemaVersion: String,
    @SerialName("exported_at_utc")
    val exportedAtUtc: String,
    @SerialName("app_data_version")
    val appDataVersion: Int,
    @SerialName("source_device_tzid")
    val sourceDeviceTzid: String,
    val counts: BackupCounts,
    val settings: SettingsBackup,
    val events: List<EventBackup>,
    val integrity: Integrity,
)

@Serializable
data class BackupCounts(
    val events: Int,
    val settings: Int,
)

@Serializable
data class SettingsBackup(
    @SerialName("theme_bg_color")
    val themeBgColor: String,
    @SerialName("theme_text_color")
    val themeTextColor: String,
    @SerialName("auto_contrast_guard")
    val autoContrastGuard: Boolean,
    @SerialName("week_start_day")
    val weekStartDay: String,
    @SerialName("default_event_tzid")
    val defaultEventTzid: String,
    @SerialName("show_dual_time_in_details")
    val showDualTimeInDetails: Boolean,
    @SerialName("updated_at_utc_millis")
    val updatedAtUtcMillis: Long,
)

@Serializable
data class EventBackup(
    val id: String,
    val title: String,
    val description: String,
    val color: String,
    @SerialName("is_all_day")
    val isAllDay: Boolean,
    @SerialName("start_utc_millis")
    val startUtcMillis: Long,
    @SerialName("end_utc_millis")
    val endUtcMillis: Long,
    @SerialName("source_tzid")
    val sourceTzid: String,
    @SerialName("source_local_start")
    val sourceLocalStart: String,
    @SerialName("source_local_end")
    val sourceLocalEnd: String,
    @SerialName("source_offset_start_min")
    val sourceOffsetStartMinutes: Int,
    @SerialName("source_offset_end_min")
    val sourceOffsetEndMinutes: Int,
    @SerialName("dst_fold_start")
    val dstFoldStart: Int,
    @SerialName("dst_fold_end")
    val dstFoldEnd: Int,
    @SerialName("created_at_utc_millis")
    val createdAtUtcMillis: Long,
    @SerialName("updated_at_utc_millis")
    val updatedAtUtcMillis: Long,
    @SerialName("deleted_at_utc_millis")
    val deletedAtUtcMillis: Long? = null,
    val revision: Int,
)

@Serializable
data class Integrity(
    @SerialName("checksum_algo")
    val checksumAlgo: String,
    val checksum: String,
)

enum class RestoreMode {
    OVERWRITE,
    MERGE,
}
