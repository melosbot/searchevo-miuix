package com.searchevo.miuix.data

import android.content.Intent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], manifest = Config.NONE)
@ConscryptMode(ConscryptMode.Mode.OFF)
class LauncherShortcutsScannerTest {
    @Test
    fun `two actions in the same activity retain their published IDs and arguments`() {
        val parsed = LauncherShortcutsScanner.parseServicePackageXml(
            """
            <package name="com.example.notes">
                <shortcut id="recent" title="笔记" flags="1" rank="1">
                    <intent intent-base="#Intent;action=android.intent.action.RUN;component=com.example.notes/.MainActivity;end">
                        <extras><string name="destination">recent</string></extras>
                    </intent>
                </shortcut>
                <shortcut id="compose" title="笔记" flags="1" rank="0">
                    <intent intent-base="#Intent;action=android.intent.action.RUN;component=com.example.notes/.MainActivity;end">
                        <extras><string name="destination">compose &amp; edit</string></extras>
                    </intent>
                </shortcut>
            </package>
            """.trimIndent(),
            pkg = "com.example.notes",
            appLabel = "笔记应用",
            appRes = null,
        )

        assertEquals(listOf("sys_dyn_com.example.notes_compose", "sys_dyn_com.example.notes_recent"), parsed.map { it.id })
        val intents = parsed.map { Intent.parseUri(it.uri, Intent.URI_INTENT_SCHEME) }
        assertEquals(listOf("compose & edit", "recent"), intents.map { it.getStringExtra("destination") })
        assertEquals(listOf("com.example.notes.MainActivity"), intents.map { it.component?.className }.distinct())
        assertEquals(listOf(Intent.ACTION_RUN), intents.map { it.action }.distinct())
    }

    @Test
    fun `only enabled same-package actions with serializable intent arguments are exposed`() {
        val parsed = LauncherShortcutsScanner.parseServicePackageXml(
            """
            <package name="com.example.notes">
                <shortcut id="open" title="打开" flags="1">
                    <intent intent-base="notes://compose#Intent;action=android.intent.action.VIEW;end">
                        <extras>
                            <string name="text"></string>
                            <boolean name="reuse" value="true" />
                            <long name="noteId" value="41000000000" />
                        </extras>
                    </intent>
                    <extras><string name="metadata">not an intent argument</string></extras>
                </shortcut>
                <shortcut id="unavailable" title="禁用" flags="65">
                    <intent intent-base="#Intent;component=com.example.notes/.MainActivity;end" />
                </shortcut>
                <shortcut id="external" title="外部" flags="1">
                    <intent intent-base="#Intent;component=com.example.calendar/.MainActivity;end" />
                </shortcut>
                <shortcut id="unknown" title="缺少目标" flags="1"><intent /></shortcut>
                <shortcut id="array" title="数组参数" flags="1">
                    <intent intent-base="#Intent;component=com.example.notes/.MainActivity;end">
                        <extras><int-array name="noteIds" num="1"><item value="4" /></int-array></extras>
                    </intent>
                </shortcut>
            </package>
            """.trimIndent(),
            pkg = "com.example.notes",
            appLabel = "笔记应用",
            appRes = null,
        )

        val action = parsed.single()
        assertEquals("sys_dyn_com.example.notes_open", action.id)
        val intent = Intent.parseUri(action.uri, Intent.URI_INTENT_SCHEME)
        assertEquals("com.example.notes", intent.`package`)
        assertEquals("notes://compose", intent.dataString)
        assertEquals("", intent.getStringExtra("text"))
        assertEquals(true, intent.getBooleanExtra("reuse", false))
        assertEquals(41000000000L, intent.getLongExtra("noteId", 0L))
        assertFalse(intent.hasExtra("metadata"))
    }
}
