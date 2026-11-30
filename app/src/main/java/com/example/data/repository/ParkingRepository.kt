package com.example.data.repository

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.local.ParkingDao
import com.example.data.local.ParkingSpotEntity
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

data class TempPhotoCapture(
    val file: File,
    val contentUri: Uri
)

class ParkingRepository(
    private val context: Context,
    private val parkingDao: ParkingDao
) {
    val activeSpot: Flow<ParkingSpotEntity?> = parkingDao.observeActiveSpot()
    val historySpots: Flow<List<ParkingSpotEntity>> = parkingDao.observeHistorySpots()

    suspend fun saveNewParkingSpot(
        latitude: Double,
        longitude: Double,
        accuracyMeters: Float?,
        memo: String,
        photoPath: String?
    ): Long {
        parkingDao.deactivateAllSpots()
        val spot = ParkingSpotEntity(
            latitude = latitude,
            longitude = longitude,
            accuracyMeters = accuracyMeters,
            memo = memo.trim(),
            photoPath = photoPath,
            parkedAtMillis = System.currentTimeMillis(),
            isActive = true
        )
        return parkingDao.insertSpot(spot)
    }

    suspend fun updateMemo(spotId: Long, memo: String) {
        parkingDao.updateMemo(spotId, memo.trim())
    }

    suspend fun updatePhoto(spotId: Long, newPhotoPath: String) {
        val current = parkingDao.getActiveSpotOnce()
        val oldPath = current?.photoPath
        parkingDao.updatePhotoPath(spotId, newPhotoPath)
        if (!oldPath.isNullOrBlank() && oldPath != newPhotoPath) {
            deleteFileQuietly(oldPath)
        }
    }

    suspend fun removePhoto(spotId: Long) {
        val current = parkingDao.getActiveSpotOnce()
        val oldPath = current?.photoPath
        parkingDao.updatePhotoPath(spotId, null)
        if (!oldPath.isNullOrBlank()) {
            deleteFileQuietly(oldPath)
        }
    }

    suspend fun finishParkingSession() {
        parkingDao.deactivateAllSpots()
    }

    suspend fun deleteHistorySpot(spot: ParkingSpotEntity) {
        parkingDao.deleteSpotById(spot.id)
        spot.photoPath?.let { deleteFileQuietly(it) }
    }

    fun createPhotoCaptureTarget(): TempPhotoCapture {
        val photosDir = File(context.filesDir, "pillar_photos").apply {
            if (!exists()) mkdirs()
        }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val photoFile = File(photosDir, "PILLAR_$stamp.jpg")
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            photoFile
        )
        return TempPhotoCapture(file = photoFile, contentUri = uri)
    }

    suspend fun deleteFileQuietly(path: String) = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(path)
            if (file.exists()) file.delete()
        }
    }
}
