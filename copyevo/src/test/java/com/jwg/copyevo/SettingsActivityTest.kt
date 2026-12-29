package com.jwg.copyevo

import android.os.Bundle
import android.os.Looper
import android.view.ViewGroup
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.core.view.descendants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w360dp-h1080dp-xhdpi")
@ConscryptMode(ConscryptMode.Mode.OFF)
class SettingsActivityTest {
    @Test
    fun `OCR mode dropdown keeps the chosen mode and capture launches the local plugin`() {
        val controller = Robolectric.buildActivity(SettingsActivity::class.java)
            .create(Bundle()).start().resume().visible().windowFocusChanged(true)
        try {
            val activity = controller.get()
            val root = (activity.window.decorView as ViewGroup).descendants.filterIsInstance<ViewRootForTest>().first()
            fun click(id: Int) {
                val label = activity.getString(id)
                fun find(node: SemanticsNode): SemanticsNode? {
                    if (node.config.contains(SemanticsActions.OnClick) &&
                        node.config.getOrNull(SemanticsProperties.Text)?.any { it.text == label } == true
                    ) return node
                    return node.children.firstNotNullOfOrNull(::find)
                }
                repeat(60) {
                    Snapshot.sendApplyNotifications()
                    shadowOf(Looper.getMainLooper()).idleFor(32, TimeUnit.MILLISECONDS)
                    root.measureAndLayoutForTest()
                    val node = find(root.semanticsOwner.rootSemanticsNode) ?: return@repeat
                    assertTrue(node.config[SemanticsActions.OnClick].action!!.invoke())
                    return
                }
                error("Missing action: $label")
            }
            click(R.string.settings_ocr_mode)
            click(R.string.settings_ocr_mode_fast)
            shadowOf(Looper.getMainLooper()).idleFor(1, TimeUnit.SECONDS)
            assertEquals(OcrMode.FAST, AppSettings.readSnapshot(activity).ocrMode)
            click(R.string.settings_run_ocr)
            val intent = shadowOf(activity).nextStartedActivity
            assertEquals("com.jwg.copyevo.action.OCR", intent.action)
            assertEquals(activity.packageName, intent.`package`)
        } finally {
            controller.pause().stop().destroy()
            shadowOf(Looper.getMainLooper()).idle()
        }
    }
}
