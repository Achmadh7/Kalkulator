package com.uiui.calculator.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kyant.shapes.RoundedRectangle
import com.uiui.calculator.domain.AngleUnit
import com.uiui.calculator.ui.CalculatorMode
import com.uiui.calculator.theme.GlassSegmentedControl
import com.uiui.calculator.theme.GlassStyle
import com.uiui.calculator.theme.GlassSwitch
import com.uiui.calculator.theme.GlassSpring
import com.uiui.calculator.theme.LiquidGlassTheme
import com.uiui.calculator.theme.liquidGlassEffect

@Composable
fun ModeMenuPopover(
    visible: Boolean,
    currentMode: CalculatorMode,
    angleUnit: AngleUnit,
    isConvertEnabled: Boolean,
    onSelectMode: (CalculatorMode) -> Unit,
    onToggleAngleUnit: () -> Unit,
    onToggleConvert: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LiquidGlassTheme.colors
    val typography = LiquidGlassTheme.typography

    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn(GlassSpring.glassMorph()) + scaleIn(
            animationSpec = GlassSpring.glassMorph(),
            initialScale = 0.84f,
            transformOrigin = TransformOrigin(0.15f, 1f)
        ),
        exit = fadeOut(GlassSpring.colorTransition()) + scaleOut(
            animationSpec = GlassSpring.colorTransition(),
            targetScale = 0.90f,
            transformOrigin = TransformOrigin(0.15f, 1f)
        )
    ) {
        val menuShape = RoundedRectangle(24.dp)
        Column(
            modifier = Modifier
                .width(272.dp)
                .liquidGlassEffect(
                    shape = menuShape,
                    tintColor = colors.sheetSurface,
                    style = GlassStyle.Overlay,
                    tintAmount = 0.76,
                    dispersion = 0.024f,
                    borderWidth = 1.dp
                )
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "MODE",
                    style = typography.caption1.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.secondaryLabel,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                GlassSegmentedControl(
                    options = listOf("Basic", "Scientific", "Notes"),
                    selectedIndex = when (currentMode) {
                        CalculatorMode.Basic -> 0
                        CalculatorMode.Scientific -> 1
                        CalculatorMode.MathNotes -> 2
                    },
                    onSelect = { index ->
                        val next = when (index) {
                            0 -> CalculatorMode.Basic
                            1 -> CalculatorMode.Scientific
                            else -> CalculatorMode.MathNotes
                        }
                        onSelectMode(next)
                    }
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "ANGLE UNIT",
                    style = typography.caption1.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.secondaryLabel,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                GlassSegmentedControl(
                    options = listOf("Degrees", "Radians"),
                    selectedIndex = if (angleUnit == AngleUnit.Deg) 0 else 1,
                    onSelect = { index ->
                        val wantRad = index == 1
                        if ((angleUnit == AngleUnit.Rad) != wantRad) {
                            onToggleAngleUnit()
                        }
                    }
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(0.6.dp)
                    .background(colors.separator)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Convert",
                        style = typography.subheadline.copy(fontWeight = FontWeight.Medium),
                        color = colors.label
                    )
                    Spacer(modifier = Modifier.height(1.dp))
                    Text(
                        text = "Currency, length, temp & more",
                        style = typography.caption1,
                        color = colors.secondaryLabel
                    )
                }
                GlassSwitch(
                    checked = isConvertEnabled,
                    onCheckedChange = { onToggleConvert() },
                    contentDescription = "Convert units"
                )
            }
        }
    }
}
