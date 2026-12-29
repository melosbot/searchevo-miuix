package com.searchevo.miuix.service

import com.searchevo.miuix.data.AppShortcutItem
import com.searchevo.miuix.data.ThemeModeOption
import com.searchevo.miuix.data.UserSettings
import com.searchevo.miuix.data.toFloatingGlassStyle
import com.searchevo.miuix.data.toWheelSlot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.cos
import kotlin.math.sin

class PieWheelHitTestTest {

    private val anchorX = 0f
    private val anchorY = 500f
    private val innerZoneRadius = 150f
    private val primaryOrbitRadius = 300f
    private val orbRadius = 54f
    private val outerActiveRadius = primaryOrbitRadius + orbRadius * 1.18f + 56f

    private fun buildTestOrbs(): List<PieWheelOverlayView.OrbLayout> {
        val angles = listOf(-60f, -20f, 20f, 60f)
        return angles.mapIndexed { idx, deg ->
            val rad = Math.toRadians(deg.toDouble())
            PieWheelOverlayView.OrbLayout(
                index = idx,
                ring = 0,
                cx = anchorX + (cos(rad) * primaryOrbitRadius).toFloat(),
                cy = anchorY + (sin(rad) * primaryOrbitRadius).toFloat(),
                angleDeg = deg,
                radius = primaryOrbitRadius,
            )
        }
    }

    @Test
    fun `side wheel fits both edges and hits all twelve orbs from high and low gestures`() {
        for ((width, height) in listOf(280 to 610, 393 to 850, 640 to 320)) {
            for (left in listOf(false, true)) for (y in listOf(.16f, .5f, .88f)) {
                val x = if (left) 10f else width - 10f
                val ay = height * y
                for (size in listOf(42f, 54f, 68f)) for (r in listOf(110f, 156f, 240f)) {
                    val layout = SideWheelLayout(width, height, x, ay, left, 12, 1f, r, 116f, size)
                    val radius = layout.orbs.fittedDiameter(size) / 2f
                    assertEquals(12, layout.orbs.size)
                    assertTrue(radius > 0f)
                    for (orb in layout.orbs) {
                        assertTrue(orb.cx in radius..width - radius)
                        assertTrue(orb.cy in radius..height - radius)
                        val hit = PieWheelOverlayView.evaluatePointer(
                            orb.cx, orb.cy, x, ay, 116f,
                            (layout.secondaryRadius ?: layout.primaryRadius) + radius * 1.18f + 28f,
                            layout.primaryRadius, layout.secondaryRadius, SideWheelLayout.SWEEP_DEG,
                            radius, 6f, (orb.index + 1) % 12, layout.orbs,
                        )
                        assertEquals(orb.index, hit.index)
                    }
                }
            }
        }
    }

    @Test
    fun `pointer inside center safe zone triggers Quick Search`() {
        val orbs = buildTestOrbs()
        val res = PieWheelOverlayView.evaluatePointer(
            localX = anchorX + 80f,
            localY = anchorY,
            anchorX = anchorX,
            anchorY = anchorY,
            innerZoneRadius = innerZoneRadius,
            outerActiveRadius = outerActiveRadius,
            primaryOrbitRadius = primaryOrbitRadius,
            secondaryOrbitRadius = null,
            sweepTotalDeg = 156f,
            orbRadius = orbRadius,
            hysteresisPx = 12f,
            currentSelectedIndex = -1,
            orbs = orbs,
        )
        assertEquals(PieWheelOverlayView.PiePointerZone.CENTER_QUICK_SEARCH, res.zone)
        assertEquals(-1, res.index)
    }

    @Test
    fun `pointer on an orb selects that slot`() {
        val orbs = buildTestOrbs()
        val target = orbs[1]
        val res = PieWheelOverlayView.evaluatePointer(
            localX = target.cx,
            localY = target.cy,
            anchorX = anchorX,
            anchorY = anchorY,
            innerZoneRadius = innerZoneRadius,
            outerActiveRadius = outerActiveRadius,
            primaryOrbitRadius = primaryOrbitRadius,
            secondaryOrbitRadius = null,
            sweepTotalDeg = 156f,
            orbRadius = orbRadius,
            hysteresisPx = 12f,
            currentSelectedIndex = -1,
            orbs = orbs,
        )
        assertEquals(PieWheelOverlayView.PiePointerZone.SLOT, res.zone)
        assertEquals(1, res.index)
    }

    @Test
    fun `pointer dragged past outer active radius cancels pie wheel`() {
        val orbs = buildTestOrbs()
        val res = PieWheelOverlayView.evaluatePointer(
            localX = anchorX + outerActiveRadius + 25f,
            localY = anchorY,
            anchorX = anchorX,
            anchorY = anchorY,
            innerZoneRadius = innerZoneRadius,
            outerActiveRadius = outerActiveRadius,
            primaryOrbitRadius = primaryOrbitRadius,
            secondaryOrbitRadius = null,
            sweepTotalDeg = 156f,
            orbRadius = orbRadius,
            hysteresisPx = 12f,
            currentSelectedIndex = 1,
            orbs = orbs,
        )
        assertEquals(PieWheelOverlayView.PiePointerZone.CANCEL_OUT_OF_RANGE, res.zone)
        assertEquals(-1, res.index)
    }

    @Test
    fun `pointer outside fan sweep angle cancels pie wheel`() {
        val orbs = buildTestOrbs()
        // Straight up (-90 deg) or backward (-160 deg) far outside -60..60 sector spread
        val rad = Math.toRadians(-155.0)
        val res = PieWheelOverlayView.evaluatePointer(
            localX = anchorX + (cos(rad) * primaryOrbitRadius).toFloat(),
            localY = anchorY + (sin(rad) * primaryOrbitRadius).toFloat(),
            anchorX = anchorX,
            anchorY = anchorY,
            innerZoneRadius = innerZoneRadius,
            outerActiveRadius = outerActiveRadius,
            primaryOrbitRadius = primaryOrbitRadius,
            secondaryOrbitRadius = null,
            sweepTotalDeg = 156f,
            orbRadius = orbRadius,
            hysteresisPx = 12f,
            currentSelectedIndex = 0,
            orbs = orbs,
        )
        assertEquals(PieWheelOverlayView.PiePointerZone.CANCEL_OUT_OF_RANGE, res.zone)
        assertEquals(-1, res.index)
    }

    @Test
    fun `shortcut toWheelSlot preserves full long label without 4-char truncation`() {
        val shortcut = AppShortcutItem(
            id = "sys_dyn_cn.volvo.vcc_climate",
            name = "  沃尔沃远程启动空调  ",
            category = "沃尔沃",
            packageName = "cn.volvo.vcc",
            uri = "intent:#Intent;end",
        )
        val slot = shortcut.toWheelSlot()
        assertEquals("沃尔沃远程启动空调", slot.label)
        assertEquals("sys_dyn_cn.volvo.vcc_climate", slot.publishedShortcutId)
    }

    @Test
    fun `wheel follows the theme and glass switch`() {
        val settings = UserSettings(
            themeMode = ThemeModeOption.DARK,
            enableGlassBlur = false,
        )
        val style = settings.toFloatingGlassStyle()
        assertEquals(ThemeModeOption.DARK, style.themeMode)
        assertEquals(false, style.enableGlassBlur)
        assertEquals(true, settings.copy(enableGlassBlur = true).toFloatingGlassStyle().enableGlassBlur)
    }
}
