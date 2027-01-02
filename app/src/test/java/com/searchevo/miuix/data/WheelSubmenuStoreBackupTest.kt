package com.searchevo.miuix.data

import android.graphics.Bitmap
import android.net.Uri
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], manifest = Config.NONE)
@ConscryptMode(ConscryptMode.Mode.OFF)
class WheelSubmenuStoreBackupTest {

    private val app get() = RuntimeEnvironment.getApplication()
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Test
    fun `old JSON without submenu fields decodes cleanly with defaults`() {
        val oldSlotJson = """{"id":"w1","label":"微信","type":"APP","packageName":"com.tencent.mm"}"""
        val slot = json.decodeFromString(WheelSlotItem.serializer(), oldSlotJson)
        assertTrue(slot.children.isEmpty())

        val oldEdgeJson = """{"overlayEnabled":true}"""
        val edge = json.decodeFromString(EdgeConfig.serializer(), oldEdgeJson)
        assertTrue(edge.wheelSubmenuEnabled)
        assertEquals(EdgeConfig.DEFAULT_SUBMENU_HOLD_MS, edge.wheelSubmenuHoldMs)
    }

    @Test
    fun `normalize caps counts, strips grandchildren, deduplicates IDs, and clamps hold duration`() = runBlocking {
        val store = SettingsStore(app)
        val grandChild = WheelSlotItem("gc", "孙级", WheelSlotType.BUILTIN, EdgeTriggerAction.QR_SCAN)
        val rawChildren = List(10) { idx ->
            WheelSlotItem("dup", "子项$idx", WheelSlotType.BUILTIN, EdgeTriggerAction.MAIN_APP, children = listOf(grandChild))
        }
        val rawSlots = List(14) { idx ->
            WheelSlotItem("dup", "父项$idx", WheelSlotType.BUILTIN, EdgeTriggerAction.OVERLAY_SEARCH, children = rawChildren)
        }
        store.replaceSettings(
            UserSettings(
                wheelSlots = rawSlots,
                edgeConfig = EdgeConfig(wheelSubmenuHoldMs = 50),
            ),
        )
        val saved = store.settingsFlow.first()
        assertEquals(12, saved.wheelSlots.size)
        assertEquals(EdgeConfig.SUBMENU_HOLD_MS_RANGE.first, saved.edgeConfig.wheelSubmenuHoldMs)

        val allIds = HashSet<String>()
        for (slot in saved.wheelSlots) {
            assertTrue("parent ID must be unique", allIds.add(slot.id))
            assertEquals(8, slot.children.size)
            for (child in slot.children) {
                assertTrue("child ID must be unique", allIds.add(child.id))
                assertTrue("grandchildren must be stripped", child.children.isEmpty())
            }
        }

        store.updateEdgeConfig { it.copy(wheelSubmenuHoldMs = 9999) }
        assertEquals(EdgeConfig.SUBMENU_HOLD_MS_RANGE.last, store.settingsFlow.first().edgeConfig.wheelSubmenuHoldMs)
    }

    @Test
    fun `twelve parents survive add reorder export restore and original format import`() = runBlocking {
        val store = SettingsStore(app)
        val slots = List(13) { WheelSlotItem("id$it", "应用$it", WheelSlotType.APP, packageName = "example.app$it") }
        store.replaceSettings(UserSettings(wheelSlots = slots.take(8)))
        slots.drop(8).forEach { store.addWheelSlot(it) }
        val expected = slots.take(12).map { it.packageName }
        assertEquals(expected, store.settingsFlow.first().wheelSlots.map { it.packageName })
        val currentSlots = store.settingsFlow.first().wheelSlots
        store.setWheelSlotsOrder(listOf(currentSlots.last()) + currentSlots.dropLast(1))
        val reordered = store.settingsFlow.first()
        assertEquals(expected.last(), reordered.wheelSlots.first().packageName)

        val file = File.createTempFile("wheel_", ".evoBak", app.cacheDir)
        try {
            val uri = Uri.fromFile(file)
            assertTrue(BackupManager.exportBackupToUri(app, uri, reordered).isSuccess)
            val restored = BackupManager.importBackupFromUri(app, uri, UserSettings()).second
            assertEquals(reordered.wheelSlots, restored?.wheelSlots)
            val items = slots.joinToString { """{"type":"OPEN_APP","pkg":"${it.packageName}"}""" }
            file.writeText("""{"corner":[$items]}""")
            val imported = BackupManager.importBackupFromUri(app, uri, UserSettings()).second
            assertEquals(expected, imported?.wheelSlots?.map { it.packageName })
        } finally {
            file.delete()
        }
    }

    @Test
    fun `child CRUD operations update parent slot atomically`() = runBlocking {
        val store = SettingsStore(app)
        val parent = WheelSlotItem("p1", "微信", WheelSlotType.APP, packageName = "com.tencent.mm")
        store.replaceSettings(UserSettings(wheelSlots = listOf(parent)))

        store.addWheelChild("p1", WheelSlotItem("", "扫一扫", WheelSlotType.BUILTIN, EdgeTriggerAction.QR_SCAN))
        store.addWheelChild("p1", WheelSlotItem("", "付款码", WheelSlotType.BUILTIN, EdgeTriggerAction.MAIN_APP))
        val afterAdd = store.settingsFlow.first().wheelSlots.single()
        assertEquals(2, afterAdd.children.size)
        assertTrue(afterAdd.hasSubmenu)

        val firstId = afterAdd.children[0].id
        val secondId = afterAdd.children[1].id
        store.setWheelChildrenOrder("p1", listOf(afterAdd.children[1], afterAdd.children[0]))
        val afterReorder = store.settingsFlow.first().wheelSlots.single()
        assertEquals(listOf(secondId, firstId), afterReorder.children.map { it.id })

        store.updateWheelChildIcon("p1", firstId, "/tmp/custom_child.png")
        assertEquals(
            "/tmp/custom_child.png",
            store.settingsFlow.first().wheelSlots.single().children.first { it.id == firstId }.customIconPath,
        )

        store.removeWheelChild("p1", secondId)
        assertEquals(listOf(firstId), store.settingsFlow.first().wheelSlots.single().children.map { it.id })

        // Duplicate top-level slot, duplicate child, and parent-as-child are rejected
        store.addWheelSlot(WheelSlotItem("", "微信重复", WheelSlotType.APP, packageName = "com.tencent.mm"))
        assertEquals(1, store.settingsFlow.first().wheelSlots.size)

        store.addWheelChild("p1", WheelSlotItem("", "扫一扫重复", WheelSlotType.BUILTIN, EdgeTriggerAction.QR_SCAN))
        store.addWheelChild("p1", WheelSlotItem("", "微信自己", WheelSlotType.APP, packageName = "com.tencent.mm"))
        assertEquals(1, store.settingsFlow.first().wheelSlots.single().children.size)
    }

    @Test
    fun `backup export and import recursively preserve child icons and shell children while filtering command URIs`() = runBlocking {
        val childIcon = File.createTempFile("child_icon_", ".png", app.cacheDir).apply {
            val bmp = Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888)
            outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            bmp.recycle()
        }
        val backupFile = File.createTempFile("submenu_backup_", ".evoBak", app.cacheDir)
        try {
            val shellChild = WheelSlotItem(
                id = "c_shell",
                label = "重启UI",
                type = WheelSlotType.SHORTCUT,
                shortcutType = ShortcutType.SHELL,
                shellCommand = "pkill com.android.systemui",
                customIconPath = childIcon.absolutePath,
            )
            val blockedChild = WheelSlotItem(
                id = "c_blocked",
                label = "旧命令",
                type = WheelSlotType.SHORTCUT,
                uri = "shell reboot",
            )
            val parent = WheelSlotItem(
                id = "p_main",
                label = "工具组",
                type = WheelSlotType.BUILTIN,
                action = EdgeTriggerAction.OVERLAY_SEARCH,
                children = listOf(shellChild, blockedChild),
            )
            val original = UserSettings(wheelSlots = listOf(parent))

            val uri = Uri.fromFile(backupFile)
            val exportRes = BackupManager.exportBackupToUri(app, uri, original)
            assertTrue(exportRes.isSuccess)
            assertEquals(1, exportRes.getOrNull())

            val (summary, restored) = BackupManager.importBackupFromUri(app, uri, UserSettings())
            assertTrue(summary.success)
            assertNotNull(restored)
            val restoredParent = restored!!.wheelSlots.single()
            assertEquals(1, restoredParent.children.size)
            val restoredChild = restoredParent.children.single()
            assertEquals("c_shell", restoredChild.id)
            assertTrue(restoredChild.isShellShortcut)
            assertEquals("pkill com.android.systemui", restoredChild.shellCommand)
            assertTrue("restored child icon should exist", restoredChild.customIconPath.isNotBlank())
            assertTrue(File(restoredChild.customIconPath).exists())
        } finally {
            childIcon.delete()
            backupFile.delete()
        }
    }

    @Test
    fun `custom wheel center slot normalizes and round-trips through store and backup`() = runBlocking {
        val store = SettingsStore(app)
        val customApp = WheelSlotItem(
            id = "raw_id",
            label = "自定义应用",
            type = WheelSlotType.APP,
            packageName = "com.example.quickapp",
            children = listOf(
                WheelSlotItem("unused", "子项", WheelSlotType.BUILTIN, EdgeTriggerAction.MAIN_APP),
            ),
        )
        store.replaceSettings(UserSettings(edgeConfig = EdgeConfig(wheelCenterSlot = customApp)))
        val saved = store.settingsFlow.first().edgeConfig.wheelCenterSlot
        assertNotNull(saved)
        assertEquals("wheel_center", saved!!.id)
        assertEquals("com.example.quickapp", saved.packageName)
        assertTrue(saved.children.isEmpty())

        val backupFile = File.createTempFile("center_slot_backup_", ".evoBak", app.cacheDir)
        try {
            val uri = Uri.fromFile(backupFile)
            val exported = BackupManager.exportBackupToUri(app, uri, store.settingsFlow.first())
            assertTrue(exported.isSuccess)
            val (summary, restored) = BackupManager.importBackupFromUri(app, uri, UserSettings())
            assertTrue(summary.success)
            assertEquals("com.example.quickapp", restored?.edgeConfig?.wheelCenterSlot?.packageName)
        } finally {
            backupFile.delete()
        }

        // Selecting default OVERLAY_SEARCH normalizes back to null (default).
        store.replaceSettings(
            UserSettings(
                edgeConfig = EdgeConfig(
                    wheelCenterSlot = WheelSlotItem("x", "悬浮快搜", WheelSlotType.BUILTIN, EdgeTriggerAction.OVERLAY_SEARCH),
                ),
            ),
        )
        assertEquals(null, store.settingsFlow.first().edgeConfig.wheelCenterSlot)
    }
}
