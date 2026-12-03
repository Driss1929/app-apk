package com.aistudio.i2universe.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.metadata.Device
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

data class HealthConnectSnapshot(
    val stepsToday: Long,
    val sleepHoursLastNight: Double?
)

object HealthConnectHelper {
    val requiredPermissions = setOf(
        HealthPermission.getReadPermission(StepsRecord::class),
        HealthPermission.getWritePermission(StepsRecord::class),
        HealthPermission.getReadPermission(SleepSessionRecord::class)
    )

    fun sdkStatusLabel(context: Context): Pair<Int, String> {
        val status = HealthConnectClient.getSdkStatus(context)
        val label = when (status) {
            HealthConnectClient.SDK_AVAILABLE -> "Health Connect Ready"
            HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> "Health Connect update required"
            else -> "Health Connect not installed on device"
        }
        return status to label
    }

    fun openHealthConnectPlayStore(context: Context) {
        val uri = Uri.parse("market://details?id=com.google.android.apps.healthdata")
        val intent = Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    suspend fun hasAllPermissions(context: Context): Boolean {
        if (HealthConnectClient.getSdkStatus(context) != HealthConnectClient.SDK_AVAILABLE) return false
        val client = HealthConnectClient.getOrCreate(context)
        val granted = client.permissionController.getGrantedPermissions()
        return granted.containsAll(requiredPermissions)
    }

    suspend fun readTodayStepsAndSleep(context: Context): Result<HealthConnectSnapshot> = runCatching {
        val client = HealthConnectClient.getOrCreate(context)
        val zone = ZoneId.systemDefault()
        val now = Instant.now()
        val startOfDay = LocalDate.now().atStartOfDay(zone).toInstant()
        val sleepStart = startOfDay.minus(Duration.ofHours(16))

        val agg = client.aggregate(
            AggregateRequest(
                metrics = setOf(StepsRecord.COUNT_TOTAL),
                timeRangeFilter = TimeRangeFilter.between(startOfDay, now)
            )
        )
        val steps = agg[StepsRecord.COUNT_TOTAL] ?: 0L

        val sleepResp = client.readRecords(
            ReadRecordsRequest(
                recordType = SleepSessionRecord::class,
                timeRangeFilter = TimeRangeFilter.between(sleepStart, now)
            )
        )
        val totalMinutes = sleepResp.records.sumOf { rec ->
            Duration.between(rec.startTime, rec.endTime).toMinutes().coerceAtLeast(0L)
        }
        val sleepHours = if (totalMinutes > 0L) (totalMinutes / 60.0) else null
        HealthConnectSnapshot(stepsToday = steps, sleepHoursLastNight = sleepHours)
    }

    suspend fun writeCoupleWalkSteps(context: Context, stepsCount: Long): Result<Unit> = runCatching {
        val client = HealthConnectClient.getOrCreate(context)
        val end = Instant.now()
        val start = end.minus(Duration.ofMinutes(20))
        val offset = ZoneOffset.systemDefault().rules.getOffset(start)
        val record = StepsRecord(
            count = stepsCount.coerceAtLeast(1L),
            startTime = start,
            endTime = end,
            startZoneOffset = offset,
            endZoneOffset = offset,
            metadata = Metadata.manualEntry(
                device = Device(type = Device.TYPE_PHONE)
            )
        )
        client.insertRecords(listOf(record))
    }
}
