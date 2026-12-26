package com.leafspan.app.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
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
) {
    fun toResult() = ScanResult(
        labelId = if (labelId.isNotEmpty()) labelId else if (isHealthy) "healthy" else "disease",
        plant = plant,
        label = label,
        confidencePercent = confidencePercent,
        severity = severity,
        isHealthy = isHealthy,
    )
}
