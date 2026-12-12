package com.searchevo.miuix.service

import com.searchevo.miuix.data.AppShortcutItem
import com.searchevo.miuix.data.OverlayBackgroundBlurMode
import com.searchevo.miuix.data.OverlayBlurPreset
import com.searchevo.miuix.data.OverlayStrokeStyle
import com.searchevo.miuix.data.ThemeModeOption
import com.searchevo.miuix.data.UserSettings
import com.searchevo.miuix.data.toFloatingGlassStyle
import com.searchevo.miuix.data.toWheelSlot
import org.junit.Assert.assertEquals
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
    fun `settings toFloatingGlassStyle forwards unified quick search and wheel style`() {
        val settings = UserSettings(
            themeMode = ThemeModeOption.DARK,
            enableGlassBlur = false,
            overlayBlurPreset = OverlayBlurPreset.CRYSTAL,
            overlayStrokeStyle = OverlayStrokeStyle.BIG,
            overlayBgBlurMode = OverlayBackgroundBlurMode.FULL_SCREEN,
            overlayBlurRadiusDp = 64,
        )
        val style = settings.toFloatingGlassStyle()
        assertEquals(ThemeModeOption.DARK, style.themeMode)
        assertEquals(false, style.enableGlassBlur)
        assertEquals(OverlayBlurPreset.CRYSTAL, style.blurPreset)
        assertEquals(OverlayStrokeStyle.BIG, style.strokeStyle)
        assertEquals(OverlayBackgroundBlurMode.FULL_SCREEN, style.bgBlurMode)
        assertEquals(64, style.blurRadiusDp)
    }
}
