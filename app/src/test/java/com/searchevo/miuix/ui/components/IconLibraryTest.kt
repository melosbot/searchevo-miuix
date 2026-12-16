package com.searchevo.miuix.ui.components

import androidx.core.graphics.PathParser
import com.searchevo.miuix.data.EdgeTriggerAction
import com.searchevo.miuix.data.IconStorage
import kotlinx.coroutines.runBlocking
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
class IconLibraryTest {

    @Test
    fun `MiuixIconsCatalog includes all 580 unique symbols and renders crisp PNGs`() = runBlocking {
        val entries = MiuixIconsCatalog.load()
        assertEquals(MiuixIconsCatalog.TOTAL_COUNT, entries.size)
        assertEquals(MiuixIconsCatalog.TOTAL_COUNT, entries.map { it.id }.toSet().size)
        assertTrue(entries.all { it.searchBlob.isNotEmpty() && it.searchBlob == it.searchBlob.lowercase() })

        val searchEntry = entries.first { it.id == "Search" }
        val badgeBmp = IconLibraryRenderer.renderMiuixIconToBitmap(
            symbol = searchEntry.symbol,
            style = IconBadgeStyle.OCEAN_BLUE,
            sizePx = 128,
        )
        assertEquals(128, badgeBmp.width)
        assertEquals(128, badgeBmp.height)

        val transparentBmp = IconLibraryRenderer.renderMiuixIconToBitmap(
            symbol = searchEntry.symbol,
            style = IconBadgeStyle.TRANSPARENT_WHITE,
            sizePx = 128,
        )
        assertEquals(128, transparentBmp.width)
        assertEquals(0, transparentBmp.getPixel(0, 0))

        val context = RuntimeEnvironment.getApplication()
        val savedPath = IconLibraryRenderer.saveMiuixIcon(context, searchEntry, IconBadgeStyle.TERMINAL_DARK, "test_sym")
        assertNotNull(savedPath)
        val file = File(savedPath!!)
        assertTrue(file.exists() && file.length() > 100)
        assertNotNull(IconStorage.loadBitmap(savedPath))
    }

    @Test
    fun `Lucide TSV asset parses all 2197 icons with valid Android SVG path data and renders PNGs`() = runBlocking {
        val assetFile = listOf(
            File("src/main/assets/lucide_icons.tsv"),
            File("app/src/main/assets/lucide_icons.tsv"),
        ).firstOrNull { it.exists() }
        assertNotNull("lucide_icons.tsv asset not found", assetFile)

        val entries = assetFile!!.useLines { LucideIconsCatalog.parseLines(it) }
        assertEquals(LucideIconsCatalog.TOTAL_COUNT, entries.size)
        assertEquals(LucideIconsCatalog.TOTAL_COUNT, entries.map { it.id }.toSet().size)
        assertTrue(entries.all { it.searchBlob.isNotEmpty() && it.searchBlob == it.searchBlob.lowercase() })

        // Verify every single Lucide icon's path data parses cleanly with AndroidX PathParser.
        for (entry in entries) {
            assertTrue("empty paths for ${entry.id}", entry.paths.isNotEmpty())
            for (d in entry.paths) {
                assertNotNull("invalid SVG path in Lucide icon ${entry.id}: $d", PathParser.createPathFromPathData(d))
            }
        }

        val terminal = entries.first { it.id == "terminal" }
        val bmp = IconLibraryRenderer.renderLucideIconToBitmap(terminal.paths, IconBadgeStyle.TERMINAL_DARK, sizePx = 128)
        assertEquals(128, bmp.width)
        assertEquals(128, bmp.height)

        val context = RuntimeEnvironment.getApplication()
        val savedPath = IconLibraryRenderer.saveLucideIcon(context, terminal, IconBadgeStyle.OCEAN_BLUE, "test_lucide")
        assertNotNull(savedPath)
        assertTrue(File(savedPath!!).exists() && File(savedPath).length() > 100)
        assertNotNull(IconStorage.loadBitmap(savedPath))
    }

    @Test
    fun `BuiltinActionIcons renders Miuix symbols for all actions and Lucide terminal for Shell`() {
        val context = RuntimeEnvironment.getApplication()
        for (action in EdgeTriggerAction.entries) {
            val bmp = BuiltinActionIcons.loadBitmap(context, action, sizePx = 128)
            assertEquals(128, bmp.width)
            assertEquals(128, bmp.height)
        }
        val shellBmp = BuiltinActionIcons.loadShellShortcutBitmap(context, sizePx = 128)
        assertEquals(128, shellBmp.width)
        assertEquals(128, shellBmp.height)
    }
}
