package com.searchevo.miuix.data

import android.Manifest
import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageEventsQuery
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Process
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.ZonedDateTime

enum class AppUsageStatus { NOT_GRANTED, NO_DATA, ACTIVE }

internal data class AppUsageRanking(val status: AppUsageStatus, val counts: Map<String, Int>)

internal data class AppUsageSnapshot(
    val granted: Boolean = false,
    val counts: Map<String, Int> = emptyMap(),
) {
    // Select one source for the whole list: a missing system count means zero, not the local lifetime count.
    fun rankingFor(apps: List<RawInstalledApp>, local: Map<String, Int>): AppUsageRanking = when {
        !granted -> AppUsageRanking(AppUsageStatus.NOT_GRANTED, local)
        apps.none { it.packageName in counts } -> AppUsageRanking(AppUsageStatus.NO_DATA, local)
        else -> AppUsageRanking(AppUsageStatus.ACTIVE, counts)
    }
}

/** Shared by the two search surfaces. Never persist OS usage data in settings or backups. */
internal class RecentAppUsage(private val context: Context) {
    private val mutex = Mutex()
    private val snapshot = MutableStateFlow(AppUsageSnapshot())
    val state = snapshot.asStateFlow()

    // Keep only totals for the previous six calendar days. Re-read today on resume, not on each keystroke.
    private data class History(val start: Long, val end: Long, val counts: Map<String, Int>, val lastPackage: String?)
    private var history: History? = null

    suspend fun refresh(now: ZonedDateTime = ZonedDateTime.now()) = withContext(Dispatchers.IO) {
        mutex.withLock {
            var granted = false
            val counts = try {
                granted = hasAccess()
                if (granted) readCounts(now) else null
            } catch (e: CancellationException) {
                throw e
            } catch (_: RuntimeException) {
                // A locked device, permission change or unavailable system service must not break search.
                null
            }
            if (counts == null) history = null
            snapshot.value = AppUsageSnapshot(granted, counts.orEmpty())
        }
    }

    private fun hasAccess(): Boolean {
        val ops = context.getSystemService(AppOpsManager::class.java) ?: return false
        return when (ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)) {
            AppOpsManager.MODE_ALLOWED -> true
            AppOpsManager.MODE_DEFAULT -> context.checkSelfPermission(Manifest.permission.PACKAGE_USAGE_STATS) == PackageManager.PERMISSION_GRANTED
            else -> false
        }
    }

    private fun readCounts(now: ZonedDateTime): Map<String, Int>? {
        val manager = context.getSystemService(UsageStatsManager::class.java) ?: return null
        val today = now.toLocalDate()
        val start = today.minusDays(6).atStartOfDay(now.zone).toInstant().toEpochMilli()
        val midnight = today.atStartOfDay(now.zone).toInstant().toEpochMilli()
        val end = now.toInstant().toEpochMilli()
        val cached = history?.takeIf { it.start == start && it.end == midnight }
        val counts = cached?.counts?.toMutableMap() ?: mutableMapOf()
        var previous = cached?.lastPackage
        val event = UsageEvents.Event()

        fun accumulate(from: Long, until: Long): Boolean {
            if (from >= until) return true
            val events = if (Build.VERSION.SDK_INT >= 35) {
                manager.queryEvents(UsageEventsQuery.Builder(from, until).setEventTypes(UsageEvents.Event.ACTIVITY_RESUMED).build())
            } else {
                manager.queryEvents(from, until)
            } ?: return false
            while (events.getNextEvent(event)) {
                // ACTIVITY_RESUMED is the same event as MOVE_TO_FOREGROUND on API 26–28.
                if (event.eventType != UsageEvents.Event.ACTIVITY_RESUMED) continue
                val pkg = event.packageName?.takeIf { it.isNotBlank() } ?: continue
                if (pkg == previous) continue
                // The launcher, SearchEVO and non-catalog apps still separate two visits to the same app.
                previous = pkg
                counts[pkg] = (counts[pkg] ?: 0) + 1
            }
            return true
        }

        if (cached == null) {
            // Bound the size of unfiltered results on older Android releases.
            var from = start
            for (daysAgo in 5L downTo 0L) {
                val until = today.minusDays(daysAgo).atStartOfDay(now.zone).toInstant().toEpochMilli()
                if (!accumulate(from, until)) return null
                from = until
            }
            history = History(start, midnight, counts.toMap(), previous)
        }
        return if (accumulate(midnight, end)) counts else null
    }
}
