package com.searchevo.miuix.data

import android.app.AppOpsManager
import android.app.usage.UsageEvents.Event
import android.app.usage.UsageStatsManager
import android.content.ActivityNotFoundException
import android.content.ContextWrapper
import android.content.Intent
import android.os.Process
import android.provider.Settings
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode
import org.robolectric.shadows.ShadowUsageStatsManager.EventBuilder
import java.time.ZonedDateTime

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], manifest = Config.NONE)
@ConscryptMode(ConscryptMode.Mode.OFF)
class RecentAppUsageTest {
    private val app get() = RuntimeEnvironment.getApplication()
    private val noon = ZonedDateTime.parse("2026-12-12T12:00:00+08:00")
    private val catalog = listOf("pin", "local", "notes", "chat", "hidden").map {
        RawInstalledApp(it, it, it, it, isFrozen = false)
    }
    private val local = mapOf("local" to 100, "chat" to 1)

    @Test
    fun `grant switches the entire ranking and revocation restores local counts`() = runBlocking {
        val usage = RecentAppUsage(app)
        event("notes", noon.minusMinutes(5))
        event("chat", noon.minusMinutes(4))
        event("notes", noon.minusMinutes(3))
        event("hidden", noon.minusMinutes(2))
        setAccess(AppOpsManager.MODE_IGNORED)
        usage.refresh(noon)
        val initial = usage.state.value.rankingFor(catalog, local)
        assertEquals(AppUsageStatus.NOT_GRANTED, initial.status)
        assertEquals(local, initial.counts)

        setAccess(AppOpsManager.MODE_ALLOWED)
        usage.refresh(noon)
        val global = usage.state.value.rankingFor(catalog, local)
        assertEquals(AppUsageStatus.ACTIVE, global.status)
        val apps = projectInstalledApps(catalog, listOf("pin"), setOf("hidden"), global.counts)
        assertEquals(listOf("pin", "notes", "chat", "local", "hidden"), apps.map { it.packageName })
        assertEquals(listOf(0, 2, 1, 0, 1), apps.map { it.usageCount })

        setAccess(AppOpsManager.MODE_ERRORED)
        usage.refresh(noon)
        assertEquals(initial, usage.state.value.rankingFor(catalog, local))
        assertTrue(usage.state.value.counts.isEmpty())
    }

    @Test
    fun `only changes of foreground package count even across midnight and noncatalog apps`() = runBlocking {
        setAccess(AppOpsManager.MODE_ALLOWED)
        val usage = RecentAppUsage(app)
        val midnight = noon.minusHours(12)
        event("notes", midnight.minusSeconds(5))
        event("notes", midnight.minusSeconds(2), Event.ACTIVITY_PAUSED)
        event("notes", midnight, activity = "Details")
        event("chat", midnight.plusSeconds(1), Event.FOREGROUND_SERVICE_START)
        event("notes", midnight.plusSeconds(2), activity = "Edit")
        event("launcher", midnight.plusSeconds(3))
        event("notes", midnight.plusSeconds(4))
        event(app.packageName, midnight.plusSeconds(5))
        event("notes", midnight.plusSeconds(6))
        usage.refresh(noon)
        assertEquals(3, usage.state.value.counts["notes"])
        assertNull(usage.state.value.counts["chat"])

        event("chat", noon.plusSeconds(2))
        usage.refresh(noon.plusSeconds(3))
        assertEquals(3, usage.state.value.counts["notes"])
        assertEquals(1, usage.state.value.counts["chat"])
    }

    @Test
    fun `seven local calendar days expire and empty or unrelated records do not replace local ranking`() = runBlocking {
        setAccess(AppOpsManager.MODE_ALLOWED)
        val usage = RecentAppUsage(app)
        usage.refresh(noon)
        val noData = usage.state.value.rankingFor(catalog, local)
        assertEquals(AppUsageStatus.NO_DATA, noData.status)
        assertEquals(local, noData.counts)
        event("launcher", noon.plusMinutes(1))
        usage.refresh(noon.plusMinutes(2))
        assertEquals(noData, usage.state.value.rankingFor(catalog, local))

        val firstMidnight = noon.minusDays(6).minusHours(12)
        event("chat", firstMidnight.minusSeconds(1))
        event("notes", firstMidnight)
        val fresh = RecentAppUsage(app)
        fresh.refresh(noon)
        assertEquals(mapOf("notes" to 1), fresh.state.value.counts)
        fresh.refresh(noon.plusDays(1))
        assertEquals(noData, fresh.state.value.rankingFor(catalog, local))
    }

    @Test
    fun `usage settings target this app and handle ROMs with only the list or no handler`() {
        assertTrue(LocalSearchIndex.openUsageAccessSettings(app))
        val detail = shadowOf(app).nextStartedActivity
        assertEquals(Settings.ACTION_USAGE_ACCESS_SETTINGS, detail.action)
        assertEquals("package:${app.packageName}", detail.dataString)
        assertNull(shadowOf(app).nextStartedActivity)

        val listOnly = object : ContextWrapper(app) {
            override fun startActivity(intent: Intent) {
                if (intent.data != null) throw ActivityNotFoundException()
                super.startActivity(intent)
            }
        }
        assertTrue(LocalSearchIndex.openUsageAccessSettings(listOnly))
        val list = shadowOf(app).nextStartedActivity
        assertEquals(Settings.ACTION_USAGE_ACCESS_SETTINGS, list.action)
        assertNull(list.data)

        val blocked = object : ContextWrapper(app) {
            override fun startActivity(intent: Intent) {
                throw SecurityException()
            }
        }
        assertFalse(LocalSearchIndex.openUsageAccessSettings(blocked))
    }

    private fun setAccess(mode: Int) {
        shadowOf(app.getSystemService(AppOpsManager::class.java)).setMode(
            AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), app.packageName, mode,
        )
    }

    private fun event(pkg: String, time: ZonedDateTime, type: Int = Event.ACTIVITY_RESUMED, activity: String = "Main") {
        shadowOf(app.getSystemService(UsageStatsManager::class.java)).addEvent(
            EventBuilder.buildEvent().setPackage(pkg).setClass(activity)
                .setTimeStamp(time.toInstant().toEpochMilli()).setEventType(type).build(),
        )
    }
}
