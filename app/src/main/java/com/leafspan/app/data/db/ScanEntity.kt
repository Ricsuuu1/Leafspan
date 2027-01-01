package com.leafspan.app.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.leafspan.app.data.DataSource
import com.leafspan.app.data.ScanResult

/** One saved scan. The photo itself is a file; only its path is stored here. */
@Entity(tableName = "scans")
data class ScanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(defaultValue = "''") val labelId: String = "",
    val timestamp: Long,
    val plant: String,
    val label: String,
    val confidencePercent: Int,
    val severity: String,
    val isHealthy: Boolean,
    val photoPath: String,
    @ColumnInfo(defaultValue = "'Offline'") val dataSource: String = "Offline",
    @ColumnInfo(defaultValue = "'Offline result, less reliable'") val dataSourceLabel: String = "Offline result, less reliable",
    @ColumnInfo(defaultValue = "0") val isUnsure: Boolean = false,
    @ColumnInfo(defaultValue = "NULL") val onlineDescription: String? = null,
    @ColumnInfo(defaultValue = "NULL") val fallbackReason: String? = null,
) {
    fun toResult() = ScanResult(
        labelId = if (labelId.isNotEmpty()) labelId else if (isHealthy) "healthy" else "disease",
        plant = plant,
        label = label,
        confidencePercent = if (confidencePercent >= 0) confidencePercent else 0,
        severity = severity,
        isHealthy = isHealthy,
        dataSource = try { DataSource.valueOf(dataSource) } catch (e: Exception) { DataSource.Offline },
        dataSourceLabel = dataSourceLabel,
        isUnsure = isUnsure,
        onlineDescription = onlineDescription,
        fallbackReason = fallbackReason,
    )
}
