package com.uiui.calculator.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.shapes.Capsule
import com.kyant.shapes.RoundedRectangle
import com.kyant.shapes.UnevenRoundedRectangle
import com.uiui.calculator.domain.ConversionUnit
import com.uiui.calculator.domain.UnitCategory
import com.uiui.calculator.domain.UnitConverter
import com.uiui.calculator.ui.UnitPickerTarget
import com.uiui.calculator.theme.FlexVariant
import com.uiui.calculator.theme.GlassStyle
import com.uiui.calculator.theme.GlassSpring
import com.uiui.calculator.theme.LiquidGlassTheme
import com.uiui.calculator.theme.flexInteraction
import com.uiui.calculator.theme.liquidGlassEffect
import com.uiui.calculator.theme.nestedGlassSurface
import com.uiui.calculator.theme.rememberFlexState

@Composable
fun UnitConverterDisplay(
    primaryText: String,
    convertedText: String,
    fromUnit: ConversionUnit,
    toUnit: ConversionUnit,
    isCompact: Boolean,
    onSwapUnits: () -> Unit,
    onPickFromUnit: () -> Unit,
    onPickToUnit: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LiquidGlassTheme.colors
    val typography = LiquidGlassTheme.typography
    val traits = LiquidGlassTheme.traits
    val view = LocalView.current
    val context = LocalContext.current

    var swapCount by remember { mutableIntStateOf(0) }
    val swapRotation by animateFloatAsState(
        targetValue = swapCount * 180f,
        animationSpec = if (traits.reduceMotion) GlassSpring.fromResponse(0.05, 1.0) else GlassSpring.glassMorph(),
        label = "swapRotation"
    )

    val valueFontSize = if (isCompact) 30.sp else 44.sp
    val convertedFontSize = if (isCompact) 28.sp else 40.sp

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.Bottom
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            UnitChipButton(
                symbol = fromUnit.symbol,
                name = fromUnit.name,
                onClick = {
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    onPickFromUnit()
                }
            )
            Spacer(modifier = Modifier.width(12.dp))
            val fromScroll = rememberScrollState()
            LaunchedEffect(primaryText) { fromScroll.scrollTo(fromScroll.maxValue) }
            Text(
                text = primaryText,
                style = typography.displayPrimary.copy(
                    fontSize = valueFontSize,
                    lineHeight = (valueFontSize.value * 1.1f).sp,
                    fontWeight = FontWeight.Light
                ),
                color = colors.label,
                maxLines = 1,
                softWrap = false,
                textAlign = TextAlign.End,
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(fromScroll)
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = if (isCompact) 6.dp else 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val swapFlex = rememberFlexState()
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .semantics { contentDescription = "Swap conversion units" }
                    .flexInteraction(swapFlex, variant = FlexVariant.LiquidLens)
                    .liquidGlassEffect(
                        shape = Capsule(),
                        tintColor = if (traits.isDark) colors.systemGray5.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.85f),
                        style = GlassStyle.Regular,
                        pressGlow = swapFlex.pressGlow,
                        touchX = swapFlex.touchX,
                        touchY = swapFlex.touchY,
                        dispersion = 0.028f
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button
                    ) {
                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        swapCount++
                        onSwapUnits()
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "⇅",
                    style = typography.headline,
                    color = colors.systemOrange,
                    modifier = Modifier.graphicsLayer { rotationZ = swapRotation }
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(0.8.dp)
                    .background(colors.separator)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            UnitChipButton(
                symbol = toUnit.symbol,
                name = toUnit.name,
                onClick = {
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    onPickToUnit()
                }
            )
            Spacer(modifier = Modifier.width(12.dp))
            val toScroll = rememberScrollState()
            LaunchedEffect(convertedText) { toScroll.scrollTo(toScroll.maxValue) }
            Text(
                text = convertedText,
                style = typography.displayPrimary.copy(
                    fontSize = convertedFontSize,
                    lineHeight = (convertedFontSize.value * 1.1f).sp,
                    fontWeight = FontWeight.Normal
                ),
                color = colors.secondaryLabel,
                maxLines = 1,
                softWrap = false,
                textAlign = TextAlign.End,
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(toScroll)
                    .clickable {
                        if (convertedText != "—") {
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cb?.setPrimaryClip(ClipData.newPlainText("Converted Value", "$convertedText ${toUnit.symbol}"))
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            onNotify("Copied \"$convertedText ${toUnit.symbol}\"")
                        }
                    }
            )
        }
    }
}

@Composable
private fun UnitChipButton(
    symbol: String,
    name: String,
    onClick: () -> Unit
) {
    val colors = LiquidGlassTheme.colors
    val typography = LiquidGlassTheme.typography
    val traits = LiquidGlassTheme.traits
    val chipFlex = rememberFlexState()

    Row(
        modifier = Modifier
            .height(32.dp)
            .semantics { contentDescription = "Select unit $name" }
            .flexInteraction(chipFlex, variant = FlexVariant.Menu)
            .liquidGlassEffect(
                shape = Capsule(),
                tintColor = if (traits.isDark) colors.systemGray5.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.85f),
                style = GlassStyle.Regular,
                pressGlow = chipFlex.pressGlow,
                touchX = chipFlex.touchX,
                touchY = chipFlex.touchY,
                dispersion = 0.025f
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(
            text = symbol,
            style = typography.subheadline.copy(fontWeight = FontWeight.SemiBold),
            color = colors.label,
            maxLines = 1
        )
        Text(
            text = "▾",
            style = typography.caption1,
            color = colors.systemOrange
        )
    }
}

@Composable
fun UnitPickerSheet(
    target: UnitPickerTarget?,
    selectedCategory: UnitCategory,
    currentUnit: ConversionUnit,
    onSelectCategory: (UnitCategory) -> Unit,
    onSelectUnit: (ConversionUnit) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LiquidGlassTheme.colors
    val typography = LiquidGlassTheme.typography
    val traits = LiquidGlassTheme.traits
    val view = LocalView.current
    val visible = target != null

    val pillFill = if (traits.isDark) colors.systemGray5.copy(alpha = 0.78f) else colors.systemFill.copy(alpha = 0.24f)

    Box(modifier = modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(GlassSpring.sheet()),
            exit = fadeOut(GlassSpring.colorTransition())
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.sheetScrim)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    )
            )
        }

        AnimatedVisibility(
            visible = visible,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically(GlassSpring.sheet()) { it } + fadeIn(GlassSpring.sheet()),
            exit = slideOutVertically(GlassSpring.colorTransition()) { it } + fadeOut(GlassSpring.colorTransition())
        ) {
            val sheetShape = UnevenRoundedRectangle(
                topStart = 28.dp,
                topEnd = 28.dp,
                bottomEnd = 0.dp,
                bottomStart = 0.dp
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.74f)
                    .liquidGlassEffect(
                        shape = sheetShape,
                        tintColor = colors.sheetSurface,
                        style = GlassStyle.Overlay,
                        dispersion = 0.020f
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .navigationBarsPadding()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp, bottom = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(38.dp)
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(colors.tertiaryLabel)
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (target == UnitPickerTarget.From) "Convert From" else "Convert To",
                        style = typography.headline,
                        color = colors.label
                    )
                    val closeFlex = rememberFlexState()
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .flexInteraction(closeFlex, variant = FlexVariant.Menu)
                            .nestedGlassSurface(
                                shape = Capsule(),
                                tintColor = pillFill,
                                pressGlow = closeFlex.pressGlow,
                                touchX = closeFlex.touchX,
                                touchY = closeFlex.touchY
                            )
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Button
                            ) {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                onDismiss()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        CloseGlyph(color = colors.label, modifier = Modifier.size(13.dp))
                    }
                }

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(UnitCategory.entries) { cat ->
                        val isSelected = cat == selectedCategory
                        val catFlex = rememberFlexState()
                        Box(
                            modifier = Modifier
                                .height(32.dp)
                                .flexInteraction(catFlex, variant = FlexVariant.Menu)
                                .nestedGlassSurface(
                                    shape = Capsule(),
                                    tintColor = if (isSelected) colors.systemOrange else pillFill,
                                    pressGlow = catFlex.pressGlow,
                                    touchX = catFlex.touchX,
                                    touchY = catFlex.touchY
                                )
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    role = Role.Tab
                                ) {
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    onSelectCategory(cat)
                                }
                                .padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = cat.label,
                                style = typography.footnote.copy(
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                color = if (isSelected) Color.White else colors.label
                            )
                        }
                    }
                }

                if (selectedCategory == UnitCategory.Currency) {
                    Text(
                        text = "Offline reference rates (1 USD ≈ 16,200 IDR)",
                        style = typography.caption1,
                        color = colors.secondaryLabel,
                        modifier = Modifier.padding(horizontal = 22.dp, vertical = 2.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                        .height(0.6.dp)
                        .background(colors.separator)
                )

                val units = remember(selectedCategory) { UnitConverter.unitsFor(selectedCategory) }
                val panelShape = RoundedRectangle(20.dp)
                val panelSurface = if (traits.isDark) colors.systemGray6.copy(alpha = 0.82f) else Color.White.copy(alpha = 0.86f)
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp)
                ) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(panelShape)
                                .background(panelSurface)
                                .border(0.6.dp, colors.separator, panelShape)
                        ) {
                            units.forEachIndexed { idx, unit ->
                                val isCurrent = unit.id == currentUnit.id
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                            onSelectUnit(unit)
                                        }
                                        .padding(horizontal = 16.dp, vertical = 13.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = unit.name,
                                            style = typography.body,
                                            color = colors.label,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = unit.symbol,
                                            style = typography.footnote,
                                            color = colors.secondaryLabel
                                        )
                                    }
                                    if (isCurrent) {
                                        CheckmarkGlyph(
                                            color = colors.systemOrange,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                if (idx < units.lastIndex) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp)
                                            .height(0.6.dp)
                                            .background(colors.separator)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
