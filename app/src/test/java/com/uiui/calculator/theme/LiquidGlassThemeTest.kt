package com.uiui.calculator.theme

import androidx.compose.ui.graphics.Color
import com.uiui.calculator.ui.components.HistorySheetDetent
import com.uiui.calculator.ui.components.SheetDragOutcome
import com.uiui.calculator.ui.components.resolveSheetDragOutcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI

class LiquidGlassThemeTest {

    @Test
    fun springResponseAndBounceMath() {
        val stiffness = GlassSpring.stiffnessFromResponse(0.5)
        assertEquals((4.0 * PI * 4.0 * PI).toFloat(), stiffness, 0.01f)

        assertEquals(1.0f, GlassSpring.dampingRatioFromBounce(0.0), 1e-5f)
        assertEquals(0.8f, GlassSpring.dampingRatioFromBounce(0.2), 1e-5f)
        assertEquals(2.0f, GlassSpring.dampingRatioFromBounce(-0.5), 1e-5f)
    }

    @Test
    fun systemOrangeAndAmoledBackgroundMatchPalette() {
        val light = SystemColorPalette.systemOrange.resolve(GlassTraits(isDark = false))
        val dark = SystemColorPalette.systemOrange.resolve(GlassTraits(isDark = true))
        val darkColors = resolveGlassColors(GlassTraits(isDark = true))

        assertEquals(141 / 255f, light.green, 1e-4f)
        assertEquals(40 / 255f, light.blue, 1e-4f)
        assertEquals(146 / 255f, dark.green, 1e-4f)
        assertEquals(48 / 255f, dark.blue, 1e-4f)
        assertEquals(Color.Black, darkColors.systemBackground)
    }

    @Test
    fun chromaticDispersionRespectsDarkAndLightBounds() {
        assertEquals(0.045f, resolveChromaticDispersion(0.10f, isDark = true), 1e-6f)
        assertEquals(0.030f, resolveChromaticDispersion(0.10f, isDark = false), 1e-6f)
        assertEquals(0.024f, resolveChromaticDispersion(0.024f, isDark = true), 1e-6f)
    }

    @Test
    fun slideToConfirmProgressAndThresholdMath() {
        assertEquals(0f, computeSlideProgress(0f, 200f), 1e-5f)
        assertEquals(0.5f, computeSlideProgress(100f, 200f), 1e-5f)
        assertEquals(1f, computeSlideProgress(260f, 200f), 1e-5f)
        assertEquals(0f, computeSlideProgress(50f, 0f), 1e-5f)

        assertEquals(false, shouldCommitSlideConfirm(0.81f))
        assertEquals(true, shouldCommitSlideConfirm(0.82f))
        assertEquals(true, shouldCommitSlideConfirm(1.0f))
    }

    @Test
    fun keypadFlexVariantSwellsLikeStandaloneGlassButton() {
        assertEquals(1.03f, FlexSpec.forVariant(FlexVariant.Small).pressedScale, 1e-5f)
        assertEquals(1.03f, FlexSpec.forVariant(FlexVariant.UltraSmall).pressedScale, 1e-5f)
    }

    @Test
    fun kyantBackdropPresetsMatchGlassStyles() {
        val regular = resolveKyantGlassPreset(GlassStyle.Regular)
        val clear = resolveKyantGlassPreset(GlassStyle.Clear)
        val overlay = resolveKyantGlassPreset(GlassStyle.Overlay)

        assertTrue(regular.depthEffect)
        assertTrue(regular.useShadow)
        assertEquals(false, clear.depthEffect)
        assertTrue(overlay.blurDp > regular.blurDp)
        assertTrue(overlay.refractionAmountDp > regular.refractionAmountDp)
    }

    @Test
    fun historySheetDetentDragOutcomesMatchIosBehavior() {
        assertEquals(
            SheetDragOutcome.SnapLarge,
            resolveSheetDragOutcome(HistorySheetDetent.Medium, dragDeltaPx = -80f, stepThresholdPx = 56f, dismissThresholdPx = 104f)
        )
        assertEquals(
            SheetDragOutcome.Dismiss,
            resolveSheetDragOutcome(HistorySheetDetent.Medium, dragDeltaPx = 120f, stepThresholdPx = 56f, dismissThresholdPx = 104f)
        )
        assertEquals(
            SheetDragOutcome.SnapMedium,
            resolveSheetDragOutcome(HistorySheetDetent.Medium, dragDeltaPx = 20f, stepThresholdPx = 56f, dismissThresholdPx = 104f)
        )

        assertEquals(
            SheetDragOutcome.SnapMedium,
            resolveSheetDragOutcome(HistorySheetDetent.Large, dragDeltaPx = 90f, stepThresholdPx = 56f, dismissThresholdPx = 104f)
        )
        assertEquals(
            SheetDragOutcome.Dismiss,
            resolveSheetDragOutcome(HistorySheetDetent.Large, dragDeltaPx = 250f, stepThresholdPx = 56f, dismissThresholdPx = 104f)
        )
    }

    @Test
    fun glassActionButtonPhaseAndGooeyBridgeRules() {
        assertEquals(true, canTriggerGlassAction(GlassActionPhase.Idle, enabled = true))
        assertEquals(true, canTriggerGlassAction(GlassActionPhase.Error, enabled = true))
        assertEquals(false, canTriggerGlassAction(GlassActionPhase.Pending, enabled = true))
        assertEquals(false, canTriggerGlassAction(GlassActionPhase.Success, enabled = true))
        assertEquals(false, canTriggerGlassAction(GlassActionPhase.Idle, enabled = false))

        assertEquals(0f, computeGooeyBridgeFactor(0f), 1e-5f)
        assertEquals(0f, computeGooeyBridgeFactor(1f), 1e-5f)
        assertEquals(0f, computeGooeyBridgeFactor(-0.5f), 1e-5f)
        assertEquals(0f, computeGooeyBridgeFactor(1.5f), 1e-5f)
        assertEquals(1f, computeGooeyBridgeFactor(0.5f), 1e-5f)
    }

    @Test
    fun switchLensExpansionPeaksMidTravel() {
        assertEquals(0f, computeSwitchLensExpansion(0f), 1e-5f)
        assertEquals(1f, computeSwitchLensExpansion(0.5f), 1e-5f)
        assertEquals(0f, computeSwitchLensExpansion(1f), 1e-5f)
        assertEquals(0f, computeSwitchLensExpansion(-0.2f), 1e-5f)
    }

    @Test
    fun highlightHierarchySoftensDenseKeypadsAndBoostsOnPress() {
        val prominent = resolveGlassHighlightSpec(GlassHighlightTier.Prominent, isDark = true, intensity = 0f)
        val keyRest = resolveGlassHighlightSpec(GlassHighlightTier.Key, isDark = true, intensity = 0f)
        val sciRest = resolveGlassHighlightSpec(GlassHighlightTier.Subtle, isDark = true, intensity = 0f)
        val keyPressed = resolveGlassHighlightSpec(GlassHighlightTier.Key, isDark = true, intensity = 1f)
        val sciPressed = resolveGlassHighlightSpec(GlassHighlightTier.Subtle, isDark = true, intensity = 1f)

        assertTrue(prominent.alpha > keyRest.alpha)
        assertTrue(keyRest.alpha > sciRest.alpha)
        assertTrue(keyPressed.alpha > keyRest.alpha + 0.4f)
        assertTrue(sciPressed.alpha > sciRest.alpha + 0.4f)
    }
}
