package com.uiui.calculator.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kyant.shapes.Capsule
import com.uiui.calculator.domain.AngleUnit
import com.uiui.calculator.theme.AppearanceMode
import com.uiui.calculator.theme.FlexVariant
import com.uiui.calculator.theme.GlassButtonGroup
import com.uiui.calculator.theme.GlassContainer
import com.uiui.calculator.theme.GlassGroupDivider
import com.uiui.calculator.theme.GlassStyle
import com.uiui.calculator.theme.GlassSpring
import com.uiui.calculator.theme.LiquidGlassTheme
import com.uiui.calculator.theme.rememberFlexState
import com.uiui.calculator.theme.flexInteraction
import com.uiui.calculator.theme.liquidGlassEffect

@Composable
fun TopGlassToolbar(
    angleUnit: AngleUnit,
    showAngleBadge: Boolean,
    appearanceMode: AppearanceMode,
    historyCount: Int,
    onHistoryClick: () -> Unit,
    onToggleAngleUnit: () -> Unit,
    onCycleAppearance: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LiquidGlassTheme.colors
    val typography = LiquidGlassTheme.typography
    val view = LocalView.current

    val glassSurface = if (LiquidGlassTheme.traits.isDark) {
        colors.systemGray5.copy(alpha = 0.58f)
    } else {
        androidx.compose.ui.graphics.Color.White.copy(alpha = 0.68f)
    }

    val angleVisible = showAngleBadge || angleUnit == AngleUnit.Rad

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        GlassButtonGroup(
            tintColor = glassSurface,
            modifier = Modifier.height(40.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .semantics { contentDescription = "History ($historyCount items)" }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button
                    ) {
                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        onHistoryClick()
                    },
                contentAlignment = Alignment.Center
            ) {
                HistoryListGlyph(
                    color = colors.systemOrange,
                    modifier = Modifier.size(19.dp)
                )
            }

            AnimatedVisibility(
                visible = angleVisible,
                enter = expandHorizontally(GlassSpring.glassMorph()) + fadeIn(GlassSpring.glassMorph()),
                exit = shrinkHorizontally(GlassSpring.colorTransition()) + fadeOut(GlassSpring.colorTransition())
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GlassGroupDivider(height = 18.dp)
                    Box(
                        modifier = Modifier
                            .height(40.dp)
                            .semantics { contentDescription = "Angle unit ${angleUnit.name}" }
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Button
                            ) {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                onToggleAngleUnit()
                            }
                            .padding(horizontal = 13.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (angleUnit == AngleUnit.Rad) "Rad" else "Deg",
                            style = typography.footnote.copy(fontWeight = FontWeight.SemiBold),
                            color = if (angleUnit == AngleUnit.Rad) colors.systemOrange else colors.secondaryLabel
                        )
                    }
                }
            }
        }

        GlassContainer(spacing = 8.dp) {
            val themeFlex = rememberFlexState()
            val modeLabel = when (appearanceMode) {
                AppearanceMode.Dark -> "Dark"
                AppearanceMode.Light -> "Light"
            }
            Row(
                modifier = Modifier
                    .height(40.dp)
                    .semantics { contentDescription = "Theme mode $modeLabel" }
                    .flexInteraction(themeFlex, variant = FlexVariant.LiquidLens)
                    .liquidGlassEffect(
                        shape = Capsule(),
                        tintColor = glassSurface,
                        style = GlassStyle.Regular,
                        tintAmount = 0.58,
                        pressGlow = themeFlex.pressGlow,
                        touchX = themeFlex.touchX,
                        touchY = themeFlex.touchY
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button
                    ) {
                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        onCycleAppearance()
                    }
                    .padding(horizontal = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AppearanceGlyph(
                    mode = appearanceMode,
                    color = colors.label,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = modeLabel,
                    style = typography.footnote.copy(fontWeight = FontWeight.Medium),
                    color = colors.label
                )
            }
        }
    }
}
