package com.searchevo.miuix.data

import android.content.Intent
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], manifest = Config.NONE)
@ConscryptMode(ConscryptMode.Mode.OFF)
class PublishedShortcutStoreTest {
    @Test
    fun `scan refresh repairs matching published actions without hiding two actions with the same title`() = runBlocking {
        val store = SettingsStore(RuntimeEnvironment.getApplication())
        val recent = shortcut("recent")
        val compose = shortcut("compose")
        val previous = recent.copy(
            name = "我的笔记 · 打开",
            category = "个人",
            uri = "intent:#Intent;package=com.example.notes;end",
            customIconPath = "my-icon.png",
        )
        store.replaceSettings(UserSettings(shortcuts = listOf(previous), enableRootBrowserSync = true))

        repeat(2) { store.mergeDiscoveredShortcuts(listOf(recent, compose)) }

        val entries = store.settingsFlow.first().shortcuts
        assertEquals(listOf(recent.id, compose.id), entries.map { it.id })
        assertEquals(previous.copy(uri = recent.uri), entries.first())
        assertEquals(listOf("recent", "compose"), entries.map {
            Intent.parseUri(it.uri, Intent.URI_INTENT_SCHEME).getStringExtra("destination")
        })
    }

    private fun shortcut(id: String) = AppShortcutItem(
        id = "sys_dyn_com.example.notes_$id",
        name = "笔记应用 · 打开",
        category = "笔记应用",
        packageName = "com.example.notes",
        uri = "intent:#Intent;action=android.intent.action.RUN;component=com.example.notes/.MainActivity;S.destination=$id;end",
    )
}
