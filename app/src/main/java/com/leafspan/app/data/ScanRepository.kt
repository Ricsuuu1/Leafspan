package com.leafspan.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.leafspan.app.data.db.AppDatabase
import com.leafspan.app.data.db.ScanEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File

/** Saves scans on the phone: the photo as a file, the details in the Room database. */
class ScanRepository(context: Context) {
    private val dao = AppDatabase.get(context).scanDao()
    private val dir = File(context.filesDir, "scans").apply { mkdirs() }

    fun observeAll(): Flow<List<ScanEntity>> = dao.observeAll()

    suspend fun save(photo: Bitmap, result: ScanResult) = withContext(Dispatchers.IO) {
        val side = 512
        val small = if (photo.width > side) {
            Bitmap.createScaledBitmap(photo, side, side * photo.height / photo.width, true)
        } else {
            photo
        }
        val file = File(dir, "scan_${System.currentTimeMillis()}.jpg")
        file.outputStream().use { small.compress(Bitmap.CompressFormat.JPEG, 88, it) }
        dao.insert(
            ScanEntity(
                labelId = result.labelId,
                timestamp = System.currentTimeMillis(),
                plant = result.plant,
                label = result.label,
                confidencePercent = if (result.confidencePercent >= 0) result.confidencePercent else 0,
                severity = result.severity,
                isHealthy = result.isHealthy,
                photoPath = file.absolutePath,
                dataSource = result.dataSource.name,
                dataSourceLabel = result.dataSourceLabel,
                isUnsure = result.isUnsure,
                onlineDescription = result.onlineDescription,
                fallbackReason = result.fallbackReason,
            ),
        )
    }

    suspend fun delete(scan: ScanEntity) = withContext(Dispatchers.IO) {
        dao.delete(scan.id)
        File(scan.photoPath).delete()
    }

    suspend fun clear() = withContext(Dispatchers.IO) {
        dao.clear()
        dir.listFiles()?.forEach { it.delete() }
    }

    suspend fun loadPhoto(path: String): Bitmap? = withContext(Dispatchers.IO) {
        BitmapFactory.decodeFile(path)
    }
}
