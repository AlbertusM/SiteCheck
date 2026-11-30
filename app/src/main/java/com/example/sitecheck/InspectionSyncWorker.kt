package com.sitecheck.app.data.sync

import android.content.Context
import android.util.Log
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.sitecheck.app.SiteCheckApplication
import kotlinx.coroutines.delay
import java.io.File
import java.util.concurrent.TimeUnit

class InspectionSyncWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? SiteCheckApplication ?: return Result.failure()
        val repository = app.repository

        return try {
            val pendingRecords = repository.getPendingInspectionsForSync()
            if (pendingRecords.isEmpty()) {
                return Result.success()
            }

            var syncedCount = 0
            var skippedCount = 0
            for (record in pendingRecords) {
                val missingPhotos = record.itemsMissingRequiredPhoto()
                if (missingPhotos.isNotEmpty()) {
                    skippedCount++
                    Log.w(
                        TAG,
                        "Skipping inspection #${record.inspection.id} (${record.inspection.siteName}): " +
                                "${missingPhotos.size} PASS/FAIL item(s) missing required photo."
                    )
                    continue
                }

                val photoBytes = record.items.sumOf { item ->
                    item.photoFilePath?.let { path ->
                        val f = File(path)
                        if (f.exists()) f.length() else 0L
                    } ?: 0L
                }
                val sigBytes = record.inspection.signatureFilePath?.let { path ->
                    val f = File(path)
                    if (f.exists()) f.length() else 0L
                } ?: 0L

                Log.d(
                    TAG,
                    "Uploading inspection #${record.inspection.id} (${record.inspection.siteName}), " +
                            "items=${record.items.size}, mediaBytes=${photoBytes + sigBytes}"
                )

                delay(900L)

                repository.markInspectionSynced(record.inspection.id)
                syncedCount++
            }

            Log.d(TAG, "Sync finished: $syncedCount synced, $skippedCount blocked (missing photos).")
            Result.success()
        } catch (ex: Exception) {
            Log.e(TAG, "Sync failed on attempt $runAttemptCount; scheduling retry.", ex)
            if (runAttemptCount < MAX_RETRY_ATTEMPTS) {
                Result.retry()
            } else {
                Result.failure()
            }
        }
    }

    companion object {
        const val UNIQUE_WORK_NAME = "sitecheck_pending_inspection_sync"
        private const val TAG = "InspectionSyncWorker"
        private const val MAX_RETRY_ATTEMPTS = 5

        fun enqueueSync(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val request = OneTimeWorkRequestBuilder<InspectionSyncWorker>()
                .setConstraints(constraints)
                .setBackoffCriteria(
                    BackoffPolicy.EXPONENTIAL,
                    15L,
                    TimeUnit.SECONDS
                )
                .build()

            WorkManager.getInstance(context.applicationContext)
                .enqueueUniqueWork(
                    UNIQUE_WORK_NAME,
                    ExistingWorkPolicy.REPLACE,
                    request
                )
        }

        fun observeWorkInfos(context: Context) =
            WorkManager.getInstance(context.applicationContext)
                .getWorkInfosForUniqueWorkFlow(UNIQUE_WORK_NAME)

        fun isSyncRunning(workInfos: List<WorkInfo>): Boolean =
            workInfos.any { info ->
                info.state == WorkInfo.State.RUNNING || info.state == WorkInfo.State.ENQUEUED
            }
    }
}