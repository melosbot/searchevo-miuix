package com.searchevo.miuix.service

import android.graphics.Rect
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import com.searchevo.miuix.MainActivity
import com.searchevo.miuix.OverlaySearchActivity
import com.searchevo.miuix.ScreenContentActivity
import com.searchevo.miuix.data.EdgeConfig
import com.searchevo.miuix.data.EdgeTriggerAction
import com.searchevo.miuix.data.EdgeTriggerMode
import com.searchevo.miuix.data.FloatingGlassStyle
import com.searchevo.miuix.data.ItemDisplayMode
import com.searchevo.miuix.data.WheelSlotItem
import com.searchevo.miuix.data.WheelSlotType
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode
import org.robolectric.shadows.ShadowLooper
import org.robolectric.shadows.ShadowWindowManagerImpl
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], manifest = Config.NONE, qualifiers = "w400dp-h800dp-mdpi")
@ConscryptMode(ConscryptMode.Mode.OFF)
class EdgeHandleControllerTest {
    private val app = RuntimeEnvironment.getApplication()
    private val wm = app.getSystemService(WindowManager::class.java)
    private var fakeClockMs = 1_000L
    private val controller = EdgeHandleController(app, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY) { fakeClockMs }
    private val config = EdgeConfig(overlayEnabled = true, hapticFeedback = false)
    private val views get() = (shadowOf(wm) as ShadowWindowManagerImpl).views
    private val wheels get() = views.filterIsInstance<PieWheelOverlayView>()
    private val wheel get() = wheels.singleOrNull { it.visibility == View.VISIBLE }
    private fun handleAt(x: Int, y: Int) = views.single { it !is PieWheelOverlayView && bounds(it).contains(x, y) }
    private val slots = List(6) {
        WheelSlotItem("$it", "Test", WheelSlotType.BUILTIN, EdgeTriggerAction.MAIN_APP, customIconPath = "missing.png")
    }
    private var time = 0L

    private fun View.touch(action: Int, x: Int, y: Int) {
        time += 8
        val event = MotionEvent.obtain(0L, time, action, x.toFloat(), y.toFloat(), 0)
        try {
            assertTrue(dispatchTouchEvent(event))
        } finally {
            event.recycle()
        }
    }

    @After
    fun tearDown() = controller.clear()

    private fun bounds(view: View): Rect {
        val p = view.layoutParams as WindowManager.LayoutParams
        return Rect().also {
            Gravity.apply(p.gravity, p.width, p.height, wm.currentWindowMetrics.bounds, p.x, p.y, it, View.LAYOUT_DIRECTION_LTR)
        }
    }

    @Test
    fun `one hidden wheel follows distance from first move in either direction and fades back on retreat`() {
        controller.applyConfig(config.copy(wheelTriggerSlopDp = 24), slots)
        val prepared = wheels.single()
        val params = prepared.layoutParams as WindowManager.LayoutParams
        assertTrue(params.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE != 0)
        assertNull(wheel)
        for ((x, y) in listOf(5 to 755, 345 to 795)) {
            val target = handleAt(x, y)
            val sign = if (x < 200) 1 else -1
            target.touch(MotionEvent.ACTION_DOWN, x, y)
            assertNull(wheel)
            target.touch(MotionEvent.ACTION_MOVE, x, y - 3)
            assertSame(prepared, wheel)
            assertEquals(3f / 75f, prepared.alpha, 0.001f)
            target.touch(MotionEvent.ACTION_MOVE, x + sign * 10, y - 40)
            assertEquals(0.55f, prepared.alpha, 0.001f)
            target.touch(MotionEvent.ACTION_MOVE, x + sign * 80, y)
            assertEquals(1f, prepared.alpha, 0f)
            val blur = params.blurBehindRadius
            target.touch(MotionEvent.ACTION_MOVE, x + sign * 9, y - 12)
            assertEquals(0.2f, prepared.alpha, 0.001f)
            assertTrue(params.blurBehindRadius < blur)
            target.touch(MotionEvent.ACTION_CANCEL, x, y)
            assertNull(wheel)
            assertEquals(0, params.blurBehindRadius)
            assertNull(shadowOf(app).nextStartedActivity)
        }
    }

    @Test
    fun `corner main action uses an open distance interval and a small reversal is not a tap`() {
        controller.applyConfig(config.copy(allowTapTrigger = true, shortSwipeAction = EdgeTriggerAction.MAIN_APP), slots)
        val target = handleAt(5, 795)
        for (distance in listOf(30, 31, 174, 175, 3)) {
            target.touch(MotionEvent.ACTION_DOWN, 5, 795)
            target.touch(MotionEvent.ACTION_MOVE, 5, 720)
            target.touch(MotionEvent.ACTION_UP, 5, 795 - distance)
            val expected = if (distance in 31..174) OverlaySearchActivity::class.java.name else null
            assertEquals(expected, shadowOf(app).nextStartedActivity?.component?.className)
            assertNull(wheel)
        }
        target.touch(MotionEvent.ACTION_DOWN, 5, 795)
        target.touch(MotionEvent.ACTION_MOVE, 6, 793)
        target.touch(MotionEvent.ACTION_UP, 5, 792)
        assertEquals(MainActivity::class.java.name, shadowOf(app).nextStartedActivity?.component?.className)
    }

    @Test
    fun `a second arm cannot take over or release another fingers selection`() {
        controller.applyConfig(config, slots)
        val upright = handleAt(5, 755)
        val bottom = handleAt(50, 795)
        upright.touch(MotionEvent.ACTION_DOWN, 5, 755)
        upright.touch(MotionEvent.ACTION_MOVE, 160, 640)
        bottom.touch(MotionEvent.ACTION_DOWN, 50, 795)
        bottom.touch(MotionEvent.ACTION_MOVE, 50, 720)
        bottom.touch(MotionEvent.ACTION_UP, 50, 720)
        assertNull(shadowOf(app).nextStartedActivity)
        assertEquals(1, wheel?.selectedIndex)
        upright.touch(MotionEvent.ACTION_CANCEL, 160, 640)
        upright.touch(MotionEvent.ACTION_UP, 160, 640)
        assertNull(wheel)
        assertNull(shadowOf(app).nextStartedActivity)
    }

    @Test
    fun `swiping to the twelfth corner or side entry executes only that entry on release`() {
        val full = List(12) { index ->
            slots.first().copy(id = "$index", action = if (index == 11) EdgeTriggerAction.MAIN_APP else EdgeTriggerAction.NONE)
        }
        controller.applyConfig(config, full)
        val corner = CornerWheelLayout(400, 800, 12, 1f, 156f, 54f)
        val side = SideWheelLayout(400, 800, 10f, 400f, true, 12, 1f, 156f, 78f, 54f)
        for ((y, orb) in listOf(795 to corner.left.last(), 400 to side.orbs.last())) {
            val target = handleAt(5, y)
            target.touch(MotionEvent.ACTION_DOWN, 5, y)
            target.touch(MotionEvent.ACTION_MOVE, orb.cx.toInt(), orb.cy.toInt())
            assertEquals(11, wheel?.selectedIndex)
            assertNull(shadowOf(app).nextStartedActivity)
            target.touch(MotionEvent.ACTION_UP, orb.cx.toInt(), orb.cy.toInt())
            assertEquals(MainActivity::class.java.name, shadowOf(app).nextStartedActivity?.component?.className)
            assertNull(wheel)
        }
    }

    @Test
    fun `ordinary sides still wait for the configured slop and leave the prepared corner alone`() {
        for (slop in listOf(4, 8, 24)) {
            controller.applyConfig(config.copy(wheelTriggerSlopDp = slop), slots)
            val target = handleAt(5, 400)
            target.touch(MotionEvent.ACTION_DOWN, 5, 400)
            target.touch(MotionEvent.ACTION_MOVE, 5 + slop, 400)
            assertNull(wheel)
            target.touch(MotionEvent.ACTION_MOVE, 6 + slop, 400)
            assertEquals(PieWheelOverlayView.PiePointerZone.CENTER_QUICK_SEARCH, wheel?.pointerZone)
            assertEquals(2, wheels.size)
            target.touch(MotionEvent.ACTION_CANCEL, 6 + slop, 400)
            assertNull(wheel)
            assertEquals(1, wheels.size)
        }
    }

    @Test
    fun `either arm reaches the same fixed mirrored icon and cancels without activation`() {
        controller.applyConfig(config, slots)
        for (left in listOf(true, false)) {
            val sign = if (left) 1 else -1
            for ((inset, up) in listOf(5 to 5, 5 to 45, 55 to 5)) {
                val x = if (left) inset else 400 - inset
                val y = 800 - up
                val target = handleAt(x, y)
                target.touch(MotionEvent.ACTION_DOWN, x, y)
                target.touch(MotionEvent.ACTION_MOVE, x + sign * 40, y - 40)
                assertEquals(PieWheelOverlayView.PiePointerZone.CENTER_QUICK_SEARCH, wheel?.pointerZone)
                val iconX = if (left) 160 else 240
                target.touch(MotionEvent.ACTION_MOVE, iconX, 640)
                assertEquals(1, wheel?.selectedIndex)
                target.touch(MotionEvent.ACTION_CANCEL, iconX, 640)
                assertNull(wheel)
                assertNull(shadowOf(app).nextStartedActivity)
            }
        }
    }

    @Test
    fun `release uses the final point and never snaps a distant finger to an icon by angle`() {
        controller.applyConfig(config, slots)
        val target = handleAt(5, 795)
        target.touch(MotionEvent.ACTION_DOWN, 5, 795)
        target.touch(MotionEvent.ACTION_MOVE, 160, 640)
        assertEquals(PieWheelOverlayView.PiePointerZone.SLOT, wheel?.pointerZone)
        target.touch(MotionEvent.ACTION_UP, 5, 540)
        assertNull(shadowOf(app).nextStartedActivity)
        assertNull(wheel)

        target.touch(MotionEvent.ACTION_DOWN, 5, 795)
        target.touch(MotionEvent.ACTION_MOVE, 5, 540)
        assertEquals(PieWheelOverlayView.PiePointerZone.CANCEL_OUT_OF_RANGE, wheel?.pointerZone)
        target.touch(MotionEvent.ACTION_UP, 160, 640)
        assertEquals(MainActivity::class.java.name, shadowOf(app).nextStartedActivity?.component?.className)
        assertNull(wheel)
    }

    @Test
    fun `rebuild and sleep discard active gestures and stale slot and style state`() {
        controller.applyConfig(config, slots)
        val initial = wheels.single()
        controller.applyConfig(config, slots)
        assertSame(initial, wheels.single())
        val target = handleAt(5, 795)
        target.touch(MotionEvent.ACTION_DOWN, 5, 795)
        target.touch(MotionEvent.ACTION_MOVE, 160, 640)
        val edited = slots.map { it.copy(action = EdgeTriggerAction.NONE) }
        controller.applyConfig(config, edited)
        val replaced = wheels.single()
        assertNotSame(initial, replaced)
        assertNull(wheel)
        controller.applyConfig(config, edited, ItemDisplayMode.TEXT_ONLY)
        assertNotSame(replaced, wheels.single())
        controller.applyConfig(config, edited, ItemDisplayMode.TEXT_ONLY, FloatingGlassStyle(enableGlassBlur = false))
        val updated = handleAt(5, 795)
        updated.touch(MotionEvent.ACTION_DOWN, 5, 795)
        updated.touch(MotionEvent.ACTION_MOVE, 160, 640)
        assertEquals(EdgeTriggerAction.NONE, wheel?.getSelectedSlot()?.action)
        assertEquals(0, (wheel!!.layoutParams as WindowManager.LayoutParams).blurBehindRadius)
        controller.setScreenInteractive(false)
        assertTrue(views.isEmpty())
        controller.setScreenInteractive(true)
        assertNull(wheel)
        assertEquals(1, wheels.size)
        controller.applyConfig(config.copy(cornerGestureEnabled = false), slots)
        assertTrue(wheels.isEmpty())
        assertNull(shadowOf(app).nextStartedActivity)
    }

    @Test
    fun `accessibility overlays retain the bottom L and remove all windows when disabled`() {
        val type = WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
        val accessibility = EdgeHandleController(app, type)
        try {
            accessibility.applyConfig(config, slots)
            assertTrue(views.all { (it.layoutParams as WindowManager.LayoutParams).type == type })
            val bottom = handleAt(355, 795)
            val arm = handleAt(395, 755)
            assertEquals(0, (bottom.layoutParams as WindowManager.LayoutParams).fitInsetsTypes)
            assertEquals(0, (arm.layoutParams as WindowManager.LayoutParams).fitInsetsTypes)
            bottom.touch(MotionEvent.ACTION_DOWN, 355, 795)
            bottom.touch(MotionEvent.ACTION_MOVE, 345, 755)
            assertEquals(PieWheelOverlayView.PiePointerZone.CENTER_QUICK_SEARCH, wheel?.pointerZone)
            accessibility.applyConfig(config.copy(overlayEnabled = false), slots)
            assertTrue(views.isEmpty())
            assertNull(shadowOf(app).nextStartedActivity)
        } finally {
            accessibility.clear()
        }
    }

    @Test
    fun `direct mode still requires a deliberate inward diagonal and fires only on release`() {
        controller.applyConfig(config.copy(triggerMode = EdgeTriggerMode.DIRECT_SWIPE, cornerAction = EdgeTriggerAction.MAIN_APP), slots)
        val target = views.single { bounds(it).contains(395, 788) }
        for (inward in listOf(0, 17, 18)) {
            target.touch(MotionEvent.ACTION_DOWN, 395, 788)
            target.touch(MotionEvent.ACTION_MOVE, 395 - inward, 748)
            assertNull(wheel)
            assertNull(shadowOf(app).nextStartedActivity)
            target.touch(MotionEvent.ACTION_UP, 395 - inward, 748)
            assertEquals(inward == 18, shadowOf(app).nextStartedActivity != null)
        }
    }

    @Test
    fun `each L has two thin arms a single elbow and an untouched interior independent of side strips`() {
        controller.applyConfig(config, emptyList())
        assertEquals(6, views.size)
        controller.applyConfig(config.copy(leftEdgeEnabled = false, rightEdgeEnabled = false, edgeWidthDp = 40), emptyList())
        val targets = views.map(::bounds)
        assertEquals(4, targets.size)
        for (x in 0..61) for (y in 0..61) {
            val expected = if ((x < 60 && y < 10) || (x < 10 && y < 60)) 1 else 0
            assertEquals(expected, targets.count { it.contains(x, 799 - y) })
            assertEquals(expected, targets.count { it.contains(399 - x, 799 - y) })
        }
        controller.applyConfig(config.copy(cornerGestureEnabled = false), emptyList())
        assertEquals(2, views.size)
        assertFalse(views.any { bounds(it).bottom == 800 })
    }

    @Test
    fun `resizing preview updates all four exclusion rectangles and never covers a side strip`() {
        val resized = config.copy(
            cornerHorizontalWidthDp = 83, cornerHorizontalHeightDp = 15,
            cornerVerticalWidthDp = 7, cornerVerticalHeightDp = 120,
            edgeVerticalBias = 0.9f, previewVisible = true,
        )
        for (exclude in listOf(true, false)) {
            controller.applyConfig(resized.copy(hyperOsAntiConflict = exclude), emptyList())
            val (corners, sides) = views.partition { bounds(it).bottom > 680 }
            assertEquals(2, sides.size)
            assertEquals(
                setOf(Rect(0, 785, 83, 800), Rect(0, 680, 7, 785), Rect(317, 785, 400, 800), Rect(393, 680, 400, 785)),
                corners.map(::bounds).toSet(),
            )
            for (corner in corners) {
                assertFalse(sides.any { Rect.intersects(bounds(it), bounds(corner)) })
                val rect = Rect(0, 0, bounds(corner).width(), bounds(corner).height())
                corner.layout(0, 0, rect.right, rect.bottom)
                assertEquals(if (exclude) listOf(rect) else emptyList(), corner.systemGestureExclusionRects)
            }
        }
    }

    @Test
    fun `corner stationary hold expands submenu in single window, executes child, and cancels at origin or center`() {
        val children = listOf(
            WheelSlotItem("c0", "取词", WheelSlotType.BUILTIN, EdgeTriggerAction.SCREEN_CONTENT, customIconPath = "missing.png"),
            WheelSlotItem("c1", "主界面", WheelSlotType.BUILTIN, EdgeTriggerAction.MAIN_APP, customIconPath = "missing.png"),
        )
        val slotsWithSubmenu = slots.mapIndexed { idx, slot ->
            if (idx == 1) slot.copy(children = children) else slot
        }
        controller.applyConfig(config.copy(wheelSubmenuEnabled = true, wheelSubmenuHoldMs = 600), slotsWithSubmenu)
        val prepared = wheels.single()
        val handle = handleAt(5, 795)

        // 1. Fast release before holdMs still executes Level-1 parent action (MAIN_APP).
        handle.touch(MotionEvent.ACTION_DOWN, 5, 795)
        handle.touch(MotionEvent.ACTION_MOVE, 160, 640)
        assertTrue(controller.hasPendingHoldTimer)
        assertFalse(prepared.isSubmenuActive)
        handle.touch(MotionEvent.ACTION_UP, 160, 640)
        assertFalse(controller.hasPendingHoldTimer)
        assertEquals(MainActivity::class.java.name, shadowOf(app).nextStartedActivity?.component?.className)

        // 2. Stationary hold for 600ms expands submenu in the SAME window, selecting child 0 executes SCREEN_CONTENT.
        handle.touch(MotionEvent.ACTION_DOWN, 5, 795)
        handle.touch(MotionEvent.ACTION_MOVE, 160, 640)
        assertEquals(1, wheels.size)
        repeat(40) {
            fakeClockMs += 20L
            ShadowLooper.shadowMainLooper().idleFor(Duration.ofMillis(20))
        }
        assertSame(prepared, wheel)
        assertEquals(1, wheels.size)
        assertTrue("submenu should expand after stationary hold", prepared.isSubmenuActive)
        assertEquals(1f, prepared.alpha, 0f)
        assertFalse(controller.hasPendingHoldTimer)

        val child0 = prepared.activeSubmenuLayout!!.orbs[0]
        handle.touch(MotionEvent.ACTION_MOVE, child0.cx.toInt(), child0.cy.toInt())
        assertEquals(0, prepared.submenuSelectedIndex)
        handle.touch(MotionEvent.ACTION_UP, child0.cx.toInt(), child0.cy.toInt())
        assertEquals(ScreenContentActivity::class.java.name, shadowOf(app).nextStartedActivity?.component?.className)
        assertNull(wheel)
        assertFalse(prepared.isSubmenuActive)

        // 3. Releasing at origin deadzone or Level-2 center cancels without launching quick search or parent.
        for ((releaseX, releaseY) in listOf(160 to 640, 75 to 725)) {
            handle.touch(MotionEvent.ACTION_DOWN, 5, 795)
            handle.touch(MotionEvent.ACTION_MOVE, 160, 640)
            repeat(40) {
                fakeClockMs += 20L
                ShadowLooper.shadowMainLooper().idleFor(Duration.ofMillis(20))
            }
            assertTrue(prepared.isSubmenuActive)
            handle.touch(MotionEvent.ACTION_UP, releaseX, releaseY)
            assertNull("Level-2 origin/center release must cancel", shadowOf(app).nextStartedActivity)
            assertNull(wheel)
        }
    }

    @Test
    fun `cancel, second pointer, and sleep leave no pending hold timers`() {
        val children = listOf(
            WheelSlotItem("c0", "取词", WheelSlotType.BUILTIN, EdgeTriggerAction.SCREEN_CONTENT, customIconPath = "missing.png"),
            WheelSlotItem("c1", "主界面", WheelSlotType.BUILTIN, EdgeTriggerAction.MAIN_APP, customIconPath = "missing.png"),
        )
        val slotsWithSubmenu = slots.mapIndexed { idx, slot ->
            if (idx == 1) slot.copy(children = children) else slot
        }
        controller.applyConfig(config, slotsWithSubmenu)
        val handle = handleAt(5, 795)

        handle.touch(MotionEvent.ACTION_DOWN, 5, 795)
        handle.touch(MotionEvent.ACTION_MOVE, 160, 640)
        assertTrue(controller.hasPendingHoldTimer)
        handle.touch(MotionEvent.ACTION_POINTER_DOWN, 160, 640)
        assertFalse(controller.hasPendingHoldTimer)
        assertNull(wheel)

        handle.touch(MotionEvent.ACTION_DOWN, 5, 795)
        handle.touch(MotionEvent.ACTION_MOVE, 160, 640)
        assertTrue(controller.hasPendingHoldTimer)
        controller.setScreenInteractive(false)
        assertFalse(controller.hasPendingHoldTimer)
        assertTrue(views.isEmpty())
    }

    @Test
    fun `custom wheel center slot dispatches configured target on center release`() {
        val customCenter = WheelSlotItem(
            id = "wheel_center",
            label = "主界面",
            type = WheelSlotType.BUILTIN,
            action = EdgeTriggerAction.MAIN_APP,
        )
        controller.applyConfig(config.copy(wheelCenterSlot = customCenter), slots)
        val target = handleAt(5, 795)
        target.touch(MotionEvent.ACTION_DOWN, 5, 795)
        target.touch(MotionEvent.ACTION_MOVE, 45, 755)
        assertEquals(PieWheelOverlayView.PiePointerZone.CENTER_QUICK_SEARCH, wheel?.pointerZone)
        target.touch(MotionEvent.ACTION_UP, 45, 755)
        assertEquals(MainActivity::class.java.name, shadowOf(app).nextStartedActivity?.component?.className)
        assertNull(wheel)
    }
}
